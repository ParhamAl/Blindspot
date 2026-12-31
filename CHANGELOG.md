# Changelog

## 1.0.7 — `CONNECTED_CAVERN` Anti-Freecam & `MultiBlockChange` Batching
- Added **`CONNECTED_CAVERN`** (new default for `strict-cave.mode`): pure 6-connected air flood-fill from the player's server-side body up to `view-radius: 64` (configurable up to `80`) with **zero directional (`dot`) or LOS/pillar cutoffs**.
- Fixes **BOTH** issues simultaneously:
  - **Underground Freecam completely blocked**: digging down into rock at any Y level and toggling Freecam NEVER reveals neighboring sealed caves, mineshafts, Trial Chambers, dungeons, bases, or lava pockets behind even a 1-block wall or diagonal corner.
  - **Anti-Escape Surface Collar**: when underground (`eyeY < hide-level`), flood-fill stops strictly at `hide-level` so Freecam cannot climb a 1x2 shaft across the surface sky into a different cave.
  - **No receding walls inside open caves**: entire connected caverns open smoothly in all directions behind pillars and around curves up to 64–80 blocks.
- Batched section updates in `XrayRevealEngine` using `WrapperPlayServerMultiBlockChange` (one packet per 16×16×16 section instead of thousands of individual `BlockChange` packets) for fast, lag-free cavern loading.
- Added sparse per-section bitsets (`SparseCavernScratch`) in `CaveVisibilitySolver` with lazy stamp resets for zero-GC, minimal-RAM flood-fills.
- Added 3 unit tests in `CaveVisibilitySolverTest` (`40/40` JUnit 5 tests passing).

## 1.0.6 — Instant Full-Cave Loading (`SURFACE_ONLY`) & Zero-False-Positive Staff Alerts
- Added depth-aware `strict-cave.mode: "SURFACE_ONLY"` (default) with `surface-hysteresis: 8`: while on the surface, everything below `hide-level` is solid rock (blocks Freecam completely); once you physically descend below `hide-level`, cave air loads 100% instantly at full render distance with **zero receding deepslate walls**, while Anti-Xray (ores, storage, spawners, redstone, underground structures, TileEntity stripping) and Anti-ESP stay 100% active.
- Fixed underground lava masking in `SURFACE_ONLY` mode to hide only sealed lava pockets (all 6 neighbors occluding) when underground so natural cave lava lakes never turn into fake stone walls.
- Overhauled staff alerts for **`[X-Ray]`**, **`[Freecam]`**, **`[ESP]`**, and **`[Client]`** delivered to all OPs (`isOp()`) and staff with `blindspot.alerts` / `blindspot.admin` (plus console warnings) with world + coordinates and a 10s per-player per-check anti-spam cooldown.
- Eliminated false positives: strictly exempts Spectator, Creative, Flying, recent gamemode switches (5s), recent teleports (3s), normal stone mining, exposed cave-ore mining, and single-tick hidden-dig lag spikes (requires 2 confirmed non-LOS hidden digs within 60s).
- Added Freecam out-of-body reach/through-wall interact checks, Freecam dig-reach checks, Anti-ESP hidden-entity interaction checks, and blacklisted cheat-mod `REGISTER` plugin-channel scanning (without flagging legit Fabric/Sodium/Iris/Xaero mods).
- Fixed permission checks across all `/bs` subcommands (`hasPerm(sender, perm)` checks OP + specific node + `blindspot.admin`).
- Added `AlertAndDetectionTest` (`5` unit tests — `37/37` tests passing).

## 1.0.5 — Wall-Aware Seamless Cave Visibility (Zero Fake-Wall Pop-In)
- Replaced the naive 14-block blind sphere cave reveal with a zero-allocation, wall-aware 3D BFS + Line-Of-Sight `CaveVisibilitySolver`.
- Honest players walking inside open caves now see seamlessly up to `44` blocks ahead (`view-radius: 44`) with a `16`-block 360° connected-air corner buffer (`shell-radius: 16`) and `2`-block curve allowance (`bend-allowance: 2`) — eliminating fake stone walls popping open while walking.
- **Stronger Security**: Sealed rooms, bases, and caves behind even a 1-block solid wall or diagonal wall corner are strictly NEVER revealed (previously, the 14-block sphere leaked everything within 14 blocks through walls on chunk send).
- Fixed `ChunkMasker` initial chunk send to keep only the tight player body safety box unmasked, and limited lava masking to `worldY < hideLevel` so surface lava pools stay intact while underground lava opens smoothly with cave LOS.
- Fixed `FreecamGuard` / `XrayRevealEngine` race condition where `FreecamGuard` silently dropped expired `strictOpenCaves` entries without sending re-hide packets.
- Added burst-limited follow-up scheduling (`runAsyncLater` 50ms), immediate debounced reveal scans on nearby `CHUNK_DATA` and underground `BlockBreakEvent`, and `removeFreecamMasked` cleanup on block breaks/places/explosions.
- Added `CaveVisibilitySolverTest` (6 unit tests covering long tunnels, 1-block walls, surface-to-cave isolation, cave entrances, winding L-corridors, and diagonal wall corners — `32/32` tests passing).

## 1.0.4 — Instant GameMode/Spectator Chunk Re-Masking & Teleport Sync
- Fixed critical leak where chunks loaded while in Spectator Mode (with `spectator-bypass: true`) remained permanently unmasked in the client after switching back to Creative or Survival Mode.
- Added `PlayerGameModeChangeEvent` listener using `event.getNewGameMode()` to update `PlayerState` bypass flags immediately, restore Anti-ESP entities when entering bypass, clear per-world caches, and refresh visible chunks whenever effective bypass state changes.
- Added `PlayerTeleportEvent` listener to sync destination coordinates and world height metadata into `PlayerState` before chunks at the destination are sent.
- Expanded `refreshPlayerChunks` radius to `Math.min(12, Math.max(6, viewDistance + 2))` so edge chunks are never left stale.
- Added `refreshAllOnlinePlayerChunks()` and triggered immediate chunk refreshes on `/bs reload`, `/bs on`, `/bs off`, `/bs testmode`, `/bs preview`, and `/bs togglereveal`.
- Added unit test `gameModeFlagsUpdateImmediately()` (`26/26` unit tests passing).

## 1.0.3 — Anti-ESP Wall-Padding Fix, Lock-Free ChunkIndex & Badge Redesign
- Fixed critical Anti-ESP wall-padding leak where entities hugging the far side of a 1-block wall could leak visibility when hitbox padding landed inside the wall voxel.
- Replaced `synchronized (BitSet)` in `ChunkIndex` with a lock-free `AtomicLongArray` bitset using CAS for zero-contention concurrent raycasting.
- Upgraded `AntiEspEngine` to restore both players and non-player entities on disable, `/bs off`, and `/bs bypass ON`, and pruned stale visibility entries/entity references to prevent memory leaks.
- Added live Anti-ESP telemetry counters (`hidden`, `shown`, `active`) to `/bs stats`.
- Kept `ChunkIndex` occluder indexing active in `PacketBridge` even when X-ray & Freecam are bypassed so Anti-ESP keeps accurate wall geometry.
- Indexed newly placed protected blocks (chests, shulkers, spawners, etc.) in `BukkitProtectionListener.onBlockPlace` and marked them revealed for the placer to prevent ghosting.
- Added `AntiEspEngineTest` (7 tests) and `LeakGuardTest` (3 tests) covering wall-padding regression, glowing, combat grace, blindness/darkness, lock-free concurrency, SeedVeil, effect hiding, and `/locate` spoof bounds (`25/25` unit tests total).
- Redesigned README badges with a cohesive dark-obsidian palette, balanced rows, and crisp `Persian (FA)` label.

## 1.0.2 — Underground Structure & Lava Hiding
- Added underground structure block masking (Trial Chambers copper/tuff/vaults, Ancient City sculk, amethyst geodes, cobwebs, rails) applied strictly below `hide-level` so surface builds stay untouched.
- Enabled hidden lava masking (`lava.enabled: true`) by default so underground lava pockets do not expose cave silhouettes to X-ray or Freecam.
- Expanded `refreshPlayerChunks` radius to full player view distance (up to 8 chunks) when toggling `/bs bypass`.

## 1.0.1 — Diagnostics, Spawn Chunk & GrimAC Fixes
- Fixed initial spawn `CHUNK_DATA` packets sent before `PlayerJoinEvent` so first-join chunks are always masked.
- Stripped embedded `TileEntity` entries from `CHUNK_DATA` and cancelled `BLOCK_ENTITY_DATA` packets for hidden blocks (blocks ChestESP/SpawnerESP NBT reads).
- Fixed `ENTITY_EQUIPMENT` packet handling to cancel instead of sending an illegal 0-entry list (fixes GrimAC `IndexOutOfBoundsException` kick on Folia 26.3).
- Raised default Anti-Freecam `hide-level` from `16` to `52` for stronger underground base/cave protection.
- Added chunk-masking diagnostics (`masked chunks`, `xray`, `freecam`, `TE stripped`, disguise state IDs) in `/bs stats` and debug logs.
- Added immediate chunk refresh (`refreshPlayerChunks`) when toggling `/bs bypass`.

## 1.0.0 — Initial Open-Source Release
- Zero-DRM, offline-first architecture with shaded & relocated PacketEvents and FoliaLib.
- Compiled against `spigot-api:1.16.5-R0.1-SNAPSHOT` with Java 8 bytecode target for broad server compatibility (`1.16.5 – 1.21+`, Bukkit/Spigot/Paper/Purpur/Leaf/Folia).
- 5 modular YAML configuration files (`config.yml`, `anti-xray.yml`, `anti-freecam.yml`, `anti-esp.yml`, `detection.yml`) + English (`en`) and Persian (`fa`) translations.
- Dynamic `BlockStateCache` sizing and `WorldHeightCompat` (`0..256` on 1.16.x, `-64..320+` on 1.17+).
- Anti-Xray with 3D DDA voxel raycasting, velocity lookahead, vein flood-reveal, sticky reveal, and dig validation to prevent ghost-stone kicks.
- Anti-Freecam with per-world hide level, strict cave hysteresis (`strict-close-delay-ms`), body/feet sampling for swimming/crawling/gliding, non-full-cube occluder exclusion, and optional Shader Blackout pack generator.
- Anti-ESP with staggered distance tiers, combat grace, glowing/vanish respect, blindness/darkness handling, and side-channel leak guards (sounds, particles, explosions, pickups, equipment, SeedVeil, `/locate` spoof, minimap guard).
- Virtual honeypot decoys, weighted suspicion scorer with rolling z-score stats, rate alerts, client brand checks, async batched Discord webhook, optional token-auth web panel, PlaceholderAPI/Geyser/WorldEdit hooks, and admin GUI.
- Public thread-safe `BlindspotApi` and cancellable events (`XrayFlagEvent`, `XrayViolationEvent`, `PunishmentEvent`, `BypassChangeEvent`).
