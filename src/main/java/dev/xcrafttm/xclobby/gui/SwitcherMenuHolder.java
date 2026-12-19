package dev.xcrafttm.xclobby.gui;

import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public final class SwitcherMenuHolder implements InventoryHolder {

    private final UUID viewerId;
    private Inventory inventory;

    public SwitcherMenuHolder(UUID viewerId) {
        this.viewerId = viewerId;
    }

    public UUID viewerId() {
        return this.viewerId;
    }

    public void attachInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return this.inventory;
    }
}
