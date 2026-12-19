package dev.xcrafttm.xclobby.listener;

import dev.xcrafttm.xclobby.XCLobbyPlugin;
import dev.xcrafttm.xclobby.config.LobbyConfig;
import dev.xcrafttm.xclobby.gui.SwitcherMenuService;
import dev.xcrafttm.xclobby.service.PlayerVisibilityService;
import dev.xcrafttm.xclobby.util.Items;
import dev.xcrafttm.xclobby.util.Text;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.GameMode;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

public final class HotbarListener implements Listener {

    public static final String TAG_SPAWN = "spawn";
    public static final String TAG_SWITCHER = "switcher";
    public static final String TAG_HIDER = "hider";
    public static final String TAG_THROW = "throw";

    private final XCLobbyPlugin plugin;
    private final SwitcherMenuService switcherMenuService;
    private final PlayerVisibilityService visibilityService;
    private final Map<UUID, Long> hiderCooldowns = new ConcurrentHashMap<>();
    private final Map<UUID, Long> throwCooldowns = new ConcurrentHashMap<>();

    public HotbarListener(
        XCLobbyPlugin plugin,
        SwitcherMenuService switcherMenuService,
        PlayerVisibilityService visibilityService
    ) {
        this.plugin = plugin;
        this.switcherMenuService = switcherMenuService;
        this.visibilityService = visibilityService;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        String tag = Items.readTag(event.getItem(), this.plugin.hotbarKey());
        if (tag == null) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();

        switch (tag) {
            case TAG_SPAWN -> this.plugin.teleportToSpawn(player, true);
            case TAG_SWITCHER -> this.switcherMenuService.open(player);
            case TAG_HIDER -> this.handlePlayerHider(player);
            case TAG_THROW -> {
                if (this.plugin.config().hotbar.throwItem.triggerOnRightClick) {
                    this.triggerThrowBoost(player);
                }
            }
            default -> {
                // Unknown tag; ignore.
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }

        String tag = Items.readTag(event.getItemDrop().getItemStack(), this.plugin.hotbarKey());
        if (TAG_THROW.equals(tag)) {
            event.setCancelled(true);
            this.triggerThrowBoost(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        this.hiderCooldowns.remove(id);
        this.throwCooldowns.remove(id);
    }

    private void handlePlayerHider(Player player) {
        LobbyConfig config = this.plugin.config();
        if (!this.tryCooldown(this.hiderCooldowns, player.getUniqueId(), config.hotbar.playerHider.cooldownMs)) {
            player.sendMessage(Text.parse(config.messages.prefix + config.messages.cooldown));
            return;
        }

        boolean hidden = this.visibilityService.toggle(player);
        this.plugin.updatePlayerHiderItem(player);
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, hidden ? 0.85f : 1.15f);
        player.sendMessage(Text.parse(config.messages.prefix + (hidden ? config.messages.playersHidden : config.messages.playersShown)));
    }

    private void triggerThrowBoost(Player player) {
        LobbyConfig.ThrowHotbarItem throwCfg = this.plugin.config().hotbar.throwItem;
        if (!throwCfg.enabled) {
            return;
        }
        if (!this.tryCooldown(this.throwCooldowns, player.getUniqueId(), throwCfg.cooldownMs)) {
            return;
        }

        Vector direction = player.getEyeLocation().getDirection().normalize();
        direction.setY(Math.max(direction.getY() + throwCfg.verticalBoost, 0.2));
        player.setVelocity(direction.multiply(throwCfg.velocityMultiplier));
        player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 0.6f, 1.3f);
        player.getWorld().spawnParticle(Particle.FLAME, player.getLocation().add(0, 0.6, 0), 10, 0.2, 0.2, 0.2, 0.04);
    }

    private boolean tryCooldown(Map<UUID, Long> map, UUID playerId, long cooldownMs) {
        if (cooldownMs <= 0L) {
            return true;
        }
        long now = System.currentTimeMillis();
        Long previous = map.get(playerId);
        if (previous != null && (now - previous) < cooldownMs) {
            return false;
        }
        map.put(playerId, now);
        return true;
    }
}
