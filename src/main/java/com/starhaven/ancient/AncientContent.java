package com.starhaven.ancient;

import com.starhaven.Starhaven;
import com.starhaven.ancient.block.CofferBlock;
import com.starhaven.ancient.block.GuardianCoreBlockEntity;
import com.starhaven.ancient.block.MechanismBlockEntity;
import com.starhaven.ancient.block.ReliquaryBlock;
import com.starhaven.ancient.block.TrapBlocks;
import com.starhaven.ancient.entity.AncientBolt;
import com.starhaven.ancient.entity.BastionEngine;
import com.starhaven.ancient.entity.GyreWarden;
import com.starhaven.ancient.entity.Hollowmaw;
import com.starhaven.ancient.entity.Sentinel;
import com.starhaven.ancient.ruin.RuinDesigns;
import com.starhaven.ancient.ruin.RuinPiece;
import com.starhaven.ancient.ruin.RuinStructure;
import com.starhaven.ancient.ruin.Wards;
import com.starhaven.guide.Hints;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * Stage 7E — ancient exploration: ruins of a vanished people on the worlds of every star system (four sizes, from
 * small surface ruins to rare great sites), their puzzles, traps and sentinels, the wards that protect their puzzle
 * rooms and arenas until completed, three great guardians, and the rewards (ancient building blocks, alloy, power
 * cells, per-player reliquaries and the guardians' unique equipment). Public description: docs/STAGE7_EXPLORATION.md;
 * everything a player should discover for themselves: docs/spoilers/STAGE7_SPOILERS.md.
 */
public final class AncientContent {

    public static BlockEntityType<MechanismBlockEntity> MECHANISM_BE;
    public static BlockEntityType<GuardianCoreBlockEntity> CORE_BE;
    public static BlockEntityType<ReliquaryBlock.Entity> RELIQUARY_BE;
    public static BlockEntityType<CofferBlock.Entity> COFFER_BE;
    public static BlockEntityType<TrapBlocks.VentBlockEntity> VENT_BE;

    public static final EntityType<Sentinel> SENTINEL = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("ancient_sentinel"),
        EntityType.Builder.of(Sentinel::new, MobCategory.MONSTER).sized(0.95f, 1.1f).eyeHeight(0.8f).clientTrackingRange(8).build("ancient_sentinel"));
    public static final EntityType<BastionEngine> BASTION_ENGINE = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("bastion_engine"),
        EntityType.Builder.of(BastionEngine::new, MobCategory.MONSTER).sized(2.6f, 4.2f).eyeHeight(3.4f).fireImmune().clientTrackingRange(10)
            .build("bastion_engine"));
    public static final EntityType<Hollowmaw> HOLLOWMAW = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("hollowmaw"),
        EntityType.Builder.of(Hollowmaw::new, MobCategory.MONSTER).sized(2.4f, 2.1f).eyeHeight(1.6f).clientTrackingRange(10).build("hollowmaw"));
    public static final EntityType<GyreWarden> GYRE_WARDEN = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("gyre_warden"),
        EntityType.Builder.of(GyreWarden::new, MobCategory.MONSTER).sized(3.0f, 3.0f).eyeHeight(1.5f).fireImmune().clientTrackingRange(10)
            .build("gyre_warden"));
    public static final EntityType<AncientBolt> BOLT = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("ancient_bolt"),
        EntityType.Builder.<AncientBolt>of(AncientBolt::new, MobCategory.MISC).sized(0.4f, 0.4f).clientTrackingRange(8).updateInterval(1)
            .noSummon().build("ancient_bolt"));

    public static final StructureType<RuinStructure> RUIN_STRUCTURE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE,
        Starhaven.id("ancient_ruin"), RuinStructure.TYPE);
    public static final StructurePieceType RUIN_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Starhaven.id("ancient_ruin"),
        (StructurePieceType) RuinPiece::new);

    /** Damage of a guardian's crushing blow or eruption (no shield stops it; stepping out of the marked ring does). */
    public static final ResourceKey<DamageType> CRUSH = ResourceKey.create(Registries.DAMAGE_TYPE, Starhaven.id("ancient_crush"));
    /** A ring along the floor or a blast (no shield stops it; a jump, distance or cover does). */
    public static final ResourceKey<DamageType> SHOCKWAVE = ResourceKey.create(Registries.DAMAGE_TYPE, Starhaven.id("ancient_shockwave"));
    /** A trap vent's steam. */
    public static final ResourceKey<DamageType> SCALD = ResourceKey.create(Registries.DAMAGE_TYPE, Starhaven.id("ancient_scald"));

    private AncientContent() {}

    /** Blocks of ground round a ruin's pieces that automation leaves alone. */
    public static final int EXCAVATION_MARGIN = 1;

    public static void init() {
        // Stage 7G's Excavator never digs into a ruin (solved or not) nor through an active ward's shell
        com.starhaven.automation.ExcavationRules.protect((level, pos) -> Wards.inRuin(level, pos, EXCAVATION_MARGIN) || Wards.isWarded(level, pos));
        AncientBlocks.init();
        AncientItems.init();
        AncientSounds.init();
        MECHANISM_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("ancient_mechanism"),
            BlockEntityType.Builder.of(MechanismBlockEntity::new, AncientBlocks.ANCIENT_MECHANISM).build(null));
        CORE_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("guardian_core"),
            BlockEntityType.Builder.of(GuardianCoreBlockEntity::new, AncientBlocks.GUARDIAN_CORE).build(null));
        RELIQUARY_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("ancient_reliquary"),
            BlockEntityType.Builder.of(ReliquaryBlock.Entity::new, AncientBlocks.ANCIENT_RELIQUARY).build(null));
        COFFER_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("ancient_coffer"),
            BlockEntityType.Builder.of(CofferBlock.Entity::new, AncientBlocks.ANCIENT_COFFER).build(null));
        VENT_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id("vent_trap"),
            BlockEntityType.Builder.of(TrapBlocks.VentBlockEntity::new, AncientBlocks.VENT_TRAP).build(null));
        FabricDefaultAttributeRegistry.register(SENTINEL, Sentinel.attributes());
        FabricDefaultAttributeRegistry.register(BASTION_ENGINE, BastionEngine.attributes());
        FabricDefaultAttributeRegistry.register(HOLLOWMAW, Hollowmaw.attributes());
        FabricDefaultAttributeRegistry.register(GYRE_WARDEN, GyreWarden.attributes());
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> AncientItems.TAB.forEach(entries::accept));
        // wards: no mining in an active puzzle room or arena (placing, buckets, explosions, pistons: mixins)
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) ->
            !(player instanceof ServerPlayer sp) || Wards.mayChange(sp, pos));
        // the first time a player walks into a ruin: a hint (what ruins are, that some rooms are warded)
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 40 != 7) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.isSpectator()) continue;
                var start = p.serverLevel().structureManager().getStructureWithPieceAt(p.blockPosition(), h -> h.value() instanceof RuinStructure);
                if (!start.isValid()) continue;
                Hints.show(p, "ancient_ruin");
                // Stage 7I: the Discovery Log's "Ruins" page (which tiers, on which worlds; RuinLog)
                ResourceLocation id = server.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure());
                if (id != null) RuinLog.entered(p, id);
            }
        });
        Starhaven.LOG.info("Ancient exploration ready: {} ruin designs", RuinDesigns.ALL.size());
    }

    public static BlockState crackedState() {
        return AncientBlocks.CRACKED_ANCIENT_BRICKS.defaultBlockState();
    }

    /** Grants every remaining criterion of a Starhaven advancement (granted by code: puzzles, guardians, reliquaries). */
    public static void award(ServerPlayer p, String path) {
        AdvancementHolder h = p.server.getAdvancements().get(Starhaven.id(path));
        if (h == null) return;
        for (String c : p.getAdvancements().getOrStartProgress(h).getRemainingCriteria()) p.getAdvancements().award(h, c);
    }
}
