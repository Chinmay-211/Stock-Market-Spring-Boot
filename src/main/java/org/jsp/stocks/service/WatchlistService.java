package org.jsp.stocks.service;

import java.util.List;

import org.jsp.stocks.dto.StockRecommendationResponse;
import org.jsp.stocks.dto.User;

public interface WatchlistService {

	List<StockRecommendationResponse> getWatchlist(User user);

	StockRecommendationResponse addToWatchlist(User user, String ticker);

	void removeFromWatchlist(User user, String ticker);
}
