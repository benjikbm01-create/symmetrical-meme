package com.starhaven.fabricator;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One blueprint: what it makes, what it costs, and (optionally) which discovery unlocks it.
 */
public record FabricatorRecipe(String id, Category category, Item result, int count, List<Part> parts,
                               @Nullable String requiresDiscovery) {

    public enum Category {
        TOOLS, EQUIPMENT, ELECTRONICS, HABITAT, SURVIVAL, SPACECRAFT, VEHICLES;

        public Component title() {
            return Component.translatable("fabricator.starhaven.category." + name().toLowerCase());
        }
    }

    /** An ingredient: a specific item, or any item of a tag (e.g. any wool). */
    public record Part(@Nullable Item item, @Nullable TagKey<Item> tag, int count, @Nullable Component tagName) {
        public static Part of(Item item, int count) {
            return new Part(item, null, count, null);
        }

        public static Part tag(TagKey<Item> tag, int count, Component name) {
            return new Part(null, tag, count, name);
        }

        public boolean matches(ItemStack stack) {
            return item != null ? stack.is(item) : tag != null && stack.is(tag);
        }

        public Component name() {
            return item != null ? item.getDescription() : tagName;
        }

        public int have(Player player) {
            int sum = 0;
            for (ItemStack s : player.getInventory().items) if (matches(s)) sum += s.getCount();
            return sum;
        }
    }

    public Component description() {
        return Component.translatable("fabricator.starhaven.desc." + id);
    }

    public boolean unlocked(java.util.List<String> discoveries) {
        return requiresDiscovery == null || discoveries.contains(requiresDiscovery);
    }

    public boolean affordable(Player player) {
        if (player.getAbilities().instabuild) return true;
        for (Part p : parts) if (p.have(player) < p.count()) return false;
        return true;
    }
}
