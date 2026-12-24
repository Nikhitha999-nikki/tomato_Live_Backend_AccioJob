# Tomato Live Frontend

React + TypeScript + Vite customer application for the Tomato Live backend.

## Run

```powershell
npm install
npm run dev
```

Open `http://localhost:5173`.

The Vite dev server proxies:

- `/api/*` to `http://localhost:18080/api/*`
- `/health` to `http://localhost:18080/health`

## Implemented in Phase 2

- JWT login
- Role-based protected routes
- Eval actor bootstrap
- Customer order builder
- Frontend cart with persistence
- Order creation and idempotency
- Live SSE order tracking
- Grounded AI support chat
- Loading, validation and error states

## Backend capabilities not exposed by APIs

- Registration
- Restaurant listing/menu endpoints
- Restaurant incoming-order list
- Restaurant accept/reject endpoints
- Menu CRUD
- Customer order-history list
- Admin overview/list/statistics endpoints
- Rider availability endpoint

The UI does not fabricate data for these missing capabilities.
