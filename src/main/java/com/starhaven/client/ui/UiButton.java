package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A button: primary (teal, the screen's main action), light (secondary, on the plating) or a tab. Hover, pressed,
 * disabled and keyboard-focus states, a click sound, Enter/Space activation, narration ("Launch, button" + why it is
 * unavailable), and its label fitted like all text (short variant, then "…" with a tooltip).
 */
public class UiButton extends UiNode {

    public enum Kind { PRIMARY, LIGHT, TAB }

    private final Supplier<Component> label;
    private final Runnable action;
    private Kind kind = Kind.PRIMARY;
    @Nullable private Supplier<String> icon;
    @Nullable private Supplier<net.minecraft.world.item.ItemStack> item;
    private boolean iconOnly;
    private BooleanSupplier enabled = () -> true;
    private BooleanSupplier selected = () -> false;
    private int pressedTicks;

    public UiButton(Supplier<Component> label, Runnable action) {
        this.label = label;
        this.action = action;
    }

    public static UiButton of(Component label, Runnable action) {
        return new UiButton(() -> label, action);
    }

    public UiButton kind(Kind k) {
        this.kind = k;
        return this;
    }

    public UiButton icon(String icon) {
        this.icon = () -> icon;
        return this;
    }

    /** An icon that changes (e.g. a toggle's tick or cross). */
    public UiButton icon(Supplier<String> icon) {
        this.icon = icon;
        return this;
    }

    /** An item drawn before the label (16 px; the button grows to 20 px). */
    public UiButton item(Supplier<net.minecraft.world.item.ItemStack> item) {
        this.item = item;
        return this;
    }

    /** Only the icon/item shows; the label becomes the tooltip and the narration. */
    public UiButton iconOnly() {
        this.iconOnly = true;
        this.tooltip = label;
        return this;
    }

    public UiButton enabledWhen(BooleanSupplier e) {
        this.enabled = e;
        return this;
    }

    /** Tabs: lit when this returns true. */
    public UiButton selectedWhen(BooleanSupplier s) {
        this.selected = s;
        return this;
    }

    @Override
    public boolean interactive() {
        return true;
    }

    @Override
    public boolean enabled() {
        return enabled.getAsBoolean();
    }

    private int pad() {
        return kind == Kind.TAB ? 6 : 8;
    }

    private int iconW() {
        return item != null ? 18 : icon != null ? 11 : 0;
    }

    @Override
    protected int prefW(Ui ui) {
        if (iconOnly) return iconW() + 2 * (kind == Kind.TAB ? 3 : 4);
        return ui.font.width(label.get()) + 2 * pad() + iconW() + 1;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return item != null ? 20 : kind == Kind.TAB ? 14 : 16;
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean on = enabled();
        boolean hot = on && (hovered || focused && ui.keyboardFocus());
        boolean down = on && pressedTicks > 0;
        if (pressedTicks > 0) pressedTicks--;
        String sprite;
        int text;
        int iconColour;
        switch (kind) {
            case TAB -> {
                boolean sel = selected.getAsBoolean();
                sprite = sel ? "tab_on" : hot ? "tab_hover" : "tab_off";
                text = sel ? UiColors.CYAN : 0xFF24323D;
                iconColour = sel ? UiColors.TEAL : 0xFF4A5863;
            }
            case LIGHT -> {
                sprite = !on ? "button_light" : down ? "button_light_pressed" : hot ? "button_light_hover" : "button_light";
                text = on ? 0xFF24323D : 0xFF4A5863;
                iconColour = on ? 0xFF146C66 : 0xFF4A5863;
            }
            default -> {
                sprite = !on ? "button_disabled" : down ? "button_pressed" : hot ? "button_hover" : "button";
                text = !on ? 0xFFB4C4CF : hot && !down ? UiColors.DISPLAY : 0xFFFFFFFF;
                iconColour = text;
            }
        }
        g.blitSprite(Ui.sprite(sprite), x, y, w, h);
        TextAudit.box(x, y, w, h);
        int p = iconOnly ? Math.max(0, (w - iconW() + (item != null ? 2 : 0)) / 2) : Math.min(pad(), Math.max(2, (w - 8) / 2));
        int tx = x + p, tw = w - 2 * p;
        if (item != null) {
            g.renderItem(item.get(), tx, y + (h - 16) / 2 + (down ? 1 : 0));
            tx += 18;
            tw -= 18;
        } else if (icon != null) {
            Ui.icon(g, icon.get(), tx, y + (h - 8) / 2, iconColour);
            tx += 11;
            tw -= 11;
        }
        if (iconOnly) return;
        int ty = y + (h - Ui.LINE) / 2 + (down ? 1 : 0);
        Text.draw(ui, g, label.get(), tx, Math.min(ty, y + h - Ui.LINE), Math.max(0, tw), Ui.LINE, text, false, 1,
            icon != null || item != null ? Text.HAlign.START : Text.HAlign.CENTER, hovered, mouseX, mouseY);
    }

    /** For screenshots of the pressed state: look pressed for this many frames without acting. */
    public void showPressed(int frames) {
        pressedTicks = frames;
    }

    public void press(Ui ui) {
        if (!enabled()) return;
        ui.click();
        pressedTicks = 8;
        action.run();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || !contains(mx, my) || !enabled()) return false;
        if (owner != null) press(owner);   // like vanilla buttons: acts on the click
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!focused || !enabled()) return false;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            if (owner != null) press(owner);
            return true;
        }
        return false;
    }

    @Override
    public Component narration() {
        MutableComponent n = label.get().copy();
        if (kind == Kind.TAB) {
            n = Component.translatable("narration.starhaven.ui.tab", label.get(),
                Component.translatable(selected.getAsBoolean() ? "narration.starhaven.ui.selected" : "narration.starhaven.ui.not_selected"));
        } else {
            n = Component.translatable("narration.starhaven.ui.button", label.get());
        }
        if (!enabled()) {
            n.append(". ").append(Component.translatable("narration.starhaven.ui.disabled"));
            if (tooltip != null && tooltip.get() != null) n.append(". ").append(tooltip.get());
        }
        return n;
    }
}
