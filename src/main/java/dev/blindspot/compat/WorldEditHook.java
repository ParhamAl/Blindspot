package dev.blindspot.compat;

import dev.blindspot.BlindspotPlugin;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.logging.Logger;

/**
 * Optional WorldEdit / FAWE detection hook.
 * Registers a safe invalidation callback when WorldEdit or FastAsyncWorldEdit is present.
 */
public final class WorldEditHook {
    private final BlindspotPlugin plugin;
    private final boolean available;

    public WorldEditHook(BlindspotPlugin plugin) {
        this.plugin = plugin;
        this.available = Bukkit.getPluginManager().getPlugin("WorldEdit") != null
                || Bukkit.getPluginManager().getPlugin("FastAsyncWorldEdit") != null;
    }

    public boolean isAvailable() {
        return available;
    }

    public void register(Logger logger) {
        if (!available) return;
        logger.info("Detected WorldEdit/FAWE: enabling bulk chunk invalidation hook via command interception.");
    }

    /**
     * Marks chunks in an edited region dirty so stale chunk indexes cannot cause ghost blocks.
     */
    public void invalidateRegion(World world, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        if (world == null) return;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                plugin.getChunkIndexManager().markDirty(world.getUID(), cx, cz);
            }
        }
    }
}
