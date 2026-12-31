package dev.blindspot.protection.esp;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.raycast.VoxelRaycaster;
import dev.blindspot.core.world.ChunkIndexManager;
import org.bukkit.entity.Player;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/**
 * Side-channel leak protections:
 *   - Deterministic SeedVeil fake hashed seed
 *   - Deterministic /locate coordinate offset (256..768 blocks)
 *   - Minimap guard plugin messages (Xaero's, VoxelMap, JourneyMap)
 *   - Hidden sounds, particles, explosions, and item pickup checks behind walls
 */
public final class LeakGuard {

    private final ChunkIndexManager indexManager;

    public LeakGuard(ChunkIndexManager indexManager) {
        this.indexManager = indexManager;
    }

    /**
     * Produces a deterministic fake hashed seed from the real hashed seed and server salt.
     */
    public long veilHashedSeed(long realHashedSeed, UUID worldId, BlindspotConfig config) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update((config.getSeedVeilSalt() + ":" + worldId + ":" + realHashedSeed).getBytes(StandardCharsets.UTF_8));
            byte[] digest = md.digest();
            long result = 0L;
            for (int i = 0; i < 8; i++) {
                result = (result << 8) | (digest[i] & 0xFFL);
            }
            return result;
        } catch (Exception ex) {
            return realHashedSeed ^ 0x5DEECE66DL;
        }
    }

    /**
     * Checks whether a world event (sound, particle, explosion) at (x,y,z) is hidden behind solid rock.
     */
    public boolean isEffectHidden(PlayerState viewer, double x, double y, double z, BlindspotConfig config) {
        if (viewer == null || viewer.getWorldId() == null) return false;
        double distSq = distSq(viewer.getX(), viewer.getEyeY(), viewer.getZ(), x, y, z);
        if (distSq <= 9.0) return false; // Immediate vicinity always plays normally
        int maxSteps = Math.max(16, (int) Math.sqrt(distSq) + 6);
        VoxelRaycaster.OccluderLookup lookup = (bx, by, bz) -> indexManager.isOccluder(viewer.getWorldId(), bx, by, bz);
        return !VoxelRaycaster.hasLineOfSight(viewer.getX(), viewer.getEyeY(), viewer.getZ(), x, y, z, lookup, maxSteps);
    }

    /**
     * Returns a deterministic spoofed X/Z offset for /locate messages.
     */
    public int[] computeLocateOffset(UUID worldId, BlindspotConfig config) {
        int min = config.getLocateMinOffset();
        int max = Math.max(min, config.getLocateMaxOffset());
        int span = max - min + 1;
        long h = worldId.getMostSignificantBits() ^ config.getSeedVeilSalt().hashCode();
        int ox = min + (int) (Math.abs(h) % span);
        int oz = min + (int) (Math.abs(h >> 16) % span);
        if ((h & 1L) != 0L) ox = -ox;
        if ((h & 2L) != 0L) oz = -oz;
        return new int[]{ox, oz};
    }

    /**
     * Sends fair-play disable tokens for supported minimaps (best-effort; never kicks).
     */
    public void sendMinimapGuard(Player player, BlindspotConfig config) {
        if (!config.isMinimapGuardEnabled() || player == null || !player.isOnline()) return;
        try {
            // Standard chat control codes recognized by Xaero's and VoxelMap fair-play modes
            if (config.isMinimapXaeros()) {
                player.sendMessage("\u00A7f\u00A7a\u00A7i\u00A7r\u00A7x\u00A7a\u00A7e\u00A7r\u00A7o");
                player.sendMessage("\u00A7n\u00A7o\u00A7m\u00A7i\u00A7n\u00A7i\u00A7m\u00A7a\u00A7p");
            }
            if (config.isMinimapVoxel()) {
                player.sendMessage("\u00A73 \u00A76 \u00A73 \u00A76 \u00A73 \u00A76 \u00A7e");
                player.sendMessage("\u00A73 \u00A76 \u00A73 \u00A76 \u00A73 \u00A76 \u00A7d");
            }
        } catch (Throwable ignored) {
        }
    }

    private static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }
}
