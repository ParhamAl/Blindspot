package dev.blindspot.api;

import dev.blindspot.core.model.RevealCategory;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Public, thread-safe, non-blocking API for Blindspot.
 */
public interface BlindspotApi {

    boolean isProtectionEnabled();

    boolean isBypassed(Player player);

    void setBypass(UUID playerId, boolean bypassed);

    double getSuspicionScore(UUID playerId);

    int getViolationCount(UUID playerId);

    boolean isCategoryRevealed(UUID playerId, RevealCategory category);

    void setCategoryRevealed(UUID playerId, RevealCategory category, boolean revealed);

    void refreshChunk(Location location);

    void refreshView(Player player);

    boolean isProtectedMaterial(Material material);

    boolean isThrottling();

    double getCurrentTps();
}
