package com.starhaven.client.screen;

import com.starhaven.client.UiTheme;
import com.starhaven.machine.CrystallizerBlockEntity;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.machine.ResearchStationBlockEntity;
import com.starhaven.registry.ModMenus;
import com.starhaven.science.Research;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Research Station and Orbital Crystallizer: one input, progress, power and a plain-language status. */
public class ProcessScreen extends AbstractContainerScreen<ProcessMenu> {

    private final boolean research;
    /** Machines that take no items (survey scanner, capstones): no input slot, the whole display for text. */
    private final boolean noInput;
    /** Texts shortened this frame: {x, y, width, full text}, shown whole in a tooltip on hover. */
    private final java.util.List<Object[]> clipped = new java.util.ArrayList<>();

    public ProcessScreen(ProcessMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.research = menu.getType() == ModMenus.RESEARCH_STATION;
        this.noInput = menu.getType() == ModMenus.SURVEY_SCANNER || menu.getType() == ModMenus.DEEP_SPACE_RELAY
            || menu.getType() == ModMenus.INTERSTELLAR_NAV_ARRAY;
        imageWidth = 176;
        imageHeight = 190;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        UiTheme.frame(g, x, y, imageWidth, imageHeight);
        UiTheme.title(g, font, x, y, imageWidth, title);
        UiTheme.display(g, x + 6, y + 20, imageWidth - 12, 80);
        clipped.clear();
        for (int i = 0; i < menu.slots.size(); i++) {
            if (noInput && i == 0) continue;   // the machine's own (unused) slot
            Slot s = menu.slots.get(i);
            UiTheme.slot(g, x + s.x, y + s.y);
        }
        String inKey = research ? "screen.starhaven.research.sample" : stage3Key() != null ? "screen.starhaven." + stage3Key() + ".in" : "screen.starhaven.crystallizer.in";
        fitTip(g, Component.translatable(inKey).getString(), x + 12, y + 28, noInput ? imageWidth - 24 : 90, noInput ? UiTheme.CYAN : UiTheme.TEXT_DIM);
        if (!research && menu.slots.size() > 37) {
            String outKey = stage3Key() != null ? "screen.starhaven." + stage3Key() + ".out" : "screen.starhaven.crystallizer.out";
            g.drawString(font, Component.translatable(outKey), x + 108, y + 30, UiTheme.TEXT_DIM, false);
        }
        int progress = menu.data(0), total = Math.max(1, menu.data(1));
        if (noInput) UiTheme.bar(g, x + 12, y + 44, imageWidth - 24, 8, progress / (double) total, UiTheme.TEAL);
        else UiTheme.bar(g, x + 66, y + 48, research ? 96 : 44, 8, progress / (double) total, UiTheme.TEAL);
        int status = menu.data(2);
        Component text;
        boolean ok;
        if (research) {
            ResearchStationBlockEntity.Status s = ResearchStationBlockEntity.Status.values()[Math.max(0, Math.min(5, status))];
            text = Component.translatable("status.starhaven.research." + s.name().toLowerCase());
            ok = s == ResearchStationBlockEntity.Status.WORKING;
            int r = menu.data(5);
            if (r > 0) {
                Research res = Research.values()[r - 1];
                g.drawString(font, UiTheme.fit(font, res.title().getString(), 96), x + 66, y + 30, UiTheme.CYAN, false);
                Component blocker = res.blocker(minecraft.player);
                Component line = blocker != null ? blocker : Component.translatable("screen.starhaven.research.samples", res.samples);
                g.drawString(font, UiTheme.fit(font, line.getString(), imageWidth - 24), x + 12, y + 60, blocker != null ? UiTheme.ORANGE : UiTheme.TEXT_DIM, false);
            } else {
                g.drawString(font, Component.translatable("screen.starhaven.research.help"), x + 66, y + 30, UiTheme.TEXT_DIM, false);
            }
        } else if (stage3Key() != null) {
            // Stage 3 machines: status keys come from the machine (same order on both sides)
            String key = stage3Key();
            String[] statuses = stage3Statuses();
            String st = statuses[Math.max(0, Math.min(statuses.length - 1, status))];
            text = Component.translatable("status.starhaven." + key + "." + st, menu.data(5));
            ok = st.startsWith("working") || st.equals("standby");
            // below the slots, where it cannot run into the slot labels
            fitTip(g, Component.translatable("screen.starhaven." + key + ".extra", menu.data(5)).getString(), x + 12, y + 60, imageWidth - 24, UiTheme.CYAN);
        } else {
            CrystallizerBlockEntity.Status s = CrystallizerBlockEntity.Status.values()[Math.max(0, Math.min(4, status))];
            text = Component.translatable("status.starhaven.crystallizer." + s.name().toLowerCase());
            ok = s == CrystallizerBlockEntity.Status.WORKING;
        }
        fitTip(g, text.getString(), x + 12, y + 72, imageWidth - 24, ok ? UiTheme.GO : UiTheme.ORANGE);
        g.drawString(font, Component.translatable("screen.starhaven.grid_short", menu.data(3), menu.data(4)), x + 12, y + 86, UiTheme.TEXT_DIM, false);
    }

    /**
     * Stage 6: process machines of the star-system packages register their text key and status list here from their
     * client entrypoint (e.g. the Deep Drill), instead of another branch below.
     */
    public static final java.util.Map<net.minecraft.world.inventory.MenuType<?>, String> KEYS = new java.util.HashMap<>();
    public static final java.util.Map<net.minecraft.world.inventory.MenuType<?>, String[]> STATUS_LISTS = new java.util.HashMap<>();

    private String stage3Key() {
        if (KEYS.containsKey(menu.getType())) return KEYS.get(menu.getType());
        if (menu.getType() == ModMenus.WATER_EXTRACTOR) return "water_extractor";
        if (menu.getType() == ModMenus.ATMOSPHERIC_PROCESSOR) return "atmospheric_processor";
        if (menu.getType() == ModMenus.FUEL_CELL) return "fuel_cell_generator";
        if (menu.getType() == ModMenus.ASTEROID_DRILL) return "asteroid_drill";
        if (menu.getType() == ModMenus.METHANE_HARVESTER) return "methane_harvester";
        if (menu.getType() == ModMenus.ARC_FURNACE) return "arc_furnace";
        if (menu.getType() == ModMenus.REGOLITH_PROCESSOR) return "regolith_processor";
        if (menu.getType() == ModMenus.ATMOSPHERIC_COLLECTOR) return "atmospheric_collector";
        if (menu.getType() == ModMenus.CRYO_CONDENSER) return "cryo_condenser";
        if (menu.getType() == ModMenus.SURVEY_SCANNER) return "survey_scanner";
        if (menu.getType() == ModMenus.DEEP_SPACE_RELAY) return "deep_space_relay";
        if (menu.getType() == ModMenus.INTERSTELLAR_NAV_ARRAY) return "interstellar_nav_array";
        return null;
    }

    private String[] stage3Statuses() {
        if (STATUS_LISTS.containsKey(menu.getType())) return STATUS_LISTS.get(menu.getType());
        if (menu.getType() == ModMenus.WATER_EXTRACTOR) return com.starhaven.machine.WaterExtractorBlockEntity.STATUSES;
        if (menu.getType() == ModMenus.ATMOSPHERIC_PROCESSOR) return com.starhaven.machine.AtmosphericProcessorBlockEntity.STATUSES;
        if (menu.getType() == ModMenus.ASTEROID_DRILL) return com.starhaven.destination.AsteroidDrillBlockEntity.STATUSES;
        if (menu.getType() == ModMenus.METHANE_HARVESTER) return com.starhaven.destination.MethaneHarvesterBlockEntity.STATUSES;
        if (menu.getType() == ModMenus.ARC_FURNACE || menu.getType() == ModMenus.REGOLITH_PROCESSOR
            || menu.getType() == ModMenus.ATMOSPHERIC_COLLECTOR || menu.getType() == ModMenus.CRYO_CONDENSER) {
            return com.starhaven.industry.IndustryMachine.STATUSES;
        }
        if (menu.getType() == ModMenus.SURVEY_SCANNER) return com.starhaven.industry.SurveyScanner.STATUSES;
        if (menu.getType() == ModMenus.DEEP_SPACE_RELAY) return com.starhaven.capstone.DeepSpaceRelay.STATUSES;
        if (menu.getType() == ModMenus.INTERSTELLAR_NAV_ARRAY) return com.starhaven.capstone.InterstellarNavArray.STATUSES;
        return com.starhaven.machine.FuelCellBlockEntity.STATUSES;
    }

    /** Draws text shortened to the width; when shortened, hovering shows all of it. */
    private void fitTip(GuiGraphics g, String text, int x, int y, int width, int color) {
        String shown = UiTheme.fit(font, text, width);
        g.drawString(font, shown, x, y, color, false);
        if (!shown.equals(text)) clipped.add(new Object[]{x, y, width, text});
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        for (Object[] c : clipped) {
            int cx = (int) c[0], cy = (int) c[1], w = (int) c[2];
            if (mouseX >= cx && mouseX < cx + w && mouseY >= cy - 1 && mouseY < cy + 9) {
                g.renderTooltip(font, font.split(Component.literal((String) c[3]), 200), mouseX, mouseY);
                break;
            }
        }
    }
}
