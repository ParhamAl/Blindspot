package dev.blindspot.compat;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import org.bukkit.Bukkit;

/**
 * Protocol & server-software capability detector across 1.16 - 1.21+.
 */
public final class VersionBridge {

    private final ServerVersion serverVersion;
    private final ClientVersion clientVersion;
    private final boolean folia;
    private final boolean paper;

    public VersionBridge() {
        ServerVersion sv = ServerVersion.V_1_16_5;
        try {
            if (PacketEvents.getAPI() != null && PacketEvents.getAPI().getServerManager() != null) {
                sv = PacketEvents.getAPI().getServerManager().getVersion();
            }
        } catch (Throwable ignored) {
        }
        this.serverVersion = sv;
        this.clientVersion = sv.toClientVersion();
        this.folia = classExists("io.papermc.paper.threadedregions.RegionizedServer");
        this.paper = folia || classExists("com.destroystokyo.paper.PaperConfig")
                || classExists("io.papermc.paper.configuration.Configuration");
    }

    public ServerVersion getServerVersion() {
        return serverVersion;
    }

    public ClientVersion getClientVersion() {
        return clientVersion;
    }

    public boolean isFolia() {
        return folia;
    }

    public boolean isPaper() {
        return paper;
    }

    public boolean isAtLeast(ServerVersion min) {
        return serverVersion.isNewerThanOrEquals(min);
    }

    public boolean supportsHashedSeed() {
        // Hashed seed is present in 1.15+ login/respawn packets.
        return serverVersion.isNewerThanOrEquals(ServerVersion.V_1_15);
    }

    public boolean supportsNegativeWorldHeight() {
        return serverVersion.isNewerThanOrEquals(ServerVersion.V_1_17);
    }

    public boolean supportsDeepslate() {
        return serverVersion.isNewerThanOrEquals(ServerVersion.V_1_17);
    }

    public boolean supportsDarknessEffect() {
        return serverVersion.isNewerThanOrEquals(ServerVersion.V_1_19);
    }

    public String getServerSoftwareName() {
        if (folia) return "Folia";
        String name = Bukkit.getName();
        return name != null ? name : "Bukkit/Spigot";
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }
}
