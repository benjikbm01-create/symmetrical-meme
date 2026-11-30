package com.starhaven.discovery;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/**
 * Something the scanner can learn about. {@code where} is the planet id it belongs to (for the PDA's grouping).
 */
public record Discovery(String id, String where, Item icon, Predicate<BlockState> matches) {

    public Component title() {
        return Component.translatable("discovery.starhaven." + id);
    }

    public Component text() {
        return Component.translatable("discovery.starhaven." + id + ".text");
    }
}
