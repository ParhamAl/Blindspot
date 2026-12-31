package dev.blindspot.compat;

import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.RevealCategory;
import org.bukkit.Material;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Cross-version Material classifier safe on Minecraft 1.16.5 through 1.21+.
 * Missing materials on older versions are simply skipped without throwing errors.
 */
public final class MaterialRegistry {

    private static final String[] ORE_NAMES = {
            "COAL_ORE", "DEEPSLATE_COAL_ORE",
            "IRON_ORE", "DEEPSLATE_IRON_ORE",
            "COPPER_ORE", "DEEPSLATE_COPPER_ORE",
            "GOLD_ORE", "DEEPSLATE_GOLD_ORE", "NETHER_GOLD_ORE",
            "REDSTONE_ORE", "DEEPSLATE_REDSTONE_ORE",
            "LAPIS_ORE", "DEEPSLATE_LAPIS_ORE",
            "DIAMOND_ORE", "DEEPSLATE_DIAMOND_ORE",
            "EMERALD_ORE", "DEEPSLATE_EMERALD_ORE",
            "NETHER_QUARTZ_ORE", "ANCIENT_DEBRIS",
            "RAW_IRON_BLOCK", "RAW_GOLD_BLOCK", "RAW_COPPER_BLOCK"
    };

    private static final String[] STORAGE_NAMES = {
            "CHEST", "TRAPPED_CHEST", "ENDER_CHEST", "BARREL",
            "HOPPER", "DROPPER", "DISPENSER", "CRAFTER",
            "SHULKER_BOX", "WHITE_SHULKER_BOX", "ORANGE_SHULKER_BOX", "MAGENTA_SHULKER_BOX",
            "LIGHT_BLUE_SHULKER_BOX", "YELLOW_SHULKER_BOX", "LIME_SHULKER_BOX", "PINK_SHULKER_BOX",
            "GRAY_SHULKER_BOX", "LIGHT_GRAY_SHULKER_BOX", "CYAN_SHULKER_BOX", "PURPLE_SHULKER_BOX",
            "BLUE_SHULKER_BOX", "BROWN_SHULKER_BOX", "GREEN_SHULKER_BOX", "RED_SHULKER_BOX",
            "BLACK_SHULKER_BOX",
            "CHISELED_BOOKSHELF", "DECORATED_POT", "JUKEBOX", "LECTERN",
            "COPPER_CHEST", "EXPOSED_COPPER_CHEST", "WEATHERED_COPPER_CHEST", "OXIDIZED_COPPER_CHEST",
            "WAXED_COPPER_CHEST", "WAXED_EXPOSED_COPPER_CHEST", "WAXED_WEATHERED_COPPER_CHEST", "WAXED_OXIDIZED_COPPER_CHEST"
    };

    private static final String[] STRUCTURE_NAMES = {
            // Underground Trial Chambers, Strongholds, Ancient Cities, Dungeons & Geodes
            // (applied only below hide-level so surface builds stay untouched!)
            "SPAWNER", "TRIAL_SPAWNER", "VAULT", "OMINOUS_VAULT",
            "COPPER_BLOCK", "EXPOSED_COPPER", "WEATHERED_COPPER", "OXIDIZED_COPPER",
            "WAXED_COPPER_BLOCK", "WAXED_EXPOSED_COPPER", "WAXED_WEATHERED_COPPER", "WAXED_OXIDIZED_COPPER",
            "CUT_COPPER", "EXPOSED_CUT_COPPER", "WEATHERED_CUT_COPPER", "OXIDIZED_CUT_COPPER",
            "WAXED_CUT_COPPER", "WAXED_EXPOSED_CUT_COPPER", "WAXED_WEATHERED_CUT_COPPER", "WAXED_OXIDIZED_CUT_COPPER",
            "CHISELED_COPPER", "EXPOSED_CHISELED_COPPER", "WEATHERED_CHISELED_COPPER", "OXIDIZED_CHISELED_COPPER",
            "WAXED_CHISELED_COPPER", "WAXED_EXPOSED_CHISELED_COPPER", "WAXED_WEATHERED_CHISELED_COPPER", "WAXED_OXIDIZED_CHISELED_COPPER",
            "COPPER_GRATE", "EXPOSED_COPPER_GRATE", "WEATHERED_COPPER_GRATE", "OXIDIZED_COPPER_GRATE",
            "WAXED_COPPER_GRATE", "WAXED_EXPOSED_COPPER_GRATE", "WAXED_WEATHERED_COPPER_GRATE", "WAXED_OXIDIZED_COPPER_GRATE",
            "COPPER_BULB", "EXPOSED_COPPER_BULB", "WEATHERED_COPPER_BULB", "OXIDIZED_COPPER_BULB",
            "WAXED_COPPER_BULB", "WAXED_EXPOSED_COPPER_BULB", "WAXED_WEATHERED_COPPER_BULB", "WAXED_OXIDIZED_COPPER_BULB",
            "COPPER_DOOR", "EXPOSED_COPPER_DOOR", "WEATHERED_COPPER_DOOR", "OXIDIZED_COPPER_DOOR",
            "WAXED_COPPER_DOOR", "WAXED_EXPOSED_COPPER_DOOR", "WAXED_WEATHERED_COPPER_DOOR", "WAXED_OXIDIZED_COPPER_DOOR",
            "COPPER_TRAPDOOR", "EXPOSED_COPPER_TRAPDOOR", "WEATHERED_COPPER_TRAPDOOR", "OXIDIZED_COPPER_TRAPDOOR",
            "WAXED_COPPER_TRAPDOOR", "WAXED_EXPOSED_COPPER_TRAPDOOR", "WAXED_WEATHERED_COPPER_TRAPDOOR", "WAXED_OXIDIZED_COPPER_TRAPDOOR",
            "POLISHED_TUFF", "TUFF_BRICKS", "CHISELED_TUFF", "CHISELED_TUFF_BRICKS",
            "TUFF_BRICK_STAIRS", "TUFF_BRICK_SLAB", "TUFF_BRICK_WALL",
            "POLISHED_TUFF_STAIRS", "POLISHED_TUFF_SLAB", "POLISHED_TUFF_WALL",
            "SCULK", "SCULK_VEIN", "SCULK_CATALYST", "SCULK_SHRIEKER", "REINFORCED_DEEPSLATE",
            "END_PORTAL_FRAME", "INFESTED_STONE_BRICKS", "INFESTED_MOSSY_STONE_BRICKS", "INFESTED_CRACKED_STONE_BRICKS",
            "COBWEB", "RAIL", "BUDDING_AMETHYST", "AMETHYST_CLUSTER", "AMETHYST_BLOCK"
    };

    private static final String[] SPAWNER_NAMES = {
            "SPAWNER", "TRIAL_SPAWNER", "VAULT"
    };

    private static final String[] REDSTONE_NAMES = {
            "REDSTONE_BLOCK", "PISTON", "STICKY_PISTON", "OBSERVER",
            "TNT", "COMPARATOR", "REPEATER", "REDSTONE_TORCH", "REDSTONE_WALL_TORCH",
            "DAYLIGHT_DETECTOR", "SCULK_SENSOR", "CALIBRATED_SCULK_SENSOR", "TARGET"
    };

    private static final String[] WORKSTATION_NAMES = {
            "FURNACE", "BLAST_FURNACE", "SMOKER", "CRAFTING_TABLE",
            "ENCHANTING_TABLE", "ANVIL", "CHIPPED_ANVIL", "DAMAGED_ANVIL",
            "BREWING_STAND", "SMITHING_TABLE", "GRINDSTONE", "STONECUTTER",
            "LOOM", "CARTOGRAPHY_TABLE", "FLETCHING_TABLE", "BEACON",
            "RESPAWN_ANCHOR", "LODESTONE", "END_PORTAL_FRAME"
    };

    private static final String[] NATURAL_ROCK_NAMES = {
            "STONE", "GRANITE", "DIORITE", "ANDESITE", "DEEPSLATE", "TUFF",
            "CALCITE", "NETHERRACK", "BASALT", "BLACKSTONE", "END_STONE",
            "SANDSTONE", "RED_SANDSTONE", "TERRACOTTA", "DIRT", "GRAVEL", "SOUL_SOIL"
    };

    private final Map<RevealCategory, Set<Material>> categoryMap = new EnumMap<RevealCategory, Set<Material>>(RevealCategory.class);
    private final Set<Material> protectedMaterials = EnumSet.noneOf(Material.class);
    private final Set<Material> stickyMaterials = EnumSet.noneOf(Material.class);
    private final Set<Material> naturalRockMaterials = EnumSet.noneOf(Material.class);
    private final Set<Material> opaqueOccluders = EnumSet.noneOf(Material.class);
    private final Set<Material> rateTrackedOres = EnumSet.noneOf(Material.class);

    public MaterialRegistry(BlindspotConfig config) {
        buildNaturalAndOccluders();
        reload(config);
    }

    private void buildNaturalAndOccluders() {
        for (String name : NATURAL_ROCK_NAMES) {
            Material m = safeMatch(name);
            if (m != null) naturalRockMaterials.add(m);
        }
        addIfPresent(rateTrackedOres, "DIAMOND_ORE", "DEEPSLATE_DIAMOND_ORE",
                "ANCIENT_DEBRIS", "EMERALD_ORE", "DEEPSLATE_EMERALD_ORE");

        // Precompute full-cube opaque occluders so trapdoors, slabs, stairs, doors,
        // fences, water, and glass NEVER seal caves or block line-of-sight!
        for (Material m : Material.values()) {
            if (!m.isBlock()) continue;
            if (!m.isOccluding() || !m.isSolid()) continue;
            String n = m.name();
            if (n.contains("TRAPDOOR") || n.contains("DOOR") || n.contains("SLAB")
                    || n.contains("STAIRS") || n.contains("FENCE") || n.contains("WALL")
                    || n.contains("GLASS") || n.contains("LEAVES") || n.contains("GATE")
                    || n.contains("PISTON") || n.contains("CHEST") || n.contains("SHULKER")
                    || n.contains("SPAWNER") || n.contains("ICE") || n.contains("BARS")
                    || n.contains("PANE") || n.contains("CHAIN") || n.contains("CARPET")
                    || n.contains("SIGN") || n.contains("BED") || n.contains("CAULDRON")
                    || n.contains("ANVIL") || n.contains("HOPPER") || n.contains("COMPOSTER")) {
                continue;
            }
            opaqueOccluders.add(m);
        }
    }

    public void reload(BlindspotConfig config) {
        categoryMap.clear();
        protectedMaterials.clear();
        stickyMaterials.clear();

        Set<Material> ores = EnumSet.noneOf(Material.class);
        Set<Material> storage = EnumSet.noneOf(Material.class);
        Set<Material> spawners = EnumSet.noneOf(Material.class);
        Set<Material> redstone = EnumSet.noneOf(Material.class);
        Set<Material> workstations = EnumSet.noneOf(Material.class);
        Set<Material> structures = EnumSet.noneOf(Material.class);

        addIfPresent(ores, ORE_NAMES);
        addIfPresent(storage, STORAGE_NAMES);
        addIfPresent(spawners, SPAWNER_NAMES);
        addIfPresent(redstone, REDSTONE_NAMES);
        addIfPresent(workstations, WORKSTATION_NAMES);
        addIfPresent(structures, STRUCTURE_NAMES);

        categoryMap.put(RevealCategory.ORES, ores);
        categoryMap.put(RevealCategory.STORAGE, storage);
        categoryMap.put(RevealCategory.SPAWNERS, spawners);
        categoryMap.put(RevealCategory.REDSTONE, redstone);
        categoryMap.put(RevealCategory.WORKSTATIONS, workstations);
        categoryMap.put(RevealCategory.STRUCTURES, structures);

        if (config.isHideOres()) protectedMaterials.addAll(ores);
        if (config.isHideStorage()) {
            protectedMaterials.addAll(storage);
            stickyMaterials.addAll(storage);
        }
        if (config.isHideSpawners()) {
            protectedMaterials.addAll(spawners);
            stickyMaterials.addAll(spawners);
        }
        if (config.isHideRedstone()) protectedMaterials.addAll(redstone);
        if (config.isHideWorkstations()) {
            protectedMaterials.addAll(workstations);
            stickyMaterials.addAll(workstations);
        }
        if (config.isHideStructures()) {
            protectedMaterials.addAll(structures);
            stickyMaterials.addAll(structures);
        }
        for (String custom : config.getCustomHiddenBlocks()) {
            Material m = safeMatch(custom);
            if (m != null && m.isBlock()) {
                protectedMaterials.add(m);
            }
        }
    }

    public boolean isProtected(Material material) {
        return material != null && protectedMaterials.contains(material);
    }

    public boolean isSticky(Material material) {
        return material != null && stickyMaterials.contains(material);
    }

    public boolean isNaturalRock(Material material) {
        return material != null && naturalRockMaterials.contains(material);
    }

    public boolean isOccluder(Material material) {
        return material != null && opaqueOccluders.contains(material);
    }

    public boolean isRateTrackedOre(Material material) {
        return material != null && rateTrackedOres.contains(material);
    }

    public boolean isOre(Material material) {
        Set<Material> ores = categoryMap.get(RevealCategory.ORES);
        return material != null && ores != null && ores.contains(material);
    }

    public RevealCategory getCategory(Material material) {
        if (material == null) return null;
        for (Map.Entry<RevealCategory, Set<Material>> entry : categoryMap.entrySet()) {
            if (entry.getValue().contains(material)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public Set<Material> getProtectedMaterials() {
        return Collections.unmodifiableSet(protectedMaterials);
    }

    public static Material safeMatch(String name) {
        if (name == null || name.isEmpty()) return null;
        Material m = Material.getMaterial(name);
        if (m != null) return m;
        return Material.matchMaterial(name);
    }

    public static Material resolveFakeFallback(String name, Material fallback) {
        Material m = safeMatch(name);
        return (m != null && m.isBlock()) ? m : fallback;
    }

    private static void addIfPresent(Set<Material> target, String... names) {
        for (String name : names) {
            Material m = safeMatch(name);
            if (m != null && m.isBlock()) {
                target.add(m);
            }
        }
    }
}
