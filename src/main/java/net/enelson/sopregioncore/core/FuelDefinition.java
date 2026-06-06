package net.enelson.sopregioncore.core;

public final class FuelDefinition {

    private final String id;
    private final String itemKey;
    private final long burnSeconds;

    public FuelDefinition(String id, String itemKey, long burnSeconds) {
        this.id = id;
        this.itemKey = itemKey;
        this.burnSeconds = burnSeconds;
    }

    public String getId() {
        return id;
    }

    public String getItemKey() {
        return itemKey;
    }

    public long getBurnSeconds() {
        return burnSeconds;
    }
}
