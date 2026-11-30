package com.starhaven.client.screen;

import com.starhaven.client.ClientState;
import com.starhaven.client.UiTheme;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.guide.Hints;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.PlayerData;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Personal Data Assistant: guide, discoveries, blueprints, planets and your status, in plain language. */
public class PdaScreen extends Screen {

    private static final int W = 340;
    private static final int H = 210;
    private enum Tab { GUIDE, DATABASE, BLUEPRINTS, PLANETS, STATUS }

    private record Entry(Component title, Component text, ItemStack icon, boolean enabled) {}

    private static Tab lastTab = Tab.GUIDE;
    private Tab tab = lastTab;
    private int selected;
    private int scroll;
    private int left, top;

    public PdaScreen() {
        super(Component.translatable("item.starhaven.pda"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    private List<Entry> entries() {
        PlayerData data = minecraft.player.getAttachedOrCreate(ModAttachments.PLAYER);
        List<Entry> out = new ArrayList<>();
        switch (tab) {
            case GUIDE -> {
                out.add(new Entry(Component.translatable("pda.starhaven.basics"), Component.translatable("pda.starhaven.basics.text"),
                    new ItemStack(ModItems.PDA), true));
                for (String id : Hints.ALL) {
                    if (!data.hasSeenHint(id)) continue;
                    out.add(new Entry(Component.translatable("hint.starhaven." + id + ".title"),
                        Component.translatable("hint.starhaven." + id + ".text"), new ItemStack(Items.PAPER), true));
                }
            }
            case DATABASE -> {
                for (Discovery d : Discoveries.ALL) {
                    boolean known = data.hasDiscovered(d.id());
                    out.add(known ? new Entry(d.title(), d.text(), new ItemStack(d.icon()), true)
                        : new Entry(Component.translatable("pda.starhaven.unknown", Component.translatable("planet.starhaven." + d.where())),
                        Component.translatable("pda.starhaven.unknown.text"), new ItemStack(Items.BARRIER), false));
                }
                // Research projects: done, or what sample they need.
                for (com.starhaven.science.Research r : com.starhaven.science.Research.values()) {
                    boolean done = data.hasDiscovered(r.id());
                    Component text = Component.empty().append(Component.translatable("research.starhaven." + r.id() + ".desc")).append("\n\n")
                        .append(done ? r.unlocks() : Component.translatable("pda.starhaven.research_needs", r.samples, r.sample().getDescription()));
                    out.add(new Entry(Component.translatable("pda.starhaven.research_entry", r.title()), text, new ItemStack(r.sample()), done));
                }
                for (String obs : new String[]{com.starhaven.science.Observatory.EARTH, com.starhaven.science.Observatory.MOON}) {
                    if (!data.hasDiscovered(obs)) continue;
                    out.add(new Entry(Component.translatable("observation.starhaven." + obs + ".title"),
                        Component.translatable("observation.starhaven." + obs + ".text"), new ItemStack(ModItems.TELESCOPE), true));
                }
            }
            case BLUEPRINTS -> {
                for (FabricatorRecipe r : FabricatorRecipes.all()) {
                    if (!r.unlocked(data.discoveries())) continue;
                    out.add(new Entry(r.result().getDescription(), Component.empty().append(r.category().title()).append(": ").append(r.description()),
                        new ItemStack(r.result()), true));
                }
            }
            case PLANETS -> {
                for (Planet p : Planets.ALL) {
                    Component stats = Component.translatable("pda.starhaven.planet_stats",
                        Component.translatable(p.breathable() ? "pda.starhaven.breathable" : "pda.starhaven.vacuum"),
                        String.format("%.2f", p.gravity()), p.sunlight());
                    out.add(new Entry(p.displayName(), Component.empty().append(p.description()).append("\n\n").append(stats),
                        new ItemStack(p == Planets.MOON ? ModItems.LUNAR_REGOLITH : p.orbit() ? ModItems.STATION_KIT : Items.GRASS_BLOCK), true));
                }
            }
            case STATUS -> {
                int total = Oxygen.total(minecraft.player), cap = Oxygen.totalCapacity(minecraft.player);
                Component text = Component.translatable("pda.starhaven.status.text",
                    Planets.of(minecraft.level.dimension()).map(Planet::displayName).orElse(Component.literal("?")),
                    Component.translatable("hud.starhaven.air." + ClientState.air.name().toLowerCase()),
                    Component.translatable(Oxygen.wearsFullSuit(minecraft.player) ? "pda.starhaven.suit_on" : "pda.starhaven.suit_off"),
                    Oxygen.seconds(total), Oxygen.seconds(cap),
                    Discoveries.ALL.stream().filter(d -> data.hasDiscovered(d.id())).count(), Discoveries.ALL.size());
                out.add(new Entry(Component.translatable("pda.starhaven.status"), text, new ItemStack(ModItems.SPACESUIT_HELMET), true));
                var chest = minecraft.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
                Component modules = Component.empty();
                for (String m : com.starhaven.survival.Suits.modules(chest)) {
                    modules = modules.copy().append("• ").append(Component.translatable("item.starhaven." + m)).append("\n");
                }
                out.add(new Entry(Component.translatable("pda.starhaven.suit"), Component.translatable("pda.starhaven.suit.text",
                    com.starhaven.survival.Suits.modules(chest).size(), com.starhaven.survival.Suits.SLOTS, modules,
                    ClientState.radiation * 100 / 300), new ItemStack(ModItems.SPACESUIT_CHESTPLATE), true));
                net.minecraft.core.BlockPos wp = minecraft.player.getAttached(ModAttachments.WAYPOINT);
                if (wp != null) {
                    out.add(new Entry(Component.translatable("pda.starhaven.waypoint"), Component.translatable("pda.starhaven.waypoint.text",
                        wp.getX(), wp.getZ()), new ItemStack(ModItems.TELESCOPE), true));
                }
            }
        }
        return out;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.frame(g, left, top, W, H);
        UiTheme.title(g, font, left, top, W, title);
        Tab[] tabs = Tab.values();
        int tx = left + 6;
        for (Tab t : tabs) {
            Component name = Component.translatable("pda.starhaven.tab." + t.name().toLowerCase());
            int tw = font.width(name) + 10;
            g.fill(tx, top + 20, tx + tw, top + 33, t == tab ? UiTheme.TEAL : UiTheme.FRAME_SHADE);
            g.drawString(font, name, tx + 5, top + 23, t == tab ? 0xFFFFFFFF : UiTheme.TEXT_DARK, false);
            tx += tw + 3;
        }
        List<Entry> entries = entries();
        if (selected >= entries.size()) selected = 0;
        int lx = left + 6, ly = top + 38, lw = 120, lh = H - 44;
        UiTheme.display(g, lx, ly, lw, lh);
        int visible = (lh - 4) / 18;
        for (int i = 0; i < Math.min(visible, entries.size() - scroll); i++) {
            Entry e = entries.get(i + scroll);
            int y = ly + 3 + i * 18;
            if (i + scroll == selected) g.fill(lx + 1, y - 1, lx + lw - 1, y + 17, UiTheme.SELECTION);
            g.renderItem(e.icon(), lx + 3, y);
            g.drawString(font, UiTheme.fit(font, e.title().getString(), lw - 26), lx + 22, y + 4, e.enabled() ? UiTheme.TEXT : 0xFF5C6B78, false);
        }
        int dx = lx + lw + 6, dw = left + W - 6 - dx;
        UiTheme.display(g, dx, ly, dw, lh);
        if (entries.isEmpty()) return;
        Entry e = entries.get(selected);
        g.drawString(font, e.title(), dx + 6, ly + 6, UiTheme.CYAN, false);
        g.fill(dx + 6, ly + 17, dx + dw - 6, ly + 18, UiTheme.TEAL_DIM);
        UiTheme.paragraph(g, font, e.text(), dx + 6, ly + 23, dw - 12, e.enabled() ? UiTheme.TEXT : UiTheme.TEXT_DIM);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int tx = left + 6;
        for (Tab t : Tab.values()) {
            int tw = font.width(Component.translatable("pda.starhaven.tab." + t.name().toLowerCase())) + 10;
            if (mx >= tx && mx < tx + tw && my >= top + 20 && my < top + 33) {
                tab = t;
                lastTab = t;
                selected = 0;
                scroll = 0;
                return true;
            }
            tx += tw + 3;
        }
        int lx = left + 6, ly = top + 38;
        if (mx >= lx && mx < lx + 120 && my >= ly) {
            int i = (int) ((my - ly - 3) / 18) + scroll;
            if (i >= 0 && i < entries().size()) {
                selected = i;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, entries().size() - (H - 48) / 18);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
