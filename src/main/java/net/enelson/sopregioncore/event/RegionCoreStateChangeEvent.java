package net.enelson.sopregioncore.event;

import net.enelson.sopregioncore.core.CoreState;
import net.enelson.sopregioncore.core.RegionCore;
import org.bukkit.event.HandlerList;

public final class RegionCoreStateChangeEvent extends RegionCoreEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final CoreState oldState;
    private final CoreState newState;

    public RegionCoreStateChangeEvent(RegionCore core, CoreState oldState, CoreState newState) {
        super(core);
        this.oldState = oldState;
        this.newState = newState;
    }

    public CoreState getOldState() {
        return oldState;
    }

    public CoreState getNewState() {
        return newState;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
