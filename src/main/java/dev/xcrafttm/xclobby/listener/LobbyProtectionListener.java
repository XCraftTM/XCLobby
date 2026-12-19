package dev.xcrafttm.xclobby.listener;

import dev.xcrafttm.xclobby.XCLobbyPlugin;
import dev.xcrafttm.xclobby.config.LobbyConfig;
import org.bukkit.GameMode;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

public final class LobbyProtectionListener implements Listener {

    private final XCLobbyPlugin plugin;

    public LobbyProtectionListener(XCLobbyPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean isExempt(Player player) {
        return player.getGameMode() == GameMode.CREATIVE;
    }

    @EventHandler
    public void onVoidFall(PlayerMoveEvent event) {
        LobbyConfig.ProtectionSection protection = this.plugin.config().protection;
        if (!protection.voidTeleportEnabled) {
            return;
        }
        if (event.getTo().getY() < protection.voidY && event.getFrom().getY() != event.getTo().getY()) {
            this.plugin.teleportToSpawn(event.getPlayer(), true);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (this.plugin.config().protection.disableDamage && event.getEntity() instanceof Player) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFoodChange(FoodLevelChangeEvent event) {
        if (this.plugin.config().protection.disableHunger) {
            event.setCancelled(true);
            event.setFoodLevel(20);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (this.plugin.config().protection.disableBlockBreak && !this.isExempt(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (this.plugin.config().protection.disableBlockPlace && !this.isExempt(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(PlayerDropItemEvent event) {
        if (event.isCancelled()) {
            return;
        }
        if (this.plugin.config().protection.disableItemDrop && !this.isExempt(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (this.plugin.config().protection.disableItemPickup
            && event.getEntity() instanceof Player player
            && !this.isExempt(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCraft(CraftItemEvent event) {
        if (this.plugin.config().protection.disableItemCraft
            && event.getWhoClicked() instanceof Player player
            && !this.isExempt(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        if (this.plugin.config().protection.disableItemConsume && !this.isExempt(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwapHand(PlayerSwapHandItemsEvent event) {
        if (this.plugin.config().protection.disableInventoryMove && !this.isExempt(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.isCancelled()) {
            return;
        }
        if (this.plugin.config().protection.disableInventoryMove
            && event.getWhoClicked() instanceof Player player
            && !this.isExempt(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.isCancelled()) {
            return;
        }
        if (this.plugin.config().protection.disableInventoryMove
            && event.getWhoClicked() instanceof Player player
            && !this.isExempt(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onWorldInteract(PlayerInteractEvent event) {
        if (this.isExempt(event.getPlayer())) {
            return;
        }
        LobbyConfig.ProtectionSection protection = this.plugin.config().protection;
        if (event.getAction() == Action.PHYSICAL) {
            event.setCancelled(true);
            return;
        }
        Block clicked = event.getClickedBlock();
        if (clicked != null && (protection.disableBlockPlace || protection.disableBlockBreak)) {
            if (protection.allowSignInteract && Tag.ALL_SIGNS.isTagged(clicked.getType())) {
                return;
            }
            if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!this.plugin.config().protection.disableMobSpawning) {
            return;
        }
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();
        if (reason != CreatureSpawnEvent.SpawnReason.CUSTOM && reason != CreatureSpawnEvent.SpawnReason.COMMAND) {
            event.setCancelled(true);
        }
    }
}
