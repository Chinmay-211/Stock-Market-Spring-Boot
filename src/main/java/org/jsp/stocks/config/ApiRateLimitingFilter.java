package org.jsp.stocks.config;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(1)
public class ApiRateLimitingFilter extends OncePerRequestFilter {

	private final Map<String, RequestWindow> requestWindows = new ConcurrentHashMap<>();

	@Value("${app.api-rate-limit.per-minute:120}")
	private int requestsPerMinute;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (!request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
			filterChain.doFilter(request, response);
			return;
		}

		String key = resolveClientKey(request);
		RequestWindow window = requestWindows.compute(key, (ignored, existing) -> {
			long currentMinute = Instant.now().getEpochSecond() / 60;
			if (existing == null || existing.minute != currentMinute) {
				return new RequestWindow(currentMinute, 1);
			}
			existing.count++;
			return existing;
		});

		if (window.count > requestsPerMinute) {
			response.setStatus(429);
			response.setContentType("application/json");
			response.getWriter().write("{\"success\":false,\"message\":\"API rate limit exceeded\",\"data\":null}");
			return;
		}

		filterChain.doFilter(request, response);
	}

	private String resolveClientKey(HttpServletRequest request) {
		String forwardedFor = request.getHeader("X-Forwarded-For");
		if (forwardedFor != null && !forwardedFor.isBlank()) {
			return forwardedFor.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}

	private static class RequestWindow {
		private final long minute;
		private int count;

		private RequestWindow(long minute, int count) {
			this.minute = minute;
			this.count = count;
		}
	}
}
