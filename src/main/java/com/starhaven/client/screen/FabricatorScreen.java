package com.starhaven.client.screen;

import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.discovery.Discoveries;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Fabricator (Stage 7 layout): category tabs on the left, the blueprints of the category in the middle (a lock,
 * a tick or a cross says whether you can make it), the selected blueprint on the right with every ingredient as
 * have / need. Crafting takes the materials straight from your inventory; the server checks everything again.
 */
public class FabricatorScreen extends UiScreen {

    private static final String K = "screen.starhaven.ui.fabricator.";
    private static FabricatorRecipe.Category lastCategory = FabricatorRecipe.Category.TOOLS;

    private final BlockPos pos;
    private FabricatorRecipe.Category category = lastCategory;
    @Nullable private FabricatorRecipe selected;

    public FabricatorScreen(BlockPos pos) {
        super(Component.translatable("block.starhaven.fabricator"));
        this.pos = pos;
    }

    private List<FabricatorRecipe> recipes() {
        return FabricatorRecipes.all().stream().filter(r -> r.category() == category).toList();
    }

    private boolean unlocked(FabricatorRecipe r) {
        return r.unlocked(minecraft.player.getAttachedOrCreate(ModAttachments.PLAYER).discoveries());
    }

    private boolean canMake(FabricatorRecipe r) {
        return unlocked(r) && r.affordable(minecraft.player);
    }

    private void choose(FabricatorRecipe.Category c) {
        category = c;
        lastCategory = c;
        selected = recipes().isEmpty() ? null : recipes().getFirst();
        rebuildWidgets();
    }

    private void select(FabricatorRecipe r) {
        if (r == selected) return;
        selected = r;
        rebuildWidgets();
    }

    /** For tests and screenshots: open a category with one of its blueprints selected. */
    public void show(FabricatorRecipe.Category c, @Nullable String recipeId) {
        category = c;
        lastCategory = c;
        selected = recipes().stream().filter(r -> r.id().equals(recipeId)).findFirst().orElse(recipes().isEmpty() ? null : recipes().getFirst());
        if (minecraft != null) rebuildWidgets();
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected UiNode build(Ui ui) {
        if (selected == null || selected.category() != category) selected = recipes().isEmpty() ? null : recipes().getFirst();
        int m = margin(width, height);
        int inner = width - 2 * m - 16;
        boolean narrow = inner < 400;

        // categories: icon + word (icon only when the window is narrow; the word becomes its tooltip)
        Flex cats = Flex.col(2);
        for (FabricatorRecipe.Category c : FabricatorRecipe.Category.values()) {
            UiButton b = new UiButton(c::title, () -> choose(c)).kind(UiButton.Kind.TAB).item(() -> icon(c))
                .selectedWhen(() -> category == c);
            if (narrow) b.iconOnly();
            cats.add(b.id("cat_" + c.name()));
        }

        // the blueprint list
        ListView<FabricatorRecipe> list = new ListView<>(this::recipes, 20, this::paintRecipe, r -> Component.translatable(K + "row_says",
            r.result().getDescription(), Component.translatable(!unlocked(r) ? K + "state_locked" : canMake(r) ? K + "state_ready" : K + "state_missing")))
            .selection(() -> selected, this::select);
        list.id("list");
        UiNode listPanel = new Frame(Frame.Style.DISPLAY, Flex.col(3,
            Text.of(() -> category.title()).tone(Tone.ACCENT),
            list.grow(1))).grow(narrow ? 3 : 4);

        UiNode detail = new Frame(Frame.Style.DISPLAY, detail(ui)).grow(narrow ? 4 : 5);

        UiNode title = Parts.titleBar(this.title, () -> Component.translatable(K + "count",
            recipes().stream().filter(this::unlocked).count(), recipes().size(), category.title()));
        return new Frame(Frame.Style.PANEL, Flex.col(5, title,
            Flex.row(5, cats.align(Flex.Align.START), listPanel, detail).grow(1)));
    }

    private UiNode detail(Ui ui) {
        FabricatorRecipe r = selected;
        if (r == null) return Text.of(Component.translatable(K + "empty")).wrap().tone(Tone.DIM);
        Component name = r.count() > 1 ? Component.translatable(K + "count_name", r.count(), r.result().getDescription())
            : r.result().getDescription();
        Flex col = Flex.col(4,
            Flex.row(5, new ItemIcon(() -> new ItemStack(r.result())).align(Flex.Align.CENTER),
                Text.of(name).tone(Tone.ACCENT).lines(2).grow(1).align(Flex.Align.CENTER)),
            Text.of(r.description()).wrap().lines(4));
        if (!unlocked(r)) {
            String need = r.requiresDiscovery();
            Component lock = Discoveries.byId(need).isPresent()
                ? Component.translatable("fabricator.starhaven.requires_scan", Discoveries.byId(need).get().title())
                : Component.translatable("fabricator.starhaven.requires_research", Component.translatable("research.starhaven." + need));
            col.add(Flex.row(4, Icon.of("lock", UiColors.ORANGE).says(() -> Component.translatable(K + "state_locked")).align(Flex.Align.START),
                Text.of(lock).wrap().tone(Tone.WARN).grow(1)));
            col.add(Spacer.fill());
            return col;
        }
        col.add(Text.of(Component.translatable("fabricator.starhaven.needs")).tone(Tone.DIM));
        ListView<FabricatorRecipe.Part> parts = new ListView<>(r::parts, 18, this::paintPart, p -> Component.translatable(K + "part_says",
            p.name(), Math.min(p.have(minecraft.player), 999), p.count())).scrollOnly().rows(8);
        parts.id("parts");
        col.add(parts.grow(1).min(0, 18));
        col.add(Flex.row(6,
            Flex.row(3, new Icon(() -> canMake(r) ? "check" : "cross", () -> canMake(r) ? UiColors.GO : UiColors.ORANGE).align(Flex.Align.CENTER),
                Text.of(() -> Component.translatable(canMake(r) ? K + "ready" : "fabricator.starhaven.missing_parts"))
                    .tone(() -> canMake(r) ? Tone.GOOD : Tone.WARN).grow(1)).grow(1).align(Flex.Align.CENTER),
            new UiButton(() -> Component.translatable("fabricator.starhaven.craft"), () -> {
                if (selected != null) ClientPlayNetworking.send(new ModNetwork.Fabricate(pos, selected.id()));
            }).icon("gear").enabledWhen(() -> canMake(r)).tooltip(() -> canMake(r) ? null
                : Component.translatable("fabricator.starhaven.missing_parts")).id("craft")));
        return col;
    }

    private void paintRecipe(Ui ui, GuiGraphics g, FabricatorRecipe r, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        g.renderItem(new ItemStack(r.result()), x + 1, y + 2);
        boolean open = unlocked(r), ok = open && r.affordable(minecraft.player);
        int colour = (open ? Tone.NORMAL : Tone.DIM).on(UiColors.Surface.DARK);
        ui.text(g, r.result().getDescription(), x + 20, y + 5, Math.max(0, w - 20 - 12), Ui.LINE, colour, true, com.starhaven.client.ui.Text.HAlign.START, mx, my);
        Ui.icon(g, !open ? "lock" : ok ? "check" : "cross", x + w - 9, y + 6, !open ? 0xFF92A9B8 : ok ? UiColors.GO : UiColors.ORANGE);
    }

    private void paintPart(Ui ui, GuiGraphics g, FabricatorRecipe.Part p, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        ItemStack icon = p.item() != null ? new ItemStack(p.item()) : new ItemStack(Items.WHITE_WOOL);
        g.renderItem(icon, x, y + 1);
        int have = p.have(minecraft.player);
        boolean ok = minecraft.player.getAbilities().instabuild || have >= p.count();
        Component count = Component.translatable(K + "have_need", Math.min(have, 999), p.count());
        int cw = ui.font.width(Component.translatable(K + "have_need", 999, 999)) + 2;
        ui.text(g, p.name(), x + 19, y + 4, Math.max(0, w - 19 - cw - 12), Ui.LINE, Tone.NORMAL.on(UiColors.Surface.DARK), true,
            com.starhaven.client.ui.Text.HAlign.START, mx, my);
        ui.text(g, count, x + w - 10 - cw, y + 4, cw, Ui.LINE, (ok ? Tone.GOOD : Tone.BAD).on(UiColors.Surface.DARK), true,
            com.starhaven.client.ui.Text.HAlign.END, mx, my);
        Ui.icon(g, ok ? "check" : "cross", x + w - 8, y + 5, ok ? UiColors.GO : UiColors.ORANGE);
    }

    private static ItemStack icon(FabricatorRecipe.Category c) {
        return new ItemStack(switch (c) {
            case TOOLS -> ModItems.SCANNER;
            case EQUIPMENT -> ModItems.SPACESUIT_HELMET;
            case ELECTRONICS -> ModItems.SOLAR_PANEL;
            case HABITAT -> ModItems.STRUCTURAL_PANEL;
            case SURVIVAL -> ModItems.OXYGEN_CANDLE;
            case SPACECRAFT -> ModItems.SKYLARK_KIT;
            case VEHICLES -> ModItems.PATHFINDER_ROVER_KIT;
        });
    }
}
