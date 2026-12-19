package dev.xcrafttm.xclobby.gui;

import dev.xcrafttm.xclobby.XCLobbyPlugin;
import dev.xcrafttm.xclobby.config.LobbyConfig;
import dev.xcrafttm.xclobby.model.ServerPowerState;
import dev.xcrafttm.xclobby.model.ServerSnapshot;
import dev.xcrafttm.xclobby.service.ServerStatusService;
import dev.xcrafttm.xclobby.service.VelocityConnector;
import dev.xcrafttm.xclobby.util.Items;
import dev.xcrafttm.xclobby.util.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

public final class SwitcherMenuService implements Listener {

    private static final String ACTION_CLOSE = "close";
    private static final String ACTION_SPAWN = "spawn";
    private static final String ACTION_SERVER_PREFIX = "server:";

    private final XCLobbyPlugin plugin;
    private final ServerStatusService statusService;
    private final VelocityConnector velocityConnector;
    private final NamespacedKey actionKey;
    private final Map<UUID, BukkitTask> refreshTasks = new ConcurrentHashMap<>();

    public SwitcherMenuService(
        XCLobbyPlugin plugin,
        ServerStatusService statusService,
        VelocityConnector velocityConnector
    ) {
        this.plugin = plugin;
        this.statusService = statusService;
        this.velocityConnector = velocityConnector;
        this.actionKey = new NamespacedKey(plugin, "gui_action");
    }

    public void open(Player player) {
        this.stopRefresh(player.getUniqueId());

        LobbyConfig.SwitcherSection switcher = this.plugin.config().switcher;
        int rows = Math.max(1, Math.min(6, switcher.rows));
        int size = rows * 9;

        SwitcherMenuHolder holder = new SwitcherMenuHolder(player.getUniqueId());
        Inventory inventory = Bukkit.createInventory(holder, size, Text.parse(switcher.title));
        holder.attachInventory(inventory);

        this.render(player, inventory);
        player.openInventory(inventory);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);

        long period = Math.max(10L, switcher.guiRefreshTicks);
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(this.plugin, () -> {
            if (!player.isOnline()) {
                this.stopRefresh(player.getUniqueId());
                return;
            }
            if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof SwitcherMenuHolder openHolder)
                || !openHolder.viewerId().equals(player.getUniqueId())) {
                this.stopRefresh(player.getUniqueId());
                return;
            }
            this.render(player, openHolder.getInventory());
        }, period, period);

        this.refreshTasks.put(player.getUniqueId(), task);
    }

    public void render(Player player, Inventory inventory) {
        LobbyConfig.SwitcherSection switcher = this.plugin.config().switcher;
        int size = inventory.getSize();

        Material fillerMat = Items.parseMaterial(switcher.fillerMaterial, Material.BLACK_STAINED_GLASS_PANE);
        ItemStack filler = Items.build(fillerMat, " ", List.of(), "", false, null, null);
        for (int i = 0; i < size; i++) {
            inventory.setItem(i, filler);
        }

        if (switcher.closeSlot >= 0 && switcher.closeSlot < size) {
            inventory.setItem(
                switcher.closeSlot,
                Items.build(Material.BARRIER, switcher.closeName, List.of(), "", false, this.actionKey, ACTION_CLOSE)
            );
        }

        if (switcher.spawnButtonEnabled && switcher.spawnButtonSlot >= 0 && switcher.spawnButtonSlot < size) {
            Material spawnMat = Items.parseMaterial(switcher.spawnButtonMaterial, Material.NETHER_STAR);
            inventory.setItem(
                switcher.spawnButtonSlot,
                Items.build(spawnMat, switcher.spawnButtonName, List.of(), "", false, this.actionKey, ACTION_SPAWN)
            );
        }

        if (switcher.servers != null) {
            for (LobbyConfig.ServerEntry entry : switcher.servers) {
                if (entry == null || entry.slot < 0 || entry.slot >= size) {
                    continue;
                }
                inventory.setItem(entry.slot, this.buildServerItem(player, entry, switcher));
            }
        }
    }

    private ItemStack buildServerItem(Player player, LobbyConfig.ServerEntry entry, LobbyConfig.SwitcherSection switcher) {
        ServerSnapshot snapshot = this.statusService.getSnapshot(entry.id);
        ServerPowerState state = snapshot.effectiveState();

        String materialName = switch (state) {
            case RUNNING -> entry.onlineMaterial;
            case STARTING -> entry.startingMaterial;
            case STOPPING -> entry.stoppingMaterial;
            case OFFLINE, UNKNOWN -> entry.offlineMaterial;
        };
        Material fallback = switch (state) {
            case RUNNING -> Material.GREEN_TERRACOTTA;
            case STARTING -> Material.YELLOW_TERRACOTTA;
            case STOPPING -> Material.ORANGE_TERRACOTTA;
            case OFFLINE, UNKNOWN -> Material.GRAY_TERRACOTTA;
        };
        Material material = Items.parseMaterial(materialName, fallback);

        String statusLabel = switch (state) {
            case RUNNING -> switcher.statusOnlineLabel;
            case STARTING -> switcher.statusStartingLabel;
            case STOPPING -> switcher.statusStoppingLabel;
            case OFFLINE, UNKNOWN -> switcher.statusOfflineLabel;
        };

        List<Component> lore = new ArrayList<>();
        if (entry.description != null && !entry.description.isEmpty()) {
            for (String descLine : entry.description) {
                lore.add(Text.parseItem(descLine));
            }
        }
        lore.add(Component.empty());
        lore.add(Text.parseItem("<dark_gray>» <gray>Status: " + statusLabel));

        if (state == ServerPowerState.RUNNING) {
            if (!snapshot.version().isEmpty()) {
                lore.add(Text.parseItem("<dark_gray>» <gray>Version: <white>" + escapeMiniMessage(snapshot.version())));
            }
            lore.add(Text.parseItem("<dark_gray>» <gray>Spieler: <white>" + snapshot.onlinePlayers() + "<dark_gray>/<white>" + snapshot.maxPlayers()));
        }

        boolean canManagePower = this.statusService.canManagePower(entry);
        boolean canStart = canManagePower && this.hasStartPermission(player, entry);
        boolean canStop = canManagePower && this.hasStopPermission(player, entry);

        lore.add(Component.empty());
        switch (state) {
            case RUNNING -> {
                lore.add(Text.parseItem("<white>Linksklick: <green>Server beitreten"));
                if (canStop) {
                    lore.add(Text.parseItem("<white>Shift + Rechtsklick: <red>Server stoppen"));
                }
            }
            case STARTING -> {
                lore.add(Text.parseItem("<yellow>Server fährt hoch..."));
                if (canStop) {
                    lore.add(Text.parseItem("<white>Shift + Rechtsklick: <red>Start abbrechen"));
                }
            }
            case STOPPING -> lore.add(Text.parseItem("<gold>Server fährt herunter..."));
            case OFFLINE, UNKNOWN -> {
                if (canStart) {
                    lore.add(Text.parseItem("<white>Linksklick: <green>Server starten"));
                } else {
                    lore.add(Text.parseItem("<gray>Derzeit nicht erreichbar"));
                }
            }
        }

        return Items.build(
            material,
            entry.displayName,
            lore,
            entry.skullTexture,
            state == ServerPowerState.RUNNING,
            this.actionKey,
            ACTION_SERVER_PREFIX + entry.id
        );
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof SwitcherMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(holder.getInventory())) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        String action = Items.readTag(clicked, this.actionKey);
        if (action == null) {
            return;
        }

        if (action.equals(ACTION_CLOSE)) {
            player.closeInventory();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 0.8f);
            return;
        }

        if (action.equals(ACTION_SPAWN)) {
            player.closeInventory();
            this.plugin.teleportToSpawn(player, true);
            return;
        }

        if (action.startsWith(ACTION_SERVER_PREFIX)) {
            String serverId = action.substring(ACTION_SERVER_PREFIX.length());
            LobbyConfig.ServerEntry entry = this.findServer(serverId);
            if (entry != null) {
                this.handleServerClick(player, holder.getInventory(), entry, event.getClick());
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SwitcherMenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof SwitcherMenuHolder) {
            this.stopRefresh(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.stopRefresh(event.getPlayer().getUniqueId());
    }

    private void handleServerClick(Player player, Inventory inventory, LobbyConfig.ServerEntry entry, ClickType clickType) {
        LobbyConfig.MessagesSection msgs = this.plugin.config().messages;
        if (entry.requirePermission && !this.hasAccessPermission(player, entry)) {
            player.sendMessage(Text.parse(msgs.prefix + msgs.noPermission));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }

        ServerSnapshot snapshot = this.statusService.getSnapshot(entry.id);
        ServerPowerState state = snapshot.effectiveState();
        boolean isLeft = clickType == ClickType.LEFT;
        boolean isShiftRight = clickType == ClickType.SHIFT_RIGHT;

        if (state == ServerPowerState.RUNNING) {
            if (isLeft) {
                player.closeInventory();
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                player.sendMessage(Text.format(msgs.prefix + msgs.connecting, Map.of("server", entry.velocityName)));
                this.velocityConnector.connect(player, entry.velocityName);
                return;
            }
            if (isShiftRight && this.statusService.canManagePower(entry)) {
                this.triggerPowerAction(player, inventory, entry, "stop");
            }
            return;
        }

        if (state == ServerPowerState.STARTING) {
            if (isShiftRight && this.statusService.canManagePower(entry)) {
                this.triggerPowerAction(player, inventory, entry, "stop");
            } else {
                player.sendMessage(Text.format(msgs.prefix + msgs.serverStarting, Map.of("server", entry.velocityName)));
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 0.9f);
            }
            return;
        }

        if (state == ServerPowerState.STOPPING) {
            player.sendMessage(Text.format(msgs.prefix + msgs.serverStopping, Map.of("server", entry.velocityName)));
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 0.8f);
            return;
        }

        // OFFLINE / UNKNOWN
        if (isLeft && this.statusService.canManagePower(entry)) {
            this.triggerPowerAction(player, inventory, entry, "start");
        } else {
            player.sendMessage(Text.parse(msgs.prefix + msgs.serverOffline));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
        }
    }

    private void triggerPowerAction(Player player, Inventory inventory, LobbyConfig.ServerEntry entry, String action) {
        LobbyConfig.MessagesSection msgs = this.plugin.config().messages;
        boolean allowed = "start".equals(action)
            ? this.hasStartPermission(player, entry)
            : this.hasStopPermission(player, entry);

        if (!allowed) {
            player.sendMessage(Text.parse(msgs.prefix + msgs.noPermission));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            return;
        }

        String feedbackTemplate = "start".equals(action) ? msgs.serverStarting : msgs.serverStopping;
        player.sendMessage(Text.format(msgs.prefix + feedbackTemplate, Map.of("server", entry.velocityName)));
        player.playSound(
            player.getLocation(),
            "start".equals(action) ? Sound.BLOCK_BEACON_ACTIVATE : Sound.BLOCK_BEACON_DEACTIVATE,
            0.7f,
            1.1f
        );

        this.statusService.sendPowerAction(entry, action).thenAccept(result ->
            Bukkit.getScheduler().runTask(this.plugin, () -> {
                if (!player.isOnline()) {
                    return;
                }
                if (!result.success()) {
                    player.sendMessage(Text.format(
                        msgs.prefix + msgs.powerActionFailed,
                        Map.of("server", entry.velocityName, "error", result.error())
                    ));
                    player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
                }
                if (player.getOpenInventory().getTopInventory().equals(inventory)) {
                    this.render(player, inventory);
                }
            })
        );
    }

    private LobbyConfig.ServerEntry findServer(String id) {
        List<LobbyConfig.ServerEntry> servers = this.plugin.config().switcher.servers;
        if (servers == null) {
            return null;
        }
        for (LobbyConfig.ServerEntry entry : servers) {
            if (entry != null && id.equalsIgnoreCase(entry.id)) {
                return entry;
            }
        }
        return null;
    }

    private boolean hasAccessPermission(Player player, LobbyConfig.ServerEntry entry) {
        String id = entry.id.toLowerCase(Locale.ROOT);
        return player.hasPermission("xclobby.server.manage")
            || player.hasPermission("xclobby.server.access." + id);
    }

    private boolean hasStartPermission(Player player, LobbyConfig.ServerEntry entry) {
        String id = entry.id.toLowerCase(Locale.ROOT);
        return player.hasPermission("xclobby.server.manage")
            || player.hasPermission("xclobby.server.start." + id);
    }

    private boolean hasStopPermission(Player player, LobbyConfig.ServerEntry entry) {
        String id = entry.id.toLowerCase(Locale.ROOT);
        return player.hasPermission("xclobby.server.manage")
            || player.hasPermission("xclobby.server.stop." + id);
    }

    private void stopRefresh(UUID playerId) {
        BukkitTask task = this.refreshTasks.remove(playerId);
        if (task != null) {
            task.cancel();
        }
    }

    public void closeAll() {
        for (UUID viewerId : List.copyOf(this.refreshTasks.keySet())) {
            this.stopRefresh(viewerId);
            Player player = Bukkit.getPlayer(viewerId);
            if (player != null && player.getOpenInventory().getTopInventory().getHolder() instanceof SwitcherMenuHolder) {
                player.closeInventory();
            }
        }
    }

    private static String escapeMiniMessage(String input) {
        return input.replace("<", "\\<");
    }
}
