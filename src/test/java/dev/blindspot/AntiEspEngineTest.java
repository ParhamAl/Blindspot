package dev.blindspot;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.world.ChunkIndex;
import dev.blindspot.core.world.ChunkIndexManager;
import dev.blindspot.protection.esp.AntiEspEngine;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AntiEspEngineTest {

    private static BlindspotConfig defaultConfig() {
        return BlindspotConfig.fromMemory(
                new YamlConfiguration(),
                new YamlConfiguration(),
                new YamlConfiguration(),
                new YamlConfiguration(),
                new YamlConfiguration()
        );
    }

    private static PlayerState viewerAt(UUID worldId, double x, double y, double z) {
        PlayerState state = new PlayerState(UUID.randomUUID(), "Viewer");
        state.updateSnapshot(worldId, "world", x, y, z, y + 1.62, 0f, 0f,
                0, 0, 0, false, false, false, false, false, false, false, false);
        state.updateWorldMetadata(World.Environment.NORMAL, -64, 320);
        return state;
    }

    @Test
    void entityHuggingFarSideOfWallIsNotLeakedByPadding() {
        UUID worldId = UUID.randomUUID();
        ChunkIndexManager mgr = new ChunkIndexManager();
        // Build a solid 1-block thick stone wall at x = 5 covering y = 62..68, z = -3..3
        ChunkIndex idx = mgr.getOrCreate(worldId, 0, 0, -64, 320);
        ChunkIndex idxNeg = mgr.getOrCreate(worldId, 0, -1, -64, 320);
        for (int y = 62; y <= 68; y++) {
            for (int z = -3; z <= 3; z++) {
                ChunkIndex target = z >= 0 ? idx : idxNeg;
                target.setOccluder(5, y, z & 15, true);
            }
        }

        AntiEspEngine esp = new AntiEspEngine(mgr);
        BlindspotConfig cfg = defaultConfig();
        PlayerState viewer = viewerAt(worldId, 2.5, 64.0, 0.5);

        // Target stands only 0.2 blocks behind the wall at x = 6.2 (pad=0.5 pushes ray to x=5.7 inside wall!)
        assertFalse(esp.canSeePoint(viewer, 6.2, 64.0, 0.5, 1.8, false, UUID.randomUUID(), cfg, 1000L),
                "Entity hugging far side of a 1-block wall must NOT leak through hitbox padding!");
    }

    @Test
    void entityInClearLineOfSightIsVisible() {
        UUID worldId = UUID.randomUUID();
        ChunkIndexManager mgr = new ChunkIndexManager();
        AntiEspEngine esp = new AntiEspEngine(mgr);
        BlindspotConfig cfg = defaultConfig();
        PlayerState viewer = viewerAt(worldId, 0.5, 64.0, 0.5);

        assertTrue(esp.canSeePoint(viewer, 12.5, 64.0, 0.5, 1.8, false, UUID.randomUUID(), cfg, 1000L));
    }

    @Test
    void glowingEntityRemainsVisibleBehindWall() {
        UUID worldId = UUID.randomUUID();
        ChunkIndexManager mgr = new ChunkIndexManager();
        ChunkIndex idx = mgr.getOrCreate(worldId, 0, 0, -64, 320);
        for (int y = 62; y <= 68; y++) {
            for (int z = 0; z <= 4; z++) {
                idx.setOccluder(5, y, z, true);
            }
        }

        AntiEspEngine esp = new AntiEspEngine(mgr);
        BlindspotConfig cfg = defaultConfig();
        PlayerState viewer = viewerAt(worldId, 2.5, 64.0, 1.5);

        assertFalse(esp.canSeePoint(viewer, 8.5, 64.0, 1.5, 1.8, false, UUID.randomUUID(), cfg, 1000L));
        assertTrue(esp.canSeePoint(viewer, 8.5, 64.0, 1.5, 1.8, true, UUID.randomUUID(), cfg, 1000L));
    }

    @Test
    void combatGraceKeepsOpponentVisibleBehindWallUntilExpiry() {
        UUID worldId = UUID.randomUUID();
        UUID opponentId = UUID.randomUUID();
        ChunkIndexManager mgr = new ChunkIndexManager();
        ChunkIndex idx = mgr.getOrCreate(worldId, 0, 0, -64, 320);
        for (int y = 62; y <= 68; y++) {
            for (int z = 0; z <= 4; z++) {
                idx.setOccluder(5, y, z, true);
            }
        }

        AntiEspEngine esp = new AntiEspEngine(mgr);
        BlindspotConfig cfg = defaultConfig();
        PlayerState viewer = viewerAt(worldId, 2.5, 64.0, 1.5);

        viewer.markCombat(opponentId, 1000L);
        long now = System.currentTimeMillis();
        assertTrue(esp.canSeePoint(viewer, 8.5, 64.0, 1.5, 1.8, false, opponentId, cfg, now));
        assertFalse(esp.canSeePoint(viewer, 8.5, 64.0, 1.5, 1.8, false, opponentId, cfg, now + 2000L));
    }

    @Test
    void blindnessAndDarknessLimitSightDistance() {
        UUID worldId = UUID.randomUUID();
        ChunkIndexManager mgr = new ChunkIndexManager();
        AntiEspEngine esp = new AntiEspEngine(mgr);
        BlindspotConfig cfg = defaultConfig();

        PlayerState blindViewer = new PlayerState(UUID.randomUUID(), "Blind");
        blindViewer.updateSnapshot(worldId, "world", 0.5, 64.0, 0.5, 65.62, 0f, 0f,
                0, 0, 0, false, false, false, true, false, false, false, false);
        assertTrue(esp.canSeePoint(blindViewer, 5.0, 64.0, 0.5, 1.8, false, UUID.randomUUID(), cfg, 1000L));
        assertFalse(esp.canSeePoint(blindViewer, 8.5, 64.0, 0.5, 1.8, false, UUID.randomUUID(), cfg, 1000L));

        PlayerState darkViewer = new PlayerState(UUID.randomUUID(), "Dark");
        darkViewer.updateSnapshot(worldId, "world", 0.5, 64.0, 0.5, 65.62, 0f, 0f,
                0, 0, 0, false, false, false, false, true, false, false, false);
        assertTrue(esp.canSeePoint(darkViewer, 15.0, 64.0, 0.5, 1.8, false, UUID.randomUUID(), cfg, 1000L));
        assertFalse(esp.canSeePoint(darkViewer, 22.0, 64.0, 0.5, 1.8, false, UUID.randomUUID(), cfg, 1000L));
    }

    @Test
    void lockFreeChunkIndexSupportsConcurrentReadsAndWritesAcrossNegativeY() throws Exception {
        ChunkIndex idx = new ChunkIndex(-2, 3, -64, 320);
        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<Future<?>>();

        for (int t = 0; t < threads; t++) {
            final int tid = t;
            futures.add(pool.submit(() -> {
                try {
                    start.await();
                    for (int y = -64; y < 320; y += 4) {
                        int lx = (tid * 2 + (y & 1)) & 15;
                        int lz = (tid + 3) & 15;
                        idx.setOccluder(lx, y, lz, true);
                        assertTrue(idx.isOccluder(lx, y, lz));
                        idx.setOccluder(lx, y, lz, false);
                        assertFalse(idx.isOccluder(lx, y, lz));
                    }
                    // Write final persistent marker bit
                    idx.setOccluder(tid, -60, tid, true);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }

        start.countDown();
        for (Future<?> f : futures) {
            f.get(5, TimeUnit.SECONDS);
        }
        pool.shutdownNow();

        for (int t = 0; t < threads; t++) {
            assertTrue(idx.isOccluder(t, -60, t), "Expected persistent bit set for thread " + t);
        }
        idx.clearDynamicData();
        for (int t = 0; t < threads; t++) {
            assertFalse(idx.isOccluder(t, -60, t));
        }
    }

    @Test
    void wallPaddingWithOpenNeighborStillAllowsCornerPeek() {
        UUID worldId = UUID.randomUUID();
        ChunkIndexManager mgr = new ChunkIndexManager();
        ChunkIndex idx = mgr.getOrCreate(worldId, 0, 0, -64, 320);
        // Single pillar at (5, 64..66, 0) covering z in [0, 1] only.
        for (int y = 64; y <= 66; y++) {
            idx.setOccluder(5, y, 0, true);
        }

        AntiEspEngine esp = new AntiEspEngine(mgr);
        BlindspotConfig cfg = defaultConfig();
        PlayerState viewer = viewerAt(worldId, 2.5, 64.0, 0.5);

        // Center ray (z=0.9) hits pillar (z=0.77 at x=5), while +pad shoulder (z=1.4) clears at z=1.11.
        assertTrue(esp.canSeePoint(viewer, 6.2, 64.0, 0.9, 1.8, false, UUID.randomUUID(), cfg, 1000L));
    }
}
