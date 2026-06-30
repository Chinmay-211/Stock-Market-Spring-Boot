package org.jsp.stocks.service.implementation;

import java.time.LocalDateTime;
import java.util.List;

import org.jsp.stocks.dto.StockRecommendationResponse;
import org.jsp.stocks.dto.User;
import org.jsp.stocks.dto.WatchlistItem;
import org.jsp.stocks.repository.StockRepository;
import org.jsp.stocks.repository.WatchlistRepository;
import org.jsp.stocks.service.MarketIntelligenceService;
import org.jsp.stocks.service.WatchlistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class WatchlistServiceImpl implements WatchlistService {

	@Autowired
	private WatchlistRepository watchlistRepository;

	@Autowired
	private StockRepository stockRepository;

	@Autowired
	private MarketIntelligenceService marketIntelligenceService;

	@Override
	public List<StockRecommendationResponse> getWatchlist(User user) {
		return watchlistRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
				.map(item -> marketIntelligenceService.buildStockInsight(item.getTicker()))
				.toList();
	}

	@Override
	public StockRecommendationResponse addToWatchlist(User user, String ticker) {
		String normalizedTicker = normalizeTicker(ticker);
		if (!stockRepository.existsById(normalizedTicker)) {
			throw new IllegalArgumentException("Stock not found for ticker: " + normalizedTicker);
		}

		if (!watchlistRepository.existsByUserIdAndTicker(user.getId(), normalizedTicker)) {
			WatchlistItem item = new WatchlistItem();
			item.setUserId(user.getId());
			item.setTicker(normalizedTicker);
			item.setCreatedAt(LocalDateTime.now());
			watchlistRepository.save(item);
		}

		return marketIntelligenceService.buildStockInsight(normalizedTicker);
	}

	@Override
	public void removeFromWatchlist(User user, String ticker) {
		String normalizedTicker = normalizeTicker(ticker);
		watchlistRepository.findByUserIdAndTicker(user.getId(), normalizedTicker)
				.ifPresent(watchlistRepository::delete);
	}

	private String normalizeTicker(String ticker) {
		if (ticker == null || ticker.isBlank()) {
			throw new IllegalArgumentException("Ticker is required");
		}
		return ticker.trim().toUpperCase();
	}
}
