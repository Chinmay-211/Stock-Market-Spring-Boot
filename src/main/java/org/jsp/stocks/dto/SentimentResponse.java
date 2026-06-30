package org.jsp.stocks.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Sentiment Analysis Response DTO (PHASE 4)
 * 
 * Represents market sentiment analysis from news articles
 * Fields:
 * - symbol: Stock ticker
 * - headline: News headline
 * - source: News source
 * - sentiment: Sentiment type (Positive, Negative, Neutral)
 * - positiveScore: Positive sentiment percentage
 * - negativeScore: Negative sentiment percentage
 * - neutralScore: Neutral sentiment percentage
 * - sentimentScore: Overall score (-1 to 1)
 * - published_date: News publication date
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SentimentResponse {
    
    private String symbol;
    private String headline;
    private String source;
    private String url;
    
    private String sentiment;
    
    @JsonProperty("positive_score")
    private Double positiveScore;
    
    @JsonProperty("negative_score")
    private Double negativeScore;
    
    @JsonProperty("neutral_score")
    private Double neutralScore;
    
    @JsonProperty("sentiment_score")
    private Double sentimentScore; // -1 to 1
    
    @JsonProperty("confidence")
    private Double confidence;
    
    @JsonProperty("published_date")
    private String publishedDate;
    
    @JsonProperty("analyzed_date")
    private String analyzedDate;
    
    /**
     * Get sentiment emoji representation
     */
    public String getSentimentEmoji() {
        if ("POSITIVE".equals(sentiment)) return "🟢";
        else if ("NEGATIVE".equals(sentiment)) return "🔴";
        else return "🟡";
    }
    
    /**
     * Get sentiment impact level
     */
    public String getImpactLevel() {
        double score = sentimentScore == null ? 0.0 : Math.abs(sentimentScore);
        if (score > 0.7) return "STRONG";
        else if (score > 0.4) return "MODERATE";
        else return "WEAK";
    }
}
