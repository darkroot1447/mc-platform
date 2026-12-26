# panel-frontend — MC Platform Admin Panel

React + Vite + TailwindCSS admin interface for the panel backend — the
Aternos-style "create/start/stop/manage a Minecraft server" UI.

## Stack

- React 18 + React Router 6
- Vite 5 (dev server + build)
- TailwindCSS 3
- `xterm.js` for the live console terminal
- `axios` for HTTP, native `WebSocket` for the console log stream

## Pages

| Route | Page |
|---|---|
| `/login`, `/register` | Auth |
| `/` | Dashboard — list of your servers, start/stop/delete |
| `/servers/new` | Create-server wizard (name, subdomain, version, RAM) |
| `/servers/:id/console` | Live console (WebSocket log stream + RCON command box) |
| `/servers/:id/files` | File manager (browse/edit files in the server's data volume) |

## Running locally

```bash
cd panel-frontend
npm install
npm run dev
```

Opens on `http://localhost:5173`. The dev server proxies `/api/*` requests
to `http://localhost:8000` (the panel-backend) — see `vite.config.ts`. In
production (via the root `docker-compose.yml` + Nginx), set
`VITE_API_BASE_URL` at build time if the backend is not reachable at `/api`
on the same origin.

## Build

```bash
npm run build
# -> dist/, served by Nginx in production (see root docker-compose.yml)
```

## Auth flow

JWT access tokens returned by `POST /api/auth/login` are stored in
`localStorage` (`mcplatform_token`) and attached as `Authorization: Bearer
<token>` on every request via an axios interceptor (`src/api/client.ts`).
`AuthContext` wraps the whole app and `RequireAuth` in `App.tsx` redirects
unauthenticated users to `/login`.
