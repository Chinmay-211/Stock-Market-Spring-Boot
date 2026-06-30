package org.jsp.stocks.controller.api;

import java.util.List;

import org.jsp.stocks.dto.ApiResponse;
import org.jsp.stocks.dto.StockRecommendationResponse;
import org.jsp.stocks.dto.User;
import org.jsp.stocks.service.WatchlistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/watchlist")
public class WatchlistController {

	@Autowired
	private WatchlistService watchlistService;

	@GetMapping
	public ResponseEntity<ApiResponse<List<StockRecommendationResponse>>> getWatchlist(HttpSession session) {
		User user = getSessionUser(session);
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(new ApiResponse<>(false, "Login required to view watchlist", null));
		}

		return ResponseEntity.ok(new ApiResponse<>(true, "Watchlist retrieved successfully",
				watchlistService.getWatchlist(user)));
	}

	@PostMapping("/{ticker}")
	public ResponseEntity<ApiResponse<StockRecommendationResponse>> addToWatchlist(
			@PathVariable String ticker,
			HttpSession session) {
		User user = getSessionUser(session);
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(new ApiResponse<>(false, "Login required to update watchlist", null));
		}

		try {
			StockRecommendationResponse item = watchlistService.addToWatchlist(user, ticker);
			return ResponseEntity.ok(new ApiResponse<>(true, "Stock added to watchlist", item));
		} catch (IllegalArgumentException ex) {
			return ResponseEntity.badRequest().body(new ApiResponse<>(false, ex.getMessage(), null));
		}
	}

	@DeleteMapping("/{ticker}")
	public ResponseEntity<ApiResponse<String>> removeFromWatchlist(
			@PathVariable String ticker,
			HttpSession session) {
		User user = getSessionUser(session);
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(new ApiResponse<>(false, "Login required to update watchlist", null));
		}

		watchlistService.removeFromWatchlist(user, ticker);
		return ResponseEntity.ok(new ApiResponse<>(true, "Stock removed from watchlist", ticker.toUpperCase()));
	}

	private User getSessionUser(HttpSession session) {
		return (User) session.getAttribute("user");
	}
}
