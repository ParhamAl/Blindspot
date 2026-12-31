package dev.blindspot.compat;

import dev.blindspot.BlindspotPlugin;
import dev.blindspot.detection.SuspicionTracker;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

/**
 * Optional PlaceholderAPI integration:
 *   %blindspot_score%, %blindspot_score_int%, %blindspot_level%,
 *   %blindspot_violations%, %blindspot_alerts%, %blindspot_tps%
 */
public final class PlaceholderHook extends PlaceholderExpansion {
    private final BlindspotPlugin plugin;

    public PlaceholderHook(BlindspotPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "blindspot";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Blindspot Contributors";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if ("tps".equalsIgnoreCase(params)) {
            return String.format("%.2f", plugin.getTpsGovernor().getCurrentTps());
        }
        if (player == null) return "";
        SuspicionTracker tracker = plugin.getSuspicionTracker();
        String p = params.toLowerCase();
        if ("score".equals(p)) {
            return String.format("%.1f", tracker.getScore(player.getUniqueId()));
        }
        if ("score_int".equals(p)) {
            return String.valueOf((int) Math.round(tracker.getScore(player.getUniqueId())));
        }
        if ("level".equals(p) || "confidence".equals(p)) {
            return plugin.getActiveConfig().classifyLevel(tracker.getScore(player.getUniqueId()));
        }
        if ("violations".equals(p)) {
            return String.valueOf(tracker.getViolationCount(player.getUniqueId()));
        }
        if ("alerts".equals(p)) {
            dev.blindspot.core.model.PlayerState state = plugin.getPlayerState(player.getUniqueId());
            return state != null && state.isAlertsEnabled() ? "on" : "off";
        }
        return null;
    }
}
