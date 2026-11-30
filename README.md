# AI Krishi Mitra (`Krish-mitra`)

A multilingual (**Telugu / Hindi / English**), voice-first, multi-agent agricultural assistant built to help Indian farmers with crop health guidance, weather advisories, mandi market prices, and government schemes.

- **Live Web App:** https://krish-mitra.onrender.com
- **API Health Check:** https://krishi-mitra-api-c3rq.onrender.com/actuator/health
- **REST API Docs:** [`krishi-mitra/docs/API.md`](krishi-mitra/docs/API.md)

---

## Key Features

- **Voice-First Multilingual Assistant:** Record voice in Telugu, Hindi, or English (`16 kHz` WAV in-browser) → speech-to-text, intent analysis, English reasoning, and translated voice playback.
- **Multi-Agent Orchestration:** Parallel agent execution (25s timeout per agent) across:
  - **CropAgent:** BM25 keyword RAG over agronomy knowledge documents + LLM explanation.
  - **WeatherAgent:** 5-day forecast and threshold warnings via Open-Meteo (keyless).
  - **MarketAgent:** Daily mandi prices from AGMARKNET (`data.gov.in`) with DB caching and clearly labelled `SIMULATED` demo fallback.
  - **SchemesAgent:** RAG over agricultural government schemes (such as PM-KISAN).
- **Crop Health Photo Analysis:** Upload JPEG/PNG/WebP leaf/plant photos (content-sniffed, ≤ 5 MB) for multimodal visual observations and possible causes.
- **Code-Enforced Safety Guardrails (`ResponseValidator`):**
  - Strips any pesticide/fertiliser dosages not present in retrieved evidence.
  - Appends non-diagnosis disclaimers and KVK/agriculture officer escalation advice.
  - Attaches data sources, report dates, and staleness/simulated badges to weather and market outputs.
- **Security:** JWT authentication, BCrypt passwords, in-memory rate limiting, multipart image sniffing, and configurable CORS.

---

## Architecture

```mermaid
flowchart LR
    UI["React + Vite Frontend"] -->|"/api/voice/transcribe"| STT["Sarvam Saarika (STT)"]
    UI -->|"/api/voice/chat"| TR1["Sarvam Mayura (to English)"]
    TR1 --> ORCH["MasterOrchestrator + IntentAnalyzer"]
    ORCH --> CROP["CropAgent (BM25 RAG)"]
    ORCH --> WTH["WeatherAgent (Open-Meteo)"]
    ORCH --> MKT["MarketAgent (AGMARKNET)"]
    ORCH --> SCH["SchemesAgent (RAG)"]
    CROP & WTH & MKT & SCH --> VAL["ResponseValidator"]
    VAL --> TR2["Sarvam Mayura (to Farmer Language)"]
    TR2 -->|"/api/voice/synthesize"| TTS["Sarvam Bulbul v3 (TTS)"]
    TTS --> UI
```

> **Design note:** Core orchestration, retrieval, and prompts run in English while translation happens at the edges—keeping the knowledge base in a single language.

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Frontend** | React 18, Vite 5, Tailwind CSS, React Router v6, Axios, Recharts, Lucide Icons |
| **Backend** | Java 21+, Spring Boot 3.3.5, Spring Security (JWT `jjwt`), Spring Data JPA |
| **Database** | In-memory H2 (`dev` profile) / MySQL 8.4 (`prod` & Docker Compose) |
| **LLM** | Groq (`openai/gpt-oss-120b` text, `qwen/qwen3.8-27b` vision) **or** Anthropic Claude |
| **Voice & Translation** | Sarvam AI (`saarika:v2.5` STT, `mayura:v1` Translate, `bulbul:v3` TTS) |
| **Weather & Market Data** | Open-Meteo (free, no key), `data.gov.in` AGMARKNET API |

---

## Project Structure

```text
ai-krishi-mitra-main/
├── krishi-mitra/
│   ├── backend/
│   │   ├── src/main/java/com/krishimitra/
│   │   │   ├── agent/          # MasterOrchestrator, IntentAnalyzer, Crop/Weather/Market/SchemesAgent, ResponseValidator
│   │   │   ├── integration/    # LlmClient (Groq & Anthropic), SarvamClient, AgmarknetClient
│   │   │   ├── service/        # Chat, Crop, Weather, Market, Retrieval, Translation, Auth, Farmer, Seeder
│   │   │   ├── controller/     # REST endpoints under /api/*
│   │   │   ├── entity/         # JPA entities
│   │   │   ├── repository/     # Spring Data repositories
│   │   │   ├── security/       # JwtService, JwtFilter, RateLimitFilter
│   │   │   └── config/         # SecurityConfig (CORS), AsyncConfig
│   │   ├── src/main/resources/ # application.yml, application-dev.yml, seed/knowledge.json, seed/schemes.json
│   │   ├── Dockerfile
│   │   └── pom.xml
│   ├── frontend/
│   │   ├── src/                # pages/, components/, hooks/, api/, context/, i18n/, utils/
│   │   ├── Dockerfile
│   │   ├── nginx.conf
│   │   └── package.json
│   ├── docs/API.md
│   ├── docker-compose.yml
│   └── .env.example
└── README.md
```

---

## Running Locally

### Prerequisites
- **Java 21+** (JDK 21 or 22) and **Apache Maven**
- **Node.js 20+** and **npm**
- *(Optional)* **Docker Desktop** for full-stack MySQL deployment

### 1. Configure environment variables
Copy `krishi-mitra/.env.example` to `krishi-mitra/.env` and fill in your API keys:

| Variable | Purpose | Without it |
|---|---|---|
| `GROQ_API_KEY` *(or `ANTHROPIC_API_KEY`)* | LLM orchestration, explanations, photo analysis | Rule-based routing + raw retrieved guidance |
| `SARVAM_API_KEY` | Voice STT, TTS (`bulbul:v3`), Telugu/Hindi translation | English text works; browser speech fallback |
| `DATAGOV_API_KEY` | Live AGMARKNET mandi prices | Labelled `SIMULATED` demo prices (`MARKET_ALLOW_MOCK=true`) |
| `JWT_SECRET` | 32+ char signing secret for JWTs | Random secret generated per restart |
| `CORS_ORIGINS` / `FRONTEND_URL` | Allowed frontend origin(s) | Defaults to `http://localhost:5173` |

### 2. Run Backend & Frontend (Quick Dev Mode — H2 In-Memory DB)

**Windows PowerShell:**
```powershell
# Terminal 1 — Backend (http://localhost:8080)
cd krishi-mitra
Get-Content .env | Where-Object { $_ -match '^\s*[^#].*=' } | ForEach-Object {
    $name, $val = $_ -split '=', 2
    $val = ($val -split '\s+#', 2)[0].Trim()
    [Environment]::SetEnvironmentVariable($name.Trim(), $val, 'Process')
}
$env:SPRING_PROFILES_ACTIVE = "dev"
cd backend
mvn test
mvn spring-boot:run
```

```powershell
# Terminal 2 — Frontend (http://localhost:5173)
cd krishi-mitra\frontend
npm install
npm run dev
```

**macOS / Linux (Bash):**
```bash
cd krishi-mitra
set -a && source .env && set +a

# Terminal 1 — Backend
cd backend && mvn test && SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run

# Terminal 2 — Frontend
cd frontend && npm install && npm run dev
```

Open **http://localhost:5173** and register a farmer account at `/register`.

### 3. Run Full Stack with Docker (MySQL 8.4 + Nginx)
```bash
cd krishi-mitra
cp .env.example .env   # fill in DB_PASSWORD, MYSQL_ROOT_PASSWORD, JWT_SECRET, and API keys
docker compose up --build
```
App runs at **http://localhost:8081**.

---

## Deploying on Render

1. **Backend (Web Service — Docker):**
   - **Root Directory:** `krishi-mitra/backend`
   - **Health Check Path:** `/actuator/health`
   - **Environment Variables:** `SPRING_PROFILES_ACTIVE=dev` (or external MySQL `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`), `JWT_SECRET`, `CORS_ORIGINS=https://<your-frontend>.onrender.com`, `GROQ_API_KEY`, `GROQ_MODEL`, `GROQ_VISION_MODEL`, `SARVAM_API_KEY`, `DATAGOV_API_KEY`, `MARKET_ALLOW_MOCK=true`.
2. **Frontend (Static Site):**
   - **Root Directory:** `krishi-mitra/frontend`
   - **Build Command:** `npm install && npm run build`
   - **Publish Directory:** `dist`
   - **Environment Variable:** `VITE_API_URL=https://<your-backend>.onrender.com/api`
   - **Redirects/Rewrites:** `/*` → `/index.html` (**Rewrite**) for React Router routes.

---

## Known Limitations

- The starter knowledge base (`krishi-mitra/backend/src/main/resources/seed/knowledge.json`) contains short seed summaries across 5 crops (`Paddy`, `Cotton`, `Tomato`, `Chilli`, `Maize`)—expand with full ICAR / university / KVK documents via `POST /api/knowledge/ingest` for production use.
- Weather forecasts come from Open-Meteo (not official IMD warnings; see `mausam.imd.gov.in`).
- Rate limiting is in-memory (single backend instance).
