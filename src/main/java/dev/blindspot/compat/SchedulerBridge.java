package dev.blindspot.compat;

import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.impl.PlatformScheduler;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.TimeUnit;

/**
 * Unified scheduler abstraction backed by FoliaLib.
 * Works identically on Folia, Paper, Purpur, Leaf, Spigot, and Bukkit.
 */
public final class SchedulerBridge {
    private final FoliaLib foliaLib;
    private final PlatformScheduler scheduler;

    public SchedulerBridge(JavaPlugin plugin) {
        this.foliaLib = new FoliaLib(plugin);
        this.scheduler = foliaLib.getScheduler();
    }

    public boolean isFolia() {
        return foliaLib.isFolia();
    }

    public void runAsync(Runnable task) {
        scheduler.runAsync(w -> task.run());
    }

    public void runAsyncLater(Runnable task, long delayMs) {
        scheduler.runLaterAsync(w -> task.run(), delayMs, TimeUnit.MILLISECONDS);
    }

    public void runAsyncTimer(Runnable task, long initialDelayMs, long periodMs) {
        scheduler.runTimerAsync(w -> task.run(), initialDelayMs, periodMs, TimeUnit.MILLISECONDS);
    }

    public void runGlobalTimer(Runnable task, long initialDelayTicks, long periodTicks) {
        scheduler.runTimer(w -> task.run(), initialDelayTicks, periodTicks);
    }

    public void runGlobal(Runnable task) {
        scheduler.runNextTick(w -> task.run());
    }

    public void runAtLocation(Location location, Runnable task) {
        if (location == null || location.getWorld() == null) {
            runGlobal(task);
            return;
        }
        scheduler.runAtLocation(location, w -> task.run());
    }

    public void runForEntity(Entity entity, Runnable task) {
        if (entity == null) return;
        scheduler.runAtEntity(entity, w -> task.run());
    }

    public void cancelAll() {
        try {
            scheduler.cancelAllTasks();
        } catch (Throwable ignored) {
        }
    }
}
