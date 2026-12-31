package dev.blindspot.protection.freecam;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import dev.blindspot.config.BlindspotConfig;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Generates an optional Shader Blackout resource pack zip and optionally hosts it
 * through a lightweight embedded HTTP server (OFF by default).
 * Compatible pack zip can also be merged manually into Nexo / Oraxen / ItemsAdder / CraftEngine.
 */
public final class ShaderPackServer {
    private final File packFile;
    private final Logger logger;
    private HttpServer server;
    private volatile byte[] sha1Hash;
    private volatile String activeUrl;

    public ShaderPackServer(File dataFolder, Logger logger) {
        this.packFile = new File(dataFolder, "resourcepack/blindspot-blackout.zip");
        this.logger = logger;
    }

    public void start(BlindspotConfig config) {
        stop();
        if (!config.isShaderBlackoutEnabled()) return;

        if (config.isShaderGenerateZip()) {
            try {
                generatePackZip(config.getShaderWarningText());
                computeSha1();
                logger.info("Generated Shader Blackout resource pack at: " + packFile.getAbsolutePath());
            } catch (Exception ex) {
                logger.log(Level.WARNING, "Failed to generate Shader Blackout pack", ex);
                return;
            }
        }

        if (config.isShaderHttpEnabled() && packFile.exists()) {
            try {
                InetSocketAddress addr = new InetSocketAddress(config.getShaderHttpBind(), config.getShaderHttpPort());
                HttpServer http = HttpServer.create(addr, 0);
                http.createContext("/blindspot-blackout.zip", new HttpHandler() {
                    @Override
                    public void handle(HttpExchange exchange) throws IOException {
                        byte[] bytes = Files.readAllBytes(packFile.toPath());
                        exchange.getResponseHeaders().set("Content-Type", "application/zip");
                        exchange.sendResponseHeaders(200, bytes.length);
                        try (OutputStream os = exchange.getResponseBody()) {
                            os.write(bytes);
                        }
                    }
                });
                http.setExecutor(null);
                http.start();
                this.server = http;
                String pub = config.getShaderHttpPublicUrl();
                if (pub == null || pub.trim().isEmpty()) {
                    this.activeUrl = "http://" + config.getShaderHttpBind() + ":" + config.getShaderHttpPort()
                            + "/blindspot-blackout.zip";
                } else {
                    this.activeUrl = pub.trim();
                }
                logger.info("Shader Blackout HTTP server listening on " + activeUrl);
            } catch (IOException ex) {
                logger.log(Level.WARNING, "Failed to start Shader Blackout HTTP server", ex);
            }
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

    public String getActiveUrl() {
        return activeUrl;
    }

    public byte[] getSha1Hash() {
        return sha1Hash;
    }

    public File getPackFile() {
        return packFile;
    }

    private void generatePackZip(String warningText) throws IOException {
        File parent = packFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        String mcmeta = "{\n"
                + "  \"pack\": {\n"
                + "    \"pack_format\": 34,\n"
                + "    \"supported_formats\": { \"min_inclusive\": 15, \"max_inclusive\": 64 },\n"
                + "    \"description\": \"Blindspot Shader Blackout - " + escapeJson(warningText) + "\"\n"
                + "  }\n"
                + "}\n";

        String readme = "Blindspot Shader Blackout Resource Pack\n"
                + "Warning text: " + warningText + "\n"
                + "Merge assets/minecraft/shaders/core/ into Nexo, Oraxen, ItemsAdder or CraftEngine if desired.\n";

        // Minimal valid core shader metadata file for custom blackout integration
        String shaderJson = "{\n"
                + "  \"blindspot\": {\n"
                + "    \"blackout_enabled\": true,\n"
                + "    \"warning_text\": \"" + escapeJson(warningText) + "\",\n"
                + "    \"activation_delay_seconds\": 0.2\n"
                + "  }\n"
                + "}\n";

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(packFile))) {
            putEntry(zos, "pack.mcmeta", mcmeta);
            putEntry(zos, "README.txt", readme);
            putEntry(zos, "assets/blindspot/blackout_config.json", shaderJson);
        }
    }

    private void computeSha1() throws Exception {
        byte[] data = Files.readAllBytes(packFile.toPath());
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        this.sha1Hash = md.digest(data);
    }

    private static void putEntry(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
