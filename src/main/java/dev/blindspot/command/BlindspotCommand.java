package dev.blindspot.command;

import dev.blindspot.BlindspotPlugin;
import dev.blindspot.config.BlindspotConfig;
import dev.blindspot.core.model.PlayerState;
import dev.blindspot.core.model.RevealCategory;
import dev.blindspot.detection.SuspicionTracker;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Unified /blindspot (/bs, /antixray) command handler with tab completion.
 */
public final class BlindspotCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "help", "reload", "on", "off", "menu", "stats", "score", "violations",
            "clear", "bypass", "togglereveal", "alerts", "debug", "why",
            "testmode", "preview", "detections", "bases", "panel"
    );

    private final BlindspotPlugin plugin;

    public BlindspotCommand(BlindspotPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean hasPerm(CommandSender sender, String perm) {
        return sender.isOp() || sender.hasPermission(perm) || sender.hasPermission("blindspot.admin");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender.isOp() || sender.hasPermission("blindspot.command")
                || sender.hasPermission("blindspot.alerts") || sender.hasPermission("blindspot.admin"))) {
            plugin.getMessages().send(sender, "no-permission");
            return true;
        }

        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        BlindspotConfig cfg = plugin.getActiveConfig();

        if ("reload".equals(sub)) {
            if (!hasPerm(sender, "blindspot.reload")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            long ms = plugin.reloadAll();
            if (ms >= 0) {
                plugin.refreshAllOnlinePlayerChunks();
                plugin.getMessages().send(sender, "reloaded", "%ms%", String.valueOf(ms));
            } else {
                plugin.getMessages().send(sender, "reload-failed", "%error%", "See console log");
            }
            return true;
        }

        if ("on".equals(sub)) {
            if (!hasPerm(sender, "blindspot.admin")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            plugin.setRuntimeEnabled(true);
            plugin.getMessages().send(sender, "enabled-global");
            return true;
        }

        if ("off".equals(sub)) {
            if (!hasPerm(sender, "blindspot.admin")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            plugin.setRuntimeEnabled(false);
            plugin.getMessages().send(sender, "disabled-global");
            return true;
        }

        if ("menu".equals(sub)) {
            if (!hasPerm(sender, "blindspot.admin")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (!(sender instanceof Player)) {
                plugin.getMessages().send(sender, "player-only");
                return true;
            }
            BlindspotGui.openMain((Player) sender, plugin);
            return true;
        }

        if ("detections".equals(sub)) {
            if (!hasPerm(sender, "blindspot.admin")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (!(sender instanceof Player)) {
                plugin.getMessages().send(sender, "player-only");
                return true;
            }
            BlindspotGui.openDetections((Player) sender, plugin);
            return true;
        }

        if ("stats".equals(sub)) {
            sender.sendMessage(ChatColor.AQUA + "=== Blindspot Stats ===");
            sender.sendMessage(ChatColor.GRAY + "Version: " + ChatColor.WHITE + plugin.getDescription().getVersion()
                    + ChatColor.GRAY + " | Server: " + ChatColor.WHITE + plugin.getVersionBridge().getServerSoftwareName()
                    + " (" + plugin.getVersionBridge().getServerVersion().name() + ")");
            sender.sendMessage(ChatColor.GRAY + "TPS: " + ChatColor.WHITE + String.format("%.2f", plugin.getTpsGovernor().getCurrentTps())
                    + ChatColor.GRAY + " | Throttling: " + ChatColor.WHITE + plugin.getTpsGovernor().isThrottling()
                    + " (x" + String.format("%.2f", plugin.getTpsGovernor().getStretchMultiplier()) + ")");
            sender.sendMessage(ChatColor.GRAY + "Workers: " + ChatColor.WHITE
                    + plugin.getWorkerPool().getRaycastThreads() + " raycast / "
                    + plugin.getWorkerPool().getChunkThreads() + " chunk");
            sender.sendMessage(ChatColor.GRAY + "Indexed chunks: " + ChatColor.WHITE + plugin.getChunkIndexManager().getIndexedChunkCount()
                    + ChatColor.GRAY + " | Protected blocks: " + ChatColor.WHITE + plugin.getChunkIndexManager().getTotalProtectedBlocks());
            sender.sendMessage(ChatColor.GRAY + "Decoys: " + ChatColor.WHITE + plugin.getDecoyManager().getTotalDecoys()
                    + ChatColor.GRAY + " | State cache capacity: " + ChatColor.WHITE + plugin.getBlockStateCache().getCapacity());
            sender.sendMessage(ChatColor.GRAY + "Masked chunks: " + ChatColor.WHITE + plugin.getChunkMasker().getTotalChunksMasked()
                    + ChatColor.GRAY + " (unmod: " + plugin.getChunkMasker().getTotalChunksUnmodified() + ")"
                    + ChatColor.GRAY + " | Xray: " + ChatColor.WHITE + plugin.getChunkMasker().getTotalBlocksMasked()
                    + ChatColor.GRAY + " | Freecam: " + ChatColor.WHITE + plugin.getChunkMasker().getTotalFreecamMasked()
                    + ChatColor.GRAY + " | TE stripped: " + ChatColor.WHITE + plugin.getChunkMasker().getTotalTileEntitiesStripped());
            sender.sendMessage(ChatColor.GRAY + "Disguise IDs: stone=" + ChatColor.WHITE + plugin.getBlockStateCache().getStoneStateId()
                    + ChatColor.GRAY + " deepslate=" + ChatColor.WHITE + plugin.getBlockStateCache().getDeepslateStateId()
                    + ChatColor.GRAY + " air=" + ChatColor.WHITE + plugin.getBlockStateCache().getAirStateId());
            sender.sendMessage(ChatColor.GRAY + "Anti-ESP: hidden=" + ChatColor.WHITE + plugin.getAntiEspEngine().getTotalEntitiesHidden()
                    + ChatColor.GRAY + " shown=" + ChatColor.WHITE + plugin.getAntiEspEngine().getTotalEntitiesShown()
                    + ChatColor.GRAY + " active=" + ChatColor.WHITE + plugin.getAntiEspEngine().getCurrentlyHiddenCount());
            return true;
        }

        if ("bypass".equals(sub)) {
            if (!hasPerm(sender, "blindspot.admin")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player ? (Player) sender : null);
            if (target == null) {
                plugin.getMessages().send(sender, "player-not-found", "%player%", args.length >= 2 ? args[1] : "");
                return true;
            }
            PlayerState state = plugin.getPlayerState(target.getUniqueId());
            if (state == null) return true;
            boolean next = !state.isManualBypass();
            plugin.setBypass(target.getUniqueId(), next);
            if (next) {
                plugin.getAntiEspEngine().restoreViewer(plugin, plugin.getSchedulerBridge(), target);
            }
            state.clearWorldCaches();
            plugin.refreshPlayerChunks(target);
            plugin.getMessages().send(sender, next ? "bypass-on" : "bypass-off", "%player%", target.getName());
            return true;
        }

        if ("alerts".equals(sub)) {
            if (!hasPerm(sender, "blindspot.alerts")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (!(sender instanceof Player)) {
                plugin.getMessages().send(sender, "player-only");
                return true;
            }
            Player p = (Player) sender;
            PlayerState state = plugin.getPlayerState(p.getUniqueId());
            if (state == null) return true;
            boolean next = !state.isAlertsEnabled();
            state.setAlertsEnabled(next);
            plugin.getMessages().send(sender, next ? "alerts-on" : "alerts-off");
            return true;
        }

        if ("testmode".equals(sub)) {
            if (!hasPerm(sender, "blindspot.admin")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (!(sender instanceof Player)) {
                plugin.getMessages().send(sender, "player-only");
                return true;
            }
            Player p = (Player) sender;
            PlayerState state = plugin.getPlayerState(p.getUniqueId());
            if (state == null) return true;
            boolean next = !state.isTestMode();
            state.setTestMode(next);
            state.clearWorldCaches();
            plugin.refreshPlayerChunks(p);
            plugin.getMessages().send(sender, next ? "testmode-on" : "testmode-off");
            return true;
        }

        if ("preview".equals(sub)) {
            if (!hasPerm(sender, "blindspot.preview")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (!(sender instanceof Player)) {
                plugin.getMessages().send(sender, "player-only");
                return true;
            }
            Player p = (Player) sender;
            PlayerState state = plugin.getPlayerState(p.getUniqueId());
            if (state == null) return true;
            boolean next = !state.isPreviewMode();
            state.setPreviewMode(next);
            state.clearWorldCaches();
            plugin.refreshPlayerChunks(p);
            plugin.getMessages().send(sender, next ? "preview-on" : "preview-off");
            return true;
        }

        if ("togglereveal".equals(sub)) {
            if (!hasPerm(sender, "blindspot.admin")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (!(sender instanceof Player)) {
                plugin.getMessages().send(sender, "player-only");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(ChatColor.RED + "Usage: /bs togglereveal <ores|storage|spawners|redstone|workstations|structures|caves|freecam|all>");
                return true;
            }
            RevealCategory cat = RevealCategory.parse(args[1]);
            if (cat == null) {
                sender.sendMessage(ChatColor.RED + "Unknown category: " + args[1]);
                return true;
            }
            Player p = (Player) sender;
            PlayerState state = plugin.getPlayerState(p.getUniqueId());
            if (state == null) return true;
            boolean next = state.toggleCategoryReveal(cat);
            state.clearWorldCaches();
            plugin.refreshPlayerChunks(p);
            plugin.getMessages().send(sender, "reveal-toggled", "%category%", cat.name(), "%state%", next ? "ON" : "OFF");
            return true;
        }

        if ("score".equals(sub)) {
            if (!hasPerm(sender, "blindspot.violations")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(ChatColor.RED + "Usage: /bs score <player>");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.getMessages().send(sender, "player-not-found", "%player%", args[1]);
                return true;
            }
            double score = plugin.getSuspicionTracker().getScore(target.getUniqueId());
            int count = plugin.getSuspicionTracker().getViolationCount(target.getUniqueId());
            plugin.getMessages().send(sender, "score-line",
                    "%player%", target.getName(),
                    "%score%", String.format("%.1f", score),
                    "%level%", cfg.classifyLevel(score),
                    "%violations%", String.valueOf(count));
            return true;
        }

        if ("violations".equals(sub)) {
            if (!hasPerm(sender, "blindspot.violations")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(ChatColor.RED + "Usage: /bs violations <player>");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.getMessages().send(sender, "player-not-found", "%player%", args[1]);
                return true;
            }
            List<SuspicionTracker.ViolationRecord> list = plugin.getSuspicionTracker().getViolations(target.getUniqueId());
            sender.sendMessage(ChatColor.AQUA + "Violations for " + target.getName() + " (" + list.size() + "):");
            int shown = 0;
            for (SuspicionTracker.ViolationRecord r : list) {
                if (shown++ >= 10) break;
                sender.sendMessage(ChatColor.GRAY + "- " + ChatColor.YELLOW + r.check + ChatColor.GRAY + ": "
                        + r.detail + " @ " + r.worldName + " (" + r.x + "," + r.y + "," + r.z + ") "
                        + ChatColor.RED + "[" + String.format("%.1f", r.totalScore) + "]");
            }
            return true;
        }

        if ("clear".equals(sub)) {
            if (!hasPerm(sender, "blindspot.violations.clear")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(ChatColor.RED + "Usage: /bs clear <player>");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                plugin.getMessages().send(sender, "player-not-found", "%player%", args[1]);
                return true;
            }
            int removed = plugin.getSuspicionTracker().clearPlayer(target.getUniqueId());
            plugin.getPunishmentEngine().resetPlayer(target.getUniqueId());
            plugin.getMessages().send(sender, "violations-cleared",
                    "%count%", String.valueOf(removed), "%player%", target.getName());
            return true;
        }

        if ("debug".equals(sub) || "why".equals(sub)) {
            Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player ? (Player) sender : null);
            if (target == null) {
                plugin.getMessages().send(sender, "player-not-found", "%player%", args.length >= 2 ? args[1] : "");
                return true;
            }
            PlayerState state = plugin.getPlayerState(target.getUniqueId());
            if (state == null) return true;
            plugin.getMessages().send(sender, "why-header", "%player%", target.getName());
            sender.sendMessage(ChatColor.GRAY + "World enabled: " + ChatColor.WHITE + cfg.isWorldEnabled(state.getWorldName()));
            sender.sendMessage(ChatColor.GRAY + "Xray bypassed: " + ChatColor.WHITE + plugin.isBypassedXray(state, cfg)
                    + ChatColor.GRAY + " | Freecam bypassed: " + ChatColor.WHITE + plugin.isBypassedFreecam(state, cfg)
                    + ChatColor.GRAY + " | ESP bypassed: " + ChatColor.WHITE + plugin.isBypassedEsp(state, cfg));
            sender.sendMessage(ChatColor.GRAY + "TestMode: " + ChatColor.WHITE + state.isTestMode()
                    + ChatColor.GRAY + " | OP: " + ChatColor.WHITE + state.isOp()
                    + " (op-bypass=" + cfg.isOpBypass() + ")");
            sender.sendMessage(ChatColor.GRAY + "Bedrock: " + ChatColor.WHITE + state.isBedrock()
                    + ChatColor.GRAY + " | Brand: " + ChatColor.WHITE + state.getClientBrand() + " (" + state.getClientVerdict() + ")");
            sender.sendMessage(ChatColor.GRAY + "Revealed blocks: " + ChatColor.WHITE + state.getRevealedBlocks().size()
                    + ChatColor.GRAY + " | Sticky: " + ChatColor.WHITE + state.getStickyRevealedBlocks().size());
            return true;
        }

        if ("bases".equals(sub)) {
            if (!hasPerm(sender, "blindspot.admin")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            List<String> templates = plugin.getDecoyManager().listBaseTemplates();
            sender.sendMessage(ChatColor.AQUA + "Fake base templates (" + templates.size() + ") in "
                    + plugin.getDecoyManager().getBasesDirectory().getName() + "/:");
            for (String t : templates) {
                sender.sendMessage(ChatColor.GRAY + "- " + ChatColor.WHITE + t);
            }
            return true;
        }

        if ("panel".equals(sub)) {
            if (!hasPerm(sender, "blindspot.panel")) {
                plugin.getMessages().send(sender, "no-permission");
                return true;
            }
            if (plugin.getWebPanelServer().isRunning()) {
                sender.sendMessage(ChatColor.GREEN + "Web Panel running at: " + ChatColor.WHITE
                        + plugin.getWebPanelServer().getUrl());
                sender.sendMessage(ChatColor.GRAY + "Auth token: " + ChatColor.YELLOW
                        + plugin.getWebPanelServer().getToken());
            } else {
                sender.sendMessage(ChatColor.GRAY + "Web Panel is disabled. Enable web-panel.enabled in config.yml.");
            }
            return true;
        }

        sendHelp(sender);
        return true;
    }

    private void sendHelp(CommandSender sender) {
        String ver = plugin.getDescription().getVersion();
        for (String line : plugin.getMessages().getList("help-lines")) {
            plugin.getMessages().sendRaw(sender, line.replace("%version%", ver));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("blindspot.command") && !sender.hasPermission("blindspot.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> out = new ArrayList<String>();
            for (String s : SUBCOMMANDS) {
                if (s.startsWith(prefix)) out.add(s);
            }
            return out;
        }
        if (args.length == 2 && "togglereveal".equalsIgnoreCase(args[0])) {
            List<String> out = new ArrayList<String>();
            String prefix = args[1].toUpperCase(Locale.ROOT);
            for (RevealCategory c : RevealCategory.values()) {
                if (c.name().startsWith(prefix)) out.add(c.name().toLowerCase(Locale.ROOT));
            }
            return out;
        }
        return null;
    }
}
