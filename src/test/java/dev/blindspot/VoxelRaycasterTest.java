package dev.blindspot;

import dev.blindspot.core.raycast.VoxelRaycaster;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoxelRaycasterTest {

    @Test
    void clearLineOfSightReturnsTrue() {
        VoxelRaycaster.OccluderLookup empty = (x, y, z) -> false;
        assertTrue(VoxelRaycaster.hasLineOfSight(0.5, 64.6, 0.5, 10.5, 64.5, 0.5, empty, 32));
    }

    @Test
    void solidWallBlocksLineOfSight() {
        final Set<String> walls = new HashSet<String>();
        walls.add("5,64,0");
        walls.add("5,65,0");
        VoxelRaycaster.OccluderLookup lookup = (x, y, z) -> walls.contains(x + "," + y + "," + z);
        assertFalse(VoxelRaycaster.hasLineOfSight(0.5, 64.5, 0.5, 10.5, 64.5, 0.5, lookup, 32));
    }

    @Test
    void targetBlockItselfDoesNotBlockVisibility() {
        VoxelRaycaster.OccluderLookup lookup = (x, y, z) -> (x == 5 && y == 64 && z == 0);
        assertTrue(VoxelRaycaster.isBlockVisible(0.5, 64.5, 0.5, 5, 64, 0, lookup, 16));
    }

    @Test
    void negativeCoordinatesWorkProperly() {
        final Set<String> walls = new HashSet<String>();
        walls.add("-5,-40,-10");
        VoxelRaycaster.OccluderLookup lookup = (x, y, z) -> walls.contains(x + "," + y + "," + z);
        assertFalse(VoxelRaycaster.hasLineOfSight(-0.5, -39.5, -9.5, -10.5, -39.5, -9.5, lookup, 32));
    }

    @Test
    void exposedFaceDetected() {
        VoxelRaycaster.OccluderLookup lookup = (x, y, z) -> !(x == 1 && y == 0 && z == 0);
        assertTrue(VoxelRaycaster.hasExposedFace(0, 0, 0, lookup));
    }
}
