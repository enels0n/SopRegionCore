package net.enelson.sopregioncore.core;

public enum BreakMode {
    NEVER,
    INACTIVE_ONLY,
    OWNER_WHEN_ACTIVE,
    ACCESS_ALWAYS;

    public static BreakMode fromConfig(String raw) {
        if (raw == null) {
            return OWNER_WHEN_ACTIVE;
        }
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return OWNER_WHEN_ACTIVE;
        }
    }
}
