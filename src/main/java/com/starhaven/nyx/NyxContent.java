package com.starhaven.nyx;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.creature.AquaticCreature;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.FlyingCreature;
import com.starhaven.creature.LandCreature;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.guide.Hints;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Suits;
import com.starhaven.world.Planets;
import com.starhaven.world.WorldOres;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stage 6G: the Nyx system — Nyx orbit and three dark, cold worlds (Noctis, Glacius, Umbra). Registers the blocks,
 * items, machines, terrain, features, stations and wildlife, the Fabricator blueprints and scan targets, and the few
 * rules that belong to these worlds alone: arrival hints and advancements, Glacius' deep cold (without Thermal Lining
 * you freeze in the deep ice caves), Umbra's gravity wells ({@link GravityWells}). Called once from
 * {@link Starhaven#onInitialize()}, after the Halcyon content and before the world ores and creature spawning.
 */
public final class NyxContent {

    public static BlockEntityType<DeepCryoPlant> DEEP_CRYO_PLANT_BE;
    public static BlockEntityType<GravimetricGenerator> GRAVIMETRIC_GENERATOR_BE;
    public static BlockEntityType<GravityWells.CoreBlockEntity> GRAVITY_WELL_CORE_BE;
    public static MenuType<ProcessMenu> DEEP_CRYO_PLANT_MENU;
    public static CreativeModeTab TAB;

    // wildlife (entity types; see NyxSpecies)
    public static EntityType<FlyingCreature> LUMENFLY;
    public static EntityType<LandCreature> DUSKHORN;
    public static EntityType<LandCreature> GLOOMSTALKER;
    public static EntityType<FlyingCreature> NOCTURNE;
    public static EntityType<LandCreature> RIMEBACK;
    public static EntityType<FlyingCreature> ICEWISP;
    public static EntityType<FlyingCreature> VOIDSKATE;

    /** Research ids of the three worlds (samples from the Deep Survey stations). */
    public static final String NOCTIS_ECOLOGY = "research_noctis_ecology", GLACIAL_CRYOGEOLOGY = "research_glacial_cryogeology",
        UMBRA_GRAVIMETRY = "research_umbra_gravimetry";
    /** The charted route to Nyx (6D teaches it; Travel.routeResearch). */
    public static final String ROUTE = "research_route_nyx";

    /** Scan targets of the Nyx worlds (block discoveries, filed under their world in the PDA). */
    public static final List<Discovery> DISCOVERIES = List.of(
        new Discovery("noctis_lumicap", "noctis", NyxItems.LUMICAP, s -> s.is(NyxBlocks.LUMICAP) || s.is(NyxBlocks.LUMICAP_STEM)),
        new Discovery("noctis_starwort", "noctis", NyxItems.STARWORT, s -> s.is(NyxBlocks.STARWORT)),
        new Discovery("noctis_gloomwood", "noctis", NyxItems.GLOOMWOOD_LOG, s -> s.is(NyxBlocks.GLOOMWOOD_LOG) || s.is(NyxBlocks.GLOOMWOOD_CANOPY)),
        new Discovery("glacius_rime_crystal", "glacius", NyxItems.CRYO_CRYSTAL, s -> s.is(NyxBlocks.RIME_CRYSTAL)),
        new Discovery("glacius_deep_ice", "glacius", NyxItems.DEEP_ICE, s -> s.is(NyxBlocks.DEEP_ICE)),
        new Discovery("glacius_geothermal", "glacius", NyxItems.GEOTHERMAL_ROCK, s -> s.is(NyxBlocks.GEOTHERMAL_ROCK)),
        new Discovery("umbra_graviton", "umbra", NyxItems.GRAVITON_SHARD, s -> s.is(NyxBlocks.GRAVITON_CRYSTAL)),
        new Discovery("umbra_gravity_well", "umbra", NyxItems.GRAVITY_WELL_CORE, s -> s.is(NyxBlocks.GRAVITY_WELL_CORE)));

    private NyxContent() {}

    public static void init() {
        NyxBlocks.init();
        NyxItems.init();
        DEEP_CRYO_PLANT_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("deep_cryo_plant"),
            BlockEntityType.Builder.of(DeepCryoPlant::new, NyxBlocks.DEEP_CRYO_PLANT).build(null));
        GRAVIMETRIC_GENERATOR_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("gravimetric_generator"),
            BlockEntityType.Builder.of(GravimetricGenerator::new, NyxBlocks.GRAVIMETRIC_GENERATOR).build(null));
        GRAVITY_WELL_CORE_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("gravity_well_core"),
            BlockEntityType.Builder.of(GravityWells.CoreBlockEntity::new, NyxBlocks.GRAVITY_WELL_CORE).build(null));
        DEEP_CRYO_PLANT_MENU = Registry.register(BuiltInRegistries.MENU, Starhaven.id("deep_cryo_plant"), new MenuType<>(
            (id, inv) -> new ProcessMenu(NyxContent.DEEP_CRYO_PLANT_MENU, id, inv, 2, DeepCryoPlant::accepts), FeatureFlags.VANILLA_SET));
        TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Starhaven.id("nyx"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starhaven.nyx"))
            .icon(() -> new ItemStack(NyxItems.LUMICAP))
            .displayItems((params, out) -> {
                for (Item item : NyxItems.TAB) {
                    out.accept(item);
                    for (WorldOres.Ore ore : WorldOres.ORES) if (ore.host().asItem() == item && WorldOres.ownTab(ore)) out.accept(ore.item());
                }
            })
            .build());
        NyxTerrain.init();
        NyxFeatures.init();
        LUMENFLY = Creatures.registerFlying(NyxSpecies.LUMENFLY);
        DUSKHORN = Creatures.registerLand(NyxSpecies.DUSKHORN);
        GLOOMSTALKER = Creatures.registerLand(NyxSpecies.GLOOMSTALKER);
        NOCTURNE = Creatures.registerFlying(NyxSpecies.NOCTURNE);
        RIMEBACK = Creatures.registerLand(NyxSpecies.RIMEBACK);
        ICEWISP = Creatures.registerFlying(NyxSpecies.ICEWISP);
        VOIDSKATE = Creatures.registerFlying(NyxSpecies.VOIDSKATE);

        FuelRegistry.INSTANCE.add(NyxItems.GLOOMWOOD_LOG, 300);
        FuelRegistry.INSTANCE.add(NyxItems.GLOOMWOOD_PLANKS, 300);
        FlammableBlockRegistry.getDefaultInstance().add(NyxBlocks.GLOOMWOOD_LOG, 5, 5);
        FlammableBlockRegistry.getDefaultInstance().add(NyxBlocks.GLOOMWOOD_PLANKS, 5, 20);
        FlammableBlockRegistry.getDefaultInstance().add(NyxBlocks.GLOOMWOOD_CANOPY, 30, 60);
        CompostingChanceRegistry.INSTANCE.add(NyxItems.LUMENFERN, 0.5f);
        CompostingChanceRegistry.INSTANCE.add(NyxItems.VEILGRASS, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(NyxItems.GLOOMWOOD_CANOPY, 0.3f);

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> Planets.of(to.dimension())
            .filter(p -> p.system().equals("nyx")).ifPresent(p -> arrive(player, p.id())));
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.getGameTime() % 20 != 11) return;
            var planet = Planets.of(level.dimension()).orElse(null);
            if (planet == null || !planet.system().equals("nyx")) return;
            for (ServerPlayer p : level.players()) {
                if (level.dimension().equals(Planets.GLACIUS_KEY)) deepCold(level, p);
                if (level.getGameTime() % 200 == 11) survey(p);
            }
        });
        Starhaven.LOG.info("Nyx system ready: {} blocks and items", NyxItems.TAB.size());
    }

    static void arrive(ServerPlayer player, String id) {
        Hints.show(player, "arrive_" + id);
        Milestones.award(player, id.equals("nyx_orbit") ? "nyx" : id);
        if (!id.equals("nyx_orbit")) Milestones.award(player, "nyx");
    }

    /** All three Nyx research projects done: the system's survey advancement. */
    static void survey(ServerPlayer p) {
        if (Discoveries.knows(p, NOCTIS_ECOLOGY) && Discoveries.knows(p, GLACIAL_CRYOGEOLOGY) && Discoveries.knows(p, UMBRA_GRAVIMETRY)) {
            Milestones.award(p, "nyx_survey");
        }
    }

    // ------------------------------------------------------------------ Glacius: the deep cold

    /** Seconds each player has spent exposed to the deep cold (memory only). */
    private static final Map<UUID, Integer> EXPOSED = new ConcurrentHashMap<>();
    /** Grace before the deep cold starts to hurt, then 1 damage every {@value #COLD_PERIOD} s. */
    public static final int COLD_GRACE = 10, COLD_PERIOD = 4;

    /** Whether a spot is in Glacius' deep cold for a person: at or below the deep-cold line, under rock or ice. */
    public static boolean deepColdAt(ServerLevel level, BlockPos eye) {
        return level.dimension().equals(Planets.GLACIUS_KEY) && eye.getY() <= DeepCryoPlant.DEEP_COLD_Y && !level.canSeeSky(eye);
    }

    /** Called once a second for players on Glacius: without Thermal Lining the deep ice caves freeze you. */
    static void deepCold(ServerLevel level, ServerPlayer p) {
        BlockPos eye = BlockPos.containing(p.getEyePosition());
        boolean exposed = !p.isCreative() && !p.isSpectator() && p.getVehicle() == null && deepColdAt(level, eye)
            && HabitatManager.get(level).interiorAt(eye) == null && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, eye) < 12;
        if (!exposed || Suits.has(p, Suits.THERMAL_LINING)) {
            EXPOSED.remove(p.getUUID());
            return;
        }
        int s = EXPOSED.merge(p.getUUID(), 1, Integer::sum);
        p.setTicksFrozen(Math.min(p.getTicksRequiredToFreeze(), 40 + s * 12));
        if (s == 1 || s % 15 == 0) {
            p.displayClientMessage(Component.translatable("message.starhaven.deep_cold").withStyle(ChatFormatting.AQUA), true);
        }
        Hints.show(p, "glacius_deep_cold");
        if (s > COLD_GRACE && (s - COLD_GRACE) % COLD_PERIOD == 0) p.hurt(p.damageSources().freeze(), 1.0f);
    }

    // ------------------------------------------------------------------ Fabricator blueprints

    private static Part p(Item item, int count) {
        return Part.of(item, count);
    }

    private static FabricatorRecipe r(String id, Category c, Item result, int count, String research, Part... parts) {
        return new FabricatorRecipe(id, c, result, count, List.of(parts), research);
    }

    /**
     * What the Nyx materials make now (FabricatorRecipes appends these). Their intended Stage 6 uses are documented in
     * docs/STAGE6_NYX.md: biolenses for observatories, cryogenic cores for advanced/interstellar drive cooling, graviton
     * lattice for interstellar drive components.
     */
    public static List<FabricatorRecipe> fabricatorRecipes() {
        List<FabricatorRecipe> out = new ArrayList<>();
        // Noctis Ecology: optics and light
        out.add(r("biolens", Category.ELECTRONICS, NyxItems.BIOLENS, 1, NOCTIS_ECOLOGY,
            p(NyxItems.PHOTOPHORE_EXTRACT, 2), p(NyxItems.BIOLUME_GEL, 2), p(Items.GLASS, 2), p(ModItems.CIRCUIT_BOARD, 1)));
        out.add(r("biolume_lamp_bulk", Category.HABITAT, NyxItems.BIOLUME_LAMP, 8, NOCTIS_ECOLOGY,
            p(NyxItems.BIOLUME_GEL, 6), p(Items.GLASS, 4), p(Items.IRON_INGOT, 1)));
        out.add(r("suit_helmet_lamp_bio", Category.EQUIPMENT, ModItems.SUIT_HELMET_LAMP, 1, NOCTIS_ECOLOGY,
            p(NyxItems.BIOLENS, 1), p(NyxItems.BIOLUME_GEL, 2), p(Items.IRON_INGOT, 2)));
        out.add(r("telescope_biolens", Category.SPACECRAFT, ModItems.TELESCOPE, 1, NOCTIS_ECOLOGY,
            p(NyxItems.BIOLENS, 2), p(Items.IRON_INGOT, 4), p(Items.COPPER_INGOT, 2)));
        // Glacial Cryogeology: cooling
        out.add(r("deep_cryo_plant", Category.ELECTRONICS, NyxItems.DEEP_CRYO_PLANT, 1, GLACIAL_CRYOGEOLOGY,
            p(ModItems.TITANIUM_INGOT, 6), p(NyxItems.CRYO_CRYSTAL, 4), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 3)));
        out.add(r("suit_thermal_lining_cryo", Category.EQUIPMENT, ModItems.SUIT_THERMAL_LINING, 1, GLACIAL_CRYOGEOLOGY,
            p(NyxItems.CRYO_CRYSTAL, 3), p(Items.WHITE_WOOL, 2), p(Items.COPPER_INGOT, 2)));
        out.add(r("habitat_insulation_cryo", Category.HABITAT, ModItems.HABITAT_INSULATION, 4, GLACIAL_CRYOGEOLOGY,
            p(NyxItems.CRYO_CRYSTAL, 2), p(ModItems.STRUCTURAL_PANEL, 2)));
        out.add(r("upgrade_interstellar_drive_cryo", Category.SPACECRAFT, ModItems.UPGRADE_INTERSTELLAR_DRIVE, 1, GLACIAL_CRYOGEOLOGY,
            p(NyxItems.CRYOGENIC_CORE, 2), p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.ENERGY_CELL, 4), p(ModItems.IRIDIUM_INGOT, 4),
            p(ModItems.ROCKET_ENGINE, 2)));
        // Umbra Gravimetry: gravity instruments and propulsion
        out.add(r("gravimeter", Category.TOOLS, NyxItems.GRAVIMETER, 1, UMBRA_GRAVIMETRY,
            p(NyxItems.GRAVITON_SHARD, 2), p(Items.COPPER_INGOT, 3), p(Items.REDSTONE, 2), p(Items.GLASS_PANE, 1)));
        out.add(r("gravimetric_generator", Category.ELECTRONICS, NyxItems.GRAVIMETRIC_GENERATOR, 1, UMBRA_GRAVIMETRY,
            p(NyxItems.GRAVITON_SHARD, 4), p(ModItems.TITANIUM_INGOT, 4), p(Items.COPPER_INGOT, 6), p(ModItems.CIRCUIT_BOARD, 2)));
        out.add(r("graviton_lattice", Category.SPACECRAFT, NyxItems.GRAVITON_LATTICE, 1, UMBRA_GRAVIMETRY,
            p(NyxItems.GRAVITON_SHARD, 4), p(ModItems.SUPERCONDUCTOR, 2), p(Items.DIAMOND, 1)));
        out.add(r("upgrade_ion_drive_graviton", Category.SPACECRAFT, ModItems.UPGRADE_ION_DRIVE, 1, UMBRA_GRAVIMETRY,
            p(NyxItems.GRAVITON_LATTICE, 1), p(ModItems.ENERGY_CELL, 2), p(ModItems.ROCKET_ENGINE, 1), p(ModItems.CIRCUIT_BOARD, 2)));
        return out;
    }
}
