package net.enelson.sopregioncore.listener;

import net.enelson.sopregioncore.SopRegionCorePlugin;
import net.enelson.sopregioncore.core.RegionCore;
import net.enelson.sopregioncore.gui.CoreInventoryHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class CoreInventoryListener implements Listener {

    private final SopRegionCorePlugin plugin;

    public CoreInventoryListener(SopRegionCorePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.NORMAL)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CoreInventoryHolder)) {
            return;
        }

        CoreInventoryHolder holder = (CoreInventoryHolder) event.getInventory().getHolder();
        RegionCore core = plugin.getCoreManager().getCore(holder.getCoreId());
        if (core == null) {
            event.setCancelled(true);
            return;
        }

        int rawSlot = event.getRawSlot();
        int inventorySize = event.getInventory().getSize();
        boolean topInventory = rawSlot >= 0 && rawSlot < inventorySize;

        if (topInventory) {
            if (rawSlot == plugin.getSettings().getStartSlot()) {
                event.setCancelled(true);
                if (event.getWhoClicked() instanceof Player && plugin.getCoreManager().startCore((Player) event.getWhoClicked(), core)) {
                    plugin.send((Player) event.getWhoClicked(), "core-started");
                    event.getWhoClicked().openInventory(plugin.getCoreManager().buildInventory(core));
                }
                return;
            }
            if (!plugin.getSettings().getFuelSlots().contains(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }

        ItemStack cursor = event.getCursor();
        ItemStack current = event.getCurrentItem();
        if (topInventory && cursor != null && cursor.getType() != org.bukkit.Material.AIR
                && (event.getAction() == InventoryAction.PLACE_ALL
                || event.getAction() == InventoryAction.PLACE_ONE
                || event.getAction() == InventoryAction.PLACE_SOME
                || event.getAction() == InventoryAction.SWAP_WITH_CURSOR)) {
            if (!plugin.getCoreManager().isValidFuel(cursor)) {
                event.setCancelled(true);
                return;
            }
        }

        if (!topInventory && event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            if (current == null || !plugin.getCoreManager().isValidFuel(current)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.NORMAL)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder() instanceof CoreInventoryHolder)) {
            return;
        }
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= event.getInventory().getSize()) {
                continue;
            }
            if (!plugin.getSettings().getFuelSlots().contains(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }
        if (!plugin.getCoreManager().isValidFuel(event.getOldCursor())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof CoreInventoryHolder)) {
            return;
        }
        CoreInventoryHolder holder = (CoreInventoryHolder) event.getInventory().getHolder();
        RegionCore core = plugin.getCoreManager().getCore(holder.getCoreId());
        if (core == null) {
            return;
        }
        plugin.getCoreManager().saveInventory(core, event.getInventory());
    }
}
