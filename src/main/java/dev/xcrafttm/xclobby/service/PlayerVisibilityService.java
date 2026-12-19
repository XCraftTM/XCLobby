package dev.xcrafttm.xclobby.service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class PlayerVisibilityService {

    private final Plugin plugin;
    private final Set<UUID> hidingPlayers = ConcurrentHashMap.newKeySet();

    public PlayerVisibilityService(Plugin plugin) {
        this.plugin = plugin;
    }

    public boolean isHiding(Player player) {
        return this.hidingPlayers.contains(player.getUniqueId());
    }

    public boolean toggle(Player player) {
        boolean nowHiding;
        if (this.hidingPlayers.remove(player.getUniqueId())) {
            nowHiding = false;
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (!other.equals(player)) {
                    player.showPlayer(this.plugin, other);
                }
            }
        } else {
            this.hidingPlayers.add(player.getUniqueId());
            nowHiding = true;
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (!other.equals(player)) {
                    player.hidePlayer(this.plugin, other);
                }
            }
        }
        return nowHiding;
    }

    public void applyOnJoin(Player joined) {
        for (UUID viewerId : this.hidingPlayers) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null && !viewer.equals(joined)) {
                viewer.hidePlayer(this.plugin, joined);
            }
        }
    }

    public void cleanupOnQuit(Player player) {
        this.hidingPlayers.remove(player.getUniqueId());
    }

    public void clearAll() {
        for (UUID viewerId : this.hidingPlayers) {
            Player viewer = Bukkit.getPlayer(viewerId);
            if (viewer != null) {
                for (Player other : Bukkit.getOnlinePlayers()) {
                    if (!other.equals(viewer)) {
                        viewer.showPlayer(this.plugin, other);
                    }
                }
            }
        }
        this.hidingPlayers.clear();
    }
}
