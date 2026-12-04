package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.exception.RateLimitExceededException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Per-user sliding-window limiter for the expensive endpoints (/analyze and
 * /versions). GeminiRateLimiter protects the shared Gemini quota globally;
 * this stops one user from monopolising that queue.
 */
@Component
public class UserRateLimiter {

    private static final int SWEEP_THRESHOLD = 1000;

    private final int maxRequests;
    private final long windowMs;
    private final LongSupplier clock;
    private final Map<String, Deque<Long>> hits = new HashMap<>();

    @Autowired
    public UserRateLimiter(@Value("${app.rate-limit.max-requests:10}") int maxRequests,
                           @Value("${app.rate-limit.window-seconds:600}") long windowSeconds) {
        this(maxRequests, windowSeconds * 1000L, System::currentTimeMillis);
    }

    UserRateLimiter(int maxRequests, long windowMs, LongSupplier clock) {
        this.maxRequests = maxRequests;
        this.windowMs = windowMs;
        this.clock = clock;
    }

    /** Records one request for the user, or throws if they are over the limit. */
    public synchronized void check(String userKey) {
        long now = clock.getAsLong();
        if (hits.size() > SWEEP_THRESHOLD) {
            hits.values().removeIf(q -> prune(q, now).isEmpty());
        }

        Deque<Long> window = prune(hits.computeIfAbsent(userKey, k -> new ArrayDeque<>()), now);
        if (window.size() >= maxRequests) {
            long retryAfterMs = windowMs - (now - window.peekFirst());
            long retryAfterSeconds = Math.max(1, (retryAfterMs + 999) / 1000);
            throw new RateLimitExceededException(
                    "You've reached the limit of " + maxRequests + " analyses per "
                            + (windowMs / 60_000) + " minutes. Please try again in "
                            + retryAfterSeconds + " seconds.",
                    retryAfterSeconds);
        }
        window.addLast(now);
    }

    private Deque<Long> prune(Deque<Long> window, long now) {
        while (!window.isEmpty() && now - window.peekFirst() >= windowMs) {
            window.pollFirst();
        }
        return window;
    }
}
