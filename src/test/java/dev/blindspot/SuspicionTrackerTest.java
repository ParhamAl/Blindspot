package dev.blindspot;

import dev.blindspot.core.thread.TpsGovernor;
import dev.blindspot.detection.SuspicionTracker;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuspicionTrackerTest {

    @Test
    void rollingMineStatsDetectsExtremeOreRatio() {
        SuspicionTracker.RollingMineStats stats = new SuspicionTracker.RollingMineStats(300);
        double lastZ = 0.0;
        for (int i = 0; i < 150; i++) {
            boolean isOre = (i % 5 == 0); // 20% ore ratio vs 1.5% baseline
            lastZ = stats.record(isOre, 120);
        }
        assertTrue(lastZ > 3.5, "Expected high z-score for 20% ore ratio, got " + lastZ);
    }

    @Test
    void rateWindowExpiresOldEvents() {
        SuspicionTracker.RateWindow rw = new SuspicionTracker.RateWindow();
        assertEquals(1, rw.addAndCount(1000L, 5000L));
        assertEquals(2, rw.addAndCount(2000L, 5000L));
        assertEquals(2, rw.addAndCount(6500L, 5000L)); // 1000L expired
    }

    @Test
    void tpsGovernorTaskBudgetProtectsKeepAlive() {
        TpsGovernor gov = new TpsGovernor();
        assertTrue(gov.tryAcquireChunkTask(2));
        assertTrue(gov.tryAcquireChunkTask(2));
        assertFalse(gov.tryAcquireChunkTask(2));
        gov.releaseChunkTask();
        assertTrue(gov.tryAcquireChunkTask(2));
    }
}
