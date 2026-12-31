package dev.blindspot.detection;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Basic packet/interaction sanity checks.
 * Automatically skips Bedrock players (if configured) to prevent false positives.
 */
public final class ImpossibleActionChecks {
    private final SuspicionTracker tracker;

    public ImpossibleActionChecks(SuspicionTracker tracker) {
        this.tracker = tracker;
    }

    public boolean checkBlockReach(Player player, PlayerState state, Block block, BlindspotConfig config) {
        if (!config.isImpossibleActionsEnabled()) return false;
        if (state.isBedrock() && config.isBedrockSkipImpossible()) return false;
        if (state.isInCreative() || state.isInSpectator()) return false;

        Location eye = player.getEyeLocation();
        double dx = (block.getX() + 0.5) - eye.getX();
        double dy = (block.getY() + 0.5) - eye.getY();
        double dz = (block.getZ() + 0.5) - eye.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (dist > config.getMaxReachInteract()) {
            tracker.recordFlag(
                    player.getUniqueId(), player.getName(), block.getWorld().getName(),
                    block.getX(), block.getY(), block.getZ(),
                    "impossible-reach", String.format("Distance %.2f > %.2f", dist, config.getMaxReachInteract()),
                    10.0, config
            );
            return true;
        }
        return false;
    }
}
