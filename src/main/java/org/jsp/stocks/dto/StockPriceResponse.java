package org.jsp.stocks.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/**
 * Stock Price Response DTO (PHASE 2)
 * 
 * Represents real-time stock price data from Alpha Vantage API
 * Fields:
 * - symbol: Stock ticker (e.g., AAPL, TSLA)
 * - price: Current price
 * - change: Price change in absolute value
 * - changePercent: Price change in percentage
 * - previousClose: Previous day closing price
 * - open: Today's opening price
 * - high: Today's highest price
 * - low: Today's lowest price
 * - volume: Trading volume
 * - timestamp: Last update time
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockPriceResponse {
    
    private String symbol;
    private String companyName;
    
    @JsonProperty("price")
    private Double currentPrice;
    
    private Double change;
    
    @JsonProperty("changePercent")
    private Double changePercentage;
    
    private Double open;
    private Double high;
    private Double low;
    private Double volume;
    
    @JsonProperty("lastUpdate")
    private LocalDateTime timestamp;
    
    // Additional fields from Alpha Vantage
    @JsonProperty("marketCap")
    private String marketCap;
    
    @JsonProperty("pe")
    private String peRatio;
    
    @JsonProperty("eps")
    private String eps;
    
    private String currency;
    
    /**
     * Determine trend based on change percentage
     */
    public String getTrend() {
        if (changePercentage != null) {
            if (changePercentage > 0) return "BULLISH";
            else if (changePercentage < 0) return "BEARISH";
            else return "NEUTRAL";
        }
        return "NEUTRAL";
    }
}
