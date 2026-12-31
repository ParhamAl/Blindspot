package dev.blindspot.core.model;

/**
 * Presets for Anti-Xray raycast cadence and reveal radius.
 */
public enum VisionPreset {
    PERFORMANCE(200L, 32),
    BALANCED(100L, 48),
    PRECISE(50L, 64),
    CUSTOM(100L, 48);

    private final long scanIntervalMs;
    private final int revealRadius;

    VisionPreset(long scanIntervalMs, int revealRadius) {
        this.scanIntervalMs = scanIntervalMs;
        this.revealRadius = revealRadius;
    }

    public long getScanIntervalMs() {
        return scanIntervalMs;
    }

    public int getRevealRadius() {
        return revealRadius;
    }

    public static VisionPreset parse(String value) {
        if (value == null) return BALANCED;
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return BALANCED;
        }
    }
}
