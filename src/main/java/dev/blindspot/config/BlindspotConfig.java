package dev.blindspot.config;

import dev.blindspot.core.model.VisionPreset;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Immutable snapshot of all 5 modular Blindspot configuration files.
 * A failed reload never corrupts the currently active settings.
 */
public final class BlindspotConfig {

    // config.yml
    private final String language;
    private final boolean enabled;
    private final boolean debug;
    private final List<String> worldRules;
    private final boolean opBypass;
    private final boolean creativeBypass;
    private final boolean spectatorBypass;
    private final int raycastThreads;
    private final int chunkMaskThreads;
    private final boolean tpsGovernorEnabled;
    private final double tpsThreshold;
    private final double tpsMaxStretch;
    private final boolean protectKeepAlive;
    private final int maxPendingChunkTasks;
    private final boolean bedrockSkipImpossible;
    private final boolean bedrockSkipShader;
    private final boolean bedrockAntiXray;
    private final boolean bedrockAntiEsp;
    private final boolean bedrockAntiFreecam;
    private final boolean webPanelEnabled;
    private final String webPanelBind;
    private final int webPanelPort;
    private final String webPanelToken;
    private final boolean webPanelReadOnly;

    // anti-xray.yml
    private final boolean antiXrayEnabled;
    private final VisionPreset visionPreset;
    private final long xrayScanIntervalMs;
    private final int xrayRevealRadius;
    private final boolean proximityMode;
    private final boolean proximityCylinder;
    private final int proximityDistance;
    private final int lookaheadTicks;
    private final int lookaheadDistance;
    private final int ignoreLightDistance;
    private final boolean revealFullVein;
    private final int maxVeinSize;
    private final int keepRevealedDistance;
    private final boolean stickyReveal;
    private final boolean rightClickReveal;
    private final double rightClickMaxDistance;
    private final long rightClickCooldownMs;
    private final boolean digValidationEnabled;
    private final boolean digAutoCorrect;
    private final boolean hideLava;
    private final int lavaEyeSight;
    private final Set<String> lavaWorlds;
    private final boolean fakeMatchNeighbors;
    private final String fakeOverworldAbove;
    private final String fakeOverworldBelow;
    private final String fakeNether;
    private final String fakeEnd;
    private final boolean hideOres;
    private final boolean hideStorage;
    private final boolean hideSpawners;
    private final boolean hideRedstone;
    private final boolean hideWorkstations;
    private final boolean hideStructures;
    private final Set<String> customHiddenBlocks;
    private final int structureOpeningMargin;
    private final boolean persistDungeons;
    private final boolean skybaseEnabled;
    private final int skybaseMinDistance;
    private final int skybaseMinY;
    private final boolean warnNativeAntiXray;

    // anti-freecam.yml
    private final boolean antiFreecamEnabled;
    private final int defaultHideLevel;
    private final Map<String, Integer> worldHideLevels;
    private final boolean strictCaveEnabled;
    private final String strictCaveMode;
    private final int surfaceHysteresis;
    private final int strictCaveRadius;
    private final int strictCaveViewRadius;
    private final int strictCaveBendAllowance;
    private final int strictCaveMaxVisited;
    private final int strictCaveMaxPacketsPerScan;
    private final long strictCloseDelayMs;
    private final boolean includeBodyCenterAndFeet;
    private final boolean ignoreNonFullOccluders;
    private final boolean shaderBlackoutEnabled;
    private final String shaderWarningText;
    private final boolean shaderGenerateZip;
    private final boolean shaderHttpEnabled;
    private final String shaderHttpBind;
    private final int shaderHttpPort;
    private final String shaderHttpPublicUrl;
    private final boolean shaderSendOnJoin;
    private final boolean shaderRequired;
    private final boolean cameraReturnEnabled;

    // anti-esp.yml
    private final boolean antiEspEnabled;
    private final int espScanIntervalTicks;
    private final int espCloseDistance;
    private final int espMidDistance;
    private final int espMaxDistance;
    private final double espHitboxPadding;
    private final boolean espCheckF5;
    private final long espMinVisibleMs;
    private final int espHideAfterMissed;
    private final long combatGraceMs;
    private final boolean filterSpawnPackets;
    private final int maxSpawnChecksPer50ms;
    private final boolean hidePlayers;
    private final boolean hideMobs;
    private final boolean hideStorageCarts;
    private final boolean hideBoats;
    private final boolean hideMinecarts;
    private final boolean hideItemFrames;
    private final boolean hidePaintings;
    private final boolean hideDroppedItems;
    private final boolean hideXpOrbs;
    private final boolean hideProjectiles;
    private final boolean allowGlowing;
    private final boolean respectVanish;
    private final double blindnessSight;
    private final double darknessSight;
    private final boolean seedVeilEnabled;
    private final String seedVeilSalt;
    private final boolean locateSpoofEnabled;
    private final int locateMinOffset;
    private final int locateMaxOffset;
    private final boolean minimapGuardEnabled;
    private final boolean minimapXaeros;
    private final boolean minimapVoxel;
    private final boolean minimapJourney;
    private final boolean hideHealth;
    private final boolean hideDistantEquipment;
    private final double distantEquipmentDistance;
    private final boolean suppressHiddenSounds;
    private final boolean suppressHiddenParticles;
    private final boolean suppressHiddenExplosions;
    private final boolean suppressHiddenPickups;
    private final boolean hideLocatorBar;

    // detection.yml
    private final boolean detectionEnabled;
    private final boolean decoysEnabled;
    private final int decoyOresPerChunk;
    private final double decoyChestChance;
    private final int decoyMinY;
    private final int decoyMaxY;
    private final Set<String> decoyWorlds;
    private final boolean fakeBasesEnabled;
    private final double weightDecoyOre;
    private final double weightDecoyChest;
    private final double weightNearDecoy;
    private final long nearDecoyCooldownMs;
    private final double weightHiddenOreApproach;
    private final double weightOreRatio;
    private final double weightOreRate;
    private final double weightClientBrand;
    private final double thresholdLow;
    private final double thresholdMedium;
    private final double thresholdHigh;
    private final int statsWindowSize;
    private final int statsMinSamples;
    private final double statsZThreshold;
    private final long rateWindowMs;
    private final int rateDiamond;
    private final int rateAncientDebris;
    private final int rateEmerald;
    private final int maxViolationsPerPlayer;
    private final boolean clientBrandEnabled;
    private final String clientBrandAction;
    private final List<String> clientBrandBlacklist;
    private final boolean impossibleActionsEnabled;
    private final double maxReachInteract;
    private final boolean checkDigWithoutLos;
    private final boolean punishmentsEnabled;
    private final List<PunishmentStage> punishmentStages;
    private final boolean discordEnabled;
    private final String discordWebhookUrl;
    private final String discordUsername;
    private final String discordMinLevel;

    // Compiled world matchers
    private final List<WorldRule> compiledIncludeRules;
    private final List<WorldRule> compiledExcludeRules;

    private BlindspotConfig(FileConfiguration main, FileConfiguration xray,
                            FileConfiguration freecam, FileConfiguration esp,
                            FileConfiguration det) {
        // config.yml
        this.language = main.getString("language", "en").toLowerCase(Locale.ROOT);
        this.enabled = main.getBoolean("enabled", true);
        this.debug = main.getBoolean("debug", false);
        this.worldRules = new ArrayList<String>(main.getStringList("enabled-worlds"));
        this.opBypass = main.getBoolean("bypass.op-bypass", false);
        this.creativeBypass = main.getBoolean("bypass.creative-bypass", false);
        this.spectatorBypass = main.getBoolean("bypass.spectator-bypass", true);
        int defaultWorkers = clamp(Math.max(2, Runtime.getRuntime().availableProcessors() / 2), 2, 8);
        int rc = main.getInt("performance.raycast-threads", 0);
        int cm = main.getInt("performance.chunk-mask-threads", 0);
        this.raycastThreads = rc <= 0 ? defaultWorkers : clamp(rc, 1, 16);
        this.chunkMaskThreads = cm <= 0 ? defaultWorkers : clamp(cm, 1, 16);
        this.tpsGovernorEnabled = main.getBoolean("performance.tps-governor.enabled", true);
        this.tpsThreshold = clampDouble(main.getDouble("performance.tps-governor.threshold", 18.0), 5.0, 20.0);
        this.tpsMaxStretch = clampDouble(main.getDouble("performance.tps-governor.max-stretch-multiplier", 4.0), 1.0, 10.0);
        this.protectKeepAlive = main.getBoolean("performance.tps-governor.protect-keepalive", true);
        this.maxPendingChunkTasks = clamp(main.getInt("performance.tps-governor.max-pending-chunk-tasks", 128), 16, 4096);
        this.bedrockSkipImpossible = main.getBoolean("bedrock.skip-impossible-action-checks", true);
        this.bedrockSkipShader = main.getBoolean("bedrock.skip-shader-blackout", true);
        this.bedrockAntiXray = main.getBoolean("bedrock.enable-anti-xray", true);
        this.bedrockAntiEsp = main.getBoolean("bedrock.enable-anti-esp", true);
        this.bedrockAntiFreecam = main.getBoolean("bedrock.enable-anti-freecam", true);
        this.webPanelEnabled = main.getBoolean("web-panel.enabled", false);
        this.webPanelBind = main.getString("web-panel.bind-address", "127.0.0.1");
        this.webPanelPort = clamp(main.getInt("web-panel.port", 8765), 1024, 65535);
        this.webPanelToken = main.getString("web-panel.auth-token", "");
        this.webPanelReadOnly = main.getBoolean("web-panel.read-only", true);

        // anti-xray.yml
        this.antiXrayEnabled = xray.getBoolean("enabled", true);
        this.visionPreset = VisionPreset.parse(xray.getString("mode", "BALANCED"));
        long rawInterval = xray.getLong("scan-interval-ms", visionPreset.getScanIntervalMs());
        int rawRadius = xray.getInt("reveal-radius", visionPreset.getRevealRadius());
        if (visionPreset != VisionPreset.CUSTOM) {
            rawInterval = visionPreset.getScanIntervalMs();
            rawRadius = visionPreset.getRevealRadius();
        }
        this.xrayScanIntervalMs = clampLong(rawInterval, 25L, 2000L);
        this.xrayRevealRadius = clamp(rawRadius, 8, 96);
        this.proximityMode = xray.getBoolean("proximity-mode.enabled", false);
        this.proximityCylinder = "CYLINDER".equalsIgnoreCase(xray.getString("proximity-mode.shape", "SPHERE"));
        this.proximityDistance = clamp(xray.getInt("proximity-mode.distance", 10), 2, 48);
        this.lookaheadTicks = clamp(xray.getInt("mining.lookahead-ticks", 3), 0, 10);
        this.lookaheadDistance = clamp(xray.getInt("mining.lookahead-distance", 12), 2, 32);
        this.ignoreLightDistance = clamp(xray.getInt("mining.ignore-light-distance", 6), 0, 24);
        this.revealFullVein = xray.getBoolean("mining.reveal-full-vein", true);
        this.maxVeinSize = clamp(xray.getInt("mining.max-vein-size", 24), 1, 128);
        this.keepRevealedDistance = clamp(xray.getInt("mining.keep-revealed-distance", 48), 8, 128);
        this.stickyReveal = xray.getBoolean("mining.sticky-reveal", true);
        this.rightClickReveal = xray.getBoolean("mining.right-click-reveal.enabled", true);
        this.rightClickMaxDistance = clampDouble(xray.getDouble("mining.right-click-reveal.max-distance", 6.0), 2.0, 10.0);
        this.rightClickCooldownMs = clampLong(xray.getLong("mining.right-click-reveal.cooldown-ms", 150L), 0L, 5000L);
        this.digValidationEnabled = xray.getBoolean("mining.dig-validation.enabled", true);
        this.digAutoCorrect = xray.getBoolean("mining.dig-validation.auto-correct-ghost-blocks", true);
        this.hideLava = xray.getBoolean("lava.enabled", true);
        this.lavaEyeSight = clamp(xray.getInt("lava.eye-sight-distance", 5), 1, 16);
        this.lavaWorlds = new HashSet<String>(xray.getStringList("lava.worlds"));
        this.fakeMatchNeighbors = xray.getBoolean("fake-blocks.match-neighbors", true);
        this.fakeOverworldAbove = xray.getString("fake-blocks.overworld-above-zero", "STONE");
        this.fakeOverworldBelow = xray.getString("fake-blocks.overworld-below-zero", "DEEPSLATE");
        this.fakeNether = xray.getString("fake-blocks.nether", "NETHERRACK");
        this.fakeEnd = xray.getString("fake-blocks.end", "END_STONE");
        this.hideOres = xray.getBoolean("categories.ores", true);
        this.hideStorage = xray.getBoolean("categories.storage", true);
        this.hideSpawners = xray.getBoolean("categories.spawners", true);
        this.hideRedstone = xray.getBoolean("categories.redstone", true);
        this.hideWorkstations = xray.getBoolean("categories.workstations", true);
        this.hideStructures = xray.getBoolean("categories.structures", true);
        Set<String> customSet = new HashSet<String>();
        for (String s : xray.getStringList("custom-hidden-blocks")) {
            if (s != null && !s.trim().isEmpty()) {
                customSet.add(s.trim().toUpperCase(Locale.ROOT));
            }
        }
        this.customHiddenBlocks = Collections.unmodifiableSet(customSet);
        this.structureOpeningMargin = clamp(xray.getInt("structures.opening-margin", 12), 0, 32);
        this.persistDungeons = xray.getBoolean("structures.persist-dungeons", true);
        this.skybaseEnabled = xray.getBoolean("skybase.enabled", true);
        this.skybaseMinDistance = clamp(xray.getInt("skybase.min-distance", 64), 16, 256);
        this.skybaseMinY = clamp(xray.getInt("skybase.min-y", 256), 64, 320);
        this.warnNativeAntiXray = xray.getBoolean("warn-native-anti-xray", true);

        // anti-freecam.yml
        this.antiFreecamEnabled = freecam.getBoolean("enabled", true);
        this.defaultHideLevel = freecam.getInt("hide-level.default", 52);
        Map<String, Integer> levels = new HashMap<String, Integer>();
        ConfigurationSection wSection = freecam.getConfigurationSection("hide-level.worlds");
        if (wSection != null) {
            for (String key : wSection.getKeys(false)) {
                levels.put(key, wSection.getInt(key, defaultHideLevel));
            }
        }
        this.worldHideLevels = Collections.unmodifiableMap(levels);
        this.strictCaveEnabled = freecam.getBoolean("strict-cave.enabled", true);
        String rawMode = freecam.getString("strict-cave.mode", "CONNECTED_CAVERN");
        if ("ALWAYS".equalsIgnoreCase(rawMode)) {
            this.strictCaveMode = "ALWAYS";
        } else if ("SURFACE_ONLY".equalsIgnoreCase(rawMode)) {
            this.strictCaveMode = "SURFACE_ONLY";
        } else {
            this.strictCaveMode = "CONNECTED_CAVERN";
        }
        this.surfaceHysteresis = clamp(freecam.getInt("strict-cave.surface-hysteresis", 8), 2, 24);
        this.strictCaveRadius = clamp(freecam.getInt("strict-cave.shell-radius", 16), 4, 32);
        this.strictCaveViewRadius = clamp(freecam.getInt("strict-cave.view-radius", 64), 16, 80);
        this.strictCaveBendAllowance = clamp(freecam.getInt("strict-cave.bend-allowance", 2), 0, 4);
        this.strictCaveMaxVisited = clamp(freecam.getInt("strict-cave.max-visited-voxels", 100000), 4096, 200000);
        this.strictCaveMaxPacketsPerScan = clamp(freecam.getInt("strict-cave.max-packets-per-scan", 16384), 256, 32768);
        this.strictCloseDelayMs = clampLong(freecam.getLong("strict-cave.strict-close-delay-ms", 10000L), 500L, 60000L);
        this.includeBodyCenterAndFeet = freecam.getBoolean("strict-cave.include-body-center-and-feet", true);
        this.ignoreNonFullOccluders = freecam.getBoolean("strict-cave.ignore-non-full-occluders", true);
        this.shaderBlackoutEnabled = freecam.getBoolean("shader-blackout.enabled", false);
        this.shaderWarningText = freecam.getString("shader-blackout.warning-text", "Freecam is disabled on this server");
        this.shaderGenerateZip = freecam.getBoolean("shader-blackout.generate-pack-zip", true);
        this.shaderHttpEnabled = freecam.getBoolean("shader-blackout.http-server.enabled", false);
        this.shaderHttpBind = freecam.getString("shader-blackout.http-server.bind-address", "0.0.0.0");
        this.shaderHttpPort = clamp(freecam.getInt("shader-blackout.http-server.port", 8766), 1024, 65535);
        this.shaderHttpPublicUrl = freecam.getString("shader-blackout.http-server.public-url", "");
        this.shaderSendOnJoin = freecam.getBoolean("shader-blackout.http-server.send-on-join", false);
        this.shaderRequired = freecam.getBoolean("shader-blackout.http-server.required", false);
        this.cameraReturnEnabled = freecam.getBoolean("camera-return.enabled", false);

        // anti-esp.yml
        this.antiEspEnabled = esp.getBoolean("enabled", true);
        this.espScanIntervalTicks = clamp(esp.getInt("scan-interval-ticks", 2), 1, 20);
        this.espCloseDistance = clamp(esp.getInt("tiers.close-distance", 12), 4, 64);
        this.espMidDistance = clamp(esp.getInt("tiers.mid-distance", 32), espCloseDistance, 128);
        this.espMaxDistance = clamp(esp.getInt("tiers.max-distance", 128), espMidDistance, 256);
        this.espHitboxPadding = clampDouble(esp.getDouble("raycast.hitbox-padding", 0.5), 0.0, 2.0);
        this.espCheckF5 = esp.getBoolean("raycast.check-f5-camera", true);
        this.espMinVisibleMs = clampLong(esp.getLong("raycast.min-visible-ms", 1000L), 0L, 10000L);
        this.espHideAfterMissed = clamp(esp.getInt("raycast.hide-after-missed-scans", 2), 1, 10);
        this.combatGraceMs = clampLong(esp.getLong("raycast.combat-grace-seconds", 60L), 0L, 300L) * 1000L;
        this.filterSpawnPackets = esp.getBoolean("raycast.filter-spawn-packets", true);
        this.maxSpawnChecksPer50ms = clamp(esp.getInt("raycast.max-spawn-checks-per-50ms", 48), 4, 256);
        this.hidePlayers = esp.getBoolean("entities.players", true);
        this.hideMobs = esp.getBoolean("entities.mobs", true);
        this.hideStorageCarts = esp.getBoolean("entities.storage-carts", true);
        this.hideBoats = esp.getBoolean("entities.boats", false);
        this.hideMinecarts = esp.getBoolean("entities.minecarts", false);
        this.hideItemFrames = esp.getBoolean("entities.item-frames", false);
        this.hidePaintings = esp.getBoolean("entities.paintings", false);
        this.hideDroppedItems = esp.getBoolean("entities.dropped-items", true);
        this.hideXpOrbs = esp.getBoolean("entities.xp-orbs", true);
        this.hideProjectiles = esp.getBoolean("entities.projectiles", false);
        this.allowGlowing = esp.getBoolean("exceptions.glowing", true);
        this.respectVanish = esp.getBoolean("exceptions.respect-vanish", true);
        this.blindnessSight = clampDouble(esp.getDouble("exceptions.blindness-sight-distance", 6.0), 1.0, 64.0);
        this.darknessSight = clampDouble(esp.getDouble("exceptions.darkness-sight-distance", 18.0), 1.0, 64.0);
        this.seedVeilEnabled = esp.getBoolean("leaks.seed-veil.enabled", true);
        this.seedVeilSalt = esp.getString("leaks.seed-veil.salt", "blindspot-default-salt");
        this.locateSpoofEnabled = esp.getBoolean("leaks.locate-spoof.enabled", true);
        this.locateMinOffset = clamp(esp.getInt("leaks.locate-spoof.min-offset", 256), 16, 4096);
        this.locateMaxOffset = clamp(esp.getInt("leaks.locate-spoof.max-offset", 768), locateMinOffset, 8192);
        this.minimapGuardEnabled = esp.getBoolean("leaks.minimap-guard.enabled", true);
        this.minimapXaeros = esp.getBoolean("leaks.minimap-guard.xaeros", true);
        this.minimapVoxel = esp.getBoolean("leaks.minimap-guard.voxelmap", true);
        this.minimapJourney = esp.getBoolean("leaks.minimap-guard.journeymap", true);
        this.hideHealth = esp.getBoolean("leaks.hide-health", true);
        this.hideDistantEquipment = esp.getBoolean("leaks.hide-distant-equipment.enabled", true);
        this.distantEquipmentDistance = clampDouble(esp.getDouble("leaks.hide-distant-equipment.distance", 48.0), 8.0, 160.0);
        this.suppressHiddenSounds = esp.getBoolean("leaks.suppress-hidden-sounds", true);
        this.suppressHiddenParticles = esp.getBoolean("leaks.suppress-hidden-particles", true);
        this.suppressHiddenExplosions = esp.getBoolean("leaks.suppress-hidden-explosions", true);
        this.suppressHiddenPickups = esp.getBoolean("leaks.suppress-hidden-pickups", true);
        this.hideLocatorBar = esp.getBoolean("leaks.hide-locator-bar", true);

        // detection.yml
        this.detectionEnabled = det.getBoolean("enabled", true);
        this.decoysEnabled = det.getBoolean("decoys.enabled", true);
        this.decoyOresPerChunk = clamp(det.getInt("decoys.ores-per-chunk", 2), 0, 16);
        this.decoyChestChance = clampDouble(det.getDouble("decoys.chests-chance", 0.08), 0.0, 1.0);
        this.decoyMinY = det.getInt("decoys.min-y", -50);
        this.decoyMaxY = det.getInt("decoys.max-y", 48);
        this.decoyWorlds = new HashSet<String>(det.getStringList("decoys.worlds"));
        this.fakeBasesEnabled = det.getBoolean("decoys.fake-bases-enabled", false);
        this.weightDecoyOre = det.getDouble("scoring.weights.decoy-ore", 30.0);
        this.weightDecoyChest = det.getDouble("scoring.weights.decoy-chest", 40.0);
        this.weightNearDecoy = det.getDouble("scoring.weights.near-decoy", 5.0);
        this.nearDecoyCooldownMs = clampLong(det.getLong("scoring.weights.near-decoy-cooldown-seconds", 10L), 1L, 300L) * 1000L;
        this.weightHiddenOreApproach = det.getDouble("scoring.weights.hidden-ore-approach", 15.0);
        this.weightOreRatio = det.getDouble("scoring.weights.ore-ratio", 8.0);
        this.weightOreRate = det.getDouble("scoring.weights.ore-rate", 20.0);
        this.weightClientBrand = det.getDouble("scoring.weights.client-brand", 60.0);
        this.thresholdLow = det.getDouble("scoring.thresholds.low", 30.0);
        this.thresholdMedium = det.getDouble("scoring.thresholds.medium", 60.0);
        this.thresholdHigh = det.getDouble("scoring.thresholds.high", 100.0);
        this.statsWindowSize = clamp(det.getInt("scoring.stats.window-size", 300), 50, 2000);
        this.statsMinSamples = clamp(det.getInt("scoring.stats.min-samples", 120), 20, statsWindowSize);
        this.statsZThreshold = clampDouble(det.getDouble("scoring.stats.z-score-threshold", 3.5), 1.5, 10.0);
        this.rateWindowMs = clampLong(det.getLong("scoring.rate-alerts.window-seconds", 300L), 30L, 3600L) * 1000L;
        this.rateDiamond = clamp(det.getInt("scoring.rate-alerts.diamond", 16), 1, 500);
        this.rateAncientDebris = clamp(det.getInt("scoring.rate-alerts.ancient-debris", 8), 1, 500);
        this.rateEmerald = clamp(det.getInt("scoring.rate-alerts.emerald", 10), 1, 500);
        this.maxViolationsPerPlayer = clamp(det.getInt("scoring.max-violations-per-player", 100), 10, 500);
        this.clientBrandEnabled = det.getBoolean("client-brand.enabled", true);
        this.clientBrandAction = det.getString("client-brand.action", "ALERT").toUpperCase(Locale.ROOT);
        List<String> blacklist = new ArrayList<String>();
        for (String b : det.getStringList("client-brand.blacklist")) {
            if (b != null && !b.trim().isEmpty()) {
                blacklist.add(b.trim().toLowerCase(Locale.ROOT));
            }
        }
        this.clientBrandBlacklist = Collections.unmodifiableList(blacklist);
        this.impossibleActionsEnabled = det.getBoolean("impossible-actions.enabled", true);
        this.maxReachInteract = clampDouble(det.getDouble("impossible-actions.max-reach-interact", 6.5), 4.0, 12.0);
        this.checkDigWithoutLos = det.getBoolean("impossible-actions.check-dig-without-los", true);
        this.punishmentsEnabled = det.getBoolean("punishments.enabled", false);
        List<PunishmentStage> stages = new ArrayList<PunishmentStage>();
        List<Map<?, ?>> rawStages = det.getMapList("punishments.stages");
        for (Map<?, ?> map : rawStages) {
            Object thObj = map.get("threshold");
            Object cmdObj = map.get("commands");
            if (thObj instanceof Number && cmdObj instanceof List) {
                int th = ((Number) thObj).intValue();
                List<String> cmds = new ArrayList<String>();
                for (Object c : (List<?>) cmdObj) {
                    if (c != null) cmds.add(String.valueOf(c));
                }
                if (!cmds.isEmpty()) {
                    stages.add(new PunishmentStage(th, Collections.unmodifiableList(cmds)));
                }
            }
        }
        this.punishmentStages = Collections.unmodifiableList(stages);
        this.discordEnabled = det.getBoolean("discord.enabled", false);
        this.discordWebhookUrl = det.getString("discord.webhook-url", "");
        this.discordUsername = det.getString("discord.username", "Blindspot");
        this.discordMinLevel = det.getString("discord.min-level", "MEDIUM").toUpperCase(Locale.ROOT);

        // Compile world matching rules
        List<WorldRule> includes = new ArrayList<WorldRule>();
        List<WorldRule> excludes = new ArrayList<WorldRule>();
        for (String raw : this.worldRules) {
            if (raw == null || raw.trim().isEmpty()) continue;
            String trimmed = raw.trim();
            if (trimmed.startsWith("!")) {
                excludes.add(WorldRule.compile(trimmed.substring(1)));
            } else {
                includes.add(WorldRule.compile(trimmed));
            }
        }
        this.compiledIncludeRules = Collections.unmodifiableList(includes);
        this.compiledExcludeRules = Collections.unmodifiableList(excludes);
    }

    public static BlindspotConfig load(JavaPlugin plugin) {
        FileConfiguration main = ConfigUpdater.loadOrSave(plugin, "config.yml");
        FileConfiguration xray = ConfigUpdater.loadOrSave(plugin, "anti-xray.yml");
        FileConfiguration freecam = ConfigUpdater.loadOrSave(plugin, "anti-freecam.yml");
        FileConfiguration esp = ConfigUpdater.loadOrSave(plugin, "anti-esp.yml");
        FileConfiguration det = ConfigUpdater.loadOrSave(plugin, "detection.yml");
        return new BlindspotConfig(main, xray, freecam, esp, det);
    }

    public static BlindspotConfig fromMemory(FileConfiguration main, FileConfiguration xray,
                                             FileConfiguration freecam, FileConfiguration esp,
                                             FileConfiguration det) {
        return new BlindspotConfig(main, xray, freecam, esp, det);
    }

    public boolean isWorldEnabled(String worldName) {
        if (worldName == null) return false;
        return matchesWorldRules(worldName, compiledIncludeRules, compiledExcludeRules);
    }

    public static boolean matchesWorldRules(String worldName, List<WorldRule> includes, List<WorldRule> excludes) {
        for (WorldRule ex : excludes) {
            if (ex.matches(worldName)) return false;
        }
        if (includes.isEmpty()) return true;
        for (WorldRule inc : includes) {
            if (inc.matches(worldName)) return true;
        }
        return false;
    }

    public int getHideLevelForWorld(String worldName) {
        Integer custom = worldHideLevels.get(worldName);
        return custom != null ? custom : defaultHideLevel;
    }

    public boolean isLavaHiddenInWorld(String worldName) {
        return hideLava && (lavaWorlds.isEmpty() || lavaWorlds.contains(worldName));
    }

    public boolean isDecoyEnabledInWorld(String worldName) {
        return decoysEnabled && (decoyWorlds.isEmpty() || decoyWorlds.contains(worldName));
    }

    public String classifyLevel(double score) {
        if (score >= thresholdHigh) return "HIGH";
        if (score >= thresholdMedium) return "MEDIUM";
        if (score >= thresholdLow) return "LOW";
        return "CLEAN";
    }

    public int levelSeverity(String level) {
        if ("HIGH".equalsIgnoreCase(level)) return 3;
        if ("MEDIUM".equalsIgnoreCase(level)) return 2;
        if ("LOW".equalsIgnoreCase(level)) return 1;
        return 0;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static long clampLong(long value, long min, long max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clampDouble(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public static final class WorldRule {
        private final String exact;
        private final Pattern regex;

        private WorldRule(String exact, Pattern regex) {
            this.exact = exact;
            this.regex = regex;
        }

        public static WorldRule compile(String rule) {
            if (rule.startsWith("regex:")) {
                return new WorldRule(null, Pattern.compile(rule.substring("regex:".length())));
            }
            if (rule.contains("*") || rule.contains("?")) {
                StringBuilder sb = new StringBuilder("^");
                for (int i = 0; i < rule.length(); i++) {
                    char c = rule.charAt(i);
                    if (c == '*') {
                        sb.append(".*");
                    } else if (c == '?') {
                        sb.append('.');
                    } else if ("\\.[]{}()+-^$|".indexOf(c) >= 0) {
                        sb.append('\\').append(c);
                    } else {
                        sb.append(c);
                    }
                }
                sb.append('$');
                return new WorldRule(null, Pattern.compile(sb.toString(), Pattern.CASE_INSENSITIVE));
            }
            return new WorldRule(rule, null);
        }

        public boolean matches(String worldName) {
            if (exact != null) {
                return exact.equalsIgnoreCase(worldName);
            }
            return regex.matcher(worldName).matches();
        }
    }

    public static final class PunishmentStage {
        private final int threshold;
        private final List<String> commands;

        public PunishmentStage(int threshold, List<String> commands) {
            this.threshold = threshold;
            this.commands = commands;
        }

        public int getThreshold() { return threshold; }
        public List<String> getCommands() { return commands; }
    }

    // Getters
    public String getLanguage() { return language; }
    public boolean isEnabled() { return enabled; }
    public boolean isDebug() { return debug; }
    public List<String> getWorldRules() { return worldRules; }
    public boolean isOpBypass() { return opBypass; }
    public boolean isCreativeBypass() { return creativeBypass; }
    public boolean isSpectatorBypass() { return spectatorBypass; }
    public int getRaycastThreads() { return raycastThreads; }
    public int getChunkMaskThreads() { return chunkMaskThreads; }
    public boolean isTpsGovernorEnabled() { return tpsGovernorEnabled; }
    public double getTpsThreshold() { return tpsThreshold; }
    public double getTpsMaxStretch() { return tpsMaxStretch; }
    public boolean isProtectKeepAlive() { return protectKeepAlive; }
    public int getMaxPendingChunkTasks() { return maxPendingChunkTasks; }
    public boolean isBedrockSkipImpossible() { return bedrockSkipImpossible; }
    public boolean isBedrockSkipShader() { return bedrockSkipShader; }
    public boolean isBedrockAntiXray() { return bedrockAntiXray; }
    public boolean isBedrockAntiEsp() { return bedrockAntiEsp; }
    public boolean isBedrockAntiFreecam() { return bedrockAntiFreecam; }
    public boolean isWebPanelEnabled() { return webPanelEnabled; }
    public String getWebPanelBind() { return webPanelBind; }
    public int getWebPanelPort() { return webPanelPort; }
    public String getWebPanelToken() { return webPanelToken; }
    public boolean isWebPanelReadOnly() { return webPanelReadOnly; }

    public boolean isAntiXrayEnabled() { return antiXrayEnabled; }
    public VisionPreset getVisionPreset() { return visionPreset; }
    public long getXrayScanIntervalMs() { return xrayScanIntervalMs; }
    public int getXrayRevealRadius() { return xrayRevealRadius; }
    public boolean isProximityMode() { return proximityMode; }
    public boolean isProximityCylinder() { return proximityCylinder; }
    public int getProximityDistance() { return proximityDistance; }
    public int getLookaheadTicks() { return lookaheadTicks; }
    public int getLookaheadDistance() { return lookaheadDistance; }
    public int getIgnoreLightDistance() { return ignoreLightDistance; }
    public boolean isRevealFullVein() { return revealFullVein; }
    public int getMaxVeinSize() { return maxVeinSize; }
    public int getKeepRevealedDistance() { return keepRevealedDistance; }
    public boolean isStickyReveal() { return stickyReveal; }
    public boolean isRightClickReveal() { return rightClickReveal; }
    public double getRightClickMaxDistance() { return rightClickMaxDistance; }
    public long getRightClickCooldownMs() { return rightClickCooldownMs; }
    public boolean isDigValidationEnabled() { return digValidationEnabled; }
    public boolean isDigAutoCorrect() { return digAutoCorrect; }
    public boolean isHideLava() { return hideLava; }
    public int getLavaEyeSight() { return lavaEyeSight; }
    public boolean isFakeMatchNeighbors() { return fakeMatchNeighbors; }
    public String getFakeOverworldAbove() { return fakeOverworldAbove; }
    public String getFakeOverworldBelow() { return fakeOverworldBelow; }
    public String getFakeNether() { return fakeNether; }
    public String getFakeEnd() { return fakeEnd; }
    public boolean isHideOres() { return hideOres; }
    public boolean isHideStorage() { return hideStorage; }
    public boolean isHideSpawners() { return hideSpawners; }
    public boolean isHideRedstone() { return hideRedstone; }
    public boolean isHideWorkstations() { return hideWorkstations; }
    public boolean isHideStructures() { return hideStructures; }
    public Set<String> getCustomHiddenBlocks() { return customHiddenBlocks; }
    public int getStructureOpeningMargin() { return structureOpeningMargin; }
    public boolean isPersistDungeons() { return persistDungeons; }
    public boolean isSkybaseEnabled() { return skybaseEnabled; }
    public int getSkybaseMinDistance() { return skybaseMinDistance; }
    public int getSkybaseMinY() { return skybaseMinY; }
    public boolean isWarnNativeAntiXray() { return warnNativeAntiXray; }

    public boolean isAntiFreecamEnabled() { return antiFreecamEnabled; }
    public int getDefaultHideLevel() { return defaultHideLevel; }
    public boolean isStrictCaveEnabled() { return strictCaveEnabled; }
    public String getStrictCaveMode() { return strictCaveMode; }
    public boolean isSurfaceOnlyCaveMode() { return "SURFACE_ONLY".equalsIgnoreCase(strictCaveMode); }
    public boolean isConnectedCavernMode() { return "CONNECTED_CAVERN".equalsIgnoreCase(strictCaveMode); }
    public int getSurfaceHysteresis() { return surfaceHysteresis; }
    public int getStrictCaveRadius() { return strictCaveRadius; }
    public int getStrictCaveViewRadius() { return strictCaveViewRadius; }
    public int getStrictCaveBendAllowance() { return strictCaveBendAllowance; }
    public int getStrictCaveMaxVisited() { return strictCaveMaxVisited; }
    public int getStrictCaveMaxPacketsPerScan() { return strictCaveMaxPacketsPerScan; }
    public long getStrictCloseDelayMs() { return strictCloseDelayMs; }
    public boolean isIncludeBodyCenterAndFeet() { return includeBodyCenterAndFeet; }
    public boolean isIgnoreNonFullOccluders() { return ignoreNonFullOccluders; }
    public boolean isShaderBlackoutEnabled() { return shaderBlackoutEnabled; }
    public String getShaderWarningText() { return shaderWarningText; }
    public boolean isShaderGenerateZip() { return shaderGenerateZip; }
    public boolean isShaderHttpEnabled() { return shaderHttpEnabled; }
    public String getShaderHttpBind() { return shaderHttpBind; }
    public int getShaderHttpPort() { return shaderHttpPort; }
    public String getShaderHttpPublicUrl() { return shaderHttpPublicUrl; }
    public boolean isShaderSendOnJoin() { return shaderSendOnJoin; }
    public boolean isShaderRequired() { return shaderRequired; }
    public boolean isCameraReturnEnabled() { return cameraReturnEnabled; }

    public boolean isAntiEspEnabled() { return antiEspEnabled; }
    public int getEspScanIntervalTicks() { return espScanIntervalTicks; }
    public int getEspCloseDistance() { return espCloseDistance; }
    public int getEspMidDistance() { return espMidDistance; }
    public int getEspMaxDistance() { return espMaxDistance; }
    public double getEspHitboxPadding() { return espHitboxPadding; }
    public boolean isEspCheckF5() { return espCheckF5; }
    public long getEspMinVisibleMs() { return espMinVisibleMs; }
    public int getEspHideAfterMissed() { return espHideAfterMissed; }
    public long getCombatGraceMs() { return combatGraceMs; }
    public boolean isFilterSpawnPackets() { return filterSpawnPackets; }
    public int getMaxSpawnChecksPer50ms() { return maxSpawnChecksPer50ms; }
    public boolean isHidePlayers() { return hidePlayers; }
    public boolean isHideMobs() { return hideMobs; }
    public boolean isHideStorageCarts() { return hideStorageCarts; }
    public boolean isHideBoats() { return hideBoats; }
    public boolean isHideMinecarts() { return hideMinecarts; }
    public boolean isHideItemFrames() { return hideItemFrames; }
    public boolean isHidePaintings() { return hidePaintings; }
    public boolean isHideDroppedItems() { return hideDroppedItems; }
    public boolean isHideXpOrbs() { return hideXpOrbs; }
    public boolean isHideProjectiles() { return hideProjectiles; }
    public boolean isAllowGlowing() { return allowGlowing; }
    public boolean isRespectVanish() { return respectVanish; }
    public double getBlindnessSight() { return blindnessSight; }
    public double getDarknessSight() { return darknessSight; }
    public boolean isSeedVeilEnabled() { return seedVeilEnabled; }
    public String getSeedVeilSalt() { return seedVeilSalt; }
    public boolean isLocateSpoofEnabled() { return locateSpoofEnabled; }
    public int getLocateMinOffset() { return locateMinOffset; }
    public int getLocateMaxOffset() { return locateMaxOffset; }
    public boolean isMinimapGuardEnabled() { return minimapGuardEnabled; }
    public boolean isMinimapXaeros() { return minimapXaeros; }
    public boolean isMinimapVoxel() { return minimapVoxel; }
    public boolean isMinimapJourney() { return minimapJourney; }
    public boolean isHideHealth() { return hideHealth; }
    public boolean isHideDistantEquipment() { return hideDistantEquipment; }
    public double getDistantEquipmentDistance() { return distantEquipmentDistance; }
    public boolean isSuppressHiddenSounds() { return suppressHiddenSounds; }
    public boolean isSuppressHiddenParticles() { return suppressHiddenParticles; }
    public boolean isSuppressHiddenExplosions() { return suppressHiddenExplosions; }
    public boolean isSuppressHiddenPickups() { return suppressHiddenPickups; }
    public boolean isHideLocatorBar() { return hideLocatorBar; }

    public boolean isDetectionEnabled() { return detectionEnabled; }
    public boolean isDecoysEnabled() { return decoysEnabled; }
    public int getDecoyOresPerChunk() { return decoyOresPerChunk; }
    public double getDecoyChestChance() { return decoyChestChance; }
    public int getDecoyMinY() { return decoyMinY; }
    public int getDecoyMaxY() { return decoyMaxY; }
    public boolean isFakeBasesEnabled() { return fakeBasesEnabled; }
    public double getWeightDecoyOre() { return weightDecoyOre; }
    public double getWeightDecoyChest() { return weightDecoyChest; }
    public double getWeightNearDecoy() { return weightNearDecoy; }
    public long getNearDecoyCooldownMs() { return nearDecoyCooldownMs; }
    public double getWeightHiddenOreApproach() { return weightHiddenOreApproach; }
    public double getWeightOreRatio() { return weightOreRatio; }
    public double getWeightOreRate() { return weightOreRate; }
    public double getWeightClientBrand() { return weightClientBrand; }
    public double getThresholdLow() { return thresholdLow; }
    public double getThresholdMedium() { return thresholdMedium; }
    public double getThresholdHigh() { return thresholdHigh; }
    public int getStatsWindowSize() { return statsWindowSize; }
    public int getStatsMinSamples() { return statsMinSamples; }
    public double getStatsZThreshold() { return statsZThreshold; }
    public long getRateWindowMs() { return rateWindowMs; }
    public int getRateDiamond() { return rateDiamond; }
    public int getRateAncientDebris() { return rateAncientDebris; }
    public int getRateEmerald() { return rateEmerald; }
    public int getMaxViolationsPerPlayer() { return maxViolationsPerPlayer; }
    public boolean isClientBrandEnabled() { return clientBrandEnabled; }
    public String getClientBrandAction() { return clientBrandAction; }
    public List<String> getClientBrandBlacklist() { return clientBrandBlacklist; }
    public boolean isImpossibleActionsEnabled() { return impossibleActionsEnabled; }
    public double getMaxReachInteract() { return maxReachInteract; }
    public boolean isCheckDigWithoutLos() { return checkDigWithoutLos; }
    public boolean isPunishmentsEnabled() { return punishmentsEnabled; }
    public List<PunishmentStage> getPunishmentStages() { return punishmentStages; }
    public boolean isDiscordEnabled() { return discordEnabled; }
    public String getDiscordWebhookUrl() { return discordWebhookUrl; }
    public String getDiscordUsername() { return discordUsername; }
    public String getDiscordMinLevel() { return discordMinLevel; }
}
