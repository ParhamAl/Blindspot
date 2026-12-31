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
    private static final int MAX_CAVERN_RADIUS = 80;
    private static final int MAX_SUPPORTED_VISITED = 131072;
    private static final int[][] DIRS_6 = {
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };

    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);
    private static final ThreadLocal<SparseCavernScratch> CAVERN_SCRATCH =
            ThreadLocal.withInitial(SparseCavernScratch::new);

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

    /**
     * Pure 6-connected air flood-fill for CONNECTED_CAVERN mode:
     *   - Zero directional (yaw/pitch) cutoff and zero LOS/stalagmite cutoff so entire open caves
     *     load smoothly in all directions without receding fake deepslate walls.
     *   - Strictly blocked by any 1-block solid wall or diagonal corner — disconnected caves,
     *     bases, Trial Chambers, dungeons, and mineshafts stay 100% solid rock to Freecam!
     *   - When the player is underground (eyeY < hideLevel), expansion stops at hideLevel so
     *     Freecam can NEVER escape up a 1x2 shaft across the surface sky into another cave.
     *
     * Uses lazy sparse per-section bitsets so even 64-80 block radii allocate almost zero memory.
     */
    public static int findConnectedCavernVoxels(
            double eyeX, double eyeY, double eyeZ,
            double feetY,
            double aheadX, double aheadY, double aheadZ,
            int hideLevel,
            int nearRadius,
            int viewRadius,
            int maxVisited,
            boolean includeBodyAndFeet,
            VoxelLookup lookup,
            VoxelVisitor visitor) {

        int maxR = Math.max(8, Math.min(MAX_CAVERN_RADIUS, viewRadius));
        int nearR = Math.max(4, Math.min(maxR, nearRadius));
        int cap = Math.max(512, Math.min(200000, maxVisited));

        int ox = floor(eyeX);
        int oy = floor(eyeY);
        int oz = floor(eyeZ);
        int osx = ox >> 4;
        int osy = oy >> 4;
        int ozSec = oz >> 4;
        int secSpan = (maxR >> 4) + 2;
        int secDim = secSpan * 2 + 1;
        int totalSections = secDim * secDim * secDim;

        SparseCavernScratch scratch = CAVERN_SCRATCH.get();
        int stamp = scratch.reset(totalSections, cap + 16);

        double maxRSq = (double) maxR * maxR;
        double nearRSq = (double) nearR * nearR;
        boolean startedUnderground = eyeY < hideLevel;

        int head = 0;
        int tail = 0;
        int visitedCount = 0;

        tail = enqueueSparse(ox, oy, oz, osx, osy, ozSec, secSpan, secDim, scratch, stamp, tail, cap, lookup);
        if (tail > 0) visitedCount = tail;

        if (includeBodyAndFeet) {
            int fy = floor(feetY);
            int by = floor((feetY + eyeY) * 0.5);
            if (by != oy && visitedCount < cap) {
                int nt = enqueueSparse(ox, by, oz, osx, osy, ozSec, secSpan, secDim, scratch, stamp, tail, cap, lookup);
                if (nt > tail) {
                    tail = nt;
                    visitedCount++;
                }
            }
            if (fy != oy && fy != by && visitedCount < cap) {
                int nt = enqueueSparse(ox, fy, oz, osx, osy, ozSec, secSpan, secDim, scratch, stamp, tail, cap, lookup);
                if (nt > tail) {
                    tail = nt;
                    visitedCount++;
                }
            }
        }

        if ((aheadX != eyeX || aheadY != eyeY || aheadZ != eyeZ) && visitedCount < cap) {
            int ax = floor(aheadX);
            int ay = floor(aheadY);
            int az = floor(aheadZ);
            if ((ax != ox || ay != oy || az != oz)
                    && distSq(ax + 0.5, ay + 0.5, az + 0.5, eyeX, eyeY, eyeZ) <= maxRSq) {
                VoxelRaycaster.OccluderLookup rayLookup = (bx, by, bz) ->
                        !lookup.isLoaded(bx, by, bz) || lookup.isOccluder(bx, by, bz);
                if (lookup.isLoaded(ax, ay, az) && !lookup.isOccluder(ax, ay, az)
                        && VoxelRaycaster.hasLineOfSight(eyeX, eyeY, eyeZ, aheadX, aheadY, aheadZ, rayLookup, 16)) {
                    int nt = enqueueSparse(ax, ay, az, osx, osy, ozSec, secSpan, secDim, scratch, stamp, tail, cap, lookup);
                    if (nt > tail) {
                        tail = nt;
                        visitedCount++;
                    }
                }
            }
        }

        int[] qx = scratch.qx;
        int[] qy = scratch.qy;
        int[] qz = scratch.qz;

        while (head < tail) {
            int x = qx[head];
            int y = qy[head];
            int z = qz[head];
            head++;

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

                // Anti-escape rule: when underground, never climb above hideLevel to hop across
                // the surface sky into another cave entrance!
                if (ny >= hideLevel) {
                    if (startedUnderground) continue;
                    double d2s = distSq(nx + 0.5, ny + 0.5, nz + 0.5, eyeX, eyeY, eyeZ);
                    if (d2s > nearRSq || ny > eyeY + 4.0) continue;
                } else {
                    if (distSq(nx + 0.5, ny + 0.5, nz + 0.5, eyeX, eyeY, eyeZ) > maxRSq) {
                        continue;
                    }
                }

                int rsx = (nx >> 4) - osx + secSpan;
                int rsy = (ny >> 4) - osy + secSpan;
                int rsz = (nz >> 4) - ozSec + secSpan;
                if (rsx < 0 || rsx >= secDim || rsy < 0 || rsy >= secDim || rsz < 0 || rsz >= secDim) {
                    continue;
                }
                int secSlot = (rsy * secDim + rsz) * secDim + rsx;
                long[] bits = scratch.sectionBits[secSlot];
                if (bits == null) {
                    bits = new long[64];
                    scratch.sectionBits[secSlot] = bits;
                    scratch.sectionMark[secSlot] = stamp;
                } else if (scratch.sectionMark[secSlot] != stamp) {
                    Arrays.fill(bits, 0L);
                    scratch.sectionMark[secSlot] = stamp;
                }
                int bitIdx = ((ny & 15) << 8) | ((nz & 15) << 4) | (nx & 15);
                int wordIdx = bitIdx >>> 6;
                long bitMask = 1L << (bitIdx & 63);
                if ((bits[wordIdx] & bitMask) != 0L) {
                    continue;
                }

                if (!lookup.isLoaded(nx, ny, nz) || lookup.isOccluder(nx, ny, nz)) {
                    continue;
                }

                bits[wordIdx] |= bitMask;
                qx[tail] = nx;
                qy[tail] = ny;
                qz[tail] = nz;
                tail++;
                visitedCount++;
                if (visitedCount >= cap) {
                    break;
                }
            }
        }

        return visitedCount;
    }

    private static int enqueueSparse(int x, int y, int z,
                                     int osx, int osy, int ozSec, int secSpan, int secDim,
                                     SparseCavernScratch scratch, int stamp,
                                     int tail, int cap, VoxelLookup lookup) {
        if (tail >= cap) return tail;
        int rsx = (x >> 4) - osx + secSpan;
        int rsy = (y >> 4) - osy + secSpan;
        int rsz = (z >> 4) - ozSec + secSpan;
        if (rsx < 0 || rsx >= secDim || rsy < 0 || rsy >= secDim || rsz < 0 || rsz >= secDim) {
            return tail;
        }
        if (!lookup.isLoaded(x, y, z) || lookup.isOccluder(x, y, z)) {
            return tail;
        }
        int secSlot = (rsy * secDim + rsz) * secDim + rsx;
        long[] bits = scratch.sectionBits[secSlot];
        if (bits == null) {
            bits = new long[64];
            scratch.sectionBits[secSlot] = bits;
            scratch.sectionMark[secSlot] = stamp;
        } else if (scratch.sectionMark[secSlot] != stamp) {
            Arrays.fill(bits, 0L);
            scratch.sectionMark[secSlot] = stamp;
        }
        int bitIdx = ((y & 15) << 8) | ((z & 15) << 4) | (x & 15);
        int wordIdx = bitIdx >>> 6;
        long bitMask = 1L << (bitIdx & 63);
        if ((bits[wordIdx] & bitMask) != 0L) {
            return tail;
        }
        bits[wordIdx] |= bitMask;
        scratch.qx[tail] = x;
        scratch.qy[tail] = y;
        scratch.qz[tail] = z;
        return tail + 1;
    }

    private static final class SparseCavernScratch {
        long[][] sectionBits = new long[0][];
        int[] sectionMark = new int[0];
        int stamp = 1;
        int[] qx = new int[0];
        int[] qy = new int[0];
        int[] qz = new int[0];

        int reset(int sections, int queueSize) {
            if (sectionBits.length < sections) {
                sectionBits = new long[sections][];
                sectionMark = new int[sections];
                stamp = 1;
            } else {
                stamp++;
                if (stamp == Integer.MAX_VALUE) {
                    Arrays.fill(sectionMark, 0);
                    stamp = 1;
                }
            }
            if (qx.length < queueSize) {
                qx = new int[queueSize];
                qy = new int[queueSize];
                qz = new int[queueSize];
            }
            return stamp;
        }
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
