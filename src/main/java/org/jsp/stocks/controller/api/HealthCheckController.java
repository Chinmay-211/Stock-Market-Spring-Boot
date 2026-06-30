package org.jsp.stocks.controller.api;

import org.jsp.stocks.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthCheckController {

	@GetMapping
	public ResponseEntity<ApiResponse<Map<String, Object>>> healthCheck() {
		Map<String, Object> data = new HashMap<>();
		data.put("status", "UP");
		data.put("application", "Stock Market AI Platform");
		data.put("version", "3.0.0");
		data.put("timestamp", System.currentTimeMillis());

		return ResponseEntity.ok(new ApiResponse<>(true, "Application is running", data));
	}

	@GetMapping("/version")
	public ResponseEntity<ApiResponse<Map<String, String>>> getVersion() {
		Map<String, String> data = new HashMap<>();
		data.put("version", "3.0.0");
		data.put("phase", "Phases 1-9 complete");
		data.put("lastUpdated", "2026-05-07");

		return ResponseEntity.ok(new ApiResponse<>(true, "Version information", data));
	}

	@GetMapping("/features")
	public ResponseEntity<ApiResponse<Map<String, Object>>> getFeatures() {
		Map<String, Object> features = new HashMap<>();
		features.put("phase1", "Core security and API foundation complete");
		features.put("phase2", "Real-time stock data layer complete");
		features.put("phase3", "AI prediction engine complete");
		features.put("phase4", "News sentiment analysis complete");
		features.put("phase5", "Portfolio analytics, watchlist, movers, and recommendations complete");
		features.put("phase6", "Thymeleaf dashboard and portfolio UI modernization complete");
		features.put("phase7", "Centralized session authorization hardening complete");
		features.put("phase8", "Docker, compose, production profile, and health checks complete");
		features.put("phase9", "CI workflow and production deployment guide complete");

		return ResponseEntity.ok(new ApiResponse<>(true, "Platform features and phases", features));
	}
}
