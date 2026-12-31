package dev.blindspot.core.world;

import dev.blindspot.core.model.BlockPos;

import java.util.BitSet;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Compact, thread-safe snapshot of a single loaded chunk.
 * Stores:
 *   - opaque full-cube occluders in a compact BitSet (no trapdoors/slabs/glass/water!)
 *   - protected block positions mapped to their real global state ID
 *   - sticky block positions (storage/spawners/workstations)
 *   - lava positions
 *   - generation epoch to drop stale async reveal packets and prevent ghost blocks
 */
public final class ChunkIndex {
    private final int chunkX;
    private final int chunkZ;
    private final int minY;
    private final int height;
    private final AtomicLong epoch = new AtomicLong(1L);

    // Synchronized compact bitset for fast O(1) occlusion checks off-thread.
    private final BitSet occluders;
    private final ConcurrentHashMap<Long, Integer> protectedBlocks = new ConcurrentHashMap<Long, Integer>();
    private final Set<Long> stickyBlocks = ConcurrentHashMap.newKeySet();
    private final Set<Long> oreBlocks = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<Long, Integer> lavaBlocks = new ConcurrentHashMap<Long, Integer>();
    private final ConcurrentHashMap<Long, Integer> freecamMaskedBlocks = new ConcurrentHashMap<Long, Integer>();
    private final ConcurrentHashMap<Long, Integer> disguiseOverrides = new ConcurrentHashMap<Long, Integer>();

    private volatile boolean dirty = false;

    public ChunkIndex(int chunkX, int chunkZ, int minY, int maxY) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.minY = minY;
        this.height = Math.max(16, maxY - minY);
        this.occluders = new BitSet(16 * 16 * this.height);
    }

    public int getChunkX() {
        return chunkX;
    }

    public int getChunkZ() {
        return chunkZ;
    }

    public int getMinY() {
        return minY;
    }

    public int getMaxY() {
        return minY + height;
    }

    public long getEpoch() {
        return epoch.get();
    }

    public long bumpEpoch() {
        return epoch.incrementAndGet();
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public void setOccluder(int localX, int worldY, int localZ, boolean solid) {
        int idx = toIndex(localX, worldY, localZ);
        if (idx < 0) return;
        synchronized (occluders) {
            occluders.set(idx, solid);
        }
    }

    public boolean isOccluder(int localX, int worldY, int localZ) {
        int idx = toIndex(localX, worldY, localZ);
        if (idx < 0) return false;
        synchronized (occluders) {
            return occluders.get(idx);
        }
    }

    public void putProtected(int worldX, int worldY, int worldZ, int stateId,
                             boolean sticky, boolean ore, int disguiseStateId) {
        long packed = BlockPos.pack(worldX, worldY, worldZ);
        protectedBlocks.put(packed, stateId);
        if (sticky) {
            stickyBlocks.add(packed);
        } else {
            stickyBlocks.remove(packed);
        }
        if (ore) {
            oreBlocks.add(packed);
        } else {
            oreBlocks.remove(packed);
        }
        if (disguiseStateId >= 0) {
            disguiseOverrides.put(packed, disguiseStateId);
        }
    }

    public void removeProtected(int worldX, int worldY, int worldZ) {
        long packed = BlockPos.pack(worldX, worldY, worldZ);
        protectedBlocks.remove(packed);
        stickyBlocks.remove(packed);
        oreBlocks.remove(packed);
        disguiseOverrides.remove(packed);
    }

    public Integer getProtectedState(long packedPos) {
        return protectedBlocks.get(packedPos);
    }

    public boolean isProtected(long packedPos) {
        return protectedBlocks.containsKey(packedPos);
    }

    public boolean isSticky(long packedPos) {
        return stickyBlocks.contains(packedPos);
    }

    public boolean isOre(long packedPos) {
        return oreBlocks.contains(packedPos);
    }

    public Integer getDisguiseState(long packedPos) {
        return disguiseOverrides.get(packedPos);
    }

    public void setLava(int worldX, int worldY, int worldZ, int stateId, boolean lava) {
        long packed = BlockPos.pack(worldX, worldY, worldZ);
        if (lava) {
            lavaBlocks.put(packed, stateId);
        } else {
            lavaBlocks.remove(packed);
        }
    }

    public boolean isLava(long packedPos) {
        return lavaBlocks.containsKey(packedPos);
    }

    public Integer getLavaState(long packedPos) {
        return lavaBlocks.get(packedPos);
    }

    public void putFreecamMasked(int worldX, int worldY, int worldZ, int realStateId, int disguiseStateId) {
        long packed = BlockPos.pack(worldX, worldY, worldZ);
        freecamMaskedBlocks.put(packed, realStateId);
        if (disguiseStateId >= 0) {
            disguiseOverrides.put(packed, disguiseStateId);
        }
    }

    public Integer getFreecamRealState(long packedPos) {
        return freecamMaskedBlocks.get(packedPos);
    }

    public Map<Long, Integer> getFreecamMaskedBlocks() {
        return Collections.unmodifiableMap(freecamMaskedBlocks);
    }

    public Map<Long, Integer> getProtectedBlocks() {
        return Collections.unmodifiableMap(protectedBlocks);
    }

    public int getProtectedCount() {
        return protectedBlocks.size();
    }

    public Map<Long, Integer> getLavaBlocks() {
        return Collections.unmodifiableMap(lavaBlocks);
    }

    public void clearDynamicData() {
        synchronized (occluders) {
            occluders.clear();
        }
        protectedBlocks.clear();
        stickyBlocks.clear();
        oreBlocks.clear();
        lavaBlocks.clear();
        freecamMaskedBlocks.clear();
        disguiseOverrides.clear();
        dirty = false;
    }

    private int toIndex(int localX, int worldY, int localZ) {
        int ly = worldY - minY;
        if (localX < 0 || localX >= 16 || localZ < 0 || localZ >= 16 || ly < 0 || ly >= height) {
            return -1;
        }
        return (ly << 8) | (localZ << 4) | localX;
    }
}
