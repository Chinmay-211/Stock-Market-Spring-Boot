package org.jsp.stocks.repository;

import org.jsp.stocks.dto.DailyStockPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Daily Stock Price Repository (PHASE 2)
 * 
 * Handles database operations for daily stock price data
 */
@Repository
public interface DailyStockPriceRepository extends JpaRepository<DailyStockPrice, Long> {
    
    /**
     * Find latest price for a specific stock
     */
    Optional<DailyStockPrice> findTopBySymbolOrderByDateDesc(String symbol);
    
    /**
     * Find prices for a specific date range
     */
    List<DailyStockPrice> findBySymbolAndDateBetweenOrderByDateDesc(
            String symbol, LocalDate startDate, LocalDate endDate);
    
    /**
     * Find all prices for a specific stock ordered by date
     */
    List<DailyStockPrice> findBySymbolOrderByDateDesc(String symbol);
    
    /**
     * Find last N days of prices for a stock
     */
    @Query(value = "SELECT * FROM daily_stock_price WHERE symbol = :symbol " +
            "ORDER BY date DESC LIMIT :days", nativeQuery = true)
    List<DailyStockPrice> findLastNDaysPrices(@Param("symbol") String symbol, @Param("days") int days);
    
    /**
     * Find prices for specific date
     */
    List<DailyStockPrice> findBySymbolAndDate(String symbol, LocalDate date);
    
    /**
     * Check if price exists for symbol on date
     */
    boolean existsBySymbolAndDate(String symbol, LocalDate date);
    
    /**
     * Find all unique symbols
     */
    @Query("SELECT DISTINCT d.symbol FROM DailyStockPrice d")
    List<String> findAllUniqueSymbols();
}
