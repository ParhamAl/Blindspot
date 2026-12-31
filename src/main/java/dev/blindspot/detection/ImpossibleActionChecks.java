package dev.blindspot.detection;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.raycast.VoxelRaycaster;
import dev.blindspot.core.world.ChunkIndexManager;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Packet/interaction sanity checks for Freecam & ESP detection.
 * Strictly exempts Creative, Spectator, Flying, Bedrock (when configured),
 * and recent gamemode/teleport grace windows to guarantee zero false positives.
 */
public final class ImpossibleActionChecks {
    private final SuspicionTracker tracker;

    public ImpossibleActionChecks(SuspicionTracker tracker) {
        this.tracker = tracker;
    }

    public boolean checkBlockReach(Player player, PlayerState state, Block block, BlindspotConfig config) {
        return checkFreecamInteract(player, state, block, null, config,
                state.isInCreative() || state.isInSpectator() || state.isFlying());
    }

    public boolean checkFreecamInteract(Player player, PlayerState state, Block block,
                                        ChunkIndexManager indexManager, BlindspotConfig config,
                                        boolean exempt) {
        if (!config.isImpossibleActionsEnabled() || exempt || block == null) return false;
        if (state.isBedrock() && config.isBedrockSkipImpossible()) return false;

        Location eye = player.getEyeLocation();
        double dx = (block.getX() + 0.5) - eye.getX();
        double dy = (block.getY() + 0.5) - eye.getY();
        double dz = (block.getZ() + 0.5) - eye.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (dist > config.getMaxReachInteract()) {
            tracker.recordFlag(
                    player.getUniqueId(), player.getName(), block.getWorld().getName(),
                    block.getX(), block.getY(), block.getZ(),
                    "freecam-interact",
                    String.format("Out-of-body reach %.2f > %.2f", dist, config.getMaxReachInteract()),
                    35.0, config
            );
            return true;
        }

        if (indexManager != null && dist > 2.2
                && state.isChunkSent(block.getX() >> 4, block.getZ() >> 4)
                && isInteractableContainerOrSwitch(block.getType().name())) {
            VoxelRaycaster.OccluderLookup lookup = (bx, by, bz) ->
                    indexManager.isOccluder(block.getWorld().getUID(), bx, by, bz);
            if (!VoxelRaycaster.isBlockVisible(
                    eye.getX(), eye.getY(), eye.getZ(),
                    block.getX(), block.getY(), block.getZ(), lookup, 12)) {
                tracker.recordFlag(
                        player.getUniqueId(), player.getName(), block.getWorld().getName(),
                        block.getX(), block.getY(), block.getZ(),
                        "freecam-interact",
                        "Interacted with sealed block through wall",
                        35.0, config
                );
                return true;
            }
        }
        return false;
    }

    public boolean checkFreecamDigReach(Player player, PlayerState state,
                                        int x, int y, int z, BlindspotConfig config,
                                        boolean exempt) {
        if (!config.isImpossibleActionsEnabled() || exempt) return false;
        if (state.isBedrock() && config.isBedrockSkipImpossible()) return false;

        double dx = (x + 0.5) - state.getX();
        double dy = (y + 0.5) - state.getEyeY();
        double dz = (z + 0.5) - state.getZ();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (dist > config.getMaxReachInteract() + 0.5) {
            tracker.recordFlag(
                    player.getUniqueId(), player.getName(),
                    state.getWorldName() != null ? state.getWorldName() : "unknown",
                    x, y, z,
                    "freecam-dig",
                    String.format("Out-of-body dig reach %.2f", dist),
                    35.0, config
            );
            return true;
        }
        return false;
    }

    public boolean checkEspHiddenEntityInteract(Player player, PlayerState state,
                                                int entityId, BlindspotConfig config,
                                                boolean exempt) {
        if (!config.isImpossibleActionsEnabled() || exempt) return false;
        if (state.isBedrock() && config.isBedrockSkipImpossible()) return false;

        PlayerState.EntityVisibility vis = state.getEntityVisibility().get(entityId);
        if (vis != null && vis.isHidden()) {
            tracker.recordFlag(
                    player.getUniqueId(), player.getName(),
                    state.getWorldName() != null ? state.getWorldName() : "unknown",
                    (int) state.getX(), (int) state.getY(), (int) state.getZ(),
                    "esp-interact",
                    "Interacted with Anti-ESP hidden entity #" + entityId,
                    35.0, config
            );
            return true;
        }
        return false;
    }

    private static boolean isInteractableContainerOrSwitch(String name) {
        return name.contains("CHEST") || name.contains("BARREL") || name.contains("SHULKER_BOX")
                || name.equals("HOPPER") || name.contains("FURNACE") || name.equals("SMOKER")
                || name.equals("DROPPER") || name.equals("DISPENSER") || name.equals("LEVER")
                || name.contains("BUTTON");
    }
}
