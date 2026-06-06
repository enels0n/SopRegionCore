package net.enelson.sopregioncore.integration;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;

public final class SopCustomBlocksHook {

    private Object getService() {
        try {
            Object plugin = Class.forName("net.enelson.sopcustomblocks.SopCustomBlocks").getMethod("getInstance").invoke(null);
            if (plugin == null) {
                return null;
            }
            return plugin.getClass().getMethod("getApi").invoke(plugin);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public boolean isAvailable() {
        return Bukkit.getPluginManager().getPlugin("SopCustomBlocks") != null && getService() != null;
    }

    public void placeBlock(String id, Location location) {
        Object service = getService();
        if (service == null) {
            return;
        }
        try {
            Method method = service.getClass().getMethod("placeBlock", String.class, Location.class);
            method.invoke(service, id, location);
        } catch (Throwable ignored) {
        }
    }

    public boolean removeBlock(Location location) {
        Object service = getService();
        if (service == null) {
            return false;
        }
        try {
            Method method = service.getClass().getMethod("removeBlock", Location.class);
            return (Boolean) method.invoke(service, location);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean isCustomBlock(Location location) {
        Object service = getService();
        if (service == null) {
            return false;
        }
        try {
            Method method = service.getClass().getMethod("isCustomBlock", Location.class);
            return (Boolean) method.invoke(service, location);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public String getItemBlockId(ItemStack item) {
        Object service = getService();
        if (service == null) {
            return null;
        }
        try {
            Method method = service.getClass().getMethod("getItemBlockId", ItemStack.class);
            return (String) method.invoke(service, item);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
