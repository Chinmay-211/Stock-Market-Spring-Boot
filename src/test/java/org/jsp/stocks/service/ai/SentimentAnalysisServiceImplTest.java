package org.jsp.stocks.service.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.jsp.stocks.dto.SentimentResponse;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

class SentimentAnalysisServiceImplTest {

    @Test
    void analyzeNewsUsesConfiguredAiServiceWhenAvailable() {
        RestTemplate newsRestTemplate = mock(RestTemplate.class);
        RestTemplate aiRestTemplate = mock(RestTemplate.class);
        when(aiRestTemplate.postForObject(eq("http://localhost:5000/sentiment"), any(), eq(String.class)))
                .thenReturn("""
                        {
                          "results": [
                            {
                              "sentiment_score": 0.72,
                              "sentiment_label": "POSITIVE",
                              "confidence": 0.81
                            }
                          ]
                        }
                        """);

        SentimentAnalysisServiceImpl service = new SentimentAnalysisServiceImpl(newsRestTemplate, aiRestTemplate);
        ReflectionTestUtils.setField(service, "aiServiceUrl", "http://localhost:5000");
        ReflectionTestUtils.setField(service, "sentimentEndpoint", "/sentiment");

        SentimentResponse response = service.analyzeNews(
                "Infosys shares rally after strong quarterly profit",
                "The company beat analyst expectations.");

        assertThat(response.getHeadline()).isEqualTo("Infosys shares rally after strong quarterly profit");
        assertThat(response.getSentiment()).isEqualTo("POSITIVE");
        assertThat(response.getSentimentScore()).isEqualTo(0.72);
        assertThat(response.getConfidence()).isEqualTo(0.81);
    }

    @Test
    void impactLevelHandlesMissingSentimentScore() {
        SentimentResponse response = new SentimentResponse();

        assertThat(response.getImpactLevel()).isEqualTo("WEAK");
    }
}
