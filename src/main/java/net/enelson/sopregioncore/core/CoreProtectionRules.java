package net.enelson.sopregioncore.core;

public final class CoreProtectionRules {

    private final boolean explosions;
    private final boolean tnt;
    private final boolean creeper;
    private final boolean pistons;
    private final boolean burn;

    public CoreProtectionRules(boolean explosions, boolean tnt, boolean creeper, boolean pistons, boolean burn) {
        this.explosions = explosions;
        this.tnt = tnt;
        this.creeper = creeper;
        this.pistons = pistons;
        this.burn = burn;
    }

    public boolean isExplosions() {
        return explosions;
    }

    public boolean isTnt() {
        return tnt;
    }

    public boolean isCreeper() {
        return creeper;
    }

    public boolean isPistons() {
        return pistons;
    }

    public boolean isBurn() {
        return burn;
    }
}
