package dev.blindspot;

import dev.blindspot.core.model.BlockPos;
import dev.blindspot.core.model.ChunkKey;
import dev.blindspot.core.world.ChunkIndex;
import dev.blindspot.core.world.ChunkIndexManager;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkKeyAndIndexTest {

    @Test
    void packAndUnpackNegativeBlockCoordinates() {
        long packed = BlockPos.pack(-123456, -64, 987654);
        assertEquals(-123456, BlockPos.unpackX(packed));
        assertEquals(-64, BlockPos.unpackY(packed));
        assertEquals(987654, BlockPos.unpackZ(packed));
    }

    @Test
    void packAndUnpackChunkXZ() {
        long packed = ChunkKey.packXZ(-42, 1337);
        assertEquals(-42, ChunkKey.unpackX(packed));
        assertEquals(1337, ChunkKey.unpackZ(packed));
    }

    @Test
    void chunkIndexHandlesNegativeHeightsAndEpochs() {
        UUID worldId = UUID.randomUUID();
        ChunkIndexManager mgr = new ChunkIndexManager();
        ChunkIndex idx = mgr.getOrCreate(worldId, -1, 2, -64, 320);

        long initialEpoch = idx.getEpoch();
        idx.setOccluder(3, -58, 7, true);
        idx.putProtected(-13, -58, 39, 1234, true, true, 999);

        assertTrue(mgr.isOccluder(worldId, -13, -58, 39));
        assertFalse(mgr.isOccluder(worldId, -14, -58, 39));
        assertTrue(mgr.isProtected(worldId, -13, -58, 39));
        assertEquals(Integer.valueOf(1234), mgr.getProtectedState(worldId, -13, -58, 39));
        assertNotNull(idx.getDisguiseState(BlockPos.pack(-13, -58, 39)));

        mgr.markDirty(worldId, -1, 2);
        assertTrue(idx.isDirty());
        assertTrue(idx.getEpoch() > initialEpoch);

        mgr.remove(worldId, -1, 2);
        assertNull(mgr.get(worldId, -1, 2));
        assertFalse(mgr.isOccluder(worldId, -13, -58, 39));
    }
}
