package net.enelson.sopregioncore.core;

import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CoreType {

    private final String id;
    private final int radius;
    private final int startupSeconds;
    private final int shutdownSeconds;
    private final ItemStack placeItem;
    private final Map<CoreState, String> visuals;
    private final Map<String, String> flags;
    private final CoreProtectionRules protectionRules;

    public CoreType(String id,
                    int radius,
                    int startupSeconds,
                    int shutdownSeconds,
                    ItemStack placeItem,
                    Map<CoreState, String> visuals,
                    Map<String, String> flags,
                    CoreProtectionRules protectionRules) {
        this.id = id;
        this.radius = radius;
        this.startupSeconds = startupSeconds;
        this.shutdownSeconds = shutdownSeconds;
        this.placeItem = placeItem == null ? null : placeItem.clone();
        this.visuals = visuals == null ? Collections.<CoreState, String>emptyMap() : new LinkedHashMap<CoreState, String>(visuals);
        this.flags = flags == null ? Collections.<String, String>emptyMap() : new LinkedHashMap<String, String>(flags);
        this.protectionRules = protectionRules == null ? new CoreProtectionRules(true, true, true, true, true) : protectionRules;
    }

    public String getId() {
        return id;
    }

    public int getRadius() {
        return radius;
    }

    public int getStartupSeconds() {
        return startupSeconds;
    }

    public int getShutdownSeconds() {
        return shutdownSeconds;
    }

    public ItemStack getPlaceItem() {
        return placeItem == null ? null : placeItem.clone();
    }

    public String getVisual(CoreState state) {
        return visuals.get(state);
    }

    public Map<String, String> getFlags() {
        return Collections.unmodifiableMap(flags);
    }

    public CoreProtectionRules getProtectionRules() {
        return protectionRules;
    }
}
