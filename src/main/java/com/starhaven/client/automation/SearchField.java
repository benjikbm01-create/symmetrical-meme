package com.starhaven.client.automation;

import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.TextAudit;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/**
 * A one-line search box in the Stage 7 style (an inset display; its text is drawn through the framework's fitted text,
 * so the text check covers it). Click or Tab to focus; type to search; Backspace deletes, Escape or the ✕ clears.
 * While it has focus, keys go to it (the inventory key does not close the screen).
 */
public class SearchField extends UiNode {

    private static final int MAX = 40;
    private final Component placeholder;
    private final Consumer<String> changed;
    private String value = "";

    public SearchField(Component placeholder, Consumer<String> changed) {
        this.placeholder = placeholder;
        this.changed = changed;
    }

    public String value() {
        return value;
    }

    public void set(String v) {
        value = v == null ? "" : v;
        changed.accept(value);
    }

    @Override
    public boolean interactive() {
        return true;
    }

    @Override
    protected int prefW(Ui ui) {
        return Math.max(60, ui.font.width(placeholder) + 24);
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return 14;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int edge = focused ? UiColors.TEAL : UiColors.PANEL_DK;
        g.fill(x, y, x + w, y + h, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, UiColors.DISPLAY);
        TextAudit.box(x, y, w, h);
        Ui.icon(g, "info", x + 3, y + (h - 8) / 2, 0xFF92A9B8);
        int tx = x + 13, tw = Math.max(0, w - 13 - (value.isEmpty() ? 3 : 13));
        boolean empty = value.isEmpty();
        Component shown = empty ? placeholder : Component.literal(value);
        int colour = (empty ? UiColors.Tone.DIM : UiColors.Tone.NORMAL).on(UiColors.Surface.DARK);
        Text.draw(ui, g, shown, tx, y + (h - Ui.LINE) / 2 + 1, tw, Ui.LINE, colour, false, 1, Text.HAlign.START, hovered, mouseX, mouseY);
        if (focused && !empty && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = Math.min(tx + ui.font.width(value), tx + tw);
            g.fill(cx, y + 3, cx + 1, y + h - 3, UiColors.CYAN);
        } else if (focused && empty && (System.currentTimeMillis() / 500) % 2 == 0) {
            g.fill(tx, y + 3, tx + 1, y + h - 3, UiColors.CYAN);
        }
        if (!empty) Ui.icon(g, "cross", x + w - 11, y + (h - 8) / 2, 0xFF92A9B8);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!contains(mx, my)) return false;
        if (!value.isEmpty() && mx >= x + w - 12) set("");
        return true;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (!focused || !StringUtil.isAllowedChatCharacter(c) || value.length() >= MAX) return false;
        set(value + c);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!focused) return false;
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!value.isEmpty()) set((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 ? "" : value.substring(0, value.length() - 1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && !value.isEmpty()) {
            set("");
            return true;
        }
        // every other printable key is typed through charTyped: swallow it so the inventory key does not close the screen
        return key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB && key >= GLFW.GLFW_KEY_SPACE && key < GLFW.GLFW_KEY_ESCAPE;
    }

    @Override
    public Component narration() {
        return Component.translatable("narration.starhaven.auto.search", value.isEmpty() ? placeholder : Component.literal(value));
    }
}
