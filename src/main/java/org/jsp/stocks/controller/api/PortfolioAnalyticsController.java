package org.jsp.stocks.controller.api;

import java.util.List;

import org.jsp.stocks.dto.ApiResponse;
import org.jsp.stocks.dto.PortfolioSummaryResponse;
import org.jsp.stocks.dto.PortfolioTradeRecord;
import org.jsp.stocks.dto.User;
import org.jsp.stocks.service.PortfolioAnalyticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioAnalyticsController {

	@Autowired
	private PortfolioAnalyticsService portfolioAnalyticsService;

	@GetMapping("/summary")
	public ResponseEntity<ApiResponse<PortfolioSummaryResponse>> getPortfolioSummary(HttpSession session) {
		User user = (User) session.getAttribute("user");
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(new ApiResponse<>(false, "Login required to view portfolio summary", null));
		}

		PortfolioSummaryResponse summary = portfolioAnalyticsService.buildSummary(user);
		return ResponseEntity.ok(new ApiResponse<>(true, "Portfolio summary retrieved successfully", summary));
	}

	@GetMapping("/risk")
	public ResponseEntity<ApiResponse<PortfolioSummaryResponse>> getPortfolioRisk(HttpSession session) {
		User user = (User) session.getAttribute("user");
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(new ApiResponse<>(false, "Login required to view portfolio risk", null));
		}

		PortfolioSummaryResponse summary = portfolioAnalyticsService.buildSummary(user);
		return ResponseEntity.ok(new ApiResponse<>(true, "Portfolio risk retrieved successfully", summary));
	}

	@GetMapping("/allocation")
	public ResponseEntity<ApiResponse<PortfolioSummaryResponse>> getAllocationAdvice(HttpSession session) {
		User user = (User) session.getAttribute("user");
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(new ApiResponse<>(false, "Login required to view allocation advice", null));
		}

		PortfolioSummaryResponse summary = portfolioAnalyticsService.buildSummary(user);
		return ResponseEntity.ok(new ApiResponse<>(true, "Allocation advice retrieved successfully", summary));
	}

	@GetMapping("/trades")
	public ResponseEntity<ApiResponse<List<PortfolioTradeRecord>>> getCompletedTrades(
			@RequestParam(defaultValue = "0") int days,
			HttpSession session) {
		User user = (User) session.getAttribute("user");
		if (user == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(new ApiResponse<>(false, "Login required to view completed trades", null));
		}

		List<PortfolioTradeRecord> trades = portfolioAnalyticsService.getCompletedTrades(user, days);
		return ResponseEntity.ok(new ApiResponse<>(true, "Completed trades retrieved successfully", trades));
	}
}
