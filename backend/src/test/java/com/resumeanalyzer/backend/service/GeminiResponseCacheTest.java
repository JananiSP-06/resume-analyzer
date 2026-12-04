package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.model.CachedGeminiResponse;
import com.resumeanalyzer.backend.repository.CachedGeminiResponseRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeminiResponseCacheTest {

    private final AtomicLong now = new AtomicLong(1_000L);

    @Test
    void returnsStoredValuesAndEmptyForUnknownKeys() {
        GeminiResponseCache cache = new GeminiResponseCache(60_000L, 10, now::get);

        assertTrue(cache.get("missing").isEmpty());
        cache.put("k", "v");

        assertEquals("v", cache.get("k").orElseThrow());
    }

    @Test
    void entriesExpireAfterTheTtl() {
        GeminiResponseCache cache = new GeminiResponseCache(60_000L, 10, now::get);
        cache.put("k", "v");

        now.addAndGet(59_999L);
        assertTrue(cache.get("k").isPresent());

        now.addAndGet(1L);
        assertTrue(cache.get("k").isEmpty());
    }

    @Test
    void evictsTheLeastRecentlyUsedEntryWhenFull() {
        GeminiResponseCache cache = new GeminiResponseCache(60_000L, 2, now::get);
        cache.put("a", "1");
        cache.put("b", "2");
        cache.get("a"); // touch a so b becomes the eldest
        cache.put("c", "3");

        assertEquals(2, cache.size());
        assertTrue(cache.get("a").isPresent());
        assertTrue(cache.get("b").isEmpty());
        assertTrue(cache.get("c").isPresent());
    }

    @Test
    void keysAreStableSha256HexAndDifferPerPrompt() {
        String first = GeminiResponseCache.keyFor("prompt one");

        assertEquals(64, first.length());
        assertEquals(first, GeminiResponseCache.keyFor("prompt one"));
        assertNotEquals(first, GeminiResponseCache.keyFor("prompt two"));
    }

    @Test
    void writesThroughToTheRepository() {
        CachedGeminiResponseRepository repo = mock(CachedGeminiResponseRepository.class);
        GeminiResponseCache cache = new GeminiResponseCache(60_000L, 10, now::get, repo);

        cache.put("k", "v");

        verify(repo).save(any(CachedGeminiResponse.class));
    }

    @Test
    void aFreshRestartStillFindsTheValueInTheRepository() {
        CachedGeminiResponseRepository repo = mock(CachedGeminiResponseRepository.class);
        when(repo.findById("k")).thenReturn(Optional.of(new CachedGeminiResponse("k", "stored", now.get())));
        GeminiResponseCache cache = new GeminiResponseCache(60_000L, 10, now::get, repo); // empty memory

        assertEquals("stored", cache.get("k").orElseThrow());
        assertEquals(1, cache.size()); // promoted into memory
    }

    @Test
    void expiredRepositoryEntriesAreIgnored() {
        CachedGeminiResponseRepository repo = mock(CachedGeminiResponseRepository.class);
        when(repo.findById("k")).thenReturn(Optional.of(new CachedGeminiResponse("k", "old", now.get())));
        GeminiResponseCache cache = new GeminiResponseCache(60_000L, 10, now::get, repo);

        now.addAndGet(60_000L);

        assertTrue(cache.get("k").isEmpty());
    }

    @Test
    void aBrokenRepositoryNeverBreaksTheCache() {
        CachedGeminiResponseRepository repo = mock(CachedGeminiResponseRepository.class);
        when(repo.findById("k")).thenThrow(new RuntimeException("mongo down"));
        when(repo.save(any(CachedGeminiResponse.class))).thenThrow(new RuntimeException("mongo down"));
        GeminiResponseCache cache = new GeminiResponseCache(60_000L, 10, now::get, repo);

        assertTrue(cache.get("k").isEmpty());
        cache.put("k", "v");
        assertEquals("v", cache.get("k").orElseThrow());
    }
}
