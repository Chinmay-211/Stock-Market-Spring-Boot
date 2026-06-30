package org.jsp.stocks.service.ai;

import org.jsp.stocks.dto.SentimentResponse;
import java.util.List;

/**
 * Sentiment Analysis Service Interface (PHASE 4)
 * 
 * Handles news sentiment analysis
 * Integrates with:
 * - NewsAPI for news fetching
 * - Python NLP service for sentiment analysis
 * 
 * Uses TextBlob or VADER for NLP analysis
 */
public interface SentimentAnalysisService {
    
    /**
     * Analyze sentiment for a stock
     * Fetches latest news and analyzes sentiment
     */
    List<SentimentResponse> getStockSentiment(String symbol);
    
    /**
     * Analyze sentiment of a specific news article
     */
    SentimentResponse analyzeNews(String headline, String content);
    
    /**
     * Get overall market sentiment
     */
    SentimentResponse getMarketSentiment();
    
    /**
     * Get sentiment for multiple stocks
     */
    List<SentimentResponse> getSentimentBatch(List<String> symbols);
    
    /**
     * Get trending stocks by sentiment
     */
    List<String> getTrendingBySentiment();
    
    /**
     * Get sentiment history for analysis
     */
    List<SentimentResponse> getSentimentHistory(String symbol, int days);
}
