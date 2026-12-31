package dev.blindspot.core.model;

/**
 * Immutable compact block coordinate.
 */
public final class BlockPos {
    private final int x;
    private final int y;
    private final int z;

    public BlockPos(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public int getChunkX() {
        return x >> 4;
    }

    public int getChunkZ() {
        return z >> 4;
    }

    public long packRelative() {
        return pack(x, y, z);
    }

    /**
     * Packs an absolute world block coordinate into a 64-bit long
     * (26 bits X, 26 bits Z, 12 bits Y supporting -2048..2047).
     */
    public static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38)
                | ((long) (z & 0x3FFFFFF) << 12)
                | (long) (y & 0xFFF);
    }

    public static int unpackX(long packed) {
        int val = (int) (packed >>> 38);
        return (val << 6) >> 6;
    }

    public static int unpackZ(long packed) {
        int val = (int) ((packed >>> 12) & 0x3FFFFFFL);
        return (val << 6) >> 6;
    }

    public static int unpackY(long packed) {
        int val = (int) (packed & 0xFFFL);
        return (val << 20) >> 20;
    }

    public double distanceSquared(double ox, double oy, double oz) {
        double dx = (x + 0.5) - ox;
        double dy = (y + 0.5) - oy;
        double dz = (z + 0.5) - oz;
        return dx * dx + dy * dy + dz * dz;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BlockPos)) return false;
        BlockPos other = (BlockPos) o;
        return x == other.x && y == other.y && z == other.z;
    }

    @Override
    public int hashCode() {
        int h = x;
        h = 31 * h + y;
        h = 31 * h + z;
        return h;
    }

    @Override
    public String toString() {
        return x + "," + y + "," + z;
    }
}
