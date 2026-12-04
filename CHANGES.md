# Changes in this version

## Fewer / safer Gemini calls
- `GeminiAnalysisService` – removed the hidden "one call per missing skill" fallback; analysis + skill
  recommendations are always ONE request. Resume text is trimmed to 12,000 chars and the job description to
  6,000 before sending. Recommendations now cover up to 6 missing skills (was 4) at no extra request cost.
  Blank recommendation fields get safe defaults so the UI never receives nulls.
- `GeminiResponseCache` + `CachedGeminiResponse` + `CachedGeminiResponseRepository` – cache is now two-level
  (memory + MongoDB `gemini_cache`, 24h TTL index). Preview -> Save never costs a second call, even after a restart.
- `LocalKeywordAnalyzer` – when every Gemini model returns 503/404, the preview returns a rough local keyword
  estimate flagged `aiUnavailable`; `ResumeVersionService.createVersion` refuses to save such a result.
- `GeminiClient` – removed stale wording in a comment and the 429 message.

## Frontend
- `UploadPage.js/.css` – notice banner for the local-estimate case, Save form hidden then, accurate wait-time hint.
- `links.js` – null-safe link builders.

## Config / docs
- `application.yml` – `spring.data.mongodb.auto-index-creation: true` (Spring Data MongoDB 4+ does not create
  `@Indexed` indexes otherwise, so the unique `users.email` index was never being built).
- `README.md` – default model, fallback models, single-request pipeline, cache, graceful degradation.

## Tests
- `GeminiAnalysisServiceTest` (rewritten per-skill tests; new fallback / trimming / cap / defaults tests),
  `GeminiResponseCacheTest` (+4 repository tests), `LocalKeywordAnalyzerTest` (new),
  `ResumeVersionServiceOwnershipTest` (+ "fallback estimate is never saved").

- Added the missing `.env.example` (the README referenced it) and refreshed a stale nginx comment.
