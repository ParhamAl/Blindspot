<div align="center">

<img src="assets/blindspot-banner.jpg" alt="Blindspot — Open-Source Anti-Xray, Anti-ESP & Anti-Freecam" width="100%" />

<h3>🛡️ Universal, Open-Source, Zero-DRM Anti-Xray, Anti-ESP &amp; Anti-Freecam</h3>

Built for **CraftBukkit · Bukkit · Spigot · Paper · Purpur · Leaf · Folia**

<br />

[![Release](https://img.shields.io/github/v/release/ParhamAl/Blindspot?style=for-the-badge&labelColor=0f172a&color=06b6d4&label=Release)](https://github.com/ParhamAl/Blindspot/releases/latest)
[![Build & Test](https://img.shields.io/github/actions/workflow/status/ParhamAl/Blindspot/build.yml?style=for-the-badge&labelColor=0f172a&color=10b981&label=CI)](https://github.com/ParhamAl/Blindspot/actions/workflows/build.yml)
![Tests Passing](https://img.shields.io/badge/Tests-40%2F40%20Passing-14b8a6?style=for-the-badge&labelColor=0f172a)
![Zero DRM](https://img.shields.io/badge/DRM-Zero%20%C2%B7%20Offline-8b5cf6?style=for-the-badge&labelColor=0f172a)

![Minecraft](https://img.shields.io/badge/Minecraft-1.16.5%20--%2026.x-6366f1?style=for-the-badge&labelColor=0f172a&logo=minecraft&logoColor=white)
![Java 8+ Bytecode](https://img.shields.io/badge/Bytecode-Java%208%2B-f59e0b?style=for-the-badge&labelColor=0f172a&logo=openjdk&logoColor=white)
![PacketEvents Bundled](https://img.shields.io/badge/PacketEvents-Bundled-0ea5e9?style=for-the-badge&labelColor=0f172a)
[![AGPL-3.0 License](https://img.shields.io/badge/License-AGPL--3.0-f43f5e?style=for-the-badge&labelColor=0f172a)](LICENSE)

<br />

[![English](https://img.shields.io/badge/Lang-English-0ea5e9?style=flat-square&labelColor=0f172a)](README.md)
[![Persian](https://img.shields.io/badge/Lang-Persian%20(FA)-10b981?style=flat-square&labelColor=0f172a)](README_FA.md)
[![Download v1.0.7](https://img.shields.io/badge/Download-v1.0.7%20JAR-8b5cf6?style=flat-square&labelColor=0f172a&logo=github)](https://github.com/ParhamAl/Blindspot/releases/latest)
[![Changelog](https://img.shields.io/badge/Changelog-v1.0.7-06b6d4?style=flat-square&labelColor=0f172a)](CHANGELOG.md)
[![Report Bug](https://img.shields.io/badge/Report-Bug-f43f5e?style=flat-square&labelColor=0f172a)](https://github.com/ParhamAl/Blindspot/issues/new?template=bug_report.md)
[![Request Feature](https://img.shields.io/badge/Request-Feature-f59e0b?style=flat-square&labelColor=0f172a)](https://github.com/ParhamAl/Blindspot/issues/new?template=feature_request.md)

<br />

[Overview](#-why-blindspot) · [How It Works](#-how-blindspot-works) · [Modules](#-core-protection-modules) · [Freecam Modes](#-anti-freecam-cave-modes) · [Alerts](#-zero-false-positive-staff-alerts) · [Commands](#-commands--permissions) · [Configs](#-modular-configuration) · [API](#-developer-api) · [Tests](#-testing--quality) · [Install](#-build--installation) · [FAQ](#-faq--troubleshooting) · [Contributors](#-contributors)

</div>

---

## ✨ Why Blindspot?

**Blindspot** is a single-JAR, open-source packet-level security plugin designed to neutralize **X-ray texture packs, cave finders, player/mob/chest ESP, wallhacks, freecam base-hunting, and side-channel leaks** — with **zero DRM, zero external license loaders, zero silent auto-updates, and zero telemetry**.

- **100% Open-Source (AGPL-3.0) & Offline-First** — Starts immediately with zero network requests, no Cloudflare issues, no key verification, and no loader JAR downloading code at boot.
- **Universal Platform & Version Support** — Compiled against `spigot-api:1.16.5-R0.1-SNAPSHOT` targeting **Java 8 bytecode (`major version 52`)**, so a single JAR runs on **CraftBukkit, Bukkit, Spigot, Paper, Purpur, Leaf, and Folia** across **Minecraft 1.16.5 – 26.x**.
- **Bundled & Relocated Dependencies** — Ships with shaded & relocated **PacketEvents 2.14.0** (`dev.blindspot.libs.packetevents.*`) and **FoliaLib 0.5.1** (`dev.blindspot.libs.folialib.*`) — zero required external plugins and zero class conflicts even alongside a standalone `PacketEvents.jar`.
- **High-Performance Concurrency** — Dedicated async raycast and chunk-mask worker pools, lock-free `AtomicLongArray` occluder bitsets in `ChunkIndex`, lazy sparse per-section bitsets in `CaveVisibilitySolver`, and `WrapperPlayServerMultiBlockChange` batching keep main/region and Netty threads fast.
- **Anti-Ghost-Block Engineering** — Per-chunk generation epochs, sent-chunk confirmation, `DigValidator` instant correction, `sticky-reveal`, instant `PlayerGameModeChangeEvent` / `PlayerTeleportEvent` cache refreshes, and `strict-close-delay-ms` hysteresis.
- **Reversible, Vanish-Safe Anti-ESP** — Tracks only entities hidden by Blindspot itself and cleanly restores players and non-player entities on line-of-sight return, disable, `/bs off`, or bypass — **vanished staff are never exposed**.
- **Dynamic World Height & State Cache** — Handles `0..256` (1.16.x) and `-64..320+` (1.17+) seamlessly with dynamically resizing state tables.
- **Built-In English (`en`) & Persian (`fa`)** — Complete modular translations under `plugins/Blindspot/messages/`.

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
| **TileEntity / NBT Stripping** | Engine Mode 2 partial | Varies | **Yes (`CHUNK_DATA` + `BLOCK_ENTITY_DATA`)** |
| **Anti-Freecam** | No | Basic hide-level | **Yes (`CONNECTED_CAVERN` / `ALWAYS` / `SURFACE_ONLY`)** |
| **Anti-ESP (Reversible Hide/Show)** | No | Varies | **Yes (vanish-safe + combat grace)** |
| **Zero-FP Alerts** | No | Often noisy | **Yes (`[X-Ray]` / `[Freecam]` / `[ESP]` / `[Client]`)** |
| **Folia Native Scheduling** | Yes | Varies | **Yes (`FoliaLib` relocated)** |
| **1.16.5 – 26.x in One JAR** | Server-matched | Mostly 1.21+ only | **Yes (Java 8 bytecode)** |
| **Built-In Languages** | — | Single/Multiple | **English (`en`) & Persian (`fa`)** |

---

## 🧠 How Blindspot Works

```mermaid
flowchart LR
    A["Server World & Chunks"] --> B["PacketBridge (Netty)"]
    B --> C["ChunkMasker\n(Anti-Xray + Hide-Level\n+ TileEntity Strip)"]
    C --> D["ChunkIndex\n(Lock-Free AtomicLongArray)"]
    D --> E["WorkerPool (Async)"]
    E --> F["XrayRevealEngine\n(3D DDA Raycast + Vein Flood)"]
    E --> G["CaveVisibilitySolver\n(CONNECTED_CAVERN BFS)"]
    E --> H["AntiEspEngine\n(Multi-Ray LOS + Wall Guard)"]
    F --> I["MultiBlockChange\nSection Batching"]
    G --> I
    H --> J["Reversible Hide/Show\n& Leak Suppression"]
    I --> K["Player Client"]
    J --> K
```

1. **Outbound Chunk Masking:** Even initial spawn `CHUNK_DATA` packets (sent before `PlayerJoinEvent`) are intercepted lazily so the very first chunk never leaks ores, chests, spawners, underground structures, or caves below `hide-level`.
2. **TileEntity Stripping:** Embedded `TileEntity` entries in `CHUNK_DATA` and subsequent `BLOCK_ENTITY_DATA` packets for masked blocks are stripped/cancelled, blocking ChestESP and SpawnerESP mods from reading NBT payloads.
3. **Off-Thread Reveal:** `WorkerPool` threads query lock-free `ChunkIndex` snapshots (never touching Bukkit chunks off-thread — 100% Folia-safe) and send batched `WrapperPlayServerMultiBlockChange` updates per `16×16×16` section when ores or connected cave air become genuinely reachable.
4. **Instant GameMode & Teleport Sync:** `PlayerGameModeChangeEvent` uses `event.getNewGameMode()` to immediately flip bypass flags, clear cached chunk epochs, restore Anti-ESP entities when entering bypass, and refresh visible chunks (`radius = min(12, max(6, viewDistance + 2))`). `PlayerTeleportEvent` syncs destination coordinates and world height before destination chunks arrive.

---

## 🧩 Core Protection Modules

| Module | Highlights |
| :--- | :--- |
| **⛏️ Anti-Xray** | Masks ores, storage (chests, barrels, shulkers, hoppers, crafters, copper chests), spawners, redstone, workstations, underground Trial Chambers/sculk/amethyst/rails (strictly below `hide-level` so surface builds stay untouched), hidden lava, custom blocks, and distant skybases (`Y >= 256`). Includes 3D Amanatides & Woo DDA raycasting, velocity lookahead, full vein flood-reveal, sticky reveal, right-click reveal, and `DigValidator` ghost-block auto-correction. |
| **👁️ Anti-Freecam** | Per-world `hide-level` (`52` overworld, `120` nether, `-64` end by default) masks underground air, non-occluders, and lava. Three selectable `strict-cave.mode` engines (`CONNECTED_CAVERN`, `ALWAYS`, `SURFACE_ONLY`), `strict-close-delay-ms: 10000` hysteresis, swimming/crawling/gliding body+feet seeding, and optional `ShaderPackServer` blackout pack generator (off by default). |
| **🧱 Anti-ESP** | Multi-ray line-of-sight checks (head, center, feet + hitbox padding with wall-padding guard preventing 1-block wall peeks), staggered distance tiers (`12`/`32`/`128`), **60s combat grace**, **Glowing** exception, **Blindness/Darkness** sight caps, vanish protection, and full reversible restore on disable/off/bypass. |
| **🔇 Leak Guards** | Cancels hidden sounds, particles, explosions, item pickups, and distant `ENTITY_EQUIPMENT` packets (cancels rather than sending an illegal 0-entry list, keeping GrimAC/anticheats happy). Includes **SeedVeil** (deterministic fake hashed seed), **`/locate` spoofing** (`256..768` offset), and **Xaero's / VoxelMap / JourneyMap** fair-play tokens. |
| **🪤 Decoys & Detection** | Virtual sealed decoy ores/chests per chunk, `.schem`/`.litematic`/`.nbt` fake base template directory (`bases/`), weighted suspicion scoring, rolling 300-block **z-score** ore-ratio statistics (buried ores only), 5-minute rate alerts, client brand + `REGISTER` plugin-channel cheat-mod scanning, and out-of-body reach/ESP interaction checks. |
| **📣 Alerts & Web Panel** | Categorized live staff alerts to OPs and `blindspot.alerts`/`blindspot.admin` holders plus console warnings, violation history with world & coordinates, batched async **Discord Webhook** (up to 10 embeds, rate-limit aware), punishments **OFF by default**, and optional token-authenticated **Web Status Panel** (`127.0.0.1:8765`, off by default). |
| **🔌 Integrations** | Optional `PlaceholderAPI`, `Geyser/Floodgate`, and `WorldEdit/FAWE` bulk chunk invalidation hooks (re-checked safely after `POSTWORLD` plugins finish loading). |

---

## 🕳️ Anti-Freecam Cave Modes

Configure `strict-cave.mode` in `plugins/Blindspot/anti-freecam.yml`:

| Mode | How It Works | Best For |
| :--- | :--- | :--- |
| **`CONNECTED_CAVERN`** *(default)* | Pure 6-connected air flood-fill from your server-side body up to `view-radius: 64` (max `80`) using lazy sparse per-section bitsets. No directional (`dot`) or pillar/LOS cutoffs. When underground (`eyeY < hide-level`), expansion stops strictly at `hide-level` so Freecam cannot hop up a `1×2` shaft across the sky into another cave. | **Recommended for almost all SMP/Survival servers.** Blocks underground Freecam 100% while keeping entire connected caverns smooth and open behind pillars and curves. |
| **`ALWAYS`** | Stricter wall-aware 3D BFS + Line-Of-Sight (`view-radius` up to `48`, `bend-allowance: 2`) active both above and below ground. | Maximum paranoia against seeing far down winding open tunnels. |
| **`SURFACE_ONLY`** | Masks all caves below `hide-level` while the player is on the surface; switches to full unmasked cave air once the player descends below `hide-level` (with `surface-hysteresis: 8`). Anti-Xray & Anti-ESP stay 100% active. | Servers prioritizing zero cave block updates underground over blocking underground Freecam. |

> **Why `MultiBlockChange` matters:** In `CONNECTED_CAVERN` mode, Blindspot batches updates per `16×16×16` chunk section into a single `WrapperPlayServerMultiBlockChange` packet instead of thousands of individual `BlockChange` packets — drastically reducing bandwidth and client stutter in large 1.18+ mega-caves.

---

## 🚨 Zero-False-Positive Staff Alerts

Blindspot sends categorized alerts to **every OP (`isOp()`)**, staff with `blindspot.alerts` or `blindspot.admin`, and the server console:

```text
[Blindspot] [X-Ray | MEDIUM] PlayerName -> xray-hidden-dig (Repeatedly dug masked block without LOS) @ world (124, -32, -88) Score: 60.0
```

| Category | Triggered Checks |
| :--- | :--- |
| **`[X-Ray]`** | `xray-hidden-dig` (requires **2 confirmed** non-LOS hidden digs within 60s), `ore-ratio` (buried tracked ores only — ignores exposed cave diamonds!), `ore-rate` |
| **`[Freecam]`** | `freecam-interact` (out-of-body reach `> 6.5` or interacting with sealed chests/switches through solid walls), `freecam-dig` (out-of-body dig reach) |
| **`[ESP]`** | `esp-interact` (attacking or interacting with an entity currently hidden by Anti-ESP) |
| **`[Client]`** | `client-brand` (blacklisted client brand), `client-mod` (explicit cheat-client `REGISTER` plugin channels — never flags legit mods like Fabric, Sodium, Iris, Xaero, or Voicechat) |

### Built-In False-Positive Safeguards
- **Automatic exemptions:** Spectator, Creative, active Flight (`isFlying()`), **5s** grace window after gamemode changes, **3s** grace window after teleports, and Bedrock players (when `skip-impossible-action-checks: true`).
- **Anti-spam cooldown:** **10 seconds** per player per check (distinct categories notify immediately; full violation history is still recorded).
- **Normal mining safe:** Breaking ordinary stone, deepslate, or exposed cave ores never triggers false decoy/X-ray alerts.

---

## ⌨️ Commands & Permissions

Main command: `/blindspot` (aliases: `/bs`, `/antixray`)

<details open>
<summary><strong>🛡️ Administration & Inspection Commands</strong></summary>

| Command | Permission | Description |
| :--- | :--- | :--- |
| `/bs help` | `blindspot.command` | Show command reference |
| `/bs reload` | `blindspot.reload` | Safely reload all 5 YAML files and refresh all online players' chunks |
| `/bs on \| off` | `blindspot.admin` | Toggle global protection live and refresh online chunks |
| `/bs menu` | `blindspot.admin` | Open interactive admin control GUI |
| `/bs stats` | `blindspot.command` | View version, TPS, throttle multiplier, workers, masked chunks, TileEntities stripped, disguise IDs & Anti-ESP counters |
| `/bs score <player>` | `blindspot.violations` | Inspect player's suspicion score, confidence level & violation count |
| `/bs violations <player>` | `blindspot.violations` | List recent violations with world & coordinates |
| `/bs clear <player>` | `blindspot.violations.clear` | Clear stored violations, score & triggered punishment stages |
| `/bs bypass [player]` | `blindspot.admin` | Toggle manual protection bypass and refresh chunks immediately |
| `/bs togglereveal <category>` | `blindspot.admin` | Toggle temporary reveal (`ores`, `storage`, `spawners`, `redstone`, `workstations`, `structures`, `caves`, `freecam`, `all`) |
| `/bs alerts` | `blindspot.alerts` | Toggle live staff alerts for yourself |
| `/bs debug [player]` | `blindspot.command` | Inspect detailed player protection & client brand state |
| `/bs why [player]` | `blindspot.command` | Explain why protections apply or are bypassed |
| `/bs testmode` | `blindspot.admin` | Temporarily suspend own bypass to preview normal player view |
| `/bs preview` | `blindspot.preview` | Toggle cheater-view preview mode |
| `/bs detections` | `blindspot.admin` | Open recent client brand & mod-channel detections GUI |
| `/bs bases` | `blindspot.admin` | List fake base templates in `plugins/Blindspot/bases/` |
| `/bs panel` | `blindspot.panel` | Show built-in Web Panel URL & auth token |

</details>

<details>
<summary><strong>🔑 Permission Nodes</strong></summary>

All command checks evaluate `sender.isOp() || sender.hasPermission(node) || sender.hasPermission("blindspot.admin")`.

| Permission | Default | Description |
| :--- | :--- | :--- |
| `blindspot.admin` | `op` | Full access to all admin commands, toggles & alerts |
| `blindspot.command` | `op` | Basic `/blindspot` command access (`help`, `stats`, `debug`, `why`) |
| `blindspot.reload` | `op` | Reload configuration files |
| `blindspot.alerts` | `op` | Receive live `[X-Ray]` / `[Freecam]` / `[ESP]` / `[Client]` alerts |
| `blindspot.violations` | `op` | View player scores and violation history |
| `blindspot.violations.clear` | `op` | Clear player violations |
| `blindspot.preview` | `op` | Use `/bs preview` |
| `blindspot.panel` | `op` | View Web Panel URL & token |
| `blindspot.bypass` | `false` | Bypass all protections (not granted to OPs unless `op-bypass: true`) |
| `blindspot.bypass.antixray` | `false` | Bypass Anti-Xray |
| `blindspot.bypass.antifreecam` | `false` | Bypass Anti-Freecam |
| `blindspot.bypass.antiesp` | `false` | Bypass Anti-ESP |
| `blindspot.bypass.detections` | `false` | Exempt from cheat detection & punishments |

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

All files live cleanly inside a single folder: `plugins/Blindspot/`:

| File | Key Options |
| :--- | :--- |
| `config.yml` | `language` (`en`/`fa`), `enabled-worlds` (exact, wildcard `survival_*`, `regex:...`, `!exclude`), `bypass.op-bypass` (`false`), `creative-bypass` (`false`), `spectator-bypass` (`true`), `performance.raycast-threads`, `chunk-mask-threads`, `tps-governor`, `bedrock.*`, `web-panel.*`, `updates.*` (off by default) |
| `anti-xray.yml` | `mode` (`PERFORMANCE`/`BALANCED`/`PRECISE`/`CUSTOM`), `scan-interval-ms`, `reveal-radius`, `proximity-mode`, `mining.lookahead-*`, `reveal-full-vein`, `sticky-reveal`, `dig-validation`, `lava.enabled` (`true`), `fake-blocks.mode` (`AUTO`), `match-neighbors`, `categories.*`, `custom-hidden-blocks`, `skybase.*` |
| `anti-freecam.yml` | `hide-level.default` (`52`) & per-world overrides (`world: 52`, `world_nether: 120`, `world_the_end: -64`), `strict-cave.mode` (`CONNECTED_CAVERN` / `ALWAYS` / `SURFACE_ONLY`), `shell-radius` (`16`), `view-radius` (`64`), `bend-allowance` (`2`), `max-visited-voxels` (`100000`), `max-packets-per-scan` (`16384`), `strict-close-delay-ms` (`10000`), `shader-blackout.*` |
| `anti-esp.yml` | `scan-interval-ticks` (`2`), `tiers.*` (`12`/`32`/`128`), `raycast.hitbox-padding` (`0.5`), `combat-grace-seconds` (`60`), `entities.*`, `exceptions.glowing` / `respect-vanish` / `blindness-sight-distance` / `darkness-sight-distance`, `leaks.seed-veil`, `locate-spoof`, `minimap-guard`, `hide-distant-equipment`, `suppress-hidden-*` |
| `detection.yml` | `decoys.*`, `scoring.weights.*`, `thresholds.*` (`30`/`60`/`100`), `stats.*` (z-score), `rate-alerts.*`, `client-brand.*`, `impossible-actions.*`, `punishments.enabled` (`false`), `discord.*` |
| `messages/en.yml` · `messages/fa.yml` | Complete English & Persian message files including `alert-format` |

---

## 💻 Developer API

Blindspot exposes a thread-safe, non-blocking public API via `BlindspotApiProvider.get()`:

```java
import dev.blindspot.api.BlindspotApi;
import dev.blindspot.api.BlindspotApiProvider;
import dev.blindspot.core.model.RevealCategory;
import org.bukkit.entity.Player;

BlindspotApi api = BlindspotApiProvider.get();
if (api != null && api.isProtectionEnabled()) {
    double score = api.getSuspicionScore(player.getUniqueId());
    int violations = api.getViolationCount(player.getUniqueId());
    boolean bypassed = api.isBypassed(player);
    double tps = api.getCurrentTps();

    // Temporarily reveal ores for a specific player (e.g., admin event or custom skill)
    api.setCategoryRevealed(player.getUniqueId(), RevealCategory.ORES, true);
    api.refreshView(player);
}
```

Cancellable/observable Bukkit events in `dev.blindspot.api.event`:
- `XrayFlagEvent` (cancellable before score is added)
- `XrayViolationEvent` (fired with total score and level)
- `PunishmentEvent` (cancellable before executing punishment commands)
- `BypassChangeEvent` (cancellable before changing manual bypass state)

---

## ✅ Testing & Quality

Every release is verified with **40/40 JUnit 5 unit tests** (`0` failures, `0` errors) covering real production regressions:

| Test Suite | Tests | Coverage |
| :--- | :---: | :--- |
| `CaveVisibilitySolverTest` | 9 | Long tunnels, 1-block walls, surface-to-cave isolation, cave mouths, L-corridors, diagonal corners, `CONNECTED_CAVERN` mega-caves behind pillars, `1×2` shaft anti-escape |
| `AntiEspEngineTest` | 7 | Wall-padding leak regression, glowing exception, combat grace, blindness/darkness caps, lock-free concurrency |
| `AlertAndDetectionTest` | 5 | Underground hysteresis, hidden-dig 2-hit streak, 10s alert cooldown, category classification, exemptions (Spectator/Creative/Flying/grace windows) |
| `VoxelRaycasterTest` | 5 | 3D DDA line-of-sight & face visibility |
| `PlayerStateAndChunkEpochTest` | 4 | Chunk unload cleanup, `ALL` reveal override, spawn check budget, instant GameMode flags |
| `ChunkKeyAndIndexTest` | 3 | Packed keys & lock-free `AtomicLongArray` indexing |
| `LeakGuardTest` | 3 | SeedVeil determinism, effect hiding, `/locate` spoof bounds |
| `SuspicionTrackerTest` | 3 | Rolling z-score, rate-window expiry, TPS governor budget |
| `WorldMatcherTest` | 1 | Exact, wildcard, regex & `!exclude` world rules |

---

## 🏗️ Architecture

<details>
<summary><strong>Click to expand project source tree</strong></summary>

```text
src/main/java/dev/blindspot/
├── BlindspotPlugin.java           # Lifecycle, late soft-dep hooks, Folia-safe schedulers, alert routing & API
├── api/                           # Public BlindspotApi + 4 Bukkit events
├── compat/                        # WorldHeightCompat, MaterialRegistry, BlockStateCache, VersionBridge, SchedulerBridge, Hooks
├── config/                        # BlindspotConfig (5 modular YAMLs), ConfigUpdater, MessageManager
├── core/
│   ├── model/                     # BlockPos, ChunkKey, PlayerState, RevealCategory, VisionPreset
│   ├── raycast/                   # VoxelRaycaster (3D Amanatides & Woo DDA)
│   ├── thread/                    # WorkerPool & TpsGovernor
│   └── world/                     # ChunkIndex (lock-free AtomicLongArray), ChunkIndexManager, StructureTracker
├── protection/
│   ├── PacketBridge.java          # PacketEvents listener (chunk masking, TileEntity/BE guard, SeedVeil, dig, brand, REGISTER, INTERACT_ENTITY)
│   ├── xray/                      # ChunkMasker, XrayRevealEngine (MultiBlockChange batching), DigValidator
│   ├── freecam/                   # CaveVisibilitySolver (CONNECTED_CAVERN & ALWAYS), FreecamGuard, ShaderPackServer
│   └── esp/                       # AntiEspEngine (reversible hide/show), LeakGuard
├── detection/                     # DecoyManager, SuspicionTracker, ClientBrandChecker, ImpossibleActionChecks, PunishmentEngine, DiscordWebhook
├── listener/                      # BukkitProtectionListener (GameMode/Teleport/Break/Place/Interact/Combat), GuiListener
├── command/                       # BlindspotCommand (unified hasPerm), BlindspotGui
└── web/                           # WebPanelServer (optional token-auth status panel)
```

</details>

---

## 🚀 Build & Installation

### Requirements
- **Java 17+** to build from source (output JAR targets **Java 8 bytecode** for `1.16.5 – 26.x` servers)
- **No required external plugins** — `PacketEvents 2.14.0` and `FoliaLib 0.5.1` are shaded & relocated inside the JAR.

### Quick Install
1. Download `Blindspot-1.0.7.jar` from **[Latest Release](https://github.com/ParhamAl/Blindspot/releases/latest)**.
2. Place it in your server's `plugins/` folder.
3. Disable Paper/Spigot's built-in anti-xray in `config/paper-world-defaults.yml` (`anticheat.anti-xray.enabled: false`) or `paper.yml`/`spigot.yml` so chunks aren't double-processed.
4. Start the server once to generate all 5 config files and `messages/en.yml`, `messages/fa.yml`.
5. Configure `enabled-worlds` in `config.yml`, then run `/bs reload`.
6. Test with a non-OP account — or run `/bs testmode` as an OP (`op-bypass` is already `false` by default).

### Build From Source
```bash
git clone https://github.com/ParhamAl/Blindspot.git
cd Blindspot
./gradlew build
```
Output JAR: `build/libs/Blindspot-1.0.7.jar`

> **Windows note:** Avoid cloning into a path containing `&` when running `gradlew.bat` (`cmd.exe` splits commands on `&`).

---

## ❓ FAQ & Troubleshooting

<details>
<summary><strong>Why can I still see caves when switching from Spectator back to Creative?</strong></summary>

Upgrade to **`v1.0.4+`**. Earlier versions did not listen to `PlayerGameModeChangeEvent`. Since `v1.0.4`, leaving Spectator (`spectator-bypass: true`) immediately clears cached chunk epochs and re-masks visible chunks in a radius up to `viewDistance + 2`.
</details>

<details>
<summary><strong>I'm an OP — why are ores/caves still hidden from me?</strong></summary>

By design, `bypass.op-bypass` defaults to `false` so server owners testing with OP accounts see real player protection immediately. Use `/bs bypass` to toggle bypass for yourself, or set `bypass.op-bypass: true` in `config.yml`.
</details>

<details>
<summary><strong>Does Blindspot conflict with GrimAC or an external PacketEvents plugin?</strong></summary>

No. Blindspot relocates its bundled `PacketEvents 2.14.0` to `dev.blindspot.libs.packetevents.*` and cancels hidden `ENTITY_EQUIPMENT` packets outright instead of sending an illegal empty list, avoiding `IndexOutOfBoundsException` kicks under GrimAC.
</details>

<details>
<summary><strong>Why don't Antigravity and Gemini appear in GitHub's right-hand Contributors sidebar?</strong></summary>

GitHub's native **Contributors** sidebar widget automatically hides `[bot]` accounts (such as `antigravity-for-github[bot]` and `gemini-code-assist[bot]`) even when they are included in `Co-authored-by:` commit trailers. Both assistants are credited on commits and in the section below.
</details>

---

## 👥 Contributors

<div align="center">

[![ParhamAl](https://img.shields.io/badge/ParhamAl-Creator%20%26%20Maintainer-06b6d4?style=for-the-badge&labelColor=0f172a&logo=github)](https://github.com/ParhamAl)
[![Antigravity](https://img.shields.io/badge/Antigravity-AI%20Co--Author%20(bot)-8b5cf6?style=for-the-badge&labelColor=0f172a&logo=google)](https://github.com/apps/antigravity-for-github)
[![Gemini](https://img.shields.io/badge/Gemini-AI%20Co--Author%20(bot)-10b981?style=for-the-badge&labelColor=0f172a&logo=googlegemini)](https://github.com/apps/gemini-code-assist)

<br />

<sub>Built and maintained by **ParhamAl**, with code generation, debugging, testing & documentation co-authored by **Antigravity** (`antigravity-for-github[bot]`) and **Gemini** (`gemini-code-assist[bot]`).</sub>

<br /><br />

<p>
  <a href="CHANGELOG.md">Changelog</a> · <a href="CONTRIBUTING.md">Contributing Guide</a> · <a href="SECURITY.md">Security Policy</a> · <a href="LICENSE">AGPL-3.0 License</a>
</p>

<br />

⭐ **If Blindspot helps protect your server, give it a Star!**

</div>
