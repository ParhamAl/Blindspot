package dev.blindspot.core.thread;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dedicated daemon thread pools for raycasting & chunk masking.
 * Keeps both the main/region thread and Netty event-loop threads responsive.
 */
public final class WorkerPool {
    private final ExecutorService raycastPool;
    private final ExecutorService chunkPool;
    private final int raycastThreads;
    private final int chunkThreads;

    public WorkerPool(int raycastThreads, int chunkThreads) {
        this.raycastThreads = Math.max(1, raycastThreads);
        this.chunkThreads = Math.max(1, chunkThreads);
        this.raycastPool = Executors.newFixedThreadPool(this.raycastThreads, namedFactory("Blindspot-Raycast-"));
        this.chunkPool = Executors.newFixedThreadPool(this.chunkThreads, namedFactory("Blindspot-Chunk-"));
    }

    public void submitRaycast(Runnable task) {
        if (!raycastPool.isShutdown()) {
            raycastPool.execute(task);
        }
    }

    public void submitChunk(Runnable task) {
        if (!chunkPool.isShutdown()) {
            chunkPool.execute(task);
        }
    }

    public int getRaycastThreads() {
        return raycastThreads;
    }

    public int getChunkThreads() {
        return chunkThreads;
    }

    public void shutdown() {
        raycastPool.shutdownNow();
        chunkPool.shutdownNow();
        try {
            raycastPool.awaitTermination(2, TimeUnit.SECONDS);
            chunkPool.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    private static ThreadFactory namedFactory(final String prefix) {
        final AtomicInteger counter = new AtomicInteger(1);
        return new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, prefix + counter.getAndIncrement());
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY - 1);
                return t;
            }
        };
    }
}
