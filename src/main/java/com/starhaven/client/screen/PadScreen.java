package com.starhaven.client.screen;

import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.network.ModNetwork;
import com.starhaven.space.Panels;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * Stage 7K: a Docking Port's landing-pad page. A pad on a planet's surface becomes a destination of your automated
 * pad-to-pad trips only once you have stood here and established it: this page says what that means, checks the pad
 * (on a planet's surface, a Skylark's footprint clear, open sky above, you may use it), lets you name it and establishes
 * it. Opened from the Docking Port screen; fed by the same server panel data (kind {@link Panels#DOCK}).
 */
public class PadScreen extends UiScreen implements PanelView {

    private static final String K = "screen.starhaven.ui.pad.";
    private CompoundTag data;
    private EditBox name;
    private String typed;

    public PadScreen(CompoundTag data) {
        super(Component.translatable(K + "title"));
        this.data = data;
        this.typed = data.getString("name");
    }

    @Override
    public String kind() {
        return Panels.DOCK;
    }

    @Override
    public CompoundTag ref() {
        return data.getCompound("ref");
    }

    @Override
    public void update(CompoundTag data) {
        this.data = data;
        rebuildWidgets();
    }

    private void act(String action, String arg) {
        ClientPlayNetworking.send(new ModNetwork.PanelAction(Panels.DOCK, ref(), action, arg));
    }

    private Component text(String json) {
        if (json == null || json.isEmpty()) return Component.empty();
        try {
            Component c = Component.Serializer.fromJson(json, Minecraft.getInstance().level.registryAccess());
            return c == null ? Component.empty() : c;
        } catch (Exception e) {
            return Component.literal(json);
        }
    }

    private boolean ready() {
        return data.getBoolean("surface") && data.getBoolean("allowed") && !data.contains("establishProblem");
    }

    @Override
    protected void init() {
        name = new EditBox(font, 0, 0, 100, 14, Component.translatable(K + "name"));
        name.setMaxLength(32);
        name.setValue(typed);
        name.setResponder(v -> typed = v);
        name.setEditable(data.getBoolean("manageable"));
        super.init();
        addRenderableWidget(name);
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean established = data.getBoolean("established");
        UiNode title = Parts.titleBar(Component.translatable(K + "title"), () -> Component.literal(data.getString("name")));
        // scrolls when large text and long translations need more room than the window has
        ScrollBox info = new ScrollBox(4,
            Text.of(Component.translatable(established ? K + "status_established" : K + "status_new")).tone(established ? Tone.GOOD : Tone.ACCENT).wrap(),
            Text.of(Component.translatable(K + "explain")).wrap().tone(Tone.NORMAL),
            Parts.check(() -> data.getBoolean("surface"), () -> Component.translatable(K + "check_surface")),
            Parts.check(() -> !data.contains("establishProblem") || !data.getBoolean("surface"), () -> data.contains("establishProblem") && data.getBoolean("surface")
                ? text(data.getString("establishProblem")) : Component.translatable(K + "check_clear")),
            Parts.check(() -> data.getBoolean("allowed"), () -> Component.translatable(data.getBoolean("allowed") ? K + "check_allowed" : K + "check_private",
                data.getString("owner"))),
            Text.of(Component.translatable(K + "trips_help")).wrap().tone(Tone.DIM));
        UiNode field = Flex.row(4, Text.of(Component.translatable(K + "name")).align(Flex.Align.CENTER),
            new FieldSlot().grow(1));
        UiButton establish = new UiButton(() -> Component.translatable(established ? K + "update" : K + "establish"), () -> act("establish", typed))
            .icon("pin").enabledWhen(this::ready).tooltip(() -> ready() ? Component.translatable(K + "establish_tip")
                : data.contains("establishProblem") ? text(data.getString("establishProblem")) : Component.translatable(K + "not_ready"));
        establish.id("establish");
        UiButton back = new UiButton(() -> Component.translatable(K + "back"), () -> minecraft.setScreen(new DockScreen(data))).kind(UiButton.Kind.LIGHT);
        back.id("back");
        UiNode body = new Frame(Frame.Style.DISPLAY, Flex.col(6, info.grow(1), field,
            Text.of(Component.translatable(data.getBoolean("manageable") ? K + "name_help" : K + "name_owner", data.getString("owner"))).wrap().tone(Tone.DIM)));
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, body.grow(1), Flex.row(4, Spacer.fill(), back, establish)));
    }

    /** Where the name field sits in the layout (the vanilla text box is placed over it every frame). */
    private final class FieldSlot extends UiNode {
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
            if (name != null) {
                name.setX(x + 1);
                name.setY(y + 1);
                name.setWidth(Math.max(40, Math.min(w - 2, 220)));
            }
        }
    }
}
