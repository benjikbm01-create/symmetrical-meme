package com.starhaven.client.wildlife;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import com.starhaven.wildlife.GalleyBlockEntity;
import com.starhaven.wildlife.GalleyMenu;
import com.starhaven.wildlife.GalleyRecipes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Stage 7F: the Galley's screen (Stage 7 framework): ingredients (2×2) and the bowl → the cooking bar → the dish, the
 * inventory under them; on the right the recipe list (a tick when you carry everything for it) and the chosen recipe's
 * ingredients in words. The server cooks; this screen only shows the menu data.
 */
public class GalleyScreen extends UiMenuScreen<GalleyMenu> {

    private static final String K = "screen.starhaven.galley.";
    @Nullable private GalleyRecipes.Recipe selected;

    public GalleyScreen(GalleyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    // ------------------------------------------------------------------ menu data

    @Nullable
    private GalleyRecipes.Recipe cooking() {
        int i = menu.data(2) - 1;
        List<GalleyRecipes.Recipe> all = GalleyRecipes.all();
        return i >= 0 && i < all.size() ? all.get(i) : null;
    }

    private boolean blocked() {
        return menu.data(3) == 1;
    }

    private double progress() {
        int total = menu.data(1);
        return total <= 0 ? 0 : Math.min(1, menu.data(0) / (double) total);
    }

    private String state() {
        GalleyRecipes.Recipe r = cooking();
        if (r == null) return "idle";
        return blocked() ? "full" : "cooking";
    }

    private Tone stateTone() {
        return switch (state()) {
            case "cooking" -> Tone.GOOD;
            case "full" -> Tone.WARN;
            default -> Tone.DIM;
        };
    }

    private Component status() {
        GalleyRecipes.Recipe r = cooking();
        return switch (state()) {
            case "cooking" -> Component.translatable(K + "status.cooking", r.resultStack().getHoverName(), (int) Math.round(progress() * 100));
            case "full" -> Component.translatable(K + "status.full", r.resultStack().getHoverName());
            default -> Component.translatable(K + "status.idle");
        };
    }

    /** Whether the player carries (or has in the galley) every part of the recipe. */
    private boolean have(GalleyRecipes.Recipe r) {
        if (minecraft == null || minecraft.player == null) return false;
        if (minecraft.player.getAbilities().instabuild) return true;
        List<ItemStack> pool = new java.util.ArrayList<>();
        for (ItemStack s : minecraft.player.getInventory().items) pool.add(s.copy());
        for (int i = 0; i < GalleyBlockEntity.SLOT_OUT; i++) pool.add(menu.slots.get(i).getItem().copy());
        for (GalleyRecipes.Part p : r.parts()) {
            int need = p.count();
            for (ItemStack s : pool) {
                if (need <= 0) break;
                for (Item item : p.items()) {
                    if (s.is(item)) {
                        int take = Math.min(need, s.getCount());
                        s.shrink(take);
                        need -= take;
                        break;
                    }
                }
            }
            if (need > 0) return false;
        }
        if (r.bowl()) {
            for (ItemStack s : pool) if (s.is(Items.BOWL) && !s.isEmpty()) return true;
            return false;
        }
        return true;
    }

    private void select(GalleyRecipes.Recipe r) {
        if (r == selected) return;
        selected = r;
        rebuildWidgets();
    }

    /** For tests and screenshots: show a recipe. */
    public void show(String id) {
        selected = GalleyRecipes.byId(id);
        if (minecraft != null) rebuildWidgets();
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected UiNode build(Ui ui) {
        if (selected == null) selected = GalleyRecipes.all().get(3);      // the first meal (after the three searing recipes)
        UiNode title = Parts.titleBar(this.title, null,
            new Chip(() -> Component.translatable(K + "chip." + state()), () -> switch (state()) {
                case "cooking" -> "clock";
                case "full" -> "warning";
                default -> "check";
            }, this::stateTone));

        UiNode ingredients = Flex.col(2,
            Text.of(Component.translatable(K + "ingredients")).tone(Tone.DIM).center(),
            new SlotGrid(slots(0, GalleyBlockEntity.INPUTS), 2, 0).align(Flex.Align.CENTER));
        UiNode bowl = Flex.col(2,
            Text.of(Component.translatable(K + "bowl")).tone(Tone.DIM).center(),
            SlotGrid.single(menu.slots.get(GalleyBlockEntity.SLOT_BOWL), "drop", Component.translatable(K + "bowl_slot")).align(Flex.Align.CENTER));
        UiNode bar = Flex.col(3,
            Spacer.fill(),
            new Bar(this::progress, () -> blocked() ? UiColors.ORANGE : UiColors.ORANGE).smooth()
                .says(() -> Component.translatable(K + "progress")).min(24, 8),
            Spacer.fill()).grow(1).min(24, 0);
        UiNode dish = Flex.col(2,
            Text.of(Component.translatable(K + "dish")).tone(Tone.DIM).center(),
            SlotGrid.single(menu.slots.get(GalleyBlockEntity.SLOT_OUT), "check", Component.translatable(K + "dish_slot")).align(Flex.Align.CENTER));
        UiNode process = new Frame(Frame.Style.GRID, Flex.col(4,
            Flex.row(6, ingredients.align(Flex.Align.CENTER), bowl.align(Flex.Align.CENTER), bar, dish.align(Flex.Align.CENTER)),
            Text.of(this::status).wrap().lines(2).tone(this::stateTone))).pad(6, 4);

        UiNode inventory = Flex.col(2,
            Text.of(Component.translatable(K + "inventory")).tone(Tone.DIM),
            SlotGrid.inventory(slots(GalleyBlockEntity.SIZE, GalleyBlockEntity.SIZE + 36)));

        ListView<GalleyRecipes.Recipe> list = new ListView<>(GalleyRecipes::all, 20, this::paintRecipe,
            r -> Component.translatable(K + (have(r) ? "have" : "missing")).copy().append(": ").append(r.resultStack().getHoverName()))
            .selection(() -> selected, this::select);
        list.id("recipes");
        UiNode recipes = new Frame(Frame.Style.DISPLAY, Flex.col(3,
            Text.of(Component.translatable(K + "recipes")).tone(Tone.ACCENT),
            list.grow(1).min(0, 40),
            new Seam(),
            card())).grow(1).min(110, 0);

        UiNode left = Flex.col(5, process, new Seam(), Flex.row(0, Spacer.fill(), inventory, Spacer.fill()));
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, Flex.row(6, left, recipes).grow(1)));
    }

    /** The chosen recipe: its dish and its ingredients in words. */
    private UiNode card() {
        GalleyRecipes.Recipe r = selected;
        if (r == null) return Spacer.fill();
        MutableComponent parts = Component.empty();
        for (int i = 0; i < r.parts().size(); i++) {
            GalleyRecipes.Part p = r.parts().get(i);
            if (i > 0) parts.append(" + ");
            if (p.count() > 1) parts.append(p.count() + "× ");
            List<Item> items = p.items();
            for (int k = 0; k < items.size(); k++) {
                if (k > 0) parts.append(Component.translatable(K + "or"));
                parts.append(items.get(k).getDescription());
            }
        }
        if (r.bowl()) parts.append(" + ").append(Items.BOWL.getDescription());
        Component makes = Component.translatable(K + "makes", r.count() > 1 ? r.count() + "× " + r.resultStack().getHoverName().getString()
            : r.resultStack().getHoverName().getString());
        return Flex.col(3,
            Flex.row(5, new ItemIcon(r::resultStack).align(Flex.Align.CENTER),
                Text.of(makes).tone(Tone.ACCENT).lines(2).grow(1).align(Flex.Align.CENTER)),
            Text.of(parts).wrap().lines(4),
            Flex.row(3, new Icon(() -> have(r) ? "check" : "cross", () -> have(r) ? UiColors.GO : UiColors.ORANGE).align(Flex.Align.CENTER),
                Text.of(() -> Component.translatable(K + (have(r) ? "have" : "missing"))).tone(() -> have(r) ? Tone.GOOD : Tone.WARN).grow(1)));
    }

    private void paintRecipe(Ui ui, GuiGraphics g, GalleyRecipes.Recipe r, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        g.renderItem(r.resultStack(), x + 1, y + 2);
        boolean ok = have(r);
        ui.text(g, r.resultStack().getHoverName(), x + 20, y + 5, Math.max(0, w - 20 - 12), Ui.LINE, Tone.NORMAL.on(UiColors.Surface.DARK), true,
            Text.HAlign.START, mx, my);
        Ui.icon(g, ok ? "check" : "cross", x + w - 9, y + 6, ok ? UiColors.GO : UiColors.ORANGE);
    }
}
