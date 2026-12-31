package dev.blindspot;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.world.ChunkIndex;
import dev.blindspot.core.world.ChunkIndexManager;
import dev.blindspot.protection.esp.LeakGuard;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeakGuardTest {

    private static BlindspotConfig defaultConfig() {
        return BlindspotConfig.fromMemory(
                new YamlConfiguration(),
                new YamlConfiguration(),
                new YamlConfiguration(),
                new YamlConfiguration(),
                new YamlConfiguration()
        );
    }

    @Test
    void veilHashedSeedIsDeterministicAndDifferentFromRealSeed() {
        LeakGuard guard = new LeakGuard(new ChunkIndexManager());
        BlindspotConfig cfg = defaultConfig();
        UUID worldId = UUID.randomUUID();

        long real = 98765432101234567L;
        long veiled1 = guard.veilHashedSeed(real, worldId, cfg);
        long veiled2 = guard.veilHashedSeed(real, worldId, cfg);

        assertEquals(veiled1, veiled2);
        assertNotEquals(real, veiled1);
    }

    @Test
    void effectBehindSolidWallIsHiddenWhileOpenEffectIsVisible() {
        UUID worldId = UUID.randomUUID();
        ChunkIndexManager mgr = new ChunkIndexManager();
        ChunkIndex idx = mgr.getOrCreate(worldId, 0, 0, -64, 320);
        for (int y = 62; y <= 68; y++) {
            for (int z = 0; z <= 4; z++) {
                idx.setOccluder(5, y, z, true);
            }
        }

        LeakGuard guard = new LeakGuard(mgr);
        BlindspotConfig cfg = defaultConfig();
        PlayerState viewer = new PlayerState(UUID.randomUUID(), "Viewer");
        viewer.updateSnapshot(worldId, "world", 1.5, 64.0, 2.5, 65.62, 0f, 0f,
                0, 0, 0, false, false, false, false, false, false, false, false);

        assertTrue(guard.isEffectHidden(viewer, 9.5, 65.0, 2.5, cfg));
        assertFalse(guard.isEffectHidden(viewer, 3.5, 65.0, 2.5, cfg));
    }

    @Test
    void computeLocateOffsetStaysWithinConfiguredBounds() {
        LeakGuard guard = new LeakGuard(new ChunkIndexManager());
        BlindspotConfig cfg = defaultConfig();
        UUID worldId = UUID.randomUUID();

        int[] offset = guard.computeLocateOffset(worldId, cfg);
        int absX = Math.abs(offset[0]);
        int absZ = Math.abs(offset[1]);
        assertTrue(absX >= cfg.getLocateMinOffset() && absX <= cfg.getLocateMaxOffset(),
                "Expected |x| in [" + cfg.getLocateMinOffset() + "," + cfg.getLocateMaxOffset() + "], got " + absX);
        assertTrue(absZ >= cfg.getLocateMinOffset() && absZ <= cfg.getLocateMaxOffset(),
                "Expected |z| in [" + cfg.getLocateMinOffset() + "," + cfg.getLocateMaxOffset() + "], got " + absZ);
    }
}
