package dev.blindspot;

import dev.blindspot.core.model.BlockPos;
import dev.blindspot.protection.freecam.CaveVisibilitySolver;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaveVisibilitySolverTest {

    private static final int HIDE_LEVEL = 52;

    @Test
    void longOpenCaveTunnelRevealsBeyondOld14BlockLimit() {
        Set<Long> solid = fillBox(-5, 10, -5, 45, 30, 5);
        // Carve open tunnel from x=-1..38, y=20..22, z=-1..1
        carveBox(solid, -1, 20, -1, 38, 22, 1);

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findVisibleCaveVoxels(
                0.5, 21.62, 0.5, 20.0,
                -90f, 0f, // looking along +X
                0.5, 21.62, 0.5,
                HIDE_LEVEL, 16, 44, 2, 40000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.contains(BlockPos.pack(25, 21, 0)), "Open tunnel at x=25 must be revealed");
        assertTrue(visible.contains(BlockPos.pack(35, 21, 0)), "Open tunnel at x=35 must be revealed");
    }

    @Test
    void solidOneBlockWallCompletelyBlocksHiddenRoom() {
        Set<Long> solid = fillBox(-5, 15, -5, 15, 28, 5);
        // Player room: x=-1..2; solid 1-block wall at x=3; sealed room: x=4..10
        carveBox(solid, -1, 20, -2, 2, 23, 2);
        carveBox(solid, 4, 20, -2, 10, 23, 2);

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findVisibleCaveVoxels(
                0.5, 21.62, 0.5, 20.0,
                -90f, 0f,
                0.5, 21.62, 0.5,
                HIDE_LEVEL, 16, 44, 2, 40000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.contains(BlockPos.pack(2, 21, 0)), "Player's own room should be visible");
        for (int x = 4; x <= 10; x++) {
            for (int y = 20; y <= 23; y++) {
                for (int z = -2; z <= 2; z++) {
                    assertFalse(visible.contains(BlockPos.pack(x, y, z)),
                            "Sealed room voxel (" + x + "," + y + "," + z + ") leaked through 1-block wall!");
                }
            }
        }
    }

    @Test
    void surfacePlayerCannotSeeSealedUndergroundCave() {
        Set<Long> solid = fillBox(-10, 15, -10, 10, 69, 10);
        // Sealed underground cave at y=20..30 (player stands at y=70 above solid ground)
        carveBox(solid, -6, 20, -6, 6, 30, 6);

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findVisibleCaveVoxels(
                0.5, 71.62, 0.5, 70.0,
                0f, 80f,
                0.5, 71.62, 0.5,
                HIDE_LEVEL, 16, 44, 2, 40000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.isEmpty(), "Surface player must not reveal any voxel below hideLevel through solid ground");
    }

    @Test
    void surfacePlayerAtCaveEntranceSeesDownIntoOpenCave() {
        Set<Long> solid = fillBox(-8, 25, -8, 12, 57, 8);
        // Vertical open shaft descending from surface y=58 down to y=30 at x=0..2, z=0..2
        carveBox(solid, 0, 30, 0, 2, 57, 2);
        // Sealed side room behind stone wall at x=3
        carveBox(solid, 4, 32, 0, 8, 38, 2);

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findVisibleCaveVoxels(
                1.5, 59.62, 1.5, 58.0,
                0f, 85f, // looking down into cave shaft
                1.5, 59.62, 1.5,
                HIDE_LEVEL, 16, 44, 2, 40000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.contains(BlockPos.pack(1, 45, 1)), "Shaft at y=45 should be visible from cave mouth");
        assertTrue(visible.contains(BlockPos.pack(1, 35, 1)), "Shaft at y=35 should be visible from cave mouth");
        assertFalse(visible.contains(BlockPos.pack(5, 35, 1)), "Sealed side room must remain hidden");
    }

    @Test
    void windingCornerWithinNearRadiusOpensWithoutWallPopIn() {
        Set<Long> solid = fillBox(-4, 16, -4, 14, 26, 12);
        // L-shaped corridor: x=0..8, z=0..1 turning +Z at x=7..8, z=0..5
        carveBox(solid, 0, 20, 0, 8, 22, 1);
        carveBox(solid, 7, 20, 0, 8, 22, 5);
        // Sealed room behind wall at z=2 (x=2..5)
        carveBox(solid, 2, 20, 3, 5, 22, 5);

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findVisibleCaveVoxels(
                0.5, 21.62, 0.5, 20.0,
                -90f, 0f,
                0.5, 21.62, 0.5,
                HIDE_LEVEL, 16, 44, 2, 40000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.contains(BlockPos.pack(8, 20, 4)), "Corner around L-turn within nearRadius should be open");
        assertFalse(visible.contains(BlockPos.pack(3, 21, 4)), "Sealed room behind L-corridor wall must stay hidden");
    }

    @Test
    void diagonalWallCornerDoesNotLeak() {
        Set<Long> solid = fillBox(-4, 16, -4, 10, 26, 10);
        // Room A: x=0..2, z=0..2; Room B: x=3..5, z=3..5
        // Diagonal solid wall separates them cleanly under 6-connected BFS (blocks at (3,y,2) and (2,y,3) remain solid)
        carveBox(solid, 0, 20, 0, 2, 23, 2);
        carveBox(solid, 3, 20, 3, 5, 23, 5);

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findVisibleCaveVoxels(
                1.5, 21.62, 1.5, 20.0,
                -45f, 0f, // facing diagonally toward Room B
                1.5, 21.62, 1.5,
                HIDE_LEVEL, 16, 44, 2, 40000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.contains(BlockPos.pack(2, 21, 2)), "Room A corner should be visible");
        assertFalse(visible.contains(BlockPos.pack(3, 21, 3)), "Diagonal wall corner must never leak into Room B");
    }

    @Test
    void connectedCavernRevealsFullMegaCaveWithoutDotOrLosCutoff() {
        Set<Long> solid = fillBox(-65, 14, -8, 65, 30, 8);
        // Huge curving cavern stretching from x=-55..55 with solid pillars blocking straight LOS
        carveBox(solid, -55, 20, -4, 55, 24, 4);
        // Solid pillars inside the cavern
        for (int y = 20; y <= 24; y++) {
            for (int z = -2; z <= 2; z++) {
                solid.add(BlockPos.pack(15, y, z));
                solid.add(BlockPos.pack(-15, y, z));
            }
        }

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findConnectedCavernVoxels(
                0.5, 21.62, 0.5, 20.0,
                0.5, 21.62, 0.5,
                HIDE_LEVEL, 16, 64, 100000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.contains(BlockPos.pack(50, 22, 0)),
                "Open mega-cave far ahead behind pillars must be revealed");
        assertTrue(visible.contains(BlockPos.pack(-50, 22, 0)),
                "Open mega-cave far behind player must be revealed (no dot cutoff)");
    }

    @Test
    void dugDown1x2ShaftNeverLeaksNeighboringCavesOrEscapesViaSurface() {
        Set<Long> solid = fillBox(-20, 20, -20, 20, 63, 20);
        // Player digs a 1x2 shaft from surface y=64 down to y=33 at (0,y,0..1)
        carveBox(solid, 0, 33, 0, 0, 63, 1);
        // Neighboring sealed cave ONLY 2 blocks away at x=2..8, y=30..38, z=-3..3
        carveBox(solid, 2, 30, -3, 8, 38, 3);
        // Separate cave open to the surface 10 blocks away at x=-10..-6, y=30..63, z=-2..2
        carveBox(solid, -10, 30, -2, -6, 63, 2);

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findConnectedCavernVoxels(
                0.5, 34.62, 0.5, 33.0,
                0.5, 34.62, 0.5,
                HIDE_LEVEL, 16, 64, 100000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.contains(BlockPos.pack(0, 33, 1)), "Own dug shaft must stay open");
        assertFalse(visible.contains(BlockPos.pack(3, 34, 0)),
                "Adjacent sealed cave 2 blocks away must NEVER leak in CONNECTED_CAVERN mode");
        assertFalse(visible.contains(BlockPos.pack(-8, 35, 0)),
                "Separate surface-connected cave must NEVER leak by escaping above hideLevel");
    }

    @Test
    void connectedCavernBlockedByOneBlockWall() {
        Set<Long> solid = fillBox(-5, 15, -5, 15, 28, 5);
        carveBox(solid, -2, 20, -2, 2, 24, 2);
        carveBox(solid, 4, 20, -2, 10, 24, 2);

        CaveVisibilitySolver.VoxelLookup lookup = makeLookup(solid);
        Set<Long> visible = new HashSet<Long>();

        CaveVisibilitySolver.findConnectedCavernVoxels(
                0.5, 21.62, 0.5, 20.0,
                0.5, 21.62, 0.5,
                HIDE_LEVEL, 16, 64, 100000, true,
                lookup, (x, y, z) -> visible.add(BlockPos.pack(x, y, z)) || true
        );

        assertTrue(visible.contains(BlockPos.pack(2, 22, 0)));
        assertFalse(visible.contains(BlockPos.pack(4, 22, 0)),
                "1-block wall must completely block disconnected room");
    }

    private static Set<Long> fillBox(int x1, int y1, int z1, int x2, int y2, int z2) {
        Set<Long> set = new HashSet<Long>();
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    set.add(BlockPos.pack(x, y, z));
                }
            }
        }
        return set;
    }

    private static void carveBox(Set<Long> solid, int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    solid.remove(BlockPos.pack(x, y, z));
                }
            }
        }
    }

    private static CaveVisibilitySolver.VoxelLookup makeLookup(final Set<Long> solid) {
        return new CaveVisibilitySolver.VoxelLookup() {
            @Override
            public boolean isLoaded(int x, int y, int z) {
                return true;
            }

            @Override
            public boolean isOccluder(int x, int y, int z) {
                return solid.contains(BlockPos.pack(x, y, z));
            }
        };
    }
}
