package com.starhaven.halcyon;

import com.starhaven.Starhaven;
import com.starhaven.guide.Hints;
import com.starhaven.industry.EnvironmentGenerator;
import com.starhaven.registry.ModItems;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Stage 5D: the Halcyon system — Halcyon orbit and four worlds (Viridia, Neridia, Aetheris, Vulkar). Registers the
 * blocks, items, Tidal Generator, terrain functions, features and probe sites, and the few rules that belong to these
 * worlds alone: arrival hints, Viridia's spore hollows (mildly allergenic without a helmet) and Aetheris' drop.
 * Called once from {@link Starhaven#onInitialize()}.
 */
public final class HalcyonContent {

    public static BlockEntityType<EnvironmentGenerator> TIDAL_GENERATOR_BE;

    public static CreativeModeTab TAB;

    private HalcyonContent() {}

    public static void init() {
        HalcyonBlocks.init();
        HalcyonItems.init();
        TIDAL_GENERATOR_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("tidal_generator"),
            BlockEntityType.Builder.of(EnvironmentGenerator::tidal, HalcyonBlocks.TIDAL_GENERATOR).build(null));
        TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Starhaven.id("halcyon"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starhaven.halcyon"))
            .icon(() -> new ItemStack(HalcyonItems.GLOWFROND))
            .displayItems((params, out) -> HalcyonItems.TAB.forEach(out::accept))
            .build());
        HalcyonTerrain.init();
        HalcyonFeatures.init();

        // fibre and wood behave like their Earth counterparts
        FuelRegistry.INSTANCE.add(HalcyonItems.SPIRECANE, 100);
        FuelRegistry.INSTANCE.add(HalcyonItems.SPOREWOOD, 300);
        FuelRegistry.INSTANCE.add(HalcyonItems.HALCYON_PLANKS, 300);
        FlammableBlockRegistry.getDefaultInstance().add(HalcyonBlocks.SPOREWOOD, 5, 5);
        FlammableBlockRegistry.getDefaultInstance().add(HalcyonBlocks.HALCYON_PLANKS, 5, 20);
        CompostingChanceRegistry.INSTANCE.add(HalcyonItems.SUNPOD_SEEDS, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(HalcyonItems.THREADLEAF_SEEDS, 0.3f);
        CompostingChanceRegistry.INSTANCE.add(HalcyonItems.SUNPOD, 0.65f);
        CompostingChanceRegistry.INSTANCE.add(HalcyonItems.GLOWFROND, 0.5f);

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> {
            Planets.of(to.dimension()).filter(p -> p.system().equals(Planets.HALCYON)).ifPresent(p -> Hints.show(player, "arrive_" + p.id()));
        });
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.getGameTime() % 20 != 7) return;
            if (level.dimension().equals(Planets.VIRIDIA_KEY)) for (ServerPlayer p : level.players()) spores(level, p);
            if (level.dimension().equals(Planets.AETHERIS_KEY)) for (ServerPlayer p : level.players()) drop(p);
        });
        Starhaven.LOG.info("Halcyon system ready: {} blocks and items", HalcyonItems.TAB.size());
    }

    /** Whether a player stands in Viridia's spore hollows (the biome), where the sporebells shed clouds of spores. */
    public static boolean inSporeHollows(ServerLevel level, ServerPlayer p) {
        return level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().getPath().equals("viridia_spore_hollows")).orElse(false);
    }

    /** The spores are harmless but allergenic: without a closed helmet you sneeze and feel weak for a few seconds. */
    static void spores(ServerLevel level, ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || p.getVehicle() != null || !inSporeHollows(level, p)) return;
        if (com.starhaven.survival.Suits.isSuitPiece(p.getItemBySlot(EquipmentSlot.HEAD), EquipmentSlot.HEAD)) return;
        if (level.random.nextInt(6) != 0) return;
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0, true, true));
        p.displayClientMessage(Component.translatable("message.starhaven.spores").withStyle(ChatFormatting.GOLD), true);
        Hints.show(p, "viridia_spores");
    }

    /** Aetheris: under the islands there is nothing but cloud and a long fall. Warn the first time someone drops. */
    static void drop(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || p.onGround() || p.getVehicle() != null) return;
        if (p.getY() < 60 && p.getDeltaMovement().y < -0.3) {
            p.displayClientMessage(Component.translatable("message.starhaven.aetheris_falling").withStyle(ChatFormatting.RED), true);
            Hints.show(p, "aetheris_void");
        }
    }
}
