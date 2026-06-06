package net.enelson.sopregioncore.event;

import net.enelson.sopregioncore.core.RegionCore;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public final class RegionCoreMemberRemoveEvent extends RegionCoreEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player actor;
    private final OfflinePlayer target;

    public RegionCoreMemberRemoveEvent(Player actor, OfflinePlayer target, RegionCore core) {
        super(core);
        this.actor = actor;
        this.target = target;
    }

    public Player getActor() {
        return actor;
    }

    public OfflinePlayer getTarget() {
        return target;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
