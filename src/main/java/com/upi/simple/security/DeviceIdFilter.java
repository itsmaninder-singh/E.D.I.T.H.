package com.upi.simple.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class DeviceIdFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-Device-Id";

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String deviceId = request.getHeader(HEADER);
        if (deviceId != null && !deviceId.isBlank()) {
            DeviceContext.set(deviceId);
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            DeviceContext.clear();
        }
    }
}
