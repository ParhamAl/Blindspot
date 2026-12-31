# Changelog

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
