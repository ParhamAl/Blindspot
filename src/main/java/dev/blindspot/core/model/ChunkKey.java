package dev.blindspot.core.model;

import java.util.UUID;

/**
 * Compact chunk identifier for cross-world concurrent maps.
 */
public final class ChunkKey {
    private final UUID worldId;
    private final int x;
    private final int z;
    private final int hash;

    public ChunkKey(UUID worldId, int x, int z) {
        this.worldId = worldId;
        this.x = x;
        this.z = z;
        int h = worldId.hashCode();
        h = 31 * h + x;
        h = 31 * h + z;
        this.hash = h;
    }

    public static long packXZ(int chunkX, int chunkZ) {
        return (((long) chunkX) << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    public static int unpackX(long packed) {
        return (int) (packed >> 32);
    }

    public static int unpackZ(long packed) {
        return (int) packed;
    }

    public UUID getWorldId() {
        return worldId;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }

    public long packXZ() {
        return packXZ(x, z);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChunkKey)) return false;
        ChunkKey other = (ChunkKey) o;
        return x == other.x && z == other.z && worldId.equals(other.worldId);
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public String toString() {
        return worldId + "[" + x + "," + z + "]";
    }
}
