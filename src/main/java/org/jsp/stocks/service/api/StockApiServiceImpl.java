package org.jsp.stocks.service.api;

import org.jsp.stocks.dto.DailyStockPrice;
import org.jsp.stocks.dto.StockPriceResponse;
import org.jsp.stocks.repository.DailyStockPriceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Stock API Service Implementation (PHASE 2)
 * 
 * Integrates with Alpha Vantage API to fetch real-time stock prices
 * Provides caching and database persistence for historical data
 */
@Service
public class StockApiServiceImpl implements StockApiService {
    
    @Autowired
    @Qualifier("stockApiRestTemplate")
    private RestTemplate restTemplate;
    
    @Autowired
    private DailyStockPriceRepository dailyStockPriceRepository;
    
    @Value("${alpha.vantage.url}")
    private String alphaVantageUrl;
    
    @Value("${alpha.vantage.key}")
    private String apiKey;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private static final String GLOBAL_QUOTE = "GLOBAL_QUOTE";
    private static final String TIME_SERIES_DAILY = "Time Series (Daily)";
    private static final String SYMBOL_SEARCH = "bestMatches";
    private static final String TOP_GAINERS = "top_gainers";
    private static final String TOP_LOSERS = "top_losers";
    private static final String TIME_SERIES_INTRADAY = "Time Series (1min)";
    
    /**
     * Get current stock price from Alpha Vantage API
     * Uses caching for 5 minutes to avoid quota limits
     */
    @Override
    @Cacheable(value = "stockPrice", key = "#symbol", unless = "#result == null")
    public StockPriceResponse getCurrentPrice(String symbol) {
        try {
            // Build URL for GLOBAL_QUOTE endpoint
            String url = UriComponentsBuilder.fromHttpUrl(alphaVantageUrl)
                    .queryParam("function", "GLOBAL_QUOTE")
                    .queryParam("symbol", symbol.toUpperCase())
                    .queryParam("apikey", apiKey)
                    .toUriString();
            
            // Fetch from API
            String response = restTemplate.getForObject(url, String.class);
            JsonNode rootNode = objectMapper.readTree(response);
            
            // Check for errors
            if (rootNode.has("Error Message") || rootNode.has("Note")) {
                return null;
            }
            
            // Extract quote data
            JsonNode quoteNode = rootNode.get(GLOBAL_QUOTE);
            if (quoteNode == null || quoteNode.size() == 0) {
                return null;
            }
            
            // Parse and return StockPriceResponse
            return parseQuoteResponse(quoteNode, symbol);
            
        } catch (Exception e) {
            System.err.println("Error fetching current price for " + symbol + ": " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Get historical prices for a specific number of days
     * Fetches from database first, then API if needed
     */
    @Override
    public List<StockPriceResponse> getHistoricalPrices(String symbol, int days) {
        try {
            // Check if we have data in database
            List<DailyStockPrice> cachedPrices = dailyStockPriceRepository.findLastNDaysPrices(symbol, days);
            if (!cachedPrices.isEmpty()) {
                return convertToResponse(cachedPrices);
            }
            
            // Otherwise fetch from API
            String url = UriComponentsBuilder.fromHttpUrl(alphaVantageUrl)
                    .queryParam("function", "TIME_SERIES_DAILY")
                    .queryParam("symbol", symbol.toUpperCase())
                    .queryParam("outputsize", "full")
                    .queryParam("apikey", apiKey)
                    .toUriString();
            
            String response = restTemplate.getForObject(url, String.class);
            JsonNode rootNode = objectMapper.readTree(response);
            
            // Check for errors
            if (rootNode.has("Error Message") || rootNode.has("Note")) {
                return Collections.emptyList();
            }
            
            // Extract time series data
            JsonNode timeSeriesNode = rootNode.get(TIME_SERIES_DAILY);
            if (timeSeriesNode == null) {
                return Collections.emptyList();
            }
            
            List<StockPriceResponse> results = new ArrayList<>();
            
            // Parse each day's data
            timeSeriesNode.fieldNames().forEachRemaining(dateStr -> {
                if (results.size() < days) {
                    JsonNode dayData = timeSeriesNode.get(dateStr);
                    StockPriceResponse response1 = parseDailyData(dayData, symbol, dateStr);
                    if (response1 != null) {
                        results.add(response1);
                        
                        // Save to database for caching
                        DailyStockPrice dailyPrice = buildDailyStockPrice(dayData, symbol, dateStr);
                        if (!dailyStockPriceRepository.existsBySymbolAndDate(symbol, LocalDate.parse(dateStr))) {
                            dailyStockPriceRepository.save(dailyPrice);
                        }
                    }
                }
            });
            
            return results;
            
        } catch (Exception e) {
            System.err.println("Error fetching historical prices for " + symbol + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Search for stocks by query string
     */
    @Override
    @Cacheable(value = "stockSearch", key = "#query")
    public List<StockPriceResponse> searchStocks(String query) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(alphaVantageUrl)
                    .queryParam("function", "SYMBOL_SEARCH")
                    .queryParam("keywords", query)
                    .queryParam("apikey", apiKey)
                    .toUriString();
            
            String response = restTemplate.getForObject(url, String.class);
            JsonNode rootNode = objectMapper.readTree(response);
            
            // Check for errors
            if (rootNode.has("Error Message") || rootNode.has("Note")) {
                return Collections.emptyList();
            }
            
            // Extract best matches
            JsonNode matches = rootNode.get(SYMBOL_SEARCH);
            if (matches == null) {
                return Collections.emptyList();
            }
            
            List<StockPriceResponse> results = new ArrayList<>();
            
            for (JsonNode match : matches) {
                String symbol = match.get("1. symbol").asText();
                String name = match.get("2. name").asText();
                
                StockPriceResponse response1 = StockPriceResponse.builder()
                        .symbol(symbol)
                        .companyName(name)
                        .build();
                
                results.add(response1);
            }
            
            return results;
            
        } catch (Exception e) {
            System.err.println("Error searching stocks for " + query + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Get top gainers in market
     */
    @Override
    @Cacheable(value = "topGainers", unless = "#result.isEmpty()")
    public List<StockPriceResponse> getTopGainers() {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(alphaVantageUrl)
                    .queryParam("function", "TOP_GAINERS")
                    .queryParam("apikey", apiKey)
                    .toUriString();
            
            String response = restTemplate.getForObject(url, String.class);
            JsonNode rootNode = objectMapper.readTree(response);
            
            // Check for errors
            if (rootNode.has("Error Message") || rootNode.has("Note")) {
                return Collections.emptyList();
            }
            
            // Extract gainers
            JsonNode gainers = rootNode.get(TOP_GAINERS);
            if (gainers == null) {
                return Collections.emptyList();
            }
            
            List<StockPriceResponse> results = new ArrayList<>();
            
            for (JsonNode gainer : gainers) {
                StockPriceResponse response1 = StockPriceResponse.builder()
                        .symbol(gainer.get("ticker").asText())
                        .changePercentage(Double.parseDouble(
                            gainer.get("change_percent").asText().replace("%", "")))
                        .change(Double.parseDouble(gainer.get("change").asText()))
                        .build();
                
                results.add(response1);
            }
            
            return results;
            
        } catch (Exception e) {
            System.err.println("Error fetching top gainers: " + e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Get top losers in market
     */
    @Override
    @Cacheable(value = "topLosers", unless = "#result.isEmpty()")
    public List<StockPriceResponse> getTopLosers() {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(alphaVantageUrl)
                    .queryParam("function", "TOP_LOSERS")
                    .queryParam("apikey", apiKey)
                    .toUriString();
            
            String response = restTemplate.getForObject(url, String.class);
            JsonNode rootNode = objectMapper.readTree(response);
            
            // Check for errors
            if (rootNode.has("Error Message") || rootNode.has("Note")) {
                return Collections.emptyList();
            }
            
            // Extract losers
            JsonNode losers = rootNode.get("top_losers");
            if (losers == null) {
                return Collections.emptyList();
            }
            
            List<StockPriceResponse> results = new ArrayList<>();
            
            for (JsonNode loser : losers) {
                StockPriceResponse response1 = StockPriceResponse.builder()
                        .symbol(loser.get("ticker").asText())
                        .changePercentage(Double.parseDouble(
                            loser.get("change_percent").asText().replace("%", "")))
                        .change(Double.parseDouble(loser.get("change").asText()))
                        .build();
                
                results.add(response1);
            }
            
            return results;
            
        } catch (Exception e) {
            System.err.println("Error fetching top losers: " + e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Get intraday time series data (1-minute intervals)
     */
    @Override
    @Cacheable(value = "intradayData", key = "#symbol", unless = "#result.isEmpty()")
    public List<StockPriceResponse> getIntradayData(String symbol) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(alphaVantageUrl)
                    .queryParam("function", "TIME_SERIES_INTRADAY")
                    .queryParam("symbol", symbol.toUpperCase())
                    .queryParam("interval", "1min")
                    .queryParam("apikey", apiKey)
                    .toUriString();
            
            String response = restTemplate.getForObject(url, String.class);
            JsonNode rootNode = objectMapper.readTree(response);
            
            // Check for errors
            if (rootNode.has("Error Message") || rootNode.has("Note")) {
                return Collections.emptyList();
            }
            
            // Extract time series data
            JsonNode timeSeriesNode = rootNode.get(TIME_SERIES_INTRADAY);
            if (timeSeriesNode == null) {
                return Collections.emptyList();
            }
            
            List<StockPriceResponse> results = new ArrayList<>();
            
            // Parse intraday data (limit to first 60 entries)
            int count = 0;
            for (Iterator<String> it = timeSeriesNode.fieldNames(); it.hasNext() && count < 60; ) {
                String timeStr = it.next();
                JsonNode dayData = timeSeriesNode.get(timeStr);
                
                StockPriceResponse response1 = StockPriceResponse.builder()
                        .symbol(symbol.toUpperCase())
                        .currentPrice(Double.parseDouble(dayData.get("1. open").asText()))
                        .high(Double.parseDouble(dayData.get("2. high").asText()))
                        .low(Double.parseDouble(dayData.get("3. low").asText()))
                        .volume(Double.parseDouble(dayData.get("5. volume").asText()))
                        .timestamp(LocalDateTime.now())
                        .build();
                
                results.add(response1);
                count++;
            }
            
            return results;
            
        } catch (Exception e) {
            System.err.println("Error fetching intraday data for " + symbol + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }
    
    /**
     * Validate if a symbol is valid using symbol search
     */
    @Override
    public boolean isValidSymbol(String symbol) {
        try {
            List<StockPriceResponse> searchResults = searchStocks(symbol);
            return !searchResults.isEmpty() && 
                   searchResults.stream().anyMatch(s -> s.getSymbol().equalsIgnoreCase(symbol));
        } catch (Exception e) {
            System.err.println("Error validating symbol " + symbol + ": " + e.getMessage());
            return false;
        }
    }
    
    // Helper Methods
    
    /**
     * Parse GLOBAL_QUOTE response into StockPriceResponse
     */
    private StockPriceResponse parseQuoteResponse(JsonNode quoteNode, String symbol) {
        try {
            return StockPriceResponse.builder()
                    .symbol(symbol.toUpperCase())
                    .currentPrice(Double.parseDouble(quoteNode.get("05. price").asText()))
                    .change(Double.parseDouble(quoteNode.get("09. change").asText()))
                    .changePercentage(Double.parseDouble(
                        quoteNode.get("10. change percent").asText().replace("%", "")))
                    .open(Double.parseDouble(quoteNode.get("02. price").asText()))
                    .high(Double.parseDouble(quoteNode.get("03. high").asText()))
                    .low(Double.parseDouble(quoteNode.get("04. low").asText()))
                    .volume(Double.parseDouble(quoteNode.get("06. volume").asText()))
                    .timestamp(LocalDateTime.now())
                    .build();
        } catch (Exception e) {
            System.err.println("Error parsing quote response: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Parse daily time series data
     */
    private StockPriceResponse parseDailyData(JsonNode dayData, String symbol, String dateStr) {
        try {
            return StockPriceResponse.builder()
                    .symbol(symbol.toUpperCase())
                    .currentPrice(Double.parseDouble(dayData.get("4. close").asText()))
                    .open(Double.parseDouble(dayData.get("1. open").asText()))
                    .high(Double.parseDouble(dayData.get("2. high").asText()))
                    .low(Double.parseDouble(dayData.get("3. low").asText()))
                    .volume(Double.parseDouble(dayData.get("6. volume").asText()))
                    .timestamp(LocalDateTime.now())
                    .build();
        } catch (Exception e) {
            System.err.println("Error parsing daily data: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Build DailyStockPrice entity for database persistence
     */
    private DailyStockPrice buildDailyStockPrice(JsonNode dayData, String symbol, String dateStr) {
        try {
            Double open = Double.parseDouble(dayData.get("1. open").asText());
            Double close = Double.parseDouble(dayData.get("4. close").asText());
            Double changePercent = ((close - open) / open) * 100;
            
            return DailyStockPrice.builder()
                    .symbol(symbol.toUpperCase())
                    .open(open)
                    .high(Double.parseDouble(dayData.get("2. high").asText()))
                    .low(Double.parseDouble(dayData.get("3. low").asText()))
                    .close(close)
                    .volume(Double.parseDouble(dayData.get("6. volume").asText()))
                    .date(LocalDate.parse(dateStr))
                    .priceDate(dateStr)
                    .changePercent(changePercent)
                    .build();
        } catch (Exception e) {
            System.err.println("Error building DailyStockPrice: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Convert DailyStockPrice list to StockPriceResponse
     */
    private List<StockPriceResponse> convertToResponse(List<DailyStockPrice> prices) {
        return prices.stream()
                .map(p -> StockPriceResponse.builder()
                        .symbol(p.getSymbol())
                        .companyName(p.getCompanyName())
                        .currentPrice(p.getClose())
                        .open(p.getOpen())
                        .high(p.getHigh())
                        .low(p.getLow())
                        .volume(p.getVolume())
                        .changePercentage(p.getChangePercent())
                        .timestamp(LocalDateTime.now())
                        .build())
                .collect(Collectors.toList());
    }
}
