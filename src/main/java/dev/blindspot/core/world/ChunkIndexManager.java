package dev.blindspot.core.world;

import dev.blindspot.core.model.BlockPos;
import dev.blindspot.core.model.ChunkKey;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages thread-safe {@link ChunkIndex} instances across all loaded worlds.
 * Worker threads read snapshots from here instead of ever touching Bukkit chunks.
 */
public final class ChunkIndexManager {
    private final ConcurrentHashMap<ChunkKey, ChunkIndex> indexes = new ConcurrentHashMap<ChunkKey, ChunkIndex>();

    public ChunkIndex getOrCreate(UUID worldId, int chunkX, int chunkZ, int minY, int maxY) {
        ChunkKey key = new ChunkKey(worldId, chunkX, chunkZ);
        ChunkIndex existing = indexes.get(key);
        if (existing != null) return existing;
        ChunkIndex created = new ChunkIndex(chunkX, chunkZ, minY, maxY);
        ChunkIndex race = indexes.putIfAbsent(key, created);
        return race != null ? race : created;
    }

    public ChunkIndex get(UUID worldId, int chunkX, int chunkZ) {
        if (worldId == null) return null;
        return indexes.get(new ChunkKey(worldId, chunkX, chunkZ));
    }

    public void remove(UUID worldId, int chunkX, int chunkZ) {
        if (worldId == null) return;
        indexes.remove(new ChunkKey(worldId, chunkX, chunkZ));
    }

    public void markDirty(UUID worldId, int chunkX, int chunkZ) {
        ChunkIndex idx = get(worldId, chunkX, chunkZ);
        if (idx != null) {
            idx.setDirty(true);
            idx.bumpEpoch();
        }
    }

    /**
     * Thread-safe occluder lookup used by {@link dev.blindspot.core.raycast.VoxelRaycaster}.
     * Unloaded chunks fail open (return false) so players never get stuck staring at walls.
     */
    public boolean isOccluder(UUID worldId, int blockX, int blockY, int blockZ) {
        ChunkIndex idx = get(worldId, blockX >> 4, blockZ >> 4);
        if (idx == null) return false;
        return idx.isOccluder(blockX & 15, blockY, blockZ & 15);
    }

    public boolean isProtected(UUID worldId, int blockX, int blockY, int blockZ) {
        ChunkIndex idx = get(worldId, blockX >> 4, blockZ >> 4);
        if (idx == null) return false;
        return idx.isProtected(BlockPos.pack(blockX, blockY, blockZ));
    }

    public Integer getProtectedState(UUID worldId, int blockX, int blockY, int blockZ) {
        ChunkIndex idx = get(worldId, blockX >> 4, blockZ >> 4);
        if (idx == null) return null;
        return idx.getProtectedState(BlockPos.pack(blockX, blockY, blockZ));
    }

    public int getIndexedChunkCount() {
        return indexes.size();
    }

    public int getTotalProtectedBlocks() {
        int total = 0;
        for (ChunkIndex idx : indexes.values()) {
            total += idx.getProtectedCount();
        }
        return total;
    }

    public void clear() {
        indexes.clear();
    }
}
