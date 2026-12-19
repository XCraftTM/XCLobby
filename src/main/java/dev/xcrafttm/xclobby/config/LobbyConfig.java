package dev.xcrafttm.xclobby.config;

import eu.okaeri.configs.ConfigManager;
import eu.okaeri.configs.OkaeriConfig;
import eu.okaeri.configs.annotation.Comment;
import eu.okaeri.configs.annotation.CustomKey;
import eu.okaeri.configs.yaml.snakeyaml.YamlSnakeYamlConfigurer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class LobbyConfig extends OkaeriConfig {

    public static LobbyConfig loadFrom(Path path) {
        return ConfigManager.create(LobbyConfig.class, it -> {
            it.configure(opt -> {
                opt.configurer(new YamlSnakeYamlConfigurer());
                opt.bindFile(path);
                opt.removeOrphans(false);
            });
            it.saveDefaults();
            it.load(true);
        });
    }

    @CustomKey("config-version")
    public String configVersion = "1.0.0";

    @Comment("Lobby spawn location. Can also be set in-game via /setspawn.")
    @CustomKey("spawn")
    public SpawnSection spawn = new SpawnSection();

    @Comment("Join behavior, welcome title, and sounds.")
    @CustomKey("join")
    public JoinSection join = new JoinSection();

    @Comment("Lobby protection rules (bypassed in Creative mode or with xclobby.bypass.build).")
    @CustomKey("protection")
    public ProtectionSection protection = new ProtectionSection();

    @Comment("Hotbar items given on join and /fix.")
    @CustomKey("hotbar")
    public HotbarSection hotbar = new HotbarSection();

    @Comment("Optional Calagopus Panel Client API integration for live power states and start/stop from the GUI.")
    @CustomKey("calagopus")
    public CalagopusSection calagopus = new CalagopusSection();

    @Comment("Server-Switcher GUI layout, refresh interval, and server entries.")
    @CustomKey("switcher")
    public SwitcherSection switcher = new SwitcherSection();

    @Comment("Plugin chat messages (MiniMessage format).")
    @CustomKey("messages")
    public MessagesSection messages = new MessagesSection();

    public static class SpawnSection extends OkaeriConfig {

        @CustomKey("teleport-on-join")
        public boolean teleportOnJoin = true;

        @CustomKey("world")
        public String world = "world";

        @CustomKey("x")
        public double x = 0.5;

        @CustomKey("y")
        public double y = 65.0;

        @CustomKey("z")
        public double z = 0.5;

        @CustomKey("yaw")
        public float yaw = 0.0f;

        @CustomKey("pitch")
        public float pitch = 0.0f;
    }

    public static class JoinSection extends OkaeriConfig {

        @CustomKey("silent-join-quit")
        public boolean silentJoinQuit = true;

        @CustomKey("gamemode")
        public String gamemode = "ADVENTURE";

        @CustomKey("default-held-slot")
        public int defaultHeldSlot = 4;

        @CustomKey("play-sound")
        public boolean playSound = true;

        @CustomKey("title-enabled")
        public boolean titleEnabled = true;

        @CustomKey("title")
        public String title = "<green><bold>Willkommen";

        @CustomKey("subtitle")
        public String subtitle = "<gray>auf <aqua><bold>XC Labs";

        @CustomKey("title-fade-in-ms")
        public long titleFadeInMs = 500L;

        @CustomKey("title-stay-ms")
        public long titleStayMs = 3500L;

        @CustomKey("title-fade-out-ms")
        public long titleFadeOutMs = 500L;
    }

    public static class ProtectionSection extends OkaeriConfig {

        @Comment("Teleport players back to spawn when they fall below this Y coordinate.")
        @CustomKey("void-teleport-enabled")
        public boolean voidTeleportEnabled = true;

        @CustomKey("void-y")
        public double voidY = 50.0;

        @CustomKey("disable-damage")
        public boolean disableDamage = true;

        @CustomKey("disable-hunger")
        public boolean disableHunger = true;

        @CustomKey("disable-block-break")
        public boolean disableBlockBreak = true;

        @CustomKey("disable-block-place")
        public boolean disableBlockPlace = true;

        @CustomKey("disable-item-drop")
        public boolean disableItemDrop = true;

        @CustomKey("disable-item-pickup")
        public boolean disableItemPickup = true;

        @CustomKey("disable-item-craft")
        public boolean disableItemCraft = true;

        @CustomKey("disable-item-consume")
        public boolean disableItemConsume = true;

        @CustomKey("disable-inventory-move")
        public boolean disableInventoryMove = true;

        @CustomKey("disable-mob-spawning")
        public boolean disableMobSpawning = true;

        @Comment("Allow right-clicking signs even when world interaction is cancelled.")
        @CustomKey("allow-sign-interact")
        public boolean allowSignInteract = true;
    }

    public static class HotbarSection extends OkaeriConfig {

        @CustomKey("back-to-spawn")
        public SimpleHotbarItem backToSpawn = new SimpleHotbarItem(
            true,
            1,
            "NETHER_STAR",
            "<red><bold>Back To Spawn",
            List.of("<gray>Rechtsklick: <white>Zum Spawn teleportieren")
        );

        @CustomKey("server-switcher")
        public SimpleHotbarItem serverSwitcher = new SimpleHotbarItem(
            true,
            4,
            "RECOVERY_COMPASS",
            "<aqua><bold>Server-Switcher",
            List.of("<gray>Rechtsklick: <white>Server-Menü öffnen")
        );

        @CustomKey("player-hider")
        public PlayerHiderItem playerHider = new PlayerHiderItem();

        @CustomKey("throw-item")
        public ThrowHotbarItem throwItem = new ThrowHotbarItem();
    }

    public static class SimpleHotbarItem extends OkaeriConfig {

        @CustomKey("enabled")
        public boolean enabled = true;

        @CustomKey("slot")
        public int slot = 4;

        @CustomKey("material")
        public String material = "COMPASS";

        @CustomKey("name")
        public String name = "<aqua>Item";

        @CustomKey("lore")
        public List<String> lore = List.of();

        public SimpleHotbarItem() {
        }

        public SimpleHotbarItem(boolean enabled, int slot, String material, String name, List<String> lore) {
            this.enabled = enabled;
            this.slot = slot;
            this.material = material;
            this.name = name;
            this.lore = new ArrayList<>(lore);
        }
    }

    public static class PlayerHiderItem extends OkaeriConfig {

        @CustomKey("enabled")
        public boolean enabled = true;

        @CustomKey("slot")
        public int slot = 6;

        @CustomKey("cooldown-ms")
        public long cooldownMs = 1500L;

        @CustomKey("shown-material")
        public String shownMaterial = "LIME_DYE";

        @CustomKey("shown-name")
        public String shownName = "<green><bold>Spieler sichtbar";

        @CustomKey("shown-lore")
        public List<String> shownLore = List.of("<gray>Rechtsklick: <white>Spieler ausblenden");

        @CustomKey("hidden-material")
        public String hiddenMaterial = "RED_DYE";

        @CustomKey("hidden-name")
        public String hiddenName = "<red><bold>Spieler versteckt";

        @CustomKey("hidden-lore")
        public List<String> hiddenLore = List.of("<gray>Rechtsklick: <white>Spieler wieder anzeigen");
    }

    public static class ThrowHotbarItem extends OkaeriConfig {

        @CustomKey("enabled")
        public boolean enabled = true;

        @CustomKey("slot")
        public int slot = 8;

        @CustomKey("material")
        public String material = "BLAZE_POWDER";

        @CustomKey("name")
        public String name = "<gold><bold>Throw-Item";

        @CustomKey("lore")
        public List<String> lore = List.of("<gray>Q oder Rechtsklick: <white>Boost nach vorne!");

        @Comment("Allow triggering the dash via right-click in addition to dropping (Q).")
        @CustomKey("trigger-on-right-click")
        public boolean triggerOnRightClick = true;

        @CustomKey("velocity-multiplier")
        public double velocityMultiplier = 1.5;

        @CustomKey("vertical-boost")
        public double verticalBoost = 0.25;

        @CustomKey("cooldown-ms")
        public long cooldownMs = 800L;
    }

    public static class CalagopusSection extends OkaeriConfig {

        @Comment("Enable Calagopus Panel Client API integration (live container states + start/stop in GUI).")
        @CustomKey("enabled")
        public boolean enabled = false;

        @Comment("Base URL of your Calagopus panel, e.g. https://panel.example.com")
        @CustomKey("panel-url")
        public String panelUrl = "https://panel.xcrafttm.dev";

        @Comment("Client API key with server read and control.start / control.stop permissions.")
        @CustomKey("api-key")
        public String apiKey = "";

        @CustomKey("request-timeout-ms")
        public long requestTimeoutMs = 4000L;
    }

    public static class SwitcherSection extends OkaeriConfig {

        @CustomKey("title")
        public String title = "<dark_gray>» <aqua><bold>Server-Switcher</bold></aqua> <dark_gray>«";

        @Comment("Number of inventory rows (1 to 6).")
        @CustomKey("rows")
        public int rows = 5;

        @Comment("Background polling interval for server pings and Calagopus states, in seconds.")
        @CustomKey("poll-interval-seconds")
        public int pollIntervalSeconds = 5;

        @Comment("Minecraft TCP status ping timeout in milliseconds.")
        @CustomKey("ping-timeout-ms")
        public int pingTimeoutMs = 1500;

        @Comment("Auto-refresh interval for open menus, in ticks (20 ticks = 1 second).")
        @CustomKey("gui-refresh-ticks")
        public long guiRefreshTicks = 40L;

        @CustomKey("filler-material")
        public String fillerMaterial = "BLACK_STAINED_GLASS_PANE";

        @CustomKey("close-slot")
        public int closeSlot = 40;

        @CustomKey("close-name")
        public String closeName = "<red><bold>Schließen";

        @CustomKey("spawn-button-enabled")
        public boolean spawnButtonEnabled = true;

        @CustomKey("spawn-button-slot")
        public int spawnButtonSlot = 36;

        @CustomKey("spawn-button-material")
        public String spawnButtonMaterial = "NETHER_STAR";

        @CustomKey("spawn-button-name")
        public String spawnButtonName = "<yellow><bold>Zum Spawn";

        @CustomKey("status-online-label")
        public String statusOnlineLabel = "<green>Online";

        @CustomKey("status-starting-label")
        public String statusStartingLabel = "<yellow>Startet...";

        @CustomKey("status-stopping-label")
        public String statusStoppingLabel = "<gold>Stoppt...";

        @CustomKey("status-offline-label")
        public String statusOfflineLabel = "<red>Offline";

        @CustomKey("servers")
        public List<ServerEntry> servers = defaultServers();

        private static List<ServerEntry> defaultServers() {
            List<ServerEntry> list = new ArrayList<>();
            list.add(new ServerEntry(
                "challenge-1",
                "<aqua><bold>Challenge 1",
                "Challenge-1",
                "127.0.0.1:30020",
                "",
                11,
                List.of("<gray>Challenge-Server #1"),
                false
            ));
            list.add(new ServerEntry(
                "challenge-2",
                "<aqua><bold>Challenge 2",
                "Challenge-2",
                "127.0.0.1:30030",
                "",
                13,
                List.of("<gray>Challenge-Server #2"),
                false
            ));
            list.add(new ServerEntry(
                "challenge-3",
                "<aqua><bold>Challenge 3",
                "Challenge-3",
                "127.0.0.1:30040",
                "",
                15,
                List.of("<gray>Challenge-Server #3"),
                false
            ));
            list.add(new ServerEntry(
                "event",
                "<gold><bold>Event",
                "Event",
                "127.0.0.1:30050",
                "",
                22,
                List.of("<gray>Community-Events"),
                false
            ));
            return list;
        }
    }

    public static class ServerEntry extends OkaeriConfig {

        @CustomKey("id")
        public String id = "server";

        @CustomKey("display-name")
        public String displayName = "<aqua><bold>Server";

        @Comment("Exact server name from Velocity's velocity.toml.")
        @CustomKey("velocity-name")
        public String velocityName = "Server";

        @Comment("Direct host:port for asynchronous Minecraft status ping (e.g. 127.0.0.1:30020).")
        @CustomKey("address")
        public String address = "";

        @Comment("Optional Calagopus server short ID or UUID for live power state and start/stop actions.")
        @CustomKey("calagopus-id")
        public String calagopusId = "";

        @CustomKey("slot")
        public int slot = 13;

        @CustomKey("description")
        public List<String> description = List.of();

        @Comment("If true, players need xclobby.server.access.<id> (or xclobby.server.manage) to join or start.")
        @CustomKey("require-permission")
        public boolean requirePermission = false;

        @CustomKey("online-material")
        public String onlineMaterial = "GREEN_TERRACOTTA";

        @CustomKey("starting-material")
        public String startingMaterial = "YELLOW_TERRACOTTA";

        @CustomKey("stopping-material")
        public String stoppingMaterial = "ORANGE_TERRACOTTA";

        @CustomKey("offline-material")
        public String offlineMaterial = "GRAY_TERRACOTTA";

        @Comment("Optional Base64 skin texture used when a material is set to PLAYER_HEAD.")
        @CustomKey("skull-texture")
        public String skullTexture = "";

        public ServerEntry() {
        }

        public ServerEntry(
            String id,
            String displayName,
            String velocityName,
            String address,
            String calagopusId,
            int slot,
            List<String> description,
            boolean requirePermission
        ) {
            this.id = id;
            this.displayName = displayName;
            this.velocityName = velocityName;
            this.address = address;
            this.calagopusId = calagopusId;
            this.slot = slot;
            this.description = new ArrayList<>(description);
            this.requirePermission = requirePermission;
        }
    }

    public static class MessagesSection extends OkaeriConfig {

        @CustomKey("prefix")
        public String prefix = "<dark_gray>[<aqua><bold>XCLobby</bold></aqua><dark_gray>] <reset>";

        @CustomKey("no-permission")
        public String noPermission = "<red>Dafür hast du keine Berechtigung.";

        @CustomKey("player-only")
        public String playerOnly = "<red>Dieser Befehl kann nur von Spielern verwendet werden.";

        @CustomKey("connecting")
        public String connecting = "<gray>Verbinde zu <aqua><bold>{server}</bold></aqua><gray>...";

        @CustomKey("server-offline")
        public String serverOffline = "<red>Dieser Server ist aktuell offline.";

        @CustomKey("server-starting")
        public String serverStarting = "<yellow>Server <white>{server} <yellow>wird gestartet...";

        @CustomKey("server-stopping")
        public String serverStopping = "<gold>Server <white>{server} <gold>wird gestoppt...";

        @CustomKey("power-action-failed")
        public String powerActionFailed = "<red>Power-Aktion für <white>{server} <red>fehlgeschlagen: <gray>{error}";

        @CustomKey("players-hidden")
        public String playersHidden = "<red>Alle Spieler wurden ausgeblendet.";

        @CustomKey("players-shown")
        public String playersShown = "<green>Alle Spieler sind wieder sichtbar.";

        @CustomKey("cooldown")
        public String cooldown = "<red>Bitte warte einen kurzen Moment.";

        @CustomKey("fly-enabled")
        public String flyEnabled = "<green>Flugmodus aktiviert!";

        @CustomKey("fly-disabled")
        public String flyDisabled = "<red>Flugmodus deaktiviert!";

        @CustomKey("fixed")
        public String fixed = "<green>Dein Inventar und Spawn wurden zurückgesetzt.";

        @CustomKey("spawn-saved")
        public String spawnSaved = "<green>Lobby-Spawn gespeichert (<white>{world} {x} / {y} / {z}<green>).";

        @CustomKey("reloaded")
        public String reloaded = "<green>XCLobby-Konfiguration wurde neu geladen.";
    }
}
