# AI-Powered Resume Analyzer

Upload a resume PDF and a job description and get a **transparent, explainable ATS score**, a **skill-gap
study plan**, and a **version history** that shows how your resume improves for each role you tailor it for.

> Full-stack project: React · Spring Boot · MongoDB · Google Gemini

<!--
Add screenshots to docs/screenshots/ and uncomment:
![Dashboard](docs/screenshots/dashboard.png)
![Version report](docs/screenshots/version-report.png)
![Version comparison](docs/screenshots/compare.png)
-->

## Features

- **Transparent multi-metric score (out of 100)** – not a black-box number:

  | Metric | Max | How it is computed |
  |---|---|---|
  | Formatting | 20 | Deterministic checks on the PDF: multi-column layout, embedded images, font count, missing Experience / Education / Skills sections, page count |
  | Keyword match | 60 | Gemini compares the resume with the job description |
  | Content quality | 20 | Gemini judges clarity, metrics and impact of the bullet points |

- **Skill-gap analysis** – for each missing skill (up to 6): a course suggestion (Udemy / Coursera / NPTEL), a
  YouTube search, a mini-project idea and a time estimate - all returned by the same single Gemini request.
- **Honest bullet rewrites** – Gemini may only rephrase what you already wrote; it is instructed never to invent
  tools, metrics or achievements.
- **Version history** – every analysis is saved per user (PDF in MongoDB GridFS, scores and analysis in a
  document) and charted on the dashboard.
- **Version comparison** – pick two versions to see score deltas per metric and which keywords were gained or lost.
- **Skill-gap checklist** – tick off skills as you learn them; progress is stored per version.
- **PDF study roadmap** – download any version's skill-gap plan as a PDF.
- **Safety & cost controls** – JWT auth, per-user data isolation, one Gemini request per analysis, a two-level
  (memory + MongoDB) response cache, global Gemini pacing and per-user rate limiting.
- **Graceful degradation** – if every Gemini model is overloaded (503) or unavailable (404), the preview falls back
  to a rough local keyword estimate flagged as such; it is never saved as a version.

## Architecture

```mermaid
flowchart LR
    U[Browser<br/>React SPA] -->|/api, JWT| N[nginx]
    N -->|static files| U
    N -->|proxy /api| B[Spring Boot API]
    B --> P[PDFBox<br/>parsing + layout checks]
    B --> S[Scoring service]
    B -->|paced, cached| G[Google Gemini]
    B --> M[(MongoDB<br/>versions, skill gaps, GridFS PDFs)]
    B --> R[iText<br/>roadmap PDF]
```

**Analysis pipeline** (`POST /api/resumes/versions`): parse PDF → structural/formatting analysis →
ONE Gemini request (cached; returns the content analysis and the skill recommendations together) → combine into
the 100-point score → store PDF + version + skill-gap items. Resume and job-description text are trimmed to
12,000 / 6,000 characters before being sent.

## Tech stack

| Layer | Tech |
|---|---|
| Frontend | React (CRA), React Router, Axios, Recharts |
| Backend | Java 17, Spring Boot 3.3, Spring Security + JWT, Spring Data MongoDB |
| Documents | Apache PDFBox (reading), iText 8 (roadmap export) |
| AI | Google Gemini (`gemini-3.8-flash` by default, with fallback models) |
| Data | MongoDB (+ GridFS for uploaded PDFs) |
| Ops | Docker, docker-compose, nginx, GitHub Actions |

## Quick start (Docker)

Requires Docker with Compose.

```bash
cp .env.example .env
# edit .env: set JWT_SECRET (openssl rand -base64 48) and GEMINI_API_KEY
docker compose up --build
```

Open http://localhost:3000. MongoDB and the API are not exposed to the host; nginx serves the React build and
proxies `/api` to the backend.

## Local development

Requires Java 17+, Maven, Node 18+ and a MongoDB instance (local or Atlas).

```bash
# backend  (http://localhost:8080)
cd backend
export MONGODB_URI="mongodb://localhost:27017/resume_analyzer"
export JWT_SECRET="$(openssl rand -base64 48)"
export GEMINI_API_KEY="your-key"
mvn spring-boot:run

# frontend (http://localhost:3000, proxies /api to :8080)
cd frontend
npm install
npm start
```

Health check: `curl http://localhost:8080/api/health`

## Configuration

| Variable | Required | Default | Purpose |
|---|---|---|---|
| `JWT_SECRET` | yes | – | Signing key, **at least 32 characters**. The server refuses to start without it. |
| `GEMINI_API_KEY` | yes | – | Google AI Studio key |
| `MONGODB_URI` | yes | `mongodb://localhost:27017/resume_analyzer` | MongoDB connection string |
| `CORS_ALLOWED_ORIGINS` | no | `http://localhost:3000` | Comma-separated browser origins allowed to call the API |
| `PORT` | no | `8080` | Server port (many hosts set this for you) |
| `GEMINI_MODEL` | no | `gemini-3.8-flash` | Primary Gemini model. Make sure no old `GEMINI_MODEL=gemini-2.5-flash` line is left in your `.env` |
| `GEMINI_FALLBACK_MODELS` | no | `gemini-3.7-flash,gemini-3.5-flash,gemini-3.1-flash-lite` | Comma-separated models tried in order if the primary returns 503/404 |
| `RATE_LIMIT_MAX_REQUESTS` | no | `10` | Per-user analyses allowed per window |
| `RATE_LIMIT_WINDOW_SECONDS` | no | `600` | Rate-limit window |
| `GEMINI_CACHE_TTL_SECONDS` | no | `3600` | How long identical Gemini results are reused (kept in memory and in the `gemini_cache` MongoDB collection) |
| `GEMINI_CACHE_MAX_ENTRIES` | no | `200` | Cache size |

Frontend build-time: `REACT_APP_API_BASE_URL` (default `/api`). Only set it when the API is on a different origin.

## API

All endpoints except `/api/auth/**` and `/api/health` need `Authorization: Bearer <token>`.

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/signup` | Create an account, returns a JWT |
| POST | `/api/auth/login` | Log in, returns a JWT |
| GET | `/api/auth/me` | Current user |
| GET | `/api/health` | Service + MongoDB status |
| POST | `/api/resumes/parse` | Formatting-only check of a PDF (multipart `file`) |
| POST | `/api/resumes/analyze` | Non-persisted preview: formatting + Gemini analysis (`file`, `jobDescription`) – rate limited |
| POST | `/api/resumes/versions` | Full analysis, saved as a version (`file`, `jobDescription`, `versionName`, `targetRole?`) – rate limited |
| GET | `/api/resumes/versions` | List your versions, newest first |
| GET | `/api/resumes/versions/{id}` | One version with its skill gaps |
| GET | `/api/resumes/versions/compare?a={baselineId}&b={updatedId}` | Score deltas and keyword differences |
| GET | `/api/resumes/versions/{id}/roadmap.pdf` | Download the skill-gap study roadmap |
| PATCH | `/api/resumes/skill-gaps/{id}` | Mark a skill gap resolved / unresolved (`{"resolved": true}`) |

Errors return `{ timestamp, status, message }`. Rate-limited calls return `429` with a `Retry-After` header.

## Deployment

**Option A – any VPS with Docker:** use the Quick start above behind your HTTPS reverse proxy / load balancer
(Caddy, Traefik, a cloud LB). Same-origin by default, so no CORS setup is needed.

**Option B – managed hosting (split frontend and backend):**

1. **Database:** create a MongoDB Atlas cluster and copy its connection string.
2. **Backend** (Render, Railway, Fly.io, ...): deploy `backend/` using its `Dockerfile`. Set `MONGODB_URI`,
   `JWT_SECRET`, `GEMINI_API_KEY` and `CORS_ALLOWED_ORIGINS=https://<your-frontend-domain>`.
3. **Frontend** (Vercel, Netlify, ...): deploy `frontend/` with build env
   `REACT_APP_API_BASE_URL=https://<your-backend-domain>/api`. SPA rewrites are included
   (`vercel.json`, `public/_redirects`).
4. Check `https://<your-backend-domain>/api/health` shows `mongo: CONNECTED`.

Notes: each analysis is a single Gemini request (5 requests/minute on the free tier, paced in `GeminiRateLimiter`), so it usually finishes in well under a minute,
and free hosting tiers may add cold-start delays.

## Testing

```bash
cd backend && mvn test
```

Unit tests cover scoring, formatting analysis, Gemini response parsing and caching, version comparison, rate
limiting, and per-user data isolation (user B cannot read user A's versions or skill gaps). CI
(`.github/workflows/ci.yml`) runs the backend tests and a production frontend build on every push and PR.

## Security notes

- Never commit `.env`; it is git-ignored. Rotate any key that was ever committed.
- Every version and skill-gap lookup is scoped to the authenticated user's id.
- `JWT_SECRET` is validated at start-up; uploads are limited to 10MB PDFs.
- The in-memory cache and rate limiter are per instance. Run a single backend instance, or move them to Redis
  before scaling out.

## Project structure

```
resume-analyzer/
├── backend/
│   └── src/main/java/com/resumeanalyzer/backend/
│       ├── config/        # CORS, security, Gemini client, GridFS
│       ├── controller/    # Auth, health, resume endpoints
│       ├── service/       # PDF parsing, scoring, Gemini, cache, rate limiter, comparison, roadmap PDF
│       ├── model/         # Mongo documents (User, ResumeVersion, SkillGap)
│       ├── repository/    # Spring Data repositories
│       ├── security/      # JWT filter + utilities
│       ├── dto/           # API request/response types
│       └── exception/     # Error handling
├── frontend/
│   └── src/{pages,components,services,context,utils}
├── docker-compose.yml
└── .github/workflows/ci.yml
```
