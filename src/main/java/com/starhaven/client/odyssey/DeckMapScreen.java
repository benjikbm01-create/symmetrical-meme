package com.starhaven.client.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.client.settings.ClientSettings;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.TextView;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.odyssey.OdysseyLayout;
import com.starhaven.world.Planets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The Odyssey's deck map (Stage 7), opened from a Deck-Map Terminal. Static layout data ({@link OdysseyLayout} and the
 * plan textures generated with it), no server round trip. Deck tabs, the plan scaled to the space (bow at the top), the
 * room list (its colour, its name, "you are here"), hovering or choosing a room outlines it on the plan and shows what it
 * holds, and a legend of lifts and stairs as icon + words. The "you are here" marker blinks (steady with reduced motion).
 */
public class DeckMapScreen extends UiScreen {

    private static final String K = "screen.starhaven.ui.deckmap.";
    private static final ResourceLocation[] PLANS = {Starhaven.id("textures/gui/odyssey_deck_0.png"),
        Starhaven.id("textures/gui/odyssey_deck_1.png")};
    private static final int TEX_PX = 3, TEX_W = 256, TEX_H = 512;

    private int deck;
    private final int[] here;   // local x, y, z of the player, or null when not aboard
    @Nullable private OdysseyLayout.Room picked;
    @Nullable private OdysseyLayout.Room hoveredOnPlan;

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

    @Nullable
    private OdysseyLayout.Room current() {
        return here == null ? null : OdysseyLayout.roomAt(here[0], here[1], here[2]).orElse(null);
    }

    private Component roomName(OdysseyLayout.Room r) {
        return Component.translatable("odyssey.starhaven.room." + r.id());
    }

    private void showDeck(int d) {
        deck = d;
        picked = null;
        rebuildWidgets();
    }

    @Override
    protected UiNode build(Ui ui) {
        UiNode title = Parts.titleBar(this.title, () -> Component.translatable(deck == 0 ? "gui.starhaven.deck_map.lower" : "gui.starhaven.deck_map.upper"),
            new UiButton(() -> Component.translatable("gui.starhaven.deck_map.lower"), () -> showDeck(0)).kind(UiButton.Kind.TAB)
                .selectedWhen(() -> deck == 0).id("lower"),
            new UiButton(() -> Component.translatable("gui.starhaven.deck_map.upper"), () -> showDeck(1)).kind(UiButton.Kind.TAB)
                .selectedWhen(() -> deck == 1).id("upper"));
        UiNode map = new Frame(Frame.Style.DISPLAY, new Paint(80, 150, this::paintPlan)
            .says(() -> Component.translatable(K + "map_says", Component.translatable(deck == 0 ? "gui.starhaven.deck_map.lower" : "gui.starhaven.deck_map.upper")))
            .grow(1)).pad(3).grow(2);
        ListView<OdysseyLayout.Room> list = new ListView<>(this::rooms, 12, this::paintRoom, r -> {
            OdysseyLayout.Room cur = current();
            return cur != null && cur.id().equals(r.id()) ? Component.translatable(K + "room_here", roomName(r)) : roomName(r);
        }).selection(() -> picked, r -> picked = r);
        list.id("rooms_" + deck);
        TextView info = new TextView(() -> {
            OdysseyLayout.Room r = hoveredOnPlan != null ? hoveredOnPlan : picked;
            if (r == null) return List.of(TextView.Para.of(Component.translatable(K + "pick_room"), Tone.DIM));
            return List.of(TextView.Para.of(roomName(r), Tone.ACCENT), TextView.Para.of(Component.translatable("odyssey.starhaven.room." + r.id() + ".info"), Tone.NORMAL));
        }).rows(5);
        info.id("info");
        FlowRow legend = new FlowRow(8,
            Flex.row(3, Icon.of("up", UiColors.good()).align(Flex.Align.CENTER), Text.of(Component.translatable(K + "legend_lifts")).tone(Tone.NORMAL)),
            Flex.row(3, Icon.of("route", 0xFF92A9B8).align(Flex.Align.CENTER), Text.of(Component.translatable(K + "legend_stairs")).tone(Tone.NORMAL)),
            Flex.row(3, Icon.of("here", UiColors.bad()).align(Flex.Align.CENTER), Text.of(Component.translatable("gui.starhaven.deck_map.you_are_here")).tone(Tone.NORMAL)));
        UiNode side = Flex.col(4,
            Flex.row(4, Icon.of(here == null ? "info" : "here", here == null ? UiColors.TEAL_DK : UiColors.bad()).align(Flex.Align.START),
                Text.of(Component.translatable(here == null ? "gui.starhaven.deck_map.not_aboard" : "gui.starhaven.deck_map.hint")).wrap().tone(Tone.DIM).grow(1)),
            new Frame(Frame.Style.DISPLAY, list.grow(1)).grow(1),
            new Frame(Frame.Style.DISPLAY, info),
            new Frame(Frame.Style.INSET, legend));
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, Flex.row(5, map, side.grow(3).min(140, 0)).grow(1)));
    }

    private void paintRoom(Ui ui, GuiGraphics g, OdysseyLayout.Room r, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        g.fill(x, y + 2, x + 7, y + 9, 0xFF000000 | r.colour());
        OdysseyLayout.Room cur = current();
        boolean mine = cur != null && cur.id().equals(r.id());
        if (hov) hoverList = r;
        ui.text(g, roomName(r), x + 10, y + 1, Math.max(0, w - 10 - (mine ? 10 : 0)), Ui.LINE,
            (mine ? Tone.GOOD : Tone.NORMAL).on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
        if (mine) Ui.icon(g, "here", x + w - 9, y + 2, UiColors.good());
    }

    @Nullable private OdysseyLayout.Room hoverList;

    /** The plan, scaled to fit (bow up); the hovered or chosen room outlined; the "you are here" marker. */
    private void paintPlan(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        float scale = Math.min(w / (float) (OdysseyLayout.W * TEX_PX), h / (float) (OdysseyLayout.L * TEX_PX));
        int mapW = Math.round(OdysseyLayout.W * TEX_PX * scale), mapH = Math.round(OdysseyLayout.L * TEX_PX * scale);
        int mapX = x + (w - mapW) / 2, mapY = y + (h - mapH) / 2;
        g.blit(PLANS[deck], mapX, mapY, mapW, mapH, 0, 0, OdysseyLayout.W * TEX_PX, OdysseyLayout.L * TEX_PX, TEX_W, TEX_H);
        hoveredOnPlan = null;
        if (mx >= mapX && mx < mapX + mapW && my >= mapY && my < mapY + mapH) {
            int lx = (int) ((mx - mapX) / (TEX_PX * scale)), lz = (int) ((my - mapY) / (TEX_PX * scale));
            hoveredOnPlan = OdysseyLayout.roomAt(lx, deck == 0 ? 1 : OdysseyLayout.DECK_FLOOR_Y[1] + 1, lz).orElse(null);
        }
        OdysseyLayout.Room show = hoveredOnPlan != null ? hoveredOnPlan : hoverList != null ? hoverList : picked;
        hoverList = null;
        if (show != null) {
            for (OdysseyLayout.Room r : OdysseyLayout.ROOMS) {
                if (r.deck() != deck || !r.id().equals(show.id())) continue;
                int x0 = mapX + Math.round(r.x0() * TEX_PX * scale), z0 = mapY + Math.round(r.z0() * TEX_PX * scale);
                int x1 = mapX + Math.round((r.x1() + 1) * TEX_PX * scale), z1 = mapY + Math.round((r.z1() + 1) * TEX_PX * scale);
                g.fill(x0, z0, x1, z1, 0x40FFFFFF);
                g.renderOutline(x0, z0, x1 - x0, z1 - z0, UiColors.CYAN);
            }
        }
        if (hoveredOnPlan != null) ui.tooltip(roomName(hoveredOnPlan), mx, my);
        if (here != null && (here[1] > OdysseyLayout.DECK_FLOOR_Y[1] ? 1 : 0) == deck) {
            int px = mapX + Math.round((here[0] + 0.5f) * TEX_PX * scale), pz = mapY + Math.round((here[2] + 0.5f) * TEX_PX * scale);
            boolean on = ClientSettings.reducedMotion() || (System.currentTimeMillis() / 400) % 2 == 0;
            g.fill(px - 3, pz - 3, px + 4, pz + 4, on ? 0xFFFFFFFF : UiColors.good());
            g.fill(px - 2, pz - 2, px + 3, pz + 3, UiColors.bad());
        }
    }
}
