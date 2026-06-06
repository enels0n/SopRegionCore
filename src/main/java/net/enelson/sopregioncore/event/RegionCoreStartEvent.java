package net.enelson.sopregioncore.event;

import net.enelson.sopregioncore.core.CoreType;
import net.enelson.sopregioncore.core.RegionCore;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public final class RegionCoreStartEvent extends RegionCoreEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final CoreType coreType;

    public RegionCoreStartEvent(Player player, RegionCore core, CoreType coreType) {
        super(core);
        this.player = player;
        this.coreType = coreType;
    }

    public Player getPlayer() {
        return player;
    }

    public CoreType getCoreType() {
        return coreType;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
