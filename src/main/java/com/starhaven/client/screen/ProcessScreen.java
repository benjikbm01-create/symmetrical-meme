package com.starhaven.client.screen;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.ItemIcon;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.machine.CrystallizerBlockEntity;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.machine.ResearchStationBlockEntity;
import com.starhaven.registry.ModMenus;
import com.starhaven.science.Research;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * Every one-input machine (Stage 7 machine template, like the Oxygen Generator): what goes in (its slot, or where it
 * draws from, with the items it takes as icons) → a picture of the process → what comes out (its slot or what it makes),
 * then progress, power (what the grid gives against what it asks), the machine's own reading, the status in a sentence
 * with an icon + word chip, and the inventory. Research Station, Orbital Crystallizer, Water Extractor, Atmospheric
 * Processor, Fuel Cell, Asteroid Drill, Methane Harvester, Arc Furnace, Regolith Processor, Atmospheric Collector, Cryo
 * Condenser, Survey Scanner, Deep-Space Relay, Interstellar Nav Array, Deep Drill, Nebula Gas Collector, Horizon Array
 * and Deep Cryo Plant. Same menu, same slots and data as before.
 */
public class ProcessScreen extends MachineScreen<ProcessMenu> {

    private final boolean research;

    public ProcessScreen(ProcessMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, MachineSpecs.get(keyOf(menu)));
        this.research = menu.getType() == ModMenus.RESEARCH_STATION;
    }

    private static String keyOf(ProcessMenu menu) {
        if (menu.getType() == ModMenus.RESEARCH_STATION) return "research";
        if (menu.getType() == ModMenus.CRYSTALLIZER) return "crystallizer";
        String k = stage3Key(menu);
        return k == null ? "crystallizer" : k;
    }

    // ------------------------------------------------------------------ which machine (registries kept for the other packages)

    /**
     * Stage 6: process machines of the star-system packages register their text key and status list here from their
     * client entrypoint (e.g. the Deep Drill), instead of another branch below.
     */
    public static final java.util.Map<net.minecraft.world.inventory.MenuType<?>, String> KEYS = new java.util.HashMap<>();
    public static final java.util.Map<net.minecraft.world.inventory.MenuType<?>, String[]> STATUS_LISTS = new java.util.HashMap<>();

    @Override
    protected String key() {
        return keyOf(menu);
    }

    private static String stage3Key(ProcessMenu menu) {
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

    // ------------------------------------------------------------------ the machine's state (menu data)

    /** The status word the machine reports ("working", "no_power", ...). */
    @Override
    protected String status() {
        int s = menu.data(2);
        if (research) {
            var v = ResearchStationBlockEntity.Status.values();
            return v[Math.max(0, Math.min(v.length - 1, s))].name().toLowerCase(Locale.ROOT);
        }
        if (menu.getType() == ModMenus.CRYSTALLIZER) {
            var v = CrystallizerBlockEntity.Status.values();
            return v[Math.max(0, Math.min(v.length - 1, s))].name().toLowerCase(Locale.ROOT);
        }
        String[] st = stage3Statuses();
        return st[Math.max(0, Math.min(st.length - 1, s))];
    }

    @Override
    protected Component statusSentence() {
        String key = research ? "status.starhaven.research." : menu.getType() == ModMenus.CRYSTALLIZER ? "status.starhaven.crystallizer."
            : "status.starhaven." + key() + ".";
        return Component.translatable(key + status(), menu.data(5));
    }

    @Override
    protected double progress() {
        return menu.data(0) / (double) Math.max(1, menu.data(1));
    }

    @Override
    protected int gridGen() {
        return menu.data(3);
    }

    @Override
    protected int gridUse() {
        return menu.data(4);
    }

    @Override
    protected UiNode reading() {
        if (research) {
            return Flex.row(4, Icon.of("flask", UiColors.TEAL).align(Flex.Align.START), Text.of(() -> {
                int r = menu.data(5);
                if (r <= 0) return Component.translatable("screen.starhaven.research.help");
                Research res = Research.values()[Math.min(Research.values().length - 1, r - 1)];
                Component blocker = res.blocker(minecraft.player);
                return Component.translatable(K + "project", res.title(), blocker != null ? blocker
                    : Component.translatable("screen.starhaven.research.samples", res.samples));
            }).wrap().tone(() -> {
                int r = menu.data(5);
                if (r <= 0) return Tone.DIM;
                Research res = Research.values()[Math.min(Research.values().length - 1, r - 1)];
                return res.blocker(minecraft.player) != null ? Tone.WARN : Tone.NORMAL;
            }).grow(1));
        }
        String extra = "screen.starhaven." + key() + ".extra";
        if (!Language.getInstance().has(extra)) return null;
        return Flex.row(4, Icon.of("info", UiColors.TEAL).align(Flex.Align.START),
            Text.of(() -> Component.translatable(extra, n(menu.data(5)))).wrap().grow(1));
    }

}
