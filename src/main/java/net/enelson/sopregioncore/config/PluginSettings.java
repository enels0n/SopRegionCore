package net.enelson.sopregioncore.config;

import net.enelson.sopli.lib.SopLib;
import net.enelson.sopregioncore.core.BreakMode;
import net.enelson.sopregioncore.core.CoreProtectionRules;
import net.enelson.sopregioncore.core.CoreState;
import net.enelson.sopregioncore.core.CoreType;
import net.enelson.sopregioncore.core.FuelDefinition;
import net.enelson.sopregioncore.core.StartupMode;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PluginSettings {

    private final StartupMode startupMode;
    private final BreakMode breakMode;
    private final Set<String> allowedOverlapRegionIds;
    private final Map<String, CoreType> coreTypes;
    private final Map<String, FuelDefinition> fuels;
    private final String guiTitle;
    private final List<Integer> fuelSlots;
    private final int startSlot;
    private final int statusSlot;
    private final Material fillerMaterial;
    private final long saveIntervalMillis;

    private PluginSettings(StartupMode startupMode,
                           BreakMode breakMode,
                           Set<String> allowedOverlapRegionIds,
                           Map<String, CoreType> coreTypes,
                           Map<String, FuelDefinition> fuels,
                           String guiTitle,
                           List<Integer> fuelSlots,
                           int startSlot,
                           int statusSlot,
                           Material fillerMaterial,
                           long saveIntervalMillis) {
        this.startupMode = startupMode;
        this.breakMode = breakMode;
        this.allowedOverlapRegionIds = allowedOverlapRegionIds;
        this.coreTypes = coreTypes;
        this.fuels = fuels;
        this.guiTitle = guiTitle;
        this.fuelSlots = fuelSlots;
        this.startSlot = startSlot;
        this.statusSlot = statusSlot;
        this.fillerMaterial = fillerMaterial;
        this.saveIntervalMillis = saveIntervalMillis;
    }

    public static PluginSettings load(FileConfiguration config) {
        StartupMode startupMode = StartupMode.fromConfig(config.getString("ownership.startup-mode", "placer_only"));
        BreakMode breakMode = BreakMode.fromConfig(config.getString("breaking.mode", "owner_when_active"));

        Set<String> allowedOverlap = new LinkedHashSet<String>();
        for (String entry : config.getStringList("overlap.allowed-region-ids")) {
            if (entry != null && !entry.trim().isEmpty()) {
                allowedOverlap.add(entry.trim().toLowerCase());
            }
        }

        Map<String, CoreType> coreTypes = new LinkedHashMap<String, CoreType>();
        ConfigurationSection coreTypesSection = config.getConfigurationSection("core-types");
        if (coreTypesSection != null) {
            for (String typeId : coreTypesSection.getKeys(false)) {
                ConfigurationSection section = coreTypesSection.getConfigurationSection(typeId);
                if (section == null) {
                    continue;
                }
                ItemStack placeItem = buildPlaceItem(typeId, section.getConfigurationSection("place-item"));
                EnumMap<CoreState, String> visuals = new EnumMap<CoreState, String>(CoreState.class);
                ConfigurationSection visualsSection = section.getConfigurationSection("visuals");
                if (visualsSection != null) {
                    visuals.put(CoreState.INACTIVE, visualsSection.getString("inactive", "LIGHT_GRAY_WOOL"));
                    visuals.put(CoreState.STARTING, visualsSection.getString("starting", "YELLOW_WOOL"));
                    visuals.put(CoreState.ACTIVE, visualsSection.getString("active", "LIME_WOOL"));
                    visuals.put(CoreState.FUEL_DEPLETED, visualsSection.getString("fuel_depleted", "RED_WOOL"));
                    visuals.put(CoreState.SHRINKING, visualsSection.getString("shrinking", "BLACK_WOOL"));
                }
                Map<String, String> flags = new LinkedHashMap<String, String>();
                ConfigurationSection flagsSection = section.getConfigurationSection("flags");
                if (flagsSection != null) {
                    for (String key : flagsSection.getKeys(false)) {
                        flags.put(key, String.valueOf(flagsSection.get(key)));
                    }
                }
                ConfigurationSection protectionSection = section.getConfigurationSection("core-protection");
                CoreProtectionRules protectionRules = new CoreProtectionRules(
                        protectionSection == null || protectionSection.getBoolean("explosions", true),
                        protectionSection == null || protectionSection.getBoolean("tnt", true),
                        protectionSection == null || protectionSection.getBoolean("creeper", true),
                        protectionSection == null || protectionSection.getBoolean("pistons", true),
                        protectionSection == null || protectionSection.getBoolean("burn", true)
                );
                coreTypes.put(typeId.toLowerCase(), new CoreType(
                        typeId.toLowerCase(),
                        Math.max(1, section.getInt("radius", 16)),
                        Math.max(1, section.getInt("startup-seconds", 10)),
                        Math.max(1, section.getInt("shutdown-seconds", 600)),
                        placeItem,
                        visuals,
                        flags,
                        protectionRules
                ));
            }
        }

        Map<String, FuelDefinition> fuels = new LinkedHashMap<String, FuelDefinition>();
        ConfigurationSection fuelsSection = config.getConfigurationSection("fuels");
        if (fuelsSection != null) {
            for (String fuelId : fuelsSection.getKeys(false)) {
                ConfigurationSection section = fuelsSection.getConfigurationSection(fuelId);
                if (section == null) {
                    continue;
                }
                fuels.put(fuelId.toLowerCase(), new FuelDefinition(
                        fuelId.toLowerCase(),
                        section.getString("item", ""),
                        Math.max(1L, section.getLong("burn-seconds", 60L))
                ));
            }
        }

        return new PluginSettings(
                startupMode,
                breakMode,
                allowedOverlap,
                coreTypes,
                fuels,
                SopLib.getInstance().getTextUtils().color(config.getString("gui.title", "&8Region Core")),
                Collections.unmodifiableList(new ArrayList<Integer>(config.getIntegerList("gui.fuel-slots"))),
                config.getInt("gui.start-slot", 22),
                config.getInt("gui.status-slot", 4),
                parseMaterial(config.getString("gui.filler-material", "BLACK_STAINED_GLASS_PANE")),
                Math.max(5L, config.getLong("storage.save-interval-seconds", 30L)) * 1000L
        );
    }

    private static ItemStack buildPlaceItem(String typeId, ConfigurationSection section) {
        String material = section != null ? section.getString("material", "HEART_OF_THE_SEA") : "HEART_OF_THE_SEA";
        Object modelData = section != null && section.contains("model-data") ? Integer.valueOf(section.getInt("model-data")) : null;
        String name = section != null ? section.getString("name", "&b" + typeId) : "&b" + typeId;
        List<String> lore = section != null ? section.getStringList("lore") : Collections.<String>emptyList();
        List<String> nbts = new ArrayList<String>();
        nbts.add("SopRegionCore::" + typeId.toLowerCase());
        return SopLib.getInstance().getItemUtils().createItem(material, 1, modelData, name, null, lore, nbts);
    }

    private static Material parseMaterial(String raw) {
        try {
            return Material.valueOf(raw == null ? "BLACK_STAINED_GLASS_PANE" : raw.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return Material.BLACK_STAINED_GLASS_PANE;
        }
    }

    public StartupMode getStartupMode() {
        return startupMode;
    }

    public BreakMode getBreakMode() {
        return breakMode;
    }

    public Set<String> getAllowedOverlapRegionIds() {
        return allowedOverlapRegionIds;
    }

    public Map<String, CoreType> getCoreTypes() {
        return coreTypes;
    }

    public Map<String, FuelDefinition> getFuels() {
        return fuels;
    }

    public String getGuiTitle() {
        return guiTitle;
    }

    public List<Integer> getFuelSlots() {
        return fuelSlots;
    }

    public int getStartSlot() {
        return startSlot;
    }

    public int getStatusSlot() {
        return statusSlot;
    }

    public Material getFillerMaterial() {
        return fillerMaterial;
    }

    public long getSaveIntervalMillis() {
        return saveIntervalMillis;
    }
}
