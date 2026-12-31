package dev.blindspot.detection;

import dev.blindspot.compat.SchedulerBridge;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Inspects client brand channel strings and stores recent detection verdicts.
 * Note: client brands can be spoofed by hacked clients, so this is one signal among many.
 */
public final class ClientBrandChecker {
    private final SuspicionTracker tracker;
    private final SchedulerBridge scheduler;
    private final List<ClientDetection> recentDetections = new CopyOnWriteArrayList<ClientDetection>();

    public ClientBrandChecker(SuspicionTracker tracker, SchedulerBridge scheduler) {
        this.tracker = tracker;
        this.scheduler = scheduler;
    }

    public void handleBrand(Player player, PlayerState state, String rawBrand, BlindspotConfig config) {
        if (player == null || state == null || rawBrand == null) return;
        String clean = rawBrand.trim();
        if (clean.isEmpty()) clean = "unknown";
        String lower = clean.toLowerCase(Locale.ROOT);
        state.setClientBrand(clean);

        boolean blacklisted = false;
        for (String term : config.getClientBrandBlacklist()) {
            if (lower.contains(term)) {
                blacklisted = true;
                break;
            }
        }

        String verdict;
        if (blacklisted) {
            verdict = "cheat client";
        } else if (lower.equals("vanilla")) {
            verdict = "clean";
        } else if (lower.contains("fabric") || lower.contains("forge") || lower.contains("neoforge") || lower.contains("quilt")) {
            verdict = "modded";
        } else {
            verdict = "suspect";
        }
        state.setClientVerdict(verdict);

        addRecent(new ClientDetection(player.getName(), clean, verdict, System.currentTimeMillis()));

        if (blacklisted && !state.hasDetectionsBypassPerm()) {
            tracker.recordFlag(
                    player.getUniqueId(), player.getName(),
                    state.getWorldName() != null ? state.getWorldName() : "unknown",
                    (int) state.getX(), (int) state.getY(), (int) state.getZ(),
                    "client-brand", "Blacklisted brand: " + clean,
                    config.getWeightClientBrand(), config
            );
            if ("KICK".equalsIgnoreCase(config.getClientBrandAction())) {
                final String kickBrand = clean;
                scheduler.runForEntity(player, () -> {
                    if (player.isOnline()) {
                        player.kickPlayer("Disallowed client modification detected: " + kickBrand);
                    }
                });
            }
        }
    }

    /**
     * Checks plugin-message REGISTER channels for explicit blacklisted cheat client mod IDs
     * without flagging legitimate mods (Fabric, Sodium, Iris, Xaero, Voicechat, etc.).
     */
    public void handleRegisterChannels(Player player, PlayerState state, String rawPayload,
                                       BlindspotConfig config, boolean exempt) {
        if (player == null || state == null || rawPayload == null || exempt) return;
        if (!config.isClientBrandEnabled()) return;
        String[] channels = rawPayload.split("\\x00");
        for (String ch : channels) {
            String lower = ch.trim().toLowerCase(Locale.ROOT);
            if (lower.isEmpty()) continue;
            for (String term : config.getClientBrandBlacklist()) {
                if (term.length() < 4) continue;
                if (lower.equals(term) || lower.startsWith(term + ":") || lower.endsWith(":" + term)
                        || lower.contains("/" + term) || lower.contains(term + "/")) {
                    addRecent(new ClientDetection(player.getName(), "channel:" + lower, "cheat client",
                            System.currentTimeMillis()));
                    tracker.recordFlag(
                            player.getUniqueId(), player.getName(),
                            state.getWorldName() != null ? state.getWorldName() : "unknown",
                            (int) state.getX(), (int) state.getY(), (int) state.getZ(),
                            "client-mod", "Blacklisted channel: " + lower,
                            config.getWeightClientBrand(), config
                    );
                    return;
                }
            }
        }
    }

    private void addRecent(ClientDetection entry) {
        recentDetections.add(0, entry);
        while (recentDetections.size() > 50) {
            recentDetections.remove(recentDetections.size() - 1);
        }
    }

    public List<ClientDetection> getRecentDetections() {
        return Collections.unmodifiableList(new ArrayList<ClientDetection>(recentDetections));
    }

    public static final class ClientDetection {
        public final String playerName;
        public final String brand;
        public final String verdict;
        public final long timestampMs;

        public ClientDetection(String playerName, String brand, String verdict, long timestampMs) {
            this.playerName = playerName;
            this.brand = brand;
            this.verdict = verdict;
            this.timestampMs = timestampMs;
        }
    }
}
