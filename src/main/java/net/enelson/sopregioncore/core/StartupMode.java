package net.enelson.sopregioncore.core;

public enum StartupMode {
    PLACER_ONLY,
    ANYONE;

    public static StartupMode fromConfig(String raw) {
        if (raw == null) {
            return PLACER_ONLY;
        }
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return PLACER_ONLY;
        }
    }
}
