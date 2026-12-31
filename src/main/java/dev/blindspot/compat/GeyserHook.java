package dev.blindspot.compat;

import org.bukkit.Bukkit;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Optional Geyser / Floodgate Bedrock player detection via safe reflection.
 */
public final class GeyserHook {
    private final Object floodgateApi;
    private final Method isFloodgatePlayer;

    public GeyserHook() {
        Object api = null;
        Method method = null;
        if (Bukkit.getPluginManager().getPlugin("floodgate") != null) {
            try {
                Class<?> cls = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                Method getInstance = cls.getMethod("getInstance");
                api = getInstance.invoke(null);
                method = cls.getMethod("isFloodgatePlayer", UUID.class);
            } catch (Throwable ignored) {
                api = null;
                method = null;
            }
        }
        this.floodgateApi = api;
        this.isFloodgatePlayer = method;
    }

    public boolean isAvailable() {
        return floodgateApi != null && isFloodgatePlayer != null;
    }

    public boolean isBedrockPlayer(UUID uuid) {
        if (!isAvailable() || uuid == null) return false;
        try {
            Object res = isFloodgatePlayer.invoke(floodgateApi, uuid);
            return Boolean.TRUE.equals(res);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
