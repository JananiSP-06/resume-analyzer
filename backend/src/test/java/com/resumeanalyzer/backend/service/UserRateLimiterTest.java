package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.exception.RateLimitExceededException;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserRateLimiterTest {

    private final AtomicLong now = new AtomicLong(0L);

    private UserRateLimiter limiter(int max) {
        return new UserRateLimiter(max, 60_000L, now::get);
    }

    @Test
    void allowsUpToTheMaximumThenRejects() {
        UserRateLimiter limiter = limiter(3);

        assertDoesNotThrow(() -> {
            limiter.check("alice");
            limiter.check("alice");
            limiter.check("alice");
        });

        RateLimitExceededException ex =
                assertThrows(RateLimitExceededException.class, () -> limiter.check("alice"));
        assertTrue(ex.getRetryAfterSeconds() >= 1);
    }

    @Test
    void usersAreLimitedIndependently() {
        UserRateLimiter limiter = limiter(1);
        limiter.check("alice");

        assertDoesNotThrow(() -> limiter.check("bob"));
        assertThrows(RateLimitExceededException.class, () -> limiter.check("alice"));
    }

    @Test
    void theWindowSlidesSoOldRequestsStopCounting() {
        UserRateLimiter limiter = limiter(2);
        limiter.check("alice");
        limiter.check("alice");
        assertThrows(RateLimitExceededException.class, () -> limiter.check("alice"));

        now.addAndGet(60_000L);

        assertDoesNotThrow(() -> limiter.check("alice"));
    }

    @Test
    void retryAfterReflectsTimeLeftInTheWindow() {
        UserRateLimiter limiter = limiter(1);
        limiter.check("alice");
        now.addAndGet(45_000L);

        RateLimitExceededException ex =
                assertThrows(RateLimitExceededException.class, () -> limiter.check("alice"));

        assertTrue(ex.getRetryAfterSeconds() <= 15);
    }
}
