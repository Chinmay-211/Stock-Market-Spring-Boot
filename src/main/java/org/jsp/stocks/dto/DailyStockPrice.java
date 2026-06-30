package org.jsp.stocks.dto;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Daily Stock Price Entity (PHASE 2)
 * 
 * Tracks daily stock prices for historical analysis and ML model training
 * Used for:
 * - Historical price tracking
 * - ML model training data
 * - Price trend analysis
 * - Portfolio performance calculation
 */
@Entity
@Table(name = "daily_stock_price")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyStockPrice {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String symbol;
    private String companyName;
    
    private Double open;
    private Double high;
    private Double low;
    private Double close;
    private Double volume;
    private Double adjustedClose;
    
    private LocalDate date;
    private String priceDate;
    
    // Additional fields for analysis
    private Double changePercent;
    private Double movingAverage50;
    private Double movingAverage200;
    
    /**
     * Determine trend based on close vs open
     */
    public String getDailyTrend() {
        if (close > open) return "UP";
        else if (close < open) return "DOWN";
        else return "NEUTRAL";
    }
}
