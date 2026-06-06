package net.enelson.sopregioncore.event;

import net.enelson.sopregioncore.core.RegionCore;
import org.bukkit.event.HandlerList;

public final class RegionCoreStopEvent extends RegionCoreEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final RegionCoreStopReason reason;

    public RegionCoreStopEvent(RegionCore core, RegionCoreStopReason reason) {
        super(core);
        this.reason = reason;
    }

    public RegionCoreStopReason getReason() {
        return reason;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
