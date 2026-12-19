package dev.xcrafttm.xclobby.model;

public record ServerSnapshot(
    ServerPowerState panelState,
    boolean pingReachable,
    int onlinePlayers,
    int maxPlayers,
    String version,
    String motd,
    long latencyMs,
    long updatedAtMillis
) {

    public static final ServerSnapshot INITIAL = new ServerSnapshot(
        ServerPowerState.UNKNOWN,
        false,
        0,
        0,
        "",
        "",
        -1L,
        0L
    );

    public ServerPowerState effectiveState() {
        if (this.panelState == ServerPowerState.STOPPING) {
            return ServerPowerState.STOPPING;
        }
        if (this.pingReachable) {
            return ServerPowerState.RUNNING;
        }
        if (this.panelState == ServerPowerState.STARTING || this.panelState == ServerPowerState.RUNNING) {
            return ServerPowerState.STARTING;
        }
        return ServerPowerState.OFFLINE;
    }
}
