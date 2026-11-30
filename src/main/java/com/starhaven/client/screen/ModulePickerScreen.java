package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.habitat.ModuleType;
import com.starhaven.item.HabitatBuilderItem;
import com.starhaven.network.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Choose what the Habitat Builder builds: one card per module with its purpose and cost. */
public class ModulePickerScreen extends Screen {

    private static final int CARD_W = 150;
    private static final int CARD_H = 92;
    private int left, top;

    public ModulePickerScreen() {
        super(Component.translatable("screen.starhaven.module_picker"));
    }

    @Override
    protected void init() {
        left = (width - (CARD_W * 2 + 18)) / 2;
        top = (height - (CARD_H * 2 + 40)) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int w = CARD_W * 2 + 18, h = CARD_H * 2 + 40;
        UiTheme.frame(g, left - 4, top - 4, w + 8, h + 8);
        UiTheme.title(g, font, left - 4, top - 4, w + 8, title);
        ItemStack held = minecraft.player.getMainHandItem();
        ModuleType current = held.getItem() instanceof HabitatBuilderItem ? HabitatBuilderItem.selected(held) : null;
        ModuleType[] types = ModuleType.values();
        for (int i = 0; i < types.length; i++) {
            ModuleType t = types[i];
            int x = left + (i % 2) * (CARD_W + 10), y = top + 18 + (i / 2) * (CARD_H + 8);
            boolean hover = mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H;
            UiTheme.display(g, x, y, CARD_W, CARD_H);
            if (t == current) g.fill(x + 1, y + 1, x + CARD_W - 1, y + 3, UiTheme.TEAL);
            if (hover) g.fill(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, 0x22FFFFFF);
            g.drawString(font, t.displayName(), x + 6, y + 6, UiTheme.CYAN, false);
            int ty = UiTheme.paragraph(g, font, t.description(), x + 6, y + 18, CARD_W - 12, UiTheme.TEXT) + 2;
            for (ModuleType.Cost cost : t.costs) {
                int have = minecraft.player.getInventory().countItem(cost.item());
                boolean ok = minecraft.player.getAbilities().instabuild || have >= cost.count();
                g.renderItem(new ItemStack(cost.item()), x + 6, ty - 4);
                g.drawString(font, have + "/" + cost.count(), x + 24, ty + 1, ok ? UiTheme.GO : UiTheme.NO_GO, false);
                ty += 0;
                x += 42;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        ModuleType[] types = ModuleType.values();
        for (int i = 0; i < types.length; i++) {
            int x = left + (i % 2) * (CARD_W + 10), y = top + 18 + (i / 2) * (CARD_H + 8);
            if (mx >= x && mx < x + CARD_W && my >= y && my < y + CARD_H) {
                ClientPlayNetworking.send(new ModNetwork.SelectModule(types[i].id()));
                ItemStack held = minecraft.player.getMainHandItem();
                if (held.getItem() instanceof HabitatBuilderItem) held.set(com.starhaven.registry.ModDataComponents.SELECTED_MODULE, types[i].id());
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
