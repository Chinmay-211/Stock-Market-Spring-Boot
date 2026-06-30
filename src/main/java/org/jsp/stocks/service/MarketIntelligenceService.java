package org.jsp.stocks.service;

import java.util.List;

import org.jsp.stocks.dto.StockRecommendationResponse;

public interface MarketIntelligenceService {

	List<StockRecommendationResponse> getTopMovers(int limit);

	List<StockRecommendationResponse> getRecommendedStocks(int limit);

	StockRecommendationResponse buildStockInsight(String ticker);
}
