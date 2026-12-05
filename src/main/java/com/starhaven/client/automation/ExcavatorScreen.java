package com.starhaven.client.automation;

import com.starhaven.automation.AutoMenu;
import com.starhaven.automation.ExcavatorBlockEntity;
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
import com.starhaven.client.ui.UiNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Excavator: a cross-section of the pit (surface, the layers dug, the layer being dug, bedrock), the area size and depth,
 * what was dug and what was left (built, beside water/lava, protected) and the 27 output slots. Start/Stop, Show area
 * (the outline drawn in the world), Size (3–9, starts again from the top) and Restart.
 */
public class ExcavatorScreen extends AutoScreen {

    public ExcavatorScreen(AutoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "excavator", ExcavatorBlockEntity.STATUSES);
    }

    private int size() { return menu.more(0); }
    private int layer() { return menu.more(1); }
    private boolean preview() { return menu.more(6) == 1; }
    private int minY() { return menu.more(7); }
    private int topY() { return menu.more(8); }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode title = title(
            new UiButton(() -> Component.translatable(preview() ? K + "hide_area" : K + "show_area"), () -> button(1))
                .kind(UiButton.Kind.LIGHT).icon("here").id("preview"),
            onOff("start", "stop"));
        UiNode pit = new Paint(70, 50, this::paintPit).says(() -> Component.translatable(K + "excavator.pit_says", size(), size(), layer(),
            topY() - layer())).grow(2).min(60, 44).max(9999, 96);
        Flex stats = Flex.col(1,
            Text.of(() -> Component.translatable(K + "excavator.area", size(), size())).tone(Tone.ACCENT),
            Text.of(() -> Component.translatable(K + "excavator.layer", layer(), Math.max(0, topY() - layer()))),
            Text.of(() -> Component.translatable(K + "excavator.mined", n(menu.more(2)))).tone(Tone.GOOD));
        // what the rules left standing, on the panel under the picture (it never fits beside the pit in a short window)
        UiNode left = Text.of(() -> Component.translatable(K + "excavator.left", n(menu.more(3)), n(menu.more(4)), n(menu.more(5))))
            .lines(2).tone(Tone.DIM);
        UiNode process = new Frame(Frame.Style.GRID, Flex.row(6, pit, stats.grow(3).align(Flex.Align.CENTER))).pad(6, 4).grow(1).min(0, 50);
        Flex buttons = Flex.col(3,
            new UiButton(() -> Component.translatable(K + "excavator.size", size(), size()), () -> button(2))
                .kind(UiButton.Kind.LIGHT).icon("gear").id("size")
                .tooltip(() -> Component.translatable(K + "excavator.size_tip")),
            new UiButton(() -> Component.translatable(K + "excavator.restart"), () -> button(3))
                .kind(UiButton.Kind.LIGHT).icon("up").id("restart")
                .tooltip(() -> Component.translatable(K + "excavator.restart_tip")));
        UiNode out = Flex.col(2, Text.of(Component.translatable(K + "output")).tone(Tone.DIM),
            new SlotGrid(machineSlots(0, ExcavatorBlockEntity.SLOTS), 9, 0));
        UiNode power = powerRow(labelW(ui, "power"));
        UiNode body;
        if (compact) {
            body = Flex.col(3, title, Flex.row(5, process.grow(1), buttons.align(Flex.Align.CENTER)).grow(1),
                Flex.row(8, out.align(Flex.Align.END), Flex.col(2, left, power, statusLine()).grow(1).align(Flex.Align.CENTER)),
                new Seam(), inventory());
        } else {
            body = Flex.col(5, title, Flex.row(5, process.grow(1), buttons.align(Flex.Align.CENTER)).grow(1),
                Flex.row(0, Spacer.fill(), out, Spacer.fill()), left, power, statusLine(), new Seam(), inventory());
        }
        return new Frame(Frame.Style.PANEL, body);
    }

    /** Side view: the ground, the pit dug down to the current layer, a marker on the layer being dug, bedrock below. */
    private void paintPit(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        int top = topY(), bottom = minY(), cur = layer();
        int span = Math.max(1, top - bottom + 1);
        int gx0 = x + 4, gx1 = x + w - 4;
        int pw = Math.max(6, (gx1 - gx0) * Math.min(9, Math.max(3, size())) / 12);
        int px0 = (gx0 + gx1 - pw) / 2, px1 = px0 + pw;
        int sy = y + 6, by = y + h - 4;
        // layers of ground
        g.fill(gx0, sy, gx1, by, 0xFF5B4A3A);
        g.fill(gx0, sy, gx1, sy + 2, 0xFF5E8C3A);
        g.fill(gx0, by - 2, gx1, by, 0xFF2A2A2E);       // bedrock
        int depth = (int) ((long) (by - 2 - sy) * Math.max(0, top - cur) / span);
        g.fill(px0, sy, px1, sy + depth, 0xFF16222C);   // the hole
        boolean running = status().startsWith("working");
        int ly = sy + depth;
        int lc = running ? ((minecraft.level.getGameTime() / 4) % 2 == 0 ? UiColors.ORANGE : 0xFFF5B661) : UiColors.TEAL_DK;
        g.fill(px0, ly, px1, Math.min(by, ly + 2), lc);
        // the machine at the edge
        g.fill(px0 - 7, sy - 5, px0 - 1, sy, 0xFFE3E8EB);
        g.fill(px0 - 5, sy - 4, px0 - 3, sy - 2, on() ? UiColors.GO : 0xFF4A5863);
    }
}
