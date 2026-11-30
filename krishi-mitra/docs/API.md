# AI Krishi Mitra: REST API

Base path `/api`. Every response uses the envelope `{ "success": bool, "data": ..., "error": string|null, "timestamp": ... }`.
Authenticated routes need `Authorization: Bearer <token>` from `/auth/login` or `/auth/register`.
Status codes: 200/201 success, 400 validation, 401 not logged in / bad credentials, 404, 409 duplicate mobile, 413 file too large, 429 rate limited, 502 upstream provider failed (message is user-safe).

| Method & path | Body / params | Returns |
|---|---|---|
| POST `/auth/register` | `{name, mobile (10-digit), password (8+), preferredLanguage, village, district, state}` | `{token, farmer}` |
| POST `/auth/login` | `{mobile, password}` | `{token, farmer}` |
| GET/PUT `/farmers/profile` | PUT: `{name, village, district, state, preferredLanguage, consentToStoreRecordings}` | farmer |
| GET/POST `/farmers/farms` | POST: `{name, landAreaAcres, irrigationMethod, village, district, latitude, longitude}` | farm(s) |
| POST `/farmers/farms/{id}/crops` | `{name, variety, growthStage, sowingDate}` | farm with crops |
| POST `/voice/transcribe` | multipart `audio` (WAV/MP3/WebM...), `language` = te\|hi\|en\|auto | `{transcript, language}` |
| POST `/voice/chat` | `{text, language, conversationId?}` | `{conversationId, answer, answerEnglish, intent, agents[], sources[], simulatedData, translationOk, warnings[]}` |
| POST `/voice/synthesize` | `{text, language}` | `{audios: [base64 WAV...], mimeType}` play in order |
| POST `/agents/orchestrate` | same as `/voice/chat` | same |
| POST `/agents/crop/analyze` | `{crop, growthStage, symptoms[], description, language}` | `{status, summary, sources[], disclaimer}` |
| POST `/agents/weather/advisory` | `{district?, crop?, language}` | `{report, advisory, sources[]}` |
| POST `/agents/market/prices` | `{commodity, state?, district?, language}` | agent response |
| POST `/agents/schemes/search` | `{query, language}` | agent response |
| GET `/crops` | | supported crops |
| POST `/crops/analyze` | as crop/analyze | |
| POST `/crops/upload-image` | multipart `image` (JPEG/PNG/WebP, ≤5 MB), `crop`, `growthStage?`, `description?`, `language?` | analysis incl. `visualObservations` |
| GET `/weather/current` `/weather/forecast` | `district?` (defaults to profile) | report incl. 5-day forecast, `source`, `observedAt`, `stale` |
| GET `/weather/advisory` | `district?, crop?, language?` | advisory |
| GET `/market/prices` | `commodity, state?, district?` | `{rows[], source, simulated, cached, note}` |
| GET `/market/compare` | `commodity` | same, many markets |
| GET `/schemes` | `query?` | schemes |
| GET `/advisories` | | last 10 advisories |
| GET/GET/DELETE `/conversations`, `/conversations/{id}` | | history |
| POST/GET `/complaints` | `{subject, description}` | complaint(s) |
| POST `/knowledge/ingest` | header `X-Admin-Key`; `{title, sourceOrg, crop, category, reference, sourceUrl, publicationDate, text}` | `{id}` |
