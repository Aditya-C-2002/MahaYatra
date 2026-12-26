package com.mahayatra.notification;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * Validates X-Internal-Key header on /api/notifications/** using constant-time comparison
 * so only the main MahaYatra application can trigger email delivery.
 */
@Component
public class InternalApiKeyFilter extends OncePerRequestFilter {

    private static final String HEADER_NAME = "X-Internal-Key";

    private final String configuredKey;
    private final boolean prodMode;

    public InternalApiKeyFilter(
            @Value("${app.internal-auth.api-key:}") String configuredKey,
            Environment environment) {
        this.configuredKey = configuredKey == null ? "" : configuredKey.trim();
        this.prodMode = Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/api/notifications")) {
            filterChain.doFilter(request, response);
            return;
        }

        if (configuredKey.isBlank()) {
            if (!prodMode) {
                filterChain.doFilter(request, response);
                return;
            }
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"INTERNAL_API_KEY is not configured.\"}");
            return;
        }

        String provided = request.getHeader(HEADER_NAME);
        if (provided == null || provided.isBlank()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Missing X-Internal-Key header.\"}");
            return;
        }

        byte[] expectedBytes = configuredKey.getBytes(StandardCharsets.UTF_8);
        byte[] actualBytes = provided.trim().getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedBytes, actualBytes)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Invalid X-Internal-Key.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
