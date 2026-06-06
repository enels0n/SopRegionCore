package net.enelson.sopregioncore.event;

import net.enelson.sopregioncore.core.RegionCore;
import org.bukkit.event.Event;

public abstract class RegionCoreEvent extends Event {

    private final RegionCore core;

    protected RegionCoreEvent(RegionCore core) {
        this.core = core;
    }

    public RegionCore getCore() {
        return core;
    }
}
