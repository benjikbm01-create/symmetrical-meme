package com.starhaven.client.automation;

import com.starhaven.automation.AutoMenu;
import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;
import java.util.Set;

/**
 * Shared parts of the Stage 7G machine screens (built with the Stage 7 framework, docs/STAGE7_GUI.md): the title strip
 * with a status chip (icon + word, never colour alone) and the on/off switch, the power row, the status sentence and
 * the player's inventory. Every number comes from the machine's menu data; every button is a menu button the machine
 * checks again on the server.
 */
public abstract class AutoScreen extends UiMenuScreen<AutoMenu> {

    protected static final String K = "screen.starhaven.auto.";
    protected static final String VALUE_W = "9,999 E/t";

    private final String key;
    private final String[] statuses;

    protected AutoScreen(AutoMenu menu, Inventory inventory, Component title, String key, String[] statuses) {
        super(menu, inventory, title);
        this.key = key;
        this.statuses = statuses;
    }

    // ------------------------------------------------------------------ menu data

    protected String status() {
        return statuses[Mth.clamp(menu.data(0), 0, statuses.length - 1)];
    }

    protected int progress() {
        return menu.data(1);
    }

    protected int total() {
        return menu.data(2);
    }

    protected int gridGen() {
        return menu.data(3);
    }

    protected int gridUse() {
        return menu.data(4);
    }

    protected int draw() {
        return menu.data(5);
    }

    protected boolean on() {
        return menu.data(6) == 1;
    }

    protected void button(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    protected static String n(long v) {
        return String.format("%,d", v);
    }

    // ------------------------------------------------------------------ status words, icons, tones

    private static final Set<String> GOOD = Set.of("working", "working_harvest", "ready", "sorted", "finished");
    private static final Set<String> BAD = Set.of("no_power", "no_source", "no_target", "no_route", "jammed", "no_recipe", "full", "missing");

    protected Tone statusTone() {
        String s = status();
        if (GOOD.contains(s)) return Tone.GOOD;
        if (s.equals("no_power")) return Tone.BAD;
        if (BAD.contains(s)) return Tone.WARN;
        return Tone.DIM;
    }

    protected String statusIcon() {
        return switch (status()) {
            case "working", "working_harvest", "ready", "sorted", "finished" -> "check";
            case "no_power" -> "bolt";
            case "full", "jammed" -> "warning";
            case "off" -> "power";
            case "no_source", "no_target", "no_route", "no_recipe", "missing", "no_blueprint" -> "cross";
            default -> "clock";
        };
    }

    protected Chip statusChip() {
        return new Chip(() -> Component.translatable(K + "chip." + status()), this::statusIcon, this::statusTone);
    }

    /** The status as a sentence (the same text a right-click on the machine shows). */
    protected UiNode statusLine() {
        return Flex.row(4, new com.starhaven.client.ui.Icon(this::statusIcon, () -> statusTone().fill()).align(Flex.Align.START),
            Text.of(() -> Component.translatable("status.starhaven." + key + "." + status(), draw())).wrap().tone(this::statusTone).grow(1));
    }

    protected UiButton onOff(String startKey, String stopKey) {
        return new UiButton(() -> Component.translatable(on() ? K + stopKey : K + startKey), () -> button(0))
            .kind(UiButton.Kind.LIGHT).icon("power").id("onoff");
    }

    protected UiNode title(UiNode... right) {
        UiNode[] all = new UiNode[right.length + 1];
        all[0] = statusChip();
        System.arraycopy(right, 0, all, 1, right.length);
        return Parts.titleBar(this.title, null, all);
    }

    /** "⚡ Power [bar] 40 E/t": the bar shows whether the grid can give what this machine asks for. */
    protected UiNode powerRow(int labelW) {
        Bar bar = new Bar(() -> status().equals("no_power") ? Math.min(0.95, gridGen() / (double) Math.max(1, gridUse() + draw()))
            : on() ? 1.0 : 0.0, () -> UiColors.ORANGE)
            .says(() -> Component.translatable(K + "power_says", draw(), gridGen(), gridUse()));
        UiNode row = Parts.gaugeRow("bolt", UiColors.ORANGE, Component.translatable(K + "power"), labelW, bar,
            () -> Component.translatable(K + "power_value", draw()), VALUE_W);
        row.tooltip(() -> Component.translatable(K + "power_says", draw(), gridGen(), gridUse()));
        return row;
    }

    /** The player's inventory, centred, with its label. */
    protected UiNode inventory() {
        return Flex.row(0, Spacer.fill(), Flex.row(6,
            Text.of(Component.translatable(K + "inventory")).tone(Tone.DIM).align(Flex.Align.START),
            SlotGrid.inventory(slots(menu.playerStart(), menu.playerStart() + 36))), Spacer.fill());
    }

    /** The player's inventory with its label above it (for narrow side-by-side layouts). */
    protected UiNode inventoryStacked() {
        return Flex.col(2, Text.of(Component.translatable(K + "inventory")).tone(Tone.DIM),
            SlotGrid.inventory(slots(menu.playerStart(), menu.playerStart() + 36)));
    }

    protected List<Slot> machineSlots(int from, int to) {
        return slots(from, to);
    }

    protected int labelW(Ui ui, String... keys) {
        Component[] c = new Component[keys.length];
        for (int i = 0; i < keys.length; i++) c[i] = Component.translatable(K + keys[i]);
        return Parts.widest(ui, c);
    }

    /** An animated dashed arrow (moving while {@code running}). */
    protected void arrow(GuiGraphics g, int x, int y, int w, int h, boolean running, float pt) {
        int ay = y + h / 2 - 1;
        int phase = running ? (int) ((minecraft.level.getGameTime() + pt) / 2) % 4 : 0;
        int len = Math.max(4, Math.min(w - 4, 48));
        x += (w - 4 - len) / 2;
        for (int i = 0; i + 3 <= len - 4; i += 4) {
            int c = (i / 4 + 4 - phase) % 4 == 0 && running ? UiColors.CYAN : UiColors.TEAL;
            g.fill(x + i, ay, x + i + 3, ay + 2, running ? c : UiColors.TEAL_DK);
        }
        for (int k = 0; k < 4; k++) g.fill(x + len - 4 + k, ay - 3 + k, x + len - 3 + k, ay + 5 - k, running ? UiColors.TEAL : UiColors.TEAL_DK);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
