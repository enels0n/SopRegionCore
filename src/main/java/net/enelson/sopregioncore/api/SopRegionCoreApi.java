package net.enelson.sopregioncore.api;

import net.enelson.sopregioncore.SopRegionCorePlugin;
import net.enelson.sopregioncore.core.CoreType;
import net.enelson.sopregioncore.core.RegionCore;
import net.enelson.sopregioncore.core.RegionCoreManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.Map;

public final class SopRegionCoreApi {

    private SopRegionCoreApi() {
    }

    public static SopRegionCorePlugin getPlugin() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("SopRegionCore");
        return plugin instanceof SopRegionCorePlugin ? (SopRegionCorePlugin) plugin : null;
    }

    public static boolean isAvailable() {
        return getPlugin() != null;
    }

    public static RegionCoreManager getManager() {
        SopRegionCorePlugin plugin = getPlugin();
        return plugin == null ? null : plugin.getCoreManager();
    }

    public static RegionCore findCore(Location location) {
        RegionCoreManager manager = getManager();
        return manager == null ? null : manager.findByLocation(location);
    }

    public static RegionCore getCore(String coreId) {
        RegionCoreManager manager = getManager();
        return manager == null ? null : manager.getCore(coreId);
    }

    public static Map<String, CoreType> getCoreTypes() {
        RegionCoreManager manager = getManager();
        return manager == null ? Collections.<String, CoreType>emptyMap() : manager.getCoreTypes();
    }
}
