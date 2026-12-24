# Tomato Live
Spring Boot 3 / Java 17 order dispatch, location, tracking, payment and support backend.

## Run frontend and backend together

```powershell
$env:MYSQL_USER='tomato'
$env:MYSQL_PASSWORD='change-me-db-password'
$env:MYSQL_ROOT_PASSWORD='change-me-root-password'
$env:JWT_SECRET='replace-with-at-least-32-byte-production-secret'
$env:WEBHOOK_SECRET='whsec_aiopen_r2_test'
$env:EVAL_ENABLED='true'
docker compose -f compose.yml up --build -d
```

Open `http://localhost:5173`. The nginx frontend proxies `/api/*` and `/health`
to the Spring Boot container.

## Submission status

- Implementation repository: local until pushed to GitHub
- Live local verification: `http://localhost:18080`
- Public deployment: not claimed; requires an authorized hosting provider
- Test suite: `mvn test`
- Test logins: use eval actor tokens from `POST /api/eval/actors`

## Feature status

- Mandatory auth and order state machine: implemented
- Redis GEO and offline detection: implemented
- Redis Streams dispatch: implemented
- SSE tracking and ETA: implemented
- Signed payment webhook: implemented
- Grounded AI support: implemented with optional Gemini formatting
- 100-rider/300-order concurrency test: implemented and passing

## Production deployment

Copy `.env.example` to `.env`, replace every placeholder, then run:

```powershell
docker compose --env-file .env -f compose.production.yml up --build -d
docker compose --env-file .env -f compose.production.yml ps
```

Required environment variables:

- `MYSQL_DATABASE`
- `MYSQL_USER`
- `MYSQL_PASSWORD`
- `MYSQL_ROOT_PASSWORD`
- `JWT_SECRET`
- `WEBHOOK_SECRET=whsec_aiopen_r2_test`
- `EVAL_ENABLED=true`
- `GEMINI_API_KEY` optional
- `GEMINI_MODEL` optional

## Run with Docker Compose

```powershell
cd C:\Users\Admin\Desktop\tomato-live
docker compose up --build
```

## Verify

```powershell
curl.exe http://localhost:18080/health
docker compose exec mysql mysqladmin ping -h localhost -utomato -ptomato
docker compose exec redis redis-cli ping
```

## Test

```powershell
mvn test
```

## Rider location and dispatch

- `POST /api/riders/{id}/location`
- `GET /api/riders/{id}/offers`
- `POST /api/riders/{id}/offers/{offerId}/accept`

Locations are stored in Redis GEO. A rider is offline after 60 seconds without a ping.
Ready orders publish to Redis Stream `dispatch:ready`; offers expire after 30 seconds.

## Tracking and payments

- `GET /api/orders/{id}/track` subscribes with Server-Sent Events.
- ETA uses Haversine distance from rider coordinates to delivery coordinates at 25 km/h.
- `POST /api/payments/webhook` accepts only a valid raw-body HMAC signature.
- Webhook timestamps are accepted within 300 seconds.
- Event IDs are unique and replayed events return `duplicate: true`.

## AI support

- `POST /api/support/ask`
- `POST /api/support/classify-delay`

Support answers are generated only from `getOrderStatus`, `getRiderLocation`,
`getOrderTimeline`, and `getDelayReason` tool results backed by JPA/Redis data.
The AI layer cannot modify orders or invent unavailable status, location or ETA values.

## Eval and simulator

- `POST /api/eval/actors` is enabled only when `EVAL_ENABLED=true`.
- `GET /api/riders/{id}/offers` lists pending offers.
- Run `python scripts/simulator.py` after the Docker stack is healthy.

## Authentication

`POST /api/auth/login`

```json
{"id":"customer-1","password":"secret123"}
```

Use `Authorization: Bearer <token>` for order endpoints.

## Order endpoints

- `POST /api/orders` with `Idempotency-Key`
- `POST /api/orders/{id}/status`
- `GET /api/orders/{id}`
