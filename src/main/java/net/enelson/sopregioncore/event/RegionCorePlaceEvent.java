package net.enelson.sopregioncore.event;

import net.enelson.sopregioncore.core.RegionCore;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public final class RegionCorePlaceEvent extends RegionCoreEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;

    public RegionCorePlaceEvent(Player player, RegionCore core) {
        super(core);
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
