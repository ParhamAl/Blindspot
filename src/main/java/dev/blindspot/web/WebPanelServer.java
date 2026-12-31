package dev.blindspot.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import dev.blindspot.BlindspotPlugin;
import dev.blindspot.config.BlindspotConfig;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Optional lightweight, token-authenticated status web panel (OFF by default).
 * Binds to 127.0.0.1 by default for security.
 */
public final class WebPanelServer {
    private final BlindspotPlugin plugin;
    private final Logger logger;
    private HttpServer server;
    private volatile String token = "";
    private volatile String url = "";

    public WebPanelServer(BlindspotPlugin plugin, Logger logger) {
        this.plugin = plugin;
        this.logger = logger;
    }

    public void start(BlindspotConfig config) {
        stop();
        if (!config.isWebPanelEnabled()) return;

        String configured = config.getWebPanelToken();
        this.token = (configured != null && !configured.trim().isEmpty()) ? configured.trim() : generateToken();

        try {
            InetSocketAddress addr = new InetSocketAddress(config.getWebPanelBind(), config.getWebPanelPort());
            HttpServer http = HttpServer.create(addr, 0);
            http.createContext("/api/status", new StatusHandler());
            http.createContext("/", new DashboardHandler());
            http.setExecutor(null);
            http.start();
            this.server = http;
            this.url = "http://" + config.getWebPanelBind() + ":" + config.getWebPanelPort() + "/?token=" + token;
            logger.info("Blindspot Web Panel started on http://" + config.getWebPanelBind() + ":" + config.getWebPanelPort());
        } catch (IOException ex) {
            logger.log(Level.WARNING, "Failed to start Web Panel", ex);
        }
    }

    public void stop() {
        if (server != null) {
            try {
                server.stop(0);
            } catch (Throwable ignored) {
            }
            server = null;
        }
    }

    public boolean isRunning() {
        return server != null;
    }

    public String getToken() {
        return token;
    }

    public String getUrl() {
        return url;
    }

    private boolean isAuthorized(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("X-Blindspot-Token");
        if (token.equals(header)) return true;
        String query = exchange.getRequestURI().getQuery();
        if (query != null && query.contains("token=" + token)) return true;
        return false;
    }

    private final class StatusHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, "application/json", "{\"error\":\"unauthorized\"}");
                return;
            }
            String json = "{"
                    + "\"enabled\":" + plugin.isRuntimeEnabled() + ","
                    + "\"version\":\"" + plugin.getDescription().getVersion() + "\","
                    + "\"server\":\"" + plugin.getVersionBridge().getServerSoftwareName() + "\","
                    + "\"mcVersion\":\"" + plugin.getVersionBridge().getServerVersion().name() + "\","
                    + "\"tps\":" + String.format("%.2f", plugin.getTpsGovernor().getCurrentTps()) + ","
                    + "\"throttling\":" + plugin.getTpsGovernor().isThrottling() + ","
                    + "\"indexedChunks\":" + plugin.getChunkIndexManager().getIndexedChunkCount() + ","
                    + "\"protectedBlocks\":" + plugin.getChunkIndexManager().getTotalProtectedBlocks() + ","
                    + "\"decoys\":" + plugin.getDecoyManager().getTotalDecoys()
                    + "}";
            send(exchange, 200, "application/json", json);
        }
    }

    private final class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!isAuthorized(exchange)) {
                send(exchange, 401, "text/html; charset=utf-8", "<h1>401 Unauthorized</h1><p>Provide ?token=...</p>");
                return;
            }
            String html = "<!doctype html><html><head><meta charset='utf-8'><title>Blindspot Panel</title>"
                    + "<style>body{font-family:sans-serif;background:#0f172a;color:#e2e8f0;padding:24px}"
                    + ".card{background:#1e293b;border-radius:10px;padding:16px;max-width:520px}</style></head><body>"
                    + "<div class='card'><h2>Blindspot Status</h2>"
                    + "<p>Enabled: <b>" + plugin.isRuntimeEnabled() + "</b></p>"
                    + "<p>Server: <b>" + plugin.getVersionBridge().getServerSoftwareName()
                    + " (" + plugin.getVersionBridge().getServerVersion().name() + ")</b></p>"
                    + "<p>TPS: <b>" + String.format("%.2f", plugin.getTpsGovernor().getCurrentTps()) + "</b></p>"
                    + "<p>Indexed chunks: <b>" + plugin.getChunkIndexManager().getIndexedChunkCount() + "</b></p>"
                    + "<p>Protected blocks: <b>" + plugin.getChunkIndexManager().getTotalProtectedBlocks() + "</b></p>"
                    + "<p>Active decoys: <b>" + plugin.getDecoyManager().getTotalDecoys() + "</b></p>"
                    + "</div></body></html>";
            send(exchange, 200, "text/html; charset=utf-8", html);
        }
    }

    private static void send(HttpExchange exchange, int code, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String generateToken() {
        String chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        SecureRandom rng = new SecureRandom();
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < 32; i++) {
            sb.append(chars.charAt(rng.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
