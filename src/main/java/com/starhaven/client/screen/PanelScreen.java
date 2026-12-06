package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.network.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Base of the server-driven screens (navigation, docking port, shipyard, engineering): holds the latest data the
 * server sent, sends button presses back as actions, and redraws whenever new data arrives.
 */
public abstract class PanelScreen extends Screen implements PanelView {

    protected final String kind;
    protected CompoundTag data;

    /** The panel data the server sent (tests open sub-pages from it). */
    public CompoundTag panelData() {
        return data;
    }
    protected int left, top;
    protected final int w, h;

    protected PanelScreen(Component title, String kind, CompoundTag data, int w, int h) {
        super(title);
        this.kind = kind;
        this.data = data;
        this.w = w;
        this.h = h;
    }

    /** New data from the server for the open screen. */
    @Override
    public void update(CompoundTag data) {
        this.data = data;
        rebuildWidgets();
    }

    @Override
    public String kind() {
        return kind;
    }

    /** The server's reference for this screen (which ship, block or page it shows). */
    @Override
    public CompoundTag ref() {
        return data.getCompound("ref");
    }

    protected void act(String action, String arg) {
        ClientPlayNetworking.send(new ModNetwork.PanelAction(kind, data.getCompound("ref"), action, arg));
    }

    @Override
    protected void init() {
        left = (width - w) / 2;
        top = (height - h) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.frame(g, left, top, w, h);
        UiTheme.title(g, font, left, top, w, title);
    }

    protected Component text(String json) {
        if (json == null || json.isEmpty()) return Component.empty();
        try {
            Component c = Component.Serializer.fromJson(json, Minecraft.getInstance().level.registryAccess());
            return c == null ? Component.empty() : c;
        } catch (Exception e) {
            return Component.literal(json);
        }
    }

    protected static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** "icon  Name   have / need" row; returns the next y. */
    protected int partRow(GuiGraphics g, CompoundTag part, int x, int y, int width) {
        Item item = item(part.getString("item"));
        int have = part.getInt("have"), need = part.getInt("need");
        boolean ok = minecraft.player.getAbilities().instabuild || have >= need;
        g.renderItem(new ItemStack(item), x, y - 4);
        g.drawString(font, UiTheme.fit(font, item.getDescription().getString(), width - 64), x + 19, y, UiTheme.TEXT, false);
        String count = Math.min(have, 999) + " / " + need;
        g.drawString(font, count, x + width - font.width(count), y, ok ? UiTheme.GO : UiTheme.NO_GO, false);
        return y + 16;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
