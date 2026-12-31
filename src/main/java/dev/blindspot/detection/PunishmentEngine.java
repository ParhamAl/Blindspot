package dev.blindspot.detection;

import dev.blindspot.api.event.PunishmentEvent;
import dev.blindspot.compat.SchedulerBridge;
import dev.blindspot.config.BlindspotConfig;
import org.bukkit.Bukkit;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Staged automated punishment runner (OFF by default in detection.yml).
 * Always fires a cancellable {@link PunishmentEvent} before dispatching commands.
 */
public final class PunishmentEngine {
    private final SchedulerBridge scheduler;
    private final Set<String> triggeredStages = ConcurrentHashMap.newKeySet();

    public PunishmentEngine(SchedulerBridge scheduler) {
        this.scheduler = scheduler;
    }

    public void evaluate(UUID playerId, String playerName, double score, BlindspotConfig config) {
        if (!config.isPunishmentsEnabled()) return;

        for (BlindspotConfig.PunishmentStage stage : config.getPunishmentStages()) {
            if (score < stage.getThreshold()) continue;
            String key = playerId + ":" + stage.getThreshold();
            if (!triggeredStages.add(key)) continue;

            PunishmentEvent event = new PunishmentEvent(
                    playerId, playerName, score, stage.getThreshold(),
                    stage.getCommands(), !Bukkit.isPrimaryThread()
            );
            try {
                Bukkit.getPluginManager().callEvent(event);
            } catch (Throwable ignored) {
            }
            if (event.isCancelled()) continue;

            scheduler.runGlobal(() -> {
                for (String rawCmd : stage.getCommands()) {
                    String cmd = rawCmd.replace("%player%", playerName)
                            .replace("%score%", String.valueOf((int) Math.round(score)));
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                }
            });
        }
    }

    public void resetPlayer(UUID playerId) {
        String prefix = playerId + ":";
        triggeredStages.removeIf(k -> k.startsWith(prefix));
    }

    public void clearAll() {
        triggeredStages.clear();
    }
}
