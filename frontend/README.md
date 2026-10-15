# Offline UPI — React Frontend

Covers every backend feature: Auth, Wallet (live via WebSocket), Payments, Favorite Contacts,
Offline Mesh Demo, and a full Admin Dashboard (wallets, transactions, fraud, audit, reconciliation, analytics).

**Verified**: `npm install && npm run build` was run and passed with 0 errors before this was handed over.

## Setup

```bash
npm install
npm run dev
```

Opens on `http://localhost:3000`. The Vite dev server proxies `/api` and `/ws` to
`http://localhost:8080` — **your Spring Boot backend must be running** for anything to work.

## Login

Use the seeded demo accounts (all password `demo1234`):
```
alice@demo.com
bob@demo.com
carol@demo.com
admin@demo.com   (only this one sees the Admin link)
```

## Pages

| Route | What it does |
|---|---|
| `/login`, `/register` | Auth |
| `/` | Dashboard — balance, live WebSocket updates, activity feed |
| `/pay` | Send money, favorite-contact quick-pick, CSV export |
| `/contacts` | Manage favorite contacts |
| `/offline` | Offline mesh demo — inject/gossip/flush the simulated Bluetooth mesh |
| `/admin` | Admin-only — wallets, transaction search/reverse, fraud alerts, audit logs, reconciliation, analytics |

## How live balance updates work

`DashboardPage` opens a STOMP-over-SockJS connection to `/ws` and subscribes to
`/topic/wallet/{yourWalletId}`. Any payment that touches your wallet — whether submitted
through this app or through the Offline Demo page — pushes a live update, no page refresh needed.
Open the app in two browser tabs (logged in as different users) to see it in action.

## Build for production

```bash
npm run build
```
Outputs static files to `dist/` — deploy behind any static host, with `/api` and `/ws`
reverse-proxied to your backend (nginx, Caddy, etc.).

## What's deliberately simple here

- No global state library (Redux/Zustand) — React Context is enough at this scope.
- No TypeScript — kept as plain JSX to match the "learning Java, keep the rest simple too" approach
  used throughout the backend.
- Styling is hand-written CSS, no Tailwind/component library — one dependency less to learn.
