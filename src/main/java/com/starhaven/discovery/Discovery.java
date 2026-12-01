package com.starhaven.discovery;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/**
 * Something the scanner can learn about. {@code where} is the planet id it belongs to (for the PDA's grouping).
 * Block discoveries match block states; creature discoveries (Stage 5) name a species id in {@code creature} and match
 * no block.
 */
public record Discovery(String id, String where, Item icon, Predicate<BlockState> matches, @Nullable String creature) {

    public Discovery(String id, String where, Item icon, Predicate<BlockState> matches) {
        this(id, where, icon, matches, null);
    }

    public boolean isCreature() {
        return creature != null;
    }

    public Component title() {
        return Component.translatable("discovery.starhaven." + id);
    }

    public Component text() {
        return Component.translatable("discovery.starhaven." + id + ".text");
    }

    /** What the scanner HUD calls it: creatures stay an "unknown lifeform" until scanned. */
    public Component scanTitle(boolean known) {
        return isCreature() && !known ? Component.translatable("discovery.starhaven.unknown_lifeform") : title();
    }
}
