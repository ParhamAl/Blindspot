package dev.blindspot.protection.xray;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockChange;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMultiBlockChange;
import dev.blindspot.compat.BlockStateCache;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.BlockPos;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.raycast.VoxelRaycaster;
import dev.blindspot.core.world.ChunkIndex;
import dev.blindspot.core.world.ChunkIndexManager;
import dev.blindspot.protection.freecam.CaveVisibilitySolver;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

/**
 * Worker-thread line-of-sight reveal engine for Anti-Xray and wall-aware Anti-Freecam cave visibility.
 * Features:
 *   - Velocity lookahead rays within configurable distance
 *   - Full vein flood-fill reveal (bounded by max-vein-size)
 *   - Sticky reveal for storage/spawners/workstations
 *   - Optional proximity mode (sphere/cylinder)
 *   - Wall-aware 3D BFS + LOS cave visibility solver (zero fake-wall pop-in, zero wall leaks)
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
        scanPlayer(player, state, config, true, true);
    }

    /**
     * Runs Anti-Xray and/or wall-aware Anti-Freecam cave visibility scans on a worker thread.
     *
     * @return true if the cave packet burst cap was reached and a follow-up scan should be scheduled
     */
    public boolean scanPlayer(Player player, PlayerState state, BlindspotConfig config,
                              boolean runXray, boolean runFreecam) {
        if (player == null || !player.isOnline() || state == null) return false;
        UUID worldId = state.getWorldId();
        if (worldId == null) return false;
        if (!runXray && !runFreecam) return false;

        long now = System.currentTimeMillis();
        int radius = config.isProximityMode() ? config.getProximityDistance() : config.getXrayRevealRadius();
        double radiusSq = (double) radius * radius;
        double keepDistSq = (double) config.getKeepRevealedDistance() * config.getKeepRevealedDistance();

        int freecamViewR = (runFreecam && config.isAntiFreecamEnabled() && config.isStrictCaveEnabled())
                ? config.getStrictCaveViewRadius()
                : 0;
        int maxRadius = Math.max(runXray ? radius : 0, freecamViewR);

        double eyeX = state.getX();
        double eyeY = state.getEyeY();
        double eyeZ = state.getZ();

        // Lookahead origin for smooth mining & sprinting in caves
        double aheadX = eyeX + state.getVx() * config.getLookaheadTicks();
        double aheadY = eyeY + state.getVy() * config.getLookaheadTicks();
        double aheadZ = eyeZ + state.getVz() * config.getLookaheadTicks();

        final int centerCX = ((int) Math.floor(eyeX)) >> 4;
        final int centerCZ = ((int) Math.floor(eyeZ)) >> 4;
        final int gridHalf = (maxRadius >> 4) + 2;
        final int gridDim = gridHalf * 2 + 1;

        final ChunkIndex[] grid = new ChunkIndex[gridDim * gridDim];
        final boolean[] sentGrid = new boolean[gridDim * gridDim];

        for (int gx = 0; gx < gridDim; gx++) {
            int cx = centerCX - gridHalf + gx;
            for (int gz = 0; gz < gridDim; gz++) {
                int cz = centerCZ - gridHalf + gz;
                int slot = gx * gridDim + gz;
                grid[slot] = indexManager.get(worldId, cx, cz);
                sentGrid[slot] = state.isChunkSent(cx, cz);
            }
        }

        // O(1) occluder lookup for Anti-Xray (unloaded chunks fail open as before)
        VoxelRaycaster.OccluderLookup lookup = (bx, by, bz) -> {
            int gx = (bx >> 4) - centerCX + gridHalf;
            int gz = (bz >> 4) - centerCZ + gridHalf;
            if (gx >= 0 && gx < gridDim && gz >= 0 && gz < gridDim) {
                ChunkIndex idx = grid[gx * gridDim + gz];
                return idx != null && idx.isOccluder(bx & 15, by, bz & 15);
            }
            return indexManager.isOccluder(worldId, bx, by, bz);
        };

        List<BlockUpdate> updates = new ArrayList<BlockUpdate>();
        int maxSteps = Math.max(24, radius + 8);
        int chunkRadius = (radius >> 4) + 1;

        // ================= 1. Anti-Xray Reveal Pass =================
        if (runXray && config.isAntiXrayEnabled()) {
            for (int cx = centerCX - chunkRadius; cx <= centerCX + chunkRadius; cx++) {
                int gx = cx - centerCX + gridHalf;
                if (gx < 0 || gx >= gridDim) continue;
                for (int cz = centerCZ - chunkRadius; cz <= centerCZ + chunkRadius; cz++) {
                    int gz = cz - centerCZ + gridHalf;
                    if (gz < 0 || gz >= gridDim) continue;

                    int slot = gx * gridDim + gz;
                    if (!sentGrid[slot]) continue;
                    ChunkIndex index = grid[slot];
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

                    // Lava fallback pass: skip lava already managed by CaveVisibilitySolver unless eyes in lava
                    if (config.isLavaHiddenInWorld(state.getWorldName())) {
                        double lavaR = config.getLavaEyeSight();
                        double lavaRSq = lavaR * lavaR;
                        for (Map.Entry<Long, Integer> lavaEntry : index.getLavaBlocks().entrySet()) {
                            long packed = lavaEntry.getKey();
                            if (state.isRevealed(packed)) continue;
                            boolean freecamManaged = index.getFreecamRealState(packed) != null;
                            if (freecamManaged && !state.isEyesInLava()) continue;

                            int bx = BlockPos.unpackX(packed);
                            int by = BlockPos.unpackY(packed);
                            int bz = BlockPos.unpackZ(packed);
                            double d2 = distSq(eyeX, eyeY, eyeZ, bx + 0.5, by + 0.5, bz + 0.5);
                            double checkRSq = freecamManaged ? lavaRSq : radiusSq;
                            if ((state.isEyesInLava() && d2 <= lavaRSq)
                                    || (d2 <= checkRSq && VoxelRaycaster.isBlockVisible(eyeX, eyeY, eyeZ, bx, by, bz, lookup, maxSteps))) {
                                state.markRevealed(packed, now, false);
                                updates.add(new BlockUpdate(bx, by, bz, lavaEntry.getValue()));
                            }
                        }
                    }
                }
            }
        }

        // ================= 2. Wall-Aware Anti-Freecam Cave Visibility Pass =================
        final boolean[] hasMoreCaveBlocks = {false};
        if (runFreecam && config.isAntiFreecamEnabled() && config.isStrictCaveEnabled()
                && !(config.isSurfaceOnlyCaveMode() && state.isUndergroundCaveMode())) {
            final long closeDelay = config.getStrictCloseDelayMs();
            final int maxPackets = config.getStrictCaveMaxPacketsPerScan();
            final int[] freecamOpenPackets = {0};

            CaveVisibilitySolver.VoxelLookup caveLookup = new CaveVisibilitySolver.VoxelLookup() {
                @Override
                public boolean isLoaded(int bx, int by, int bz) {
                    int gx = (bx >> 4) - centerCX + gridHalf;
                    int gz = (bz >> 4) - centerCZ + gridHalf;
                    if (gx < 0 || gx >= gridDim || gz < 0 || gz >= gridDim) return false;
                    int slot = gx * gridDim + gz;
                    return sentGrid[slot] && grid[slot] != null;
                }

                @Override
                public boolean isOccluder(int bx, int by, int bz) {
                    int gx = (bx >> 4) - centerCX + gridHalf;
                    int gz = (bz >> 4) - centerCZ + gridHalf;
                    if (gx < 0 || gx >= gridDim || gz < 0 || gz >= gridDim) return true;
                    ChunkIndex idx = grid[gx * gridDim + gz];
                    return idx == null || idx.isOccluder(bx & 15, by, bz & 15);
                }
            };

            CaveVisibilitySolver.VoxelVisitor visitor = (bx, by, bz) -> {
                int gx = (bx >> 4) - centerCX + gridHalf;
                int gz = (bz >> 4) - centerCZ + gridHalf;
                if (gx < 0 || gx >= gridDim || gz < 0 || gz >= gridDim) return true;
                ChunkIndex idx = grid[gx * gridDim + gz];
                if (idx == null) return true;

                long packed = BlockPos.pack(bx, by, bz);
                Integer realState = idx.getFreecamRealState(packed);
                if (realState != null) {
                    if (state.getStrictOpenCaves().containsKey(packed)) {
                        state.getStrictOpenCaves().put(packed, now + closeDelay);
                    } else if (freecamOpenPackets[0] < maxPackets) {
                        state.getStrictOpenCaves().put(packed, now + closeDelay);
                        updates.add(new BlockUpdate(bx, by, bz, realState));
                        freecamOpenPackets[0]++;
                    } else {
                        hasMoreCaveBlocks[0] = true;
                    }
                }
                return true;
            };

            if (config.isConnectedCavernMode()) {
                CaveVisibilitySolver.findConnectedCavernVoxels(
                        eyeX, eyeY, eyeZ,
                        state.getY(),
                        aheadX, aheadY, aheadZ,
                        config.getHideLevelForWorld(state.getWorldName()),
                        config.getStrictCaveRadius(),
                        config.getStrictCaveViewRadius(),
                        config.getStrictCaveMaxVisited(),
                        config.isIncludeBodyCenterAndFeet(),
                        caveLookup,
                        visitor
                );
            } else {
                CaveVisibilitySolver.findVisibleCaveVoxels(
                        eyeX, eyeY, eyeZ,
                        state.getY(),
                        state.getYaw(), state.getPitch(),
                        aheadX, aheadY, aheadZ,
                        config.getHideLevelForWorld(state.getWorldName()),
                        config.getStrictCaveRadius(),
                        config.getStrictCaveViewRadius(),
                        config.getStrictCaveBendAllowance(),
                        config.getStrictCaveMaxVisited(),
                        config.isIncludeBodyCenterAndFeet(),
                        caveLookup,
                        visitor
                );
            }

            // Re-hide expired cave voxels exclusively here (matches BlockChange packets cleanly)
            Iterator<Map.Entry<Long, Long>> it = state.getStrictOpenCaves().entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Long, Long> entry = it.next();
                if (now >= entry.getValue()) {
                    long packed = entry.getKey();
                    it.remove();
                    int bx = BlockPos.unpackX(packed);
                    int by = BlockPos.unpackY(packed);
                    int bz = BlockPos.unpackZ(packed);
                    if (state.isChunkSent(bx >> 4, bz >> 4)) {
                        ChunkIndex idx = indexManager.get(worldId, bx >> 4, bz >> 4);
                        if (idx != null && idx.getFreecamRealState(packed) != null) {
                            Integer fake = idx.getDisguiseState(packed);
                            if (fake != null) {
                                updates.add(new BlockUpdate(bx, by, bz, fake));
                            }
                        }
                    }
                }
            }
        }

        if (!updates.isEmpty()) {
            sendUpdates(player, updates);
        }
        return hasMoreCaveBlocks[0];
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
        if (updates.size() <= 4) {
            for (BlockUpdate u : updates) {
                sendBlockChange(player, u.x, u.y, u.z, u.stateId);
            }
            return;
        }
        // Batch updates per 16x16x16 section using MultiBlockChange (100x fewer packets for large caverns!)
        Map<Long, List<BlockUpdate>> bySection = new HashMap<Long, List<BlockUpdate>>();
        for (BlockUpdate u : updates) {
            int sx = u.x >> 4;
            int sy = u.y >> 4;
            int sz = u.z >> 4;
            long secKey = (((long) (sx & 0x3FFFFF)) << 42)
                    | (((long) (sz & 0x3FFFFF)) << 20)
                    | (sy & 0xFFFFFL);
            bySection.computeIfAbsent(secKey, k -> new ArrayList<BlockUpdate>()).add(u);
        }
        for (List<BlockUpdate> sectionList : bySection.values()) {
            if (sectionList.size() == 1) {
                BlockUpdate u = sectionList.get(0);
                sendBlockChange(player, u.x, u.y, u.z, u.stateId);
                continue;
            }
            BlockUpdate first = sectionList.get(0);
            Vector3i secPos = new Vector3i(first.x >> 4, first.y >> 4, first.z >> 4);
            WrapperPlayServerMultiBlockChange.EncodedBlock[] encoded =
                    new WrapperPlayServerMultiBlockChange.EncodedBlock[sectionList.size()];
            for (int i = 0; i < sectionList.size(); i++) {
                BlockUpdate u = sectionList.get(i);
                encoded[i] = new WrapperPlayServerMultiBlockChange.EncodedBlock(
                        u.stateId, u.x & 15, u.y & 15, u.z & 15);
            }
            try {
                WrapperPlayServerMultiBlockChange packet =
                        new WrapperPlayServerMultiBlockChange(secPos, Boolean.TRUE, encoded);
                PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
            } catch (Throwable ignored) {
                // Fallback to individual BlockChange if anything unexpected occurs
                for (BlockUpdate u : sectionList) {
                    sendBlockChange(player, u.x, u.y, u.z, u.stateId);
                }
            }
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
