package org.jsp.stocks.controller.api;

import java.util.List;

import org.jsp.stocks.dto.ApiResponse;
import org.jsp.stocks.dto.StockRecommendationResponse;
import org.jsp.stocks.service.MarketIntelligenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/market")
public class MarketIntelligenceController {

	@Autowired
	private MarketIntelligenceService marketIntelligenceService;

	@GetMapping("/movers")
	public ResponseEntity<ApiResponse<List<StockRecommendationResponse>>> getTopMovers(
			@RequestParam(defaultValue = "5") int limit) {
		List<StockRecommendationResponse> movers = marketIntelligenceService.getTopMovers(limit);
		return ResponseEntity.ok(new ApiResponse<>(true, "Top movers retrieved successfully", movers));
	}

	@GetMapping("/recommendations")
	public ResponseEntity<ApiResponse<List<StockRecommendationResponse>>> getRecommendations(
			@RequestParam(defaultValue = "5") int limit) {
		List<StockRecommendationResponse> recommendations = marketIntelligenceService.getRecommendedStocks(limit);
		return ResponseEntity.ok(new ApiResponse<>(true, "Recommended stocks retrieved successfully", recommendations));
	}

	@GetMapping("/insight/{ticker}")
	public ResponseEntity<ApiResponse<StockRecommendationResponse>> getStockInsight(@PathVariable String ticker) {
		try {
			StockRecommendationResponse insight = marketIntelligenceService.buildStockInsight(ticker);
			return ResponseEntity.ok(new ApiResponse<>(true, "Stock insight retrieved successfully", insight));
		} catch (IllegalArgumentException ex) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(new ApiResponse<>(false, ex.getMessage(), null));
		}
	}
}
