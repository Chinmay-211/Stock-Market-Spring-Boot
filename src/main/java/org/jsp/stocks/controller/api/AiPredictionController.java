package org.jsp.stocks.controller.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jsp.stocks.dto.ApiResponse;
import org.jsp.stocks.dto.DailyStockPrice;
import org.jsp.stocks.dto.StockRecommendationResponse;
import org.jsp.stocks.repository.DailyStockPriceRepository;
import org.jsp.stocks.service.MarketIntelligenceService;
import org.jsp.stocks.dto.StockPredictionResponse;
import org.jsp.stocks.service.ai.AiPredictionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiPredictionController {

    private final AiPredictionService aiPredictionService;
    private final MarketIntelligenceService marketIntelligenceService;
    private final DailyStockPriceRepository dailyStockPriceRepository;

    public AiPredictionController(
            AiPredictionService aiPredictionService,
            MarketIntelligenceService marketIntelligenceService,
            DailyStockPriceRepository dailyStockPriceRepository) {
        this.aiPredictionService = aiPredictionService;
        this.marketIntelligenceService = marketIntelligenceService;
        this.dailyStockPriceRepository = dailyStockPriceRepository;
    }

    @GetMapping("/predict/{symbol}")
    public ResponseEntity<ApiResponse<StockPredictionResponse>> predictPrice(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "1") int days) {
        try {
            StockPredictionResponse prediction = aiPredictionService.predictPrice(symbol, days);
            return ResponseEntity.ok(new ApiResponse<>(true, "Prediction generated successfully", prediction));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(ex.getMessage(), null));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>("Unable to generate prediction", null));
        }
    }

    @GetMapping("/predict/{symbol}/week")
    public ResponseEntity<ApiResponse<List<StockPredictionResponse>>> predictWeek(@PathVariable String symbol) {
        try {
            List<StockPredictionResponse> predictions = aiPredictionService.predict7DaysPrices(symbol);
            return ResponseEntity.ok(new ApiResponse<>(true, "7-day prediction generated successfully", predictions));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(ex.getMessage(), null));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ApiResponse<>("Unable to generate weekly prediction", null));
        }
    }

    @GetMapping("/confidence/{symbol}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getConfidence(@PathVariable String symbol) {
        try {
            Double confidence = aiPredictionService.getConfidenceScore(symbol);
            Map<String, Object> data = new HashMap<>();
            data.put("symbol", symbol.toUpperCase());
            data.put("confidence", confidence);
            return ResponseEntity.ok(new ApiResponse<>(true, "Confidence score retrieved successfully", data));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(ex.getMessage(), null));
        }
    }

    @GetMapping("/accuracy/{symbol}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAccuracy(@PathVariable String symbol) {
        try {
            String accuracy = aiPredictionService.getModelAccuracy(symbol);
            Map<String, Object> data = new HashMap<>();
            data.put("symbol", symbol.toUpperCase());
            data.put("accuracy", accuracy);
            return ResponseEntity.ok(new ApiResponse<>(true, "Model accuracy retrieved successfully", data));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(ex.getMessage(), null));
        }
    }

    @PostMapping("/retrain")
    public ResponseEntity<ApiResponse<Map<String, String>>> retrainModel() {
        aiPredictionService.retrainModel();
        Map<String, String> data = new HashMap<>();
        data.put("status", "accepted");
        data.put("message", "Retraining request sent to AI service");
        return ResponseEntity.accepted().body(new ApiResponse<>(true, "Retraining triggered", data));
    }

    @GetMapping("/recommendation")
    public ResponseEntity<ApiResponse<StockRecommendationResponse>> getRecommendation(@RequestParam String symbol) {
        try {
            StockRecommendationResponse recommendation = marketIntelligenceService.buildStockInsight(symbol);
            return ResponseEntity.ok(new ApiResponse<>(true, "AI recommendation generated successfully", recommendation));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiResponse<>(ex.getMessage(), null));
        }
    }

    @GetMapping("/patterns")
    public ResponseEntity<ApiResponse<Map<String, Object>>> detectPatterns(@RequestParam String symbol) {
        List<DailyStockPrice> history = dailyStockPriceRepository.findLastNDaysPrices(symbol.toUpperCase(), 20);
        Map<String, Object> data = new HashMap<>();
        data.put("symbol", symbol.toUpperCase());
        data.put("samples", history.size());
        data.put("pattern", resolvePattern(history));
        data.put("signal", resolvePatternSignal(history));
        data.put("confidence", calculatePatternConfidence(history));
        return ResponseEntity.ok(new ApiResponse<>(true, "Pattern analysis completed", data));
    }

    @GetMapping("/anomalies")
    public ResponseEntity<ApiResponse<Map<String, Object>>> detectAnomalies(@RequestParam String symbol) {
        List<DailyStockPrice> history = dailyStockPriceRepository.findLastNDaysPrices(symbol.toUpperCase(), 20);
        Map<String, Object> data = new HashMap<>();
        data.put("symbol", symbol.toUpperCase());
        data.put("samples", history.size());
        data.put("volumeSpike", hasVolumeSpike(history));
        data.put("priceAnomaly", hasPriceAnomaly(history));
        data.put("summary", buildAnomalySummary(history));
        return ResponseEntity.ok(new ApiResponse<>(true, "Anomaly analysis completed", data));
    }

    private String resolvePattern(List<DailyStockPrice> history) {
        if (history.size() < 5) {
            return "INSUFFICIENT_HISTORY";
        }

        long upDays = history.stream().limit(5)
                .filter(day -> day.getClose() != null && day.getOpen() != null && day.getClose() > day.getOpen())
                .count();
        long downDays = history.stream().limit(5)
                .filter(day -> day.getClose() != null && day.getOpen() != null && day.getClose() < day.getOpen())
                .count();

        if (upDays >= 4) {
            return "BULLISH_CONTINUATION";
        }
        if (downDays >= 4) {
            return "BEARISH_CONTINUATION";
        }
        if (isBreakout(history)) {
            return "PRICE_BREAKOUT";
        }
        return "SIDEWAYS_CONSOLIDATION";
    }

    private String resolvePatternSignal(List<DailyStockPrice> history) {
        String pattern = resolvePattern(history);
        if (pattern.startsWith("BULLISH") || "PRICE_BREAKOUT".equals(pattern)) {
            return "WATCH_BUY";
        }
        if (pattern.startsWith("BEARISH")) {
            return "WATCH_SELL";
        }
        return "HOLD";
    }

    private double calculatePatternConfidence(List<DailyStockPrice> history) {
        if (history.size() < 5) {
            return 35.0;
        }
        return Math.min(85.0, 45.0 + (history.size() * 2.0));
    }

    private boolean isBreakout(List<DailyStockPrice> history) {
        if (history.size() < 10 || history.get(0).getClose() == null) {
            return false;
        }
        double latestClose = history.get(0).getClose();
        double recentHigh = history.stream().skip(1)
                .map(DailyStockPrice::getClose)
                .filter(value -> value != null && Double.isFinite(value))
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(latestClose);
        return latestClose > recentHigh * 1.02;
    }

    private boolean hasVolumeSpike(List<DailyStockPrice> history) {
        if (history.size() < 5 || history.get(0).getVolume() == null) {
            return false;
        }
        double latestVolume = history.get(0).getVolume();
        double averageVolume = history.stream().skip(1)
                .map(DailyStockPrice::getVolume)
                .filter(value -> value != null && Double.isFinite(value))
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(latestVolume);
        return averageVolume > 0 && latestVolume > averageVolume * 2;
    }

    private boolean hasPriceAnomaly(List<DailyStockPrice> history) {
        if (history.isEmpty() || history.get(0).getChangePercent() == null) {
            return false;
        }
        return Math.abs(history.get(0).getChangePercent()) >= 8.0;
    }

    private String buildAnomalySummary(List<DailyStockPrice> history) {
        if (history.size() < 5) {
            return "Not enough historical data for reliable anomaly detection.";
        }
        if (hasVolumeSpike(history) && hasPriceAnomaly(history)) {
            return "Unusual volume and price movement detected; review before trading.";
        }
        if (hasVolumeSpike(history)) {
            return "Volume spike detected; watch for confirmation.";
        }
        if (hasPriceAnomaly(history)) {
            return "Large price movement detected; inspect related news and sentiment.";
        }
        return "No major anomaly detected in recent history.";
    }
}
