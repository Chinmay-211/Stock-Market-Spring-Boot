package org.jsp.stocks.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Stock Prediction Response DTO (PHASE 3)
 * 
 * Represents AI-based price prediction from Python ML model
 * Fields:
 * - symbol: Stock ticker
 * - currentPrice: Current market price
 * - predictedPrice: Predicted next day/week price
 * - confidence: Model confidence (0-100%)
 * - trend: Bullish/Bearish/Neutral
 * - recommendation: Buy/Hold/Sell
 * - modelType: Type of model used (Linear Regression, LSTM, etc.)
 * - prediction_date: Prediction timestamp
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockPredictionResponse {
    
    private String symbol;
    
    @JsonProperty("current_price")
    private Double currentPrice;
    
    @JsonProperty("predicted_price")
    private Double predictedPrice;
    
    @JsonProperty("confidence_score")
    private Double confidenceScore;
    
    private String trend;
    private String recommendation;
    
    @JsonProperty("price_change_predicted")
    private Double priceChangePredicted;
    
    @JsonProperty("percentage_change")
    private Double percentageChange;
    
    @JsonProperty("model_type")
    private String modelType;
    
    @JsonProperty("prediction_date")
    private String predictionDate;
    
    private String analysis;
    
    /**
     * Generate investment signal based on prediction
     */
    public String getSignal() {
        if ("BULLISH".equals(trend) && confidenceScore > 70) {
            return "STRONG_BUY";
        } else if ("BULLISH".equals(trend)) {
            return "BUY";
        } else if ("BEARISH".equals(trend) && confidenceScore > 70) {
            return "STRONG_SELL";
        } else if ("BEARISH".equals(trend)) {
            return "SELL";
        }
        return "HOLD";
    }
}
