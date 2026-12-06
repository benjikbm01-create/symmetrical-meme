package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;

/**
 * A slider on a dark track (volumes, HUD sizes, server percentages): drag or click to set, wheel or Left/Right when
 * focused to step. The value is always written beside it by the screen (a {@link Text}); the narrator reads the label
 * and that value.
 */
public class UiSlider extends UiNode {

    private final Component label;
    private final DoubleSupplier get;
    private final DoubleConsumer set;
    private final double min, max, step;
    private final Function<Double, Component> describe;
    private boolean dragging;

    public UiSlider(Component label, double min, double max, double step, DoubleSupplier get, DoubleConsumer set,
                    Function<Double, Component> describe) {
        this.label = label;
        this.min = min;
        this.max = max;
        this.step = step;
        this.get = get;
        this.set = set;
        this.describe = describe;
    }

    @Override
    public boolean interactive() {
        return true;
    }

    @Override
    protected int prefW(Ui ui) {
        return 80;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return 12;
    }

    private double frac() {
        return Mth.clamp((get.getAsDouble() - min) / Math.max(1e-9, max - min), 0, 1);
    }

    private void setFrac(double f) {
        double v = min + Mth.clamp(f, 0, 1) * (max - min);
        v = Math.round(v / step) * step;
        set.accept(Mth.clamp(v, min, max));
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int ty = y + h / 2 - 3;
        g.fill(x, ty, x + w, ty + 6, UiColors.DISPLAY_EDGE);
        g.fill(x + 1, ty + 1, x + w - 1, ty + 5, UiColors.BAR_EMPTY);
        int fx = x + 1 + (int) Math.round((w - 2) * frac());
        g.fill(x + 1, ty + 1, fx, ty + 5, hovered || focused || dragging ? UiColors.CYAN : UiColors.TEAL);
        int kx = Mth.clamp(fx - 2, x, x + w - 5);
        g.fill(kx, y + 1, kx + 5, y + h - 1, 0xFF24323D);
        g.fill(kx + 1, y + 2, kx + 4, y + h - 2, hovered || focused || dragging ? 0xFFFFFFFF : 0xFFDCE4EA);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 || !contains(mx, my)) return false;
        dragging = true;
        setFrac((mx - x) / Math.max(1, w));
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!dragging) return false;
        setFrac((mx - x) / Math.max(1, w));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean was = dragging;
        dragging = false;
        if (was && owner != null) owner.click();
        return was;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (!contains(mx, my)) return false;
        set.accept(Mth.clamp(get.getAsDouble() + Math.signum(dy) * step, min, max));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!focused) return false;
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            set.accept(Mth.clamp(get.getAsDouble() + (key == GLFW.GLFW_KEY_LEFT ? -step : step), min, max));
            return true;
        }
        return false;
    }

    @Override
    public Component narration() {
        return Component.translatable("narration.starhaven.ui.slider", label, describe.apply(get.getAsDouble()));
    }
}
