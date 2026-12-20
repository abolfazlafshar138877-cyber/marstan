# MARSTAN (مارستان) — Authoritative WebSocket Multiplayer Server

This folder contains the real, zero-dependency, server-authoritative Node.js WebSocket backend for **مارستان**.

## Local Run
Requires Node.js 18+:
```bash
node server/index.js
```
Default port is `8080` (`PORT` env var overrides it).

## Two-Client Test
```bash
node server/test_two_clients.js
```

## Deploy to Render / Railway / Fly.io / VPS
1. Push the `server/` directory to a Git repo or upload it to your Node.js host.
2. Set Start Command to: `node index.js` (or `node server/index.js` from repo root).
3. Ensure the host exposes TLS WebSockets (`wss://your-domain.com`).
4. In **مارستان → بازی آنلاین**, enter your server URL (e.g. `wss://your-domain.com`) and tap **اتصال به سرور**.

## REST Endpoints
- `GET /health` — Server status, room count, live online player count, UTC date
- `GET /api/leaderboard?period=all|weekly` — Global & weekly rankings stored in `server/data/store.json`
- `POST /api/purchase` — Server-side validated skin purchase
