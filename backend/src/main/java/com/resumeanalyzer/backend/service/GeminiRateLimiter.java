package com.resumeanalyzer.backend.service;

import org.springframework.stereotype.Component;

/**
 * Free tier allows only 5 requests/minute per model. Rather than firing
 * calls and reacting to 429s, this spaces every outgoing Gemini call by
 * 60s/5 = 12s (plus a small safety margin) so the app simply never bursts
 * past quota in the first place. Shared across all callers via Spring's
 * singleton scope — acquire() is synchronized so concurrent requests queue
 * up in order rather than racing each other.
 */
@Component
public class GeminiRateLimiter {

    private static final long MIN_INTERVAL_MS = 12_500L;

    private long lastCallAtMs = 0L;

    public synchronized void acquire() {
        long now = System.currentTimeMillis();
        long waitMs = MIN_INTERVAL_MS - (now - lastCallAtMs);

        if (waitMs > 0) {
            try {
                Thread.sleep(waitMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while pacing Gemini API calls", e);
            }
        }

        lastCallAtMs = System.currentTimeMillis();
    }
}