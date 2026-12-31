package dev.blindspot.config;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.List;

/**
 * Multi-language message manager (supports built-in en/fa or custom files).
 */
public final class MessageManager {
    private final JavaPlugin plugin;
    private volatile FileConfiguration messages;
    private volatile String prefix = "&8[&bBlindspot&8] &r";

    public MessageManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load(String language) {
        String lang = (language == null || language.trim().isEmpty()) ? "en" : language.trim().toLowerCase();
        String path = "messages/" + lang + ".yml";
        if (plugin.getResource(path) == null) {
            path = "messages/en.yml";
        }
        // Always ensure bundled defaults exist on disk
        ensureSaved("messages/en.yml");
        ensureSaved("messages/fa.yml");
        FileConfiguration loaded = ConfigUpdater.loadOrSave(plugin, path);
        this.messages = loaded;
        this.prefix = color(loaded.getString("prefix", "&8[&bBlindspot&8] &r"));
    }

    private void ensureSaved(String resource) {
        if (!new java.io.File(plugin.getDataFolder(), resource).exists()) {
            try {
                plugin.saveResource(resource, false);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public String get(String key) {
        FileConfiguration cfg = messages;
        if (cfg == null) return key;
        return color(cfg.getString(key, key));
    }

    public String format(String key, String... replacements) {
        String text = get(key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        return text;
    }

    public List<String> getList(String key) {
        FileConfiguration cfg = messages;
        if (cfg == null) return Collections.emptyList();
        return cfg.getStringList(key);
    }

    public void send(CommandSender sender, String key, String... replacements) {
        sender.sendMessage(prefix + format(key, replacements));
    }

    public void sendRaw(CommandSender sender, String message) {
        sender.sendMessage(color(message));
    }

    public String getPrefix() {
        return prefix;
    }

    public static String color(String input) {
        if (input == null) return "";
        return ChatColor.translateAlternateColorCodes('&', input);
    }
}
