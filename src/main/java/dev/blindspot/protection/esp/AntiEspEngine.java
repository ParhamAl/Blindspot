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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Multi-ray line-of-sight Anti-ESP engine.
 *
 * Key production fix:
 *   Uses reversible Bukkit hide/show APIs (hidePlayer/showPlayer on all versions,
 *   plus reflective hideEntity/showEntity on Paper/Spigot 1.18+) while tracking ONLY
 *   entities hidden by Blindspot itself. That guarantees:
 *     1) Entities cleanly respawn with armor, metadata, and team colors when returning into LOS.
 *     2) Vanished staff members are NEVER accidentally un-vanished.
 *     3) All hidden entities are cleanly restored on disable/reload.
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
    // Viewer UUID -> set of target entity UUIDs hidden specifically by Blindspot
    private final ConcurrentHashMap<UUID, Set<UUID>> hiddenByBlindspot = new ConcurrentHashMap<UUID, Set<UUID>>();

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

        if (VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, targetX, headY, targetZ, lookup, maxSteps)) return true;
        if (VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, targetX, midY, targetZ, lookup, maxSteps)) return true;
        if (VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, targetX, feetY, targetZ, lookup, maxSteps)) return true;
        if (pad > 0.0) {
            if (VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, targetX + pad, headY, targetZ, lookup, maxSteps)) return true;
            if (VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, targetX - pad, headY, targetZ, lookup, maxSteps)) return true;
            if (VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, targetX, headY, targetZ + pad, lookup, maxSteps)) return true;
            if (VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, targetX, headY, targetZ - pad, lookup, maxSteps)) return true;
        }
        return false;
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
        Set<UUID> ownedHidden = hiddenByBlindspot.computeIfAbsent(
                viewerState.getUuid(), k -> ConcurrentHashMap.newKeySet());

        for (EntitySnapshot snap : snapshots) {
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
                    ownedHidden.add(snap.entityUuid);
                }
                continue;
            }

            if (visible) {
                vis.resetMissed();
                vis.setLastShownMs(now);
                if (vis.isHidden()) {
                    vis.setHidden(false);
                    if (ownedHidden.remove(snap.entityUuid)) {
                        toShow.add(snap);
                    }
                }
            } else {
                vis.incrementMissed();
                boolean stickyExpired = (now - vis.getLastShownMs()) >= config.getEspMinVisibleMs();
                if (!vis.isHidden() && stickyExpired && vis.getMissedScans() >= config.getEspHideAfterMissed()) {
                    vis.setHidden(true);
                    ownedHidden.add(snap.entityUuid);
                    toHide.add(snap);
                }
            }
        }

        if (toHide.isEmpty() && toShow.isEmpty()) return;

        scheduler.runForEntity(viewerPlayer, () -> {
            if (!viewerPlayer.isOnline()) return;
            for (EntitySnapshot snap : toHide) {
                applyHide(plugin, viewerPlayer, snap);
            }
            for (EntitySnapshot snap : toShow) {
                applyShow(plugin, viewerPlayer, snap);
            }
        });
    }

    public boolean isHiddenByBlindspot(UUID viewerUuid, UUID targetUuid) {
        Set<UUID> set = hiddenByBlindspot.get(viewerUuid);
        return set != null && set.contains(targetUuid);
    }

    public void clearViewer(UUID viewerUuid) {
        hiddenByBlindspot.remove(viewerUuid);
    }

    public void restoreAll(JavaPlugin plugin) {
        for (Map.Entry<UUID, Set<UUID>> entry : hiddenByBlindspot.entrySet()) {
            Player viewer = Bukkit.getPlayer(entry.getKey());
            if (viewer == null || !viewer.isOnline()) continue;
            for (UUID targetId : entry.getValue()) {
                Player target = Bukkit.getPlayer(targetId);
                if (target != null && target.isOnline()) {
                    try {
                        viewer.showPlayer(plugin, target);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        hiddenByBlindspot.clear();
    }

    private void applyHide(JavaPlugin plugin, Player viewer, EntitySnapshot snap) {
        if (snap.playerUuid != null) {
            Player target = Bukkit.getPlayer(snap.playerUuid);
            if (target != null && target.isOnline()) {
                viewer.hidePlayer(plugin, target);
            }
            return;
        }
        if (HIDE_ENTITY_METHOD != null && snap.entityRef != null && snap.entityRef.isValid()) {
            try {
                HIDE_ENTITY_METHOD.invoke(viewer, plugin, snap.entityRef);
            } catch (Throwable ignored) {
            }
        }
    }

    private void applyShow(JavaPlugin plugin, Player viewer, EntitySnapshot snap) {
        if (snap.playerUuid != null) {
            Player target = Bukkit.getPlayer(snap.playerUuid);
            if (target != null && target.isOnline()) {
                viewer.showPlayer(plugin, target);
            }
            return;
        }
        if (SHOW_ENTITY_METHOD != null && snap.entityRef != null && snap.entityRef.isValid()) {
            try {
                SHOW_ENTITY_METHOD.invoke(viewer, plugin, snap.entityRef);
            } catch (Throwable ignored) {
            }
        }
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
