package org.jsp.stocks.service.ai;

import org.jsp.stocks.dto.SentimentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Sentiment Analysis Service Implementation (PHASE 4)
 * 
 * Integrates with:
 * - NewsAPI for fetching financial news articles
 * - Python NLP service for sentiment analysis
 * - Market sentiment aggregation
 */
@Service
public class SentimentAnalysisServiceImpl implements SentimentAnalysisService {
    
    private static final Logger log = LoggerFactory.getLogger(SentimentAnalysisServiceImpl.class);
    
    private final RestTemplate newsApiRestTemplate;
    
    private final RestTemplate aiServiceRestTemplate;
    
    @Value("${news.api.url}")
    private String newsApiUrl;
    
    @Value("${news.api.key}")
    private String newsApiKey;
    
    @Value("${ai.service.url}")
    private String aiServiceUrl;
    
    @Value("${ai.service.sentiment.endpoint:/sentiment}")
    private String sentimentEndpoint;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private static final Map<String, Double> SENTIMENT_CACHE = new HashMap<>();

    public SentimentAnalysisServiceImpl(
            @Qualifier("newsApiRestTemplate") RestTemplate newsApiRestTemplate,
            @Qualifier("aiServiceRestTemplate") RestTemplate aiServiceRestTemplate) {
        this.newsApiRestTemplate = newsApiRestTemplate;
        this.aiServiceRestTemplate = aiServiceRestTemplate;
    }
    
    /**
     * Get sentiment for a specific stock symbol
     * Fetches latest news articles and analyzes sentiment
     */
    @Override
    @Cacheable(value = "stockSentiment", key = "#symbol", unless = "#result.isEmpty()")
    public List<SentimentResponse> getStockSentiment(String symbol) {
        try {
            // Fetch news for the symbol
            List<Map<String, String>> articles = fetchNewsArticles(symbol, 5);
            
            if (articles.isEmpty()) {
                return Collections.emptyList();
            }
            
            // Analyze sentiment for each article
            return articles.stream()
                    .map(article -> analyzeNews(article.get("headline"), article.get("content")))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
                    
        } catch (Exception e) {
            log.warn("Error fetching sentiment for {}: {}", symbol, e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Analyze sentiment of a specific news article
     */
    @Override
    public SentimentResponse analyzeNews(String headline, String content) {
        if (headline == null || headline.trim().isEmpty()) {
            return null;
        }
        
        try {
            // Call Flask sentiment analysis endpoint
            Map<String, Object> payload = new HashMap<>();
            Map<String, String> article = new HashMap<>();
            article.put("headline", headline);
            article.put("content", content != null ? content : "");
            
            List<Map<String, String>> articles = new ArrayList<>();
            articles.add(article);
            payload.put("articles", articles);
            
            // Call AI service
            String response = aiServiceRestTemplate.postForObject(
                    aiServiceUrl + sentimentEndpoint,
                    payload,
                    String.class
            );
            
            if (response != null) {
                return parseSentimentResponse(response, headline);
            }
            
        } catch (Exception e) {
            log.warn("Error analyzing sentiment for headline: {}", e.getMessage());
        }
        
        // Fallback: Simple keyword-based sentiment
        return buildFallbackSentiment(headline, content);
    }
    
    /**
     * Get overall market sentiment
     */
    @Override
    @Cacheable(value = "marketSentiment")
    public SentimentResponse getMarketSentiment() {
        try {
            // Fetch general market news
            List<Map<String, String>> articles = fetchGeneralNews(10);
            
            if (articles.isEmpty()) {
                return buildNeutralSentiment("General Market");
            }
            
            // Calculate aggregate sentiment
            List<SentimentResponse> sentiments = articles.stream()
                    .map(article -> analyzeNews(article.get("headline"), article.get("content")))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
            
            return aggregateSentiment(sentiments, "General Market");
            
        } catch (Exception e) {
            log.warn("Error fetching market sentiment: {}", e.getMessage());
            return buildNeutralSentiment("General Market");
        }
    }
    
    /**
     * Get sentiment for multiple stocks in batch
     */
    @Override
    public List<SentimentResponse> getSentimentBatch(List<String> symbols) {
        return symbols.stream()
                .flatMap(symbol -> getStockSentiment(symbol).stream())
                .collect(Collectors.toList());
    }
    
    /**
     * Get trending stocks by sentiment
     */
    @Override
    @Cacheable(value = "trendingSentiment")
    public List<String> getTrendingBySentiment() {
        try {
            // Fetch trending news
            List<Map<String, String>> articles = fetchTrendingNews(20);
            
            Map<String, Integer> sentimentCount = new HashMap<>();
            
            for (Map<String, String> article : articles) {
                SentimentResponse sentiment = analyzeNews(article.get("headline"), article.get("content"));
                if (sentiment != null && sentiment.getSymbol() != null) {
                    sentimentCount.merge(sentiment.getSymbol(), 1, Integer::sum);
                }
            }
            
            // Sort by count (trending)
            return sentimentCount.entrySet().stream()
                    .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                    .limit(10)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
                    
        } catch (Exception e) {
            log.warn("Error fetching trending sentiment: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Get sentiment history for a symbol (placeholder for database integration)
     */
    @Override
    public List<SentimentResponse> getSentimentHistory(String symbol, int days) {
        // This would query from database if sentiment history is stored
        // For now, return current sentiment
        return getStockSentiment(symbol);
    }
    
    // Helper Methods
    
    /**
     * Fetch news articles from NewsAPI
     */
    private List<Map<String, String>> fetchNewsArticles(String symbol, int limit) {
        try {
            String query = symbol + " stock";
            String url = UriComponentsBuilder.fromHttpUrl(newsApiUrl + "/everything")
                    .queryParam("q", query)
                    .queryParam("sortBy", "publishedAt")
                    .queryParam("language", "en")
                    .queryParam("pageSize", limit)
                    .queryParam("apiKey", newsApiKey)
                    .toUriString();
            
            String response = newsApiRestTemplate.getForObject(url, String.class);
            return parseNewsResponse(response, symbol);
            
        } catch (Exception e) {
            log.warn("Error fetching news articles for {}: {}", symbol, e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Fetch general market news
     */
    private List<Map<String, String>> fetchGeneralNews(int limit) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(newsApiUrl + "/everything")
                    .queryParam("q", "stock market")
                    .queryParam("sortBy", "publishedAt")
                    .queryParam("language", "en")
                    .queryParam("pageSize", limit)
                    .queryParam("apiKey", newsApiKey)
                    .toUriString();
            
            String response = newsApiRestTemplate.getForObject(url, String.class);
            return parseNewsResponse(response, "MARKET");
            
        } catch (Exception e) {
            log.warn("Error fetching general news: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Fetch trending news
     */
    private List<Map<String, String>> fetchTrendingNews(int limit) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(newsApiUrl + "/top-headlines")
                    .queryParam("category", "business")
                    .queryParam("language", "en")
                    .queryParam("pageSize", limit)
                    .queryParam("apiKey", newsApiKey)
                    .toUriString();
            
            String response = newsApiRestTemplate.getForObject(url, String.class);
            return parseNewsResponse(response, "TRENDING");
            
        } catch (Exception e) {
            log.warn("Error fetching trending news: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Parse NewsAPI response
     */
    private List<Map<String, String>> parseNewsResponse(String response, String symbol) {
        try {
            JsonNode rootNode = objectMapper.readTree(response);
            List<Map<String, String>> articles = new ArrayList<>();
            
            JsonNode articlesNode = rootNode.get("articles");
            if (articlesNode != null && articlesNode.isArray()) {
                for (JsonNode article : articlesNode) {
                    Map<String, String> item = new HashMap<>();
                    item.put("headline", article.get("title").asText(""));
                    item.put("content", article.get("description").asText(""));
                    item.put("source", article.get("source").get("name").asText(""));
                    item.put("url", article.get("url").asText(""));
                    item.put("publishedAt", article.get("publishedAt").asText(""));
                    item.put("symbol", extractSymbolFromHeadline(article.get("title").asText(""), symbol));
                    
                    articles.add(item);
                }
            }
            
            return articles;
            
        } catch (Exception e) {
            log.warn("Error parsing news response: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Extract stock symbol from article headline
     */
    private String extractSymbolFromHeadline(String headline, String defaultSymbol) {
        // Look for common ticker patterns in headline
        // This is a simple implementation - could be enhanced with NLP
        String[] parts = headline.split("\\s+");
        for (String part : parts) {
            if (part.matches("^\\$[A-Z]{1,5}$")) {
                return part.substring(1);
            }
            if (part.matches("^[A-Z]{1,5}$") && part.length() <= 5) {
                return part;
            }
        }
        return defaultSymbol;
    }
    
    /**
     * Parse Flask sentiment response
     */
    private SentimentResponse parseSentimentResponse(String response, String headline) {
        try {
            JsonNode rootNode = objectMapper.readTree(response);
            JsonNode resultsNode = rootNode.get("results");
            
            if (resultsNode != null && resultsNode.isArray() && resultsNode.size() > 0) {
                JsonNode result = resultsNode.get(0);
                
                Double sentimentScore = result.get("sentiment_score").asDouble(0.0);
                String sentimentLabel = normalizeSentimentLabel(result.get("sentiment_label").asText("NEUTRAL"));
                
                return SentimentResponse.builder()
                        .headline(headline)
                        .sentiment(sentimentLabel)
                        .sentimentScore(sentimentScore)
                        .confidence(result.get("confidence").asDouble(0.65))
                        .analyzedDate(LocalDateTime.now().toString())
                        .build();
            }
            
        } catch (Exception e) {
            log.warn("Error parsing sentiment response: {}", e.getMessage());
        }
        
        return buildFallbackSentiment(headline, "");
    }

    private String normalizeSentimentLabel(String sentimentLabel) {
        if ("BULLISH".equalsIgnoreCase(sentimentLabel)) {
            return "POSITIVE";
        }
        if ("BEARISH".equalsIgnoreCase(sentimentLabel)) {
            return "NEGATIVE";
        }
        if ("POSITIVE".equalsIgnoreCase(sentimentLabel) || "NEGATIVE".equalsIgnoreCase(sentimentLabel)) {
            return sentimentLabel.toUpperCase();
        }
        return "NEUTRAL";
    }
    
    /**
     * Build fallback sentiment using simple keyword analysis
     */
    private SentimentResponse buildFallbackSentiment(String headline, String content) {
        String text = (headline != null ? headline : "") + " " + (content != null ? content : "");
        double score = calculateSentimentScore(text);
        
        String sentiment;
        if (score > 0.1) {
            sentiment = "POSITIVE";
        } else if (score < -0.1) {
            sentiment = "NEGATIVE";
        } else {
            sentiment = "NEUTRAL";
        }
        
        return SentimentResponse.builder()
                .headline(headline)
                .sentiment(sentiment)
                .sentimentScore(score)
                .positiveScore(Math.max(0, score))
                .negativeScore(Math.max(0, -score))
                .neutralScore(1.0 - Math.abs(score))
                .confidence(0.65)
                .analyzedDate(LocalDateTime.now().toString())
                .build();
    }
    
    /**
     * Calculate sentiment score using keyword matching (-1 to 1)
     */
    private double calculateSentimentScore(String text) {
        String textLower = text.toLowerCase();
        
        String[] positiveWords = {
            "surge", "gain", "rise", "up", "buy", "strong", "bullish", "outperform",
            "growth", "beat", "profit", "positive", "good", "excellent", "success",
            "boost", "jump", "rally", "momentum", "soar", "breakout", "record"
        };
        
        String[] negativeWords = {
            "drop", "fall", "decline", "down", "sell", "weak", "bearish", "underperform",
            "loss", "miss", "negative", "bad", "crash", "plunge", "slump", "concern",
            "risk", "warning", "decline", "concern", "threat", "collapse", "failure"
        };
        
        int positiveCount = 0;
        int negativeCount = 0;
        
        for (String word : positiveWords) {
            if (textLower.contains(word)) positiveCount++;
        }
        
        for (String word : negativeWords) {
            if (textLower.contains(word)) negativeCount++;
        }
        
        int total = positiveCount + negativeCount;
        if (total == 0) return 0.0;
        
        return (double) (positiveCount - negativeCount) / total;
    }
    
    /**
     * Aggregate multiple sentiment scores
     */
    private SentimentResponse aggregateSentiment(List<SentimentResponse> sentiments, String label) {
        if (sentiments.isEmpty()) {
            return buildNeutralSentiment(label);
        }
        
        double avgScore = sentiments.stream()
                .mapToDouble(s -> s.getSentimentScore() != null ? s.getSentimentScore() : 0.0)
                .average()
                .orElse(0.0);
        
        double avgConfidence = sentiments.stream()
                .mapToDouble(s -> s.getConfidence() != null ? s.getConfidence() : 0.65)
                .average()
                .orElse(0.65);
        
        String sentiment;
        if (avgScore > 0.1) {
            sentiment = "POSITIVE";
        } else if (avgScore < -0.1) {
            sentiment = "NEGATIVE";
        } else {
            sentiment = "NEUTRAL";
        }
        
        return SentimentResponse.builder()
                .headline(label)
                .sentiment(sentiment)
                .sentimentScore(Math.round(avgScore * 100.0) / 100.0)
                .confidence(Math.round(avgConfidence * 100.0) / 100.0)
                .analyzedDate(LocalDateTime.now().toString())
                .build();
    }
    
    /**
     * Build neutral sentiment response
     */
    private SentimentResponse buildNeutralSentiment(String label) {
        return SentimentResponse.builder()
                .headline(label)
                .sentiment("NEUTRAL")
                .sentimentScore(0.0)
                .positiveScore(0.33)
                .negativeScore(0.33)
                .neutralScore(0.34)
                .confidence(0.50)
                .analyzedDate(LocalDateTime.now().toString())
                .build();
    }
}
