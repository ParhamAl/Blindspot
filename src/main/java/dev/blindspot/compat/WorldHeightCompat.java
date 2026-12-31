package dev.blindspot.compat;

import org.bukkit.World;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dynamic world height resolver supporting Minecraft 1.16 (0..256)
 * through 1.17 - 1.21+ (-64..320 or custom data-pack heights).
 */
public final class WorldHeightCompat {
    private static final Method GET_MIN_HEIGHT;
    private static final Map<UUID, int[]> CACHE = new ConcurrentHashMap<UUID, int[]>();

    static {
        Method m = null;
        try {
            m = World.class.getMethod("getMinHeight");
        } catch (NoSuchMethodException ignored) {
            // Minecraft 1.16.x does not have World#getMinHeight; always 0.
        }
        GET_MIN_HEIGHT = m;
    }

    private WorldHeightCompat() {
    }

    public static int getMinHeight(World world) {
        if (world == null) return 0;
        int[] cached = CACHE.get(world.getUID());
        if (cached != null) return cached[0];
        return computeAndCache(world)[0];
    }

    public static int getMaxHeight(World world) {
        if (world == null) return 256;
        int[] cached = CACHE.get(world.getUID());
        if (cached != null) return cached[1];
        return computeAndCache(world)[1];
    }

    public static void invalidate(UUID worldId) {
        CACHE.remove(worldId);
    }

    public static void clear() {
        CACHE.clear();
    }

    private static int[] computeAndCache(World world) {
        int min = 0;
        if (GET_MIN_HEIGHT != null) {
            try {
                Object result = GET_MIN_HEIGHT.invoke(world);
                if (result instanceof Integer) {
                    min = (Integer) result;
                }
            } catch (Exception ignored) {
                min = 0;
            }
        }
        int max = world.getMaxHeight();
        int[] pair = new int[]{min, max};
        CACHE.put(world.getUID(), pair);
        return pair;
    }
}
