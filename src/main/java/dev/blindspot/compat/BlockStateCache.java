package dev.blindspot.compat;

import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.RevealCategory;
import org.bukkit.Material;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Dynamically growing block-state classification cache indexed by PacketEvents
 * global block state ID. Prevents fixed-size cache overflow bugs across 1.16 - 1.21+
 * (e.g. deepslate or newer block states exceeding hardcoded array bounds).
 */
public final class BlockStateCache {

    public static final byte FLAG_NONE = 0;
    public static final byte FLAG_PROTECTED = 1;
    public static final byte FLAG_STICKY = 1 << 1;
    public static final byte FLAG_OCCLUDER = 1 << 2;
    public static final byte FLAG_NATURAL_ROCK = 1 << 3;
    public static final byte FLAG_LAVA = 1 << 4;
    public static final byte FLAG_AIR = 1 << 5;
    public static final byte FLAG_ORE = 1 << 6;

    // Fast copy-on-write array resized dynamically as new state IDs appear.
    private volatile byte[] flags = new byte[4096];
    private volatile byte[] categories = new byte[4096];
    private final Object resizeLock = new Object();

    private final ClientVersion clientVersion;
    private volatile MaterialRegistry registry;

    // Cached disguise global state IDs
    private volatile int airStateId;
    private volatile int stoneStateId;
    private volatile int deepslateStateId;
    private volatile int netherrackStateId;
    private volatile int endStoneStateId;

    public BlockStateCache(ClientVersion clientVersion, MaterialRegistry registry, BlindspotConfig config) {
        this.clientVersion = clientVersion;
        this.registry = registry;
        refreshDisguises(config);
    }

    public void refreshDisguises(BlindspotConfig config) {
        this.airStateId = resolveStateId("air", 0);
        this.stoneStateId = resolveStateId(toKey(config.getFakeOverworldAbove()), resolveStateId("stone", 1));
        int dsFallback = stoneStateId;
        this.deepslateStateId = resolveStateId(toKey(config.getFakeOverworldBelow()), resolveStateId("deepslate", dsFallback));
        this.netherrackStateId = resolveStateId(toKey(config.getFakeNether()), stoneStateId);
        this.endStoneStateId = resolveStateId(toKey(config.getFakeEnd()), stoneStateId);
        clear();
    }

    public void updateRegistry(MaterialRegistry registry, BlindspotConfig config) {
        this.registry = registry;
        refreshDisguises(config);
    }

    public void clear() {
        synchronized (resizeLock) {
            flags = new byte[Math.max(4096, flags.length)];
            categories = new byte[flags.length];
        }
    }

    public byte getFlags(int globalStateId) {
        if (globalStateId < 0) return FLAG_NONE;
        byte[] current = this.flags;
        if (globalStateId < current.length) {
            byte f = current[globalStateId];
            if ((f & (byte) 0x80) != 0) {
                return (byte) (f & 0x7F);
            }
        }
        return computeAndStore(globalStateId);
    }

    public boolean isProtected(int globalStateId) {
        return (getFlags(globalStateId) & FLAG_PROTECTED) != 0;
    }

    public boolean isSticky(int globalStateId) {
        return (getFlags(globalStateId) & FLAG_STICKY) != 0;
    }

    public boolean isOccluder(int globalStateId) {
        return (getFlags(globalStateId) & FLAG_OCCLUDER) != 0;
    }

    public boolean isNaturalRock(int globalStateId) {
        return (getFlags(globalStateId) & FLAG_NATURAL_ROCK) != 0;
    }

    public boolean isLava(int globalStateId) {
        return (getFlags(globalStateId) & FLAG_LAVA) != 0;
    }

    public boolean isAir(int globalStateId) {
        return globalStateId == airStateId || (getFlags(globalStateId) & FLAG_AIR) != 0;
    }

    public boolean isOre(int globalStateId) {
        return (getFlags(globalStateId) & FLAG_ORE) != 0;
    }

    public RevealCategory getCategory(int globalStateId) {
        if (globalStateId < 0) return null;
        getFlags(globalStateId);
        byte[] cats = this.categories;
        if (globalStateId >= cats.length) return null;
        int ord = cats[globalStateId] - 1;
        RevealCategory[] values = RevealCategory.values();
        if (ord >= 0 && ord < values.length) {
            return values[ord];
        }
        return null;
    }

    private byte computeAndStore(int globalStateId) {
        byte computed = FLAG_NONE;
        byte catCode = 0;

        try {
            WrappedBlockState state = WrappedBlockState.getByGlobalId(clientVersion, globalStateId, false);
            if (state != null) {
                StateType type = state.getType();
                if (type != null) {
                    if (type.isAir()) {
                        computed |= FLAG_AIR;
                    } else if ("lava".equals(type.getName())) {
                        computed |= FLAG_LAVA;
                    } else {
                        Material mat = MaterialRegistry.safeMatch(type.getName().toUpperCase(Locale.ROOT));
                        if (mat != null) {
                            MaterialRegistry reg = this.registry;
                            if (reg.isProtected(mat)) computed |= FLAG_PROTECTED;
                            if (reg.isSticky(mat)) computed |= FLAG_STICKY;
                            if (reg.isOccluder(mat)) computed |= FLAG_OCCLUDER;
                            if (reg.isNaturalRock(mat)) computed |= FLAG_NATURAL_ROCK;
                            if (reg.isOre(mat)) computed |= FLAG_ORE;
                            RevealCategory cat = reg.getCategory(mat);
                            if (cat != null) {
                                catCode = (byte) (cat.ordinal() + 1);
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
            // Unknown or future block state ID: fail open rather than crashing chunk send.
        }

        synchronized (resizeLock) {
            if (globalStateId >= flags.length) {
                int newSize = Math.max(flags.length * 2, globalStateId + 2048);
                flags = Arrays.copyOf(flags, newSize);
                categories = Arrays.copyOf(categories, newSize);
            }
            flags[globalStateId] = (byte) (computed | (byte) 0x80);
            categories[globalStateId] = catCode;
        }
        return computed;
    }

    public int getAirStateId() { return airStateId; }
    public int getStoneStateId() { return stoneStateId; }
    public int getDeepslateStateId() { return deepslateStateId; }
    public int getNetherrackStateId() { return netherrackStateId; }
    public int getEndStoneStateId() { return endStoneStateId; }

    public int getCapacity() {
        return flags.length;
    }

    private int resolveStateId(String key, int fallback) {
        if (key == null || key.isEmpty()) return fallback;
        try {
            StateType type = StateTypes.getByName(key);
            if (type != null) {
                WrappedBlockState state = type.createBlockState(clientVersion);
                if (state != null) {
                    return state.getGlobalId();
                }
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    private static String toKey(String materialName) {
        if (materialName == null) return "stone";
        String lower = materialName.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("minecraft:")) {
            return lower.substring("minecraft:".length());
        }
        return lower;
    }
}
