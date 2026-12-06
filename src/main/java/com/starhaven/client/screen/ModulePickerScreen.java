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

    private static final int CARD_W = 112;
    private static final int CARD_H = 62;
    private int left, top;

    public ModulePickerScreen() {
        super(Component.translatable("screen.starhaven.module_picker"));
    }

    private static final int COLS = 4;

    private int cardX(int i) {
        return left + (i % COLS) * (CARD_W + 8);
    }

    private int cardY(int i) {
        return top + 18 + (i / COLS) * (CARD_H + 6);
    }

    private int rows() {
        return (ModuleType.buildables().length + COLS - 1) / COLS;
    }

    @Override
    protected void init() {
        left = (width - (CARD_W * COLS + 8 * (COLS - 1))) / 2;
        top = (height - (CARD_H * rows() + 6 * (rows() - 1) + 32)) / 2;
    }

    private boolean locked(ModuleType t) {
        return t.requires != null && !minecraft.player.getAbilities().instabuild
            && !com.starhaven.discovery.Discoveries.knows(minecraft.player, t.requires);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int w = CARD_W * COLS + 8 * (COLS - 1), h = CARD_H * rows() + 6 * (rows() - 1) + 32;
        UiTheme.frame(g, left - 4, top - 4, w + 8, h + 8);
        UiTheme.title(g, font, left - 4, top - 4, w + 8, title);
        g.drawString(font, Component.translatable("screen.starhaven.module_picker.help"), left, top + h - 10, UiTheme.TEXT_DARK, false);
        ItemStack held = minecraft.player.getMainHandItem();
        ModuleType current = held.getItem() instanceof HabitatBuilderItem ? HabitatBuilderItem.selected(held) : null;
        ModuleType[] types = ModuleType.buildables();
        for (int i = 0; i < types.length; i++) {
            ModuleType t = types[i];
            int x = cardX(i), y = cardY(i);
            boolean hover = mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H;
            boolean locked = locked(t);
            UiTheme.display(g, x, y, CARD_W, CARD_H);
            if (t == current) g.fill(x + 1, y + 1, x + CARD_W - 1, y + 3, UiTheme.TEAL);
            if (hover) g.fill(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, 0x22FFFFFF);
            g.drawString(font, UiTheme.fit(font, t.displayName().getString(), CARD_W - 10), x + 5, y + 5, locked ? UiTheme.TEXT_DIM : UiTheme.CYAN, false);
            String size = t.width + "×" + t.length + (t.pressurised() ? "" : " · " + Component.translatable("screen.starhaven.module_open").getString());
            g.drawString(font, size, x + 5, y + 15, UiTheme.TEXT_DIM, false);
            if (locked) {
                UiTheme.paragraph(g, font, Component.translatable("builder.starhaven.needs_research",
                    Component.translatable("research.starhaven." + t.requires)), x + 5, y + 27, CARD_W - 10, UiTheme.ORANGE);
                continue;
            }
            int cx = x + 5, cy = y + CARD_H - 18;
            for (ModuleType.Cost cost : t.costs) {
                int have = minecraft.player.getInventory().countItem(cost.item());
                boolean ok = minecraft.player.getAbilities().instabuild || have >= cost.count();
                g.renderItem(new ItemStack(cost.item()), cx, cy - 2);
                g.drawString(font, Integer.toString(cost.count()), cx + 16, cy + 3, ok ? UiTheme.GO : UiTheme.NO_GO, false);
                cx += 34;
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        ModuleType[] types = ModuleType.buildables();
        for (int i = 0; i < types.length; i++) {
            int x = cardX(i), y = cardY(i);
            if (mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H) {
                g.renderTooltip(font, font.split(types[i].description(), 200), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        ModuleType[] types = ModuleType.buildables();
        for (int i = 0; i < types.length; i++) {
            int x = cardX(i), y = cardY(i);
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
