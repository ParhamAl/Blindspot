package dev.blindspot;

import com.github.retrooper.packetevents.PacketEvents;
import dev.blindspot.api.BlindspotApi;
import dev.blindspot.api.BlindspotApiProvider;
import dev.blindspot.api.event.BypassChangeEvent;
import dev.blindspot.command.BlindspotCommand;
import dev.blindspot.compat.BlockStateCache;
import dev.blindspot.compat.GeyserHook;
import dev.blindspot.compat.MaterialRegistry;
import dev.blindspot.compat.PlaceholderHook;
import dev.blindspot.compat.SchedulerBridge;
import dev.blindspot.compat.VersionBridge;
import dev.blindspot.compat.WorldEditHook;
import dev.blindspot.compat.WorldHeightCompat;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.config.MessageManager;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.model.RevealCategory;
import dev.blindspot.core.thread.TpsGovernor;
import dev.blindspot.core.thread.WorkerPool;
import dev.blindspot.core.world.ChunkIndexManager;
import dev.blindspot.core.world.StructureTracker;
import dev.blindspot.detection.ClientBrandChecker;
import dev.blindspot.detection.DecoyManager;
import dev.blindspot.detection.DiscordWebhook;
import dev.blindspot.detection.ImpossibleActionChecks;
import dev.blindspot.detection.PunishmentEngine;
import dev.blindspot.detection.SuspicionTracker;
import dev.blindspot.listener.BukkitProtectionListener;
import dev.blindspot.listener.GuiListener;
import dev.blindspot.protection.PacketBridge;
import dev.blindspot.protection.esp.AntiEspEngine;
import dev.blindspot.protection.esp.LeakGuard;
import dev.blindspot.protection.freecam.FreecamGuard;
import dev.blindspot.protection.freecam.ShaderPackServer;
import dev.blindspot.protection.xray.ChunkMasker;
import dev.blindspot.protection.xray.DigValidator;
import dev.blindspot.protection.xray.XrayRevealEngine;
import dev.blindspot.web.WebPanelServer;
import io.github.retrooper.packetevents.factory.spigot.SpigotPacketEventsBuilder;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * Blindspot - Open-source, offline-first, zero-DRM packet-level
 * Anti-Xray, Anti-ESP & Anti-Freecam plugin for Bukkit, Spigot, Paper,
 * Purpur, Leaf, and Folia across Minecraft 1.16 - 1.21+.
 */
public final class BlindspotPlugin extends JavaPlugin implements BlindspotApi {

    private volatile BlindspotConfig activeConfig;
    private MessageManager messages;
    private VersionBridge versionBridge;
    private SchedulerBridge schedulerBridge;
    private MaterialRegistry materialRegistry;
    private BlockStateCache blockStateCache;
    private TpsGovernor tpsGovernor;
    private WorkerPool workerPool;
    private ChunkIndexManager chunkIndexManager;
    private StructureTracker structureTracker;
    private ChunkMasker chunkMasker;
    private XrayRevealEngine revealEngine;
    private DigValidator digValidator;
    private FreecamGuard freecamGuard;
    private ShaderPackServer shaderPackServer;
    private AntiEspEngine antiEspEngine;
    private LeakGuard leakGuard;
    private DecoyManager decoyManager;
    private SuspicionTracker suspicionTracker;
    private ClientBrandChecker clientBrandChecker;
    private ImpossibleActionChecks impossibleActionChecks;
    private PunishmentEngine punishmentEngine;
    private DiscordWebhook discordWebhook;
    private WebPanelServer webPanelServer;
    private GeyserHook geyserHook;
    private WorldEditHook worldEditHook;
    private PacketBridge packetBridge;

    private final AtomicBoolean runtimeEnabled = new AtomicBoolean(true);
    private final ConcurrentHashMap<UUID, PlayerState> playerStates = new ConcurrentHashMap<UUID, PlayerState>();

    private PotionEffectType darknessEffectType;

    @Override
    public void onLoad() {
        PacketEvents.setAPI(SpigotPacketEventsBuilder.build(this));
        PacketEvents.getAPI().getSettings()
                .reEncodeByDefault(false)
                .checkForUpdates(false)
                .bStats(false)
                .debug(false);
        PacketEvents.getAPI().load();
    }

    @Override
    public void onEnable() {
        // Initialize PacketEvents
        PacketEvents.getAPI().init();

        this.versionBridge = new VersionBridge();
        this.schedulerBridge = new SchedulerBridge(this);
        this.messages = new MessageManager(this);
        this.activeConfig = BlindspotConfig.load(this);
        this.messages.load(activeConfig.getLanguage());
        this.runtimeEnabled.set(activeConfig.isEnabled());

        this.darknessEffectType = PotionEffectType.getByName("DARKNESS");

        // Core registries & caches
        this.materialRegistry = new MaterialRegistry(activeConfig);
        this.blockStateCache = new BlockStateCache(versionBridge.getClientVersion(), materialRegistry, activeConfig);
        this.tpsGovernor = new TpsGovernor();
        this.workerPool = new WorkerPool(activeConfig.getRaycastThreads(), activeConfig.getChunkMaskThreads());
        this.chunkIndexManager = new ChunkIndexManager();
        this.structureTracker = new StructureTracker(getDataFolder());
        this.structureTracker.load(getLogger());

        // Protection modules
        this.chunkMasker = new ChunkMasker(blockStateCache, chunkIndexManager);
        this.revealEngine = new XrayRevealEngine(chunkIndexManager, blockStateCache);
        this.digValidator = new DigValidator(chunkIndexManager, revealEngine);
        this.freecamGuard = new FreecamGuard();
        this.shaderPackServer = new ShaderPackServer(getDataFolder(), getLogger());
        this.antiEspEngine = new AntiEspEngine(chunkIndexManager);
        this.leakGuard = new LeakGuard(chunkIndexManager);

        // Detection & alerting
        this.decoyManager = new DecoyManager(getDataFolder());
        this.suspicionTracker = new SuspicionTracker();
        this.clientBrandChecker = new ClientBrandChecker(suspicionTracker, schedulerBridge);
        this.impossibleActionChecks = new ImpossibleActionChecks(suspicionTracker);
        this.punishmentEngine = new PunishmentEngine(schedulerBridge);
        this.discordWebhook = new DiscordWebhook(getLogger());
        this.webPanelServer = new WebPanelServer(this, getLogger());

        // Optional hooks (re-checked 1 tick later too because load: STARTUP runs before POSTWORLD plugins!)
        registerLateHooks();
        schedulerBridge.runGlobal(this::registerLateHooks);

        // Wire violation alerts, Discord webhook & punishments
        this.suspicionTracker.setViolationListener((record, totalScore, level, cfg) -> {
            String category = SuspicionTracker.classifyCategory(record.check);
            String alertMsg = messages.format("alert-format",
                    "%category%", category,
                    "%level%", level,
                    "%player%", record.playerName,
                    "%check%", record.check,
                    "%detail%", record.detail,
                    "%world%", record.worldName != null ? record.worldName : "unknown",
                    "%x%", String.valueOf(record.x),
                    "%y%", String.valueOf(record.y),
                    "%z%", String.valueOf(record.z),
                    "%score%", String.format("%.1f", totalScore));
            getLogger().warning("[ALERT][" + category + "] " + record.playerName + " -> " + record.check
                    + " (" + record.detail + ") @ " + record.worldName
                    + " (" + record.x + "," + record.y + "," + record.z + ") Score="
                    + String.format("%.1f", totalScore));
            schedulerBridge.runGlobal(() -> {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    PlayerState st = playerStates.get(p.getUniqueId());
                    boolean canReceive = p.isOp()
                            || (st != null && (st.isOp() || st.hasAlertsPerm()))
                            || p.hasPermission("blindspot.alerts")
                            || p.hasPermission("blindspot.admin");
                    if (canReceive && (st == null || st.isAlertsEnabled())) {
                        p.sendMessage(messages.getPrefix() + alertMsg);
                    }
                }
            });
            discordWebhook.enqueue(record, level, cfg);
            punishmentEngine.evaluate(record.playerId, record.playerName, totalScore, cfg);
        });

        // Start optional services
        shaderPackServer.start(activeConfig);
        discordWebhook.start(activeConfig);
        webPanelServer.start(activeConfig);

        // Register PacketEvents listener & Bukkit listeners
        this.packetBridge = new PacketBridge(this);
        PacketEvents.getAPI().getEventManager().registerListener(packetBridge);
        Bukkit.getPluginManager().registerEvents(new BukkitProtectionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new GuiListener(this), this);

        // Register commands
        BlindspotCommand cmd = new BlindspotCommand(this);
        PluginCommand pc = getCommand("blindspot");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }

        // Snapshot existing online players (supports /reload edge cases cleanly)
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerState st = createOrGetPlayerState(p);
            capturePlayerSnapshot(p, st);
        }

        // Warn if native Paper/Spigot anti-xray appears enabled
        warnIfNativeAntiXrayEnabled();

        // Schedule TPS sampler & periodic worker scans (Folia-safe)
        startSchedulers();

        // Register public API
        BlindspotApiProvider.register(this);

        getLogger().info("Blindspot v" + getDescription().getVersion() + " enabled on "
                + versionBridge.getServerSoftwareName() + " (" + versionBridge.getServerVersion().name()
                + ") | Folia=" + versionBridge.isFolia()
                + " | Workers=" + workerPool.getRaycastThreads() + "/" + workerPool.getChunkThreads()
                + " | OP-Bypass=" + activeConfig.isOpBypass());
    }

    @Override
    public void onDisable() {
        BlindspotApiProvider.unregister();
        if (schedulerBridge != null) schedulerBridge.cancelAll();
        if (packetBridge != null) {
            try {
                PacketEvents.getAPI().getEventManager().unregisterListener(packetBridge);
            } catch (Throwable ignored) {
            }
        }
        try {
            PacketEvents.getAPI().terminate();
        } catch (Throwable ignored) {
        }
        if (workerPool != null) workerPool.shutdown();
        if (antiEspEngine != null) antiEspEngine.restoreAllImmediate(this);
        if (discordWebhook != null) discordWebhook.stop();
        if (shaderPackServer != null) shaderPackServer.stop();
        if (webPanelServer != null) webPanelServer.stop();
        if (structureTracker != null) structureTracker.save(getLogger());
        WorldHeightCompat.clear();
        playerStates.clear();
        getLogger().info("Blindspot disabled cleanly.");
    }

    private void startSchedulers() {
        // TPS sampling every tick on non-Folia; periodic global tick on Folia
        schedulerBridge.runGlobalTimer(() -> {
            tpsGovernor.recordTick();
            tpsGovernor.update(activeConfig);
        }, 1L, 1L);

        // Snapshot players on their entity thread & dispatch raycasts to worker pool
        schedulerBridge.runGlobalTimer(() -> {
            BlindspotConfig cfg = activeConfig;
            if (!isRuntimeEnabled() || !cfg.isEnabled()) return;
            long now = System.currentTimeMillis();
            long xrayInterval = tpsGovernor.scaleIntervalMs(cfg.getXrayScanIntervalMs());
            long espInterval = tpsGovernor.scaleIntervalMs(cfg.getEspScanIntervalTicks() * 50L);

            for (Player player : Bukkit.getOnlinePlayers()) {
                PlayerState state = createOrGetPlayerState(player);
                schedulerBridge.runForEntity(player, () -> {
                    if (!player.isOnline()) return;
                    capturePlayerSnapshot(player, state);

                    if (!cfg.isWorldEnabled(state.getWorldName())) return;

                    // Depth-aware SURFACE_ONLY <-> Underground cave mode transition (zero receding walls!)
                    checkUndergroundTransition(player, state, cfg);

                    // Anti-Freecam cave hysteresis
                    if (cfg.isAntiFreecamEnabled() && !isBypassedFreecam(state, cfg)) {
                        freecamGuard.updateCaveHysteresis(state, cfg, now);
                    }

                    // Anti-Xray & Wall-Aware Anti-Freecam reveal scan (off-thread)
                    boolean runXray = cfg.isAntiXrayEnabled() && !isBypassedXray(state, cfg);
                    boolean runFreecam = cfg.isAntiFreecamEnabled() && !isBypassedFreecam(state, cfg);
                    if ((runXray || runFreecam) && now - state.getLastXrayScanMs().get() >= xrayInterval) {
                        state.getLastXrayScanMs().set(now);
                        dispatchRevealScan(player, state, cfg, runXray, runFreecam);
                    }

                    // Anti-ESP entity snapshot on entity/region thread -> LOS check on worker thread
                    if (cfg.isAntiEspEnabled() && !isBypassedEsp(state, cfg)
                            && now - state.getLastEspScanMs().get() >= espInterval) {
                        state.getLastEspScanMs().set(now);
                        List<AntiEspEngine.EntitySnapshot> snapshots = collectEntitySnapshots(player, cfg);
                        if (!snapshots.isEmpty()) {
                            workerPool.submitRaycast(() ->
                                    antiEspEngine.processSnapshots(this, schedulerBridge, player, state, snapshots, cfg));
                        }
                    }
                });
            }
        }, 20L, 2L);
    }

    private void dispatchRevealScan(Player player, PlayerState state, BlindspotConfig cfg,
                                    boolean runXray, boolean runFreecam) {
        workerPool.submitRaycast(() -> {
            boolean hasMore = revealEngine.scanPlayer(player, state, cfg, runXray, runFreecam);
            if (hasMore && player.isOnline()) {
                schedulerBridge.runAsyncLater(() -> {
                    if (player.isOnline()) {
                        dispatchRevealScan(player, state, activeConfig, false, true);
                    }
                }, 50L);
            }
        });
    }

    /**
     * Triggers an immediate debounced reveal scan (e.g. when a nearby chunk arrives or a block breaks underground).
     */
    public void requestImmediateRevealScan(Player player, PlayerState state) {
        if (player == null || state == null || !player.isOnline()) return;
        BlindspotConfig cfg = activeConfig;
        if (!isRuntimeEnabled() || !cfg.isEnabled() || !cfg.isWorldEnabled(state.getWorldName())) return;
        long now = System.currentTimeMillis();
        long prev = state.getLastImmediateScanMs().get();
        if (now - prev < 40L || !state.getLastImmediateScanMs().compareAndSet(prev, now)) return;

        boolean runXray = cfg.isAntiXrayEnabled() && !isBypassedXray(state, cfg);
        boolean runFreecam = cfg.isAntiFreecamEnabled() && !isBypassedFreecam(state, cfg);
        if (runXray || runFreecam) {
            dispatchRevealScan(player, state, cfg, runXray, runFreecam);
        }
    }

    private List<AntiEspEngine.EntitySnapshot> collectEntitySnapshots(Player viewer, BlindspotConfig cfg) {
        double range = cfg.getEspMaxDistance();
        List<Entity> nearby = viewer.getNearbyEntities(range, range, range);
        List<AntiEspEngine.EntitySnapshot> out = new ArrayList<AntiEspEngine.EntitySnapshot>(nearby.size());
        for (Entity e : nearby) {
            if (e.getEntityId() == viewer.getEntityId()) continue;
            if (!antiEspEngine.shouldProtectEntity(e, cfg)) continue;
            UUID pUuid = null;
            if (e instanceof Player) {
                Player target = (Player) e;
                // Respect external vanish plugins while still scanning players Blindspot itself hid.
                if (cfg.isRespectVanish() && !viewer.canSee(target)
                        && !antiEspEngine.isHiddenByBlindspot(viewer.getUniqueId(), target.getUniqueId())) {
                    continue;
                }
                pUuid = target.getUniqueId();
            }
            Location loc = e.getLocation();
            out.add(new AntiEspEngine.EntitySnapshot(
                    e.getEntityId(), e.getUniqueId(), pUuid, e,
                    loc.getX(), loc.getY(), loc.getZ(),
                    Math.max(0.5, e.getHeight()),
                    e.isGlowing()
            ));
        }
        return out;
    }

    public void capturePlayerSnapshot(Player player, PlayerState state) {
        Location loc = player.getLocation();
        Location eye = player.getEyeLocation();
        Vector vel = player.getVelocity();
        Material eyeMat = eye.getBlock().getType();
        boolean inLava = eyeMat == Material.LAVA;
        boolean swimming = player.isSwimming();
        boolean gliding = player.isGliding();
        boolean blinded = player.hasPotionEffect(PotionEffectType.BLINDNESS);
        boolean darkened = darknessEffectType != null && player.hasPotionEffect(darknessEffectType);
        GameMode gm = player.getGameMode();

        state.updateSnapshot(
                loc.getWorld().getUID(), loc.getWorld().getName(),
                loc.getX(), loc.getY(), loc.getZ(), eye.getY(),
                loc.getYaw(), loc.getPitch(),
                vel.getX(), vel.getY(), vel.getZ(),
                swimming, gliding, inLava,
                blinded, darkened,
                gm == GameMode.CREATIVE, gm == GameMode.SPECTATOR,
                player.isOp()
        );
        state.updateWorldMetadata(
                loc.getWorld().getEnvironment(),
                WorldHeightCompat.getMinHeight(loc.getWorld()),
                WorldHeightCompat.getMaxHeight(loc.getWorld())
        );
        state.setFlying(player.isFlying());
        state.updatePermissions(
                player.hasPermission("blindspot.bypass"),
                player.hasPermission("blindspot.bypass.antixray"),
                player.hasPermission("blindspot.bypass.antifreecam"),
                player.hasPermission("blindspot.bypass.antiesp"),
                player.hasPermission("blindspot.bypass.detections"),
                player.isOp() || player.hasPermission("blindspot.alerts") || player.hasPermission("blindspot.admin"),
                player.isOp() || player.hasPermission("blindspot.admin")
        );
    }

    public void checkUndergroundTransition(Player player, PlayerState state, BlindspotConfig cfg) {
        if (!cfg.isAntiFreecamEnabled() || isBypassedFreecam(state, cfg) || !cfg.isSurfaceOnlyCaveMode()) {
            return;
        }
        int hideLevel = cfg.getHideLevelForWorld(state.getWorldName());
        boolean next = PlayerState.computeNextUndergroundMode(
                state.isUndergroundCaveMode(), state.getEyeY(), hideLevel, cfg.getSurfaceHysteresis());
        if (next != state.isUndergroundCaveMode()) {
            state.setUndergroundCaveMode(next);
            state.getStrictOpenCaves().clear();
            refreshPlayerChunks(player);
        }
    }

    public boolean isExemptFromAlerts(PlayerState state, BlindspotConfig cfg) {
        return isExemptFromAlerts(state, cfg, System.currentTimeMillis());
    }

    public boolean isExemptFromAlerts(PlayerState state, BlindspotConfig cfg, long nowMs) {
        if (state == null) return true;
        return isExemptFromAlertsCore(state, isBypassedDetections(state, cfg), nowMs);
    }

    public static boolean isExemptFromAlertsCore(PlayerState state, boolean bypassedDetections, long nowMs) {
        if (state == null || bypassedDetections) return true;
        if (state.isInSpectator() || state.isInCreative() || state.isFlying()) return true;
        if (nowMs - state.getLastGameModeChangeMs() < 5000L) return true;
        return nowMs - state.getLastTeleportMs() < 3000L;
    }

    public PlayerState createOrGetPlayerState(Player player) {
        UUID id = player.getUniqueId();
        PlayerState existing = playerStates.get(id);
        if (existing != null) return existing;
        PlayerState created = new PlayerState(id, player.getName());
        created.setBedrock(geyserHook.isBedrockPlayer(id));
        PlayerState race = playerStates.putIfAbsent(id, created);
        return race != null ? race : created;
    }

    public PlayerState getPlayerState(UUID uuid) {
        return uuid == null ? null : playerStates.get(uuid);
    }

    private boolean papiRegistered = false;
    private boolean weRegistered = false;

    private void registerLateHooks() {
        this.geyserHook = new GeyserHook();
        if (!weRegistered) {
            this.worldEditHook = new WorldEditHook(this);
            if (this.worldEditHook.isAvailable()) {
                this.worldEditHook.register(getLogger());
                weRegistered = true;
            }
        }
        if (!papiRegistered && Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                new PlaceholderHook(this).register();
                papiRegistered = true;
                getLogger().info("Hooked into PlaceholderAPI.");
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Triggers chunk refreshes around a player so toggling bypass/reveal takes effect immediately.
     */
    public void refreshPlayerChunks(Player player) {
        if (player == null || !player.isOnline()) return;
        schedulerBridge.runForEntity(player, () -> {
            if (!player.isOnline()) return;
            org.bukkit.World w = player.getWorld();
            int cx = player.getLocation().getChunk().getX();
            int cz = player.getLocation().getChunk().getZ();
            int r = Math.min(12, Math.max(6, w.getViewDistance() + 2));
            for (int x = cx - r; x <= cx + r; x++) {
                for (int z = cz - r; z <= cz + r; z++) {
                    final int fx = x;
                    final int fz = z;
                    org.bukkit.Location loc = new org.bukkit.Location(w, (fx << 4) + 8, 64, (fz << 4) + 8);
                    schedulerBridge.runAtLocation(loc, () -> {
                        try {
                            if (w.isChunkLoaded(fx, fz)) {
                                w.refreshChunk(fx, fz);
                            }
                        } catch (Throwable ignored) {
                        }
                    });
                }
            }
        });
    }

    /**
     * Clears per-world caches and refreshes visible chunks for all online players.
     */
    public void refreshAllOnlinePlayerChunks() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerState st = playerStates.get(p.getUniqueId());
            if (st != null) {
                st.clearWorldCaches();
            }
            refreshPlayerChunks(p);
        }
    }

    public void removePlayerState(UUID uuid) {
        if (uuid != null) {
            playerStates.remove(uuid);
            if (antiEspEngine != null) {
                antiEspEngine.clearViewer(uuid);
            }
        }
    }

    public synchronized long reloadAll() {
        long start = System.currentTimeMillis();
        try {
            BlindspotConfig fresh = BlindspotConfig.load(this);
            this.activeConfig = fresh;
            this.runtimeEnabled.set(fresh.isEnabled());
            this.messages.load(fresh.getLanguage());
            this.materialRegistry.reload(fresh);
            this.blockStateCache.updateRegistry(materialRegistry, fresh);
            this.shaderPackServer.start(fresh);
            this.discordWebhook.start(fresh);
            this.webPanelServer.start(fresh);
            return System.currentTimeMillis() - start;
        } catch (Exception ex) {
            getLogger().log(Level.SEVERE, "Failed to reload configuration (keeping previous active config)", ex);
            return -1L;
        }
    }

    private void warnIfNativeAntiXrayEnabled() {
        if (!activeConfig.isWarnNativeAntiXray()) return;
        try {
            java.io.File paperYml = new java.io.File("paper.yml");
            java.io.File paperWorldDefaults = new java.io.File("config/paper-world-defaults.yml");
            java.io.File spigotYml = new java.io.File("spigot.yml");
            if (paperYml.exists()) {
                org.bukkit.configuration.file.YamlConfiguration cfg =
                        org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(paperYml);
                if (cfg.getBoolean("world-settings.default.anti-xray.enabled", false)) {
                    getLogger().warning("Paper's built-in anti-xray appears enabled in paper.yml. "
                            + "Disable it so it does not double-process chunks with Blindspot.");
                }
            }
            if (paperWorldDefaults.exists()) {
                org.bukkit.configuration.file.YamlConfiguration cfg =
                        org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(paperWorldDefaults);
                if (cfg.getBoolean("anticheat.anti-xray.enabled", false)) {
                    getLogger().warning("Paper's built-in anti-xray appears enabled in config/paper-world-defaults.yml. "
                            + "Disable it so it does not double-process chunks with Blindspot.");
                }
            }
            if (spigotYml.exists()) {
                org.bukkit.configuration.file.YamlConfiguration cfg =
                        org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(spigotYml);
                if (cfg.getBoolean("world-settings.default.anti-xray.enabled", false)) {
                    getLogger().warning("Spigot's built-in anti-xray appears enabled in spigot.yml. "
                            + "Disable it to avoid conflicts with Blindspot.");
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // Bypass evaluation helpers (OPs are NOT bypassed by default unless bypass.op-bypass is true)
    public boolean isBypassedBase(PlayerState state, BlindspotConfig cfg) {
        if (state == null || state.isTestMode() || state.isPreviewMode()) return false;
        if (state.isManualBypass()) return true;
        if (state.isOp() && cfg.isOpBypass()) return true;
        if (state.isInCreative() && cfg.isCreativeBypass()) return true;
        if (state.isInSpectator() && cfg.isSpectatorBypass()) return true;
        return state.hasBypassPerm();
    }

    public boolean isBypassedXray(PlayerState state, BlindspotConfig cfg) {
        return isBypassedBase(state, cfg) || (!state.isTestMode() && !state.isPreviewMode() && state.hasAntixrayBypassPerm());
    }

    public boolean isBypassedFreecam(PlayerState state, BlindspotConfig cfg) {
        return isBypassedBase(state, cfg) || (!state.isTestMode() && !state.isPreviewMode() && state.hasAntifreecamBypassPerm());
    }

    public boolean isBypassedEsp(PlayerState state, BlindspotConfig cfg) {
        return isBypassedBase(state, cfg) || (!state.isTestMode() && !state.isPreviewMode() && state.hasAntiespBypassPerm());
    }

    public boolean isBypassedDetections(PlayerState state, BlindspotConfig cfg) {
        return isBypassedBase(state, cfg) || state.hasDetectionsBypassPerm();
    }

    // ================= BlindspotApi Implementation =================
    @Override
    public boolean isProtectionEnabled() {
        return runtimeEnabled.get() && activeConfig.isEnabled();
    }

    @Override
    public boolean isBypassed(Player player) {
        if (player == null) return false;
        PlayerState state = playerStates.get(player.getUniqueId());
        return isBypassedBase(state, activeConfig);
    }

    @Override
    public void setBypass(UUID playerId, boolean bypassed) {
        PlayerState state = playerStates.get(playerId);
        if (state == null) return;
        boolean old = state.isManualBypass();
        if (old == bypassed) return;
        BypassChangeEvent ev = new BypassChangeEvent(playerId, old, bypassed, !Bukkit.isPrimaryThread());
        try {
            Bukkit.getPluginManager().callEvent(ev);
        } catch (Throwable ignored) {
        }
        if (!ev.isCancelled()) {
            state.setManualBypass(bypassed);
        }
    }

    @Override
    public double getSuspicionScore(UUID playerId) {
        return suspicionTracker.getScore(playerId);
    }

    @Override
    public int getViolationCount(UUID playerId) {
        return suspicionTracker.getViolationCount(playerId);
    }

    @Override
    public boolean isCategoryRevealed(UUID playerId, RevealCategory category) {
        PlayerState state = playerStates.get(playerId);
        return state != null && state.isCategoryRevealed(category);
    }

    @Override
    public void setCategoryRevealed(UUID playerId, RevealCategory category, boolean revealed) {
        PlayerState state = playerStates.get(playerId);
        if (state != null) state.setCategoryRevealed(category, revealed);
    }

    @Override
    public void refreshChunk(Location location) {
        if (location == null || location.getWorld() == null) return;
        chunkIndexManager.markDirty(location.getWorld().getUID(),
                location.getBlockX() >> 4, location.getBlockZ() >> 4);
    }

    @Override
    public void refreshView(Player player) {
        if (player == null) return;
        PlayerState state = playerStates.get(player.getUniqueId());
        if (state != null) {
            workerPool.submitRaycast(() -> revealEngine.scanPlayer(player, state, activeConfig));
        }
    }

    @Override
    public boolean isProtectedMaterial(Material material) {
        return materialRegistry.isProtected(material);
    }

    @Override
    public boolean isThrottling() {
        return tpsGovernor.isThrottling();
    }

    @Override
    public double getCurrentTps() {
        return tpsGovernor.getCurrentTps();
    }

    // Getters
    public boolean isRuntimeEnabled() { return runtimeEnabled.get(); }
    public void setRuntimeEnabled(boolean enabled) {
        this.runtimeEnabled.set(enabled);
        if (!enabled && antiEspEngine != null && schedulerBridge != null) {
            antiEspEngine.restoreAll(this, schedulerBridge);
        }
        if (schedulerBridge != null) {
            refreshAllOnlinePlayerChunks();
        }
    }
    public BlindspotConfig getActiveConfig() { return activeConfig; }
    public MessageManager getMessages() { return messages; }
    public VersionBridge getVersionBridge() { return versionBridge; }
    public SchedulerBridge getSchedulerBridge() { return schedulerBridge; }
    public MaterialRegistry getMaterialRegistry() { return materialRegistry; }
    public BlockStateCache getBlockStateCache() { return blockStateCache; }
    public TpsGovernor getTpsGovernor() { return tpsGovernor; }
    public WorkerPool getWorkerPool() { return workerPool; }
    public ChunkIndexManager getChunkIndexManager() { return chunkIndexManager; }
    public StructureTracker getStructureTracker() { return structureTracker; }
    public ChunkMasker getChunkMasker() { return chunkMasker; }
    public XrayRevealEngine getRevealEngine() { return revealEngine; }
    public DigValidator getDigValidator() { return digValidator; }
    public FreecamGuard getFreecamGuard() { return freecamGuard; }
    public ShaderPackServer getShaderPackServer() { return shaderPackServer; }
    public AntiEspEngine getAntiEspEngine() { return antiEspEngine; }
    public LeakGuard getLeakGuard() { return leakGuard; }
    public DecoyManager getDecoyManager() { return decoyManager; }
    public SuspicionTracker getSuspicionTracker() { return suspicionTracker; }
    public ClientBrandChecker getClientBrandChecker() { return clientBrandChecker; }
    public ImpossibleActionChecks getImpossibleActionChecks() { return impossibleActionChecks; }
    public PunishmentEngine getPunishmentEngine() { return punishmentEngine; }
    public WorldEditHook getWorldEditHook() { return worldEditHook; }
    public WebPanelServer getWebPanelServer() { return webPanelServer; }
}
