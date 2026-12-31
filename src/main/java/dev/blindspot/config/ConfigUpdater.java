package dev.blindspot.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/**
 * Safely saves and loads YAML configs without crashing on syntax errors
 * (keeps the previous active config in memory if a reload fails).
 */
public final class ConfigUpdater {

    private ConfigUpdater() {
    }

    public static FileConfiguration loadOrSave(JavaPlugin plugin, String resourcePath) {
        File dataFolder = plugin.getDataFolder();
        File target = new File(dataFolder, resourcePath);
        if (!target.exists()) {
            File parent = target.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                plugin.getLogger().warning("Could not create directory: " + parent.getAbsolutePath());
            }
            plugin.saveResource(resourcePath, false);
        }

        YamlConfiguration loaded = new YamlConfiguration();
        try {
            loaded.load(target);
        } catch (Exception ex) {
            plugin.getLogger().log(Level.SEVERE, "Invalid YAML in " + resourcePath + ": " + ex.getMessage());
            throw new IllegalStateException("Invalid YAML in " + resourcePath, ex);
        }

        InputStream defaultsStream = plugin.getResource(resourcePath);
        if (defaultsStream != null) {
            try (InputStreamReader reader = new InputStreamReader(defaultsStream, StandardCharsets.UTF_8)) {
                YamlConfiguration defaults = YamlConfiguration.loadConfiguration(reader);
                loaded.setDefaults(defaults);
                loaded.options().copyDefaults(true);
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to merge defaults for " + resourcePath, ex);
            }
        }

        return loaded;
    }
}
