package dev.blindspot.protection.freecam;

import dev.blindspot.core.raycast.VoxelRaycaster;

import java.util.Arrays;

/**
 * Wall-aware, zero-allocation 3D BFS + Line-Of-Sight cave visibility solver.
 *
 * Replaces the naive fixed-radius blind sphere so that:
 *   - Honest players walking or sprinting inside open caves see far ahead (up to viewRadius)
 *     without hitting fake stone walls 14 blocks in front of them.
 *   - Sealed rooms, bases, and caves behind even a 1-block solid wall or diagonal wall corner
 *     are NEVER leaked — BFS only expands through loaded, non-occluding voxels.
 *   - Surface players only expand through a tight surface collar around the entrance,
 *     preventing open-sky flooding while seamlessly revealing cave mouths and ravines.
 *
 * Thread-safe via per-thread reusable scratch buffers (zero GC per scan).
 */
public final class CaveVisibilitySolver {

    private static final int MAX_SUPPORTED_RADIUS = 48;
    private static final int MAX_SUPPORTED_VISITED = 131072;
    private static final int[][] DIRS_6 = {
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };

    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    public interface VoxelLookup {
        boolean isLoaded(int x, int y, int z);

        boolean isOccluder(int x, int y, int z);
    }

    @FunctionalInterface
    public interface VoxelVisitor {
        boolean accept(int x, int y, int z);
    }

    private CaveVisibilitySolver() {
    }

    /**
     * Traverses cave voxels reachable from the player's server-side body through loaded,
     * non-occluding space and invokes {@code visitor} for each visible voxel strictly below {@code hideLevel}.
     *
     * @return total number of voxels visited in the BFS
     */
    public static int findVisibleCaveVoxels(
            double eyeX, double eyeY, double eyeZ,
            double feetY,
            float yaw, float pitch,
            double aheadX, double aheadY, double aheadZ,
            int hideLevel,
            int nearRadius,
            int viewRadius,
            int bendAllowance,
            int maxVisited,
            boolean includeBodyAndFeet,
            VoxelLookup lookup,
            VoxelVisitor visitor) {

        int maxR = Math.max(4, Math.min(MAX_SUPPORTED_RADIUS, viewRadius));
        int nearR = Math.max(2, Math.min(maxR, nearRadius));
        int bend = Math.max(0, Math.min(4, bendAllowance));
        int cap = Math.max(256, Math.min(MAX_SUPPORTED_VISITED, maxVisited));

        int dim = 2 * maxR + 1;
        int dimSq = dim * dim;
        int totalCells = dim * dimSq;
        int wordsNeeded = (totalCells + 63) >>> 6;

        Scratch scratch = SCRATCH.get();
        scratch.ensureCapacity(wordsNeeded, cap + 16);
        long[] visited = scratch.visited;
        int[] queue = scratch.queue;
        Arrays.fill(visited, 0, wordsNeeded, 0L);

        int ox = floor(eyeX);
        int oy = floor(eyeY);
        int oz = floor(eyeZ);
        int baseX = ox - maxR;
        int baseY = oy - maxR;
        int baseZ = oz - maxR;

        double yr = Math.toRadians(yaw);
        double pr = Math.toRadians(pitch);
        double cosPitch = Math.cos(pr);
        double lookX = -Math.sin(yr) * cosPitch;
        double lookY = -Math.sin(pr);
        double lookZ = Math.cos(yr) * cosPitch;

        double maxRSq = (double) maxR * maxR;
        double nearRSq = (double) nearR * nearR;
        double aheadLosSq = (double) (nearR + 8) * (nearR + 8);
        boolean hasAhead = aheadX != eyeX || aheadY != eyeY || aheadZ != eyeZ;

        VoxelRaycaster.OccluderLookup rayLookup = (bx, by, bz) ->
                !lookup.isLoaded(bx, by, bz) || lookup.isOccluder(bx, by, bz);

        int head = 0;
        int tail = 0;
        int visitedCount = 0;

        // Seed eye voxel
        int r = enqueueIfValid(ox, oy, oz, 0, baseX, baseY, baseZ, dim, dimSq,
                visited, queue, tail, cap, lookup);
        if (r > tail) {
            tail = r;
            visitedCount++;
        }

        // Seed body center & feet for swimming/crawling/gliding players
        if (includeBodyAndFeet) {
            int fy = floor(feetY);
            int by = floor((feetY + eyeY) * 0.5);
            if (by != oy && visitedCount < cap) {
                r = enqueueIfValid(ox, by, oz, 0, baseX, baseY, baseZ, dim, dimSq,
                        visited, queue, tail, cap, lookup);
                if (r > tail) {
                    tail = r;
                    visitedCount++;
                }
            }
            if (fy != oy && fy != by && visitedCount < cap) {
                r = enqueueIfValid(ox, fy, oz, 0, baseX, baseY, baseZ, dim, dimSq,
                        visited, queue, tail, cap, lookup);
                if (r > tail) {
                    tail = r;
                    visitedCount++;
                }
            }
        }

        // Seed velocity lookahead voxel if reachable by direct LOS
        if (hasAhead && visitedCount < cap) {
            int ax = floor(aheadX);
            int ay = floor(aheadY);
            int az = floor(aheadZ);
            if ((ax != ox || ay != oy || az != oz)
                    && distSq(ax + 0.5, ay + 0.5, az + 0.5, eyeX, eyeY, eyeZ) <= maxRSq
                    && lookup.isLoaded(ax, ay, az)
                    && !lookup.isOccluder(ax, ay, az)
                    && VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, aheadX, aheadY, aheadZ, rayLookup, 16)) {
                r = enqueueIfValid(ax, ay, az, 0, baseX, baseY, baseZ, dim, dimSq,
                        visited, queue, tail, cap, lookup);
                if (r > tail) {
                    tail = r;
                    visitedCount++;
                }
            }
        }

        int raySteps = maxR + 8;

        while (head < tail) {
            int packed = queue[head++];
            int lx = packed & 0x7F;
            int lz = (packed >>> 7) & 0x7F;
            int ly = (packed >>> 14) & 0x7F;
            int depth = (packed >>> 21) & 0x07;

            int x = baseX + lx;
            int y = baseY + ly;
            int z = baseZ + lz;

            if (y < hideLevel) {
                if (!visitor.accept(x, y, z)) {
                    break;
                }
            }

            if (visitedCount >= cap) {
                continue;
            }

            for (int[] d : DIRS_6) {
                int nx = x + d[0];
                int ny = y + d[1];
                int nz = z + d[2];

                int nlx = nx - baseX;
                int nly = ny - baseY;
                int nlz = nz - baseZ;
                if (nlx < 0 || nlx >= dim || nly < 0 || nly >= dim || nlz < 0 || nlz >= dim) {
                    continue;
                }

                int bitIdx = (nly * dim + nlz) * dim + nlx;
                int wordIdx = bitIdx >>> 6;
                long bitMask = 1L << (bitIdx & 63);
                if ((visited[wordIdx] & bitMask) != 0L) {
                    continue;
                }

                if (!lookup.isLoaded(nx, ny, nz) || lookup.isOccluder(nx, ny, nz)) {
                    continue;
                }

                double dx = (nx + 0.5) - eyeX;
                double dy = (ny + 0.5) - eyeY;
                double dz = (nz + 0.5) - eyeZ;
                double d2 = dx * dx + dy * dy + dz * dz;
                if (d2 > maxRSq) {
                    continue;
                }

                int nextDepth;
                if (ny >= hideLevel) {
                    // Tight surface collar so players seamlessly see into cave mouths/ravines
                    // without flooding open sky air.
                    if (d2 > nearRSq || ny > eyeY + 4.0) {
                        continue;
                    }
                    nextDepth = 0;
                } else if (d2 <= nearRSq) {
                    // Full 360-degree connected-air near-corner buffer (strictly blocked by walls).
                    nextDepth = 0;
                } else {
                    // Wide forward hemisphere for distant open caverns
                    double dist = Math.sqrt(d2);
                    double dot = (dx * lookX + dy * lookY + dz * lookZ) / dist;
                    if (dot < -0.35) {
                        continue;
                    }

                    boolean los = VoxelRaycaster.hasLineOfSight(
                            eyeX, eyeY, eyeZ, nx + 0.5, ny + 0.5, nz + 0.5, rayLookup, raySteps);
                    if (!los && hasAhead && d2 <= aheadLosSq) {
                        los = VoxelRaycaster.hasLineOfSight(
                                aheadX, aheadY, aheadZ, nx + 0.5, ny + 0.5, nz + 0.5, rayLookup, raySteps);
                    }

                    if (los) {
                        nextDepth = 0;
                    } else if (depth < bend) {
                        nextDepth = depth + 1;
                    } else {
                        continue;
                    }
                }

                visited[wordIdx] |= bitMask;
                queue[tail++] = (nextDepth << 21) | (nly << 14) | (nlz << 7) | nlx;
                visitedCount++;
                if (visitedCount >= cap) {
                    break;
                }
            }
        }

        return visitedCount;
    }

    private static int enqueueIfValid(int x, int y, int z, int depth,
                                      int baseX, int baseY, int baseZ,
                                      int dim, int dimSq,
                                      long[] visited, int[] queue, int tail, int cap,
                                      VoxelLookup lookup) {
        if (tail >= cap) return tail;
        int lx = x - baseX;
        int ly = y - baseY;
        int lz = z - baseZ;
        if (lx < 0 || lx >= dim || ly < 0 || ly >= dim || lz < 0 || lz >= dim) {
            return tail;
        }
        int bitIdx = ly * dimSq + lz * dim + lx;
        int wordIdx = bitIdx >>> 6;
        long bitMask = 1L << (bitIdx & 63);
        if ((visited[wordIdx] & bitMask) != 0L) {
            return tail;
        }
        if (!lookup.isLoaded(x, y, z) || lookup.isOccluder(x, y, z)) {
            return tail;
        }
        visited[wordIdx] |= bitMask;
        queue[tail] = (depth << 21) | (ly << 14) | (lz << 7) | lx;
        return tail + 1;
    }

    private static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    private static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    private static final class Scratch {
        long[] visited = new long[0];
        int[] queue = new int[0];

        void ensureCapacity(int words, int queueSize) {
            if (visited.length < words) {
                visited = new long[words];
            }
            if (queue.length < queueSize) {
                queue = new int[queueSize];
            }
        }
    }
}
