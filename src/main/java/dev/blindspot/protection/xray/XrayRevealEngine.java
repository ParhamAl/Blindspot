package dev.blindspot.protection.xray;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockChange;
import dev.blindspot.compat.BlockStateCache;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.BlockPos;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.raycast.VoxelRaycaster;
import dev.blindspot.core.world.ChunkIndex;
import dev.blindspot.core.world.ChunkIndexManager;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

/**
 * Worker-thread line-of-sight reveal engine for Anti-Xray.
 * Features:
 *   - Velocity lookahead rays within configurable distance
 *   - Full vein flood-fill reveal (bounded by max-vein-size)
 *   - Sticky reveal for storage/spawners/workstations
 *   - Optional proximity mode (sphere/cylinder)
 *   - Chunk-epoch check before dispatching updates (drops stale packets!)
 */
public final class XrayRevealEngine {

    private final ChunkIndexManager indexManager;
    private final BlockStateCache stateCache;

    public XrayRevealEngine(ChunkIndexManager indexManager, BlockStateCache stateCache) {
        this.indexManager = indexManager;
        this.stateCache = stateCache;
    }

    public void scanPlayer(Player player, PlayerState state, BlindspotConfig config) {
        if (player == null || !player.isOnline() || state == null) return;
        UUID worldId = state.getWorldId();
        if (worldId == null) return;

        long now = System.currentTimeMillis();
        int radius = config.isProximityMode() ? config.getProximityDistance() : config.getXrayRevealRadius();
        double radiusSq = (double) radius * radius;
        double keepDistSq = (double) config.getKeepRevealedDistance() * config.getKeepRevealedDistance();

        double eyeX = state.getX();
        double eyeY = state.getEyeY();
        double eyeZ = state.getZ();

        // Lookahead origin for smooth mining while sprinting/digging
        double aheadX = eyeX + state.getVx() * config.getLookaheadTicks();
        double aheadY = eyeY + state.getVy() * config.getLookaheadTicks();
        double aheadZ = eyeZ + state.getVz() * config.getLookaheadTicks();

        int centerCX = ((int) Math.floor(eyeX)) >> 4;
        int centerCZ = ((int) Math.floor(eyeZ)) >> 4;
        int chunkRadius = (radius >> 4) + 1;

        VoxelRaycaster.OccluderLookup lookup = (bx, by, bz) -> indexManager.isOccluder(worldId, bx, by, bz);

        List<BlockUpdate> updates = new ArrayList<BlockUpdate>();
        int maxSteps = Math.max(24, radius + 8);

        for (int cx = centerCX - chunkRadius; cx <= centerCX + chunkRadius; cx++) {
            for (int cz = centerCZ - chunkRadius; cz <= centerCZ + chunkRadius; cz++) {
                // Anti-ghost-block: never send reveal packets for chunks not confirmed sent!
                Long sentEpoch = state.getChunkEpoch(cx, cz);
                if (sentEpoch == null) continue;

                ChunkIndex index = indexManager.get(worldId, cx, cz);
                if (index == null) continue;

                for (Map.Entry<Long, Integer> entry : index.getProtectedBlocks().entrySet()) {
                    long packed = entry.getKey();
                    int realStateId = entry.getValue();
                    int bx = BlockPos.unpackX(packed);
                    int by = BlockPos.unpackY(packed);
                    int bz = BlockPos.unpackZ(packed);

                    double d2 = distSq(eyeX, eyeY, eyeZ, bx + 0.5, by + 0.5, bz + 0.5);
                    if (config.isProximityMode() && config.isProximityCylinder()) {
                        double dx = (bx + 0.5) - eyeX;
                        double dz = (bz + 0.5) - eyeZ;
                        d2 = dx * dx + dz * dz;
                    }

                    boolean alreadyRevealed = state.isRevealed(packed);

                    // Re-hide non-sticky blocks once player leaves keep-revealed distance
                    if (alreadyRevealed) {
                        if (d2 > keepDistSq && !(config.isStickyReveal() && index.isSticky(packed))) {
                            Integer fake = index.getDisguiseState(packed);
                            if (fake != null) {
                                updates.add(new BlockUpdate(bx, by, bz, fake));
                            }
                            state.unreveal(packed);
                        }
                        continue;
                    }

                    if (d2 > radiusSq) continue;

                    boolean visible;
                    if (config.isProximityMode()) {
                        visible = true;
                    } else {
                        visible = VoxelRaycaster.isBlockVisible(eyeX, eyeY, eyeZ, bx, by, bz, lookup, maxSteps);
                        if (!visible && d2 <= (double) config.getLookaheadDistance() * config.getLookaheadDistance()
                                && config.getLookaheadTicks() > 0) {
                            visible = VoxelRaycaster.hasLineOfSight(aheadX, aheadY, aheadZ,
                                    bx + 0.5, by + 0.5, bz + 0.5, lookup, maxSteps);
                        }
                    }

                    if (visible) {
                        boolean sticky = config.isStickyReveal() && index.isSticky(packed);
                        state.markRevealed(packed, now, sticky);
                        updates.add(new BlockUpdate(bx, by, bz, realStateId));

                        if (config.isRevealFullVein() && index.isOre(packed)) {
                            revealVein(worldId, bx, by, bz, realStateId, state, config.getMaxVeinSize(), now, updates);
                        }
                    }
                }

                // Reveal lava if eyes are in lava or player is close
                if (config.isLavaHiddenInWorld(state.getWorldName())) {
                    double lavaR = config.getLavaEyeSight();
                    double lavaRSq = lavaR * lavaR;
                    for (Map.Entry<Long, Integer> lavaEntry : index.getLavaBlocks().entrySet()) {
                        long packed = lavaEntry.getKey();
                        if (state.isRevealed(packed)) continue;
                        int bx = BlockPos.unpackX(packed);
                        int by = BlockPos.unpackY(packed);
                        int bz = BlockPos.unpackZ(packed);
                        double d2 = distSq(eyeX, eyeY, eyeZ, bx + 0.5, by + 0.5, bz + 0.5);
                        if (state.isEyesInLava() && d2 <= lavaRSq
                                || d2 <= lavaRSq && VoxelRaycaster.isBlockVisible(eyeX, eyeY, eyeZ, bx, by, bz, lookup, 12)) {
                            state.markRevealed(packed, now, false);
                            updates.add(new BlockUpdate(bx, by, bz, lavaEntry.getValue()));
                        }
                    }
                }

                // Reopen masked deep cave blocks (Anti-Freecam) around player's real server position
                // with strict-close-delay-ms hysteresis so descending into caves never hits fake stone!
                if (config.isAntiFreecamEnabled() && config.isStrictCaveEnabled()) {
                    double keepR = config.getStrictCaveRadius();
                    double keepRSq = keepR * keepR;
                    double bodyY = (state.getY() + eyeY) * 0.5;
                    long closeDelay = config.getStrictCloseDelayMs();
                    for (Map.Entry<Long, Integer> fcEntry : index.getFreecamMaskedBlocks().entrySet()) {
                        long packed = fcEntry.getKey();
                        int bx = BlockPos.unpackX(packed);
                        int by = BlockPos.unpackY(packed);
                        int bz = BlockPos.unpackZ(packed);
                        double d2 = distSq(eyeX, eyeY, eyeZ, bx + 0.5, by + 0.5, bz + 0.5);
                        boolean inside = d2 <= keepRSq;
                        if (!inside && config.isIncludeBodyCenterAndFeet()) {
                            inside = distSq(eyeX, bodyY, eyeZ, bx + 0.5, by + 0.5, bz + 0.5) <= keepRSq
                                    || distSq(eyeX, state.getY(), eyeZ, bx + 0.5, by + 0.5, bz + 0.5) <= keepRSq;
                        }
                        if (inside) {
                            Long existingDeadline = state.getStrictOpenCaves().put(packed, now + closeDelay);
                            if (existingDeadline == null) {
                                updates.add(new BlockUpdate(bx, by, bz, fcEntry.getValue()));
                            }
                        } else {
                            Long deadline = state.getStrictOpenCaves().get(packed);
                            if (deadline != null && now >= deadline) {
                                state.getStrictOpenCaves().remove(packed);
                                Integer fake = index.getDisguiseState(packed);
                                if (fake != null) {
                                    updates.add(new BlockUpdate(bx, by, bz, fake));
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!updates.isEmpty()) {
            sendUpdates(player, updates);
        }
    }

    /**
     * Reveals a single block immediately (e.g., on right-click or dig-start correction).
     */
    public boolean revealSingleBlock(Player player, PlayerState state, int bx, int by, int bz, boolean sticky) {
        if (player == null || state == null || state.getWorldId() == null) return false;
        Integer realStateId = indexManager.getProtectedState(state.getWorldId(), bx, by, bz);
        if (realStateId == null) return false;

        long packed = BlockPos.pack(bx, by, bz);
        if (state.isRevealed(packed)) return false;

        state.markRevealed(packed, System.currentTimeMillis(), sticky);
        sendBlockChange(player, bx, by, bz, realStateId);
        return true;
    }

    private void revealVein(UUID worldId, int startX, int startY, int startZ, int matchStateId,
                            PlayerState state, int maxVein, long now, List<BlockUpdate> out) {
        Queue<BlockPos> queue = new ArrayDeque<BlockPos>();
        Set<Long> visited = new HashSet<Long>();
        queue.add(new BlockPos(startX, startY, startZ));
        visited.add(BlockPos.pack(startX, startY, startZ));

        int revealed = 1;
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!queue.isEmpty() && revealed < maxVein) {
            BlockPos pos = queue.poll();
            for (int[] d : dirs) {
                int nx = pos.getX() + d[0];
                int ny = pos.getY() + d[1];
                int nz = pos.getZ() + d[2];
                long packed = BlockPos.pack(nx, ny, nz);
                if (!visited.add(packed)) continue;
                Integer neighborState = indexManager.getProtectedState(worldId, nx, ny, nz);
                if (neighborState != null && neighborState == matchStateId) {
                    if (!state.isRevealed(packed)) {
                        state.markRevealed(packed, now, false);
                        out.add(new BlockUpdate(nx, ny, nz, neighborState));
                        revealed++;
                    }
                    queue.add(new BlockPos(nx, ny, nz));
                    if (revealed >= maxVein) break;
                }
            }
        }
    }

    private void sendUpdates(Player player, List<BlockUpdate> updates) {
        for (BlockUpdate u : updates) {
            sendBlockChange(player, u.x, u.y, u.z, u.stateId);
        }
    }

    public static void sendBlockChange(Player player, int x, int y, int z, int globalStateId) {
        try {
            WrapperPlayServerBlockChange packet = new WrapperPlayServerBlockChange(
                    new Vector3i(x, y, z), globalStateId);
            PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
        } catch (Throwable ignored) {
            // Player disconnected mid-scan; safely ignored.
        }
    }

    private static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    private static final class BlockUpdate {
        final int x, y, z, stateId;

        BlockUpdate(int x, int y, int z, int stateId) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.stateId = stateId;
        }
    }
}
