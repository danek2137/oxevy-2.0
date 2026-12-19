<div align="center">
 <img src="images/oxevy-watermark.png" alt="Oxevy logo" width="640" />
</div>

<div align="center">

**THIS PROJECT IS IN BETA**


[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)
[![Version](https://img.shields.io/badge/version-7.3.4-blue.svg)](https://github.com/danek2137/oxevy-2.0/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-brightgreen.svg)](https://www.minecraft.net/)
[![Fabric](https://img.shields.io/badge/Fabric-loader-orange.svg)](https://fabricmc.net/)
[![MCEF](https://img.shields.io/badge/required-MCEF-red.svg)](https://modrinth.com/mod/mcef-modern)

</div>

## Requirements MCEF is mandatory

Oxevy renders **all of its menus through the browser** (main menu, ClickGUI,
pause screen, accounts, cosmetics, config manager). That means:

| Requirement | Version |
|---|---|
| Java | 21+ |
| Minecraft | **1.21.11** |
| Fabric Loader | 0.19.x+ (with Fabric API) |
| **MCEF (`mcef-modern`)** | **`0.3.3+mc1.21.11.jcef146.0.10`** [Modrinth](https://modrinth.com/mod/mcef-modern) |

**You need MCEF to run Oxevy.** Without `mcef-modern` installed the mod is
rejected by Fabric Loader (it is declared as a hard dependency), and without a
working JCEF the UI cannot render.

## Installation (players)

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 1.21.11 +
 Fabric API.
2. Install **[MCEF (`mcef-modern`)](https://modrinth.com/mod/mcef-modern)** 
 the version above. It also needs a working JCEF (bundled with the mod on
 most platforms).
3. Drop `oxevy-7.3.4.jar` from the [latest release](https://github.com/danek2137/oxevy-2.0/releases)
 into your `mods` folder.
4. Launch the game Oxevy opens its own main menu.

## Minecraft versions / branches

The project is split into one branch per supported Minecraft version:

| Branch | Minecraft | Status |
|---|---|---|
| [`main`](https://github.com/danek2137/oxevy-2.0) / [`1.21.11`](https://github.com/danek2137/oxevy-2.0/tree/1.21.11) | 1.21.11 | **Mainline current development** (web UIs, MCEF, config share codes) |
| [`1.21.8`](https://github.com/danek2137/oxevy-2.0/tree/1.21.8) | 1.21.8 | **Outdated not mainline.** Frozen snapshot, no MCEF/web-UI updates |
| [`1.21.4`](https://github.com/danek2137/oxevy-2.0/tree/1.21.4) | 1.21.4 | **Outdated not mainline.** Frozen snapshot, no MCEF/web-UI updates |

Only **1.21.11** is mainline. The 1.21.8 / 1.21.4 branches are kept for
players on older versions and do not receive new features MCEF-backed web
UIs are 1.21.11-only. Ready-made jars for every supported version are attached
to each [release](https://github.com/danek2137/oxevy-2.0/releases).

## Features

- **Web-based UI** main menu, ClickGUI, pause screen, accounts and cosmetics
 screens rendered in-engine, transparent liquid-glass styling.
- **Config manager** save / load / modify / delete named configs, with
 **share codes** (`OXEVY1D:…`) so you can send a whole config to a friend as
 a single string, or export/import `.json` files. The same panel opens from
 the main menu and from the ClickGUI's *Configs* tab.
- **Modules** combat, movement, render, HUD, misc and client modules with
 keybinds, friends and profiles.
- **Cosmetics** capes, skins and head accessories, rendered on your player.
- **AI via MCP** ask an AI assistant in-game through any
 [Model Context Protocol](https://modelcontextprotocol.io) server. See below.

## AI via MCP (how to connect)

The **AI** module (Client category) is a **MCP client over stdio**. It spawns
any MCP server you configure, speaks the standard JSON-RPC handshake
(`initialize` → `notifications/initialized` → `tools/list`), and then calls a
tool with your prompt when you use the `.ai` command. Replies print in chat.

### 1. Connect (in game)

Open the ClickGUI (**Right Shift** → *Client* → *AI*) and set:

| Setting | What it does | Example |
|---|---|---|
| `Command` | The MCP server command to spawn (stdio transport) | `claude mcp serve` |
| `Tool` | The tool to call with your prompt (default `chat`). If the tool is missing, the first tool with a string prompt field is used | `chat` |

### 2. Example connections

**Claude Code as the MCP server** (default, needs the `claude` CLI on PATH):

```
Command:  claude mcp serve
Tool:     chat
```

```
.ai what is the best crystal pvp strategy
```

**Any stdio MCP server** works the same way. Examples:

```
Command:  npx -y @modelcontextprotocol/server-memory
Tool:     (auto: first string tool)
```

```
.ai store this fact: my base is at 1200 64 -450
```

```
Command:  node /home/danek/my-mcp-server/server.js
Tool:     ask
```

If your own server exposes a tool like this:

```json
{
  "name": "ask",
  "inputSchema": {
    "type": "object",
    "properties": { "prompt": { "type": "string" } }
  }
}
```

then `.ai hello there` sends `tools/call` with `{"prompt": "hello there"}`
(the module finds the first string property of the tool's schema
automatically and uses it as the prompt argument).

### 3. What happens under the hood

```
Oxevy                          MCP server
  │  ── initialize ──────────────▶
  │  ◀─ capabilities, serverInfo ─
  │  ── notifications/initialized▶
  │  ── tools/list ───────────────▶
  │  ◀─ tools ────────────────────
  │  ── tools/call {prompt} ─────▶   (.ai <prompt>)
  │  ◀─ content[] text ───────────
```

- Everything runs on a background thread; the game never blocks.
- Server → client requests (`ping`, sampling) get a polite
 "method not supported" response.
- The process is killed on module disable and restarted on the next `.ai`.

### 4. Troubleshooting

| Chat says | Meaning |
|---|---|
| `AI error: MCP server exposes no tools` | Handshake worked, but the server has no tools to call |
| `AI error: MCP server did not answer initialize within 30s` | The command failed to start or the server is slow (npx download). Try again once installed |
| `AI error: {"code":-32601,...}` | The `Tool` name is wrong — check spelling, or leave `chat` for auto-pick |
| Command not found | The command binary is not on the game's PATH — use an absolute path in `Command` |

## Building (developers)

```bash
git clone https://github.com/danek2137/oxevy-2.0.git
cd oxevy-2.0
./gradlew build
# jar lands in build/libs/
```

Cross-version builds from a checkout (per-version profiles live in `versions/`):

```bash
./gradlew build -PmcVersion=1.21.8
./gradlew build -PmcVersion=1.21.4
```

`libs/` must contain the `mcef-modern` jar (used for compile-time API access
only it is *not* nested into the output jar).

On Linux, the build also compiles and bundles the native MPRIS music bridge;
building it requires CMake, a C++17 compiler, `pkg-config`, and the D-Bus
development headers (`dbus-1`).

## Preview

### OyVey-ported
![Original UI](images/ui.png)

### Oxevy UI
![Old UI](images/ui1.png)
![New UI](images/ui2.png)

made by
Built with: ChatGPT • DeepSeek • OpenCode • Gemini • Cursor
## License
[GPL-3.0-only with the Minecraft Linking Exception](LICENSE). See [NOTICE](NOTICE) for third-party attributions.

### Oxevy bundle main-menu code
The Oxevy bundle main-menu and interactive menu code is Copyright (c) Polyfrost
and licensed under GPL-3.0 with the Minecraft Linking Exception. See NOTICE for
the original source attribution.

### orginaly based on OyVey-ported
