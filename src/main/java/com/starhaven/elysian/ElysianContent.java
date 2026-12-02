package com.starhaven.elysian;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.guide.Hints;
import com.starhaven.industry.EnvironmentGenerator;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Stage 6E: the Elysian system — Elysian orbit and three living worlds (Zephyria, Aurora, Pelagia). Registers the
 * blocks, items, the Updraft Turbine and Wave Generator, terrain functions, features, Pathfinder sites and wildlife,
 * and the few rules that belong to these worlds alone: arrival hints and milestones, and Zephyria's long drops.
 * Tideblooms' stings live in their block ({@link ElysianFlora.Stinging}). Called once from
 * {@link Starhaven#onInitialize()}.
 */
public final class ElysianContent {

    public static final String SYSTEM = "elysian";

    public static BlockEntityType<EnvironmentGenerator> UPDRAFT_TURBINE_BE;
    public static BlockEntityType<EnvironmentGenerator> WAVE_GENERATOR_BE;

    public static CreativeModeTab TAB;

    private ElysianContent() {}

    public static void init() {
        ElysianBlocks.init();
        ElysianItems.init();
        UPDRAFT_TURBINE_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("updraft_turbine"),
            BlockEntityType.Builder.of(EnvironmentGenerator::updraft, ElysianBlocks.UPDRAFT_TURBINE).build(null));
        WAVE_GENERATOR_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("wave_generator"),
            BlockEntityType.Builder.of(EnvironmentGenerator::wave, ElysianBlocks.WAVE_GENERATOR).build(null));
        TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Starhaven.id("elysian"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starhaven.elysian"))
            .icon(() -> new ItemStack(ElysianItems.LUMEN_FERN))
            .displayItems((params, out) -> ElysianItems.TAB.forEach(out::accept))
            .build());
        ElysianTerrain.init();
        ElysianFeatures.init();
        ElysianCreatures.init();

        // woods and fibres behave like their Earth counterparts
        for (var wood : new net.minecraft.world.level.block.Block[]{ElysianBlocks.CLOUDWOOD, ElysianBlocks.GLOWWOOD, ElysianBlocks.SPIRALPALM}) {
            FuelRegistry.INSTANCE.add(wood, 300);
            FlammableBlockRegistry.getDefaultInstance().add(wood, 5, 5);
        }
        for (var planks : new net.minecraft.world.level.block.Block[]{ElysianBlocks.CLOUDWOOD_PLANKS, ElysianBlocks.GLOWWOOD_PLANKS}) {
            FuelRegistry.INSTANCE.add(planks, 300);
            FlammableBlockRegistry.getDefaultInstance().add(planks, 5, 20);
        }
        for (var leaves : new net.minecraft.world.level.block.Block[]{ElysianBlocks.PLUME_LEAVES, ElysianBlocks.GLOWWOOD_LEAVES,
                ElysianBlocks.DUSKBLOOM_LEAVES, ElysianBlocks.SPIRALPALM_FRONDS}) {
            FlammableBlockRegistry.getDefaultInstance().add(leaves, 30, 60);
            CompostingChanceRegistry.INSTANCE.add(leaves, 0.3f);
        }
        for (var seed : new net.minecraft.world.level.ItemLike[]{ElysianItems.GOSSAMER_SEEDS, ElysianItems.VITALIS_SEEDS, ElysianItems.SWEETGLOW_SEEDS,
                ElysianItems.SEAGRAPE_CUTTING}) {
            CompostingChanceRegistry.INSTANCE.add(seed, 0.3f);
        }
        CompostingChanceRegistry.INSTANCE.add(ElysianItems.SEAGRAPE, 0.5f);
        CompostingChanceRegistry.INSTANCE.add(ElysianItems.SWEETGLOW_BERRY, 0.5f);
        CompostingChanceRegistry.INSTANCE.add(ElysianItems.PRISM_GRASS, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(ElysianItems.ZEPHYR_GRASS, 0.3f);

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> arrive(player, to));
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.getGameTime() % 20 != 11) return;
            if (level.dimension().equals(Planets.ZEPHYRIA_KEY)) for (ServerPlayer p : level.players()) drop(p);
        });
        Starhaven.LOG.info("Elysian system ready: {} blocks and items, {} species", ElysianItems.TAB.size(), ElysianCreatures.ALL.size());
    }

    /** Arrival: the world's hint (once) and its milestone. */
    public static void arrive(ServerPlayer player, ServerLevel to) {
        Planets.of(to.dimension()).filter(p -> p.system().equals(SYSTEM)).ifPresent(p -> {
            Hints.show(player, "arrive_" + p.id());
            Milestones.award(player, "elysian");
            if (!p.orbit()) Milestones.award(player, p.id());
        });
    }

    /** Zephyria: the drops between the levels are long. Warn the first time someone is falling far. */
    static void drop(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || p.onGround() || p.getVehicle() != null || p.isInWater()) return;
        if (p.fallDistance > 10 && !p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)) {
            p.displayClientMessage(Component.translatable("message.starhaven.zephyria_falling").withStyle(ChatFormatting.RED), true);
            Hints.show(p, "zephyria_drop");
        }
    }
}
