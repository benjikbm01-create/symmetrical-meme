package com.starhaven.client.stage3;

import com.starhaven.client.ui.Dial;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.client.ui.UiTextField;
import com.starhaven.explore.SurveyBeaconBlockEntity;
import com.starhaven.network.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Name a Survey Beacon and pick its lamp colour (Stage 7): a preview of the beacon on the ground and of its tick on the
 * compass strip, the name box, eight colour swatches (each named for the narrator and ticked when chosen), Done. Same
 * packet on close as before.
 */
public class BeaconScreen extends UiScreen {

    private static final String K = "screen.starhaven.ui.beacon.";
    private final BlockPos pos;
    private String name;
    private int colour;

    public BeaconScreen(BlockPos pos, String name, int colour) {
        super(Component.translatable("block.starhaven.survey_beacon"));
        this.pos = pos;
        this.name = name;
        this.colour = colour;
    }

    private int rgb(int i) {
        return 0xFF000000 | SurveyBeaconBlockEntity.COLOURS[Math.floorMod(i, SurveyBeaconBlockEntity.COLOURS.length)];
    }

    @Override
    protected UiNode build(Ui ui) {
        UiNode title = Parts.titleBar(this.title, () -> Component.literal(name.isEmpty() ? "—" : name));
        UiTextField field = new UiTextField(ui, Component.translatable("beacon.starhaven.name"), name, 24).onChange(v -> name = v);
        field.id("name");
        FlowRow swatches = new FlowRow(4);
        for (int i = 0; i < SurveyBeaconBlockEntity.COLOURS.length; i++) {
            int idx = i;
            swatches.add(new Swatch(idx).id("colour_" + i));
        }
        UiNode preview = new Frame(Frame.Style.GRID, new Paint(160, 70, this::paintPreview)
            .says(() -> Component.translatable(K + "preview", Component.translatable(K + "colour." + colour))).grow(1)).pad(5).grow(1).min(0, 50);
        UiNode form = Flex.col(5,
            Flex.row(4, Text.of(Component.translatable("beacon.starhaven.name")).tone(Tone.DIM).align(Flex.Align.CENTER), field.grow(1)),
            Flex.row(4, Text.of(Component.translatable(K + "lamp")).tone(Tone.DIM).align(Flex.Align.CENTER), swatches.grow(1)),
            Flex.row(4, Icon.of("info", UiColors.TEAL_DK).align(Flex.Align.START),
                Text.of(Component.translatable("beacon.starhaven.help")).wrap().tone(Tone.DIM).grow(1)),
            Flex.row(0, Spacer.fill(), new UiButton(() -> Component.translatable("gui.done"), this::onClose).icon("check").id("done")));
        setInitialFocus(field);
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, preview, form));
    }

    /** The beacon standing on the ground with its lamp lit, and the compass strip with its tick. */
    private void paintPreview(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        int c = rgb(colour);
        int ground = y + h - 10;
        g.fill(x, ground, x + w, y + h, 0xFF4A4038);
        int bx = x + w / 3;
        g.fill(bx - 2, ground - 26, bx + 2, ground, 0xFF9AA8B4);
        g.fill(bx - 5, ground - 3, bx + 5, ground, 0xFF5A6470);
        Dial.disc(g, bx, ground - 30, 5, UiColors.mix(c, 0xFF000000, 0.2f));
        Dial.disc(g, bx, ground - 30, 3, c);
        for (int k = 1; k < 4; k++) g.fill(bx - 1, ground - 30 - 6 - k * 6, bx + 1, ground - 30 - 3 - k * 6, (0x60 - k * 0x14) << 24 | (c & 0xFFFFFF));
        // the compass strip
        int cw = Math.min(140, w / 2), cx0 = x + w - cw - 8, cy = y + 8;
        g.fill(cx0, cy, cx0 + cw, cy + 11, 0xFF101820);
        g.fill(cx0 + cw / 2, cy, cx0 + cw / 2 + 1, cy + 11, UiColors.ORANGE);
        g.fill(cx0 + cw / 3 - 1, cy + 10, cx0 + cw / 3 + 2, cy + 14, c);
        ui.text(g, Component.literal("N"), cx0 + cw / 2 - 3, cy + 1, 7, 10, 0xFFFFFFFF, false, Text.HAlign.CENTER, mx, my);
        ui.text(g, name.isEmpty() ? Component.translatable(K + "unnamed") : Component.literal(name), cx0, cy + 16, cw, 10,
            Tone.NORMAL.on(UiColors.Surface.DARK), true, Text.HAlign.CENTER, mx, my);
    }

    @Override
    public void onClose() {
        ClientPlayNetworking.send(new ModNetwork.BeaconEdit(pos, name, colour));
        super.onClose();
    }

    /** A colour swatch: the colour, a tick when chosen, its name for the narrator and the tooltip. */
    private final class Swatch extends UiNode {
        private final int index;

        Swatch(int index) {
            this.index = index;
            this.tooltip = () -> Component.translatable(K + "colour." + index);
        }

        @Override
        public boolean interactive() {
            return true;
        }

        @Override
        protected int prefW(Ui ui) {
            return 22;
        }

        @Override
        protected int prefH(Ui ui, int width) {
            return 16;
        }

        @Override
        protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean sel = colour == index;
            g.fill(x, y, x + w, y + h, sel ? 0xFF24323D : hovered ? 0xFF4A5863 : 0xFF9AA8B4);
            g.fill(x + 2, y + 2, x + w - 2, y + h - 2, rgb(index));
            if (sel) {
                g.fill(x + w / 2 - 6, y + h / 2 - 5, x + w / 2 + 6, y + h / 2 + 5, 0xC0102030);
                Ui.icon(g, "check", x + w / 2 - 4, y + h / 2 - 4, 0xFFFFFFFF);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0 || !contains(mx, my)) return false;
            colour = index;
            if (owner != null) owner.click();
            return true;
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            if (!focused || (key != org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER && key != org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE)) return false;
            colour = index;
            if (owner != null) owner.click();
            return true;
        }

        @Override
        public Component narration() {
            return Component.translatable(K + "swatch", Component.translatable(K + "colour." + index),
                Component.translatable(colour == index ? "narration.starhaven.ui.selected" : "narration.starhaven.ui.not_selected"));
        }
    }
}
