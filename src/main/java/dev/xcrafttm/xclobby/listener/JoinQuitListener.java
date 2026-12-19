package dev.xcrafttm.xclobby.listener;

import dev.xcrafttm.xclobby.XCLobbyPlugin;
import dev.xcrafttm.xclobby.service.PlayerVisibilityService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class JoinQuitListener implements Listener {

    private final XCLobbyPlugin plugin;
    private final PlayerVisibilityService visibilityService;

    public JoinQuitListener(XCLobbyPlugin plugin, PlayerVisibilityService visibilityService) {
        this.plugin = plugin;
        this.visibilityService = visibilityService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (this.plugin.config().join.silentJoinQuit) {
            event.joinMessage(null);
        }

        Player player = event.getPlayer();
        this.plugin.resetPlayer(player, true);
        this.visibilityService.applyOnJoin(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (this.plugin.config().join.silentJoinQuit) {
            event.quitMessage(null);
        }
        this.visibilityService.cleanupOnQuit(event.getPlayer());
    }
}
