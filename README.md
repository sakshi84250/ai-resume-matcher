# AI Resume-vs-JD Match & Gap Analysis Tool

Paste in a resume and a job description → get back a **match score** (via embedding
similarity) and a **structured gap analysis** (via LLM) showing matched skills, missing
skills, and concrete bullet-point suggestions.

Built this to analyze my own resume against real job descriptions during my SDE2 job
search — it's the tool I actually use, not a tutorial project.

## Why this isn't just an OpenAI API wrapper

Calling an LLM is the easy part. The actual engineering problems this project solves:

1. **A meaningful match score, not vibes.** The score comes from cosine similarity
   between resume and JD embedding vectors — deterministic, cheap, and testable —
   rather than asking the LLM to "rate this 0-100" (which is inconsistent run to run).
2. **Reliable structured output from an inherently unstructured model.** The LLM is
   constrained with a strict JSON schema (`response_format: json_schema`), and the
   response is validated before being trusted — if the model returns something
   malformed, the app degrades gracefully instead of throwing a 500.
3. **Rate limiting that matters.** Every `/api/analyze` call costs real money (embedding
   + chat completion). The rate limiter isn't a checkbox feature — it's protecting an
   actual cost surface.

## Architecture

```
Client
  │
  ├─ POST /api/analyze  (rate-limited by IP, public)
  │     │
  │     ├─ PdfExtractionService   → extracts text if a PDF was uploaded
  │     ├─ EmbeddingService       → embeds resume + JD text (OpenAI embeddings API)
  │     ├─ SimilarityService      → cosine similarity → 0-100 match score (pure math, unit tested)
  │     ├─ LlmAnalysisService     → structured JSON gap analysis (OpenAI chat completions API)
  │     └─ AnalysisSessionRepository → persists the session (MongoDB)
  │
  ├─ POST /api/auth/register, /api/auth/login  → JWT issued on success
  │
  └─ GET  /api/analyses  (JWT required) → view your own past analyses
```

## Tech stack

Java 17, Spring Boot 3, MongoDB, Apache PDFBox, JJWT, Bucket4j (rate limiting),
OpenAI API (embeddings + chat completions).

## Running locally

### Prerequisites
- Java 17+
- Maven
- A MongoDB instance (local, or free MongoDB Atlas tier)
- An OpenAI API key

### Environment variables
```bash
export MONGODB_URI="mongodb://localhost:27017/resumematch"
export OPENAI_API_KEY="sk-..."
export JWT_SECRET="a-long-random-string-at-least-32-characters"
```

### Run
```bash
mvn spring-boot:run
```

The API will be available at `http://localhost:8080`.

### Run tests
```bash
mvn test
```

## API examples

**Analyze (no login required, rate-limited):**
```bash
curl -X POST http://localhost:8080/api/analyze \
  -F "resumeFile=@resume.pdf" \
  -F "jobDescriptionText=We are looking for a backend engineer with Java, Spring Boot, Kafka..."
```

**Register + view history:**
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"yourpassword123"}'

curl http://localhost:8080/api/analyses \
  -H "Authorization: Bearer <token from register/login response>"
```



API- POST /api/auth/register
POST /api/auth/login
POST /api/analyze
GET  /api/analyses

## What I'd add next
- Caching embeddings for repeated JD text (many job posts are near-duplicates across boards)
- A minimal frontend instead of curl/Postman
- Swapping the in-memory rate limiter for Redis-backed Bucket4j so it survives across
  multiple instances (currently per-instance, fine for a single-node demo deployment)

## Notes on honesty in `suggestedBullets`
The system prompt explicitly instructs the model not to fabricate experience — only to
rephrase or emphasize things plausibly already on the resume. This was a deliberate
design choice: a tool that suggests lying on your resume is worse than useless.
