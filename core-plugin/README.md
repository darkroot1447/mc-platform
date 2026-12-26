# core-plugin — MCPlatformCore

A Paper/Spigot plugin (Java 17, Maven) providing the in-game gameplay layer
for the MC Platform: economy, group permissions, teleport/home/warp/spawn
commands, and an **RCON data bridge** that the panel backend and player
website use to read live data out of a running server.

## Build

```bash
cd core-plugin
mvn clean package
# -> target/MCPlatformCore-1.0.0.jar
```

Drop the resulting jar into a Paper server's `plugins/` folder. Requires
Paper/Spigot 1.20.x and Java 17+. The SQLite JDBC driver is shaded into the
jar, so no external dependency needs to be installed on the server.

## Player-facing commands

| Command | Description |
|---|---|
| `/balance [player]` (`/bal`, `/money`) | Show your or another player's balance |
| `/pay <player> <amount>` | Transfer money to another player |
| `/eco <give\|take\|set> <player> <amount>` | Admin-only economy management (`mcplatform.admin.eco`) |
| `/tp <player>` | Teleport to a player |
| `/home <set\|list\|delete\|go> [name]` | Manage personal homes |
| `/warp <set\|list\|delete\|tp> [name]` | Manage server warps (`mcplatform.warp` to set/delete) |
| `/spawn` | Teleport to the configured spawn point |
| `/setgroup <player> <admin\|mod\|vip\|player>` | Change a player's permission group (`mcplatform.admin.permissions`) |

## Permission groups

A simple, fixed 4-tier group model backed by SQLite (`player_groups` table),
implemented in `PermissionManager`:

- `admin` — full access (eco management, permission management, warps)
- `mod` — warp management
- `vip` — cosmetic/VIP flag only (`mcplatform.group.vip`), extend as needed
- `player` — default, no extra nodes

Group membership persists independently of Bukkit's OP flag, so it survives
restarts and can be changed remotely via RCON (`/setgroup`).

## RCON data bridge (how the panel/website read server data)

Rather than opening an extra HTTP port inside the Minecraft process (which
would need its own auth/TLS story and compete with the game loop), this
plugin exposes three **RCON-callable commands** that print a single
machine-parseable line per call. The panel backend already needs an RCON
connection to the server for admin commands, so it reuses the same
connection to query game data — no second protocol, no second port.

Enable RCON in the server's `server.properties`:

```properties
enable-rcon=true
rcon.port=25575
rcon.password=<the password stored in the servers.rcon_password column>
```

### Commands and exact output format

All three commands are safe to call from RCON (no permission node required
for the bridge commands themselves, since RCON access is already
admin-equivalent).

**`papi-balance <player>`**
```
PLAYER_DATA|<uuid>|<username>|<balance>|<playtime_minutes>
```
Example: `PLAYER_DATA|8667ba71-b85a-4004-af54-457a9734eed7|Notch|1250.5|734`

**`papi-online`**
```
ONLINE_LIST|<count>|<comma,separated,names>
```
Example: `ONLINE_LIST|3|Notch,Jeb_,Dinnerbone` (or `ONLINE_LIST|0|` when empty)

**`papi-playtime <player>`**
```
PLAYTIME|<uuid>|<username>|<playtime_minutes>
```
Example: `PLAYTIME|8667ba71-b85a-4004-af54-457a9734eed7|Notch|734`

On any error (missing argument, etc.) the plugin instead prints:
```
ERROR|<reason>
```

The panel backend's `rcon.py` module (see `panel-backend/README.md`) sends
these commands over the RCON protocol and splits the response on `|` to
parse it — see `panel-backend/app/services/rcon_client.py` for the matching
client-side parser.

## Database

Uses a single SQLite file (`plugins/MCPlatformCore/data.db` by default,
configurable in `config.yml`). Tables: `players`, `player_groups`, `homes`,
`warps`, `eco_log`. This is local per-server game data; it is distinct from
the panel's PostgreSQL database, which stores panel-level `players` rows
synced/derived from this data via RCON polling.

## Internal "Vault-like" API

Other modules in this plugin (or future plugins, if split into a proper
API jar) can depend on `com.mcplatform.core.economy.EconomyAPI` exactly like
they would depend on Vault's `Economy` interface: `getBalance`, `deposit`,
`withdraw`, `setBalance`, `has`. It intentionally mirrors Vault's method
names/semantics so swapping in real Vault+EssentialsX-style integration
later is a drop-in change.
