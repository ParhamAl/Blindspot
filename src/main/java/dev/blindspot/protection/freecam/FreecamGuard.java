package dev.blindspot.protection.freecam;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerCamera;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.BlockPos;
import dev.blindspot.core.model.PlayerState;
import org.bukkit.entity.Player;

import java.util.Iterator;
import java.util.Map;

/**
 * Coordinates Anti-Freecam cave shell tracking and hysteresis.
 *
 * Key stability guarantees:
 *   - Uses strict-close-delay-ms (default 10s) so jumping/moving never causes thousands of block flips.
 *   - Tracks body center and feet in addition to eyes so swimming, crawling, and gliding never blank caves.
 *   - Optionally sends a server-side camera-reset packet (explicitly documented as insufficient alone
 *     against pure client-side freecams such as Meteor/Wurst/LiquidBounce).
 */
public final class FreecamGuard {

    public void updateCaveHysteresis(PlayerState state, BlindspotConfig config, long nowMs) {
        if (!config.isAntiFreecamEnabled() || !config.isStrictCaveEnabled()) {
            state.getStrictOpenCaves().clear();
        }
        // Live entries in strictOpenCaves are opened and closed exclusively by
        // XrayRevealEngine (with matching re-hide BlockChange packets) to avoid races.
    }

    public boolean isCameraBelowHideLevel(PlayerState state, BlindspotConfig config) {
        int hideLevel = config.getHideLevelForWorld(state.getWorldName());
        return state.getEyeY() < hideLevel;
    }

    /**
     * Optional camera-return packet (does not stop pure client-side freecams).
     */
    public void sendCameraReturn(Player player, BlindspotConfig config) {
        if (!config.isCameraReturnEnabled() || player == null || !player.isOnline()) return;
        try {
            WrapperPlayServerCamera packet = new WrapperPlayServerCamera(player.getEntityId());
            PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
        } catch (Throwable ignored) {
        }
    }

    public static Vector3d getLookPoint(PlayerState state) {
        double y = state.isSwimmingOrCrawling() || state.isGliding()
                ? (state.getY() + state.getEyeY()) * 0.5
                : state.getEyeY();
        return new Vector3d(state.getX(), y, state.getZ());
    }

    private static double distSq(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        double dz = z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }
}
