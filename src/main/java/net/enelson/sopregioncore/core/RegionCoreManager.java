package net.enelson.sopregioncore.core;

import net.enelson.sopli.lib.SopLib;
import net.enelson.sopregioncore.SopRegionCorePlugin;
import net.enelson.sopregioncore.config.PluginSettings;
import net.enelson.sopregioncore.event.RegionCoreMemberAddEvent;
import net.enelson.sopregioncore.event.RegionCoreMemberRemoveEvent;
import net.enelson.sopregioncore.event.RegionCorePlaceEvent;
import net.enelson.sopregioncore.event.RegionCoreStartEvent;
import net.enelson.sopregioncore.event.RegionCoreStateChangeEvent;
import net.enelson.sopregioncore.event.RegionCoreStopEvent;
import net.enelson.sopregioncore.event.RegionCoreStopReason;
import net.enelson.sopregioncore.integration.SopCustomBlocksHook;
import net.enelson.sopregioncore.integration.SopItemsCreatorHook;
import net.enelson.sopregioncore.wg.WorldGuardCoreService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class RegionCoreManager {

    private final SopRegionCorePlugin plugin;
    private final SopCustomBlocksHook customBlocksHook;
    private final SopItemsCreatorHook itemsCreatorHook;
    private final WorldGuardCoreService worldGuardCoreService;
    private final Map<String, RegionCore> coresById = new HashMap<String, RegionCore>();
    private final Map<String, String> coreByLocation = new HashMap<String, String>();
    private final File storageFile;
    private YamlConfiguration storageConfig;

    public RegionCoreManager(SopRegionCorePlugin plugin,
                             SopCustomBlocksHook customBlocksHook,
                             SopItemsCreatorHook itemsCreatorHook,
                             WorldGuardCoreService worldGuardCoreService) {
        this.plugin = plugin;
        this.customBlocksHook = customBlocksHook;
        this.itemsCreatorHook = itemsCreatorHook;
        this.worldGuardCoreService = worldGuardCoreService;
        this.storageFile = new File(plugin.getDataFolder(), "cores.yml");
        if (!storageFile.exists()) {
            try {
                storageFile.createNewFile();
            } catch (IOException e) {
                throw new IllegalStateException("Failed to create cores.yml", e);
            }
        }
        this.storageConfig = YamlConfiguration.loadConfiguration(storageFile);
        load();
    }

    public void tick() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (RegionCore core : coresById.values()) {
            changed |= tickCore(core, now);
        }
        if (changed) {
            save(false);
        }
    }

    public RegionCore findByLocation(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        return coresById.get(coreByLocation.get(toLocationKey(location)));
    }

    public RegionCore getCore(String coreId) {
        return coreId == null ? null : coresById.get(coreId);
    }

    public CoreType getCoreType(RegionCore core) {
        return core == null ? null : plugin.getSettings().getCoreTypes().get(core.getTypeId());
    }

    public RegionCore findAccessibleNearby(Player player) {
        List<RegionCore> cores = new ArrayList<RegionCore>(coresById.values());
        Collections.sort(cores, Comparator.comparingDouble(core -> {
            Location location = core.getLocation();
            return location == null ? Double.MAX_VALUE : location.distanceSquared(player.getLocation());
        }));
        for (RegionCore core : cores) {
            Location location = core.getLocation();
            if (location == null || !location.getWorld().equals(player.getWorld())) {
                continue;
            }
            if (location.distanceSquared(player.getLocation()) > 36.0D) {
                continue;
            }
            if (canAccessCore(player, core)) {
                return core;
            }
        }
        return null;
    }

    public Map<String, CoreType> getCoreTypes() {
        return plugin.getSettings().getCoreTypes();
    }

    public ItemStack createCoreItem(String typeId, int amount) {
        CoreType type = plugin.getSettings().getCoreTypes().get(typeId.toLowerCase(Locale.ROOT));
        if (type == null) {
            return null;
        }
        ItemStack item = type.getPlaceItem();
        if (item != null) {
            item.setAmount(Math.max(1, amount));
        }
        return item;
    }

    public String resolveCoreTypeFromItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || SopLib.getInstance() == null) {
            return null;
        }
        Object value = SopLib.getInstance().getItemUtils().getNBT(item, "SopRegionCore", String.class);
        return value == null ? null : String.valueOf(value).toLowerCase(Locale.ROOT);
    }

    public boolean placeCore(Player player, Location location, String typeId) {
        if (findByLocation(location) != null) {
            return false;
        }
        RegionCore core = new RegionCore(
                UUID.randomUUID().toString().replace("-", ""),
                typeId,
                location.getWorld().getName(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ(),
                player.getUniqueId().toString().toLowerCase(Locale.ROOT),
                null,
                CoreState.INACTIVE,
                0.0D,
                0.0D,
                System.currentTimeMillis(),
                System.currentTimeMillis(),
                new ArrayList<String>(),
                new ItemStack[plugin.getSettings().getFuelSlots().size()]
        );
        coresById.put(core.getId(), core);
        coreByLocation.put(toLocationKey(location), core.getId());
        applyVisual(core);
        Bukkit.getPluginManager().callEvent(new RegionCorePlaceEvent(player, core));
        save(true);
        return true;
    }

    public boolean breakCore(Player player, RegionCore core) {
        if (core == null || !canBreakCore(player, core)) {
            return false;
        }
        worldGuardCoreService.deleteRegion(core);
        removeVisual(core);
        if (core.getState().regionExists()) {
            Bukkit.getPluginManager().callEvent(new RegionCoreStopEvent(core, RegionCoreStopReason.BROKEN));
        }
        coresById.remove(core.getId());
        coreByLocation.remove(toLocationKey(core.getLocation()));
        save(true);
        return true;
    }

    public Inventory buildInventory(RegionCore core) {
        Inventory inventory = Bukkit.createInventory(new net.enelson.sopregioncore.gui.CoreInventoryHolder(core.getId()), 27, plugin.getSettings().getGuiTitle());
        ItemStack filler = SopLib.getInstance().getItemUtils().createItem(plugin.getSettings().getFillerMaterial().name(), 1, null, " ", null, null, null);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
        for (int i = 0; i < plugin.getSettings().getFuelSlots().size(); i++) {
            int slot = plugin.getSettings().getFuelSlots().get(i);
            inventory.setItem(slot, i < core.getMutableFuelInventory().length ? core.getMutableFuelInventory()[i] : null);
        }
        inventory.setItem(plugin.getSettings().getStatusSlot(), buildStatusItem(core));
        inventory.setItem(plugin.getSettings().getStartSlot(), buildStartButton(core));
        return inventory;
    }

    public void saveInventory(RegionCore core, Inventory inventory) {
        ItemStack[] contents = new ItemStack[plugin.getSettings().getFuelSlots().size()];
        for (int i = 0; i < plugin.getSettings().getFuelSlots().size(); i++) {
            contents[i] = inventory.getItem(plugin.getSettings().getFuelSlots().get(i));
        }
        core.setFuelInventory(contents);
        save(true);
    }

    public boolean canAccessCore(Player player, RegionCore core) {
        if (player.hasPermission("sopregioncore.admin") || player.hasPermission("sopregioncore.bypass.access")) {
            return true;
        }
        if (!core.getState().regionExists() || core.getOwnerUuid() == null) {
            if (plugin.getSettings().getStartupMode() == StartupMode.ANYONE) {
                return player.hasPermission("sopregioncore.use");
            }
            return core.getPlacerUuid().equalsIgnoreCase(player.getUniqueId().toString());
        }
        return isOwner(player, core) || core.isMember(player.getUniqueId());
    }

    public boolean canBreakCore(Player player, RegionCore core) {
        if (player.hasPermission("sopregioncore.admin")) {
            return true;
        }
        BreakMode mode = plugin.getSettings().getBreakMode();
        boolean activeState = core.getState().regionExists();
        switch (mode) {
            case NEVER:
                return false;
            case INACTIVE_ONLY:
                return !activeState && canAccessCore(player, core);
            case OWNER_WHEN_ACTIVE:
                return activeState ? isOwner(player, core) : canAccessCore(player, core);
            case ACCESS_ALWAYS:
                return canAccessCore(player, core);
            default:
                return false;
        }
    }

    public boolean addMember(Player actor, RegionCore core, OfflinePlayer target) {
        if (core == null || target == null || !isOwner(actor, core)) {
            return false;
        }
        boolean changed = core.addMember(target.getUniqueId());
        if (changed) {
            worldGuardCoreService.syncMembers(core);
            Bukkit.getPluginManager().callEvent(new RegionCoreMemberAddEvent(actor, target, core));
            save(true);
        }
        return changed;
    }

    public boolean removeMember(Player actor, RegionCore core, OfflinePlayer target) {
        if (core == null || target == null || !isOwner(actor, core)) {
            return false;
        }
        boolean changed = core.removeMember(target.getUniqueId());
        if (changed) {
            worldGuardCoreService.syncMembers(core);
            Bukkit.getPluginManager().callEvent(new RegionCoreMemberRemoveEvent(actor, target, core));
            save(true);
        }
        return changed;
    }

    public boolean startCore(Player player, RegionCore core) {
        if (core == null) {
            return false;
        }
        if (!canAccessCore(player, core)) {
            plugin.send(player, "startup-denied");
            return false;
        }
        if (core.getOwnerUuid() == null && plugin.getSettings().getStartupMode() == StartupMode.PLACER_ONLY
                && !core.getPlacerUuid().equalsIgnoreCase(player.getUniqueId().toString())) {
            plugin.send(player, "startup-denied");
            return false;
        }
        CoreType type = plugin.getSettings().getCoreTypes().get(core.getTypeId());
        if (type == null) {
            return false;
        }
        if (countOwnedCores(player.getUniqueId().toString()) >= getCoreLimit(player)) {
            plugin.send(player, "limit-reached");
            return false;
        }
        if (!hasAnyFuel(core)) {
            plugin.send(player, "no-fuel");
            return false;
        }
        String conflict = findStartupConflict(player, core, type);
        if (conflict != null) {
            if ("__core__".equals(conflict)) {
                plugin.send(player, "conflict-core");
            } else {
                plugin.send(player, "conflict-region", "region", conflict);
            }
            return false;
        }
        core.setOwnerUuid(player.getUniqueId().toString().toLowerCase(Locale.ROOT));
        if (core.getCurrentRadius() <= 0.0D) {
            core.setCurrentRadius(1.0D);
        }
        setCoreState(core, CoreState.STARTING);
        core.setLastTickMillis(System.currentTimeMillis());
        applyVisual(core);
        try {
            worldGuardCoreService.createOrUpdateRegion(core, type);
        } catch (Exception exception) {
            plugin.getLogger().warning("Failed to create region for core " + core.getId() + ": " + exception.getMessage());
            return false;
        }
        Bukkit.getPluginManager().callEvent(new RegionCoreStartEvent(player, core, type));
        save(true);
        return true;
    }

    public List<String> getMemberNames(RegionCore core) {
        List<String> out = new ArrayList<String>();
        for (String member : core.getMembers()) {
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(UUID.fromString(member));
            out.add(offlinePlayer.getName() == null ? member : offlinePlayer.getName());
        }
        return out;
    }

    public void shutdown() {
        for (RegionCore core : coresById.values()) {
            if (core.getState().regionExists()) {
                Bukkit.getPluginManager().callEvent(new RegionCoreStopEvent(core, RegionCoreStopReason.RELOAD));
            }
        }
        save(true);
    }

    private boolean tickCore(RegionCore core, long now) {
        CoreType type = plugin.getSettings().getCoreTypes().get(core.getTypeId());
        if (type == null) {
            return false;
        }
        long elapsedMillis = Math.max(0L, now - core.getLastTickMillis());
        if (elapsedMillis <= 0L) {
            return false;
        }
        core.setLastTickMillis(now);

        boolean changed = false;
        if (core.getState().regionExists()) {
            changed |= consumeFuel(core, elapsedMillis);
        }

        if (core.getState() == CoreState.STARTING) {
            double delta = (type.getRadius() / (double) type.getStartupSeconds()) * (elapsedMillis / 1000.0D);
            core.setCurrentRadius(Math.min(type.getRadius(), core.getCurrentRadius() + delta));
            if (core.getCurrentRadius() >= type.getRadius()) {
                setCoreState(core, CoreState.ACTIVE);
                changed = true;
            }
            changed = true;
        } else if (core.getState() == CoreState.FUEL_DEPLETED) {
            if (hasAnyFuel(core) || core.getBufferedFuelSeconds() > 0.0D) {
                setCoreState(core, core.getCurrentRadius() >= type.getRadius() ? CoreState.ACTIVE : CoreState.STARTING);
            } else {
                setCoreState(core, CoreState.SHRINKING);
            }
            changed = true;
        } else if (core.getState() == CoreState.SHRINKING) {
            if (hasAnyFuel(core) || core.getBufferedFuelSeconds() > 0.0D) {
                setCoreState(core, CoreState.STARTING);
                changed = true;
            } else {
                double delta = (type.getRadius() / (double) type.getShutdownSeconds()) * (elapsedMillis / 1000.0D);
                core.setCurrentRadius(Math.max(0.0D, core.getCurrentRadius() - delta));
                changed = true;
                if (core.getCurrentRadius() <= 0.0D) {
                    worldGuardCoreService.deleteRegion(core);
                    setCoreState(core, CoreState.INACTIVE);
                    core.clearOwnerAndMembers();
                    Bukkit.getPluginManager().callEvent(new RegionCoreStopEvent(core, RegionCoreStopReason.FUEL_DEPLETED));
                }
            }
        }

        if (changed) {
            syncRuntime(core, type);
        } else if (now - core.getLastPersistMillis() >= plugin.getSettings().getSaveIntervalMillis()) {
            core.setLastPersistMillis(now);
            save(false);
        }
        return changed;
    }

    private boolean consumeFuel(RegionCore core, long elapsedMillis) {
        boolean changed = false;
        core.setBufferedFuelSeconds(core.getBufferedFuelSeconds() - (elapsedMillis / 1000.0D));
        while (core.getBufferedFuelSeconds() <= 0.0D) {
            FuelDefinition nextFuel = pullNextFuel(core);
            if (nextFuel == null) {
                if (core.getState() == CoreState.ACTIVE || core.getState() == CoreState.STARTING) {
                    setCoreState(core, CoreState.FUEL_DEPLETED);
                    plugin.broadcast("shrinking");
                }
                core.setBufferedFuelSeconds(0.0D);
                return true;
            }
            core.setBufferedFuelSeconds(core.getBufferedFuelSeconds() + nextFuel.getBurnSeconds());
            changed = true;
        }
        return changed;
    }

    private FuelDefinition pullNextFuel(RegionCore core) {
        ItemStack[] contents = core.getMutableFuelInventory();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            FuelDefinition definition = matchFuel(item);
            if (definition == null) {
                continue;
            }
            item.setAmount(item.getAmount() - 1);
            if (item.getAmount() <= 0) {
                contents[i] = null;
            }
            return definition;
        }
        return null;
    }

    private FuelDefinition matchFuel(ItemStack item) {
        if (item == null) {
            return null;
        }
        for (FuelDefinition fuel : plugin.getSettings().getFuels().values()) {
            if (matchesItemKey(item, fuel.getItemKey())) {
                return fuel;
            }
        }
        return null;
    }

    public boolean isValidFuel(ItemStack item) {
        return matchFuel(item) != null;
    }

    private boolean matchesItemKey(ItemStack item, String key) {
        if (key == null || key.trim().isEmpty() || item == null || item.getType() == Material.AIR) {
            return false;
        }
        if (key.toLowerCase(Locale.ROOT).startsWith("sopitemscreator:")) {
            String id = key.substring("SopItemsCreator:".length());
            ItemStack preset = itemsCreatorHook.getPresetItem(id);
            if (preset == null) {
                return false;
            }
            ItemStack normalized = item.clone();
            normalized.setAmount(1);
            ItemStack normalizedPreset = preset.clone();
            normalizedPreset.setAmount(1);
            return normalized.isSimilar(normalizedPreset);
        }
        try {
            return item.getType() == Material.valueOf(key.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    private boolean hasAnyFuel(RegionCore core) {
        if (core.getBufferedFuelSeconds() > 0.0D) {
            return true;
        }
        for (ItemStack item : core.getMutableFuelInventory()) {
            if (isValidFuel(item)) {
                return true;
            }
        }
        return false;
    }

    private void syncRuntime(RegionCore core, CoreType type) {
        applyVisual(core);
        if (core.getState().regionExists()) {
            try {
                worldGuardCoreService.createOrUpdateRegion(core, type);
            } catch (Exception exception) {
                plugin.getLogger().warning("Failed to sync region for core " + core.getId() + ": " + exception.getMessage());
            }
        } else {
            worldGuardCoreService.deleteRegion(core);
        }
        core.setLastPersistMillis(System.currentTimeMillis());
    }

    private void applyVisual(RegionCore core) {
        Location location = core.getLocation();
        if (location == null || location.getWorld() == null) {
            return;
        }
        String visual = plugin.getSettings().getCoreTypes().get(core.getTypeId()).getVisual(core.getState());
        if (visual == null || visual.trim().isEmpty()) {
            visual = "IRON_BLOCK";
        }
        if (customBlocksHook.isCustomBlock(location)) {
            customBlocksHook.removeBlock(location);
        }
        if (visual.toLowerCase(Locale.ROOT).startsWith("sopcustomblocks:")) {
            String id = visual.substring("SopCustomBlocks:".length());
            customBlocksHook.placeBlock(id, location);
            return;
        }
        location.getBlock().setType(parseMaterial(visual));
    }

    private void removeVisual(RegionCore core) {
        Location location = core.getLocation();
        if (location == null || location.getWorld() == null) {
            return;
        }
        if (customBlocksHook.isCustomBlock(location)) {
            customBlocksHook.removeBlock(location);
        }
        location.getBlock().setType(Material.AIR);
    }

    private Material parseMaterial(String raw) {
        try {
            return Material.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return Material.BARRIER;
        }
    }

    private boolean isOwner(Player player, RegionCore core) {
        return player != null && core.getOwnerUuid() != null && core.getOwnerUuid().equalsIgnoreCase(player.getUniqueId().toString());
    }

    private int countOwnedCores(String uuid) {
        int count = 0;
        for (RegionCore core : coresById.values()) {
            if (uuid.equalsIgnoreCase(core.getOwnerUuid()) && core.getState().regionExists()) {
                count++;
            }
        }
        return count;
    }

    private int getCoreLimit(Player player) {
        if (player.hasPermission("sopregioncore.bypass.limit")) {
            return Integer.MAX_VALUE;
        }
        int limit = 0;
        for (org.bukkit.permissions.PermissionAttachmentInfo permission : player.getEffectivePermissions()) {
            if (!permission.getValue()) {
                continue;
            }
            String name = permission.getPermission().toLowerCase(Locale.ROOT);
            if (!name.startsWith("sopregioncore.limit.")) {
                continue;
            }
            try {
                limit = Math.max(limit, Integer.parseInt(name.substring("sopregioncore.limit.".length())));
            } catch (NumberFormatException ignored) {
            }
        }
        return limit > 0 ? limit : 1;
    }

    private String findStartupConflict(Player starter, RegionCore core, CoreType type) {
        Location location = core.getLocation();
        if (location == null) {
            return "__core__";
        }

        for (RegionCore other : coresById.values()) {
            if (other == core || !other.getState().isWorkingState()) {
                continue;
            }
            if (!other.getWorldName().equalsIgnoreCase(core.getWorldName())) {
                continue;
            }
            if (circlesOverlap(core, type.getRadius(), other)) {
                if (other.getOwnerUuid() != null && other.getOwnerUuid().equalsIgnoreCase(starter.getUniqueId().toString())) {
                    continue;
                }
                return "__core__";
            }
        }

        List<String> regionIds = worldGuardCoreService.findIntersectingRegionIds(location, type.getRadius());
        for (String regionId : regionIds) {
            if (regionId.equalsIgnoreCase(core.getRegionId())) {
                continue;
            }
            if (regionId.startsWith("src_")) {
                continue;
            }
            if (plugin.getSettings().getAllowedOverlapRegionIds().contains(regionId.toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (starter.hasPermission("sopregioncore.overlap.*") || starter.hasPermission("sopregioncore.overlap." + regionId.toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (worldGuardCoreService.isPlayerMemberOrOwner(starter, worldGuardCoreService.getRegion(location.getWorld(), regionId))) {
                continue;
            }
            return regionId;
        }
        return null;
    }

    private boolean circlesOverlap(RegionCore first, int firstRadius, RegionCore second) {
        double dx = first.getBlockX() - second.getBlockX();
        double dz = first.getBlockZ() - second.getBlockZ();
        double maxDistance = firstRadius + plugin.getSettings().getCoreTypes().get(second.getTypeId()).getRadius();
        return (dx * dx + dz * dz) <= (maxDistance * maxDistance);
    }

    private void load() {
        coresById.clear();
        coreByLocation.clear();
        storageConfig = YamlConfiguration.loadConfiguration(storageFile);
        ConfigurationSection coresSection = storageConfig.getConfigurationSection("cores");
        if (coresSection == null) {
            return;
        }
        for (String coreId : coresSection.getKeys(false)) {
            ConfigurationSection section = coresSection.getConfigurationSection(coreId);
            if (section == null) {
                continue;
            }
            ItemStack[] contents = new ItemStack[Math.max(1, plugin.getSettings().getFuelSlots().size())];
            List<?> rawItems = section.getList("fuel-inventory");
            if (rawItems != null) {
                for (int i = 0; i < contents.length && i < rawItems.size(); i++) {
                    Object value = rawItems.get(i);
                    contents[i] = value instanceof ItemStack ? ((ItemStack) value).clone() : null;
                }
            }
            RegionCore core = new RegionCore(
                    coreId,
                    section.getString("type"),
                    section.getString("world"),
                    section.getInt("x"),
                    section.getInt("y"),
                    section.getInt("z"),
                    section.getString("placer-uuid"),
                    section.getString("owner-uuid"),
                    CoreState.valueOf(section.getString("state", CoreState.INACTIVE.name())),
                    section.getDouble("current-radius", 0.0D),
                    section.getDouble("buffered-fuel-seconds", 0.0D),
                    section.getLong("last-tick-millis", System.currentTimeMillis()),
                    section.getLong("last-persist-millis", System.currentTimeMillis()),
                    section.getStringList("members"),
                    contents
            );
            coresById.put(core.getId(), core);
            coreByLocation.put(toLocationKey(core.getLocation()), core.getId());
            syncRuntime(core, plugin.getSettings().getCoreTypes().get(core.getTypeId()));
        }
        save(true);
    }

    private void save(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && !needsSave(now)) {
            return;
        }
        storageConfig.set("cores", null);
        for (RegionCore core : coresById.values()) {
            String path = "cores." + core.getId();
            storageConfig.set(path + ".type", core.getTypeId());
            storageConfig.set(path + ".world", core.getWorldName());
            storageConfig.set(path + ".x", core.getBlockX());
            storageConfig.set(path + ".y", core.getBlockY());
            storageConfig.set(path + ".z", core.getBlockZ());
            storageConfig.set(path + ".placer-uuid", core.getPlacerUuid());
            storageConfig.set(path + ".owner-uuid", core.getOwnerUuid());
            storageConfig.set(path + ".state", core.getState().name());
            storageConfig.set(path + ".current-radius", core.getCurrentRadius());
            storageConfig.set(path + ".buffered-fuel-seconds", core.getBufferedFuelSeconds());
            storageConfig.set(path + ".last-tick-millis", core.getLastTickMillis());
            storageConfig.set(path + ".last-persist-millis", now);
            storageConfig.set(path + ".members", new ArrayList<String>(core.getMembers()));
            storageConfig.set(path + ".fuel-inventory", Arrays.asList(core.getFuelInventory()));
            core.setLastPersistMillis(now);
        }
        try {
            storageConfig.save(storageFile);
        } catch (IOException exception) {
            plugin.getLogger().warning("Failed to save cores.yml: " + exception.getMessage());
        }
    }

    private boolean needsSave(long now) {
        for (RegionCore core : coresById.values()) {
            if (now - core.getLastPersistMillis() >= plugin.getSettings().getSaveIntervalMillis()) {
                return true;
            }
        }
        return false;
    }

    private String toLocationKey(Location location) {
        return location.getWorld().getName().toLowerCase(Locale.ROOT) + ":" + location.getBlockX() + ":" + location.getBlockY() + ":" + location.getBlockZ();
    }

    private ItemStack buildStatusItem(RegionCore core) {
        CoreType type = plugin.getSettings().getCoreTypes().get(core.getTypeId());
        List<String> lore = new ArrayList<String>();
        lore.add(plugin.resolve("info-line-1", "state", core.getState().name().toLowerCase(Locale.ROOT)));
        lore.add(plugin.resolve("info-line-2", "owner", resolveOwnerName(core)));
        lore.add(plugin.resolve("info-line-3",
                "radius", String.valueOf((int) Math.floor(core.getCurrentRadius())),
                "max_radius", String.valueOf(type.getRadius())));
        lore.add(plugin.resolve("info-line-4", "fuel", String.format(Locale.US, "%.0f s", totalFuelSeconds(core))));
        return SopLib.getInstance().getItemUtils().createItem("BOOK", 1, null, "&eCore Status", null, lore, null);
    }

    private ItemStack buildStartButton(RegionCore core) {
        String name = core.getState() == CoreState.INACTIVE || core.getState() == CoreState.SHRINKING || core.getState() == CoreState.FUEL_DEPLETED
                ? "&aStart Core"
                : "&6Core Running";
        return SopLib.getInstance().getItemUtils().createItem(
                core.getState() == CoreState.ACTIVE ? "LIME_WOOL" : "EMERALD",
                1,
                null,
                name,
                null,
                Collections.singletonList("&7Click to start or resume the core."),
                null
        );
    }

    private String resolveOwnerName(RegionCore core) {
        if (core.getOwnerUuid() == null) {
            return "-";
        }
        OfflinePlayer player = Bukkit.getOfflinePlayer(UUID.fromString(core.getOwnerUuid()));
        return player.getName() == null ? core.getOwnerUuid() : player.getName();
    }

    private double totalFuelSeconds(RegionCore core) {
        double total = core.getBufferedFuelSeconds();
        for (ItemStack item : core.getMutableFuelInventory()) {
            FuelDefinition definition = matchFuel(item);
            if (definition != null && item != null) {
                total += definition.getBurnSeconds() * item.getAmount();
            }
        }
        return total;
    }

    private void setCoreState(RegionCore core, CoreState newState) {
        CoreState oldState = core.getState();
        if (oldState == newState) {
            return;
        }
        core.setState(newState);
        Bukkit.getPluginManager().callEvent(new RegionCoreStateChangeEvent(core, oldState, newState));
    }
}
