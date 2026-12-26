# Build Summary — MC Platform

This document summarizes what was generated under `mc-platform/`, what is
intentionally simplified/stubbed for a portfolio-scale MVP, and suggested
next manual steps.

## What was created

### 1. `core-plugin/` — Java Paper/Spigot plugin (Maven)
- Full Maven project (`pom.xml`, shades the SQLite JDBC driver into the jar).
- `plugin.yml` declaring every command/permission.
- SQLite-backed `Database` wrapper creating `players`, `player_groups`,
  `homes`, `warps`, `eco_log` tables on startup.
- `EconomyAPI` — a Vault-like internal API (`getBalance`, `deposit`,
  `withdraw`, `setBalance`, `has`) other code can depend on.
- `PermissionManager` — fixed 4-tier group model (admin/mod/vip/player)
  persisted in SQLite with an in-memory cache.
- Commands: `/balance`, `/pay`, `/eco`, `/tp`, `/home`, `/warp`, `/spawn`,
  `/setgroup`.
- RCON data bridge commands (`/papi-balance`, `/papi-online`,
  `/papi-playtime`) with an exact, documented output format
  (`core-plugin/README.md`).
- `PlaytimeTracker` listener flushing session playtime to the DB.

### 2. `panel-backend/` — FastAPI backend
- JWT auth (`/api/auth/register`, `/api/auth/login`) with bcrypt via passlib.
- SQLAlchemy models for all 8 tables from the roadmap schema
  (`users`, `servers`, `backups`, `players`, `permissions`, `store_items`,
  `orders`, `server_logs`) + an Alembic setup with a hand-written initial
  migration mirroring them.
- `DockerManager` (docker-py) — creates/starts/stops/removes
  `itzg/minecraft-server`-based containers per server, with RAM/port/version
  via environment variables, bind-mounting a per-server data directory.
- A from-scratch Python implementation of the Source RCON protocol
  (`rcon_client.py`) plus parsers matching the core-plugin's bridge output.
- WebSocket endpoint (`/api/servers/{id}/console/ws`) streaming
  `docker logs -f` live, and a REST endpoint relaying arbitrary RCON
  commands.
- A path-traversal-safe file manager API (list/read/write/delete) scoped to
  each server's data directory.
- Public, unauthenticated endpoints for the player website: server status
  (via RCON `papi-online`), playtime/balance leaderboards, store catalog,
  and a mocked checkout flow.
- `requirements.txt`, `Dockerfile`, `.env.example`, `README.md`.

### 3. `panel-frontend/` — React + Vite + Tailwind admin panel
- Login/Register pages wired to the backend's JWT auth.
- Dashboard listing servers with live status badges, start/stop/delete.
- A create-server wizard (name, subdomain, version, RAM).
- A live console page using `xterm.js` over the backend WebSocket, plus an
  RCON command input box.
- A simple two-pane file manager (browse + edit).
- `package.json`, `vite.config.ts`, `tailwind.config.js`, `Dockerfile` (multi-
  stage build served by an internal Nginx), `README.md`.

### 4. `player-website/` — Next.js (App Router) player site
- Home page: server status badge, player count, IP copy widget.
- Leaderboard page: top playtime + top balance (server components fetching
  from the backend).
- Store page: lists `store_items`, with a client "Buy" button calling a
  Next.js API route that proxies to the backend's mocked checkout endpoint.
- `package.json`, `next.config.js`, `tailwind.config.js`, `Dockerfile`,
  `README.md`.

### 5. Root level
- `docker-compose.yml` wiring `postgres`, `redis`, `panel-backend`,
  `panel-frontend`, `player-website`, and `nginx` (reverse proxy) together,
  with the backend given access to the Docker socket so it can orchestrate
  per-server containers.
- `nginx/nginx.conf` + `nginx/conf.d/default.conf` — example routing for
  `/api/*` → backend (incl. WebSocket upgrade for the console),
  `/panel/*` → admin panel, `/` → player website, with comments showing how
  to extend to per-server subdomains.
- `README.md` — bilingual (Turkish/English), with the architecture diagram,
  `docker compose up` setup instructions, and a "how to extend" section.

## What's stubbed / simplified

- **Payments are fully mocked.** `panel-backend`'s checkout endpoint never
  talks to a real payment provider; it marks orders `fulfilled`/`paid`
  immediately. Wiring up iyzico/Shopier (as the roadmap notes) is a
  deliberately deferred follow-up.
- **No background job runner wired up yet.** Redis is provisioned in
  docker-compose, but there is no Celery worker/beat process. Periodic sync
  of RCON `papi-balance`/`papi-playtime` into the `players` table, and
  scheduled backups into the `backups` table, are described in the READMEs
  as the natural next step but not implemented.
- **Permissions are a fixed 4-tier group model**, not a full node-based
  system like LuckPerms. `PermissionManager` is written so it's easy to
  extend later.
- **Panel-frontend path assumption:** it's served under `/panel/` by Nginx
  in the example config, but Vite's default build emits root-relative
  asset paths. For a real deployment, either set Vite's `base: "/panel/"`
  in `vite.config.ts`, or serve the panel frontend on its own subdomain
  instead of a path prefix — flagged here so it isn't missed.
- **Player UUID resolution on the store "Buy" flow is faked**
  (`crypto.randomUUID()` in `BuyButton.tsx`) since no Mojang API / login
  flow for players is implemented; a real version would resolve the
  player's true UUID (e.g. via the Mojang API or an in-game
  website-linking command) before checkout.
- **RCON password / secrets are stored in plaintext** in the `servers`
  table, exactly as the roadmap's risk section warns against for a
  production deployment — encrypting `rcon_password` at rest (e.g. with
  `cryptography.fernet`) is a recommended hardening step.
- **No automated tests** (unit/integration) were written for any of the
  four components — out of scope for this pass but a natural next step
  before accepting external contributions.
- **No CI workflow / CONTRIBUTING.md** yet, mentioned in the roadmap's
  "Faz 5" polish phase but not generated here.

## Suggested next manual steps

1. `cd core-plugin && mvn clean package` to compile the plugin once a JDK +
   Maven + internet access to the PaperMC repo are available, and copy the
   resulting jar into any server's `data/servers/<id>/plugins/` folder.
2. `docker compose up --build` from `mc-platform/` to bring up Postgres,
   Redis, the backend, both frontends, and Nginx.
3. Register a panel user, create a server from the wizard, start it, and
   confirm `papi-online` / `papi-balance` return data once a real Paper
   server + the compiled plugin are running inside the container.
4. Seed a few `store_items` rows (directly via SQL or a small admin script)
   to see the player website's store page populated.
5. Decide on a license (MIT/Apache-2.0 per the roadmap) and add a
   `LICENSE` file before publishing.
6. Consider the hardening items above (RCON password encryption, Vite
   `base` path, real UUID resolution) before using this in production.
