package dev.blindspot.core.world;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Tracks sealed dungeon/structure chunk markers and persists them across restarts.
 */
public final class StructureTracker {
    private final File storageFile;
    private final Set<String> structureChunks = ConcurrentHashMap.newKeySet();

    public StructureTracker(File dataFolder) {
        this.storageFile = new File(dataFolder, "data/structures.yml");
    }

    public void markStructureChunk(UUID worldId, int chunkX, int chunkZ) {
        structureChunks.add(key(worldId, chunkX, chunkZ));
    }

    public boolean isStructureChunk(UUID worldId, int chunkX, int chunkZ) {
        return structureChunks.contains(key(worldId, chunkX, chunkZ));
    }

    public int size() {
        return structureChunks.size();
    }

    public void load(Logger logger) {
        if (!storageFile.exists()) return;
        try {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(storageFile);
            List<String> list = cfg.getStringList("chunks");
            structureChunks.clear();
            structureChunks.addAll(list);
            if (logger != null) {
                logger.info("Loaded " + structureChunks.size() + " persisted structure/dungeon markers.");
            }
        } catch (Exception ex) {
            if (logger != null) {
                logger.warning("Failed to load structure markers: " + ex.getMessage());
            }
        }
    }

    public void save(Logger logger) {
        try {
            File parent = storageFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            YamlConfiguration cfg = new YamlConfiguration();
            cfg.set("chunks", new ArrayList<String>(structureChunks));
            cfg.save(storageFile);
        } catch (IOException ex) {
            if (logger != null) {
                logger.warning("Failed to save structure markers: " + ex.getMessage());
            }
        }
    }

    private static String key(UUID worldId, int chunkX, int chunkZ) {
        return worldId.toString() + ":" + chunkX + ":" + chunkZ;
    }
}
