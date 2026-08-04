package com.portfolio.resumematch.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate-limits the /api/analyze endpoint per client IP.
 * This isn't just a checkbox feature here - every call to /api/analyze triggers
 * real embedding + LLM API costs, so unbounded traffic is a real financial risk,
 * not just an abstract "best practice."
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final Map<String, Bucket> bucketsByIp = new ConcurrentHashMap<>();
    private final int requestsPerHour;

    public RateLimitFilter(@Value("${rate-limit.analyze-requests-per-hour}") int requestsPerHour) {
        this.requestsPerHour = requestsPerHour;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {

        if (!"/api/analyze".equals(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = request.getRemoteAddr();
        Bucket bucket = bucketsByIp.computeIfAbsent(clientIp, ip -> newBucket());

        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
        } else {
            response.setStatus(429); // Too Many Requests
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"error\":\"Rate limit exceeded. Try again later.\"}"
            );
        }
    }

    private Bucket newBucket() {
        Bandwidth limit = Bandwidth.classic(requestsPerHour,
                io.github.bucket4j.Refill.intervally(requestsPerHour, Duration.ofHours(1)));
        return Bucket.builder().addLimit(limit).build();
    }
}
