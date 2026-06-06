package net.enelson.sopregioncore.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class CoreInventoryHolder implements InventoryHolder {

    private final String coreId;

    public CoreInventoryHolder(String coreId) {
        this.coreId = coreId;
    }

    public String getCoreId() {
        return coreId;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
