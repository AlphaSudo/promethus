package com.prometheus.account.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;

/**
 * Audit logging filter — logs every request with:
 * - User ID (from JWT subject)
 * - Client IP address
 * - HTTP method + URI
 * - Response status
 * - Duration (ms)
 *
 * Uses SLF4j MDC so user context is available in all downstream log lines.
 * Skips health/actuator endpoints to reduce noise.
 */
@Component
public class AuditLogFilter extends OncePerRequestFilter {

    private static final Logger audit = LoggerFactory.getLogger("AUDIT");

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String uri = request.getRequestURI();

        // Skip noisy endpoints
        if (uri.startsWith("/actuator") || uri.startsWith("/swagger") || uri.startsWith("/api-docs")) {
            filterChain.doFilter(request, response);
            return;
        }

        long startTime = System.currentTimeMillis();
        String clientIp = extractClientIp(request);
        String userId = "anonymous";

        try {
            // Populate MDC for structured logging context
            MDC.put("clientIp", clientIp);
            MDC.put("requestUri", uri);
            MDC.put("httpMethod", request.getMethod());

            filterChain.doFilter(request, response);

            // Extract user ID after the filter chain (JWT is parsed by then)
            userId = extractUserId();
            MDC.put("userId", userId);

            long duration = System.currentTimeMillis() - startTime;

            audit.info("AUDIT | user={} | ip={} | {} {} | status={} | {}ms",
                    userId, clientIp, request.getMethod(), uri,
                    response.getStatus(), duration);

        } finally {
            MDC.clear();
        }
    }

    private String extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return "anonymous";
    }

    /**
     * Extract real client IP, respecting X-Forwarded-For header
     * set by ingress/load-balancers.
     */
    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            // Take the first IP (original client)
            return xff.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
