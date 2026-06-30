package org.jsp.stocks.config;

import java.io.IOException;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
@Order(3)
public class AuditLoggingFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(AuditLoggingFilter.class);
	private static final Set<String> AUDITED_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		filterChain.doFilter(request, response);

		if (!AUDITED_METHODS.contains(request.getMethod())) {
			return;
		}

		HttpSession session = request.getSession(false);
		String actor = "anonymous";
		if (session != null) {
			if (session.getAttribute("admin") != null) {
				actor = "admin";
			} else if (session.getAttribute("user") != null) {
				actor = "user";
			}
		}

		log.info("AUDIT actor={} method={} path={} status={} ip={}",
				actor,
				request.getMethod(),
				request.getRequestURI(),
				response.getStatus(),
				request.getRemoteAddr());
	}
}
