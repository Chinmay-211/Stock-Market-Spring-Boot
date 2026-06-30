package org.jsp.stocks.service.ai;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.jsp.stocks.dto.AiPredictionRequest;
import org.jsp.stocks.dto.DailyStockPrice;
import org.jsp.stocks.dto.PredictionHistoryPoint;
import org.jsp.stocks.dto.Stock;
import org.jsp.stocks.dto.StockPredictionResponse;
import org.jsp.stocks.repository.DailyStockPriceRepository;
import org.jsp.stocks.repository.StockRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class AiPredictionServiceImpl implements AiPredictionService {

    private static final Logger log = LoggerFactory.getLogger(AiPredictionServiceImpl.class);

    private final RestTemplate aiServiceRestTemplate;
    private final DailyStockPriceRepository dailyStockPriceRepository;
    private final StockRepository stockRepository;

    @Value("${ai.service.url}")
    private String aiServiceUrl;

    @Value("${ai.service.predict.endpoint:/predict}")
    private String aiPredictEndpoint;

    @Value("${ai.service.retrain.endpoint:/retrain}")
    private String aiRetrainEndpoint;

    public AiPredictionServiceImpl(
            @Qualifier("aiServiceRestTemplate") RestTemplate aiServiceRestTemplate,
            DailyStockPriceRepository dailyStockPriceRepository,
            StockRepository stockRepository) {
        this.aiServiceRestTemplate = aiServiceRestTemplate;
        this.dailyStockPriceRepository = dailyStockPriceRepository;
        this.stockRepository = stockRepository;
    }

    @Override
    public StockPredictionResponse predictNextDayPrice(String symbol) {
        return predictPrice(symbol, 1);
    }

    @Override
    public List<StockPredictionResponse> predict7DaysPrices(String symbol) {
        List<StockPredictionResponse> predictions = new ArrayList<>();
        for (int day = 1; day <= 7; day++) {
            predictions.add(predictPrice(symbol, day));
        }
        return predictions;
    }

    @Override
    public StockPredictionResponse predictPrice(String symbol, int days) {
        if (days < 1) {
            throw new IllegalArgumentException("Prediction days must be at least 1");
        }

        String normalizedSymbol = symbol.toUpperCase();
        Stock stock = stockRepository.findById(normalizedSymbol)
                .orElseThrow(() -> new IllegalArgumentException("Stock not found for symbol: " + normalizedSymbol));

        AiPredictionRequest request = buildPredictionRequest(stock, days);

        try {
            StockPredictionResponse response = aiServiceRestTemplate.postForObject(
                    aiServiceUrl + aiPredictEndpoint,
                    request,
                    StockPredictionResponse.class);

            if (response != null && response.getPredictedPrice() != null) {
                return enrichPrediction(response, stock, days);
            }
        } catch (Exception ex) {
            log.warn("AI service unavailable for {}: {}", normalizedSymbol, ex.getMessage());
            return buildFallbackPrediction(stock, request.getHistory(), days,
                    "AI service unavailable. Using Spring fallback prediction.");
        }

        return buildFallbackPrediction(stock, request.getHistory(), days,
                "AI service returned an empty prediction. Using Spring fallback prediction.");
    }

    @Override
    public void retrainModel() {
        try {
            aiServiceRestTemplate.postForLocation(aiServiceUrl + aiRetrainEndpoint, null);
        } catch (Exception ex) {
            log.warn("Unable to trigger AI retraining: {}", ex.getMessage());
        }
    }

    @Override
    public String getModelAccuracy(String symbol) {
        StockPredictionResponse prediction = predictNextDayPrice(symbol);
        return prediction.getModelType() + " | Confidence: " + prediction.getConfidenceScore() + "%";
    }

    @Override
    public Double getConfidenceScore(String symbol) {
        return predictNextDayPrice(symbol).getConfidenceScore();
    }

    private AiPredictionRequest buildPredictionRequest(Stock stock, int days) {
        List<PredictionHistoryPoint> history = dailyStockPriceRepository.findLastNDaysPrices(stock.getTicker(), 30).stream()
                .sorted(Comparator.comparing(DailyStockPrice::getDate))
                .map(this::toHistoryPoint)
                .toList();

        if (history.size() < 5) {
            history = buildSyntheticHistory(stock);
        }

        return AiPredictionRequest.builder()
                .symbol(stock.getTicker())
                .days(days)
                .currentPrice(stock.getPrice())
                .history(history)
                .build();
    }

    private PredictionHistoryPoint toHistoryPoint(DailyStockPrice dailyPrice) {
        return PredictionHistoryPoint.builder()
                .date(dailyPrice.getDate() != null ? dailyPrice.getDate().toString() : dailyPrice.getPriceDate())
                .open(dailyPrice.getOpen())
                .high(dailyPrice.getHigh())
                .low(dailyPrice.getLow())
                .close(dailyPrice.getClose())
                .volume(dailyPrice.getVolume())
                .build();
    }

    private List<PredictionHistoryPoint> buildSyntheticHistory(Stock stock) {
        List<PredictionHistoryPoint> history = new ArrayList<>();
        double currentPrice = stock.getPrice();
        double dailyDrift = stock.getChanges() / 100.0 / 10.0;

        for (int daysAgo = 10; daysAgo >= 1; daysAgo--) {
            double factor = 1 - (dailyDrift * daysAgo);
            double close = currentPrice * (factor <= 0 ? 1 : factor);
            double open = close * (1 - (dailyDrift / 2.0));
            double high = Math.max(open, close) * 1.01;
            double low = Math.min(open, close) * 0.99;

            history.add(PredictionHistoryPoint.builder()
                    .date(LocalDate.now().minusDays(daysAgo).toString())
                    .open(round(open))
                    .high(round(high))
                    .low(round(low))
                    .close(round(close))
                    .volume(stock.getQuantity())
                    .build());
        }
        return history;
    }

    private StockPredictionResponse enrichPrediction(StockPredictionResponse prediction, Stock stock, int days) {
        if (prediction.getSymbol() == null || prediction.getSymbol().isBlank()) {
            prediction.setSymbol(stock.getTicker());
        }
        if (prediction.getCurrentPrice() == null) {
            prediction.setCurrentPrice(stock.getPrice());
        }
        if (prediction.getPriceChangePredicted() == null && prediction.getPredictedPrice() != null) {
            prediction.setPriceChangePredicted(round(prediction.getPredictedPrice() - prediction.getCurrentPrice()));
        }
        if (prediction.getPercentageChange() == null && prediction.getPredictedPrice() != null
                && prediction.getCurrentPrice() != null && prediction.getCurrentPrice() != 0) {
            prediction.setPercentageChange(round(
                    ((prediction.getPredictedPrice() - prediction.getCurrentPrice()) / prediction.getCurrentPrice()) * 100));
        }
        if (prediction.getTrend() == null || prediction.getTrend().isBlank()) {
            prediction.setTrend(resolveTrend(prediction.getPriceChangePredicted()));
        }
        if (prediction.getRecommendation() == null || prediction.getRecommendation().isBlank()) {
            prediction.setRecommendation(resolveRecommendation(prediction.getTrend(), prediction.getConfidenceScore()));
        }
        if (prediction.getModelType() == null || prediction.getModelType().isBlank()) {
            prediction.setModelType("FLASK_LINEAR_REGRESSION");
        }
        if (prediction.getPredictionDate() == null || prediction.getPredictionDate().isBlank()) {
            prediction.setPredictionDate(LocalDate.now().plusDays(days).toString());
        }
        if (prediction.getAnalysis() == null || prediction.getAnalysis().isBlank()) {
            prediction.setAnalysis("Prediction generated from stored historical price data.");
        }
        return prediction;
    }

    private StockPredictionResponse buildFallbackPrediction(
            Stock stock,
            List<PredictionHistoryPoint> history,
            int days,
            String analysis) {
        List<Double> closes = history.stream()
                .map(PredictionHistoryPoint::getClose)
                .filter(value -> value != null)
                .toList();

        double predictedPrice = calculateLinearProjection(closes, stock.getPrice(), days);
        double change = round(predictedPrice - stock.getPrice());
        double percentage = stock.getPrice() == 0 ? 0 : round((change / stock.getPrice()) * 100);
        double confidence = round(Math.max(45, Math.min(82, 52 + (closes.size() * 2.5) - Math.abs(percentage))));
        String trend = resolveTrend(change);

        return StockPredictionResponse.builder()
                .symbol(stock.getTicker())
                .currentPrice(stock.getPrice())
                .predictedPrice(round(predictedPrice))
                .confidenceScore(confidence)
                .trend(trend)
                .recommendation(resolveRecommendation(trend, confidence))
                .priceChangePredicted(change)
                .percentageChange(percentage)
                .modelType("SPRING_TREND_FALLBACK")
                .predictionDate(LocalDate.now().plusDays(days).toString())
                .analysis(analysis)
                .build();
    }

    private double calculateLinearProjection(List<Double> closes, double currentPrice, int days) {
        if (closes.isEmpty()) {
            return currentPrice;
        }
        if (closes.size() == 1) {
            return closes.get(0);
        }

        int size = closes.size();
        double sumX = 0;
        double sumY = 0;
        double sumXY = 0;
        double sumXX = 0;

        for (int i = 0; i < size; i++) {
            double x = i;
            double y = closes.get(i);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumXX += x * x;
        }

        double denominator = (size * sumXX) - (sumX * sumX);
        if (denominator == 0) {
            return closes.get(size - 1);
        }

        double slope = ((size * sumXY) - (sumX * sumY)) / denominator;
        double intercept = (sumY - (slope * sumX)) / size;
        double nextX = (size - 1) + days;
        double predicted = intercept + (slope * nextX);
        return Math.max(1.0, predicted);
    }

    private String resolveTrend(Double change) {
        if (change == null) {
            return "NEUTRAL";
        }
        if (change > 0.5) {
            return "BULLISH";
        }
        if (change < -0.5) {
            return "BEARISH";
        }
        return "NEUTRAL";
    }

    private String resolveRecommendation(String trend, Double confidence) {
        double safeConfidence = confidence == null ? 50 : confidence;
        if ("BULLISH".equals(trend) && safeConfidence >= 70) {
            return "BUY";
        }
        if ("BEARISH".equals(trend) && safeConfidence >= 70) {
            return "SELL";
        }
        return "HOLD";
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
