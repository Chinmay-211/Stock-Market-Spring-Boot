package org.jsp.stocks.service.api;

import org.jsp.stocks.dto.StockPriceResponse;
import java.util.List;

/**
 * Stock API Service Interface (PHASE 2)
 * 
 * Handles integration with external stock price APIs:
 * - Alpha Vantage
 * - Yahoo Finance (can be added)
 * - Real-time price fetching
 * - Historical data retrieval
 * - Caching for performance
 */
public interface StockApiService {
    
    /**
     * Get current stock price from API
     */
    StockPriceResponse getCurrentPrice(String symbol);
    
    /**
     * Get historical prices for date range
     */
    List<StockPriceResponse> getHistoricalPrices(String symbol, int days);
    
    /**
     * Search stocks by query
     */
    List<StockPriceResponse> searchStocks(String query);
    
    /**
     * Get top gainers in market
     */
    List<StockPriceResponse> getTopGainers();
    
    /**
     * Get top losers in market
     */
    List<StockPriceResponse> getTopLosers();
    
    /**
     * Get intraday time series data
     */
    List<StockPriceResponse> getIntradayData(String symbol);
    
    /**
     * Validate if symbol is valid
     */
    boolean isValidSymbol(String symbol);
}
