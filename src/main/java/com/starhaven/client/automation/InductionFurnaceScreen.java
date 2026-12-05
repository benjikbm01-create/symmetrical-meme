package com.starhaven.client.automation;

import com.starhaven.automation.AutoMenu;
import com.starhaven.automation.InductionFurnaceBlockEntity;
import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Induction Furnace: input → the induction coil heating the crucible (glowing while it works) → result; power, the
 * progress of the item in the coil, items smelted and the experience kept for whoever takes the result.
 */
public class InductionFurnaceScreen extends AutoScreen {

    public InductionFurnaceScreen(AutoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "induction_furnace", InductionFurnaceBlockEntity.STATUSES);
    }

    private double done() {
        return total() <= 0 ? 0 : progress() / (double) total();
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode title = title(onOff("start", "stop"));
        UiNode in = Flex.col(2, Text.of(Component.translatable(K + "input")).tone(Tone.DIM).center(),
            SlotGrid.single(menu.slots.get(InductionFurnaceBlockEntity.INPUT), "plus", Component.translatable(K + "input")).align(Flex.Align.CENTER));
        UiNode out = Flex.col(2, Text.of(Component.translatable(K + "output")).tone(Tone.DIM).center(),
            SlotGrid.single(menu.slots.get(InductionFurnaceBlockEntity.OUTPUT), "check", Component.translatable(K + "output")).align(Flex.Align.CENTER));
        UiNode coil = Flex.col(2, new Paint(56, 34, this::paintCoil).says(() -> Component.translatable(K + "furnace.coil_says",
                (int) Math.round(done() * 100))).grow(1).max(9999, 80),
            Text.of(Component.translatable(K + "furnace.coil")).tone(Tone.DIM).center()).justify(Flex.Align.CENTER);
        UiNode process = new Frame(Frame.Style.GRID, Flex.row(6, in.align(Flex.Align.CENTER),
            new Paint(24, 10, (u, g, x, y, w, h, mx, my, pt) -> arrow(g, x, y, w, h, status().equals("working"), pt)).grow(1).min(14, 0),
            coil.grow(2).min(40, 0),
            new Paint(24, 10, (u, g, x, y, w, h, mx, my, pt) -> arrow(g, x, y, w, h, status().equals("working"), pt)).grow(1).min(14, 0),
            out.align(Flex.Align.CENTER))).pad(6, 4).grow(1).min(0, 52);
        int lw = labelW(ui, "power", "furnace.progress", "furnace.smelted");
        UiNode prog = Parts.gaugeRow("clock", UiColors.TEAL, Component.translatable(K + "furnace.progress"), lw,
            new Bar(this::done, () -> UiColors.TEAL).says(() -> Component.translatable(K + "furnace.coil_says", (int) Math.round(done() * 100))),
            () -> Component.translatable(K + "ticks", progress(), total()), "999 / 999");
        UiNode smelted = Flex.row(4, com.starhaven.client.ui.Icon.of("star", UiColors.GO).align(Flex.Align.CENTER),
            Text.of(Component.translatable(K + "furnace.smelted")).width(lw),
            Text.of(() -> Component.translatable(K + "furnace.smelted_value", n(menu.more(0)), menu.more(1))).grow(1));
        boolean two = width - 40 >= 480;
        UiNode gauges = two ? Flex.col(3, Flex.row(10, powerRow(lw).grow(1), prog.grow(1)), smelted) : Flex.col(3, powerRow(lw), prog, smelted);
        return new Frame(Frame.Style.PANEL, Flex.col(compact ? 3 : 5, title, process, gauges, statusLine(), new Seam(), inventory()));
    }

    /** A crucible inside an induction coil: copper turns, the charge glowing from red to white as it heats. */
    private void paintCoil(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        int ch = Math.min(h, 80);
        y += (h - ch) / 2;
        h = ch;
        int cw = Math.min(w, Math.max(30, h * 4 / 3));
        int x0 = x + (w - cw) / 2, x1 = x0 + cw, y0 = y + 2, y1 = y + h - 2;
        if (y1 - y0 < 10) return;
        boolean running = status().equals("working");
        g.fill(x0 + 4, y0 + 3, x1 - 4, y1, 0xFF46505A);             // crucible wall
        g.fill(x0 + 6, y0 + 3, x1 - 6, y1 - 2, 0xFF1B242C);
        double heat = running ? 0.4 + 0.6 * done() : 0;
        int glow = heat <= 0 ? 0xFF2A3038 : heat < 0.6 ? 0xFFB8452A : heat < 0.85 ? 0xFFF2922E : 0xFFFFE6A8;
        int fill = (int) ((y1 - 2 - (y0 + 3)) * 0.55);
        g.fill(x0 + 7, y1 - 2 - fill, x1 - 7, y1 - 3, glow);
        long t = minecraft.level.getGameTime();
        for (int k = y0 + 5; k < y1 - 2; k += 4) {                     // coil turns
            int c = running && ((k / 4 + t / 3) % 3 == 0) ? 0xFFF5B661 : 0xFFB87333;
            g.fill(x0, k, x0 + 4, k + 2, c);
            g.fill(x1 - 4, k, x1, k + 2, c);
        }
    }
}
