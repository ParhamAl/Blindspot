package dev.blindspot.listener;

import dev.blindspot.BlindspotPlugin;
import dev.blindspot.compat.MaterialRegistry;
import dev.blindspot.compat.WorldHeightCompat;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.world.ChunkIndex;
import dev.blindspot.detection.DecoyManager;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.UUID;

/**
 * Bukkit event listener keeping ChunkIndex, decoys, combat grace,
 * right-click reveals, and WorldEdit/FAWE invalidations synchronized.
 */
public final class BukkitProtectionListener implements Listener {
    private final BlindspotPlugin plugin;

    public BukkitProtectionListener(BlindspotPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerState state = plugin.createOrGetPlayerState(player);
        plugin.capturePlayerSnapshot(player, state);
        state.setLastJoinMs(System.currentTimeMillis());

        BlindspotConfig config = plugin.getActiveConfig();
        state.setUndergroundCaveMode(state.getEyeY() < config.getHideLevelForWorld(state.getWorldName()));
        if (config.isMinimapGuardEnabled() && config.isEnabled()) {
            plugin.getSchedulerBridge().runForEntity(player, () -> plugin.getLeakGuard().sendMinimapGuard(player, config));
        }

        // Optional Shader Blackout resource pack (never forced unless explicitly configured)
        if (config.isShaderBlackoutEnabled() && config.isShaderSendOnJoin()
                && (!state.isBedrock() || !config.isBedrockSkipShader())) {
            String url = plugin.getShaderPackServer().getActiveUrl();
            byte[] sha1 = plugin.getShaderPackServer().getSha1Hash();
            if (url != null && !url.isEmpty()) {
                plugin.getSchedulerBridge().runForEntity(player, () -> {
                    try {
                        if (sha1 != null) {
                            player.setResourcePack(url, sha1);
                        } else {
                            player.setResourcePack(url);
                        }
                    } catch (Throwable ignored) {
                    }
                });
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.removePlayerState(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        PlayerState state = plugin.getPlayerState(player.getUniqueId());
        if (state != null) {
            state.clearWorldCaches();
            plugin.capturePlayerSnapshot(player, state);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();
        PlayerState state = plugin.createOrGetPlayerState(player);
        BlindspotConfig config = plugin.getActiveConfig();

        boolean wasBypassed = plugin.isBypassedXray(state, config)
                || plugin.isBypassedFreecam(state, config)
                || plugin.isBypassedEsp(state, config);

        GameMode next = event.getNewGameMode();
        state.setGameModeFlags(next == GameMode.CREATIVE, next == GameMode.SPECTATOR);
        state.setLastGameModeChangeMs(System.currentTimeMillis());
        state.setFlying(player.isFlying());

        boolean nowBypassed = plugin.isBypassedXray(state, config)
                || plugin.isBypassedFreecam(state, config)
                || plugin.isBypassedEsp(state, config);

        if (wasBypassed != nowBypassed) {
            if (nowBypassed) {
                plugin.getAntiEspEngine().restoreViewer(plugin, plugin.getSchedulerBridge(), player);
            }
            state.clearWorldCaches();
            plugin.refreshPlayerChunks(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Location to = event.getTo();
        if (to == null || to.getWorld() == null) return;
        Player player = event.getPlayer();
        PlayerState state = plugin.createOrGetPlayerState(player);
        Vector vel = player.getVelocity();
        GameMode gm = player.getGameMode();
        org.bukkit.World w = to.getWorld();
        state.updateSnapshot(
                w.getUID(), w.getName(),
                to.getX(), to.getY(), to.getZ(), to.getY() + player.getEyeHeight(),
                to.getYaw(), to.getPitch(),
                vel.getX(), vel.getY(), vel.getZ(),
                player.isSwimming(), player.isGliding(), false,
                state.isBlinded(), state.isDarkened(),
                gm == GameMode.CREATIVE, gm == GameMode.SPECTATOR,
                player.isOp()
        );
        state.updateWorldMetadata(
                w.getEnvironment(),
                WorldHeightCompat.getMinHeight(w),
                WorldHeightCompat.getMaxHeight(w)
        );
        state.setLastTeleportMs(System.currentTimeMillis());
        state.setUndergroundCaveMode(
                to.getY() + player.getEyeHeight() < plugin.getActiveConfig().getHideLevelForWorld(w.getName()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        BlindspotConfig config = plugin.getActiveConfig();
        if (!config.isEnabled() || !config.isWorldEnabled(event.getWorld().getName())) return;
        Chunk chunk = event.getChunk();
        plugin.getDecoyManager().populateChunkDecoys(chunk, config);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkUnload(ChunkUnloadEvent event) {
        UUID worldId = event.getWorld().getUID();
        int cx = event.getChunk().getX();
        int cz = event.getChunk().getZ();
        plugin.getChunkIndexManager().remove(worldId, cx, cz);
        plugin.getDecoyManager().removeChunk(worldId, cx, cz);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();
        BlindspotConfig config = plugin.getActiveConfig();
        if (!config.isEnabled() || !config.isWorldEnabled(block.getWorld().getName())) return;

        UUID worldId = block.getWorld().getUID();
        int x = block.getX();
        int y = block.getY();
        int z = block.getZ();

        ChunkIndex idx = plugin.getChunkIndexManager().get(worldId, x >> 4, z >> 4);
        if (idx != null) {
            idx.setOccluder(x & 15, y, z & 15, false);
            idx.removeProtected(x, y, z);
            idx.removeFreecamMasked(x, y, z);
            idx.bumpEpoch();
        }

        if (y < config.getHideLevelForWorld(block.getWorld().getName()) + 4) {
            PlayerState st = plugin.getPlayerState(player.getUniqueId());
            if (st != null) {
                plugin.requestImmediateRevealScan(player, st);
            }
        }

        PlayerState state = plugin.getPlayerState(player.getUniqueId());
        if (plugin.isExemptFromAlerts(state, config)) return;

        Material mat = block.getType();
        MaterialRegistry reg = plugin.getMaterialRegistry();

        // Underground tracking (below hide level or y < 60):
        // Only count BURIED tracked ores so normal cave mining on exposed walls never false-flags!
        if (y < Math.max(60, config.getHideLevelForWorld(block.getWorld().getName()))) {
            boolean buriedTrackedOre = reg.isRateTrackedOre(mat) && !hasExposedAirNeighbor(block);
            plugin.getSuspicionTracker().recordUndergroundBreak(
                    player.getUniqueId(), player.getName(), block.getWorld().getName(),
                    x, y, z, mat.name(), buriedTrackedOre, config
            );
        }

        // Consume virtual decoy metadata silently (avoid false alerts on normal stone mining)
        plugin.getDecoyManager().consumeDecoyAt(worldId, x, y, z);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block block = event.getBlock();
        BlindspotConfig config = plugin.getActiveConfig();
        if (!config.isEnabled() || !config.isWorldEnabled(block.getWorld().getName())) return;

        ChunkIndex idx = plugin.getChunkIndexManager().get(
                block.getWorld().getUID(), block.getX() >> 4, block.getZ() >> 4);
        if (idx != null) {
            Material mat = block.getType();
            MaterialRegistry reg = plugin.getMaterialRegistry();
            boolean solid = reg.isOccluder(mat);
            idx.setOccluder(block.getX() & 15, block.getY(), block.getZ() & 15, solid);
            idx.removeFreecamMasked(block.getX(), block.getY(), block.getZ());

            // Immediately index newly placed protected blocks (chests, shulkers, spawners, etc.)
            // and mark them revealed for the placing player to prevent ghosting.
            if (reg.isProtected(mat)) {
                try {
                    int stateId = io.github.retrooper.packetevents.util.SpigotConversionUtil
                            .fromBukkitBlockData(block.getBlockData()).getGlobalId();
                    int disguise = (block.getWorld().getEnvironment() == org.bukkit.World.Environment.NORMAL && block.getY() < 0)
                            ? plugin.getBlockStateCache().getDeepslateStateId()
                            : (block.getWorld().getEnvironment() == org.bukkit.World.Environment.NETHER
                            ? plugin.getBlockStateCache().getNetherrackStateId()
                            : (block.getWorld().getEnvironment() == org.bukkit.World.Environment.THE_END
                            ? plugin.getBlockStateCache().getEndStoneStateId()
                            : plugin.getBlockStateCache().getStoneStateId()));
                    boolean sticky = reg.isSticky(mat);
                    idx.putProtected(block.getX(), block.getY(), block.getZ(), stateId, sticky, reg.isOre(mat), disguise);

                    PlayerState placer = plugin.getPlayerState(event.getPlayer().getUniqueId());
                    if (placer != null) {
                        long packed = dev.blindspot.core.model.BlockPos.pack(block.getX(), block.getY(), block.getZ());
                        placer.markRevealed(packed, System.currentTimeMillis(), sticky);
                    }
                } catch (Throwable ignored) {
                }
            }
            idx.bumpEpoch();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        markBlocksDirty(event.getBlocks());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        markBlocksDirty(event.getBlocks());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        markBlocksDirty(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        markBlocksDirty(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        BlindspotConfig config = plugin.getActiveConfig();
        if (!config.isEnabled()) return;

        Player player = event.getPlayer();
        PlayerState state = plugin.getPlayerState(player.getUniqueId());
        if (state == null) return;

        Block block = event.getClickedBlock();
        plugin.getImpossibleActionChecks().checkFreecamInteract(
                player, state, block, plugin.getChunkIndexManager(), config,
                plugin.isExemptFromAlerts(state, config));

        if (!config.isRightClickReveal() || plugin.isBypassedXray(state, config)) return;

        long now = System.currentTimeMillis();
        if (now - state.getLastRightClickRevealMs().get() < config.getRightClickCooldownMs()) return;

        double dist = player.getEyeLocation().distance(block.getLocation().add(0.5, 0.5, 0.5));
        if (dist > config.getRightClickMaxDistance()) return;

        state.getLastRightClickRevealMs().set(now);
        plugin.getRevealEngine().revealSingleBlock(player, state,
                block.getX(), block.getY(), block.getZ(),
                plugin.getMaterialRegistry().isSticky(block.getType()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCombat(EntityDamageByEntityEvent event) {
        BlindspotConfig config = plugin.getActiveConfig();
        if (!config.isEnabled()) return;

        Entity victim = event.getEntity();
        Entity attacker = event.getDamager();
        if (attacker instanceof Player) {
            Player att = (Player) attacker;
            PlayerState aState = plugin.getPlayerState(att.getUniqueId());
            if (aState != null) {
                plugin.getImpossibleActionChecks().checkEspHiddenEntityInteract(
                        att, aState, victim.getEntityId(), config,
                        plugin.isExemptFromAlerts(aState, config));
            }
            if (config.getCombatGraceMs() > 0L && victim instanceof Player) {
                PlayerState vState = plugin.getPlayerState(victim.getUniqueId());
                if (vState != null && aState != null) {
                    vState.markCombat(attacker.getUniqueId(), config.getCombatGraceMs());
                    aState.markCombat(victim.getUniqueId(), config.getCombatGraceMs());
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        BlindspotConfig config = plugin.getActiveConfig();
        if (!config.isEnabled()) return;
        String msg = event.getMessage().trim();
        String lower = msg.toLowerCase();

        // Catch WorldEdit/FAWE bulk edits to invalidate nearby chunk indexes
        if (plugin.getWorldEditHook().isAvailable()
                && (lower.startsWith("//set") || lower.startsWith("//cut")
                || lower.startsWith("//replace") || lower.startsWith("//paste"))) {
            Player p = event.getPlayer();
            int cx = p.getLocation().getChunk().getX();
            int cz = p.getLocation().getChunk().getZ();
            plugin.getSchedulerBridge().runGlobal(() ->
                    plugin.getWorldEditHook().invalidateRegion(p.getWorld(), cx - 4, cz - 4, cx + 4, cz + 4));
        }

        // Optional /locate spoof warning & offset helper for non-bypassed players
        if (config.isLocateSpoofEnabled() && (lower.startsWith("/locate ") || lower.equals("/locate"))) {
            Player p = event.getPlayer();
            PlayerState state = plugin.getPlayerState(p.getUniqueId());
            if (state != null && !state.hasAdminPerm() && !p.isOp()) {
                int[] off = plugin.getLeakGuard().computeLocateOffset(p.getWorld().getUID(), config);
                event.setCancelled(true);
                int fx = p.getLocation().getBlockX() + off[0];
                int fz = p.getLocation().getBlockZ() + off[1];
                p.sendMessage("The nearest matching structure is at [" + fx + ", ~, " + fz + "]");
            }
        }
    }

    private static final BlockFace[] ADJACENT_FACES = {
            BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    private boolean hasExposedAirNeighbor(Block block) {
        for (BlockFace face : ADJACENT_FACES) {
            Material adj = block.getRelative(face).getType();
            if (!adj.isOccluding()) {
                return true;
            }
        }
        return false;
    }

    private void markBlocksDirty(List<Block> blocks) {
        for (Block b : blocks) {
            ChunkIndex idx = plugin.getChunkIndexManager().get(
                    b.getWorld().getUID(), b.getX() >> 4, b.getZ() >> 4);
            if (idx != null) {
                idx.setOccluder(b.getX() & 15, b.getY(), b.getZ() & 15, false);
                idx.removeProtected(b.getX(), b.getY(), b.getZ());
                idx.removeFreecamMasked(b.getX(), b.getY(), b.getZ());
                idx.setDirty(true);
                idx.bumpEpoch();
            }
        }
    }
}
