# player-website — LeaderOS-style player site

A Next.js 14 (App Router) website for a single Minecraft server: status,
leaderboard and a store with a mocked checkout flow. Multiple instances
(one per server + `NEXT_PUBLIC_SERVER_ID`) can be deployed behind Nginx
subdomains, matching the roadmap's "a player-facing website per server"
design.

## Stack

- Next.js 14 App Router (server components for data fetching + a tiny API
  route for the checkout proxy)
- TailwindCSS
- Zero client-side data-fetching library needed — everything goes through
  server components / route handlers talking to the panel-backend's public
  API (`panel-backend/app/api/public.py`)

## Pages

| Route | Description |
|---|---|
| `/` | Server status badge (online/offline + player count), IP copy widget |
| `/leaderboard` | Top playtime + top balance, from the `players` table |
| `/store` | Store items with a "Buy" button that calls a mocked checkout endpoint |

## Running locally

```bash
cd player-website
npm install
cp .env.example .env.local   # set BACKEND_API_URL / NEXT_PUBLIC_SERVER_ID
npm run dev
```

Opens on `http://localhost:3000`. Requires `panel-backend` running and at
least one `servers` row + a few `store_items` rows to show real data.

## Environment variables

| Variable | Purpose |
|---|---|
| `BACKEND_API_URL` | Base URL of panel-backend, used **server-side only** (e.g. `http://panel-backend:8000` in docker-compose) |
| `NEXT_PUBLIC_SERVER_ID` | Which `servers.id` this deployed website instance represents |

## Mocked checkout flow

`app/store/BuyButton.tsx` is a client component that posts to this app's
own `app/api/checkout/route.ts`, which proxies server-side to
`POST /api/public/servers/{id}/store/checkout` on the backend. No real
payment gateway is integrated (see root README "How to extend" and
`BUILD_SUMMARY.md` for notes on wiring up iyzico/Shopier later) — the
backend immediately marks the order `fulfilled` (or `paid` if the server
was offline to receive the RCON command) and, if online, executes the
store item's `command_on_purchase` in-game via RCON.
