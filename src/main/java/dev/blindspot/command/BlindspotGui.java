package dev.blindspot.command;

import dev.blindspot.BlindspotPlugin;
import dev.blindspot.detection.ClientBrandChecker;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * Interactive inventory GUIs for Blindspot administration.
 */
public final class BlindspotGui {

    public enum MenuType {
        MAIN,
        DETECTIONS,
        HIDDEN_BLOCKS
    }

    public static final class MenuHolder implements InventoryHolder {
        public final MenuType type;
        private Inventory inventory;

        public MenuHolder(MenuType type) {
            this.type = type;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
    }

    private BlindspotGui() {
    }

    public static void openMain(Player player, BlindspotPlugin plugin) {
        MenuHolder holder = new MenuHolder(MenuType.MAIN);
        Inventory inv = Bukkit.createInventory(holder, 27, ChatColor.DARK_AQUA + "Blindspot Control Panel");
        holder.setInventory(inv);

        boolean active = plugin.isRuntimeEnabled();
        inv.setItem(10, item(
                active ? Material.LIME_DYE : Material.GRAY_DYE,
                active ? ChatColor.GREEN + "Protection: ENABLED" : ChatColor.RED + "Protection: DISABLED",
                ChatColor.GRAY + "Click to toggle global protection",
                ChatColor.DARK_GRAY + "TPS: " + String.format("%.2f", plugin.getTpsGovernor().getCurrentTps())
        ));

        inv.setItem(12, item(
                Material.CLOCK,
                ChatColor.YELLOW + "Reload Configs",
                ChatColor.GRAY + "Reload all 5 modular YAML files safely"
        ));

        inv.setItem(14, item(
                dev.blindspot.compat.MaterialRegistry.resolveFakeFallback("SPYGLASS", Material.COMPASS),
                ChatColor.AQUA + "Recent Client Detections",
                ChatColor.GRAY + "View client brands & verdicts",
                ChatColor.DARK_GRAY + "Entries: " + plugin.getClientBrandChecker().getRecentDetections().size()
        ));

        inv.setItem(16, item(
                Material.DIAMOND_ORE,
                ChatColor.LIGHT_PURPLE + "Protected Blocks",
                ChatColor.GRAY + "Inspect hidden material list",
                ChatColor.DARK_GRAY + "Count: " + plugin.getMaterialRegistry().getProtectedMaterials().size()
        ));

        inv.setItem(22, item(
                Material.BOOK,
                ChatColor.WHITE + "Live Stats",
                ChatColor.GRAY + "Indexed chunks: " + ChatColor.WHITE + plugin.getChunkIndexManager().getIndexedChunkCount(),
                ChatColor.GRAY + "Protected blocks: " + ChatColor.WHITE + plugin.getChunkIndexManager().getTotalProtectedBlocks(),
                ChatColor.GRAY + "Decoys tracked: " + ChatColor.WHITE + plugin.getDecoyManager().getTotalDecoys(),
                ChatColor.GRAY + "Server: " + ChatColor.WHITE + plugin.getVersionBridge().getServerSoftwareName()
                        + " (" + plugin.getVersionBridge().getServerVersion().name() + ")"
        ));

        player.openInventory(inv);
    }

    public static void openDetections(Player player, BlindspotPlugin plugin) {
        MenuHolder holder = new MenuHolder(MenuType.DETECTIONS);
        Inventory inv = Bukkit.createInventory(holder, 54, ChatColor.DARK_AQUA + "Blindspot - Client Detections");
        holder.setInventory(inv);

        SimpleDateFormat fmt = new SimpleDateFormat("HH:mm:ss");
        List<ClientBrandChecker.ClientDetection> list = plugin.getClientBrandChecker().getRecentDetections();
        int slot = 0;
        for (ClientBrandChecker.ClientDetection d : list) {
            if (slot >= 45) break;
            Material icon = "cheat client".equals(d.verdict) ? Material.REDSTONE_BLOCK
                    : ("suspect".equals(d.verdict) ? Material.GOLD_BLOCK : Material.EMERALD_BLOCK);
            inv.setItem(slot++, item(
                    icon,
                    ChatColor.YELLOW + d.playerName,
                    ChatColor.GRAY + "Brand: " + ChatColor.WHITE + d.brand,
                    ChatColor.GRAY + "Verdict: " + ChatColor.AQUA + d.verdict,
                    ChatColor.DARK_GRAY + "Time: " + fmt.format(new Date(d.timestampMs))
            ));
        }

        inv.setItem(49, item(Material.ARROW, ChatColor.YELLOW + "Back"));
        player.openInventory(inv);
    }

    public static void openHiddenBlocks(Player player, BlindspotPlugin plugin) {
        MenuHolder holder = new MenuHolder(MenuType.HIDDEN_BLOCKS);
        Inventory inv = Bukkit.createInventory(holder, 54, ChatColor.DARK_AQUA + "Blindspot - Hidden Blocks");
        holder.setInventory(inv);

        int slot = 0;
        for (Material m : plugin.getMaterialRegistry().getProtectedMaterials()) {
            if (slot >= 45) break;
            if (!m.isItem()) continue;
            inv.setItem(slot++, item(m, ChatColor.AQUA + m.name(), ChatColor.GRAY + "Protected by Anti-Xray"));
        }

        inv.setItem(49, item(Material.ARROW, ChatColor.YELLOW + "Back"));
        player.openInventory(inv);
    }

    private static ItemStack item(Material mat, String name, String... lore) {
        Material safe = (mat != null && mat.isItem()) ? mat : Material.PAPER;
        ItemStack stack = new ItemStack(safe);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            if (lore != null && lore.length > 0) {
                meta.setLore(new ArrayList<String>(Arrays.asList(lore)));
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
