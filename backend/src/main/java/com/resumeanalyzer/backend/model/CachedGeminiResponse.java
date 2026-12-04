package com.resumeanalyzer.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Persisted copy of a raw Gemini JSON reply, keyed by the SHA-256 of the prompt.
 * Lets an identical resume + job description skip Gemini even after a restart or
 * on another instance. MongoDB's TTL index deletes documents after 24 hours; the
 * (shorter) application TTL in GeminiResponseCache decides when one is still usable.
 */
@Document(collection = "gemini_cache")
public class CachedGeminiResponse {

    @Id
    private String key;

    private String value;

    private long storedAtMs;

    @Indexed(expireAfterSeconds = 86_400)
    private Instant createdAt;

    public CachedGeminiResponse() {
    }

    public CachedGeminiResponse(String key, String value, long storedAtMs) {
        this.key = key;
        this.value = value;
        this.storedAtMs = storedAtMs;
        this.createdAt = Instant.now();
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public long getStoredAtMs() {
        return storedAtMs;
    }

    public void setStoredAtMs(long storedAtMs) {
        this.storedAtMs = storedAtMs;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
