package com.starhaven.client.screen;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.Paint;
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
import com.starhaven.client.ui.UiScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * The Stage 7 machine template shared by every one-input machine and the Fuel Refinery (the Oxygen Generator is the
 * hand-made original): what goes in (its slot, or where it draws from, with the items it takes as icons) -> a picture
 * of the process -> what comes out (its slot or what it makes), then progress, power (what the grid gives against what
 * it asks), the machine's own reading, the status as a sentence and as an icon + word chip, and the inventory.
 * Subclasses only say which menu data means what.
 */
public abstract class MachineScreen<M extends AbstractContainerMenu> extends UiMenuScreen<M> {

    protected static final String K = "screen.starhaven.ui.machine.";
    private static final String VALUE_W = "9,999 / 9,999 E/t";

    protected final MachineSpecs.Spec spec;
    private boolean compactLayout;

    protected MachineScreen(M menu, Inventory inventory, Component title, MachineSpecs.Spec spec) {
        super(menu, inventory, title);
        this.spec = spec;
    }

    /** The machine's text key ("arc_furnace"). */
    protected abstract String key();

    /** The status word the machine reports ("working", "no_power", ...). */
    protected abstract String status();

    protected abstract Component statusSentence();

    /** 0..1 */
    protected abstract double progress();

    /** Power the grid makes and the power it is asked for (E/t). */
    protected abstract int gridGen();

    protected abstract int gridUse();

    /** The machine's own reading (water stored, ore in reach, the research project...), or null. */
    @Nullable
    protected abstract UiNode reading();

    protected boolean running() {
        return status().startsWith("working");   // Stage 7C: "working_<what>" (the Orbital Collector names its catch)
    }

    protected Tone tone() {
        if (running()) return Tone.GOOD;
        return switch (status()) {
            case "working", "standby", "online", "charted", "done" -> Tone.GOOD;
            case "no_power" -> Tone.BAD;
            case "idle" -> Tone.DIM;
            default -> Tone.WARN;
        };
    }

    protected String statusIcon() {
        String s = running() ? "working" : status();
        return switch (s) {
            case "working" -> "gear";
            case "standby", "online", "charted", "done" -> "check";
            case "no_power" -> "bolt";
            case "idle" -> "power";
            case "full", "output_full" -> "tank";
            case "no_sky" -> "sun";
            case "no_ice", "no_water" -> "drop";
            case "wrong_place", "not_on_mars", "not_in_orbit", "not_deep", "tidal" -> "pin";
            default -> "warning";
        };
    }

    protected Component chipWord() {
        String k = K + "chip." + (running() ? "working" : status());
        if (Language.getInstance().has(k)) return Component.translatable(k);
        return Component.translatable(K + "chip.check");
    }

    protected int machineSlots() {
        return menu.slots.size() - 36;
    }

    protected static String n(int v) {
        return String.format("%,d", v);
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        compactLayout = compact;
        UiNode title = Parts.titleBar(this.title, null, new Chip(this::chipWord, this::statusIcon, this::tone));
        UiNode process = new Frame(Frame.Style.GRID, processRow()).pad(6, 4).grow(1).min(0, 64);

        int labelW = Parts.widest(ui, Component.translatable(K + "progress"), Component.translatable(K + "power"));
        UiNode prog = Parts.gaugeRow("clock", UiColors.TEAL, Component.translatable(K + "progress"), labelW,
            new Bar(this::progress, () -> running() ? UiColors.TEAL : UiColors.TEAL_DK)
                .says(() -> Component.translatable(K + "progress_says", Math.round(progress() * 100))),
            () -> Component.translatable(K + "percent", Math.round(progress() * 100)), VALUE_W);
        UiNode power = Parts.gaugeRow("bolt", UiColors.ORANGE, Component.translatable(K + "power"), labelW,
            new Bar(() -> gridUse() <= 0 ? (gridGen() > 0 ? 1.0 : 0.0) : Math.min(1, gridGen() / (double) gridUse()),
                () -> gridUse() > 0 && gridGen() < gridUse() ? UiColors.bad() : UiColors.ORANGE)
                .says(() -> Component.translatable("screen.starhaven.grid_short", gridGen(), gridUse())),
            () -> gridGen() == 0 && gridUse() == 0 ? Component.translatable(K + "no_grid")
                : Component.translatable(K + "power_value", n(gridGen()), n(gridUse())), VALUE_W);
        power.tooltip(() -> Component.translatable(K + "power_tip", n(gridGen()), n(gridUse())));

        Flex gauges = Flex.col(3);
        if (!compact && wide()) gauges.add(Flex.row(10, prog.grow(1), power.grow(1)));
        else gauges.add(prog).add(power);
        UiNode reading = reading();
        if (reading != null) gauges.add(reading);
        gauges.add(Flex.row(4,
            new Icon(this::statusIcon, () -> tone().fill()).says(this::chipWord).align(Flex.Align.START),
            Text.of(this::statusSentence).wrap().tone(this::tone).grow(1)));

        Flex body;
        if (compact) {
            // short windows: the gauges beside the inventory (its label above it); they scroll rather than spill
            com.starhaven.client.ui.ScrollBox scroll = new com.starhaven.client.ui.ScrollBox(3);
            for (UiNode k : gauges.kids()) scroll.add(k);
            scroll.id("gauges");
            UiNode inventory = Flex.col(2, Text.of(Component.translatable(K + "inventory")).tone(Tone.DIM),
                SlotGrid.inventory(slots(machineSlots(), machineSlots() + 36)));
            body = Flex.col(4, title, process, new Seam(), Flex.row(8, scroll.grow(1), inventory.align(Flex.Align.END)).grow(1).min(0, 92));
        } else {
            UiNode inventory = Flex.row(6,
                Text.of(Component.translatable(K + "inventory")).tone(Tone.DIM).align(Flex.Align.START),
                SlotGrid.inventory(slots(machineSlots(), machineSlots() + 36)));
            body = Flex.col(5, title, process, new Seam(), gauges, new Seam(), Flex.row(0, Spacer.fill(), inventory, Spacer.fill()));
        }
        return new Frame(Frame.Style.PANEL, body);
    }

    protected boolean wide() {
        return width - 2 * UiScreen.margin(width, height) - 16 >= 500;
    }

    /** In → the picture → out. */
    private UiNode processRow() {
        UiNode in = side(true);
        UiNode out = side(false);
        UiNode picture = Flex.col(2,
            new Paint(80, 44, this::paintPicture).says(this::statusSentence).grow(1),
            Text.of(Component.translatable(K + "process." + spec.picture().name().toLowerCase(Locale.ROOT))).tone(Tone.DIM).center())
            .justify(Flex.Align.CENTER);
        Flex row = Flex.row(4);
        if (in != null) row.add(in.align(Flex.Align.CENTER)).add(arrow().grow(1).min(14, 0));
        row.add(picture.grow(3).min(60, 0));
        if (out != null) row.add(arrow().grow(1).min(14, 0)).add(out.align(Flex.Align.CENTER));
        return row;
    }

    /** One side of the process: the slot (or the source / product), its label and the items it takes or makes. */
    private UiNode side(boolean input) {
        int slot = input ? spec.inSlot() : spec.outSlot();
        List<ItemStack> list = input ? spec.takes() : spec.makes();
        boolean hasSlot = slot >= 0 && slot < machineSlots();
        String header = input ? (hasSlot ? "in" : "from") : (hasSlot ? "out" : "makes");
        Flex col = Flex.col(2).justify(Flex.Align.CENTER);
        // short windows: no "IN"/"OUT" header (the slot's arrow and its tooltip say it), so a second row of icons fits
        if (!compactLayout) col.add(Text.of(Component.translatable(K + header)).tone(Tone.DIM).center());
        if (hasSlot) {
            SlotGrid grid = SlotGrid.single(menu.slots.get(slot), input ? "down" : "up",
                Component.translatable(input ? K + "in_slot" : K + "out_slot"));
            if (input && !list.isEmpty()) grid.ghost(i -> list.get((int) ((minecraft.level.getGameTime() / 40) % list.size())).copyWithCount(1));
            col.add(grid.align(Flex.Align.CENTER));
        } else if (input) {
            if (spec.from().isEmpty()) return null;
            List<ItemStack> from = spec.from();
            col.add(new Frame(Frame.Style.DISPLAY, new ItemIcon(() -> from.get((int) ((minecraft.level.getGameTime() / 40) % from.size()))))
                .pad(4).align(Flex.Align.CENTER));
        } else if (spec.productIcon() != null) {
            String icon = spec.productIcon();
            col.add(new Paint(26, 26, (ui, g, x, y, w, h, mx, my, pt) -> bigIcon(g, icon, x, y, w, h))
                .says(() -> Component.translatable(K + "product." + key())).align(Flex.Align.CENTER));
        } else if (list.isEmpty()) {
            return null;
        }
        // the machine's own words for this side ("Ice / water", "Crystal"), when it has them
        String own = "screen.starhaven." + key() + (input ? ".in" : ".out");
        Component words = !input && !hasSlot && spec.productIcon() != null ? Component.translatable(K + "product." + key())
            : Language.getInstance().has(own) && !Language.getInstance().getOrDefault(own).isBlank() ? Component.translatable(own)
            : input && !hasSlot ? Component.translatable(K + "from." + key()) : null;
        if (words != null) col.add(Text.of(words).tone(Tone.ACCENT).center().lines(2).max(110, 9999));
        if (!list.isEmpty()) {
            FlowRow icons = new FlowRow(2);
            int shown = Math.min(list.size(), compactLayout ? 2 : 8);   // short windows: one narrow row (two icons and "+N")
            for (ItemStack s : list.subList(0, shown)) {
                Flex chip = Flex.row(1, new ItemIcon(() -> s));
                if (s.getCount() > 1) chip.add(Text.of(Component.translatable(K + "times", s.getCount())).tone(Tone.NORMAL).align(Flex.Align.CENTER));
                icons.add(chip);
            }
            if (list.size() > shown) {
                net.minecraft.network.chat.MutableComponent all = Component.empty();
                for (ItemStack s : list) all.append(s.getHoverName()).append("\n");
                Component more = compactLayout ? Component.literal("+" + (list.size() - shown)) : Component.translatable(K + "more", list.size() - shown);
                icons.add(Text.of(more).tone(Tone.ACCENT).tooltip(() -> all).align(Flex.Align.CENTER));
            }
            icons.width(Math.min(compactLayout ? 140 : 116, icons.measureW(ui)));
            col.add(Flex.row(0, Spacer.fill(), icons, Spacer.fill()));
        }
        return col.min(56, 0);
    }

    private static void bigIcon(GuiGraphics g, String icon, int x, int y, int w, int h) {
        int s = Math.max(1, Math.min(3, Math.min(w, h) / 8));
        g.fill(x + (w - 8 * s) / 2 - 3, y + (h - 8 * s) / 2 - 3, x + (w + 8 * s) / 2 + 3, y + (h + 8 * s) / 2 + 3, 0xFF0A141E);
        g.pose().pushPose();
        g.pose().translate(x + (w - 8 * s) / 2f, y + (h - 8 * s) / 2f, 0);
        g.pose().scale(s, s, 1);
        Ui.icon(g, icon, 0, 0, UiColors.CYAN);
        g.pose().popPose();
    }

    private void paintPicture(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        float t = minecraft.level == null ? 0 : minecraft.level.getGameTime() + pt;
        MachinePictures.paint(spec.picture(), g, x, y, w, h, t, running(), progress());
    }

    private Paint arrow() {
        return new Paint(24, 10, (ui, g, x, y, w, h, mx, my, pt) -> {
            int ay = y + h / 2 - 1;
            boolean on = running();
            int phase = on && !com.starhaven.client.settings.ClientSettings.reducedMotion()
                ? (int) ((minecraft.level.getGameTime() + pt) / 2) % 4 : 0;
            int len = Math.max(4, Math.min(w - 4, 48));
            x += (w - 4 - len) / 2;
            for (int i = 0; i + 3 <= len - 4; i += 4) {
                int c = (i / 4 + 4 - phase) % 4 == 0 && on ? UiColors.CYAN : UiColors.TEAL;
                g.fill(x + i, ay, x + i + 3, ay + 2, on ? c : UiColors.TEAL_DK);
            }
            for (int k = 0; k < 4; k++) g.fill(x + len - 4 + k, ay - 3 + k, x + len - 3 + k, ay + 5 - k, on ? UiColors.TEAL : UiColors.TEAL_DK);
        });
    }
}
