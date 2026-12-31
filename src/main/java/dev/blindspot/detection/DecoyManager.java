package dev.blindspot.detection;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.BlockPos;
import dev.blindspot.core.model.ChunkKey;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks sealed honeypot decoy ores, decoy chests, and custom fake base templates
 * (.schem / .litematic / .nbt stored under plugins/Blindspot/bases/).
 * Legitimate players rarely reach sealed decoys; X-ray users mine straight into them.
 */
public final class DecoyManager {

    public enum DecoyType {
        ORE,
        CHEST
    }

    private final File basesDir;
    private final ConcurrentHashMap<ChunkKey, ConcurrentHashMap<Long, DecoyType>> decoys =
            new ConcurrentHashMap<ChunkKey, ConcurrentHashMap<Long, DecoyType>>();
    private final Random random = new Random();

    public DecoyManager(File dataFolder) {
        this.basesDir = new File(dataFolder, "bases");
        if (!basesDir.exists()) {
            basesDir.mkdirs();
        }
    }

    /**
     * Registers virtual decoy coordinates inside a loaded chunk (does not mutate real terrain).
     */
    public void populateChunkDecoys(Chunk chunk, BlindspotConfig config) {
        if (chunk == null || !config.isDecoyEnabledInWorld(chunk.getWorld().getName())) return;
        UUID worldId = chunk.getWorld().getUID();
        ChunkKey key = new ChunkKey(worldId, chunk.getX(), chunk.getZ());
        if (decoys.containsKey(key)) return;

        ConcurrentHashMap<Long, DecoyType> map = new ConcurrentHashMap<Long, DecoyType>();
        int count = config.getDecoyOresPerChunk();
        int worldMinY = dev.blindspot.compat.WorldHeightCompat.getMinHeight(chunk.getWorld());
        int worldMaxY = dev.blindspot.compat.WorldHeightCompat.getMaxHeight(chunk.getWorld());
        int minY = Math.max(worldMinY + 1, config.getDecoyMinY());
        int maxY = Math.min(worldMaxY - 2, Math.max(minY + 1, config.getDecoyMaxY()));
        if (maxY <= minY) return;
        int baseX = chunk.getX() << 4;
        int baseZ = chunk.getZ() << 4;

        for (int i = 0; i < count; i++) {
            int lx = random.nextInt(16);
            int lz = random.nextInt(16);
            int ly = minY + random.nextInt(maxY - minY);
            Block b = chunk.getBlock(lx, ly, lz);
            Material m = b.getType();
            if (m == Material.STONE || m == Material.NETHERRACK || m.name().equals("DEEPSLATE")) {
                if (isSealed(chunk, lx, ly, lz)) {
                    map.put(BlockPos.pack(baseX + lx, ly, baseZ + lz), DecoyType.ORE);
                }
            }
        }

        if (random.nextDouble() < config.getDecoyChestChance()) {
            int lx = 2 + random.nextInt(12);
            int lz = 2 + random.nextInt(12);
            int ly = minY + random.nextInt(Math.max(1, (maxY - minY) / 2));
            if (isSealed(chunk, lx, ly, lz)) {
                map.put(BlockPos.pack(baseX + lx, ly, baseZ + lz), DecoyType.CHEST);
            }
        }

        if (!map.isEmpty()) {
            decoys.put(key, map);
        }
    }

    public DecoyType getDecoyAt(UUID worldId, int x, int y, int z) {
        ConcurrentHashMap<Long, DecoyType> map = decoys.get(new ChunkKey(worldId, x >> 4, z >> 4));
        if (map == null) return null;
        return map.get(BlockPos.pack(x, y, z));
    }

    public DecoyType consumeDecoyAt(UUID worldId, int x, int y, int z) {
        ConcurrentHashMap<Long, DecoyType> map = decoys.get(new ChunkKey(worldId, x >> 4, z >> 4));
        if (map == null) return null;
        return map.remove(BlockPos.pack(x, y, z));
    }

    public boolean isNearDecoy(UUID worldId, int x, int y, int z, int radius) {
        ConcurrentHashMap<Long, DecoyType> map = decoys.get(new ChunkKey(worldId, x >> 4, z >> 4));
        if (map == null || map.isEmpty()) return false;
        double r2 = radius * radius;
        for (long packed : map.keySet()) {
            double dx = BlockPos.unpackX(packed) - x;
            double dy = BlockPos.unpackY(packed) - y;
            double dz = BlockPos.unpackZ(packed) - z;
            if (dx * dx + dy * dy + dz * dz <= r2) {
                return true;
            }
        }
        return false;
    }

    public void removeChunk(UUID worldId, int chunkX, int chunkZ) {
        decoys.remove(new ChunkKey(worldId, chunkX, chunkZ));
    }

    public int getTotalDecoys() {
        int sum = 0;
        for (ConcurrentHashMap<Long, DecoyType> map : decoys.values()) {
            sum += map.size();
        }
        return sum;
    }

    public List<String> listBaseTemplates() {
        File[] files = basesDir.listFiles();
        if (files == null || files.length == 0) return Collections.emptyList();
        List<String> names = new ArrayList<String>();
        for (File f : files) {
            String n = f.getName().toLowerCase();
            if (f.isFile() && (n.endsWith(".schem") || n.endsWith(".litematic") || n.endsWith(".nbt"))) {
                names.add(f.getName());
            }
        }
        return names;
    }

    public File getBasesDirectory() {
        return basesDir;
    }

    public Set<ChunkKey> getTrackedChunks() {
        return Collections.unmodifiableSet(decoys.keySet());
    }

    public void clear() {
        decoys.clear();
    }

    private static boolean isSealed(Chunk chunk, int lx, int ly, int lz) {
        if (lx <= 0 || lx >= 15 || lz <= 0 || lz >= 15) return false;
        return chunk.getBlock(lx + 1, ly, lz).getType().isSolid()
                && chunk.getBlock(lx - 1, ly, lz).getType().isSolid()
                && chunk.getBlock(lx, ly + 1, lz).getType().isSolid()
                && chunk.getBlock(lx, ly - 1, lz).getType().isSolid()
                && chunk.getBlock(lx, ly, lz + 1).getType().isSolid()
                && chunk.getBlock(lx, ly, lz - 1).getType().isSolid();
    }
}
