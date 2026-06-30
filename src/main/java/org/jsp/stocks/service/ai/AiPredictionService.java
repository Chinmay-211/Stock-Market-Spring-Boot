package org.jsp.stocks.service.ai;

import org.jsp.stocks.dto.StockPredictionResponse;
import java.util.List;

/**
 * AI Prediction Service Interface (PHASE 3)
 * 
 * Handles ML-based price predictions
 * Integrates with Python Flask AI service
 * 
 * PHASE 3a: Linear Regression Model (70-75% accuracy)
 * PHASE 3b: LSTM Deep Learning (85-90% accuracy)
 */
public interface AiPredictionService {
    
    /**
     * Predict next day stock price
     * Uses last 30 days of data
     */
    StockPredictionResponse predictNextDayPrice(String symbol);
    
    /**
     * Predict next 7 days of prices
     * Uses LSTM model
     */
    List<StockPredictionResponse> predict7DaysPrices(String symbol);
    
    /**
     * Get prediction with custom days
     */
    StockPredictionResponse predictPrice(String symbol, int days);
    
    /**
     * Retrain model with latest data
     */
    void retrainModel();
    
    /**
     * Get model accuracy metrics
     */
    String getModelAccuracy(String symbol);
    
    /**
     * Get prediction confidence for symbol
     */
    Double getConfidenceScore(String symbol);
}
