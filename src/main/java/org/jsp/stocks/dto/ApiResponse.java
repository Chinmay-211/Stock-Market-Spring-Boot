package org.jsp.stocks.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Standard API Response Wrapper (PHASE 1)
 * 
 * Wraps all API responses with consistent structure:
 * - Success/Failure status
 * - Data payload
 * - Error messages
 * - Timestamp
 * 
 * Usage:
 * ApiResponse<StockPriceResponse> response = new ApiResponse<>(
 *     true, 
 *     "Stock data retrieved", 
 *     stockData, 
 *     null
 * );
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApiResponse<T> {
    
    private boolean success;
    private String message;
    private T data;
    private String error;
    private long timestamp;
    
    /**
     * Success response constructor
     */
    public ApiResponse(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }
    
    /**
     * Error response constructor
     */
    public ApiResponse(String error, T data) {
        this.success = false;
        this.error = error;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }
}
