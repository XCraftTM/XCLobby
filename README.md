# XCLobby

Modern, lightweight Lobby system for **Paper / Purpur / Leaf 26.3+ (Java 25)**, built with native Adventure MiniMessage, native Paper Brigadier commands, shaded [Okaeri Configs](https://github.com/OkaeriPoland/okaeri-configs), live Velocity Server-Switcher, and optional **Calagopus Panel API** server start/stop integration.

## Features

- **Live Server-Switcher GUI** (`RECOVERY_COMPASS`):
  - Per-player auto-refreshing chest menu with live player count, server version, and color-coded status (`Online`, `Starting`, `Stopping`, `Offline`)
  - Background asynchronous Minecraft Server List Ping (lag-free, cached)
  - Direct Velocity switching via the BungeeCord plugin messaging channel (`Connect`)
  - **Calagopus Panel API integration** (optional per server): view real-time container power state via `GET /api/client/servers/{id}/resources` and start/stop servers right from the GUI via `POST /api/client/servers/{id}/power`
  - Custom Base64 skull textures via Paper's native `PlayerProfile` API (no HeadDatabase dependency)
- **Lobby Hotbar Items** (PDC-tagged, fully configurable):
  - **Back To Spawn** (`NETHER_STAR`) — instant spawn teleport + sound
  - **Server-Switcher** (`RECOVERY_COMPASS`) — opens the live server switcher menu
  - **Player-Hider** (`LIME_DYE` / `RED_DYE`) — toggles player visibility (auto-hides newly joining players too)
  - **Throw-Item** (`BLAZE_POWDER`) — dash boost forward on Q-drop or right-click with configurable velocity and cooldown
- **Lobby Protection & Spawn**:
  - Configurable spawn teleport on join & void fall (`y < void-y`)
  - Adventure mode, full health/food, silent join/quit, customizable welcome title + sound
  - Protects against damage, hunger, block break/place, item drop/pickup/craft/consume, inventory movement, and mob spawning (bypassed in Creative mode or with `xclobby.bypass.build`)
- **Commands**:
  - `/fly` — toggle flight with upward boost
  - `/fix` — reset hotbar, gamemode, health/food, and teleport to spawn
  - `/setspawn` — save current player position as the lobby spawn
  - `/xclobby` (`/xcl`) `[reload | info | gui]` — admin reload, version info, or open switcher GUI

## Permissions

| Permission | Description |
| --- | --- |
| `xclobby.command.fly` | Use `/fly` |
| `xclobby.command.fix` | Use `/fix` |
| `xclobby.admin.setspawn` | Use `/setspawn` |
| `xclobby.admin.reload` | Use `/xclobby reload` |
| `xclobby.bypass.build` | Bypass lobby build/inventory protection outside Creative mode |
| `xclobby.server.manage` | Start and stop any Calagopus-linked server from the GUI |
| `xclobby.server.start.<id>` | Start a specific server from the GUI |
| `xclobby.server.stop.<id>` | Stop a specific server from the GUI |
| `xclobby.server.access.<id>` | Access a server that has `require-permission: true` |

## Building

```bash
./gradlew build
```

The shaded JAR is written to `build/libs/xc-lobby-<version>.jar`.

## License

Licensed under the [MIT License](LICENSE).
