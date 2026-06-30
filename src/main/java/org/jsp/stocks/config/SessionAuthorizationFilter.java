package org.jsp.stocks.config;

import java.io.IOException;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class SessionAuthorizationFilter extends OncePerRequestFilter {

	private static final List<String> ADMIN_PATHS = List.of(
			"/add-stock",
			"/manage-stocks",
			"/delete-stock",
			"/overview");

	private static final List<String> USER_PATHS = List.of(
			"/view-stocks",
			"/wallet",
			"/recharge",
			"/buy-stock",
			"/confirm-buy",
			"/portfolio",
			"/sell",
			"/watchlist",
			"/recommendations",
			"/api/portfolio",
			"/api/watchlist");

	private static final List<String> ADMIN_API_PATHS = List.of(
			"/api/ai/retrain");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String path = normalizePath(request);
		if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || isPublicPath(path)) {
			filterChain.doFilter(request, response);
			return;
		}

		HttpSession session = request.getSession(false);
		boolean hasUser = session != null && session.getAttribute("user") != null;
		boolean hasAdmin = session != null && session.getAttribute("admin") != null;

		if (matches(path, ADMIN_PATHS) || matches(path, ADMIN_API_PATHS)) {
			if (!hasAdmin) {
				reject(request, response, session, "Admin login required", HttpServletResponse.SC_FORBIDDEN);
				return;
			}
		}

		if (matches(path, USER_PATHS) && !hasUser) {
			reject(request, response, session, "Login required", HttpServletResponse.SC_UNAUTHORIZED);
			return;
		}

		filterChain.doFilter(request, response);
	}

	private String normalizePath(HttpServletRequest request) {
		String path = request.getRequestURI();
		String contextPath = request.getContextPath();
		if (contextPath != null && !contextPath.isBlank() && path.startsWith(contextPath)) {
			path = path.substring(contextPath.length());
		}
		return path.isBlank() ? "/" : path;
	}

	private boolean isPublicPath(String path) {
		return path.equals("/")
				|| path.equals("/login")
				|| path.equals("/logout")
				|| path.equals("/register")
				|| path.startsWith("/otp")
				|| path.startsWith("/api/health")
				|| path.startsWith("/api/stocks")
				|| path.startsWith("/api/sentiment")
				|| path.startsWith("/api/market")
				|| path.startsWith("/api/ai/predict")
				|| path.startsWith("/api/ai/confidence")
				|| path.startsWith("/api/ai/accuracy")
				|| path.startsWith("/css/")
				|| path.startsWith("/js/")
				|| path.startsWith("/images/")
				|| path.startsWith("/webjars/");
	}

	private boolean matches(String path, List<String> protectedPaths) {
		return protectedPaths.stream()
				.anyMatch(protectedPath -> path.equals(protectedPath) || path.startsWith(protectedPath + "/"));
	}

	private void reject(HttpServletRequest request, HttpServletResponse response, HttpSession session, String message,
			int status) throws IOException {
		if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
			response.setStatus(status);
			response.setContentType("application/json");
			response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\",\"data\":null}");
			return;
		}

		HttpSession writableSession = session != null ? session : request.getSession(true);
		writableSession.setAttribute("fail", message);
		response.sendRedirect(request.getContextPath() + "/login");
	}
}
