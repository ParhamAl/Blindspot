# Changelog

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
