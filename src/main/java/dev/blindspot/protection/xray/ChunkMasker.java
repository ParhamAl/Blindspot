package dev.blindspot.protection.xray;

import com.github.retrooper.packetevents.protocol.world.chunk.BaseChunk;
import com.github.retrooper.packetevents.protocol.world.chunk.Column;
import com.github.retrooper.packetevents.protocol.world.chunk.TileEntity;
import dev.blindspot.compat.BlockStateCache;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.model.RevealCategory;
import dev.blindspot.core.world.ChunkIndex;
import dev.blindspot.core.world.ChunkIndexManager;
import org.bukkit.World;

import java.util.UUID;

/**
 * Rewrites outgoing chunk sections so sealed ores, storage, spawners, redstone,
 * workstations, underground caves below hide-level, and distant skybases are hidden.
 *
 * Designed around lessons from real production issues:
 *   - Uses dynamic BlockStateCache (no fixed-array overflow on newer MC versions)
 *   - Uses dynamic world minY/maxY (works on 1.16 [0..256] and 1.17+ [-64..320])
 *   - Never hides blocks for already-bypassed players or active reveal overrides
 *   - Records clean ChunkIndex snapshot so XrayRevealEngine & DigValidator stay in sync
 */
public final class ChunkMasker {

    private final BlockStateCache stateCache;
    private final ChunkIndexManager indexManager;
    private final java.util.concurrent.atomic.AtomicLong totalChunksMasked = new java.util.concurrent.atomic.AtomicLong(0L);
    private final java.util.concurrent.atomic.AtomicLong totalBlocksMasked = new java.util.concurrent.atomic.AtomicLong(0L);
    private final java.util.concurrent.atomic.AtomicLong totalFreecamMasked = new java.util.concurrent.atomic.AtomicLong(0L);
    private final java.util.concurrent.atomic.AtomicLong totalTileEntitiesStripped = new java.util.concurrent.atomic.AtomicLong(0L);
    private final java.util.concurrent.atomic.AtomicLong totalChunksUnmodified = new java.util.concurrent.atomic.AtomicLong(0L);

    public ChunkMasker(BlockStateCache stateCache, ChunkIndexManager indexManager) {
        this.stateCache = stateCache;
        this.indexManager = indexManager;
    }

    public long getTotalChunksMasked() { return totalChunksMasked.get(); }
    public long getTotalBlocksMasked() { return totalBlocksMasked.get(); }
    public long getTotalFreecamMasked() { return totalFreecamMasked.get(); }
    public long getTotalTileEntitiesStripped() { return totalTileEntitiesStripped.get(); }
    public long getTotalChunksUnmodified() { return totalChunksUnmodified.get(); }

    /**
     * Masks a PacketEvents chunk column in place and refreshes the corresponding ChunkIndex.
     *
     * @return true if the chunk was modified
     */
    public boolean maskColumn(Column column,
                              UUID worldId,
                              String worldName,
                              World.Environment env,
                              int minY,
                              int maxY,
                              PlayerState state,
                              BlindspotConfig config,
                              boolean bypassXray,
                              boolean bypassFreecam) {
        if (column == null || column.getChunks() == null) return false;

        int chunkX = column.getX();
        int chunkZ = column.getZ();
        BaseChunk[] sections = column.getChunks();

        ChunkIndex index = indexManager.getOrCreate(worldId, chunkX, chunkZ, minY, maxY);
        index.clearDynamicData();

        int defaultFill = resolveDefaultFill(env, config);
        int deepslateFill = env == World.Environment.NORMAL ? stateCache.getDeepslateStateId() : defaultFill;
        int airId = stateCache.getAirStateId();

        boolean hideXray = config.isAntiXrayEnabled() && !bypassXray
                && (!state.isBedrock() || config.isBedrockAntiXray())
                && !state.isCategoryRevealed(RevealCategory.ALL);
        boolean hideFreecam = config.isAntiFreecamEnabled() && !bypassFreecam
                && (!state.isBedrock() || config.isBedrockAntiFreecam())
                && !state.isCategoryRevealed(RevealCategory.FREECAM)
                && !state.isCategoryRevealed(RevealCategory.ALL);
        boolean fillCaveAir = hideFreecam
                && (!config.isSurfaceOnlyCaveMode() || !state.isUndergroundCaveMode());
        boolean hideLava = config.isLavaHiddenInWorld(worldName) && !bypassXray;

        int hideLevel = config.getHideLevelForWorld(worldName);
        int worldBaseX = chunkX << 4;
        int worldBaseZ = chunkZ << 4;

        // Check distant skybase rule
        double distSqToPlayer = chunkDistanceSq(chunkX, chunkZ, state.getX(), state.getZ());
        boolean hideSkybase = hideXray && config.isSkybaseEnabled()
                && distSqToPlayer >= (double) config.getSkybaseMinDistance() * config.getSkybaseMinDistance();

        boolean modified = false;
        long chunkMaskedXray = 0L;
        long chunkMaskedFreecam = 0L;

        for (int sIdx = 0; sIdx < sections.length; sIdx++) {
            BaseChunk section = sections[sIdx];
            if (section == null) continue;

            int sectionBaseY = minY + (sIdx << 4);
            for (int ly = 0; ly < 16; ly++) {
                int worldY = sectionBaseY + ly;
                if (worldY < minY || worldY >= maxY) continue;

                boolean belowHideLevel = fillCaveAir && worldY < hideLevel;
                boolean skybaseLayer = hideSkybase && worldY >= config.getSkybaseMinY();
                int envFill = (env == World.Environment.NORMAL && worldY < 0) ? deepslateFill : defaultFill;

                for (int lz = 0; lz < 16; lz++) {
                    int worldZ = worldBaseZ + lz;
                    for (int lx = 0; lx < 16; lx++) {
                        int worldX = worldBaseX + lx;
                        int stateId = section.getBlockId(lx, ly, lz);
                        if (stateId == airId || stateCache.isAir(stateId)) {
                            if (belowHideLevel) {
                                // Only keep the player's tight body safety box unmasked on initial chunk send;
                                // CaveVisibilitySolver opens all wall-reachable cave air smoothly without wall leaks!
                                if (!isInsideBodySafetyBox(worldX, worldY, worldZ, state)) {
                                    index.putFreecamMasked(worldX, worldY, worldZ, stateId, envFill);
                                    section.set(lx, ly, lz, envFill);
                                    chunkMaskedFreecam++;
                                    modified = true;
                                }
                            }
                            continue;
                        }

                        byte flags = stateCache.getFlags(stateId);
                        boolean occluder = (flags & BlockStateCache.FLAG_OCCLUDER) != 0;
                        if (occluder) {
                            index.setOccluder(lx, worldY, lz, true);
                        }

                        if (skybaseLayer) {
                            section.set(lx, ly, lz, airId);
                            modified = true;
                            continue;
                        }

                        if ((flags & BlockStateCache.FLAG_LAVA) != 0) {
                            index.setLava(worldX, worldY, worldZ, stateId, true);
                            if (hideLava && worldY < hideLevel && !state.isEyesInLava()) {
                                if (fillCaveAir || isSealedInSection(section, lx, ly, lz, stateCache)) {
                                    if (fillCaveAir) {
                                        index.putFreecamMasked(worldX, worldY, worldZ, stateId, envFill);
                                    }
                                    section.set(lx, ly, lz, envFill);
                                    modified = true;
                                }
                            }
                            continue;
                        }

                        if ((flags & BlockStateCache.FLAG_PROTECTED) != 0) {
                            RevealCategory cat = stateCache.getCategory(stateId);
                            // Keep decorative structure blocks (e.g. copper/tuff/amethyst) visible above hide-level
                            // so surface builds are never altered!
                            if (cat == RevealCategory.STRUCTURES && worldY >= hideLevel) {
                                continue;
                            }
                            boolean sticky = (flags & BlockStateCache.FLAG_STICKY) != 0;
                            boolean ore = (flags & BlockStateCache.FLAG_ORE) != 0;
                            int disguise = config.isFakeMatchNeighbors()
                                    ? findNeighborDisguise(section, lx, ly, lz, envFill)
                                    : envFill;
                            index.putProtected(worldX, worldY, worldZ, stateId, sticky, ore, disguise);

                            if (!hideXray) continue;

                            if (cat != null && state.isCategoryRevealed(cat)) {
                                continue;
                            }

                            section.set(lx, ly, lz, disguise);
                            chunkMaskedXray++;
                            modified = true;
                        } else if (belowHideLevel && !occluder) {
                            // Keep non-occluders (e.g. torches, rails, stairs) hidden below hide-level
                            // unless inside the tight body safety box; CaveVisibilitySolver reopens reachable ones.
                            if (!isInsideBodySafetyBox(worldX, worldY, worldZ, state)) {
                                index.putFreecamMasked(worldX, worldY, worldZ, stateId, envFill);
                                section.set(lx, ly, lz, envFill);
                                chunkMaskedFreecam++;
                                modified = true;
                            }
                        }
                    }
                }
            }
        }

        long epoch = index.bumpEpoch();
        state.markChunkSent(chunkX, chunkZ, epoch);

        // Strip embedded TileEntities (chests, shulkers, spawners, barrels, furnaces) for masked blocks
        // so ChestESP/SpawnerESP mods cannot read them out of the CHUNK_DATA NBT payload!
        if (hideXray && column.getTileEntities() != null && column.getTileEntities().length > 0) {
            TileEntity[] original = column.getTileEntities();
            java.util.List<TileEntity> kept = new java.util.ArrayList<TileEntity>(original.length);
            boolean stripped = false;
            for (TileEntity te : original) {
                if (te == null) continue;
                // TileEntity X/Z can be chunk-local (0..15) or world coordinates depending on PE version.
                // (worldBase + (coord & 15)) resolves identically to the exact world coordinate in both cases!
                int teWorldX = worldBaseX + (te.getX() & 15);
                int teWorldZ = worldBaseZ + (te.getZ() & 15);
                long packed = dev.blindspot.core.model.BlockPos.pack(teWorldX, te.getY(), teWorldZ);
                if (index.isProtected(packed) && !state.isRevealed(packed)) {
                    stripped = true;
                    continue;
                }
                kept.add(te);
            }
            if (stripped) {
                // Keep column tile entities consistent via array copy when PacketEvents exposes mutable array
                if (kept.size() < original.length) {
                    TileEntity[] filtered = kept.toArray(new TileEntity[0]);
                    try {
                        java.lang.reflect.Field f = Column.class.getDeclaredField("tileEntities");
                        f.setAccessible(true);
                        f.set(column, filtered);
                        totalTileEntitiesStripped.addAndGet(original.length - kept.size());
                        modified = true;
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        if (modified) {
            totalChunksMasked.incrementAndGet();
            totalBlocksMasked.addAndGet(chunkMaskedXray);
            totalFreecamMasked.addAndGet(chunkMaskedFreecam);
        } else {
            totalChunksUnmodified.incrementAndGet();
        }
        return modified;
    }

    private int resolveDefaultFill(World.Environment env, BlindspotConfig config) {
        if (env == World.Environment.NETHER) {
            return stateCache.getNetherrackStateId();
        }
        if (env == World.Environment.THE_END) {
            return stateCache.getEndStoneStateId();
        }
        return stateCache.getStoneStateId();
    }

    private int findNeighborDisguise(BaseChunk section, int lx, int ly, int lz, int fallback) {
        int[][] offsets = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int[] off : offsets) {
            int nx = lx + off[0];
            int ny = ly + off[1];
            int nz = lz + off[2];
            if (nx < 0 || nx >= 16 || ny < 0 || ny >= 16 || nz < 0 || nz >= 16) continue;
            int nState = section.getBlockId(nx, ny, nz);
            if (stateCache.isNaturalRock(nState)) {
                return nState;
            }
        }
        return fallback;
    }

    private static double chunkDistanceSq(int chunkX, int chunkZ, double px, double pz) {
        double cx = (chunkX << 4) + 8.0;
        double cz = (chunkZ << 4) + 8.0;
        double dx = cx - px;
        double dz = cz - pz;
        return dx * dx + dz * dz;
    }

    private static boolean isSealedInSection(BaseChunk section, int lx, int ly, int lz, BlockStateCache cache) {
        if (lx <= 0 || lx >= 15 || ly <= 0 || ly >= 15 || lz <= 0 || lz >= 15) {
            return false;
        }
        return (cache.getFlags(section.getBlockId(lx + 1, ly, lz)) & BlockStateCache.FLAG_OCCLUDER) != 0
                && (cache.getFlags(section.getBlockId(lx - 1, ly, lz)) & BlockStateCache.FLAG_OCCLUDER) != 0
                && (cache.getFlags(section.getBlockId(lx, ly + 1, lz)) & BlockStateCache.FLAG_OCCLUDER) != 0
                && (cache.getFlags(section.getBlockId(lx, ly - 1, lz)) & BlockStateCache.FLAG_OCCLUDER) != 0
                && (cache.getFlags(section.getBlockId(lx, ly, lz + 1)) & BlockStateCache.FLAG_OCCLUDER) != 0
                && (cache.getFlags(section.getBlockId(lx, ly, lz - 1)) & BlockStateCache.FLAG_OCCLUDER) != 0;
    }

    private static boolean isInsideBodySafetyBox(int worldX, int worldY, int worldZ, PlayerState state) {
        return Math.abs((worldX + 0.5) - state.getX()) <= 1.0
                && Math.abs((worldZ + 0.5) - state.getZ()) <= 1.0
                && worldY >= ((int) Math.floor(state.getY())) - 1
                && worldY <= ((int) Math.floor(state.getEyeY())) + 1;
    }

    private static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }
}
