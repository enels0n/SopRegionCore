package net.enelson.sopregioncore.core;

public enum CoreState {
    INACTIVE(false),
    STARTING(true),
    ACTIVE(true),
    FUEL_DEPLETED(true),
    SHRINKING(true);

    private final boolean regionExists;

    CoreState(boolean regionExists) {
        this.regionExists = regionExists;
    }

    public boolean regionExists() {
        return regionExists;
    }

    public boolean isWorkingState() {
        return this != INACTIVE;
    }
}
