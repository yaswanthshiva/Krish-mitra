# AI Krishi Mitra

A multilingual (Telugu / Hindi / English), voice-first, multi-agent assistant for farmers.

```
Farmer voice ─► React (records, converts to 16 kHz WAV)
   ─► POST /voice/transcribe ── Sarvam Saarika (speech-to-text, language detect)
   ─► POST /voice/chat
        translate to English ── Sarvam Mayura (Claude fallback)
        MasterOrchestrator ── Claude intent analysis (rule-based fallback)
          ├─ CropAgent      RAG (BM25 over ICAR/KVK-style documents) + Claude, evidence-bound
          ├─ WeatherAgent   Open-Meteo forecast + weather guidance from the knowledge base
          ├─ MarketAgent    AGMARKNET via data.gov.in (cached copy, then labelled SIMULATED mock)
          └─ SchemesAgent   RAG over scheme documents
          (selected agents run in parallel, 25 s timeout each)
        Claude composes one answer ─► ResponseValidator (code, not an LLM)
        translate to the farmer's language
   ─► POST /voice/synthesize ── Sarvam Bulbul (text-to-speech) ─► audio plays, replayable
```

**Design choice:** all agent logic, retrieval and prompts run in English; language conversion happens only at the edges. The knowledge base stays in one language, and translation quality is the single thing to test per language.

## Quick start (no MySQL, 5 minutes)

Prerequisites: Java 21, Maven, Node 20.

```bash
cp .env.example .env          # fill SARVAM_API_KEY, ANTHROPIC_API_KEY, DATAGOV_API_KEY
export $(grep -v '^#' .env | xargs)   # or set the variables in your IDE

# backend (dev profile = in-memory H2, so no MySQL needed)
cd backend
mvn test                      # unit tests first
SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run

# frontend (second terminal)
cd frontend && npm install && npm run dev      # http://localhost:5173
```

Full stack with MySQL: `docker compose up --build` → app at http://localhost:8081.

## API keys: what each one unlocks

| Key | Needed for | Without it |
|---|---|---|
| `SARVAM_API_KEY` | Voice input, spoken answers, Telugu/Hindi translation | Text chat in English still works; translation falls back to Claude; no server voice (browser voice fallback on playback) |
| `ANTHROPIC_API_KEY` | Orchestration, crop/scheme explanations, photo analysis | Rule-based routing; agents return raw retrieved guidance |
| `DATAGOV_API_KEY` | Real mandi prices | Labelled **SIMULATED** prices (`MARKET_ALLOW_MOCK=true`) |
| none | Weather (Open-Meteo) | n/a |

Sarvam and Claude request shapes follow their public docs at the time of writing. **Check model names and field names against https://docs.sarvam.ai and https://docs.anthropic.com if a call returns 4xx**; they are configurable in `application.yml` (`SARVAM_*_MODEL`, `CLAUDE_MODEL`).

## Safety behaviour (enforced in code)

- `ResponseValidator` removes any pesticide/fertiliser dose that does not appear in retrieved evidence, appends "possible cause, not a confirmed diagnosis", forces source + timestamp onto weather and market answers, labels simulated/saved data, and escalates to KVK when evidence is missing.
- The market agent states how old the latest report is and never calls older data "today's price".
- Weather warnings are threshold flags derived from the forecast, labelled as not official; the app points to mausam.imd.gov.in for IMD warnings.
- If translation fails the English answer is shown with a notice; failed agents are reported as unavailable, never guessed.
- Voice recordings are processed in memory and never stored. API keys stay on the server. JWT auth, BCrypt, validation, rate limiting, image content sniffing (JPEG/PNG/WebP, ≤5 MB), CORS allow-list.

## Adding trusted documents (important before a real pilot)

`backend/src/main/resources/seed/knowledge.json` contains **short seed summaries of general agronomy and scheme basics**, labelled as seed content. They are a starting point, not a substitute for ICAR / state agricultural university / KVK publications. Add real documents (text extracted from PDFs):

```bash
curl -X POST localhost:8080/api/knowledge/ingest -H "X-Admin-Key: $ADMIN_API_KEY" -H "Content-Type: application/json" \
  -d '{"title":"…","sourceOrg":"ICAR-CICR","crop":"COTTON","category":"DISEASE_PEST","reference":"Bulletin 12","sourceUrl":"https://…","publicationDate":"2024-05-01","text":"…"}'
```
Categories: `DISEASE_PEST, NUTRIENT, MANAGEMENT, IRRIGATION, WEATHER, SCHEME`. Retrieval is BM25 keyword search in memory; swap `RetrievalService.search` for pgvector if you want semantic search.

## Demo workflow (Telugu, ~2 minutes)

1. Register (language Telugu, district e.g. Guntur, state Andhra Pradesh) and add a farm with cotton.
2. Assistant → tap the mic → say: *"నా పత్తి ఆకులు పసుపు రంగులోకి మారుతున్నాయి, చాలా రోజులుగా వర్షం లేదు."*
3. Show: recognised Telugu text → agent chips/sources (Crop + Weather) → Telugu voice answer with clarifying questions.
4. Say: *"What is the market price of cotton?"* → price table with report dates (or the red SIMULATED badge if no data key).
5. Crop Health → upload a leaf photo → observations + possible causes + disclaimer.
6. Say: *"How can I apply for PM-KISAN?"* → official steps and link.

## Test scenarios from the brief

`mvn test` covers: validator (dose stripping, disclaimers, provenance), intent routing for scenarios 1–5, retrieval, JWT, language chunking, weather thresholds, Telugu/Hindi crop glossary. Voice quality and live-API behaviour need manual checks with real keys (scenarios 1–5 in the demo above).

## Project layout

```
backend/src/main/java/com/krishimitra/
  controller/ dto/ entity/ repository/ security/ config/ common/
  integration/  SarvamClient, LlmClient, AgmarknetClient
  service/      Translation, Weather, Market, Retrieval(RAG), Chat, Crop, Auth, Farmer, Ingestion, Seeder
  agent/        MasterOrchestrator, IntentAnalyzer, Crop/Weather/Market/SchemesAgent, ResponseValidator
frontend/src/   pages/ components/ hooks/(useRecorder, useAudioPlayback) api/ context/ i18n/
docs/API.md
```

## Deployment

`docker compose up --build -d` on any VM with Docker (set strong secrets in `.env`, set `CORS_ORIGINS` to your domain, put HTTPS in front, e.g. Caddy or a cloud load balancer, because browsers only allow the microphone on HTTPS or localhost). Or deploy `frontend/dist` to a static host and the backend jar (`mvn package`) to any Java 21 host with a MySQL database.

## Known limits

- Not yet verified against live Sarvam / Claude / data.gov.in accounts; first run with real keys may need small field-name adjustments (see above).
- Weather is Open-Meteo model data, not IMD. AGMARKNET commodity names in `Glossary` may need tuning against the dataset.
- Keyword retrieval, 5 crops, seed knowledge only: expand with real documents.
- Rate limiter is in-memory (single instance).
