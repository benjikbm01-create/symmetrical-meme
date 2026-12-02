package com.starhaven.deepspace;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.deepspace.DeepSpacePlaces.Place;
import com.starhaven.discovery.Discoveries;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.galaxy.SurveyTarget;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.guide.Hints;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 6H, Deep Space: places in open space worth the journey — two derelict ships in the Sun's outer belt, the seed ark
 * Amaranth at Elysian, the abandoned Threshold Station at Halcyon, the Ember Nebula beside Obsidian and the black hole
 * Erebus beside Nyx — found by Deep-Space Observatory surveys (anomaly targets), each with its own reason to go
 * (salvage, research samples, nebular gas, the long observation of Erebus) and four scientific anomalies. Registers the
 * blocks, items, machines, survey targets and the place rules (arrival, the tether anchors of the sites, Erebus' tidal
 * zone). Called once from {@link Starhaven#onInitialize()}, after the Nyx content.
 */
public final class DeepSpaceContent {

    public static BlockEntityType<Emitter> EMITTER_BE;
    public static BlockEntityType<NebulaCollector> NEBULA_GAS_COLLECTOR_BE;
    public static BlockEntityType<HorizonArray> HORIZON_ARRAY_BE;
    public static MenuType<ProcessMenu> NEBULA_GAS_COLLECTOR_MENU;
    public static MenuType<ProcessMenu> HORIZON_ARRAY_MENU;
    public static CreativeModeTab TAB;

    /** Research ids (science.Research): the samples of the sites, the gas and the observation. */
    public static final String DERELICT_SALVAGE = "research_derelict_salvage", STATION_ARCHIVES = "research_station_archives",
        ARK_GENETICS = "research_ark_genetics", NEBULAR_CHEMISTRY = "research_nebular_chemistry",
        SINGULARITY_PHYSICS = "research_singularity_physics";

    /** Survey lengths at capstone.time_percent 100. */
    public static final int SURVEY_SHORT = 10 * 60 * 20, SURVEY_MID = 12 * 60 * 20, SURVEY_LONG = 20 * 60 * 20;

    /** Within this many blocks of a site's box a spacewalker counts as anchored (the suit tether lets them be). */
    public static final int ANCHOR_RANGE = 64;

    public static SurveyTarget DERELICT_SURVEY, STATION_SURVEY, ARK_SURVEY, NEBULA_SURVEY, EREBUS_SURVEY;

    private DeepSpaceContent() {}

    public static void init() {
        DeepSpaceBlocks.init();
        DeepSpaceItems.init();
        EMITTER_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("deep_space_emitter"),
            BlockEntityType.Builder.of(Emitter::new, DeepSpaceBlocks.HULL_BREACH, DeepSpaceBlocks.LEAKING_REACTOR_CORE, DeepSpaceBlocks.ARC_CONDUIT,
                DeepSpaceBlocks.GRAVITY_EDDY, DeepSpaceBlocks.PLASMA_LATTICE, DeepSpaceBlocks.SIGNAL_SOURCE, DeepSpaceBlocks.STRANGE_OBJECT).build(null));
        NEBULA_GAS_COLLECTOR_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("nebula_gas_collector"),
            BlockEntityType.Builder.of(NebulaCollector::new, DeepSpaceBlocks.NEBULA_GAS_COLLECTOR).build(null));
        HORIZON_ARRAY_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("horizon_array"),
            BlockEntityType.Builder.of(HorizonArray::new, DeepSpaceBlocks.HORIZON_ARRAY).build(null));
        NEBULA_GAS_COLLECTOR_MENU = Registry.register(BuiltInRegistries.MENU, Starhaven.id("nebula_gas_collector"), new MenuType<>(
            (id, inv) -> new ProcessMenu(DeepSpaceContent.NEBULA_GAS_COLLECTOR_MENU, id, inv, 2, NebulaCollector::accepts), FeatureFlags.VANILLA_SET));
        HORIZON_ARRAY_MENU = Registry.register(BuiltInRegistries.MENU, Starhaven.id("horizon_array"), new MenuType<>(
            (id, inv) -> new ProcessMenu(DeepSpaceContent.HORIZON_ARRAY_MENU, id, inv, 2, HorizonArray::accepts), FeatureFlags.VANILLA_SET));
        TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Starhaven.id("deep_space"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starhaven.deep_space"))
            .icon(() -> new ItemStack(DeepSpaceItems.FLIGHT_RECORDER))
            .displayItems((params, out) -> DeepSpaceItems.TAB.forEach(out::accept))
            .build());
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("deep_space_site"), new DeepSpaceSites.SiteFeature());
        surveys();

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> arrive(player, to));
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.getGameTime() % 10 != 3) return;
            Place place = Place.of(level.dimension());
            if (place == null) return;
            boolean second = level.getGameTime() % 20 == 13;
            for (ServerPlayer p : level.players()) {
                if (place == Place.EREBUS) TidalZone.tick(level, p, second);
                if (level.getGameTime() % 100 == 3) progress(p);
            }
        });
        Starhaven.LOG.info("Deep space ready: {} places, {} sites, {} blocks and items, {} survey targets", DeepSpacePlaces.ALL.size(),
            DeepSpaceSites.ALL.size(), DeepSpaceItems.TAB.size(), SurveyTargets.all().size());
    }

    // ------------------------------------------------------------------ discovery: observatory surveys

    private static SurveyTarget.Part part(java.util.function.Supplier<Item> item, int n) {
        return new SurveyTarget.Part(item, n);
    }

    /**
     * The anomaly surveys of the Deep-Space Observatory, one per place (survey id = place id), in a chain with no luck and
     * no circularity: the faint echoes in the outer belt need nothing but the observatory; the flight recorders found
     * there point to Threshold Station; its archive points to the ark and the nebula; the signal decoded at the station
     * points to Erebus, whose survey is calibrated with nebular gas.
     */
    static void surveys() {
        DERELICT_SURVEY = SurveyTargets.register(new SurveyTarget("derelict_field", SurveyTarget.Kind.ANOMALY, "sol",
            Place.DERELICT_FIELD.research(), SURVEY_SHORT, List.of(part(() -> ModItems.PHOTONIC_CRYSTAL, 2)), List.of(),
            "survey.starhaven.needs.derelict_field"));
        STATION_SURVEY = SurveyTargets.register(new SurveyTarget("abandoned_station", SurveyTarget.Kind.ANOMALY, "halcyon",
            Place.ABANDONED_STATION.research(), SURVEY_MID, List.of(part(() -> DeepSpaceItems.FLIGHT_RECORDER, 1)), List.of(DERELICT_SALVAGE),
            "survey.starhaven.needs.abandoned_station"));
        ARK_SURVEY = SurveyTargets.register(new SurveyTarget("elysian_derelict", SurveyTarget.Kind.ANOMALY, "elysian",
            Place.ELYSIAN_DERELICT.research(), SURVEY_MID, List.of(part(() -> DeepSpaceItems.STATION_ARCHIVE, 1)), List.of(STATION_ARCHIVES),
            "survey.starhaven.needs.elysian_derelict"));
        NEBULA_SURVEY = SurveyTargets.register(new SurveyTarget("ember_nebula", SurveyTarget.Kind.ANOMALY, "obsidian",
            Place.EMBER_NEBULA.research(), SURVEY_MID, List.of(part(() -> ModItems.PHOTONIC_CRYSTAL, 2), part(() -> ModItems.SUPERCONDUCTOR, 1)),
            List.of(STATION_ARCHIVES), "survey.starhaven.needs.ember_nebula"));
        EREBUS_SURVEY = SurveyTargets.register(new SurveyTarget("erebus_black_hole", SurveyTarget.Kind.ANOMALY, "nyx",
            Place.EREBUS.research(), SURVEY_LONG, List.of(part(() -> DeepSpaceItems.NEBULAR_GAS, 2)), List.of(Anomalies.SIGNAL),
            "survey.starhaven.needs.erebus_black_hole"));
    }

    /** Called by the observatory when a player learns an anomaly survey (Stage 6H hook in DeepSpaceObservatory.teach). */
    public static void surveyed(ServerPlayer p, SurveyTarget t) {
        Milestones.award(p, "deep_space");
        Hints.show(p, "deep_space_survey");
    }

    // ------------------------------------------------------------------ the places

    static void arrive(ServerPlayer player, ServerLevel to) {
        Place place = Place.of(to.dimension());
        if (place == null) return;
        Hints.show(player, "arrive_" + place.id());
        Milestones.award(player, place.advancement);
        Milestones.award(player, "deep_space");
        Discoveries.unlock(player, place.research());     // you found it: the place stays in your lists
    }

    /** Advancements that depend on what a player has gathered (checked every 5 s at the places). */
    static void progress(ServerPlayer p) {
        int scanned = 0;
        for (var d : Anomalies.DISCOVERIES) if (Discoveries.knows(p, d.id())) scanned++;
        if (scanned == Anomalies.DISCOVERIES.size()) Milestones.award(p, "deep_space_anomalies");
    }

    /** Stage 6H tether hook: a spacewalker near a deep-space site is anchored to it (the suit tether does not reel them in). */
    public static boolean anchored(ServerPlayer player) {
        Place place = Place.of(player.level().dimension());
        if (place == null) return false;
        return DeepSpaceSites.nearSite(place, player.serverLevel().getSeed(), player.blockPosition(), ANCHOR_RANGE);
    }

    /** Stage 6H Odyssey hook: where an Odyssey parks at a deep-space place (near the sites), else the default point. */
    public static Vec3 arrivalPoint(ServerLevel level, Vec3 normal) {
        return Place.of(level.dimension()) == null ? normal : Vec3.atBottomCenterOf(DeepSpaceSites.ARRIVAL);
    }

    // ------------------------------------------------------------------ Fabricator blueprints

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static FabricatorRecipe r(String id, Category c, Item result, int count, String research, Part... parts) {
        return new FabricatorRecipe(id, c, result, count, List.of(parts), research);
    }

    /**
     * What deep space teaches (FabricatorRecipes appends these). Salvage and archives make the deep places' machines and
     * cheaper parts; the gas and the observation lead to the late propulsion research (Singularity Physics also gates
     * the Propulsion workstream's late drive: docs/STAGE6_DEEPSPACE.md).
     */
    public static List<FabricatorRecipe> fabricatorRecipes() {
        List<FabricatorRecipe> out = new ArrayList<>();
        // Derelict Salvage (the flight recorders)
        out.add(r("energy_cell_salvage", Category.ELECTRONICS, ModItems.ENERGY_CELL, 1, DERELICT_SALVAGE,
            p(ModItems.SALVAGED_COMPONENTS, 4), p(ModItems.CONDUCTIVE_ALLOY, 1), p(Items.REDSTONE, 2)));
        out.add(r("upgrade_fuel_pod_salvage", Category.SPACECRAFT, ModItems.UPGRADE_FUEL_POD, 1, DERELICT_SALVAGE,
            p(ModItems.SALVAGED_COMPONENTS, 6), p(ModItems.TITANIUM_INGOT, 2), p(Items.IRON_INGOT, 4)));
        out.add(r("station_kit_salvage", Category.SPACECRAFT, ModItems.STATION_KIT, 1, DERELICT_SALVAGE,
            p(ModItems.SALVAGED_COMPONENTS, 10), p(ModItems.STRUCTURAL_PANEL, 6), p(ModItems.CIRCUIT_BOARD, 2)));
        // Station Archives: the instruments of deep space
        out.add(r("nebula_gas_collector", Category.ELECTRONICS, DeepSpaceItems.NEBULA_GAS_COLLECTOR, 1, STATION_ARCHIVES,
            p(ModItems.TITANIUM_INGOT, 6), p(ModItems.SUPERCONDUCTOR, 2), p(ModItems.FUEL_TANK, 1), p(ModItems.CIRCUIT_BOARD, 3)));
        out.add(r("horizon_array", Category.SPACECRAFT, DeepSpaceItems.HORIZON_ARRAY, 1, STATION_ARCHIVES,
            p(ModItems.PHOTONIC_CRYSTAL, 4), p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.TITANIUM_INGOT, 8), p(ModItems.CIRCUIT_BOARD, 6)));
        out.add(r("suit_radiation_shielding_archive", Category.EQUIPMENT, ModItems.SUIT_RADIATION_SHIELDING, 1, STATION_ARCHIVES,
            p(ModItems.SALVAGED_COMPONENTS, 4), p(ModItems.TITANIUM_INGOT, 2), p(Items.IRON_INGOT, 2)));
        // Ark Genetics: food from the seed vault
        out.add(r("hydroponic_tray_ark", Category.HABITAT, ModItems.HYDROPONIC_TRAY, 2, ARK_GENETICS,
            p(ModItems.STRUCTURAL_PANEL, 2), p(Items.GLASS, 2), p(Items.BONE_MEAL, 4)));
        out.add(r("space_ration_ark", Category.SURVIVAL, ModItems.SPACE_RATION, 4, ARK_GENETICS,
            p(Items.WHEAT, 3), p(Items.BEETROOT, 2), p(Items.CARROT, 1)));
        // Nebular Chemistry
        out.add(r("energy_cell_nebular", Category.ELECTRONICS, ModItems.ENERGY_CELL, 2, NEBULAR_CHEMISTRY,
            p(DeepSpaceItems.NEBULAR_GAS, 1), p(ModItems.BATTERY, 1), p(ModItems.CONDUCTIVE_ALLOY, 1)));
        // anomalies (scanner discoveries)
        out.add(r("upgrade_efficient_engine_eddy", Category.SPACECRAFT, ModItems.UPGRADE_EFFICIENT_ENGINE, 1, "anomaly_gravity_eddy",
            p(ModItems.SALVAGED_COMPONENTS, 4), p(ModItems.TITANIUM_INGOT, 2), p(ModItems.ROCKET_ENGINE, 1)));
        out.add(r("superconductor_plasma", Category.ELECTRONICS, ModItems.SUPERCONDUCTOR, 3, "anomaly_plasma_lattice",
            p(DeepSpaceItems.NEBULAR_GAS, 1), p(ModItems.CONDUCTIVE_ALLOY, 2)));
        out.add(r("photonic_crystal_object", Category.ELECTRONICS, ModItems.PHOTONIC_CRYSTAL, 1, "anomaly_strange_object",
            p(Items.QUARTZ, 2), p(Items.AMETHYST_SHARD, 2), p(Items.GLOWSTONE_DUST, 1)));
        // Singularity Physics: the late drive work
        out.add(r("upgrade_interstellar_drive_singularity", Category.SPACECRAFT, ModItems.UPGRADE_INTERSTELLAR_DRIVE, 1, SINGULARITY_PHYSICS,
            p(ModItems.SUPERCONDUCTOR, 4), p(DeepSpaceItems.NEBULAR_GAS, 2), p(ModItems.IRIDIUM_INGOT, 2), p(ModItems.ROCKET_ENGINE, 1)));
        out.add(r("upgrade_ion_drive_singularity", Category.SPACECRAFT, ModItems.UPGRADE_ION_DRIVE, 1, SINGULARITY_PHYSICS,
            p(ModItems.SUPERCONDUCTOR, 2), p(DeepSpaceItems.NEBULAR_GAS, 1), p(ModItems.ROCKET_ENGINE, 1)));
        return out;
    }

    /** Discovery: the place a block position is in, for tests ("is this site near?"). */
    public static boolean nearSite(ServerLevel level, BlockPos pos, int margin) {
        Place place = Place.of(level.dimension());
        return place != null && DeepSpaceSites.nearSite(place, level.getSeed(), pos, margin);
    }
}
