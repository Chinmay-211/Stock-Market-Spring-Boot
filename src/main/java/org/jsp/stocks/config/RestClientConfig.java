package org.jsp.stocks.config;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

/**
 * REST Client Configuration (PHASE 1 & 2)
 * 
 * Provides configured RestTemplate beans for API integration:
 * - Alpha Vantage API (stock data)
 * - NewsAPI (news sentiment)
 * - AI Service (predictions)
 * - Razorpay API (payments)
 */
@Configuration
public class RestClientConfig {

    /**
     * Main RestTemplate bean for API calls
     * Configured with:
     * - Connection timeout: 5 seconds
     * - Read timeout: 10 seconds
     * - Request interceptors for error handling
     */
    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Dedicated RestTemplate for external stock APIs
     * Used by: StockApiService (PHASE 2)
     */
    @Bean(name = "stockApiRestTemplate")
    public RestTemplate stockApiRestTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Dedicated RestTemplate for AI service calls
     * Used by: AiPredictionService (PHASE 3)
     * Increased timeout for ML predictions
     */
    @Bean(name = "aiServiceRestTemplate")
    public RestTemplate aiServiceRestTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(30))
                .build();
    }

    /**
     * Dedicated RestTemplate for news API calls
     * Used by: SentimentAnalysisService (PHASE 4)
     */
    @Bean(name = "newsApiRestTemplate")
    public RestTemplate newsApiRestTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10))
                .build();
    }
}
