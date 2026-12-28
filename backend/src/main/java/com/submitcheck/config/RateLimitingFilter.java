package com.submitcheck.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class RateLimitingFilter extends OncePerRequestFilter {

    private final boolean enabled;
    private final int authRpm;
    private final int apiRpm;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimitingFilter(SubmitCheckProperties properties) {
        var sec = properties.security();
        this.enabled = sec == null || sec.rateLimitEnabled();
        this.authRpm = (sec != null && sec.authRequestsPerMinute() > 0) ? sec.authRequestsPerMinute() : 30;
        this.apiRpm = (sec != null && sec.apiRequestsPerMinute() > 0) ? sec.apiRequestsPerMinute() : 180;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!enabled || !request.getRequestURI().startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean isAuth = request.getRequestURI().startsWith("/api/v1/auth/");
        int limit = isAuth ? authRpm : apiRpm;
        String bucketKey = (isAuth ? "auth:" : "api:") + resolveClientIp(request);
        long currentMinute = Instant.now().getEpochSecond() / 60L;

        WindowCounter counter = counters.compute(bucketKey, (k, existing) -> {
            if (existing == null || existing.minuteEpoch != currentMinute) {
                return new WindowCounter(currentMinute, new AtomicInteger(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });

        int remaining = Math.max(0, limit - counter.count.get());
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

        if (counter.count.get() > limit) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("""
                    {"status":429,"error":"Too Many Requests","code":"RATE_LIMIT_EXCEEDED","message":"Too many requests. Please wait a minute and try again."}
                    """);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr() != null ? req.getRemoteAddr() : "unknown";
    }

    private record WindowCounter(long minuteEpoch, AtomicInteger count) {}
}
