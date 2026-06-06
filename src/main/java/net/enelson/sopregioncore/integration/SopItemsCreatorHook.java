package net.enelson.sopregioncore.integration;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

public final class SopItemsCreatorHook {

    public boolean isAvailable() {
        return Bukkit.getPluginManager().getPlugin("SopItemsCreator") != null;
    }

    public ItemStack getPresetItem(String id) {
        try {
            Object plugin = Class.forName("net.enelson.sopitemscreator.SopItemsCreator").getMethod("getInstance").invoke(null);
            if (plugin == null) {
                return null;
            }
            Object utils = plugin.getClass().getMethod("getUtils").invoke(plugin);
            Method method = utils.getClass().getMethod("getPresetItem", String.class);
            return (ItemStack) method.invoke(utils, id);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
