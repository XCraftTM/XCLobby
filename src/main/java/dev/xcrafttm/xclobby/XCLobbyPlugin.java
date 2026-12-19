package dev.xcrafttm.xclobby;

import dev.xcrafttm.xclobby.command.LobbyCommands;
import dev.xcrafttm.xclobby.config.LobbyConfig;
import dev.xcrafttm.xclobby.gui.SwitcherMenuService;
import dev.xcrafttm.xclobby.listener.HotbarListener;
import dev.xcrafttm.xclobby.listener.JoinQuitListener;
import dev.xcrafttm.xclobby.listener.LobbyProtectionListener;
import dev.xcrafttm.xclobby.service.PlayerVisibilityService;
import dev.xcrafttm.xclobby.service.ServerStatusService;
import dev.xcrafttm.xclobby.service.VelocityConnector;
import dev.xcrafttm.xclobby.util.Items;
import dev.xcrafttm.xclobby.util.Text;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class XCLobbyPlugin extends JavaPlugin {

    private NamespacedKey hotbarKey;
    private LobbyConfig config;
    private ServerStatusService statusService;
    private VelocityConnector velocityConnector;
    private PlayerVisibilityService visibilityService;
    private SwitcherMenuService switcherMenuService;

    @Override
    public void onEnable() {
        this.hotbarKey = new NamespacedKey(this, "hotbar_item");
        this.statusService = new ServerStatusService(this.getLogger());
        this.velocityConnector = new VelocityConnector(this);
        this.visibilityService = new PlayerVisibilityService(this);
        this.switcherMenuService = new SwitcherMenuService(this, this.statusService, this.velocityConnector);

        this.velocityConnector.registerChannel();
        this.reload();

        PluginManager pm = this.getServer().getPluginManager();
        pm.registerEvents(new JoinQuitListener(this, this.visibilityService), this);
        pm.registerEvents(new HotbarListener(this, this.switcherMenuService, this.visibilityService), this);
        pm.registerEvents(new LobbyProtectionListener(this), this);
        pm.registerEvents(this.switcherMenuService, this);

        LobbyCommands.register(this, this.switcherMenuService);
        this.getLogger().info("XCLobby v" + this.getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (this.switcherMenuService != null) {
            this.switcherMenuService.closeAll();
        }
        if (this.visibilityService != null) {
            this.visibilityService.clearAll();
        }
        if (this.statusService != null) {
            this.statusService.shutdown();
        }
        if (this.velocityConnector != null) {
            this.velocityConnector.unregisterChannel();
        }
    }

    public void reload() {
        LobbyConfig loaded = LobbyConfig.loadFrom(this.getDataPath().resolve("config.yml"));
        String pluginVersion = this.getPluginMeta().getVersion();
        if (!pluginVersion.equals(loaded.configVersion)) {
            loaded.configVersion = pluginVersion;
            loaded.save();
        }
        this.config = loaded;
        this.statusService.reconfigure(loaded);
    }

    public LobbyConfig config() {
        return this.config;
    }

    public NamespacedKey hotbarKey() {
        return this.hotbarKey;
    }

    public Location spawnLocation() {
        LobbyConfig.SpawnSection s = this.config.spawn;
        World world = Bukkit.getWorld(s.world);
        if (world == null && !Bukkit.getWorlds().isEmpty()) {
            world = Bukkit.getWorlds().get(0);
        }
        if (world == null) {
            return null;
        }
        return new Location(world, s.x, s.y, s.z, s.yaw, s.pitch);
    }

    public void saveSpawn(Location location) {
        LobbyConfig.SpawnSection s = this.config.spawn;
        s.world = location.getWorld().getName();
        s.x = location.getX();
        s.y = location.getY();
        s.z = location.getZ();
        s.yaw = location.getYaw();
        s.pitch = location.getPitch();
        this.config.save();
    }

    public void teleportToSpawn(Player player, boolean playSound) {
        Location spawn = this.spawnLocation();
        if (spawn != null) {
            player.teleport(spawn);
            if (playSound) {
                player.playSound(spawn, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.0f);
            }
        }
    }

    public void resetPlayer(Player player, boolean isJoin) {
        LobbyConfig.JoinSection join = this.config.join;
        player.setGameMode(parseGameMode(join.gamemode));

        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        player.setHealth(maxHealth != null ? maxHealth.getValue() : 20.0);
        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        player.setFireTicks(0);

        this.giveHotbar(player);

        int heldSlot = Math.max(0, Math.min(8, join.defaultHeldSlot));
        player.getInventory().setHeldItemSlot(heldSlot);

        if (!isJoin || this.config.spawn.teleportOnJoin) {
            this.teleportToSpawn(player, false);
        }

        if (join.playSound) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.0f);
        }

        if (isJoin && join.titleEnabled) {
            Title.Times times = Title.Times.times(
                Duration.ofMillis(Math.max(0L, join.titleFadeInMs)),
                Duration.ofMillis(Math.max(0L, join.titleStayMs)),
                Duration.ofMillis(Math.max(0L, join.titleFadeOutMs))
            );
            player.showTitle(Title.title(Text.parse(join.title), Text.parse(join.subtitle), times));
        }
    }

    public void giveHotbar(Player player) {
        PlayerInventory inv = player.getInventory();
        inv.clear();

        LobbyConfig.HotbarSection hotbar = this.config.hotbar;
        this.placeHotbarItem(inv, hotbar.backToSpawn, HotbarListener.TAG_SPAWN, Material.NETHER_STAR);
        this.placeHotbarItem(inv, hotbar.serverSwitcher, HotbarListener.TAG_SWITCHER, Material.RECOVERY_COMPASS);
        this.updatePlayerHiderItem(player);

        if (hotbar.throwItem.enabled && isHotbarSlot(hotbar.throwItem.slot)) {
            Material mat = Items.parseMaterial(hotbar.throwItem.material, Material.BLAZE_POWDER);
            inv.setItem(
                hotbar.throwItem.slot,
                Items.build(
                    mat,
                    hotbar.throwItem.name,
                    Text.formatLore(hotbar.throwItem.lore, null),
                    "",
                    false,
                    this.hotbarKey,
                    HotbarListener.TAG_THROW
                )
            );
        }
    }

    public void updatePlayerHiderItem(Player player) {
        LobbyConfig.PlayerHiderItem hider = this.config.hotbar.playerHider;
        if (!hider.enabled || !isHotbarSlot(hider.slot)) {
            return;
        }
        boolean hiding = this.visibilityService.isHiding(player);
        Material mat = Items.parseMaterial(
            hiding ? hider.hiddenMaterial : hider.shownMaterial,
            hiding ? Material.RED_DYE : Material.LIME_DYE
        );
        String name = hiding ? hider.hiddenName : hider.shownName;
        List<String> lore = hiding ? hider.hiddenLore : hider.shownLore;
        player.getInventory().setItem(
            hider.slot,
            Items.build(mat, name, Text.formatLore(lore, null), "", false, this.hotbarKey, HotbarListener.TAG_HIDER)
        );
    }

    private void placeHotbarItem(
        PlayerInventory inv,
        LobbyConfig.SimpleHotbarItem cfg,
        String tag,
        Material fallback
    ) {
        if (!cfg.enabled || !isHotbarSlot(cfg.slot)) {
            return;
        }
        Material mat = Items.parseMaterial(cfg.material, fallback);
        inv.setItem(
            cfg.slot,
            Items.build(mat, cfg.name, Text.formatLore(cfg.lore, null), "", false, this.hotbarKey, tag)
        );
    }

    private static boolean isHotbarSlot(int slot) {
        return slot >= 0 && slot <= 8;
    }

    private static GameMode parseGameMode(String raw) {
        if (raw == null || raw.isBlank()) {
            return GameMode.ADVENTURE;
        }
        try {
            return GameMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return GameMode.ADVENTURE;
        }
    }
}
