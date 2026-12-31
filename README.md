<div align="center">

<img src="assets/blindspot-banner.jpg" alt="Blindspot — Open-Source Anti-Xray, Anti-ESP & Anti-Freecam" width="100%" />

<h3>🛡️ Universal, Open-Source, Zero-DRM Anti-Xray, Anti-ESP &amp; Anti-Freecam</h3>

Built for **CraftBukkit · Bukkit · Spigot · Paper · Purpur · Leaf · Folia**

<br />

[![Release](https://img.shields.io/github/v/release/ParhamAl/Blindspot?style=for-the-badge&labelColor=0f172a&color=06b6d4&label=Release)](https://github.com/ParhamAl/Blindspot/releases/latest)
[![Build & Test](https://img.shields.io/github/actions/workflow/status/ParhamAl/Blindspot/build.yml?style=for-the-badge&labelColor=0f172a&color=10b981&label=CI)](https://github.com/ParhamAl/Blindspot/actions/workflows/build.yml)
![Tests Passing](https://img.shields.io/badge/Tests-37%2F37%20Passing-14b8a6?style=for-the-badge&labelColor=0f172a)
![Zero DRM](https://img.shields.io/badge/DRM-Zero%20%C2%B7%20Offline-8b5cf6?style=for-the-badge&labelColor=0f172a)

![Minecraft](https://img.shields.io/badge/Minecraft-1.16.5%20--%2026.x-6366f1?style=for-the-badge&labelColor=0f172a&logo=minecraft&logoColor=white)
![Java 8+ Bytecode](https://img.shields.io/badge/Bytecode-Java%208%2B-f59e0b?style=for-the-badge&labelColor=0f172a&logo=openjdk&logoColor=white)
![PacketEvents Bundled](https://img.shields.io/badge/PacketEvents-Bundled-0ea5e9?style=for-the-badge&labelColor=0f172a)
[![AGPL-3.0 License](https://img.shields.io/badge/License-AGPL--3.0-f43f5e?style=for-the-badge&labelColor=0f172a)](LICENSE)

<br />

[![English](https://img.shields.io/badge/Lang-English-0ea5e9?style=flat-square&labelColor=0f172a)](README.md)
[![Persian](https://img.shields.io/badge/Lang-Persian%20(FA)-10b981?style=flat-square&labelColor=0f172a)](README_FA.md)
[![Download v1.0.6](https://img.shields.io/badge/Download-v1.0.6%20JAR-8b5cf6?style=flat-square&labelColor=0f172a&logo=github)](https://github.com/ParhamAl/Blindspot/releases/latest)
[![Changelog](https://img.shields.io/badge/Changelog-v1.0.6-06b6d4?style=flat-square&labelColor=0f172a)](CHANGELOG.md)
[![Report Bug](https://img.shields.io/badge/Report-Bug-f43f5e?style=flat-square&labelColor=0f172a)](https://github.com/ParhamAl/Blindspot/issues/new?template=bug_report.md)
[![Request Feature](https://img.shields.io/badge/Request-Feature-f59e0b?style=flat-square&labelColor=0f172a)](https://github.com/ParhamAl/Blindspot/issues/new?template=feature_request.md)

<br />

[Overview](#-why-blindspot) · [Comparison](#-comparison) · [Features](#-core-protection-modules) · [Commands](#-commands--permissions) · [Placeholders](#-placeholderapi-placeholders) · [Configs](#-modular-configuration) · [Architecture](#-architecture) · [Build & Install](#-build--installation)

</div>

---

## ✨ Why Blindspot?

**Blindspot** is a single-JAR, open-source security plugin designed to neutralize **X-ray texture packs, cave finders, player/mob/chest ESP, wallhacks, freecam base-hunting, and side-channel leaks** — with **zero DRM, zero external license loaders, zero silent auto-updates, and zero telemetry**.

- **100% Open-Source (AGPL-3.0) & Offline-First** — Starts immediately with zero network requests, no Cloudflare issues, and no loader JAR downloading code at boot.
- **Universal Platform & Version Support** — Compiles against `spigot-api:1.16.5-R0.1-SNAPSHOT` targeting **Java 8 bytecode (`major version 52`)** so one JAR runs on **CraftBukkit, Bukkit, Spigot, Paper, Purpur, Leaf, and Folia** across **Minecraft 1.16.5 – 1.21+**.
- **Bundled & Relocated PacketEvents + FoliaLib** — Drop it into `plugins/` with no mandatory dependencies, and zero class conflicts even alongside an external `PacketEvents.jar`.
- **Anti-Ghost-Block Engineering** — Per-chunk generation epochs, sent-chunk confirmation, `DigValidator` instant correction, `sticky-reveal`, and `strict-close-delay-ms` hysteresis.
- **Reversible Anti-ESP Hiding** — Uses `hidePlayer`/`showPlayer` (and reflective `hideEntity`/`showEntity` on 1.18+) while tracking only entities hidden by Blindspot itself, so players/mobs cleanly reappear with armor & metadata and **vanished staff are never exposed**.
- **Dynamic World Height & State Cache** — Supports `0..256` (1.16.x) and `-64..320+` (1.17+) seamlessly with a dynamically resizing `BlockStateCache`.
- **English (`en`) & Persian (`fa`) Built-In** — Modular language files under `plugins/Blindspot/messages/`.

---

## 📊 Comparison

| Feature | Paper Built-In Anti-Xray | Closed Loader-Based Plugins | Blindspot (AGPL-3.0) |
| :--- | :---: | :---: | :---: |
| **Licensing / DRM** | Open (Paper) | Online loader + key check | **100% AGPL-3.0, Zero DRM** |
| **Offline Startup** | Yes | Often fails if license API blocked | **Always starts offline** |
| **Auto-Update Safety** | N/A | Often enabled by default | **Disabled by default** |
| **Single Folder on Linux** | N/A | Split lowercase/uppercase folders | **Single `plugins/Blindspot/`** |
| **OP Testing Default** | N/A | `op-bypass: true` confusion | **`op-bypass: false` by default** |
| **Anti-Xray (LOS + Disguises)** | Ores only (no LOS) | Yes | **Yes (3D DDA + AUTO + neighbor match)** |
| **Anti-Freecam (Hide Level + Caves)** | No | Yes | **Yes (reopens cleanly on descent)** |
| **Anti-ESP (Reversible Hide/Show)** | No | Yes | **Yes (vanish-safe + combat grace)** |
| **Folia Native Scheduling** | Yes | Yes | **Yes (`FoliaLib` relocated)** |
| **1.16.5 – 1.21+ in One JAR** | Server-matched | Mostly 1.21+ only | **Yes (Java 8 bytecode)** |
| **Built-In Languages** | — | Single/Multiple | **English (`en`) & Persian (`fa`)** |

---

## 🧩 Core Protection Modules

| Module | Highlights |
| :--- | :--- |
| **⛏️ Anti-Xray** | Masks ores, storage (chests, barrels, shulkers, hoppers, crafters, copper chests), spawners, redstone, workstations, custom blocks, and distant skybases (`Y >= 256`). Uses 3D DDA raycasting, velocity lookahead, full vein flood-reveal, sticky reveal, right-click reveal, and `DigValidator` ghost-block correction. |
| **👁️ Anti-Freecam** | Per-world **Hide Level** (`Y=16` default) fills deep air/non-occluders outside the player's server-side body radius and **automatically reopens them** as the player descends, with `strict-close-delay-ms: 10000` hysteresis and swimming/crawling/gliding support. Optional `ShaderPackServer` pack generator & embedded HTTP server (off by default). |
| **🧱 Anti-ESP** | Multi-ray line-of-sight checks (head, center, feet + hitbox padding) with staggered distance tiers (`12`/`32`/`128`), **60s combat grace**, **Glowing** exception, **Blindness/Darkness** sight caps, vanish protection, and clean restore on disable. |
| **🔇 Leak Protections** | Suppresses sounds, particles, explosions, distant equipment, and item-pickup animations behind walls. Includes **SeedVeil** (deterministic fake hashed seed), **`/locate` spoofing** (`256..768` offset), and **Xaero's / VoxelMap** fair-play tokens. |
| **🪤 Decoys & Detection** | Virtual sealed decoy ores/chests per chunk, `.schem`/`.litematic`/`.nbt` fake base template directory (`bases/`), weighted suspicion scoring, rolling 300-block **z-score** ore-ratio statistics, 5-minute rate alerts, client brand blacklist, and optional impossible-action reach checks (skips Bedrock). |
| **📣 Alerts & Web Panel** | Live staff alerts, violation history with coordinates, batched async **Discord Webhook** (up to 10 embeds, rate-limit aware), punishments **OFF by default**, and optional token-authenticated **Web Status Panel** (`127.0.0.1`, off by default). |
| **🔌 Integrations** | Optional `PlaceholderAPI`, `Geyser/Floodgate`, and `WorldEdit/FAWE` bulk chunk invalidation hooks (detected safely after `POSTWORLD` plugins load). |

---

## ⌨️ Commands & Permissions

Main command: `/blindspot` (aliases: `/bs`, `/antixray`)

<details open>
<summary><strong>🛡️ Administration & Inspection Commands</strong></summary>

| Command | Permission | Description |
| :--- | :--- | :--- |
| `/bs help` | `blindspot.command` | Show command reference |
| `/bs reload` | `blindspot.reload` | Safely reload all 5 modular YAML files (keeps active config on YAML error) |
| `/bs on \| off` | `blindspot.command` | Toggle global protection live |
| `/bs menu` | `blindspot.command` | Open interactive admin control GUI |
| `/bs stats` | `blindspot.command` | View server version, TPS, throttle multiplier, workers & chunk counts |
| `/bs score <player>` | `blindspot.command` | Inspect player's suspicion score, confidence level & violation count |
| `/bs violations <player>` | `blindspot.violations` | List recent violations with world & coordinates |
| `/bs clear <player>` | `blindspot.violations.clear` | Clear stored violations, score & triggered punishment stages |
| `/bs bypass [player]` | `blindspot.command` | Toggle manual protection bypass |
| `/bs togglereveal <category>` | `blindspot.command` | Toggle temporary reveal (`ores`, `storage`, `spawners`, `redstone`, `workstations`, `structures`, `caves`, `freecam`, `all`) |
| `/bs alerts` | `blindspot.alerts` | Toggle live staff alerts |
| `/bs debug [player]` | `blindspot.command` | Inspect detailed protection state |
| `/bs why [player]` | `blindspot.command` | Explain why protections apply or are bypassed |
| `/bs testmode` | `blindspot.command` | Temporarily suspend own bypass to preview normal player view |
| `/bs preview` | `blindspot.command` | Toggle cheater-view preview mode |
| `/bs detections` | `blindspot.command` | Open recent client brand detections GUI |
| `/bs bases` | `blindspot.command` | List fake base templates in `plugins/Blindspot/bases/` |
| `/bs panel` | `blindspot.panel` | Show built-in Web Panel URL & auth token |

</details>

<details>
<summary><strong>🔑 Permission Nodes</strong></summary>

| Permission | Default | Description |
| :--- | :--- | :--- |
| `blindspot.admin` | `op` | Full access to all admin commands & alerts |
| `blindspot.command` | `op` | Basic `/blindspot` command access |
| `blindspot.reload` | `op` | Reload configuration files |
| `blindspot.alerts` | `op` | Receive live alerts |
| `blindspot.violations` | `op` | View player violations |
| `blindspot.violations.clear` | `op` | Clear player violations |
| `blindspot.panel` | `op` | View Web Panel URL & token |
| `blindspot.bypass` | `false` | Bypass all protections (not granted to OPs unless `op-bypass: true`) |
| `blindspot.bypass.antixray` | `false` | Bypass Anti-Xray |
| `blindspot.bypass.antifreecam` | `false` | Bypass Anti-Freecam |
| `blindspot.bypass.antiesp` | `false` | Bypass Anti-ESP |
| `blindspot.bypass.detections` | `false` | Exempt from detection & punishments |

</details>

---

## 🏷️ PlaceholderAPI Placeholders

| Placeholder | Output |
| :--- | :--- |
| `%blindspot_score%` | Suspicion score (1 decimal place) |
| `%blindspot_score_int%` | Rounded integer suspicion score |
| `%blindspot_level%` / `%blindspot_confidence%` | `CLEAN` / `LOW` / `MEDIUM` / `HIGH` |
| `%blindspot_violations%` | Stored violation count |
| `%blindspot_alerts%` | `on` or `off` |
| `%blindspot_tps%` | Rolling sampled TPS |

---

## ⚙️ Modular Configuration

All files live cleanly inside `plugins/Blindspot/`:

| File | Purpose |
| :--- | :--- |
| `config.yml` | Language (`en`/`fa`), world rules (exact/wildcard/regex/`!exclude`), bypass defaults, worker pools, TPS governor, Bedrock switches, Web Panel |
| `anti-xray.yml` | Vision presets (`PERFORMANCE`/`BALANCED`/`PRECISE`/`CUSTOM`), categories, `AUTO` disguises, neighbor matching, sticky reveal, dig validation, lava, skybase |
| `anti-freecam.yml` | Per-world hide levels, strict cave radius & `strict-close-delay-ms`, swimming/crawling handling, optional Shader Blackout pack & HTTP server |
| `anti-esp.yml` | Entity groups, staggered distance tiers, combat grace, glowing/vanish, SeedVeil, `/locate` spoof, minimap guard, hidden sounds/particles/explosions/pickups |
| `detection.yml` | Virtual decoys, suspicion weights, rolling z-score stats, rate alerts, client brand list, punishments (off by default), Discord webhook |
| `messages/en.yml` · `messages/fa.yml` | English & Persian translations |

---

## 🏗️ Architecture

<details>
<summary><strong>Click to expand project source tree</strong></summary>

```text
src/main/java/dev/blindspot/
├── BlindspotPlugin.java           # Lifecycle, late soft-dep hooks, Folia-safe schedulers & API
├── api/                           # Public BlindspotApi + 4 cancellable Bukkit events
├── compat/                        # WorldHeightCompat, MaterialRegistry, BlockStateCache, VersionBridge, SchedulerBridge, Hooks
├── config/                        # BlindspotConfig (5 modular YAMLs), ConfigUpdater, MessageManager
├── core/
│   ├── model/                     # BlockPos, ChunkKey, PlayerState, RevealCategory, VisionPreset
│   ├── raycast/                   # VoxelRaycaster (3D Amanatides & Woo DDA)
│   ├── thread/                    # WorkerPool & TpsGovernor
│   └── world/                     # ChunkIndex, ChunkIndexManager, StructureTracker
├── protection/
│   ├── PacketBridge.java          # PacketEvents listener (chunk masking, SeedVeil, dig, brand, leaks)
│   ├── xray/                      # ChunkMasker, XrayRevealEngine, DigValidator
│   ├── freecam/                   # FreecamGuard, ShaderPackServer
│   └── esp/                       # AntiEspEngine (reversible hide/show), LeakGuard
├── detection/                     # DecoyManager, SuspicionTracker, ClientBrandChecker, ImpossibleActionChecks, PunishmentEngine, DiscordWebhook
├── listener/                      # BukkitProtectionListener, GuiListener
├── command/                       # BlindspotCommand, BlindspotGui
└── web/                           # WebPanelServer (optional token-auth status panel)
```

</details>

---

## 🚀 Build & Installation

### Requirements
- **Java 17+** to build from source (output JAR targets **Java 8 bytecode** for `1.16.5 – 1.21+` servers)
- **No required external plugins** — `PacketEvents 2.14.0` and `FoliaLib 0.5.1` are shaded & relocated inside the JAR.

### Quick Install
1. Download `Blindspot-1.0.0.jar` from **[Latest Release](https://github.com/ParhamAl/Blindspot/releases/latest)**.
2. Place it in your server's `plugins/` folder.
3. Start the server once to generate all 5 config files and `messages/en.yml`, `messages/fa.yml`.
4. Adjust `enabled-worlds` in `config.yml` and disable Paper/Spigot built-in Anti-Xray to avoid double-processing chunks.
5. Run `/bs reload` and test using a non-OP account (or `/bs testmode`).

### Build From Source
```bash
git clone https://github.com/ParhamAl/Blindspot.git
cd Blindspot
./gradlew build
```
Output JAR: `build/libs/Blindspot-1.0.0.jar`

> **Windows note:** Avoid cloning into a path containing `&` when running `gradlew.bat` (`cmd.exe` splits commands on `&`).

---

<div align="center">

<p>
  <a href="CHANGELOG.md">Changelog</a> · <a href="CONTRIBUTING.md">Contributing Guide</a> · <a href="SECURITY.md">Security Policy</a> · <a href="LICENSE">AGPL-3.0 License</a>
</p>

<br />

⭐ **If Blindspot helps protect your server, give it a Star!**

</div>
