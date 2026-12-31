package com.schoolvan.tracking.security;

import com.schoolvan.tracking.exception.ApiException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * In-memory sliding-window rate limiter protecting login and OTP endpoints.
 * Replace with Redis-backed rate limiting when scaling horizontally across nodes.
 */
@Service
public class RateLimitService {

    private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    public void checkAllowed(String key, int maxRequestsPerMinute) {
        long now = Instant.now().toEpochMilli();
        long cutoff = now - 60_000L;
        Deque<Long> timestamps = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerMinute) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "RATE_LIMITED",
                        "Too many requests. Please wait a minute and try again."
                );
            }
            timestamps.addLast(now);
        }
    }
}
