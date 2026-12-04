package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.model.CachedGeminiResponse;
import com.resumeanalyzer.backend.repository.CachedGeminiResponseRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.LongSupplier;

/**
 * Two-level cache for raw Gemini JSON responses.
 *
 * Level 1 is a small in-memory LRU with a TTL. Level 2 (when a repository is
 * available) is MongoDB, so a reply survives a restart and is shared between
 * instances - a "Preview" followed by "Save version" never costs a second Gemini
 * call, even an hour later or after a redeploy.
 *
 * The key is a SHA-256 of the full prompt, which already contains the resume text
 * and job description. Only responses that parsed successfully are stored, so a
 * malformed reply is never served again. Level 2 is best-effort: any database
 * error is ignored and the cache simply behaves as in-memory only.
 */
@Component
public class GeminiResponseCache {

    private record CachedValue(String value, long storedAtMs) {
    }

    private final long ttlMs;
    private final LongSupplier clock;
    private final Map<String, CachedValue> entries;
    private final CachedGeminiResponseRepository repository; // null = memory only

    @Autowired
    public GeminiResponseCache(@Value("${app.gemini.cache.ttl-seconds:3600}") long ttlSeconds,
                               @Value("${app.gemini.cache.max-entries:200}") int maxEntries,
                               ObjectProvider<CachedGeminiResponseRepository> repository) {
        this(ttlSeconds * 1000L, maxEntries, System::currentTimeMillis, repository.getIfAvailable());
    }

    GeminiResponseCache(long ttlMs, int maxEntries, LongSupplier clock) {
        this(ttlMs, maxEntries, clock, null);
    }

    GeminiResponseCache(long ttlMs, int maxEntries, LongSupplier clock, CachedGeminiResponseRepository repository) {
        this.ttlMs = ttlMs;
        this.clock = clock;
        this.repository = repository;
        // accessOrder=true makes this an LRU; the eldest entry is evicted past maxEntries.
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CachedValue> eldest) {
                return size() > maxEntries;
            }
        };
    }

    public Optional<String> get(String key) {
        Optional<String> local = getLocal(key);
        if (local.isPresent() || repository == null) {
            return local;
        }
        try {
            Optional<CachedGeminiResponse> stored = repository.findById(key);
            if (stored.isPresent()) {
                CachedGeminiResponse doc = stored.get();
                if (clock.getAsLong() - doc.getStoredAtMs() < ttlMs) {
                    putLocal(key, doc.getValue(), doc.getStoredAtMs());
                    return Optional.of(doc.getValue());
                }
                repository.deleteById(key);
            }
        } catch (RuntimeException e) {
            // best-effort: fall through to a normal cache miss
        }
        return Optional.empty();
    }

    public void put(String key, String value) {
        long now = clock.getAsLong();
        putLocal(key, value, now);
        if (repository != null) {
            try {
                repository.save(new CachedGeminiResponse(key, value, now));
            } catch (RuntimeException e) {
                // best-effort: the in-memory copy is still there
            }
        }
    }

    public synchronized int size() {
        return entries.size();
    }

    private synchronized Optional<String> getLocal(String key) {
        CachedValue entry = entries.get(key);
        if (entry == null) {
            return Optional.empty();
        }
        if (clock.getAsLong() - entry.storedAtMs() >= ttlMs) {
            entries.remove(key);
            return Optional.empty();
        }
        return Optional.of(entry.value());
    }

    private synchronized void putLocal(String key, String value, long storedAtMs) {
        entries.put(key, new CachedValue(value, storedAtMs));
    }

    public static String keyFor(String prompt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(prompt.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

}
