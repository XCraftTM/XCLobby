package dev.xcrafttm.xclobby.model;

import java.util.Locale;

public enum ServerPowerState {
    RUNNING,
    STARTING,
    STOPPING,
    OFFLINE,
    UNKNOWN;

    public static ServerPowerState fromApiValue(String raw) {
        if (raw == null || raw.isBlank()) {
            return UNKNOWN;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "running", "online" -> RUNNING;
            case "starting" -> STARTING;
            case "stopping" -> STOPPING;
            case "offline" -> OFFLINE;
            default -> UNKNOWN;
        };
    }
}
