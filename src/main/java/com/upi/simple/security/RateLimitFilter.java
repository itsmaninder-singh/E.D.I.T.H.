package com.upi.simple.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_REQUESTS_PER_WINDOW = 20;
    private static final long WINDOW_SECONDS = 60;

    private record Bucket(AtomicInteger count, Instant windowStart) {}

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean limited = path.startsWith("/api/auth/login") || path.startsWith("/api/payments");

        if (limited) {
            String clientKey = clientKey(request);
            if (!tryConsume(clientKey)) {
                response.setStatus(429);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"error\":\"RATE_LIMITED\",\"message\":\"Too many requests, slow down\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean tryConsume(String clientKey) {
        Instant now = Instant.now();
        Bucket bucket = buckets.compute(clientKey, (key, existing) -> {
            if (existing == null || existing.windowStart().plusSeconds(WINDOW_SECONDS).isBefore(now)) {
                return new Bucket(new AtomicInteger(1), now);
            }
            existing.count().incrementAndGet();
            return existing;
        });
        return bucket.count().get() <= MAX_REQUESTS_PER_WINDOW;
    }

    private String clientKey(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        return forwardedFor != null ? forwardedFor : request.getRemoteAddr();
    }
}
