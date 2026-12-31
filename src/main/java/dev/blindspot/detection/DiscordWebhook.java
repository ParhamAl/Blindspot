package dev.blindspot.detection;

import dev.blindspot.config.BlindspotConfig;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Asynchronous Discord webhook sender that batches up to 10 embeds per request
 * and respects Discord rate limits without ever blocking server threads.
 */
public final class DiscordWebhook {
    private final Logger logger;
    private final BlockingQueue<SuspicionTracker.ViolationRecord> queue = new LinkedBlockingQueue<SuspicionTracker.ViolationRecord>(500);
    private ScheduledExecutorService executor;
    private volatile BlindspotConfig config;
    private volatile long rateLimitUntilMs = 0L;

    public DiscordWebhook(Logger logger) {
        this.logger = logger;
    }

    public void start(BlindspotConfig config) {
        this.config = config;
        stop();
        if (!config.isDiscordEnabled() || config.getDiscordWebhookUrl().trim().isEmpty()) {
            return;
        }
        this.executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Blindspot-Discord");
            t.setDaemon(true);
            return t;
        });
        this.executor.scheduleAtFixedRate(this::flushBatch, 3, 3, TimeUnit.SECONDS);
    }

    public void enqueue(SuspicionTracker.ViolationRecord record, String level, BlindspotConfig cfg) {
        if (!cfg.isDiscordEnabled() || cfg.getDiscordWebhookUrl().trim().isEmpty()) return;
        if (cfg.levelSeverity(level) < cfg.levelSeverity(cfg.getDiscordMinLevel())) return;
        queue.offer(record);
    }

    public void stop() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        queue.clear();
    }

    private void flushBatch() {
        BlindspotConfig cfg = this.config;
        if (cfg == null || !cfg.isDiscordEnabled()) return;
        String urlStr = cfg.getDiscordWebhookUrl().trim();
        if (urlStr.isEmpty() || System.currentTimeMillis() < rateLimitUntilMs) return;

        List<SuspicionTracker.ViolationRecord> batch = new ArrayList<SuspicionTracker.ViolationRecord>(10);
        queue.drainTo(batch, 10);
        if (batch.isEmpty()) return;

        String payload = buildPayload(cfg.getDiscordUsername(), batch);
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
            }
            int code = conn.getResponseCode();
            if (code == 429) {
                rateLimitUntilMs = System.currentTimeMillis() + 5000L;
            }
        } catch (Exception ex) {
            if (cfg.isDebug()) {
                logger.warning("Discord webhook error: " + ex.getMessage());
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String buildPayload(String username, List<SuspicionTracker.ViolationRecord> records) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"username\":\"").append(escape(username)).append("\",\"embeds\":[");
        for (int i = 0; i < records.size(); i++) {
            SuspicionTracker.ViolationRecord r = records.get(i);
            if (i > 0) sb.append(',');
            int color = r.totalScore >= 100 ? 15158332 : (r.totalScore >= 60 ? 15105570 : 16776960);
            sb.append("{\"title\":\"").append(escape(r.playerName + " - " + r.check)).append("\",")
                    .append("\"color\":").append(color).append(",")
                    .append("\"description\":\"").append(escape(
                            r.detail + "\\nWorld: " + r.worldName
                                    + " (" + r.x + ", " + r.y + ", " + r.z + ")"
                                    + "\\nScore: " + String.format("%.1f", r.totalScore)
                    )).append("\"}");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}
