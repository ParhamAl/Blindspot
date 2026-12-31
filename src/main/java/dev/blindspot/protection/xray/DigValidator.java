package dev.blindspot.protection.xray;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.BlockPos;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.raycast.VoxelRaycaster;
import dev.blindspot.core.world.ChunkIndexManager;
import org.bukkit.entity.Player;

/**
 * Validates incoming dig packets on the connection thread against the real ChunkIndex.
 * Immediately reveals any falsely disguised block being dug to eliminate ghost-stone kicks.
 */
public final class DigValidator {
    private final ChunkIndexManager indexManager;
    private final XrayRevealEngine revealEngine;

    public DigValidator(ChunkIndexManager indexManager, XrayRevealEngine revealEngine) {
        this.indexManager = indexManager;
        this.revealEngine = revealEngine;
    }

    /**
     * @return true if the dig targeted a protected block that was still masked (possible ghost block or dig-without-LOS)
     */
    public boolean handleDigStart(Player player, PlayerState state, int x, int y, int z, BlindspotConfig config) {
        if (!config.isDigValidationEnabled() || player == null || state == null || state.getWorldId() == null) {
            return false;
        }

        // Only operate on chunks confirmed sent to this player
        if (!state.isChunkSent(x >> 4, z >> 4)) {
            return false;
        }

        long packed = BlockPos.pack(x, y, z);
        Integer realState = indexManager.getProtectedState(state.getWorldId(), x, y, z);
        if (realState == null) {
            return false;
        }

        boolean wasHidden = !state.isRevealed(packed);
        if (wasHidden && config.isDigAutoCorrect()) {
            revealEngine.revealSingleBlock(player, state, x, y, z, false);
        }

        // Check whether player actually had line-of-sight when starting the dig
        if (wasHidden && config.isCheckDigWithoutLos()) {
            VoxelRaycaster.OccluderLookup lookup = (bx, by, bz) ->
                    indexManager.isOccluder(state.getWorldId(), bx, by, bz);
            boolean hasLos = VoxelRaycaster.isBlockVisible(
                    state.getX(), state.getEyeY(), state.getZ(), x, y, z, lookup, 12);
            return !hasLos;
        }
        return false;
    }
}
