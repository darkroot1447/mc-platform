# panel-backend — MC Platform Panel API

FastAPI backend powering the Aternos-style server management panel. Handles
auth, per-server Docker container lifecycle, live console streaming, RCON
command relay (including the core-plugin's data bridge), a path-safe file
manager, and the public read endpoints the player website uses.

## Stack

- **FastAPI** + **Pydantic v2** for the HTTP/WebSocket API
- **SQLAlchemy 2.0** + **Alembic** for the PostgreSQL schema/migrations
- **python-jose** + **passlib[bcrypt]** for JWT auth and password hashing
- **docker-py** (Docker SDK for Python) for container orchestration
- **A hand-rolled RCON client** (`app/services/rcon_client.py`) implementing
  the Source RCON protocol used by Minecraft servers

## Running locally (without Docker Compose)

```bash
cd panel-backend
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env   # edit DATABASE_URL etc.

# apply migrations
alembic upgrade head

# run the API
uvicorn app.main:app --reload --port 8000
```

The API will be available at `http://localhost:8000`, with interactive docs
at `http://localhost:8000/docs`.

Usually, though, you'll run this via the root `docker-compose.yml`, which
also provisions PostgreSQL, Redis and Nginx — see the repository root
README for the one-command setup.

## Environment variables

See `.env.example` for the full list. Key ones:

| Variable | Purpose |
|---|---|
| `DATABASE_URL` | SQLAlchemy connection string (PostgreSQL) |
| `JWT_SECRET_KEY` | Secret used to sign access tokens — **change in production** |
| `DOCKER_HOST` | Docker daemon socket/URL the backend manages containers through |
| `MINECRAFT_DOCKER_IMAGE` | Base image for server containers (default `itzg/minecraft-server`) |
| `SERVERS_DATA_DIR` | Host directory where each server's `/data` volume lives |
| `MC_PORT_RANGE_START` / `MC_PORT_RANGE_END` | Port range auto-allocated to new servers |

## How a server is created

1. `POST /api/servers` allocates a free port + RCON port, generates a random
   RCON password, inserts a `servers` row, then calls `docker_manager.create_container`.
2. That creates (but does not start) an `itzg/minecraft-server`-based
   container, configured via environment variables (`TYPE=PAPER`,
   `VERSION`, `MEMORY`, `ENABLE_RCON`, `RCON_PASSWORD`, …), bind-mounting
   `SERVERS_DATA_DIR/<server_id>` to `/data`.
3. Operators drop the compiled `core-plugin/target/MCPlatformCore-*.jar`
   into `SERVERS_DATA_DIR/<server_id>/plugins/` before first start (or
   automate this in CI) — the itzg image auto-loads anything in `plugins/`.
4. `POST /api/servers/{id}/start` starts the container. The panel/website
   can then reach the plugin's RCON bridge commands
   (`papi-balance`, `papi-online`, `papi-playtime`) to read live game data —
   see `app/services/rcon_client.py` and `core-plugin/README.md`.

## RCON bridge usage

`app/services/rcon_client.py` implements the raw Source RCON protocol
(auth + exec packets) and includes parsers (`parse_player_data`,
`parse_online_list`, `parse_playtime`) that match exactly the line formats
the core plugin's `/papi-*` commands print. `app/api/public.py` and
`app/api/console.py` both use this to power:

- `/api/public/servers/{id}/status` → online flag + live player count
- `/api/public/servers/{id}/leaderboard/*` → read from the `players` table,
  which is kept in sync by polling `papi-balance`/`papi-playtime` (a
  Celery/cron job doing this periodic sync is a natural next step — see
  `BUILD_SUMMARY.md` at the repo root for suggested follow-ups)
- `/api/servers/{id}/console/command` → generic RCON passthrough for the
  admin console input box in the frontend

## File manager safety

`app/services/file_manager.py` resolves every requested path against the
server's data root with `os.path.realpath` + `os.path.commonpath`, raising
`PathTraversalError` before touching the filesystem if the resolved path
would escape that root (e.g. `../../etc/passwd`). All three file endpoints
(`GET`, `PUT`, `DELETE` under `/api/servers/{id}/files`) go through this
check.

## Database migrations

```bash
alembic revision --autogenerate -m "describe your change"
alembic upgrade head
```

`alembic/versions/0001_initial.py` creates all 8 tables from the roadmap
(`users`, `servers`, `backups`, `players`, `permissions`, `store_items`,
`orders`, `server_logs`) and is hand-written to mirror `app/models/*.py`
exactly.
