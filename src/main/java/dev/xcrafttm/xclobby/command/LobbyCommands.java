package dev.xcrafttm.xclobby.command;

import com.mojang.brigadier.Command;
import dev.xcrafttm.xclobby.XCLobbyPlugin;
import dev.xcrafttm.xclobby.config.LobbyConfig;
import dev.xcrafttm.xclobby.gui.SwitcherMenuService;
import dev.xcrafttm.xclobby.util.Text;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public final class LobbyCommands {

    private LobbyCommands() {
    }

    public static void register(XCLobbyPlugin plugin, SwitcherMenuService switcherMenuService) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands commands = event.registrar();

            commands.register(
                Commands.literal("fly")
                    .requires(source -> source.getSender().hasPermission("xclobby.command.fly"))
                    .executes(ctx -> {
                        CommandSender sender = ctx.getSource().getSender();
                        LobbyConfig.MessagesSection msgs = plugin.config().messages;
                        if (!(sender instanceof Player player)) {
                            sender.sendMessage(Text.parse(msgs.prefix + msgs.playerOnly));
                            return Command.SINGLE_SUCCESS;
                        }

                        if (player.getAllowFlight()) {
                            player.setAllowFlight(false);
                            player.setFlying(false);
                            player.sendMessage(Text.parse(msgs.prefix + msgs.flyDisabled));
                        } else {
                            player.setAllowFlight(true);
                            player.setVelocity(new Vector(0.0, 1.2, 0.0));
                            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                                if (player.isOnline() && player.getAllowFlight()) {
                                    player.setFlying(true);
                                }
                            }, 3L);
                            player.sendMessage(Text.parse(msgs.prefix + msgs.flyEnabled));
                        }
                        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);
                        return Command.SINGLE_SUCCESS;
                    })
                    .build(),
                "Toggle lobby flight mode"
            );

            commands.register(
                Commands.literal("fix")
                    .requires(source -> source.getSender().hasPermission("xclobby.command.fix"))
                    .executes(ctx -> {
                        CommandSender sender = ctx.getSource().getSender();
                        LobbyConfig.MessagesSection msgs = plugin.config().messages;
                        if (!(sender instanceof Player player)) {
                            sender.sendMessage(Text.parse(msgs.prefix + msgs.playerOnly));
                            return Command.SINGLE_SUCCESS;
                        }

                        plugin.resetPlayer(player, false);
                        player.sendMessage(Text.parse(msgs.prefix + msgs.fixed));
                        return Command.SINGLE_SUCCESS;
                    })
                    .build(),
                "Reset lobby hotbar and teleport to spawn"
            );

            commands.register(
                Commands.literal("setspawn")
                    .requires(source -> source.getSender().hasPermission("xclobby.admin.setspawn"))
                    .executes(ctx -> {
                        CommandSender sender = ctx.getSource().getSender();
                        LobbyConfig.MessagesSection msgs = plugin.config().messages;
                        if (!(sender instanceof Player player)) {
                            sender.sendMessage(Text.parse(msgs.prefix + msgs.playerOnly));
                            return Command.SINGLE_SUCCESS;
                        }

                        Location loc = player.getLocation();
                        plugin.saveSpawn(loc);
                        sender.sendMessage(Text.format(
                            msgs.prefix + msgs.spawnSaved,
                            Map.of(
                                "world", loc.getWorld().getName(),
                                "x", String.format(Locale.ROOT, "%.1f", loc.getX()),
                                "y", String.format(Locale.ROOT, "%.1f", loc.getY()),
                                "z", String.format(Locale.ROOT, "%.1f", loc.getZ())
                            )
                        ));
                        return Command.SINGLE_SUCCESS;
                    })
                    .build(),
                "Set the lobby spawn to your current location"
            );

            commands.register(
                Commands.literal("xclobby")
                    .then(
                        Commands.literal("reload")
                            .requires(source -> source.getSender().hasPermission("xclobby.admin.reload"))
                            .executes(ctx -> {
                                plugin.reload();
                                LobbyConfig.MessagesSection msgs = plugin.config().messages;
                                ctx.getSource().getSender().sendMessage(Text.parse(msgs.prefix + msgs.reloaded));
                                return Command.SINGLE_SUCCESS;
                            })
                    )
                    .then(
                        Commands.literal("gui")
                            .executes(ctx -> {
                                CommandSender sender = ctx.getSource().getSender();
                                LobbyConfig.MessagesSection msgs = plugin.config().messages;
                                if (!(sender instanceof Player player)) {
                                    sender.sendMessage(Text.parse(msgs.prefix + msgs.playerOnly));
                                    return Command.SINGLE_SUCCESS;
                                }
                                switcherMenuService.open(player);
                                return Command.SINGLE_SUCCESS;
                            })
                    )
                    .then(
                        Commands.literal("info")
                            .executes(ctx -> {
                                sendInfo(plugin, ctx.getSource().getSender());
                                return Command.SINGLE_SUCCESS;
                            })
                    )
                    .executes(ctx -> {
                        sendInfo(plugin, ctx.getSource().getSender());
                        return Command.SINGLE_SUCCESS;
                    })
                    .build(),
                "XCLobby administration command",
                List.of("xcl")
            );
        });
    }

    private static void sendInfo(XCLobbyPlugin plugin, CommandSender sender) {
        sender.sendMessage(Text.parse("<aqua><bold>XCLobby</bold></aqua> <gray>v" + plugin.getPluginMeta().getVersion()));
        if (sender.hasPermission("xclobby.admin.reload")) {
            sender.sendMessage(Text.parse("  <green>/xclobby reload <dark_gray>- <gray>Reload config.yml & server poller"));
        }
        if (sender.hasPermission("xclobby.admin.setspawn")) {
            sender.sendMessage(Text.parse("  <green>/setspawn <dark_gray>- <gray>Save current location as lobby spawn"));
        }
    }
}
