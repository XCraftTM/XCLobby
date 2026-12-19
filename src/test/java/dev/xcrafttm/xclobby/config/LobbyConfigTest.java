package dev.xcrafttm.xclobby.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.xcrafttm.xclobby.model.ServerPowerState;
import dev.xcrafttm.xclobby.model.ServerSnapshot;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LobbyConfigTest {

    @Test
    void roundTripsConfigViaOkaeriYaml(@TempDir Path tempDir) {
        Path file = tempDir.resolve("config.yml");
        LobbyConfig cfg = LobbyConfig.loadFrom(file);
        cfg.spawn.x = 2431.5;
        cfg.spawn.y = 85.0;
        cfg.spawn.z = 366.5;
        cfg.calagopus.enabled = true;
        cfg.calagopus.panelUrl = "https://panel.xcrafttm.dev";
        cfg.save();

        LobbyConfig reloaded = LobbyConfig.loadFrom(file);
        assertEquals(2431.5, reloaded.spawn.x);
        assertEquals(85.0, reloaded.spawn.y);
        assertEquals(366.5, reloaded.spawn.z);
        assertTrue(reloaded.calagopus.enabled);
        assertEquals("https://panel.xcrafttm.dev", reloaded.calagopus.panelUrl);
        assertEquals(4, reloaded.switcher.servers.size());
    }

    @Test
    void combinesPanelStateAndPingIntoEffectiveState() {
        assertEquals(
            ServerPowerState.RUNNING,
            new ServerSnapshot(ServerPowerState.RUNNING, true, 2, 20, "26.1.2", "", 5L, 1L).effectiveState()
        );
        assertEquals(
            ServerPowerState.STARTING,
            new ServerSnapshot(ServerPowerState.RUNNING, false, 0, 0, "", "", -1L, 1L).effectiveState()
        );
        assertEquals(
            ServerPowerState.STARTING,
            new ServerSnapshot(ServerPowerState.STARTING, false, 0, 0, "", "", -1L, 1L).effectiveState()
        );
        assertEquals(
            ServerPowerState.STOPPING,
            new ServerSnapshot(ServerPowerState.STOPPING, true, 0, 20, "26.1.2", "", 5L, 1L).effectiveState()
        );
        assertEquals(
            ServerPowerState.OFFLINE,
            new ServerSnapshot(ServerPowerState.OFFLINE, false, 0, 0, "", "", -1L, 1L).effectiveState()
        );
    }
}
