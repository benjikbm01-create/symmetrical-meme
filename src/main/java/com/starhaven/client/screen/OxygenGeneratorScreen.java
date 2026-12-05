package com.starhaven.client.screen;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Dial;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import com.starhaven.config.StarhavenConfig;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity.Status;
import com.starhaven.machine.OxygenGeneratorMenu;
import com.starhaven.survival.Oxygen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Oxygen Generator (Stage 7 machine template): water in → a picture of the electrolysis cell → oxygen out (a dial),
 * then the gauges (power, buffer, water, storage), the status in a sentence, and the inventory. Every number the old
 * screen showed is still here; the on/off switch sends the same menu button.
 */
public class OxygenGeneratorScreen extends UiMenuScreen<OxygenGeneratorMenu> {

    private static final String K = "screen.starhaven.ui.oxygen.";
    /** Every gauge row reserves the same value width, so the bars line up. */
    private static final String VALUE_W = "99,999 / 99,999";

    public OxygenGeneratorScreen(OxygenGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    // ------------------------------------------------------------------ the machine's numbers (menu data)

    private Status status() {
        return Status.values()[Mth.clamp(menu.data(0), 0, Status.values().length - 1)];
    }

    private boolean intake() {
        return menu.data(10) == 1;
    }

    private boolean enabled() {
        return menu.data(11) == 1;
    }

    private Tone statusTone() {
        return switch (status()) {
            case RUNNING -> Tone.GOOD;
            case NO_POWER -> Tone.BAD;
            case DISABLED -> Tone.DIM;
            default -> Tone.WARN;
        };
    }

    private String statusIcon() {
        return switch (status()) {
            case RUNNING -> "check";
            case NO_POWER -> "bolt";
            case NO_WATER -> "drop";
            case FULL -> "tank";
            case DISABLED -> "power";
        };
    }

    private static String n(int v) {
        return String.format("%,d", v);
    }

    /** How much of the power it asks for the machine gets: full while it is not starved; the grid's share when it is. */
    private double powerFill() {
        if (status() != Status.NO_POWER) return enabled() ? 1 : 0;
        int gen = menu.data(12), use = menu.data(13);
        return gen <= 0 ? 0 : Math.min(0.95, gen / (double) Math.max(1, use + menu.data(14)));
    }

    // ------------------------------------------------------------------ layout

    /** Air-intake mode decides which picture and gauge the screen shows; it is known once the menu data arrives. */
    private boolean builtIntake;

    @Override
    protected void containerTick() {
        super.containerTick();
        if (intake() != builtIntake) rebuildWidgets();
    }

    @Override
    protected UiNode build(Ui ui) {
        builtIntake = intake();
        boolean compact = height < 300;
        UiNode title = Parts.titleBar(this.title, null,
            new Chip(() -> Component.translatable(K + "chip." + status().name().toLowerCase()), this::statusIcon, this::statusTone),
            new UiButton(() -> Component.translatable(enabled() ? K + "turn_off" : K + "turn_on"),
                () -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, OxygenGeneratorMenu.BUTTON_TOGGLE))
                .kind(UiButton.Kind.LIGHT).icon("power").id("toggle"));

        UiNode process = new Frame(Frame.Style.GRID, processRow()).pad(6, 4).grow(1).min(0, 58);

        int labelW = Parts.widest(ui, Component.translatable(K + "power"), Component.translatable(K + "buffer"),
            Component.translatable(K + "water"), Component.translatable(K + "storage"));
        UiNode power = Parts.gaugeRow("bolt", UiColors.ORANGE, Component.translatable(K + "power"), labelW,
            new Bar(this::powerFill, () -> UiColors.ORANGE).says(() -> Component.translatable("screen.starhaven.oxygen.power",
                menu.data(14), menu.data(12), menu.data(13))),
            () -> Component.translatable(K + "power_value", menu.data(14)), VALUE_W);
        power.tooltip(() -> Component.translatable("screen.starhaven.oxygen.power", menu.data(14), menu.data(12), menu.data(13)));
        UiNode buffer = Parts.gaugeRow("o2", UiColors.TEAL, Component.translatable(K + "buffer"), labelW,
            new Bar(() -> menu.data(3) / (double) Math.max(1, menu.data(4)), () -> UiColors.TEAL)
                .says(() -> Component.translatable(K + "buffer_says", n(menu.data(3)), n(menu.data(4)), menu.data(5))),
            () -> Component.translatable(K + "amount", n(menu.data(3)), n(menu.data(4))), VALUE_W);
        UiNode water = intake()
            ? Parts.gaugeRow("air", UiColors.CYAN, Component.translatable(K + "water"), labelW,
                new Bar(() -> 1.0, () -> UiColors.CYAN).smooth().says(() -> Component.translatable("screen.starhaven.oxygen.intake")),
                () -> Component.translatable(K + "no_water_needed"), VALUE_W)
            : Parts.gaugeRow("drop", UiColors.WATER, Component.translatable(K + "water"), labelW,
                new Bar(() -> menu.data(1) / (double) Math.max(1, menu.data(2)), () -> UiColors.WATER)
                    .says(() -> Component.translatable("screen.starhaven.oxygen.water", menu.data(1), menu.data(2))),
                () -> Component.translatable(K + "amount", menu.data(1), menu.data(2)), VALUE_W);
        UiNode storage = Parts.gaugeRow("tank", UiColors.CYAN, Component.translatable(K + "storage"), labelW,
            new Bar(() -> netCap() > 0 ? menu.wide(6) / (double) netCap() : 0, () -> UiColors.CYAN)
                .says(() -> netCap() > 0 ? Component.translatable("screen.starhaven.oxygen.network", n(menu.wide(6)), n(netCap()))
                    : Component.translatable("screen.starhaven.oxygen.no_network")),
            () -> netCap() > 0 ? Component.translatable(K + "amount", n(menu.wide(6)), n(netCap())) : Component.translatable(K + "none"),
            VALUE_W);
        UiNode statusLine = Flex.row(4,
            Text.of(() -> Component.translatable("status.starhaven.oxygen." + status().name().toLowerCase())).wrap().tone(this::statusTone).grow(1));

        Flex gauges = !compact && wide() ? Flex.col(3, Flex.row(10, power.grow(1), buffer.grow(1)), Flex.row(10, water.grow(1), storage.grow(1)), statusLine)
            : Flex.col(3, power, buffer, water, storage, statusLine);
        UiNode inventory = Flex.row(6,
            Text.of(Component.translatable(K + "inventory")).tone(Tone.DIM).align(Flex.Align.START),
            SlotGrid.inventory(slots(2, 38)));

        Flex body;
        if (compact) {
            // short windows: gauges beside the inventory, the picture gets the rest
            body = Flex.col(4, title, process, new Seam(),
                Flex.row(8, gauges.grow(1), inventory.align(Flex.Align.END)));
        } else {
            body = Flex.col(5, title, process, new Seam(), gauges, new Seam(),
                Flex.row(0, Spacer.fill(), inventory, Spacer.fill()));
        }
        return new Frame(Frame.Style.PANEL, body);
    }

    /** Wide enough for two gauges per row. */
    private boolean wide() {
        return width - 2 * margin() - 16 >= 500;
    }

    private int margin() {
        return com.starhaven.client.ui.UiScreen.margin(width, height);
    }

    private int netCap() {
        return Math.max(menu.wide(8) > menu.data(4) ? menu.wide(8) : 0, 0);
    }

    /** Water (or air) in → the cell → O₂ out, and the tank being filled. */
    private UiNode processRow() {
        UiNode input = Flex.col(2,
            Text.of(Component.translatable(intake() ? K + "air_in" : K + "water_in")).tone(Tone.DIM).center(),
            SlotGrid.single(menu.slots.get(OxygenGeneratorBlockEntity.SLOT_WATER), "drop", Component.translatable(K + "water_slot"))
                .align(Flex.Align.CENTER),
            Text.of(() -> intake() ? Component.translatable(K + "no_water_needed")
                : Component.translatable(K + "water_left", menu.data(1), menu.data(2))).tone(Tone.ACCENT).center());
        UiNode cell = Flex.col(2,
            new Paint(56, 34, this::paintCell).says(() -> Component.translatable("status.starhaven.oxygen." + status().name().toLowerCase())).grow(1).max(9999, 96),
            Text.of(Component.translatable(intake() ? K + "compressor" : K + "electrolysis")).tone(Tone.DIM).center()).justify(Flex.Align.CENTER);
        UiNode output = Flex.col(2,
            Text.of(() -> Component.translatable(K + "rate", menu.data(5))).tone(Tone.ACCENT).center(),
            new Dial(() -> menu.data(5) / (double) Math.max(1, StarhavenConfig.GENERATOR_RATE.get()))
                .says(() -> Component.translatable(K + "dial_says", menu.data(5))).grow(1).min(24, 24).max(9999, 82),
            Text.of(Component.translatable(K + "o2_out")).tone(Tone.DIM).center()).justify(Flex.Align.CENTER);
        UiNode tank = Flex.col(2,
            Text.of(Component.translatable(K + "tank_slot")).tone(Tone.DIM).center(),
            SlotGrid.single(menu.slots.get(OxygenGeneratorBlockEntity.SLOT_TANK), "tank", Component.translatable(K + "tank_slot_says"))
                .align(Flex.Align.CENTER),
            Text.of(() -> Oxygen.capacity(menu.tank()) > 0
                ? Component.translatable(K + "amount", Oxygen.stored(menu.tank()), Oxygen.capacity(menu.tank()))
                : Component.translatable(K + "tank_hint")).tone(Tone.ACCENT).center());
        return Flex.row(4,
            input.align(Flex.Align.CENTER),
            arrow().grow(1).min(14, 0),
            cell.grow(2).min(40, 0),
            arrow().grow(1).min(14, 0),
            output.grow(1).min(40, 0),
            new Spacer(4),
            tank.align(Flex.Align.CENTER));
    }

    private Paint arrow() {
        return new Paint(24, 10, (ui, g, x, y, w, h, mx, my, pt) -> {
            int ay = y + h / 2 - 1;
            boolean running = status() == Status.RUNNING;
            int phase = running ? (int) ((minecraft.level.getGameTime() + pt) / 2) % 4 : 0;
            int len = Math.max(4, Math.min(w - 4, 48));
            x += (w - 4 - len) / 2;
            for (int i = 0; i + 3 <= len - 4; i += 4) {
                int c = (i / 4 + 4 - phase) % 4 == 0 && running ? UiColors.CYAN : UiColors.TEAL;
                g.fill(x + i, ay, x + i + 3, ay + 2, running ? c : UiColors.TEAL_DK);
            }
            for (int k = 0; k < 4; k++) g.fill(x + len - 4 + k, ay - 3 + k, x + len - 3 + k, ay + 5 - k, running ? UiColors.TEAL : UiColors.TEAL_DK);
        });
    }

    /** The electrolysis cell: a glass tank, its water level, two electrodes and rising bubbles while it runs. */
    private void paintCell(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        int ch = Math.min(h, 96);
        y += (h - ch) / 2;
        h = ch;
        int cw = Math.min(Math.min(w, 140), Math.max(40, h * 3 / 2)), cx0 = x + (w - cw) / 2, cx1 = cx0 + cw;
        int cy0 = y + 4, cy1 = y + h;
        if (cy1 - cy0 < 12) return;
        boolean running = status() == Status.RUNNING;
        long time = minecraft.level.getGameTime();
        g.fill(cx0, cy0, cx1, cy1, 0xFF28597A);
        g.fill(cx0 + 1, cy0 + 1, cx1 - 1, cy1 - 1, 0xFF183E5C);
        if (intake()) {
            // the compressor: a fan turning in its housing
            int fx = (cx0 + cx1) / 2, fy = (cy0 + cy1) / 2, r = Math.min(cw, cy1 - cy0) / 2 - 3;
            Dial.disc(g, fx, fy, r, 0xFF0E2638);
            double turn = running ? (time + pt) * 0.35 : 0;
            for (int b = 0; b < 4; b++) {
                double a = turn + b * Math.PI / 2;
                for (int k = 2; k <= r - 1; k++) {
                    int px = fx + (int) Math.round(Math.cos(a) * k), py = fy + (int) Math.round(Math.sin(a) * k);
                    g.fill(px, py, px + 2, py + 2, 0xFF8FC8E0);
                }
            }
            g.fill(fx - 1, fy - 1, fx + 2, fy + 2, UiColors.ORANGE);
            return;
        }
        double level = Mth.clamp(menu.data(1) / (double) Math.max(1, menu.data(2)), 0.15, 1);
        int top = cy1 - 1 - (int) ((cy1 - cy0 - 6) * level);
        g.fill(cx0 + 1, top, cx1 - 1, cy1 - 1, 0xFF24729A);
        g.fill(cx0 + 1, top, cx1 - 1, top + 1, 0xFF5AAAD2);
        int e1 = cx0 + cw / 3, e2 = cx1 - cw / 3;
        for (int ex : new int[]{e1, e2}) {
            g.fill(ex - 1, y, ex + 2, cy1 - 5, 0xFF46505A);
            g.fill(ex - 1, y, ex + 2, y + 2, ex == e1 ? UiColors.ORANGE : UiColors.CYAN);
        }
        if (running) {
            for (int i = 0; i < 14; i++) {
                int ex = i % 2 == 0 ? e1 : e2;
                int span = Math.max(1, cy1 - 6 - top);
                int by = cy1 - 6 - (int) ((time + pt + i * 7) * 0.8 % span);
                int bx = ex + ((i * 5) % 7) - 3;
                if (by > top + 1) g.fill(bx, by, bx + 2, by + 1, 0xFFC8F0FF);
            }
        }
        g.fill(cx0 + 2, cy0 + 2, cx0 + 3, cy1 - 2, 0xFF6EAAC8);   // glass glint
    }
}
