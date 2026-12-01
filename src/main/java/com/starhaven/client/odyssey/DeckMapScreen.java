package com.starhaven.client.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.client.UiTheme;
import com.starhaven.odyssey.OdysseyLayout;
import com.starhaven.world.Planets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * The Odyssey's deck map, opened from a Deck-Map Terminal. Everything shown is static layout data
 * ({@link OdysseyLayout} and the plan textures generated with it), so no server round trip is needed. One deck at a time,
 * bow at the top; the room list on the right highlights its room on the plan, hovering the plan names the room, and a
 * blinking marker shows where you stand when you are aboard.
 */
public class DeckMapScreen extends Screen {

    private static final ResourceLocation[] PLANS = {Starhaven.id("textures/gui/odyssey_deck_0.png"),
        Starhaven.id("textures/gui/odyssey_deck_1.png")};
    private static final int TEX_PX = 3, TEX_W = 256, TEX_H = 512;

    private int deck;
    private final int[] here;   // local x, y, z of the player, or null when not aboard
    private int mapX, mapY;
    private float scale;
    private int listX;
    private String hoverRoom;

    public DeckMapScreen() {
        super(Component.translatable("gui.starhaven.deck_map.title"));
        this.here = localPosition();
        this.deck = here != null && here[1] > OdysseyLayout.DECK_FLOOR_Y[1] ? 1 : 0;
    }

    private static int[] localPosition() {
        Player p = Minecraft.getInstance().player;
        if (p == null || !p.level().dimension().equals(Planets.INTERIORS_KEY)) return null;
        int x = (int) Math.floor(p.getX()) - Math.floorDiv((int) Math.floor(p.getX()), 128) * 128;
        int y = (int) Math.floor(p.getY()) - 64;
        int z = (int) Math.floor(p.getZ());
        if (x < 0 || x >= OdysseyLayout.W || z < 0 || z >= OdysseyLayout.L || y < 0 || y >= OdysseyLayout.H) return null;
        return new int[]{x, y, z};
    }

    @Override
    protected void init() {
        int mapH = height - 56;
        scale = mapH / (float) (OdysseyLayout.L * TEX_PX);
        int mapW = Math.round(OdysseyLayout.W * TEX_PX * scale);
        int total = mapW + 12 + 150;
        mapX = (width - total) / 2;
        mapY = 40;
        listX = mapX + mapW + 12;
        addRenderableWidget(Button.builder(Component.translatable("gui.starhaven.deck_map.lower"), b -> deck = 0)
            .bounds(listX, mapY - 22, 72, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.starhaven.deck_map.upper"), b -> deck = 1)
            .bounds(listX + 76, mapY - 22, 72, 18).build());
    }

    private List<OdysseyLayout.Room> rooms() {
        List<OdysseyLayout.Room> out = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        for (OdysseyLayout.Room r : OdysseyLayout.ROOMS) {
            if (r.deck() == deck && !seen.contains(r.id())) {
                out.add(r);
                seen.add(r.id());
            }
        }
        return out;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int mapW = Math.round(OdysseyLayout.W * TEX_PX * scale), mapH = Math.round(OdysseyLayout.L * TEX_PX * scale);
        g.drawString(font, title.copy().append(" - ").append(Component.translatable(deck == 0 ? "gui.starhaven.deck_map.lower"
            : "gui.starhaven.deck_map.upper")), mapX, 8, UiTheme.TEXT);
        g.drawString(font, Component.translatable(here == null ? "gui.starhaven.deck_map.not_aboard" : "gui.starhaven.deck_map.hint"),
            mapX, 20, UiTheme.TEXT_DIM);
        UiTheme.display(g, mapX - 3, mapY - 3, mapW + 6, mapH + 6);
        g.blit(PLANS[deck], mapX, mapY, mapW, mapH, 0, 0, OdysseyLayout.W * TEX_PX, OdysseyLayout.L * TEX_PX, TEX_W, TEX_H);

        // which room is under the mouse (plan) or highlighted (list)
        hoverRoom = null;
        OdysseyLayout.Room hovered = null;
        if (mouseX >= mapX && mouseX < mapX + mapW && mouseY >= mapY && mouseY < mapY + mapH) {
            int lx = (int) ((mouseX - mapX) / (TEX_PX * scale)), lz = (int) ((mouseY - mapY) / (TEX_PX * scale));
            hovered = OdysseyLayout.roomAt(lx, deck == 0 ? 1 : OdysseyLayout.DECK_FLOOR_Y[1] + 1, lz).orElse(null);
        }
        int y = mapY;
        OdysseyLayout.Room current = here == null ? null
            : OdysseyLayout.roomAt(here[0], here[1], here[2]).orElse(null);
        for (OdysseyLayout.Room r : rooms()) {
            boolean over = mouseX >= listX && mouseX < listX + 150 && mouseY >= y && mouseY < y + 11;
            if (over) hovered = r;
            boolean mine = current != null && current.id().equals(r.id());
            g.fill(listX, y + 2, listX + 6, y + 8, 0xFF000000 | r.colour());
            String name = Component.translatable("odyssey.starhaven.room." + r.id()).getString();
            g.drawString(font, UiTheme.fit(font, name, 140), listX + 10, y + 1,
                hovered != null && hovered.id().equals(r.id()) ? UiTheme.CYAN : mine ? UiTheme.GO : UiTheme.TEXT);
            y += 11;
        }
        if (hovered != null) {
            OdysseyLayout.Room h = hovered;
            for (OdysseyLayout.Room r : OdysseyLayout.ROOMS) {
                if (r.deck() != deck || !r.id().equals(h.id())) continue;
                int x0 = mapX + Math.round(r.x0() * TEX_PX * scale), z0 = mapY + Math.round(r.z0() * TEX_PX * scale);
                int x1 = mapX + Math.round((r.x1() + 1) * TEX_PX * scale), z1 = mapY + Math.round((r.z1() + 1) * TEX_PX * scale);
                g.fill(x0, z0, x1, z1, 0x40FFFFFF);
                g.renderOutline(x0, z0, x1 - x0, z1 - z0, UiTheme.CYAN);
            }
            hoverRoom = h.id();
            int infoY = Math.max(y + 8, mapY + mapH - 40);
            g.drawWordWrap(font, Component.translatable("odyssey.starhaven.room." + h.id() + ".info"), listX, infoY, 150, UiTheme.TEXT_DIM);
        }
        // you are here
        if (here != null && (here[1] > OdysseyLayout.DECK_FLOOR_Y[1] ? 1 : 0) == deck) {
            int px = mapX + Math.round((here[0] + 0.5f) * TEX_PX * scale), pz = mapY + Math.round((here[2] + 0.5f) * TEX_PX * scale);
            boolean on = (System.currentTimeMillis() / 400) % 2 == 0;
            g.fill(px - 3, pz - 3, px + 4, pz + 4, on ? 0xFFFFFFFF : UiTheme.GO);
            g.fill(px - 2, pz - 2, px + 3, pz + 3, UiTheme.NO_GO);
            g.drawString(font, Component.translatable("gui.starhaven.deck_map.you_are_here"), px + 6, pz - 4, UiTheme.TEXT);
        }
        g.drawString(font, Component.translatable("gui.starhaven.deck_map.legend"), mapX, mapY + mapH + 6, UiTheme.TEXT_DIM);
        if (hoverRoom != null && mouseX < listX) {
            g.renderTooltip(font, Component.translatable("odyssey.starhaven.room." + hoverRoom), mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
