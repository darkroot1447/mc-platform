# MC Platform — Minecraft Sunucu Platformu / Minecraft Server Hosting Platform

> 🇹🇷 Aternos tarzı sunucu yönetim paneli + LeaderOS tarzı oyuncu web sitesi + özel yazılmış core plugin.
> 🇬🇧 An Aternos-style server management panel + a LeaderOS-style player website + a custom core gameplay plugin.

```
                        ┌──────────────────────────┐
                        │        VDS / Host         │
                        │                          │
  ┌───────────────┐      │  ┌──────────────────────┐  │
  │   Admin Web   │◄─────┼──┤   Panel API (FastAPI) │  │
  │  (React/Vite) │      │  │  - Auth (JWT)         │  │
  └───────────────┘      │  │  - Docker SDK         │  │
                        │  │  - WebSocket (console) │  │
  ┌───────────────┐      │  │  - RCON bridge        │  │
  │ Player Website│◄─────┼──┤  - Scheduled jobs     │  │
  │  (Next.js)    │      │  └──────────┬───────────┘  │
  └───────────────┘      │             │               │
                        │   ┌─────────▼─────────┐    │
                        │   │   Docker Engine     │    │
                        │   │  ┌───────┐┌───────┐ │    │
                        │   │  │ MC #1 ││ MC #2 │ │    │
                        │   │  │ Paper ││ Paper │ │    │
                        │   │  │+Core  ││+Core  │ │    │
                        │   │  │Plugin ││Plugin │ │    │
                        │   │  └───────┘└───────┘ │    │
                        │   └─────────────────────┘    │
                        │                               │
                        │   PostgreSQL (shared DB)      │
                        │   Redis (cache/queue)         │
                        └──────────────────────────────┘
```

## 🇹🇷 Proje Hakkında

Bu açık kaynak proje, bir VDS üzerinde çalışan, tamamen kendi altyapısıyla
Minecraft sunucusu barındırma platformu sunar:

- **core-plugin/** — Java (Paper API) ile yazılmış, SQLite destekli ekonomi
  sistemi, grup tabanlı izin sistemi, temel komutlar (`/tp`, `/home`,
  `/warp`, `/spawn`) ve panelin RCON üzerinden okuyabileceği bir veri köprüsü.
- **panel-backend/** — FastAPI tabanlı, JWT kimlik doğrulama, Docker SDK ile
  container yönetimi, canlı konsol için WebSocket, RCON istemcisi ve dosya
  yöneticisi API'si içeren backend.
- **panel-frontend/** — React + Vite + Tailwind tabanlı Aternos benzeri
  yönetim paneli.
- **player-website/** — Next.js tabanlı, LeaderOS benzeri oyuncu web sitesi
  (liderlik tablosu, mağaza, sunucu durumu).

### Kurulum

```bash
git clone https://github.com/darkroot1447/mc-platform.git
cd mc-platform
cp panel-backend/.env.example panel-backend/.env
cp player-website/.env.example player-website/.env.local
docker compose up --build
```

5-10 dakika içinde ayağa kalkar:
- Panel: `http://localhost/panel/`
- Oyuncu sitesi: `http://localhost/`
- Backend API docs: `http://localhost:8000/docs`

İlk Minecraft sunucunuzu panelden oluşturduktan sonra, derlenmiş
`core-plugin/target/MCPlatformCore-*.jar` dosyasını
`data/servers/<server_id>/plugins/` klasörüne kopyalayıp sunucuyu başlatın.

### Nasıl genişletilir?

- **Gerçek ödeme entegrasyonu:** `panel-backend/app/api/public.py` içindeki
  mocked `checkout` fonksiyonunu iyzico/Shopier sandbox API'siyle değiştirin.
- **Otomatik yedekleme:** `backups` tablosu zaten şemada var; bir Celery
  görevi (`redis` zaten kurulu) ekleyip periyodik olarak
  `data/servers/<id>` dizinini sıkıştırıp yedekleyebilirsiniz.
- **Çoklu sunucu subdomain yönlendirmesi:** `nginx/conf.d/default.conf`
  içine her sunucu için ayrı bir `server {}` bloğu ekleyin (örnek
  yorumlarda açıklanmıştır).
- **Gerçek LuckPerms-tarzı izinler:** `core-plugin`'deki `PermissionManager`
  sınıfını genişletip node-bazlı kalıtım ekleyebilirsiniz.

---

## 🇬🇧 About

This open-source project is a self-hosted Minecraft server hosting
platform for a VDS, combining:

- **core-plugin/** — A Java (Paper API) plugin providing a SQLite-backed
  economy system, a group-based permission system, basic gameplay commands
  (`/tp`, `/home`, `/warp`, `/spawn`), and an RCON data bridge the panel can
  query for live data.
- **panel-backend/** — A FastAPI backend with JWT auth, Docker SDK-based
  container orchestration, a WebSocket live console, a hand-rolled RCON
  client, and a path-safe file manager API.
- **panel-frontend/** — An Aternos-style React + Vite + Tailwind admin
  panel: server CRUD, a create-server wizard, a live console (xterm.js),
  and a file manager UI.
- **player-website/** — A LeaderOS-style Next.js website per server:
  live status badge, IP copy widget, leaderboards, and a store page with a
  mocked checkout flow.

### Quick start

```bash
git clone https://github.com/darkroot1447/mc-platform.git
cd mc-platform
cp panel-backend/.env.example panel-backend/.env
cp player-website/.env.example player-website/.env.local
docker compose up --build
```

Within a few minutes you'll have:
- Admin panel at `http://localhost/panel/`
- Player website at `http://localhost/`
- Backend API docs at `http://localhost:8000/docs`

After creating your first server from the panel, copy the compiled
`core-plugin/target/MCPlatformCore-*.jar` into
`data/servers/<server_id>/plugins/` before starting it (the
`itzg/minecraft-server` image auto-loads anything placed there).

### How to extend

- **Real payments:** swap the mocked `checkout` logic in
  `panel-backend/app/api/public.py` for a sandboxed iyzico/Shopier
  integration.
- **Automated backups:** the `backups` table already exists in the schema;
  add a Celery beat task (Redis is already provisioned) that tars/gzips
  `data/servers/<id>` on a schedule and inserts a row.
- **Multi-server subdomain routing:** add one `server {}` block per
  Minecraft server in `nginx/conf.d/default.conf` (see the inline comments
  for the pattern).
- **Richer permissions:** extend `PermissionManager` in `core-plugin` with
  node-based inheritance instead of the fixed 4-tier group model.

### Component overview

| Component | Tech | Responsibility |
|---|---|---|
| core-plugin | Java 17 / Paper API / Maven | Economy, permissions, commands, RCON data bridge |
| panel-backend | Python / FastAPI / SQLAlchemy / Alembic | Auth, container orchestration, console streaming, file manager |
| panel-frontend | React / Vite / Tailwind / xterm.js | Admin UI |
| player-website | Next.js (App Router) | Public server status, leaderboard, store |
| postgres | PostgreSQL 16 | Shared relational database |
| redis | Redis 7 | Cache / future task queue |
| nginx | Nginx | Reverse proxy, routing |

### License

No license has been selected yet. Add a `LICENSE` file before accepting
contributions or granting reuse rights.

### Repository layout

```
mc-platform/
├── core-plugin/        # Java Paper/Spigot plugin (Maven)
├── panel-backend/      # FastAPI backend
├── panel-frontend/     # React admin panel
├── player-website/     # Next.js player-facing site
├── nginx/              # Reverse proxy config
├── docker-compose.yml  # One-command local/VDS deployment
└── BUILD_SUMMARY.md    # What was generated, what's stubbed, next steps
```
