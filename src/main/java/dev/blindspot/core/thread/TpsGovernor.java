package dev.blindspot.core.thread;

import dev.blindspot.config.BlindspotConfig;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rolling TPS sampler & dynamic throttle governor.
 * When TPS drops below threshold, scan intervals are stretched proportionally.
 * It NEVER reveals hidden ores, chests, or entities to compensate for lag.
 */
public final class TpsGovernor {
    private static final int SAMPLE_SIZE = 20;

    private final double[] tickSamples = new double[SAMPLE_SIZE];
    private int sampleIndex = 0;
    private int filled = 0;
    private long lastTickNanos = System.nanoTime();
    private volatile double currentTps = 20.0;
    private volatile boolean throttling = false;
    private volatile double stretchMultiplier = 1.0;

    private final AtomicInteger pendingChunkTasks = new AtomicInteger(0);

    public synchronized void recordTick() {
        long now = System.nanoTime();
        long elapsedNanos = now - lastTickNanos;
        lastTickNanos = now;
        if (elapsedNanos <= 0L) return;

        double instantTps = Math.min(20.0, 1_000_000_000.0 / elapsedNanos);
        tickSamples[sampleIndex] = instantTps;
        sampleIndex = (sampleIndex + 1) % SAMPLE_SIZE;
        if (filled < SAMPLE_SIZE) filled++;

        double sum = 0.0;
        for (int i = 0; i < filled; i++) {
            sum += tickSamples[i];
        }
        this.currentTps = sum / filled;
    }

    /**
     * Updates throttle state against the active configuration.
     */
    public void update(BlindspotConfig config) {
        if (!config.isTpsGovernorEnabled()) {
            this.throttling = false;
            this.stretchMultiplier = 1.0;
            return;
        }
        double tps = this.currentTps;
        double threshold = config.getTpsThreshold();
        if (tps >= threshold) {
            this.throttling = false;
            this.stretchMultiplier = 1.0;
        } else {
            this.throttling = true;
            double deficit = (threshold - tps) / Math.max(1.0, threshold - 5.0);
            double factor = 1.0 + deficit * (config.getTpsMaxStretch() - 1.0);
            this.stretchMultiplier = Math.min(config.getTpsMaxStretch(), Math.max(1.0, factor));
        }
    }

    /**
     * Direct setter used in unit tests.
     */
    public void setCurrentTpsForTest(double tps) {
        this.currentTps = Math.max(0.0, Math.min(20.0, tps));
    }

    public double getCurrentTps() {
        return currentTps;
    }

    public boolean isThrottling() {
        return throttling;
    }

    public double getStretchMultiplier() {
        return stretchMultiplier;
    }

    public long scaleIntervalMs(long baseIntervalMs) {
        return Math.round(baseIntervalMs * stretchMultiplier);
    }

    public int getPendingChunkTasks() {
        return pendingChunkTasks.get();
    }

    public boolean tryAcquireChunkTask(int maxPending) {
        int current = pendingChunkTasks.incrementAndGet();
        if (current > maxPending) {
            pendingChunkTasks.decrementAndGet();
            return false;
        }
        return true;
    }

    public void releaseChunkTask() {
        pendingChunkTasks.updateAndGet(v -> v > 0 ? v - 1 : 0);
    }
}
