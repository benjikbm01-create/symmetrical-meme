package com.starhaven.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * A text box (vanilla {@link EditBox}) placed by the layout: names of ships, docks, crews and beacons. Typing, the
 * cursor, selection and copy/paste are vanilla's; the narrator reads its label and value. The value survives a rebuild
 * of the screen when the screen keeps it (see {@link #value}).
 */
public class UiTextField extends UiNode {

    private final EditBox box;
    private final Component label;
    @org.jetbrains.annotations.Nullable private Component hint;
    private final net.minecraft.client.gui.Font font;

    public UiTextField(Ui ui, Component label, String value, int maxLength) {
        this.label = label;
        this.font = ui.font;
        this.box = new EditBox(ui.font, 0, 0, 120, 16, label);
        box.setMaxLength(maxLength);
        box.setValue(value);
    }

    public UiTextField hint(Component hint) {
        this.hint = hint;
        box.setHint(hint);
        return this;
    }

    public UiTextField editable(boolean e) {
        box.setEditable(e);
        return this;
    }

    public UiTextField onChange(Consumer<String> listener) {
        box.setResponder(listener);
        return this;
    }

    public String value() {
        return box.getValue();
    }

    public EditBox box() {
        return box;
    }

    @Override
    public boolean interactive() {
        return true;
    }

    @Override
    protected int prefW(Ui ui) {
        return 120;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return 16;
    }

    @Override
    protected void arrange(Ui ui) {
        box.setX(x);
        box.setY(y);
        box.setWidth(Math.max(10, w));
        box.setHeight(Math.max(12, h));
        // EditBox draws its hint unclipped: show it only when it fits the box
        if (hint != null) box.setHint(font.width(hint) <= w - 8 ? hint : Component.empty());
    }

    @Override
    protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        TextAudit.box(x, y, w, h);
        box.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        box.setFocused(focused);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!contains(mx, my)) return false;
        return box.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return focused && box.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return focused && box.charTyped(c, modifiers);
    }

    @Override
    public Component narration() {
        return Component.translatable("narration.starhaven.ui.field", label, box.getValue());
    }
}
