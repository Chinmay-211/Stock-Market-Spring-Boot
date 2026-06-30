package org.jsp.stocks.controller.api;

import org.jsp.stocks.dto.ApiResponse;
import org.jsp.stocks.dto.SentimentResponse;
import org.jsp.stocks.service.ai.SentimentAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sentiment Analysis API Controller (PHASE 4)
 * 
 * Provides REST API endpoints for news sentiment analysis
 * 
 * Endpoints:
 * - GET /api/sentiment/stock/{symbol} - Sentiment for specific stock
 * - GET /api/sentiment/market - Overall market sentiment
 * - GET /api/sentiment/analyze - Analyze article sentiment
 * - GET /api/sentiment/trending - Trending stocks by sentiment
 * - POST /api/sentiment/batch - Batch sentiment analysis
 * - GET /api/sentiment/history/{symbol}?days=30 - Sentiment history
 */
@RestController
@RequestMapping("/api/sentiment")
public class SentimentAnalysisController {
    
    @Autowired
    private SentimentAnalysisService sentimentAnalysisService;
    
    /**
     * Get sentiment for a specific stock
     * 
     * Path Parameters:
     * - symbol (required): Stock ticker symbol (e.g., AAPL)
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Sentiment analysis retrieved successfully",
     *   "data": [
     *     {
     *       "headline": "Apple stock surges...",
     *       "sentiment": "POSITIVE",
     *       "sentimentScore": 0.85,
     *       "confidence": 0.78
     *     }
     *   ]
     * }
     */
    @GetMapping("/stock/{symbol}")
    public ResponseEntity<ApiResponse<List<SentimentResponse>>> getStockSentiment(
            @PathVariable String symbol) {
        try {
            if (symbol == null || symbol.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Symbol parameter is required", null));
            }
            
            List<SentimentResponse> sentiments = sentimentAnalysisService.getStockSentiment(symbol);
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Sentiment analysis retrieved successfully", sentiments));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving sentiment: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get overall market sentiment
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Market sentiment retrieved successfully",
     *   "data": {
     *     "headline": "General Market",
     *     "sentiment": "BULLISH",
     *     "sentimentScore": 0.45,
     *     "confidence": 0.72
     *   }
     * }
     */
    @GetMapping("/market")
    public ResponseEntity<ApiResponse<SentimentResponse>> getMarketSentiment() {
        try {
            SentimentResponse sentiment = sentimentAnalysisService.getMarketSentiment();
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Market sentiment retrieved successfully", sentiment));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving market sentiment: " + e.getMessage(), null));
        }
    }
    
    /**
     * Analyze sentiment of a specific news article
     * 
     * Query Parameters:
     * - headline (required): News headline
     * - content (optional): Article content/body
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Article sentiment analyzed successfully",
     *   "data": {
     *     "headline": "Apple stock surges on earnings",
     *     "sentiment": "POSITIVE",
     *     "sentimentScore": 0.82,
     *     "confidence": 0.75
     *   }
     * }
     */
    @GetMapping("/analyze")
    public ResponseEntity<ApiResponse<SentimentResponse>> analyzeArticle(
            @RequestParam String headline,
            @RequestParam(required = false) String content) {
        try {
            if (headline == null || headline.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Headline parameter is required", null));
            }
            
            SentimentResponse sentiment = sentimentAnalysisService.analyzeNews(headline, content);
            
            if (sentiment == null) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(new ApiResponse<>(false, "Failed to analyze sentiment", null));
            }
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Article sentiment analyzed successfully", sentiment));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error analyzing sentiment: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get trending stocks by sentiment
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Trending stocks by sentiment retrieved successfully",
     *   "data": {
     *     "trendingSymbols": ["AAPL", "TSLA", "GOOGL", ...],
     *     "count": 10
     *   }
     * }
     */
    @GetMapping("/trending")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTrendingBySentiment() {
        try {
            List<String> trendingStocks = sentimentAnalysisService.getTrendingBySentiment();
            
            Map<String, Object> data = new HashMap<>();
            data.put("trendingSymbols", trendingStocks);
            data.put("count", trendingStocks.size());
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Trending stocks by sentiment retrieved successfully", data));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving trending sentiment: " + e.getMessage(), null));
        }
    }
    
    /**
     * Batch sentiment analysis for multiple stocks
     * 
     * Request Body:
     * {
     *   "symbols": ["AAPL", "TSLA", "GOOGL"]
     * }
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Batch sentiment analysis completed",
     *   "data": [
     *     {
     *       "headline": "Apple...",
     *       "sentiment": "POSITIVE",
     *       "sentimentScore": 0.85
     *     }
     *   ]
     * }
     */
    @PostMapping("/batch")
    public ResponseEntity<ApiResponse<List<SentimentResponse>>> batchSentimentAnalysis(
            @RequestBody Map<String, List<String>> request) {
        try {
            List<String> symbols = request.get("symbols");
            
            if (symbols == null || symbols.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Symbols list is required in request body", null));
            }
            
            List<SentimentResponse> sentiments = sentimentAnalysisService.getSentimentBatch(symbols);
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Batch sentiment analysis completed", sentiments));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error in batch sentiment analysis: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get sentiment history for a stock
     * 
     * Path Parameters:
     * - symbol (required): Stock ticker symbol
     * 
     * Query Parameters:
     * - days (optional, default=30): Number of days of history
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Sentiment history retrieved successfully",
     *   "data": [
     *     {
     *       "headline": "Historical news...",
     *       "sentiment": "POSITIVE",
     *       "analyzedDate": "2026-05-07T10:30:00"
     *     }
     *   ]
     * }
     */
    @GetMapping("/history/{symbol}")
    public ResponseEntity<ApiResponse<List<SentimentResponse>>> getSentimentHistory(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "30") int days) {
        try {
            if (symbol == null || symbol.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Symbol parameter is required", null));
            }
            
            if (days < 1 || days > 365) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Days must be between 1 and 365", null));
            }
            
            List<SentimentResponse> history = sentimentAnalysisService.getSentimentHistory(symbol, days);
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Sentiment history retrieved successfully", history));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving sentiment history: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get API statistics for sentiment analysis
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "API statistics retrieved",
     *   "data": {
     *     "dataProvider": "NewsAPI + Flask NLP",
     *     "features": ["Stock sentiment", "Market sentiment", "Trending stocks"],
     *     "modelType": "PLACEHOLDER_NLP",
     *     "cacheTimeout": "5 minutes"
     *   }
     * }
     */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getApiStats() {
        try {
            Map<String, Object> stats = new HashMap<>();
            stats.put("dataProvider", "NewsAPI + Flask NLP");
            stats.put("features", new String[]{
                    "Stock sentiment from latest news",
                    "Overall market sentiment",
                    "Individual article analysis",
                    "Trending stocks by sentiment",
                    "Batch analysis",
                    "Sentiment history"
            });
            stats.put("modelType", "PLACEHOLDER_NLP");
            stats.put("sentimentRange", "-1.0 (Bearish) to 1.0 (Bullish)");
            stats.put("cacheTimeout", "5 minutes");
            stats.put("newsApiRateLimit", "500 requests/day (free tier)");
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "API statistics retrieved", stats));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving API stats: " + e.getMessage(), null));
        }
    }
}
