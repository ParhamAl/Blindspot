package dev.blindspot.protection;

import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.DiggingAction;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientInteractEntity;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerDigging;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPluginMessage;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockEntityData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChunkData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerCollectItem;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerExplosion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerJoinGame;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerParticle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRespawn;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSoundEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUnloadChunk;
import dev.blindspot.BlindspotPlugin;
import dev.blindspot.compat.WorldHeightCompat;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.UUID;

/**
 * Central PacketEvents bridge routing outgoing and incoming packets cleanly.
 * Never performs blocking I/O or unsafe Bukkit world reads on Netty event-loop threads.
 */
public final class PacketBridge extends PacketListenerAbstract {

    private final BlindspotPlugin plugin;

    public PacketBridge(BlindspotPlugin plugin) {
        super(PacketListenerPriority.NORMAL);
        this.plugin = plugin;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        BlindspotConfig config = plugin.getActiveConfig();
        if (!config.isEnabled()) return;

        Object playerObj = event.getPlayer();
        if (!(playerObj instanceof Player)) return;
        Player player = (Player) playerObj;
        PlayerState state = plugin.getPlayerState(player.getUniqueId());
        if (state == null) {
            // CRITICAL: Paper/Folia sends initial spawn CHUNK_DATA BEFORE PlayerJoinEvent fires!
            // Create state immediately so the very first spawn chunks are NEVER sent unmasked.
            state = plugin.createOrGetPlayerState(player);
        }
        if (state.getWorldId() == null) {
            try {
                World w = player.getWorld();
                if (w != null) {
                    org.bukkit.Location loc = player.getLocation();
                    state.updateSnapshot(
                            w.getUID(), w.getName(),
                            loc.getX(), loc.getY(), loc.getZ(), loc.getY() + 1.62,
                            loc.getYaw(), loc.getPitch(),
                            0, 0, 0, false, false, false, false, false,
                            false, false, player.isOp()
                    );
                    state.updateWorldMetadata(
                            w.getEnvironment(),
                            dev.blindspot.compat.WorldHeightCompat.getMinHeight(w),
                            dev.blindspot.compat.WorldHeightCompat.getMaxHeight(w)
                    );
                }
            } catch (Throwable ignored) {
                return;
            }
        }
        if (state.getWorldId() == null) return;

        String worldName = state.getWorldName();
        if (!config.isWorldEnabled(worldName)) return;

        PacketType.Play.Server type = null;
        if (event.getPacketType() instanceof PacketType.Play.Server) {
            type = (PacketType.Play.Server) event.getPacketType();
        }
        if (type == null) return;

        boolean bypassXray = plugin.isBypassedXray(state, config);
        boolean bypassFreecam = plugin.isBypassedFreecam(state, config);
        boolean bypassEsp = plugin.isBypassedEsp(state, config);

        // 1. Chunk Data Masking (Anti-Xray + Anti-Freecam + Skybase)
        // Even if Xray & Freecam are bypassed, still index occluders when Anti-ESP is active!
        if (type == PacketType.Play.Server.CHUNK_DATA) {
            boolean needIndexForEsp = config.isAntiEspEnabled() && !bypassEsp;
            if (bypassXray && bypassFreecam && !needIndexForEsp) return;
            if (config.isProtectKeepAlive()
                    && !plugin.getTpsGovernor().tryAcquireChunkTask(config.getMaxPendingChunkTasks())) {
                return;
            }
            try {
                WrapperPlayServerChunkData wrapper = new WrapperPlayServerChunkData(event);
                boolean modified = plugin.getChunkMasker().maskColumn(
                        wrapper.getColumn(), state.getWorldId(), worldName,
                        state.getWorldEnvironment(), state.getWorldMinY(), state.getWorldMaxY(),
                        state, config, bypassXray, bypassFreecam
                );
                if (modified) {
                    event.setLastUsedWrapper(wrapper);
                    event.markForReEncode(true);
                    if (config.isDebug() && plugin.getChunkMasker().getTotalChunksMasked() <= 3) {
                        plugin.getLogger().info("[DEBUG] Masked chunk (" + wrapper.getColumn().getX() + ","
                                + wrapper.getColumn().getZ() + ") for " + player.getName()
                                + " | totalMaskedChunks=" + plugin.getChunkMasker().getTotalChunksMasked()
                                + " xray=" + plugin.getChunkMasker().getTotalBlocksMasked()
                                + " freecam=" + plugin.getChunkMasker().getTotalFreecamMasked()
                                + " teStripped=" + plugin.getChunkMasker().getTotalTileEntitiesStripped()
                                + " stoneId=" + plugin.getBlockStateCache().getStoneStateId()
                                + " deepslateId=" + plugin.getBlockStateCache().getDeepslateStateId()
                                + " airId=" + plugin.getBlockStateCache().getAirStateId()
                                + " minY=" + state.getWorldMinY() + " maxY=" + state.getWorldMaxY()
                                + " sections=" + (wrapper.getColumn().getChunks() != null ? wrapper.getColumn().getChunks().length : -1)
                                + " hideLevel=" + config.getHideLevelForWorld(worldName));
                    }
                    if (!bypassFreecam && config.isAntiFreecamEnabled() && config.isStrictCaveEnabled()
                            && state.getEyeY() < config.getHideLevelForWorld(worldName) + 16) {
                        int pCX = ((int) Math.floor(state.getX())) >> 4;
                        int pCZ = ((int) Math.floor(state.getZ())) >> 4;
                        if (Math.abs(wrapper.getColumn().getX() - pCX) <= 4
                                && Math.abs(wrapper.getColumn().getZ() - pCZ) <= 4) {
                            plugin.requestImmediateRevealScan(player, state);
                        }
                    }
                }
            } catch (Throwable ex) {
                if (config.isDebug()) {
                    plugin.getLogger().warning("Chunk mask skipped for " + player.getName() + ": " + ex.getMessage());
                }
            } finally {
                if (config.isProtectKeepAlive()) {
                    plugin.getTpsGovernor().releaseChunkTask();
                }
            }
            return;
        }

        // 1b. Block Entity Data leak guard (prevents ChestESP/SpawnerESP from reading hidden NBT!)
        if (type == PacketType.Play.Server.BLOCK_ENTITY_DATA && !bypassXray) {
            try {
                WrapperPlayServerBlockEntityData be = new WrapperPlayServerBlockEntityData(event);
                Vector3i pos = be.getPosition();
                long packed = dev.blindspot.core.model.BlockPos.pack(pos.getX(), pos.getY(), pos.getZ());
                if (plugin.getChunkIndexManager().isProtected(state.getWorldId(), pos.getX(), pos.getY(), pos.getZ())
                        && !state.isRevealed(packed)) {
                    event.setCancelled(true);
                }
            } catch (Throwable ignored) {
            }
            return;
        }

        // 2. Unload Chunk cleanup (prevents ghost blocks & memory leaks)
        if (type == PacketType.Play.Server.UNLOAD_CHUNK) {
            try {
                WrapperPlayServerUnloadChunk wrapper = new WrapperPlayServerUnloadChunk(event);
                state.markChunkUnloaded(wrapper.getChunkX(), wrapper.getChunkZ());
            } catch (Throwable ignored) {
            }
            return;
        }

        // 3. SeedVeil (hashed seed obfuscation on Join & Respawn)
        if (config.isSeedVeilEnabled() && plugin.getVersionBridge().supportsHashedSeed()) {
            if (type == PacketType.Play.Server.JOIN_GAME) {
                try {
                    WrapperPlayServerJoinGame wrapper = new WrapperPlayServerJoinGame(event);
                    long veiled = plugin.getLeakGuard().veilHashedSeed(wrapper.getHashedSeed(), state.getWorldId(), config);
                    wrapper.setHashedSeed(veiled);
                    event.setLastUsedWrapper(wrapper);
                    event.markForReEncode(true);
                } catch (Throwable ignored) {
                }
                return;
            }
            if (type == PacketType.Play.Server.RESPAWN) {
                try {
                    WrapperPlayServerRespawn wrapper = new WrapperPlayServerRespawn(event);
                    long veiled = plugin.getLeakGuard().veilHashedSeed(wrapper.getHashedSeed(), state.getWorldId(), config);
                    wrapper.setHashedSeed(veiled);
                    event.setLastUsedWrapper(wrapper);
                    event.markForReEncode(true);
                } catch (Throwable ignored) {
                }
                return;
            }
        }

        if (bypassEsp) return;

        // 4. Suppress sounds behind walls
        if (type == PacketType.Play.Server.SOUND_EFFECT && config.isSuppressHiddenSounds()) {
            try {
                WrapperPlayServerSoundEffect sound = new WrapperPlayServerSoundEffect(event);
                Vector3i pos = sound.getEffectPosition();
                double sx = pos.getX() / 8.0;
                double sy = pos.getY() / 8.0;
                double sz = pos.getZ() / 8.0;
                if (plugin.getLeakGuard().isEffectHidden(state, sx, sy, sz, config)) {
                    event.setCancelled(true);
                }
            } catch (Throwable ignored) {
            }
            return;
        }

        // 5. Suppress particles behind walls
        if (type == PacketType.Play.Server.PARTICLE && config.isSuppressHiddenParticles()) {
            try {
                WrapperPlayServerParticle particle = new WrapperPlayServerParticle(event);
                if (plugin.getLeakGuard().isEffectHidden(
                        state, particle.getPosition().getX(),
                        particle.getPosition().getY(),
                        particle.getPosition().getZ(), config)) {
                    event.setCancelled(true);
                }
            } catch (Throwable ignored) {
            }
            return;
        }

        // 6. Suppress explosions behind walls
        if (type == PacketType.Play.Server.EXPLOSION && config.isSuppressHiddenExplosions()) {
            try {
                WrapperPlayServerExplosion exp = new WrapperPlayServerExplosion(event);
                if (plugin.getLeakGuard().isEffectHidden(
                        state, exp.getPosition().getX(),
                        exp.getPosition().getY(),
                        exp.getPosition().getZ(), config)) {
                    event.setCancelled(true);
                }
            } catch (Throwable ignored) {
            }
            return;
        }

        // 7. Suppress item pickup animations involving hidden entities
        if (type == PacketType.Play.Server.COLLECT_ITEM && config.isSuppressHiddenPickups()) {
            try {
                WrapperPlayServerCollectItem collect = new WrapperPlayServerCollectItem(event);
                PlayerState.EntityVisibility itemVis = state.getEntityVisibility().get(collect.getCollectedEntityId());
                PlayerState.EntityVisibility collectorVis = state.getEntityVisibility().get(collect.getCollectorEntityId());
                if ((itemVis != null && itemVis.isHidden()) || (collectorVis != null && collectorVis.isHidden())) {
                    event.setCancelled(true);
                }
            } catch (Throwable ignored) {
            }
            return;
        }

        // 8. Hide distant equipment (cancel instead of sending an illegal 0-entry list,
        // which breaks protocol & downstream PacketEvents listeners such as GrimAC!)
        if (type == PacketType.Play.Server.ENTITY_EQUIPMENT && config.isHideDistantEquipment()) {
            try {
                WrapperPlayServerEntityEquipment eq = new WrapperPlayServerEntityEquipment(event);
                PlayerState.EntityVisibility vis = state.getEntityVisibility().get(eq.getEntityId());
                if (vis != null && vis.isHidden()) {
                    event.setCancelled(true);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public void onPacketReceive(PacketReceiveEvent event) {
        BlindspotConfig config = plugin.getActiveConfig();
        if (!config.isEnabled()) return;

        Object playerObj = event.getPlayer();
        if (!(playerObj instanceof Player)) return;
        Player player = (Player) playerObj;
        PlayerState state = plugin.getPlayerState(player.getUniqueId());
        if (state == null) return;

        PacketType.Play.Client type = null;
        if (event.getPacketType() instanceof PacketType.Play.Client) {
            type = (PacketType.Play.Client) event.getPacketType();
        }
        if (type == null) return;

        // 1. Client Brand / Mod channel detection
        if (type == PacketType.Play.Client.PLUGIN_MESSAGE && config.isClientBrandEnabled()) {
            try {
                WrapperPlayClientPluginMessage pm = new WrapperPlayClientPluginMessage(event);
                String channel = pm.getChannelName();
                byte[] data = pm.getData();
                if (data != null && data.length > 0) {
                    if ("minecraft:brand".equals(channel) || "MC|Brand".equals(channel)) {
                        String raw = new String(data, StandardCharsets.UTF_8).replaceAll("[\\x00-\\x1F]", "").trim();
                        plugin.getClientBrandChecker().handleBrand(player, state, raw, config);
                    } else if ("minecraft:register".equals(channel) || "REGISTER".equals(channel)) {
                        String raw = new String(data, StandardCharsets.UTF_8);
                        plugin.getClientBrandChecker().handleRegisterChannels(
                                player, state, raw, config, plugin.isExemptFromAlerts(state, config));
                    }
                }
            } catch (Throwable ignored) {
            }
            return;
        }

        // 2. Connection-thread dig validation, Freecam reach & anti-ghost-block auto-correction
        if (type == PacketType.Play.Client.PLAYER_DIGGING) {
            try {
                WrapperPlayClientPlayerDigging dig = new WrapperPlayClientPlayerDigging(event);
                if (dig.getAction() == DiggingAction.START_DIGGING) {
                    Vector3i pos = dig.getBlockPosition();
                    boolean exempt = plugin.isExemptFromAlerts(state, config);
                    plugin.getImpossibleActionChecks().checkFreecamDigReach(
                            player, state, pos.getX(), pos.getY(), pos.getZ(), config, exempt);
                    boolean suspicious = plugin.getDigValidator().handleDigStart(
                            player, state, pos.getX(), pos.getY(), pos.getZ(), config);
                    if (suspicious && !exempt
                            && (!state.isBedrock() || !config.isBedrockSkipImpossible())
                            && state.recordHiddenDigHit(System.currentTimeMillis(), 60_000L) >= 2) {
                        plugin.getSuspicionTracker().recordFlag(
                                player.getUniqueId(), player.getName(), state.getWorldName(),
                                pos.getX(), pos.getY(), pos.getZ(),
                                "xray-hidden-dig", "Repeatedly dug masked block without LOS",
                                30.0, config
                        );
                    }
                }
            } catch (Throwable ignored) {
            }
            return;
        }

        // 3. Anti-ESP hidden entity interaction detection
        if (type == PacketType.Play.Client.INTERACT_ENTITY) {
            try {
                WrapperPlayClientInteractEntity ie = new WrapperPlayClientInteractEntity(event);
                plugin.getImpossibleActionChecks().checkEspHiddenEntityInteract(
                        player, state, ie.getEntityId(), config,
                        plugin.isExemptFromAlerts(state, config));
            } catch (Throwable ignored) {
            }
        }
    }
}
