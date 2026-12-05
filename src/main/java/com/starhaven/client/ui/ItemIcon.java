package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** An item drawn as an icon (16x16, centred), with its name as narration and tooltip. */
public class ItemIcon extends UiNode {

    private final Supplier<ItemStack> stack;

    public ItemIcon(Supplier<ItemStack> stack) {
        this.stack = stack;
        this.tooltip = () -> {
            ItemStack s = stack.get();
            return s == null || s.isEmpty() ? null : s.getHoverName();
        };
    }

    @Override
    protected int prefW(Ui ui) {
        return 16;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return 16;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        ItemStack s = stack.get();
        if (s != null && !s.isEmpty()) g.renderItem(s, x + (w - 16) / 2, y + (h - 16) / 2);
    }

    @Override
    public Component narration() {
        ItemStack s = stack.get();
        return s == null || s.isEmpty() ? null : s.getHoverName();
    }
}
