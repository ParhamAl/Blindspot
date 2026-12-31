package dev.blindspot.listener;

import dev.blindspot.BlindspotPlugin;
import dev.blindspot.command.BlindspotGui;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;

/**
 * Handles clicks inside Blindspot's admin GUIs safely.
 */
public final class GuiListener implements Listener {
    private final BlindspotPlugin plugin;

    public GuiListener(BlindspotPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof BlindspotGui.MenuHolder)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        if (!player.hasPermission("blindspot.admin") && !player.hasPermission("blindspot.command")) {
            player.closeInventory();
            return;
        }

        BlindspotGui.MenuHolder menu = (BlindspotGui.MenuHolder) holder;
        int slot = event.getRawSlot();
        if (menu.type == BlindspotGui.MenuType.MAIN) {
            if (slot == 10) {
                plugin.setRuntimeEnabled(!plugin.isRuntimeEnabled());
                player.sendMessage(ChatColor.AQUA + "Blindspot is now "
                        + (plugin.isRuntimeEnabled() ? ChatColor.GREEN + "ENABLED" : ChatColor.RED + "DISABLED"));
                BlindspotGui.openMain(player, plugin);
            } else if (slot == 12) {
                long ms = plugin.reloadAll();
                if (ms >= 0) {
                    plugin.getMessages().send(player, "reloaded", "%ms%", String.valueOf(ms));
                } else {
                    plugin.getMessages().send(player, "reload-failed", "%error%", "check console");
                }
                player.closeInventory();
            } else if (slot == 14) {
                BlindspotGui.openDetections(player, plugin);
            } else if (slot == 16) {
                BlindspotGui.openHiddenBlocks(player, plugin);
            }
        } else if (menu.type == BlindspotGui.MenuType.DETECTIONS || menu.type == BlindspotGui.MenuType.HIDDEN_BLOCKS) {
            if (slot == 49) {
                BlindspotGui.openMain(player, plugin);
            }
        }
    }
}
