package dev.xcrafttm.xclobby.service;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class VelocityConnector {

    public static final String CHANNEL = "BungeeCord";

    private final Plugin plugin;

    public VelocityConnector(Plugin plugin) {
        this.plugin = plugin;
    }

    public void registerChannel() {
        this.plugin.getServer().getMessenger().registerOutgoingPluginChannel(this.plugin, CHANNEL);
    }

    public void unregisterChannel() {
        this.plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(this.plugin, CHANNEL);
    }

    public boolean connect(Player player, String velocityServerName) {
        if (velocityServerName == null || velocityServerName.isBlank()) {
            return false;
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeUTF("Connect");
            out.writeUTF(velocityServerName.trim());
            player.sendPluginMessage(this.plugin, CHANNEL, bytes.toByteArray());
            return true;
        } catch (IOException e) {
            this.plugin.getLogger().warning("Failed to send Velocity Connect message: " + e.getMessage());
            return false;
        }
    }
}
