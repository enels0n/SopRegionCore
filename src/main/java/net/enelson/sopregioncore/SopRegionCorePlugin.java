package net.enelson.sopregioncore;

import net.enelson.sopli.lib.SopLib;
import net.enelson.sopli.lib.text.TextUtils;
import net.enelson.sopregioncore.command.RegionCoreCommand;
import net.enelson.sopregioncore.config.PluginSettings;
import net.enelson.sopregioncore.core.RegionCoreManager;
import net.enelson.sopregioncore.integration.SopCustomBlocksHook;
import net.enelson.sopregioncore.integration.SopItemsCreatorHook;
import net.enelson.sopregioncore.listener.CoreBlockListener;
import net.enelson.sopregioncore.listener.CoreInventoryListener;
import net.enelson.sopregioncore.wg.WorldGuardCoreService;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class SopRegionCorePlugin extends JavaPlugin {

    private PluginSettings settings;
    private TextUtils textUtils;
    private RegionCoreManager coreManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.textUtils = SopLib.getInstance() != null ? SopLib.getInstance().getTextUtils() : new TextUtils();
        reloadPlugin();

        RegionCoreCommand command = new RegionCoreCommand(this);
        getCommand("sopregioncore").setExecutor(command);
        getCommand("sopregioncore").setTabCompleter(command);

        getServer().getPluginManager().registerEvents(new CoreBlockListener(this), this);
        getServer().getPluginManager().registerEvents(new CoreInventoryListener(this), this);
        getServer().getScheduler().runTaskTimer(this, new Runnable() {
            @Override
            public void run() {
                coreManager.tick();
            }
        }, 20L, 20L);
    }

    @Override
    public void onDisable() {
        if (coreManager != null) {
            coreManager.shutdown();
        }
    }

    public void reloadPlugin() {
        if (this.coreManager != null) {
            this.coreManager.shutdown();
        }
        reloadConfig();
        this.settings = PluginSettings.load(getConfig());
        this.coreManager = new RegionCoreManager(this, new SopCustomBlocksHook(), new SopItemsCreatorHook(), new WorldGuardCoreService());
    }

    public PluginSettings getSettings() {
        return settings;
    }

    public RegionCoreManager getCoreManager() {
        return coreManager;
    }

    public String color(String text) {
        return textUtils.color(text == null ? "" : text);
    }

    public String message(String key) {
        return color(getConfig().getString("messages.prefix", "") + getConfig().getString("messages." + key, key));
    }

    public String resolve(String key, String... replacements) {
        String resolved = message(key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            resolved = resolved.replace("%" + replacements[i] + "%", replacements[i + 1]);
        }
        return resolved;
    }

    public void send(CommandSender sender, String key, String... replacements) {
        sender.sendMessage(resolve(key, replacements));
    }

    public void broadcast(String key, String... replacements) {
        getServer().broadcastMessage(resolve(key, replacements));
    }
}
