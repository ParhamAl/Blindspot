package dev.blindspot.core.model;

/**
 * Categories of protected blocks/features that can be toggled via /blindspot togglereveal.
 */
public enum RevealCategory {
    ORES,
    STORAGE,
    SPAWNERS,
    REDSTONE,
    WORKSTATIONS,
    STRUCTURES,
    CAVES,
    FREECAM,
    ALL;

    public static RevealCategory parse(String input) {
        if (input == null) return null;
        String clean = input.trim().toUpperCase();
        for (RevealCategory c : values()) {
            if (c.name().equals(clean)) {
                return c;
            }
        }
        if ("DUNGEONS".equals(clean)) {
            return STRUCTURES;
        }
        return null;
    }
}
