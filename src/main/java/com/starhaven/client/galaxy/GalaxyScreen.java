package com.starhaven.client.galaxy;

import com.starhaven.client.odyssey.OdysseyScreen;
import com.starhaven.client.screen.NavigationScreen;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The galaxy map on its own (Stage 7 frame around the same map): opened from the PDA, the observatory and the Odyssey's
 * bridge (planning mode). The title strip holds the Places / Plan tabs when planning, "Here", "Fit" and "Done"; the map
 * and its side panel are {@link GalaxyMapScreen}'s, drawn into the box the layout gives them. "Go" returns to the
 * Navigation (or plots the place on the bridge) as before.
 */
public class GalaxyScreen extends UiScreen {

    private static final String K = "screen.starhaven.ui.galaxy.";
    @Nullable private final Screen parent;
    private final GalaxyMapScreen map;
    private boolean planTab;

    public GalaxyScreen(@Nullable Screen parent) {
        super(Component.translatable("galaxy.starhaven.title"));
        this.parent = parent;
        this.map = new GalaxyMapScreen(parent).embedded(this::go);
    }

    /** Planning mode for one ship (from the Navigation or the Odyssey's bridge). */
    public GalaxyScreen(@Nullable Screen parent, CompoundTag shipRef, boolean odyssey) {
        super(Component.translatable("propulsion.starhaven.planner_title"));
        this.parent = parent;
        this.map = new GalaxyMapScreen(parent, shipRef, odyssey).embedded(this::go);
    }

    /** The map inside (for tests and screenshots). */
    public GalaxyMapScreen map() {
        return map;
    }

    private void go(Planet p) {
        if (parent instanceof NavigationScreen nav) nav.selectPlace(p.id());
        else if (parent instanceof OdysseyScreen bridge) bridge.plot((p.orbit() ? p : Planets.orbitOf(p)).id());
        minecraft.setScreen(parent);
    }

    private void showPlan(boolean plan) {
        planTab = plan;
        map.showPlan(plan);
    }

    @Override
    protected UiNode build(Ui ui) {
        map.init(minecraft, width, height);
        Flex right = Flex.row(3);
        if (map.planning()) {
            right.add(new UiButton(() -> Component.translatable("propulsion.starhaven.planner.tab_places"), () -> showPlan(false))
                .kind(UiButton.Kind.TAB).icon("star").selectedWhen(() -> !planTab).id("places"));
            right.add(new UiButton(() -> Component.translatable(K + "plan"), () -> showPlan(true))
                .kind(UiButton.Kind.TAB).icon("route").selectedWhen(() -> planTab).id("plan"));
        }
        right.add(new UiButton(() -> Component.translatable("galaxy.starhaven.here"), map::centreHere).kind(UiButton.Kind.LIGHT).icon("here").id("here"));
        right.add(new UiButton(() -> Component.translatable("galaxy.starhaven.fit"), map::fitView).kind(UiButton.Kind.LIGHT).icon("search").id("fit"));
        right.add(new UiButton(() -> Component.translatable("gui.done"), this::onClose).kind(UiButton.Kind.LIGHT).icon("check").id("done"));
        UiNode title = Parts.titleBar(this.title, null, right);
        Component help = Component.translatable(map.planning() ? (planTab ? "screen.starhaven.ui.nav.plan_help" : "screen.starhaven.ui.nav.galaxy_help")
            : K + "help");
        // the plain map writes its own help line on the map; planning adds what "+" and "Go" do
        return new Frame(Frame.Style.PANEL, Flex.col(4, title, new MapNode().id("galaxy").grow(1),
            map.planning() ? Text.of(help).tone(Tone.DIM) : null));
    }

    @Override
    protected void renderOver(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!ui.hasTooltip()) map.renderEmbeddedTooltip(g, mouseX, mouseY);
    }

    @Override
    public void tick() {
        super.tick();
        map.tick();
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        UiNode g = ui == null ? null : ui.find("galaxy");
        if (g instanceof MapNode node && node.dragging) return node.mouseReleased(mx / uiScale, my / uiScale, button);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** The map: drawn by {@link GalaxyMapScreen}, mouse and keys passed through to it. */
    private final class MapNode extends UiNode {
        private boolean dragging;

        @Override
        public boolean interactive() {
            return true;
        }

        @Override
        protected void arrange(Ui ui) {
            map.embed(x, y, w, h);
        }

        @Override
        protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            map.renderEmbedded(g, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (!contains(mx, my)) return false;
            dragging = true;
            return map.mouseClicked(mx, my, button);
        }

        @Override
        public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
            return map.mouseDragged(mx, my, button, dx, dy);
        }

        @Override
        public boolean mouseReleased(double mx, double my, int button) {
            dragging = false;
            return map.mouseReleased(mx, my, button);
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double dx, double dy) {
            return contains(mx, my) && map.mouseScrolled(mx, my, dx, dy);
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            if (!focused || key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_ESCAPE) return false;
            return map.keyPressed(key, scan, modifiers);
        }

        @Override
        public Component narration() {
            return Component.translatable(K + "says");
        }
    }
}
