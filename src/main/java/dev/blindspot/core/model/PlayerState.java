package dev.blindspot.core.model;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe per-player runtime state.
 * Immutable snapshots are captured on region/entity threads so worker threads
 * never touch Bukkit Player/World objects directly (100% Folia-safe).
 */
public final class PlayerState {
    private final UUID uuid;
    private final String name;

    // Position snapshot (updated on entity/region thread or packet listener)
    private volatile UUID worldId;
    private volatile String worldName;
    private volatile org.bukkit.World.Environment worldEnvironment = org.bukkit.World.Environment.NORMAL;
    private volatile int worldMinY = 0;
    private volatile int worldMaxY = 256;
    private volatile double x;
    private volatile double y;
    private volatile double z;
    private volatile double eyeY;
    private volatile float yaw;
    private volatile float pitch;
    private volatile double vx;
    private volatile double vy;
    private volatile double vz;
    private volatile boolean bedrock;
    private volatile boolean swimmingOrCrawling;
    private volatile boolean gliding;
    private volatile boolean eyesInLava;
    private volatile boolean blinded;
    private volatile boolean darkened;
    private volatile boolean inCreative;
    private volatile boolean inSpectator;
    private volatile boolean flying;
    private volatile boolean undergroundCaveMode;
    private volatile long lastGameModeChangeMs;
    private volatile long lastTeleportMs;
    private volatile boolean isOp;
    private volatile boolean hasBypassPerm;
    private volatile boolean hasAntixrayBypassPerm;
    private volatile boolean hasAntifreecamBypassPerm;
    private volatile boolean hasAntiespBypassPerm;
    private volatile boolean hasDetectionsBypassPerm;
    private volatile boolean hasAlertsPerm;
    private volatile boolean hasAdminPerm;

    // Client brand info
    private volatile String clientBrand = "vanilla";
    private volatile String clientVerdict = "clean";
    private volatile long lastJoinMs = System.currentTimeMillis();

    // Toggles
    private final AtomicBoolean manualBypass = new AtomicBoolean(false);
    private final AtomicBoolean testMode = new AtomicBoolean(false);
    private final AtomicBoolean previewMode = new AtomicBoolean(false);
    private final AtomicBoolean alertsEnabled = new AtomicBoolean(true);
    private final Set<RevealCategory> revealedCategories = ConcurrentHashMap.newKeySet();

    // Anti-ghost-block: chunks confirmed sent to this client + per-chunk epoch
    private final ConcurrentHashMap<Long, Long> sentChunkEpochs = new ConcurrentHashMap<Long, Long>();

    // Blocks genuinely revealed to this player: packed blockPos -> last seen epoch ms
    private final ConcurrentHashMap<Long, Long> revealedBlocks = new ConcurrentHashMap<Long, Long>();
    // Containers/workstations kept sticky once genuinely seen in the loaded session
    private final Set<Long> stickyRevealedBlocks = ConcurrentHashMap.newKeySet();
    // Caves opened in strict cave mode: packed blockPos -> closeDeadlineMs
    private final ConcurrentHashMap<Long, Long> strictOpenCaves = new ConcurrentHashMap<Long, Long>();

    // Anti-ESP entity visibility state
    private final ConcurrentHashMap<Integer, EntityVisibility> entityVisibility = new ConcurrentHashMap<Integer, EntityVisibility>();
    // Combat grace: other player UUID -> expiry ms
    private final ConcurrentHashMap<UUID, Long> combatGrace = new ConcurrentHashMap<UUID, Long>();

    // Right-click reveal cooldown
    private final AtomicLong lastRightClickRevealMs = new AtomicLong(0L);
    // Near-decoy alert cooldown
    private final AtomicLong lastNearDecoyMs = new AtomicLong(0L);
    // Confirmed non-LOS hidden dig streak (prevents 1-tick lag false positives)
    private final AtomicLong lastHiddenDigMs = new AtomicLong(0L);
    private final java.util.concurrent.atomic.AtomicInteger hiddenDigStreak = new java.util.concurrent.atomic.AtomicInteger(0);
    // Spawn packet check budget
    private final AtomicLong spawnWindowStartMs = new AtomicLong(0L);
    private volatile int spawnChecksInWindow = 0;

    // Last scan timestamps
    private final AtomicLong lastXrayScanMs = new AtomicLong(0L);
    private final AtomicLong lastImmediateScanMs = new AtomicLong(0L);
    private final AtomicLong lastEspScanMs = new AtomicLong(0L);
    private final AtomicLong espScanCounter = new AtomicLong(0L);

    public PlayerState(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public void updateSnapshot(UUID worldId, String worldName,
                               double x, double y, double z, double eyeY,
                               float yaw, float pitch,
                               double vx, double vy, double vz,
                               boolean swimmingOrCrawling, boolean gliding, boolean eyesInLava,
                               boolean blinded, boolean darkened,
                               boolean inCreative, boolean inSpectator,
                               boolean isOp) {
        // Clear per-world chunk caches on world change
        if (this.worldId != null && !this.worldId.equals(worldId)) {
            clearWorldCaches();
        }
        this.worldId = worldId;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.eyeY = eyeY;
        this.yaw = yaw;
        this.pitch = pitch;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.swimmingOrCrawling = swimmingOrCrawling;
        this.gliding = gliding;
        this.eyesInLava = eyesInLava;
        this.blinded = blinded;
        this.darkened = darkened;
        this.inCreative = inCreative;
        this.inSpectator = inSpectator;
        this.isOp = isOp;
    }

    public void setGameModeFlags(boolean inCreative, boolean inSpectator) {
        this.inCreative = inCreative;
        this.inSpectator = inSpectator;
    }

    public int recordHiddenDigHit(long nowMs, long windowMs) {
        long prev = lastHiddenDigMs.getAndSet(nowMs);
        if (prev == 0L || nowMs - prev > windowMs) {
            hiddenDigStreak.set(1);
            return 1;
        }
        return hiddenDigStreak.incrementAndGet();
    }

    public static boolean computeNextUndergroundMode(boolean currentUnderground, double eyeY,
                                                     int hideLevel, int hysteresis) {
        if (!currentUnderground && eyeY < hideLevel) {
            return true;
        }
        if (currentUnderground && eyeY >= hideLevel + hysteresis) {
            return false;
        }
        return currentUnderground;
    }

    public void updateWorldMetadata(org.bukkit.World.Environment env, int minY, int maxY) {
        this.worldEnvironment = env != null ? env : org.bukkit.World.Environment.NORMAL;
        this.worldMinY = minY;
        this.worldMaxY = maxY;
    }

    public org.bukkit.World.Environment getWorldEnvironment() { return worldEnvironment; }
    public int getWorldMinY() { return worldMinY; }
    public int getWorldMaxY() { return worldMaxY; }

    public void updatePermissions(boolean bypassAll, boolean antixray, boolean antifreecam,
                                  boolean antiesp, boolean detections, boolean alerts, boolean admin) {
        this.hasBypassPerm = bypassAll;
        this.hasAntixrayBypassPerm = antixray;
        this.hasAntifreecamBypassPerm = antifreecam;
        this.hasAntiespBypassPerm = antiesp;
        this.hasDetectionsBypassPerm = detections;
        this.hasAlertsPerm = alerts;
        this.hasAdminPerm = admin;
    }

    public void clearWorldCaches() {
        sentChunkEpochs.clear();
        revealedBlocks.clear();
        stickyRevealedBlocks.clear();
        strictOpenCaves.clear();
        entityVisibility.clear();
    }

    public void markChunkSent(int chunkX, int chunkZ, long epoch) {
        sentChunkEpochs.put(ChunkKey.packXZ(chunkX, chunkZ), epoch);
    }

    public void markChunkUnloaded(int chunkX, int chunkZ) {
        sentChunkEpochs.remove(ChunkKey.packXZ(chunkX, chunkZ));
        // Clean up revealed blocks belonging to this chunk to prevent unbounded memory growth
        revealedBlocks.keySet().removeIf(packed ->
                (BlockPos.unpackX(packed) >> 4) == chunkX && (BlockPos.unpackZ(packed) >> 4) == chunkZ);
        stickyRevealedBlocks.removeIf(packed ->
                (BlockPos.unpackX(packed) >> 4) == chunkX && (BlockPos.unpackZ(packed) >> 4) == chunkZ);
        strictOpenCaves.keySet().removeIf(packed ->
                (BlockPos.unpackX(packed) >> 4) == chunkX && (BlockPos.unpackZ(packed) >> 4) == chunkZ);
    }

    public boolean isChunkSent(int chunkX, int chunkZ) {
        return sentChunkEpochs.containsKey(ChunkKey.packXZ(chunkX, chunkZ));
    }

    public Long getChunkEpoch(int chunkX, int chunkZ) {
        return sentChunkEpochs.get(ChunkKey.packXZ(chunkX, chunkZ));
    }

    public boolean isRevealed(long packedPos) {
        return revealedBlocks.containsKey(packedPos) || stickyRevealedBlocks.contains(packedPos);
    }

    public void markRevealed(long packedPos, long nowMs, boolean sticky) {
        revealedBlocks.put(packedPos, nowMs);
        if (sticky) {
            stickyRevealedBlocks.add(packedPos);
        }
    }

    public void unreveal(long packedPos) {
        revealedBlocks.remove(packedPos);
        stickyRevealedBlocks.remove(packedPos);
    }

    public Map<Long, Long> getRevealedBlocks() {
        return revealedBlocks;
    }

    public Set<Long> getStickyRevealedBlocks() {
        return stickyRevealedBlocks;
    }

    public Map<Long, Long> getStrictOpenCaves() {
        return strictOpenCaves;
    }

    public Map<Integer, EntityVisibility> getEntityVisibility() {
        return entityVisibility;
    }

    public void markCombat(UUID other, long graceMs) {
        long expiry = System.currentTimeMillis() + graceMs;
        combatGrace.put(other, expiry);
    }

    public boolean isInCombatWith(UUID other, long nowMs) {
        Long expiry = combatGrace.get(other);
        if (expiry == null) return false;
        if (expiry < nowMs) {
            combatGrace.remove(other);
            return false;
        }
        return true;
    }

    public synchronized boolean consumeSpawnCheckBudget(int maxPer50ms, long nowMs) {
        long start = spawnWindowStartMs.get();
        if (nowMs - start >= 50L) {
            spawnWindowStartMs.set(nowMs);
            spawnChecksInWindow = 1;
            return true;
        }
        if (spawnChecksInWindow < maxPer50ms) {
            spawnChecksInWindow++;
            return true;
        }
        return false;
    }

    public boolean isCategoryRevealed(RevealCategory category) {
        return revealedCategories.contains(RevealCategory.ALL) || revealedCategories.contains(category);
    }

    public boolean toggleCategoryReveal(RevealCategory category) {
        if (revealedCategories.contains(category)) {
            revealedCategories.remove(category);
            return false;
        }
        revealedCategories.add(category);
        return true;
    }

    public void setCategoryRevealed(RevealCategory category, boolean revealed) {
        if (revealed) {
            revealedCategories.add(category);
        } else {
            revealedCategories.remove(category);
        }
    }

    public Set<RevealCategory> getRevealedCategoriesSnapshot() {
        if (revealedCategories.isEmpty()) {
            return EnumSet.noneOf(RevealCategory.class);
        }
        return EnumSet.copyOf(revealedCategories);
    }

    // Getters & setters
    public UUID getWorldId() { return worldId; }
    public String getWorldName() { return worldName; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public double getEyeY() { return eyeY; }
    public float getYaw() { return yaw; }
    public float getPitch() { return pitch; }
    public double getVx() { return vx; }
    public double getVy() { return vy; }
    public double getVz() { return vz; }
    public boolean isBedrock() { return bedrock; }
    public void setBedrock(boolean bedrock) { this.bedrock = bedrock; }
    public boolean isSwimmingOrCrawling() { return swimmingOrCrawling; }
    public boolean isGliding() { return gliding; }
    public boolean isEyesInLava() { return eyesInLava; }
    public boolean isBlinded() { return blinded; }
    public boolean isDarkened() { return darkened; }
    public boolean isInCreative() { return inCreative; }
    public boolean isInSpectator() { return inSpectator; }
    public boolean isFlying() { return flying; }
    public void setFlying(boolean flying) { this.flying = flying; }
    public boolean isUndergroundCaveMode() { return undergroundCaveMode; }
    public void setUndergroundCaveMode(boolean undergroundCaveMode) { this.undergroundCaveMode = undergroundCaveMode; }
    public long getLastGameModeChangeMs() { return lastGameModeChangeMs; }
    public void setLastGameModeChangeMs(long lastGameModeChangeMs) { this.lastGameModeChangeMs = lastGameModeChangeMs; }
    public long getLastTeleportMs() { return lastTeleportMs; }
    public void setLastTeleportMs(long lastTeleportMs) { this.lastTeleportMs = lastTeleportMs; }
    public boolean isOp() { return isOp; }
    public boolean hasBypassPerm() { return hasBypassPerm; }
    public boolean hasAntixrayBypassPerm() { return hasAntixrayBypassPerm; }
    public boolean hasAntifreecamBypassPerm() { return hasAntifreecamBypassPerm; }
    public boolean hasAntiespBypassPerm() { return hasAntiespBypassPerm; }
    public boolean hasDetectionsBypassPerm() { return hasDetectionsBypassPerm; }
    public boolean hasAlertsPerm() { return hasAlertsPerm; }
    public boolean hasAdminPerm() { return hasAdminPerm; }
    public String getClientBrand() { return clientBrand; }
    public void setClientBrand(String clientBrand) { this.clientBrand = clientBrand; }
    public String getClientVerdict() { return clientVerdict; }
    public void setClientVerdict(String clientVerdict) { this.clientVerdict = clientVerdict; }
    public long getLastJoinMs() { return lastJoinMs; }
    public void setLastJoinMs(long lastJoinMs) { this.lastJoinMs = lastJoinMs; }
    public boolean isManualBypass() { return manualBypass.get(); }
    public void setManualBypass(boolean bypass) { this.manualBypass.set(bypass); }
    public boolean isTestMode() { return testMode.get(); }
    public void setTestMode(boolean enabled) { this.testMode.set(enabled); }
    public boolean isPreviewMode() { return previewMode.get(); }
    public void setPreviewMode(boolean enabled) { this.previewMode.set(enabled); }
    public boolean isAlertsEnabled() { return alertsEnabled.get(); }
    public void setAlertsEnabled(boolean enabled) { this.alertsEnabled.set(enabled); }
    public AtomicLong getLastRightClickRevealMs() { return lastRightClickRevealMs; }
    public AtomicLong getLastNearDecoyMs() { return lastNearDecoyMs; }
    public AtomicLong getLastXrayScanMs() { return lastXrayScanMs; }
    public AtomicLong getLastImmediateScanMs() { return lastImmediateScanMs; }
    public AtomicLong getLastEspScanMs() { return lastEspScanMs; }
    public AtomicLong getEspScanCounter() { return espScanCounter; }

    /**
     * Tracks visibility hysteresis for a single entity per viewer.
     */
    public static final class EntityVisibility {
        private volatile boolean hidden;
        private volatile long lastShownMs;
        private volatile int missedScans;

        public EntityVisibility(boolean hidden, long nowMs) {
            this.hidden = hidden;
            this.lastShownMs = hidden ? 0L : nowMs;
            this.missedScans = 0;
        }

        public boolean isHidden() {
            return hidden;
        }

        public void setHidden(boolean hidden) {
            this.hidden = hidden;
        }

        public long getLastShownMs() {
            return lastShownMs;
        }

        public void setLastShownMs(long lastShownMs) {
            this.lastShownMs = lastShownMs;
        }

        public int getMissedScans() {
            return missedScans;
        }

        public void incrementMissed() {
            this.missedScans++;
        }

        public void resetMissed() {
            this.missedScans = 0;
        }
    }
}
