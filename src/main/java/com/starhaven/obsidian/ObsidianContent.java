package com.starhaven.obsidian;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.guide.Hints;
import com.starhaven.machine.ProcessMenu;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;

/**
 * Stage 6F: the Obsidian system — an orbit and three dangerous, industrially valuable worlds (Ferrus, Tempest,
 * Infernum). Registers the blocks, items, machines, terrain function, features, salvage sites and wildlife, and the
 * rules that belong to these worlds alone: arrival hints and advancements, Tempest's storms ({@link TempestStorms}),
 * Infernum's radiant heat ({@link InfernumHeat}), and lightning charging Lightning Harvesters wherever it strikes.
 * Called once from {@link Starhaven#onInitialize()}, after the Halcyon content and before the world ores.
 */
public final class ObsidianContent {

    public static BlockEntityType<DeepDrill> DEEP_DRILL_BE;
    public static BlockEntityType<LightningHarvester> LIGHTNING_HARVESTER_BE;
    public static BlockEntityType<StormCapacitor> STORM_CAPACITOR_BE;
    public static BlockEntityType<FissureTap> FISSURE_TAP_BE;
    public static MenuType<ProcessMenu> DEEP_DRILL_MENU;

    public static CreativeModeTab TAB;

    private ObsidianContent() {}

    public static void init() {
        ObsidianBlocks.init();
        ObsidianItems.init();
        // Infernite lines the fusion torch instead of Halcyon rhenium (a second Fusion Drive blueprint; same item and effect)
        com.starhaven.propulsion.PropulsionRecipes.registerThermalLining("upgrade_fusion_drive_infernite",
            () -> ObsidianItems.INFERNITE_INGOT, 3, "research_thermal_engineering");
        DEEP_DRILL_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("deep_drill"),
            BlockEntityType.Builder.of(DeepDrill::new, ObsidianBlocks.DEEP_DRILL).build(null));
        LIGHTNING_HARVESTER_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("lightning_harvester"),
            BlockEntityType.Builder.of(LightningHarvester::new, ObsidianBlocks.LIGHTNING_HARVESTER).build(null));
        STORM_CAPACITOR_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("storm_capacitor"),
            BlockEntityType.Builder.of(StormCapacitor::new, ObsidianBlocks.STORM_CAPACITOR).build(null));
        FISSURE_TAP_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("fissure_tap"),
            BlockEntityType.Builder.of(FissureTap::new, ObsidianBlocks.FISSURE_TAP).build(null));
        DEEP_DRILL_MENU = Registry.register(BuiltInRegistries.MENU, Starhaven.id("deep_drill"), new MenuType<>(
            (id, inv) -> new ProcessMenu(ObsidianContent.DEEP_DRILL_MENU, id, inv, 2, s -> false), FeatureFlags.VANILLA_SET));
        TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Starhaven.id("obsidian"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starhaven.obsidian"))
            .icon(() -> new ItemStack(ObsidianItems.STORM_CELL))
            .displayItems((params, out) -> ObsidianItems.TAB.forEach(out::accept))
            .build());
        ObsidianTerrain.init();
        ObsidianFeatures.init();
        ObsidianSpecies.register();

        CompostingChanceRegistry.INSTANCE.add(ObsidianItems.STORM_GRASS, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(ObsidianItems.ION_REED, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(ObsidianItems.RUSTCAP, 0.5f);
        CompostingChanceRegistry.INSTANCE.add(ObsidianItems.PYRE_CAP, 0.5f);

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> arrive(player, to));
        // any real lightning (Earth's storms too) that hits a harvester's rod charges it
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof LightningBolt bolt && !bolt.getTags().contains(TempestStorms.BOLT_TAG)) {
                level.getServer().execute(() -> LightningHarvester.strike(level, BlockPos.containing(bolt.position().subtract(0, 0.5, 0))));
            }
        });
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.dimension().equals(ObsidianPlanets.TEMPEST_KEY)) TempestStorms.tick(level);
            if (level.getGameTime() % 20 == 11 && level.dimension().equals(ObsidianPlanets.INFERNUM_KEY)) {
                for (ServerPlayer p : level.players()) InfernumHeat.tick(level, p);
            }
        });
        Starhaven.LOG.info("Obsidian system ready: {} blocks and items, {} species", ObsidianItems.TAB.size(), ObsidianSpecies.ALL.size());
    }

    /** Arrival in the Obsidian system: the world's hint and its advancement. */
    static void arrive(ServerPlayer player, ServerLevel to) {
        var dim = to.dimension();
        if (!ObsidianPlanets.isObsidian(dim)) return;
        String id = dim.location().getPath();
        Hints.show(player, "arrive_" + id);
        Milestones.award(player, "obsidian_arrival");
        if (!id.equals("obsidian_orbit")) Milestones.award(player, "obsidian_" + id);
    }

    /** Awards an advancement to the players within 16 blocks (machines that started working). */
    public static void awardNear(ServerLevel level, BlockPos pos, String id) {
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(16))) Milestones.award(p, id);
    }
}
