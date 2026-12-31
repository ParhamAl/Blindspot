# Contributing to Blindspot

Thank you for your interest in contributing to **Blindspot**! Every bug report, feature request, translation update, and pull request helps keep this open-source, DRM-free anti-exploit plugin fast, accurate, and reliable.

---

## Prerequisites

- **Java 17+** (Temurin recommended; compiles Java 8 bytecode for server compatibility)
- **Git**
- Gradle wrapper is included (`./gradlew`)

## Getting Started

1. **Fork** the repository on GitHub.
2. **Clone** your fork:
   ```bash
   git clone https://github.com/<your-username>/Blindspot.git
   cd Blindspot
   ```
3. **Create a feature branch**:
   ```bash
   git checkout -b feat/my-improvement
   ```
4. **Build and run tests**:
   ```bash
   ./gradlew build
   ```
5. **Commit and push** your branch, then open a **Pull Request** against `main`.

---

## Engineering Standards

- **Folia Thread Safety:** Always schedule Bukkit/Entity work through `SchedulerBridge` (backed by relocated `FoliaLib`). Never touch live `World`/`Player` objects from worker threads.
- **Cross-Version Safety (`1.16.5 – 1.21+`):** Compile against `spigot-api:1.16.5-R0.1-SNAPSHOT` with `options.release = 8`. Resolve newer materials/APIs dynamically via `MaterialRegistry`, `WorldHeightCompat`, and `VersionBridge`.
- **Anti-Ghost-Block Discipline:** Never send block reveals for unconfirmed/unloaded chunks; always check chunk epochs and keep `DigValidator` aligned with `ChunkIndex`.
- **Zero DRM / Zero Backdoors:** Blindspot is permanently **AGPL-3.0**, offline-first, and free of license checks, loaders, or telemetry.
- **Translations:** Keep `src/main/resources/messages/en.yml` and `fa.yml` in sync when adding new message keys.

---

## Pull Request Checklist

- [ ] `./gradlew build` passes with zero errors or failing tests.
- [ ] No hardcoded paths, secrets, tokens, or debug spam committed.
- [ ] Compatible with Bukkit, Spigot, Paper, Purpur, Leaf, and Folia.
- [ ] `README.md` / `README_FA.md` updated if commands, permissions, or configs changed.
