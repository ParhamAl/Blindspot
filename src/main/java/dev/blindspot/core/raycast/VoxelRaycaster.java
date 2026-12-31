package dev.blindspot.core.raycast;

/**
 * Fast 3D Amanatides & Woo DDA voxel raycaster for line-of-sight checks.
 * Completely independent of Bukkit so it runs cleanly on worker threads and unit tests.
 */
public final class VoxelRaycaster {

    @FunctionalInterface
    public interface OccluderLookup {
        boolean isOpaque(int x, int y, int z);
    }

    private VoxelRaycaster() {
    }

    /**
     * Returns true if there is an unobstructed line of sight between (x0,y0,z0) and (x1,y1,z1).
     * Both endpoint voxels are skipped so a target ore/container block itself is not treated as blocking.
     */
    public static boolean hasLineOfSight(double x0, double y0, double z0,
                                         double x1, double y1, double z1,
                                         OccluderLookup lookup,
                                         int maxSteps) {
        int startX = floor(x0);
        int startY = floor(y0);
        int startZ = floor(z0);
        int endX = floor(x1);
        int endY = floor(y1);
        int endZ = floor(z1);

        if (startX == endX && startY == endY && startZ == endZ) {
            return true;
        }

        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;

        int stepX = dx > 0 ? 1 : (dx < 0 ? -1 : 0);
        int stepY = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        int stepZ = dz > 0 ? 1 : (dz < 0 ? -1 : 0);

        double tMaxX = intBound(x0, dx);
        double tMaxY = intBound(y0, dy);
        double tMaxZ = intBound(z0, dz);

        double tDeltaX = stepX == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dx);
        double tDeltaY = stepY == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dy);
        double tDeltaZ = stepZ == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dz);

        int x = startX;
        int y = startY;
        int z = startZ;

        for (int i = 0; i < maxSteps; i++) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    x += stepX;
                    tMaxX += tDeltaX;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    y += stepY;
                    tMaxY += tDeltaY;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }

            if (x == endX && y == endY && z == endZ) {
                return true;
            }
            if (lookup.isOpaque(x, y, z)) {
                return false;
            }
        }
        // Fail safe: if maxSteps reached without reaching target, treat as occluded.
        return false;
    }

    /**
     * Checks if a target block is visible from origin by testing its center and 6 face offsets.
     */
    public static boolean isBlockVisible(double eyeX, double eyeY, double eyeZ,
                                         int bx, int by, int bz,
                                         OccluderLookup lookup,
                                         int maxSteps) {
        double cx = bx + 0.5;
        double cy = by + 0.5;
        double cz = bz + 0.5;
        if (hasLineOfSight(eyeX, eyeY, eyeZ, cx, cy, cz, lookup, maxSteps)) {
            return true;
        }
        // Only check face midpoints facing toward the eye for speed
        if (eyeX < bx && hasLineOfSight(eyeX, eyeY, eyeZ, bx + 0.02, cy, cz, lookup, maxSteps)) return true;
        if (eyeX > bx + 1 && hasLineOfSight(eyeX, eyeY, eyeZ, bx + 0.98, cy, cz, lookup, maxSteps)) return true;
        if (eyeY < by && hasLineOfSight(eyeX, eyeY, eyeZ, cx, by + 0.02, cz, lookup, maxSteps)) return true;
        if (eyeY > by + 1 && hasLineOfSight(eyeX, eyeY, eyeZ, cx, by + 0.98, cz, lookup, maxSteps)) return true;
        if (eyeZ < bz && hasLineOfSight(eyeX, eyeY, eyeZ, cx, cy, bz + 0.02, lookup, maxSteps)) return true;
        if (eyeZ > bz + 1 && hasLineOfSight(eyeX, eyeY, eyeZ, cx, cy, bz + 0.98, lookup, maxSteps)) return true;
        return false;
    }

    /**
     * Checks if a block has at least one non-opaque neighbor (exposed face).
     */
    public static boolean hasExposedFace(int bx, int by, int bz, OccluderLookup lookup) {
        return !lookup.isOpaque(bx + 1, by, bz)
                || !lookup.isOpaque(bx - 1, by, bz)
                || !lookup.isOpaque(bx, by + 1, bz)
                || !lookup.isOpaque(bx, by - 1, bz)
                || !lookup.isOpaque(bx, by, bz + 1)
                || !lookup.isOpaque(bx, by, bz - 1);
    }

    private static double intBound(double s, double ds) {
        if (ds == 0.0) return Double.MAX_VALUE;
        if (ds > 0.0) {
            double ceil = Math.ceil(s);
            return (ceil == s ? 1.0 : ceil - s) / ds;
        } else {
            double floor = Math.floor(s);
            return (floor == s ? 1.0 : s - floor) / -ds;
        }
    }

    private static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }
}
