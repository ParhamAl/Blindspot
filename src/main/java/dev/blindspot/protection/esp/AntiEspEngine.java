package dev.blindspot.protection.esp;

import dev.blindspot.compat.SchedulerBridge;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.raycast.VoxelRaycaster;
import dev.blindspot.core.world.ChunkIndexManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Painting;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.minecart.StorageMinecart;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Multi-ray line-of-sight Anti-ESP engine.
 *
 * Key production guarantees:
 *   1) Wall-padding leak guard: rays whose target endpoint lands inside an opaque occluder
 *      are rejected so entities hugging the far side of a 1-block wall are NEVER leaked.
 *   2) Reversible Bukkit hide/show APIs (hidePlayer/showPlayer on all versions, plus reflective
 *      hideEntity/showEntity on Paper/Spigot 1.18+) tracking ONLY entities hidden by Blindspot.
 *   3) Full restore of both players and non-player entities on disable, /bs off, and /bs bypass ON.
 *   4) Stale visibility pruning so long-running sessions never leak memory.
 */
public final class AntiEspEngine {

    private static final Method HIDE_ENTITY_METHOD;
    private static final Method SHOW_ENTITY_METHOD;

    static {
        Method hide = null;
        Method show = null;
        try {
            hide = Player.class.getMethod("hideEntity", Plugin.class, Entity.class);
            show = Player.class.getMethod("showEntity", Plugin.class, Entity.class);
        } catch (NoSuchMethodException ignored) {
            // Minecraft 1.16.5 - 1.17.1 only expose hidePlayer/showPlayer.
        }
        HIDE_ENTITY_METHOD = hide;
        SHOW_ENTITY_METHOD = show;
    }

    private final ChunkIndexManager indexManager;
    // Viewer UUID -> (target entity UUID -> hidden Entity ref for reversible player & non-player restore)
    private final ConcurrentHashMap<UUID, ConcurrentHashMap<UUID, Entity>> hiddenEntitiesByBlindspot =
            new ConcurrentHashMap<UUID, ConcurrentHashMap<UUID, Entity>>();

    private final AtomicLong totalEntitiesHidden = new AtomicLong(0L);
    private final AtomicLong totalEntitiesShown = new AtomicLong(0L);

    public AntiEspEngine(ChunkIndexManager indexManager) {
        this.indexManager = indexManager;
    }

    public boolean canSeePoint(PlayerState viewer,
                               double targetX, double targetY, double targetZ,
                               double targetHeight,
                               boolean targetGlowing,
                               UUID targetPlayerUuid,
                               BlindspotConfig config,
                               long nowMs) {
        UUID worldId = viewer.getWorldId();
        if (worldId == null) return true;

        if (targetGlowing && config.isAllowGlowing()) {
            return true;
        }

        if (targetPlayerUuid != null && config.getCombatGraceMs() > 0
                && viewer.isInCombatWith(targetPlayerUuid, nowMs)) {
            return true;
        }

        double eyeX = viewer.getX();
        double eyeY = viewer.getEyeY();
        double eyeZ = viewer.getZ();

        double distSq = distSq(eyeX, eyeY, eyeZ, targetX, targetY + targetHeight * 0.5, targetZ);
        double maxSight = config.getEspMaxDistance();
        if (viewer.isBlinded()) {
            maxSight = Math.min(maxSight, config.getBlindnessSight());
        } else if (viewer.isDarkened()) {
            maxSight = Math.min(maxSight, config.getDarknessSight());
        }
        if (distSq > maxSight * maxSight) {
            return false;
        }
        if (distSq <= 2.25) {
            return true;
        }

        double dist = Math.sqrt(distSq);
        int maxSteps = Math.max(16, (int) Math.ceil(dist) + 6);
        VoxelRaycaster.OccluderLookup lookup = (bx, by, bz) -> indexManager.isOccluder(worldId, bx, by, bz);

        double pad = config.getEspHitboxPadding();
        double headY = targetY + Math.max(0.2, targetHeight - 0.1);
        double midY = targetY + targetHeight * 0.5;
        double feetY = targetY + 0.1;

        if (canReachOpenPoint(eyeX, eyeY, eyeZ, targetX, headY, targetZ, lookup, maxSteps)) return true;
        if (canReachOpenPoint(eyeX, eyeY, eyeZ, targetX, midY, targetZ, lookup, maxSteps)) return true;
        if (canReachOpenPoint(eyeX, eyeY, eyeZ, targetX, feetY, targetZ, lookup, maxSteps)) return true;
        if (pad > 0.0) {
            if (canReachOpenPoint(eyeX, eyeY, eyeZ, targetX + pad, headY, targetZ, lookup, maxSteps)) return true;
            if (canReachOpenPoint(eyeX, eyeY, eyeZ, targetX - pad, headY, targetZ, lookup, maxSteps)) return true;
            if (canReachOpenPoint(eyeX, eyeY, eyeZ, targetX, headY, targetZ + pad, lookup, maxSteps)) return true;
            if (canReachOpenPoint(eyeX, eyeY, eyeZ, targetX, headY, targetZ - pad, lookup, maxSteps)) return true;
        }
        return false;
    }

    /**
     * Prevents wall-padding ESP leaks: VoxelRaycaster skips the endpoint voxel itself,
     * so if a padded ray lands inside a solid wall right in front of an entity, reject it.
     */
    private static boolean canReachOpenPoint(double eyeX, double eyeY, double eyeZ,
                                             double tx, double ty, double tz,
                                             VoxelRaycaster.OccluderLookup lookup,
                                             int maxSteps) {
        if (lookup.isOpaque(floor(tx), floor(ty), floor(tz))) {
            return false;
        }
        return VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, tx, ty, tz, lookup, maxSteps);
    }

    private static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    /**
     * Evaluates immutable entity snapshots off-thread and applies reversible hide/show
     * transitions back on the viewer's entity thread (100% Folia-safe).
     */
    public void processSnapshots(JavaPlugin plugin,
                                 SchedulerBridge scheduler,
                                 Player viewerPlayer,
                                 PlayerState viewerState,
                                 List<EntitySnapshot> snapshots,
                                 BlindspotConfig config) {
        if (viewerPlayer == null || !viewerPlayer.isOnline() || snapshots == null || snapshots.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        long scanNum = viewerState.getEspScanCounter().incrementAndGet();
        double closeSq = (double) config.getEspCloseDistance() * config.getEspCloseDistance();
        double midSq = (double) config.getEspMidDistance() * config.getEspMidDistance();

        List<EntitySnapshot> toHide = new ArrayList<EntitySnapshot>();
        List<EntitySnapshot> toShow = new ArrayList<EntitySnapshot>();
        ConcurrentHashMap<UUID, Entity> ownedHidden = hiddenEntitiesByBlindspot.computeIfAbsent(
                viewerState.getUuid(), k -> new ConcurrentHashMap<UUID, Entity>());
        Set<Integer> activeIds = new HashSet<Integer>(snapshots.size() * 2);

        for (EntitySnapshot snap : snapshots) {
            activeIds.add(snap.entityId);
            double d2 = distSq(viewerState.getX(), viewerState.getEyeY(), viewerState.getZ(),
                    snap.x, snap.y + snap.height * 0.5, snap.z);

            if (d2 > midSq && (scanNum % 4L != 0L)) {
                continue;
            } else if (d2 > closeSq && (scanNum % 2L != 0L)) {
                continue;
            }

            boolean visible = canSeePoint(viewerState, snap.x, snap.y, snap.z,
                    snap.height, snap.glowing, snap.playerUuid, config, now);

            PlayerState.EntityVisibility vis = viewerState.getEntityVisibility().get(snap.entityId);
            if (vis == null) {
                vis = new PlayerState.EntityVisibility(!visible, now);
                viewerState.getEntityVisibility().put(snap.entityId, vis);
                if (!visible) {
                    toHide.add(snap);
                    if (snap.entityRef != null) {
                        ownedHidden.put(snap.entityUuid, snap.entityRef);
                    }
                }
                continue;
            }

            if (visible) {
                vis.resetMissed();
                vis.setLastShownMs(now);
                if (vis.isHidden()) {
                    vis.setHidden(false);
                    if (ownedHidden.remove(snap.entityUuid) != null) {
                        toShow.add(snap);
                    }
                }
            } else {
                vis.incrementMissed();
                boolean stickyExpired = (now - vis.getLastShownMs()) >= config.getEspMinVisibleMs();
                if (!vis.isHidden() && stickyExpired && vis.getMissedScans() >= config.getEspHideAfterMissed()) {
                    vis.setHidden(true);
                    if (snap.entityRef != null) {
                        ownedHidden.put(snap.entityUuid, snap.entityRef);
                    }
                    toHide.add(snap);
                }
            }
        }

        // Prune stale entity visibility entries & invalid entity references to prevent memory leaks.
        viewerState.getEntityVisibility().keySet().removeIf(id -> !activeIds.contains(id));
        Iterator<Map.Entry<UUID, Entity>> it = ownedHidden.entrySet().iterator();
        while (it.hasNext()) {
            Entity ref = it.next().getValue();
            if (ref == null || !ref.isValid()) {
                it.remove();
            }
        }

        if (toHide.isEmpty() && toShow.isEmpty()) return;

        scheduler.runForEntity(viewerPlayer, () -> {
            if (!viewerPlayer.isOnline()) return;
            for (EntitySnapshot snap : toHide) {
                if (applyHide(plugin, viewerPlayer, snap)) {
                    totalEntitiesHidden.incrementAndGet();
                }
            }
            for (EntitySnapshot snap : toShow) {
                if (applyShow(plugin, viewerPlayer, snap)) {
                    totalEntitiesShown.incrementAndGet();
                }
            }
        });
    }

    public boolean isHiddenByBlindspot(UUID viewerUuid, UUID targetUuid) {
        ConcurrentHashMap<UUID, Entity> map = hiddenEntitiesByBlindspot.get(viewerUuid);
        return map != null && map.containsKey(targetUuid);
    }

    public void clearViewer(UUID viewerUuid) {
        hiddenEntitiesByBlindspot.remove(viewerUuid);
    }

    /**
     * Restores all players & non-player entities hidden by Blindspot for a single viewer (Folia-safe).
     */
    public void restoreViewer(JavaPlugin plugin, SchedulerBridge scheduler, Player viewer) {
        if (viewer == null || !viewer.isOnline()) return;
        ConcurrentHashMap<UUID, Entity> map = hiddenEntitiesByBlindspot.remove(viewer.getUniqueId());
        if (map == null || map.isEmpty()) return;

        final List<Map.Entry<UUID, Entity>> entries = new ArrayList<Map.Entry<UUID, Entity>>(map.entrySet());
        scheduler.runForEntity(viewer, () -> {
            if (!viewer.isOnline()) return;
            for (Map.Entry<UUID, Entity> entry : entries) {
                if (restoreEntry(plugin, viewer, entry.getKey(), entry.getValue())) {
                    totalEntitiesShown.incrementAndGet();
                }
            }
        });
    }

    /**
     * Restores all entities hidden by Blindspot across every online viewer (Folia-safe).
     */
    public void restoreAll(JavaPlugin plugin, SchedulerBridge scheduler) {
        List<UUID> viewerIds = new ArrayList<UUID>(hiddenEntitiesByBlindspot.keySet());
        for (UUID viewerId : viewerIds) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null && viewer.isOnline()) {
                restoreViewer(plugin, scheduler, viewer);
            } else {
                hiddenEntitiesByBlindspot.remove(viewerId);
            }
        }
    }

    /**
     * Synchronous restore used only during plugin onDisable().
     */
    public void restoreAllImmediate(JavaPlugin plugin) {
        for (Map.Entry<UUID, ConcurrentHashMap<UUID, Entity>> viewerEntry : hiddenEntitiesByBlindspot.entrySet()) {
            Player viewer = Bukkit.getPlayer(viewerEntry.getKey());
            if (viewer == null || !viewer.isOnline()) continue;
            for (Map.Entry<UUID, Entity> targetEntry : viewerEntry.getValue().entrySet()) {
                if (restoreEntry(plugin, viewer, targetEntry.getKey(), targetEntry.getValue())) {
                    totalEntitiesShown.incrementAndGet();
                }
            }
        }
        hiddenEntitiesByBlindspot.clear();
    }

    private boolean restoreEntry(JavaPlugin plugin, Player viewer, UUID targetId, Entity entityRef) {
        try {
            if (entityRef instanceof Player) {
                Player target = (Player) entityRef;
                if (target.isOnline()) {
                    viewer.showPlayer(plugin, target);
                    return true;
                }
                return false;
            }
            Player targetPlayer = Bukkit.getPlayer(targetId);
            if (targetPlayer != null && targetPlayer.isOnline()) {
                viewer.showPlayer(plugin, targetPlayer);
                return true;
            }
            if (SHOW_ENTITY_METHOD != null && entityRef != null && entityRef.isValid()) {
                SHOW_ENTITY_METHOD.invoke(viewer, plugin, entityRef);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private boolean applyHide(JavaPlugin plugin, Player viewer, EntitySnapshot snap) {
        if (snap.playerUuid != null) {
            Player target = Bukkit.getPlayer(snap.playerUuid);
            if (target != null && target.isOnline()) {
                viewer.hidePlayer(plugin, target);
                return true;
            }
            return false;
        }
        if (HIDE_ENTITY_METHOD != null && snap.entityRef != null && snap.entityRef.isValid()) {
            try {
                HIDE_ENTITY_METHOD.invoke(viewer, plugin, snap.entityRef);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    private boolean applyShow(JavaPlugin plugin, Player viewer, EntitySnapshot snap) {
        if (snap.playerUuid != null) {
            Player target = Bukkit.getPlayer(snap.playerUuid);
            if (target != null && target.isOnline()) {
                viewer.showPlayer(plugin, target);
                return true;
            }
            return false;
        }
        if (SHOW_ENTITY_METHOD != null && snap.entityRef != null && snap.entityRef.isValid()) {
            try {
                SHOW_ENTITY_METHOD.invoke(viewer, plugin, snap.entityRef);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    public long getTotalEntitiesHidden() {
        return totalEntitiesHidden.get();
    }

    public long getTotalEntitiesShown() {
        return totalEntitiesShown.get();
    }

    public int getCurrentlyHiddenCount() {
        int count = 0;
        for (ConcurrentHashMap<UUID, Entity> map : hiddenEntitiesByBlindspot.values()) {
            count += map.size();
        }
        return count;
    }

    public boolean shouldProtectEntity(Entity entity, BlindspotConfig config) {
        if (entity == null) return false;
        if (entity instanceof Player) return config.isHidePlayers();
        if (entity instanceof StorageMinecart) return config.isHideStorageCarts();
        if (entity instanceof Minecart) return config.isHideMinecarts();
        if (entity instanceof Boat) return config.isHideBoats();
        if (entity instanceof ItemFrame) return config.isHideItemFrames();
        if (entity instanceof Painting) return config.isHidePaintings();
        if (entity instanceof Item) return config.isHideDroppedItems();
        if (entity instanceof ExperienceOrb) return config.isHideXpOrbs();
        if (entity instanceof Projectile) return config.isHideProjectiles();
        if (entity instanceof LivingEntity) return config.isHideMobs();
        return false;
    }

    private static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    public static final class EntitySnapshot {
        public final int entityId;
        public final UUID entityUuid;
        public final UUID playerUuid;
        public final Entity entityRef;
        public final double x;
        public final double y;
        public final double z;
        public final double height;
        public final boolean glowing;

        public EntitySnapshot(int entityId, UUID entityUuid, UUID playerUuid, Entity entityRef,
                              double x, double y, double z, double height, boolean glowing) {
            this.entityId = entityId;
            this.entityUuid = entityUuid;
            this.playerUuid = playerUuid;
            this.entityRef = entityRef;
            this.x = x;
            this.y = y;
            this.z = z;
            this.height = height;
            this.glowing = glowing;
        }
    }
}
