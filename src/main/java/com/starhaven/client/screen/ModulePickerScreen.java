package com.starhaven.client.screen;

import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.ListView;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.habitat.ModuleType;
import com.starhaven.item.HabitatBuilderItem;
import com.starhaven.network.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Choose what the Habitat Builder builds (Stage 7): the modules as a list (a lock when research is missing, a tick when
 * you carry everything), and the chosen one as a floor plan seen from above — its size, its doorways and its glass —
 * with what it is for, its air, the research it needs and every part as have/need. "Use this module" (or Enter /
 * double use of a row) selects it, as clicking a card did before (same packet).
 */
public class ModulePickerScreen extends UiScreen {

    private static final String K = "screen.starhaven.ui.modules.";
    private ModuleType chosen;

    public ModulePickerScreen() {
        super(Component.translatable("screen.starhaven.module_picker"));
    }

    private boolean locked(ModuleType t) {
        return t.requires != null && !minecraft.player.getAbilities().instabuild
            && !com.starhaven.discovery.Discoveries.knows(minecraft.player, t.requires);
    }

    private boolean affordable(ModuleType t) {
        if (minecraft.player.getAbilities().instabuild) return true;
        for (ModuleType.Cost c : t.costs) if (minecraft.player.getInventory().countItem(c.item()) < c.count()) return false;
        return true;
    }

    private void use(ModuleType t) {
        ClientPlayNetworking.send(new ModNetwork.SelectModule(t.id()));
        ItemStack held = minecraft.player.getMainHandItem();
        if (held.getItem() instanceof HabitatBuilderItem) held.set(com.starhaven.registry.ModDataComponents.SELECTED_MODULE, t.id());
        onClose();
    }

    @Override
    protected UiNode build(Ui ui) {
        if (chosen == null) {
            ItemStack held = minecraft.player.getMainHandItem();
            chosen = held.getItem() instanceof HabitatBuilderItem ? HabitatBuilderItem.selected(held) : ModuleType.ROOM;
        }
        ListView<ModuleType> list = new ListView<>(() -> List.of(ModuleType.buildables()), 20, this::paintRow,
            t -> Component.translatable(K + "row_says", t.displayName(),
                Component.translatable(locked(t) ? K + "locked" : affordable(t) ? K + "ready" : K + "missing")))
            .selection(() -> chosen, t -> {
                chosen = t;
                rebuildWidgets();
            }).onActivate(t -> {
                if (!locked(t)) use(t);
            });
        list.id("modules");
        list.rows(12);

        ModuleType t = chosen;
        ScrollBox detail = new ScrollBox(3);
        detail.add(Text.of(t.displayName()).tone(Tone.ACCENT));
        detail.add(Text.of(Component.translatable(K + "size", t.width, t.length, t.height,
            Component.translatable(t.pressurised() ? K + "sealed" : "screen.starhaven.module_open"))).tone(Tone.DIM).wrap());
        detail.add(Text.of(t.description()).wrap());
        if (t.airCapacity > 0) detail.add(Flex.row(4, Icon.of("o2", 0xFF8FE3FF).align(Flex.Align.CENTER),
            Text.of(Component.translatable(K + "air", String.format("%,d", t.airCapacity))).grow(1)));
        if (t.requires != null) detail.add(Parts.check(() -> !locked(t), () -> Component.translatable("builder.starhaven.needs_research",
            Component.translatable("research.starhaven." + t.requires))));
        detail.add(Text.of(Component.translatable(K + "parts")).tone(Tone.DIM));
        for (ModuleType.Cost cost : t.costs) {
            detail.add(Flex.row(4, new ItemIcon(() -> new ItemStack(cost.item())).align(Flex.Align.CENTER),
                Text.of(cost.item().getDescription()).grow(1).align(Flex.Align.CENTER),
                Text.of(() -> Component.translatable(K + "have_need", Math.min(999, minecraft.player.getInventory().countItem(cost.item())), cost.count()))
                    .tone(() -> haveEnough(cost) ? Tone.GOOD : Tone.BAD).align(Flex.Align.CENTER),
                new Icon(() -> haveEnough(cost) ? "check" : "cross", () -> haveEnough(cost) ? UiColors.good() : UiColors.warn())
                    .says(() -> Component.translatable(haveEnough(cost) ? "narration.starhaven.ui.ok" : "narration.starhaven.ui.missing"))
                    .align(Flex.Align.CENTER)));
        }
        detail.id("detail");
        UiButton use = new UiButton(() -> Component.translatable(K + "use"), () -> use(t)).icon("check").enabledWhen(() -> !locked(t)).id("use");
        use.tooltip(() -> locked(t) ? Component.translatable("builder.starhaven.needs_research", Component.translatable("research.starhaven." + t.requires)) : null);
        UiNode plan = new Frame(Frame.Style.GRID, new Paint(80, 80, (u, g, x, y, w, h, mx, my, pt) -> floorPlan(g, t, x, y, w, h))
            .says(() -> Component.translatable(K + "size", t.width, t.length, t.height, Component.empty())).grow(1)).pad(5).grow(1).min(60, 60);
        UiNode right = new Frame(Frame.Style.DISPLAY, Flex.col(5, Flex.row(6, plan, detail.grow(2)).grow(1),
            Flex.row(4, Text.of(Component.translatable("screen.starhaven.module_picker.help")).tone(Tone.DIM).wrap().grow(1).align(Flex.Align.CENTER), use)));
        UiNode title = Parts.titleBar(this.title, null);
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, Flex.row(5, new Frame(Frame.Style.DISPLAY, list.grow(1)).grow(2).min(110, 0),
            right.grow(4)).grow(1)));
    }

    private boolean haveEnough(ModuleType.Cost c) {
        return minecraft.player.getAbilities().instabuild || minecraft.player.getInventory().countItem(c.item()) >= c.count();
    }

    private void paintRow(Ui ui, GuiGraphics g, ModuleType t, int x, int y, int w, int h, boolean sel, boolean hov, int mx, int my) {
        floorPlan(g, t, x, y + 2, 16, 16);
        boolean locked = locked(t), ok = affordable(t);
        ui.text(g, t.displayName(), x + 20, y + 5, Math.max(0, w - 32), Ui.LINE, (locked ? Tone.DIM : Tone.NORMAL).on(UiColors.Surface.DARK), true,
            Text.HAlign.START, mx, my);
        Ui.icon(g, locked ? "lock" : ok ? "check" : "cross", x + w - 9, y + 6, locked ? 0xFF92A9B8 : ok ? UiColors.good() : UiColors.warn());
        if (hov) ui.tooltip(t.description(), mx, my);
    }

    /** The module from above: its floor (width × length, to scale), walls, doorways as gaps, glass in blue. */
    static void floorPlan(GuiGraphics g, ModuleType t, int x, int y, int w, int h) {
        int max = Math.max(t.width, t.length);
        int cell = Math.max(1, Math.min(w, h) / Math.max(1, max));
        int pw = t.width * cell, pl = t.length * cell;
        int ox = x + (w - pw) / 2, oy = y + (h - pl) / 2;
        boolean glass = t == ModuleType.GLASS_CORRIDOR || t == ModuleType.OBSERVATION || t == ModuleType.GREENHOUSE;
        int wall = t == ModuleType.FOUNDATION ? 0xFF7B8891 : glass ? 0xFF7FD3F2 : 0xFFDCE4EA;
        g.fill(ox, oy, ox + pw, oy + pl, wall);
        if (t != ModuleType.FOUNDATION) g.fill(ox + cell, oy + cell, ox + pw - cell, oy + pl - cell, t == ModuleType.GREENHOUSE ? 0xFF3E7A3A : 0xFF3A4652);
        for (ModuleType.Port p : t.ports) {
            int a = (p.offset() - 1) * cell, len = 3 * cell;
            switch (p.side()) {
                case NORTH -> g.fill(ox + a, oy, ox + a + len, oy + cell, UiColors.ORANGE);
                case SOUTH -> g.fill(ox + a, oy + pl - cell, ox + a + len, oy + pl, UiColors.ORANGE);
                case WEST -> g.fill(ox, oy + a, ox + cell, oy + a + len, UiColors.ORANGE);
                case EAST -> g.fill(ox + pw - cell, oy + a, ox + pw, oy + a + len, UiColors.ORANGE);
                default -> { }
            }
            if (p.side() == Direction.UP || p.side() == Direction.DOWN) g.fill(ox + pw / 2 - cell, oy + pl / 2 - cell, ox + pw / 2 + cell, oy + pl / 2 + cell, UiColors.ORANGE);
        }
    }
}
