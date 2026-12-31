package dev.blindspot.detection;

import dev.blindspot.api.event.XrayFlagEvent;
import dev.blindspot.api.event.XrayViolationEvent;
import dev.blindspot.config.BlindspotConfig;
import org.bukkit.Bukkit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Weighted suspicion scorer, rolling statistical ore-ratio analyzer (z-score),
 * mining-rate tracker, and bounded violation history per player.
 */
public final class SuspicionTracker {

    public interface ViolationListener {
        void onViolation(ViolationRecord record, double totalScore, String level, BlindspotConfig config);
    }

    private static final long ALERT_COOLDOWN_MS = 10_000L;

    private final ConcurrentHashMap<UUID, Double> scores = new ConcurrentHashMap<UUID, Double>();
    private final ConcurrentHashMap<UUID, Deque<ViolationRecord>> violations = new ConcurrentHashMap<UUID, Deque<ViolationRecord>>();
    private final ConcurrentHashMap<UUID, RollingMineStats> mineStats = new ConcurrentHashMap<UUID, RollingMineStats>();
    private final ConcurrentHashMap<UUID, RateWindow> diamondRates = new ConcurrentHashMap<UUID, RateWindow>();
    private final ConcurrentHashMap<UUID, RateWindow> debrisRates = new ConcurrentHashMap<UUID, RateWindow>();
    private final ConcurrentHashMap<UUID, RateWindow> emeraldRates = new ConcurrentHashMap<UUID, RateWindow>();
    private final ConcurrentHashMap<String, Long> lastAlertSentMs = new ConcurrentHashMap<String, Long>();

    private volatile ViolationListener listener;

    public void setViolationListener(ViolationListener listener) {
        this.listener = listener;
    }

    public double recordFlag(UUID playerId, String playerName, String worldName,
                             int x, int y, int z,
                             String check, String detail, double weight,
                             BlindspotConfig config) {
        if (!config.isDetectionEnabled() || playerId == null) return getScore(playerId);

        boolean hasServer = Bukkit.getServer() != null;
        boolean async = hasServer && !Bukkit.isPrimaryThread();
        if (hasServer) {
            try {
                XrayFlagEvent flagEvent = new XrayFlagEvent(playerId, playerName, check, detail, weight, async);
                Bukkit.getPluginManager().callEvent(flagEvent);
                if (flagEvent.isCancelled()) {
                    return getScore(playerId);
                }
            } catch (Throwable ignored) {
            }
        }

        double newScore = scores.merge(playerId, weight, Double::sum);
        String level = config.classifyLevel(newScore);

        ViolationRecord record = new ViolationRecord(
                playerId, playerName, worldName, x, y, z, check, detail, weight, newScore, System.currentTimeMillis()
        );

        Deque<ViolationRecord> deque = violations.computeIfAbsent(playerId, k -> new ArrayDeque<ViolationRecord>());
        synchronized (deque) {
            deque.addFirst(record);
            int max = config.getMaxViolationsPerPlayer();
            while (deque.size() > max) {
                deque.removeLast();
            }
        }

        if (hasServer) {
            try {
                XrayViolationEvent vEvent = new XrayViolationEvent(
                        playerId, playerName, check, detail, newScore, level, async);
                Bukkit.getPluginManager().callEvent(vEvent);
            } catch (Throwable ignored) {
            }
        }

        ViolationListener l = this.listener;
        if (l != null && !"CLEAN".equals(level)
                && shouldNotifyAlert(playerId, check, record.timestampMs, ALERT_COOLDOWN_MS)) {
            l.onViolation(record, newScore, level, config);
        }
        return newScore;
    }

    public static String classifyCategory(String check) {
        if (check == null) return "X-Ray";
        String lower = check.toLowerCase();
        if (lower.startsWith("freecam") || lower.startsWith("impossible-reach")) {
            return "Freecam";
        }
        if (lower.startsWith("esp")) {
            return "ESP";
        }
        if (lower.startsWith("client")) {
            return "Client";
        }
        return "X-Ray";
    }

    private boolean shouldNotifyAlert(UUID playerId, String check, long nowMs, long cooldownMs) {
        String key = playerId.toString() + ":" + (check != null ? check : "unknown");
        Long prev = lastAlertSentMs.get(key);
        if (prev != null && nowMs - prev < cooldownMs) {
            return false;
        }
        lastAlertSentMs.put(key, nowMs);
        return true;
    }

    /**
     * Records an underground block break for rolling ore-ratio (z-score) and rate checks.
     */
    public void recordUndergroundBreak(UUID playerId, String playerName, String worldName,
                                       int x, int y, int z, String materialName,
                                       boolean isTrackedOre, BlindspotConfig config) {
        if (!config.isDetectionEnabled() || playerId == null) return;

        RollingMineStats stats = mineStats.computeIfAbsent(
                playerId, k -> new RollingMineStats(config.getStatsWindowSize()));
        double zScore = stats.record(isTrackedOre, config.getStatsMinSamples());
        if (zScore >= config.getStatsZThreshold()) {
            recordFlag(playerId, playerName, worldName, x, y, z,
                    "ore-ratio", String.format("High ore ratio z=%.2f", zScore),
                    config.getWeightOreRatio(), config);
        }

        long now = System.currentTimeMillis();
        long window = config.getRateWindowMs();
        if (materialName != null) {
            String upper = materialName.toUpperCase();
            if (upper.contains("DIAMOND_ORE")) {
                checkRate(diamondRates, playerId, playerName, worldName, x, y, z,
                        "diamond", config.getRateDiamond(), window, now, config);
            } else if (upper.contains("ANCIENT_DEBRIS")) {
                checkRate(debrisRates, playerId, playerName, worldName, x, y, z,
                        "ancient-debris", config.getRateAncientDebris(), window, now, config);
            } else if (upper.contains("EMERALD_ORE")) {
                checkRate(emeraldRates, playerId, playerName, worldName, x, y, z,
                        "emerald", config.getRateEmerald(), window, now, config);
            }
        }
    }

    private void checkRate(ConcurrentHashMap<UUID, RateWindow> map, UUID playerId, String playerName,
                           String worldName, int x, int y, int z,
                           String oreName, int threshold, long windowMs, long now, BlindspotConfig config) {
        RateWindow rw = map.computeIfAbsent(playerId, k -> new RateWindow());
        int count = rw.addAndCount(now, windowMs);
        if (count >= threshold && count % Math.max(1, threshold / 2) == 0) {
            recordFlag(playerId, playerName, worldName, x, y, z,
                    "ore-rate", count + " " + oreName + " in window",
                    config.getWeightOreRate(), config);
        }
    }

    public double getScore(UUID playerId) {
        if (playerId == null) return 0.0;
        return scores.getOrDefault(playerId, 0.0);
    }

    public int getViolationCount(UUID playerId) {
        Deque<ViolationRecord> deque = violations.get(playerId);
        if (deque == null) return 0;
        synchronized (deque) {
            return deque.size();
        }
    }

    public List<ViolationRecord> getViolations(UUID playerId) {
        Deque<ViolationRecord> deque = violations.get(playerId);
        if (deque == null) return Collections.emptyList();
        synchronized (deque) {
            return new ArrayList<ViolationRecord>(deque);
        }
    }

    public int clearPlayer(UUID playerId) {
        if (playerId == null) return 0;
        scores.remove(playerId);
        mineStats.remove(playerId);
        diamondRates.remove(playerId);
        debrisRates.remove(playerId);
        emeraldRates.remove(playerId);
        String prefix = playerId.toString() + ":";
        lastAlertSentMs.keySet().removeIf(k -> k.startsWith(prefix));
        Deque<ViolationRecord> deque = violations.remove(playerId);
        if (deque == null) return 0;
        synchronized (deque) {
            return deque.size();
        }
    }

    public void clearAll() {
        scores.clear();
        violations.clear();
        mineStats.clear();
        diamondRates.clear();
        debrisRates.clear();
        emeraldRates.clear();
        lastAlertSentMs.clear();
    }

    /**
     * Immutable record of a single recorded violation with teleport coordinates.
     */
    public static final class ViolationRecord {
        public final UUID playerId;
        public final String playerName;
        public final String worldName;
        public final int x;
        public final int y;
        public final int z;
        public final String check;
        public final String detail;
        public final double addedScore;
        public final double totalScore;
        public final long timestampMs;

        public ViolationRecord(UUID playerId, String playerName, String worldName,
                               int x, int y, int z, String check, String detail,
                               double addedScore, double totalScore, long timestampMs) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.worldName = worldName;
            this.x = x;
            this.y = y;
            this.z = z;
            this.check = check;
            this.detail = detail;
            this.addedScore = addedScore;
            this.totalScore = totalScore;
            this.timestampMs = timestampMs;
        }
    }

    /**
     * Rolling binomial ore-ratio z-score calculator.
     */
    public static final class RollingMineStats {
        private static final double BASELINE_ORE_PROB = 0.015;

        private final boolean[] window;
        private int cursor = 0;
        private int count = 0;
        private int ores = 0;

        public RollingMineStats(int capacity) {
            this.window = new boolean[Math.max(10, capacity)];
        }

        public synchronized double record(boolean isOre, int minSamples) {
            if (count == window.length) {
                if (window[cursor]) ores--;
            } else {
                count++;
            }
            window[cursor] = isOre;
            if (isOre) ores++;
            cursor = (cursor + 1) % window.length;

            if (count < minSamples) return 0.0;
            double expected = count * BASELINE_ORE_PROB;
            double stdDev = Math.sqrt(count * BASELINE_ORE_PROB * (1.0 - BASELINE_ORE_PROB));
            if (stdDev <= 0.0) return 0.0;
            return (ores - expected) / stdDev;
        }
    }

    /**
     * Sliding-window event counter for rate alerts.
     */
    public static final class RateWindow {
        private final Deque<Long> timestamps = new ArrayDeque<Long>();

        public synchronized int addAndCount(long nowMs, long windowMs) {
            timestamps.addLast(nowMs);
            long cutoff = nowMs - windowMs;
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) {
                timestamps.removeFirst();
            }
            return timestamps.size();
        }
    }
}
