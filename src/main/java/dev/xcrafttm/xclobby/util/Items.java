package dev.xcrafttm.xclobby.util;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

public final class Items {

    private Items() {
    }

    public static Material parseMaterial(String name, Material fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material parsed = Material.matchMaterial(name.trim());
        return parsed != null ? parsed : fallback;
    }

    public static ItemStack build(
        Material material,
        String name,
        List<Component> lore,
        String skullTexture,
        boolean glint,
        NamespacedKey tagKey,
        String tagValue
    ) {
        ItemStack stack = new ItemStack(material, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }

        if (name != null) {
            meta.displayName(Text.parseItem(name));
        }
        if (lore != null && !lore.isEmpty()) {
            meta.lore(lore);
        }
        if (glint) {
            meta.setEnchantmentGlintOverride(true);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        if (material == Material.PLAYER_HEAD && skullTexture != null && !skullTexture.isBlank() && meta instanceof SkullMeta skullMeta) {
            UUID profileId = UUID.nameUUIDFromBytes(skullTexture.getBytes(StandardCharsets.UTF_8));
            PlayerProfile profile = Bukkit.createProfile(profileId);
            profile.setProperty(new ProfileProperty("textures", skullTexture.trim()));
            skullMeta.setPlayerProfile(profile);
        }

        if (tagKey != null && tagValue != null) {
            meta.getPersistentDataContainer().set(tagKey, PersistentDataType.STRING, tagValue);
        }

        stack.setItemMeta(meta);
        return stack;
    }

    public static String readTag(ItemStack item, NamespacedKey key) {
        if (item == null || item.getType().isAir()) {
            return null;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return null;
        }
        return meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }
}
