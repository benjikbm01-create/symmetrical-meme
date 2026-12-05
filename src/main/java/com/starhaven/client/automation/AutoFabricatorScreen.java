package com.starhaven.client.automation;

import com.starhaven.automation.AutoFabricatorBlockEntity;
import com.starhaven.automation.AutoMenu;
import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.registry.ModAttachments;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Auto-Fabricator, two tabs: <b>Machine</b> — the blueprint it makes (result, every ingredient with have/need from its
 * buffer and the inventories touching it), progress, the 18 input and 9 output slots, power, status, inventory;
 * <b>Blueprints</b> — a searchable list of the blueprints <i>you</i> have unlocked (the server checks again) and
 * "Make this".
 */
public class AutoFabricatorScreen extends AutoScreen {

    private boolean picking;
    private String query = "";
    @Nullable private FabricatorRecipe highlighted;

    public AutoFabricatorScreen(AutoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "auto_fabricator", AutoFabricatorBlockEntity.STATUSES);
    }

    @Nullable
    private FabricatorRecipe chosen() {
        int i = menu.more(0) - 1;
        List<FabricatorRecipe> all = FabricatorRecipes.all();
        return i >= 0 && i < all.size() ? all.get(i) : null;
    }

    private boolean unlocked(FabricatorRecipe r) {
        return r.unlocked(minecraft.player.getAttachedOrCreate(ModAttachments.PLAYER).discoveries());
    }

    private List<FabricatorRecipe> choices() {
        String q = query.toLowerCase(Locale.ROOT).trim();
        return FabricatorRecipes.all().stream().filter(this::unlocked)
            .filter(r -> q.isEmpty() || r.result().getDescription().getString().toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private int lastChosen = -2;

    @Override
    protected void containerTick() {
        super.containerTick();
        // the machine tab shows the chosen blueprint's parts: rebuild when the server says it changed
        if (menu.more(0) != lastChosen) {
            lastChosen = menu.more(0);
            rebuildWidgets();
        }
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode tabs = Flex.row(2,
            new UiButton(() -> Component.translatable(K + "fab.tab_machine"), () -> { picking = false; rebuildWidgets(); })
                .kind(UiButton.Kind.TAB).icon("gear").selectedWhen(() -> !picking).id("tab_machine"),
            new UiButton(() -> Component.translatable(K + "fab.tab_blueprints"), () -> { picking = true; rebuildWidgets(); })
                .kind(UiButton.Kind.TAB).icon("star").selectedWhen(() -> picking).id("tab_blueprints"));
        UiNode title = title(onOff("start", "stop"));
        UiNode page = picking ? blueprints(ui) : machine(ui, compact);
        return new Frame(Frame.Style.PANEL, Flex.col(compact ? 3 : 4, title, tabs, page.grow(1)));
    }

    // ------------------------------------------------------------------ machine tab

    private UiNode machine(Ui ui, boolean compact) {
        FabricatorRecipe r = chosen();
        UiNode card;
        if (r == null) {
            card = Text.of(Component.translatable(K + "fab.none")).wrap().tone(Tone.DIM);
        } else {
            Component name = r.count() > 1 ? Component.translatable(K + "fab.count_name", r.count(), r.result().getDescription())
                : r.result().getDescription();
            ListView<FabricatorRecipe.Part> parts = new ListView<>(r::parts, 18, this::paintPart, p -> Component.translatable(K + "fab.part_says",
                p.name(), have(r, p), p.count())).scrollOnly().rows(4);
            parts.id("parts");
            card = Flex.col(3,
                Flex.row(5, new ItemIcon(() -> new ItemStack(r.result())).align(Flex.Align.CENTER),
                    Text.of(name).tone(Tone.ACCENT).lines(2).grow(1).align(Flex.Align.CENTER)),
                parts.grow(1).min(0, 18));
        }
        // the run's progress sits on the panel, full width, beside the power row (it never fits a narrow card)
        int lw = Math.max(labelW(ui, "fab.progress"), labelW(ui, "power"));
        UiNode progressRow = Parts.gaugeRow("clock", UiColors.TEAL, Component.translatable(K + "fab.progress"), lw,
            new Bar(() -> total() <= 0 ? 0 : progress() / (double) total(), () -> UiColors.TEAL)
                .says(() -> Component.translatable(K + "ticks", progress(), total())),
            () -> Component.translatable(K + "fab.made", n(menu.more(1))), "999,999");
        UiNode cardFrame = new Frame(Frame.Style.DISPLAY, card).pad(5, 4).grow(1);
        UiNode slots = Flex.col(2,
            Text.of(Component.translatable(K + "fab.ingredients")).tone(Tone.DIM),
            new SlotGrid(machineSlots(0, AutoFabricatorBlockEntity.INPUTS), 9, 0),
            Text.of(Component.translatable(K + "output")).tone(Tone.DIM),
            new SlotGrid(machineSlots(AutoFabricatorBlockEntity.INPUTS, AutoFabricatorBlockEntity.INPUTS + AutoFabricatorBlockEntity.OUTPUTS), 9, 0));
        UiNode power = powerRow(lw);
        if (compact) {
            return Flex.col(3, Flex.row(6, cardFrame, slots.align(Flex.Align.START)).grow(1),
                Flex.row(8, Flex.col(2, progressRow, power, statusLine()).grow(1), inventory()));
        }
        return Flex.col(4, Flex.row(6, cardFrame, slots.align(Flex.Align.START)).grow(1), progressRow, power, statusLine(), new Seam(),
            inventory());
    }

    private int have(FabricatorRecipe r, FabricatorRecipe.Part p) {
        int k = r.parts().indexOf(p);
        return k >= 0 && k < AutoFabricatorBlockEntity.MAX_PARTS ? menu.more(2 + k) : 0;
    }

    private void paintPart(Ui ui, GuiGraphics g, FabricatorRecipe.Part p, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        FabricatorRecipe r = chosen();
        if (r == null) return;
        ItemStack icon = p.item() != null ? new ItemStack(p.item()) : new ItemStack(Items.WHITE_WOOL);
        g.renderItem(icon, x, y + 1);
        int have = have(r, p);
        boolean ok = have >= p.count();
        Component count = Component.translatable(K + "fab.have_need", Math.min(have, 9999), p.count());
        int cw = ui.font.width(Component.translatable(K + "fab.have_need", 9999, 999)) + 2;
        ui.text(g, p.name(), x + 19, y + 4, Math.max(0, w - 19 - cw - 12), Ui.LINE, Tone.NORMAL.on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
        ui.text(g, count, x + w - 10 - cw, y + 4, cw, Ui.LINE, (ok ? Tone.GOOD : Tone.BAD).on(UiColors.Surface.DARK), true, Text.HAlign.END, mx, my);
        Ui.icon(g, ok ? "check" : "cross", x + w - 8, y + 5, ok ? UiColors.GO : UiColors.ORANGE);
    }

    // ------------------------------------------------------------------ blueprints tab

    private UiNode blueprints(Ui ui) {
        if (highlighted == null) highlighted = chosen();
        SearchField search = new SearchField(Component.translatable(K + "fab.search"), v -> query = v);
        search.set(query);
        search.id("search");
        ListView<FabricatorRecipe> list = new ListView<>(this::choices, 20, this::paintRecipe, r -> r.result().getDescription())
            .selection(() -> highlighted, r -> highlighted = r).onActivate(this::make);
        list.id("list");
        UiNode left = new Frame(Frame.Style.DISPLAY, Flex.col(3, search, list.grow(1))).pad(4, 3).grow(1);
        UiNode detail = new Frame(Frame.Style.DISPLAY, Flex.col(4,
            Text.of(() -> highlighted == null ? Component.translatable(K + "fab.pick") : highlighted.result().getDescription()).tone(Tone.ACCENT).lines(2),
            Text.of(() -> highlighted == null ? Component.translatable(K + "fab.pick_hint") : highlighted.description()).wrap().lines(5),
            Text.of(() -> highlighted == null ? Component.empty() : Component.translatable(K + "fab.needs", needs(highlighted))).wrap().lines(4)
                .grow(1),
            Text.of(Component.translatable(K + "fab.only_unlocked")).wrap().tone(Tone.DIM),
            Flex.row(4,
                new UiButton(() -> Component.translatable(K + "fab.make"), () -> make(highlighted)).icon("check")
                    .enabledWhen(() -> highlighted != null).id("make"),
                new UiButton(() -> Component.translatable(K + "fab.clear"), () -> { button(1); highlighted = null; })
                    .kind(UiButton.Kind.LIGHT).icon("cross").id("clear")))).pad(5, 4).grow(1);
        return Flex.row(6, left, detail);
    }

    /** "2 × Copper Ingot, 2 × Redstone Dust": what one run takes. */
    private static Component needs(FabricatorRecipe r) {
        net.minecraft.network.chat.MutableComponent all = Component.empty();
        for (int i = 0; i < r.parts().size(); i++) {
            FabricatorRecipe.Part p = r.parts().get(i);
            if (i > 0) all.append(", ");
            all.append(Component.translatable(K + "fab.count_name", p.count(), p.name()));
        }
        return all;
    }

    private void make(@Nullable FabricatorRecipe r) {
        if (r == null) return;
        int i = FabricatorRecipes.all().indexOf(r);
        if (i < 0) return;
        button(1000 + i);
        picking = false;
        rebuildWidgets();
    }

    private void paintRecipe(Ui ui, GuiGraphics g, FabricatorRecipe r, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        g.renderItem(new ItemStack(r.result()), x + 1, y + 2);
        boolean current = r == chosen();
        ui.text(g, r.result().getDescription(), x + 20, y + 5, Math.max(0, w - 20 - 12), Ui.LINE,
            (current ? Tone.ACCENT : Tone.NORMAL).on(UiColors.Surface.DARK), true, Text.HAlign.START, mx, my);
        if (current) Ui.icon(g, "check", x + w - 9, y + 6, UiColors.GO);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (getFocused() instanceof SearchField f && f.keyPressed(key, scan, modifiers)) return true;
        return super.keyPressed(key, scan, modifiers);
    }
}
