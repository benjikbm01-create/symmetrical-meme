package com.starhaven.client.wildlife;

import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.wildlife.DiscoveryLog;
import com.starhaven.wildlife.DiscoveryLog.Category;
import com.starhaven.wildlife.DiscoveryLog.Entry;
import com.starhaven.wildlife.DiscoveryLog.State;
import com.starhaven.wildlife.WildItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Stage 7F: the PDA's Discovery Log (Stage 7 framework): six categories (7I added Ruins) on the left (with how much of each you have
 * found), the entries in the middle, the chosen entry on the right. "Show missing" is the completionist view: it adds a
 * "???" line for each thing not found yet, with its world — never anything of a place you have not learned of.
 * Reads only the player's synced discovery list (see {@link DiscoveryLog}); Esc returns to the PDA.
 */
public class DiscoveryLogScreen extends UiScreen {

    private static final String K = "log.starhaven.";
    private static Category lastCategory = Category.CREATURES;
    private static boolean lastAll;

    @Nullable private final Screen parent;
    private Category category = lastCategory;
    private boolean all = lastAll;
    @Nullable private Entry selected;
    private List<Entry> entries = List.of();

    public DiscoveryLogScreen(@Nullable Screen parent) {
        super(Component.translatable(K + "title"));
        this.parent = parent;
    }

    /** For tests and screenshots: show a category, the completionist view or not, and an entry. */
    public void show(Category c, boolean showAll, @Nullable String id) {
        category = c;
        all = showAll;
        refresh();
        selected = entries.stream().filter(e -> e.id().equals(id)).findFirst().orElse(entries.isEmpty() ? null : entries.getFirst());
        if (minecraft != null) rebuildWidgets();
    }

    private void refresh() {
        entries = minecraft == null || minecraft.player == null ? List.of() : DiscoveryLog.entries(minecraft.player, category, all);
        if (selected != null) selected = entries.stream().filter(e -> e.id().equals(selected.id())).findFirst().orElse(null);
    }

    private void choose(Category c) {
        category = c;
        lastCategory = c;
        selected = null;
        rebuildWidgets();
    }

    private void toggleAll() {
        all = !all;
        lastAll = all;
        rebuildWidgets();
    }

    private void select(Entry e) {
        if (e == selected) return;
        selected = e;
        rebuildWidgets();
    }

    private static ItemStack icon(Category c) {
        return new ItemStack(switch (c) {
            case CREATURES -> com.starhaven.registry.ModItems.OCEAN_SAMPLES;
            case PLANTS -> WildItems.GLOWWOOD_SAPLING;
            case GEOLOGY -> com.starhaven.registry.ModItems.ANORTHOSITE;
            case WORLDS -> Items.COMPASS;
            case SCIENCE -> com.starhaven.registry.ModItems.SCANNER;
            case RUINS -> com.starhaven.ancient.AncientItems.ANCIENT_GLYPH_STONE;   // Stage 7I
        });
    }

    /** Known / total per category, counted once per rebuild (not every frame). */
    private final java.util.EnumMap<Category, int[]> progress = new java.util.EnumMap<>(Category.class);

    private Component tabLabel(Category c) {
        int[] p = progress.computeIfAbsent(c, k -> DiscoveryLog.progress(minecraft.player, k));
        return Component.translatable(K + "tab." + c.name().toLowerCase()).copy().append("  ")
            .append(Component.translatable(K + "progress", p[0], p[1]));
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected UiNode build(Ui ui) {
        progress.clear();
        refresh();
        if (selected == null && !entries.isEmpty()) selected = entries.getFirst();
        int m = margin(width, height);
        boolean narrow = width - 2 * m - 16 < 420;

        Flex cats = Flex.col(2);
        for (Category c : Category.values()) {
            UiButton b = new UiButton(() -> tabLabel(c), () -> choose(c)).kind(UiButton.Kind.TAB).item(() -> icon(c))
                .selectedWhen(() -> category == c);
            if (narrow) b.iconOnly();
            cats.add(b.id("cat_" + c.name()));
        }

        ListView<Entry> list = new ListView<>(() -> entries, 20, this::paintEntry,
            e -> Component.empty().append(e.title()).append(" - ").append(Component.translatable(K + "state." + e.state().name().toLowerCase())))
            .selection(() -> selected, this::select);
        list.id("entries");
        UiNode listPanel = new Frame(Frame.Style.DISPLAY, Flex.col(3,
            Text.of(() -> tabLabel(category)).tone(Tone.ACCENT),
            entries.isEmpty() ? Text.of(Component.translatable(K + "empty")).wrap().tone(Tone.DIM) : list.grow(1))).grow(narrow ? 3 : 4);

        UiNode detail = new Frame(Frame.Style.DISPLAY, detail()).grow(narrow ? 4 : 5);

        UiButton toggle = new UiButton(() -> Component.translatable(all ? K + "hide_all" : K + "show_all"), this::toggleAll)
            .kind(UiButton.Kind.LIGHT).icon("info").tooltip(() -> Component.translatable(K + "all_tip"));
        toggle.id("toggle_all");
        UiNode title = Parts.titleBar(this.title, () -> Component.translatable(K + "subtitle"), toggle);
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, Flex.row(5, cats.align(Flex.Align.START), listPanel, detail).grow(1)));
    }

    private UiNode detail() {
        Entry e = selected;
        if (e == null) return Text.of(Component.translatable(K + "empty")).wrap().tone(Tone.DIM);
        UiNode head = Flex.row(5, new ItemIcon(e::icon).align(Flex.Align.CENTER),
            Text.of(e.title()).tone(Tone.ACCENT).lines(2).grow(1).align(Flex.Align.CENTER),
            new Chip(() -> Component.translatable(K + "state." + e.state().name().toLowerCase()),
                () -> e.state() == State.KNOWN ? "check" : e.state() == State.SEEN ? "info" : "cross",
                () -> e.state() == State.KNOWN ? Tone.GOOD : e.state() == State.SEEN ? Tone.WARN : Tone.DIM).align(Flex.Align.CENTER));
        ScrollBox body = new ScrollBox(3);
        if (!e.world().isEmpty() && e.category() != Category.WORLDS) {
            body.add(Text.of(Component.translatable(K + "world", Component.translatable("planet.starhaven." + e.world()))).tone(Tone.DIM));
        }
        for (String para : e.text().getString().split("\n")) {
            if (para.isBlank()) continue;
            body.add(Text.of(Component.literal(para)).wrap().tone(e.state() == State.UNKNOWN ? Tone.DIM : Tone.NORMAL));
        }
        body.id("detail_text");
        return Flex.col(4, head, new Seam(), body.grow(1));
    }

    private void paintEntry(Ui ui, GuiGraphics g, Entry e, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        if (e.icon().isEmpty()) Ui.icon(g, "lock", x + 5, y + 6, 0xFF5E7383);   // not met yet: a quiet padlock
        else g.renderItem(e.icon(), x + 1, y + 2);
        // dim for what you have not met, but full strength on the lighter selected/hovered row (contrast)
        int colour = (e.state() == State.UNKNOWN && !sel && !hov ? Tone.DIM : Tone.NORMAL).on(UiColors.Surface.DARK);
        ui.text(g, e.title(), x + 20, y + 5, Math.max(0, w - 20 - 12), Ui.LINE, colour, true, Text.HAlign.START, mx, my);
        Ui.icon(g, e.state() == State.KNOWN ? "check" : e.state() == State.SEEN ? "info" : "dot", x + w - 9, y + 6,
            e.state() == State.KNOWN ? UiColors.GO : e.state() == State.SEEN ? UiColors.ORANGE : 0xFF92A9B8);
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
