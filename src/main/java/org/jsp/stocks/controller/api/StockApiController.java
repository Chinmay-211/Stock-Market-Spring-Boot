package org.jsp.stocks.controller.api;

import org.jsp.stocks.dto.ApiResponse;
import org.jsp.stocks.dto.StockPriceResponse;
import org.jsp.stocks.service.api.StockApiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Stock API Controller (PHASE 2)
 * 
 * Provides REST API endpoints for real-time stock data
 * 
 * Endpoints:
 * - GET /api/stocks/price?symbol=AAPL - Get current price
 * - GET /api/stocks/search?query=Apple - Search stocks
 * - GET /api/stocks/history?symbol=AAPL&days=30 - Historical prices
 * - GET /api/stocks/gainers - Top gainers
 * - GET /api/stocks/losers - Top losers
 * - GET /api/stocks/intraday?symbol=AAPL - Intraday data
 * - GET /api/stocks/validate?symbol=AAPL - Validate symbol
 */
@RestController
@RequestMapping("/api/stocks")
public class StockApiController {
    
    @Autowired
    private StockApiService stockApiService;
    
    /**
     * Get current stock price
     * 
     * Query Parameters:
     * - symbol (required): Stock ticker symbol (e.g., AAPL, TSLA)
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Current price retrieved successfully",
     *   "data": {
     *     "symbol": "AAPL",
     *     "currentPrice": 150.25,
     *     "change": 2.5,
     *     "changePercentage": 1.69,
     *     "trend": "BULLISH"
     *   }
     * }
     */
    @GetMapping("/price")
    public ResponseEntity<ApiResponse<StockPriceResponse>> getCurrentPrice(
            @RequestParam String symbol) {
        try {
            if (symbol == null || symbol.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Symbol parameter is required", null));
            }
            
            StockPriceResponse response = stockApiService.getCurrentPrice(symbol);
            
            if (response == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, "Stock symbol not found: " + symbol, null));
            }
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Current price retrieved successfully", response));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving price: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get historical prices
     * 
     * Query Parameters:
     * - symbol (required): Stock ticker symbol
     * - days (optional, default=30): Number of days to fetch
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Historical prices retrieved successfully",
     *   "data": [
     *     {
     *       "symbol": "AAPL",
     *       "currentPrice": 150.25,
     *       "open": 149.5,
     *       "high": 151.0,
     *       "low": 149.0
     *     }
     *   ]
     * }
     */
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<StockPriceResponse>>> getHistoricalPrices(
            @RequestParam String symbol,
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
            
            List<StockPriceResponse> prices = stockApiService.getHistoricalPrices(symbol, days);
            
            if (prices.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, "No historical data found for: " + symbol, null));
            }
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Historical prices retrieved successfully", prices));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving historical prices: " + e.getMessage(), null));
        }
    }
    
    /**
     * Search stocks by query
     * 
     * Query Parameters:
     * - query (required): Search query (company name or symbol)
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Search completed successfully",
     *   "data": [
     *     {
     *       "symbol": "AAPL",
     *       "companyName": "Apple Inc."
     *     }
     *   ]
     * }
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<StockPriceResponse>>> searchStocks(
            @RequestParam String query) {
        try {
            if (query == null || query.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Query parameter is required", null));
            }
            
            if (query.length() < 1) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Query must be at least 1 character", null));
            }
            
            List<StockPriceResponse> results = stockApiService.searchStocks(query);
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Search completed successfully", results));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error searching stocks: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get top gainers in market
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Top gainers retrieved successfully",
     *   "data": [
     *     {
     *       "symbol": "TSLA",
     *       "changePercentage": 5.23
     *     }
     *   ]
     * }
     */
    @GetMapping("/gainers")
    public ResponseEntity<ApiResponse<List<StockPriceResponse>>> getTopGainers() {
        try {
            List<StockPriceResponse> gainers = stockApiService.getTopGainers();
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Top gainers retrieved successfully", gainers));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving top gainers: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get top losers in market
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Top losers retrieved successfully",
     *   "data": [
     *     {
     *       "symbol": "GME",
     *       "changePercentage": -3.45
     *     }
     *   ]
     * }
     */
    @GetMapping("/losers")
    public ResponseEntity<ApiResponse<List<StockPriceResponse>>> getTopLosers() {
        try {
            List<StockPriceResponse> losers = stockApiService.getTopLosers();
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Top losers retrieved successfully", losers));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving top losers: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get intraday time series data (1-minute intervals)
     * 
     * Query Parameters:
     * - symbol (required): Stock ticker symbol
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Intraday data retrieved successfully",
     *   "data": [
     *     {
     *       "symbol": "AAPL",
     *       "currentPrice": 150.25,
     *       "volume": 1000000
     *     }
     *   ]
     * }
     */
    @GetMapping("/intraday")
    public ResponseEntity<ApiResponse<List<StockPriceResponse>>> getIntradayData(
            @RequestParam String symbol) {
        try {
            if (symbol == null || symbol.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Symbol parameter is required", null));
            }
            
            List<StockPriceResponse> data = stockApiService.getIntradayData(symbol);
            
            if (data.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new ApiResponse<>(false, "No intraday data found for: " + symbol, null));
            }
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "Intraday data retrieved successfully", data));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving intraday data: " + e.getMessage(), null));
        }
    }
    
    /**
     * Validate if a stock symbol is valid
     * 
     * Query Parameters:
     * - symbol (required): Stock ticker symbol to validate
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "Symbol validation completed",
     *   "data": {
     *     "symbol": "AAPL",
     *     "isValid": true
     *   }
     * }
     */
    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> validateSymbol(
            @RequestParam String symbol) {
        try {
            if (symbol == null || symbol.trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(new ApiResponse<>(false, "Symbol parameter is required", null));
            }
            
            boolean isValid = stockApiService.isValidSymbol(symbol);
            
            Map<String, Object> data = new HashMap<>();
            data.put("symbol", symbol.toUpperCase());
            data.put("isValid", isValid);
            
            String message = isValid ? "Symbol is valid" : "Symbol is not valid";
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, message, data));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error validating symbol: " + e.getMessage(), null));
        }
    }
    
    /**
     * Get API statistics and usage information
     * 
     * Response:
     * {
     *   "success": true,
     *   "message": "API statistics retrieved",
     *   "data": {
     *     "apiProvider": "Alpha Vantage",
     *     "cachedEndpoints": 4,
     *     "features": ["Real-time prices", "Historical data", "Search", "Market movers"]
     *   }
     * }
     */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getApiStats() {
        try {
            Map<String, Object> stats = new HashMap<>();
            stats.put("apiProvider", "Alpha Vantage");
            stats.put("cachedEndpoints", 4);
            stats.put("features", new String[]{
                    "Real-time prices",
                    "Historical data (up to 20 years)",
                    "Stock search",
                    "Top gainers/losers",
                    "Intraday data (1-minute intervals)"
            });
            stats.put("rateLimit", "5 calls/min (free tier)");
            stats.put("cacheTimeout", "5 minutes");
            
            return ResponseEntity.ok(
                    new ApiResponse<>(true, "API statistics retrieved", stats));
                    
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>(false, "Error retrieving API stats: " + e.getMessage(), null));
        }
    }
}
