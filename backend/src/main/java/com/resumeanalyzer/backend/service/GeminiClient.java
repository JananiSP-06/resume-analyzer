package com.resumeanalyzer.backend.service;

import com.resumeanalyzer.backend.exception.GeminiApiException;
import com.resumeanalyzer.backend.exception.GeminiUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Thin wrapper around the Gemini generateContent REST endpoint. Callers pass
 * a prompt that explicitly asks for JSON; this class sets responseMimeType
 * to application/json so Gemini constrains its output accordingly, then
 * hands back the raw JSON string for the caller to deserialize into its own
 * DTO shape.
 */
@Service
public class GeminiClient {

    private static final int MAX_RETRIES = 3;
    // Free tier is 5 requests/minute per model — this is the fallback wait
    // if Gemini's error body doesn't tell us exactly how long to wait.
    private static final long DEFAULT_RETRY_DELAY_MS = 15_000L;
    // Transient 5xx (e.g. 503 "high demand"): wait 5s, 10s, 20s between retries.
    private static final long SERVER_RETRY_BASE_MS = 5_000L;
    private static final Pattern RETRY_DELAY_PATTERN = Pattern.compile("\"retryDelay\"\\s*:\\s*\"(\\d+)s\"");

    private final RestClient geminiRestClient;
    private final GeminiRateLimiter rateLimiter;

    @Value("${app.gemini.api-key}")
    private String apiKey;

    @Value("${app.gemini.model}")
    private String model;

    // Comma-separated models tried, in order, if the primary stays unavailable (503/404).
    // Blank disables the fallback chain.
    @Value("${app.gemini.fallback-models:}")
    private String fallbackModels;

    public GeminiClient(RestClient geminiRestClient, GeminiRateLimiter rateLimiter) {
        this.geminiRestClient = geminiRestClient;
        this.rateLimiter = rateLimiter;
    }

    @SuppressWarnings("unchecked")
    public String generateJson(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new GeminiApiException(
                    "GEMINI_API_KEY is not configured on the server. "
                            + "Get a key at https://aistudio.google.com/app/apikey and set it as an env var.");
        }

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                // Gemini 3.x models manage sampling themselves: temperature/top_p/top_k
                // must not be sent, so only the JSON mime type is requested.
                "generationConfig", Map.of(
                        "responseMimeType", "application/json"
                )
        );

        // Try the primary model (2 quick retries on 5xx), then each fallback model (1 retry each).
        // Different models draw on separate capacity, so one overloaded model needn't fail the request.
        List<String> models = candidateModels();
        Map<String, Object> response = null;
        GeminiUnavailableException lastFailure = null;
        for (int i = 0; i < models.size(); i++) {
            try {
                response = callWithRetry(requestBody, models.get(i), i == 0 ? 2 : 1);
                break;
            } catch (GeminiUnavailableException e) {
                lastFailure = e;
            }
        }

        if (response == null) {
            if (lastFailure != null) {
                throw new GeminiUnavailableException(
                        "Gemini is under heavy demand right now (tried " + String.join(", ", models)
                                + "). Please try again in a minute. Last error: " + lastFailure.getMessage(),
                        lastFailure);
            }
            throw new GeminiApiException("Gemini returned an empty response");
        }

        try {
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) response.get("candidates");
            Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
            List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
            return (String) parts.get(0).get("text");
        } catch (Exception e) {
            throw new GeminiApiException("Could not parse Gemini's response shape: " + response, e);
        }
    }

    private List<String> candidateModels() {
        Set<String> models = new LinkedHashSet<>();
        models.add(model.trim());
        if (fallbackModels != null) {
            for (String m : fallbackModels.split(",")) {
                if (!m.isBlank()) {
                    models.add(m.trim());
                }
            }
        }
        return new ArrayList<>(models);
    }

    /**
     * Retries on 429 (rate limit) with a backoff delay, honoring the
     * `retryDelay` Gemini includes in its error body when present. Free-tier
     * quota is only 5 requests/minute per model, so several users analysing
     * at once can legitimately hit this — retrying automatically means the
     * person doesn't see the raw 429 for a transient, expected rate limit.
     */
    private Map<String, Object> callWithRetry(Map<String, Object> requestBody, String modelName,
                                              int maxServerRetries) {
        int attempt = 0;
        int serverAttempts = 0;
        boolean pace = true;

        while (true) {
            // Retrying after a 5xx doesn't consume quota, so skip the 12.5s pacing there.
            if (pace) {
                rateLimiter.acquire();
            }
            pace = true;
            try {
                return geminiRestClient.post()
                        .uri("/models/{model}:generateContent?key={key}", modelName, apiKey)
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);
            } catch (HttpClientErrorException.TooManyRequests e) {
                attempt++;
                if (attempt > MAX_RETRIES) {
                    throw new GeminiApiException(
                            "Gemini's free-tier rate limit (5 requests/minute) was exceeded even after retrying. "
                                    + "Wait a minute and try again. "
                                    + "See https://ai.google.dev/gemini-api/docs/rate-limits", e);
                }
                sleep(extractRetryDelayMs(e).orElse(DEFAULT_RETRY_DELAY_MS * attempt));
            } catch (HttpClientErrorException.NotFound e) {
                // e.g. a model that is retired or not enabled for this API key
                throw new GeminiUnavailableException(
                        "model " + modelName + " is not available for this API key (HTTP 404)", e);
            } catch (HttpServerErrorException e) {
                // 500/502/503/504 are usually short spikes ("model is experiencing high demand").
                int status = e.getStatusCode().value();
                boolean transientError = status == 500 || status == 502 || status == 503 || status == 504;
                if (!transientError) {
                    throw new GeminiApiException("Gemini API call failed: " + e.getMessage(), e);
                }
                serverAttempts++;
                if (serverAttempts > maxServerRetries) {
                    throw new GeminiUnavailableException("HTTP " + status + " from " + modelName, e);
                }
                sleep(SERVER_RETRY_BASE_MS * (1L << (serverAttempts - 1)));
                pace = false;
            } catch (Exception e) {
                throw new GeminiApiException("Gemini API call failed: " + e.getMessage(), e);
            }
        }
    }

    private java.util.Optional<Long> extractRetryDelayMs(HttpClientErrorException e) {
        String body = e.getResponseBodyAsString();
        if (body == null) return java.util.Optional.empty();

        Matcher matcher = RETRY_DELAY_PATTERN.matcher(body);
        if (matcher.find()) {
            long seconds = Long.parseLong(matcher.group(1));
            // small buffer on top of what Gemini asked for
            return java.util.Optional.of((seconds + 1) * 1000L);
        }
        return java.util.Optional.empty();
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new GeminiApiException("Interrupted while waiting to retry a rate-limited Gemini call", ie);
        }
    }
}