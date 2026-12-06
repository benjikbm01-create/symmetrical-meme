package com.starhaven.wildlife;

import com.starhaven.block.HydroponicTrayBlock;
import com.starhaven.elysian.ElysianBlocks;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.obsidian.ObsidianBlocks;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Stage 7F — alien plants at home. Every alien ground plant, flower, fern, moss, hanging pod and reef plant can be
 * brought back and kept in an ordinary base with ordinary Minecraft means: it is placed on dirt or grass (or its own
 * soil), and <b>bone meal spreads it</b> to a free spot nearby, the way bone meal makes flowers on grass. No machine and
 * no special soil is needed. Each plant keeps its character through a {@link Liking} — a shade-lover spreads only out of
 * bright light, a fire plant only near something hot (lava, magma, a campfire), a frost plant only near snow or ice
 * or in a cold biome, a shore plant only near water, a sun plant only under open sky — and the plant's tooltip (and
 * the action bar, when bone meal does nothing) says which. Crops use vanilla farming as they always did; trees grow
 * from {@link AlienSapling}s. On an airless world all of it still needs breathable air (the same rule as the crops:
 * {@link HydroponicTrayBlock#canGrow}).
 */
public final class AlienFlora {

    /** What a plant needs to spread (or a sapling to grow) besides breathable air. */
    public enum Liking {
        /** Anywhere. */
        ANY,
        /** Open sky above (sky light 13+). */
        SUN,
        /** Out of bright light: overall light 9 or less (at night, under a roof, in a cave). */
        SHADE,
        /** Something hot within 4 blocks: lava, magma, fire, a lit campfire. */
        WARM,
        /** Snow or ice within 3 blocks, or a biome cold enough to snow. */
        COLD,
        /** Water within 3 blocks. */
        WET,
        /** Grows under water (reef and kelp plants): spreads to free water beside it. */
        UNDERWATER,
        /** Hangs from a ceiling: bone meal lengthens it downward (at most 4 long). */
        HANGING;

        public String key() {
            return name().toLowerCase();
        }
    }

    /** A plant's liking and the world it comes from. */
    public record Info(Liking liking, String world) {}

    private static final Map<Block, Info> PLANTS = new LinkedHashMap<>();

    private static void put(Block block, Liking liking, String world) {
        PLANTS.put(block, new Info(liking, world));
    }

    private AlienFlora() {}

    /** Every alien plant bone meal can spread, with its liking (registration order = world order). */
    public static Map<Block, Info> plants() {
        if (PLANTS.isEmpty()) {
            // Viridia, Neridia, Aetheris, Vulkar
            put(HalcyonBlocks.GLOWFROND, Liking.SHADE, "viridia");
            put(HalcyonBlocks.SPOREBELL, Liking.SHADE, "viridia");
            put(HalcyonBlocks.LANTERN_KELP, Liking.UNDERWATER, "neridia");
            put(HalcyonBlocks.TIDEFAN, Liking.UNDERWATER, "neridia");
            put(HalcyonBlocks.BRINEBLOOM, Liking.WET, "neridia");
            put(HalcyonBlocks.WINDREED, Liking.SUN, "aetheris");
            put(HalcyonBlocks.SKYBELL, Liking.HANGING, "aetheris");
            put(HalcyonBlocks.DRIFTVINE, Liking.HANGING, "aetheris");
            put(HalcyonBlocks.AETHER_MOSS, Liking.SUN, "aetheris");
            put(HalcyonBlocks.EMBERBLOOM, Liking.WARM, "vulkar");
            put(HalcyonBlocks.CINDERBRUSH, Liking.WARM, "vulkar");
            put(HalcyonBlocks.ASHCAP, Liking.WARM, "vulkar");
            put(HalcyonBlocks.EMBER_MOSS, Liking.WARM, "vulkar");
            // Zephyria, Aurora, Pelagia
            put(ElysianBlocks.ZEPHYR_GRASS, Liking.SUN, "zephyria");
            put(ElysianBlocks.SKYBLOSSOM, Liking.SUN, "zephyria");
            put(ElysianBlocks.GOSSAMER_PUFF, Liking.SUN, "zephyria");
            put(ElysianBlocks.CASCADE_FERN, Liking.WET, "zephyria");
            put(ElysianBlocks.CLIFFBELL, Liking.HANGING, "zephyria");
            put(ElysianBlocks.PRISM_GRASS, Liking.ANY, "aurora");
            put(ElysianBlocks.AURORA_LILY, Liking.ANY, "aurora");
            put(ElysianBlocks.LUMEN_FERN, Liking.SHADE, "aurora");
            put(ElysianBlocks.MISTREED, Liking.WET, "aurora");
            put(ElysianBlocks.GLOWCAP, Liking.SHADE, "aurora");
            put(ElysianBlocks.SUNFROND, Liking.SUN, "pelagia");
            put(ElysianBlocks.TIDEBLOOM, Liking.UNDERWATER, "pelagia");
            put(ElysianBlocks.BRIGHTKELP, Liking.UNDERWATER, "pelagia");
            // Ferrus, Tempest, Infernum
            put(ObsidianBlocks.RUSTCAP, Liking.ANY, "ferrus");
            put(ObsidianBlocks.WIREWEED, Liking.ANY, "ferrus");
            put(ObsidianBlocks.METAL_LICHEN, Liking.ANY, "ferrus");
            put(ObsidianBlocks.STORM_GRASS, Liking.ANY, "tempest");
            put(ObsidianBlocks.STATIC_BLOOM, Liking.SUN, "tempest");
            put(ObsidianBlocks.ION_REED, Liking.WET, "tempest");
            put(ObsidianBlocks.PYRE_CAP, Liking.WARM, "infernum");
            put(ObsidianBlocks.GLASS_THORN, Liking.WARM, "infernum");
            put(ObsidianBlocks.THERMAL_BLOOM, Liking.WARM, "infernum");
            // Noctis, Glacius, Umbra
            put(NyxBlocks.DUSKFERN, Liking.SHADE, "noctis");
            put(NyxBlocks.SHADEBLOOM, Liking.SHADE, "noctis");
            put(NyxBlocks.GLIMMERSHROOM, Liking.SHADE, "noctis");
            put(NyxBlocks.VEILGRASS, Liking.SHADE, "noctis");
            put(NyxBlocks.LANTERN_POD, Liking.HANGING, "noctis");
            put(NyxBlocks.STARWORT, Liking.UNDERWATER, "noctis");
            put(NyxBlocks.FROSTBLOOM, Liking.COLD, "glacius");
            put(NyxBlocks.RIME_LICHEN, Liking.COLD, "glacius");
            put(NyxBlocks.THERMAL_MOSS, Liking.WARM, "glacius");
            put(NyxBlocks.VOIDBLOOM, Liking.SHADE, "umbra");
            put(NyxBlocks.UMBRAL_THISTLE, Liking.ANY, "umbra");
            put(NyxBlocks.DRIFT_MOSS, Liking.SHADE, "umbra");
        }
        return PLANTS;
    }

    @Nullable
    public static Liking liking(Block block) {
        Info i = plants().get(block);
        return i == null ? null : i.liking();
    }

    static void init() {
        // bone meal on an alien plant: the server spreads it (or says what it is missing); the client just swings
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(Items.BONE_MEAL) || player.isSpectator()) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof AlienSapling sapling) {
                // a sapling grows with vanilla bone meal; here only when it cannot, to say why (and keep the bone meal)
                if (level.isClientSide) return InteractionResult.PASS;
                String why = sapling.problem((ServerLevel) level, pos);
                if (why == null) return InteractionResult.PASS;
                player.displayClientMessage(Component.translatable("message.starhaven.flora." + why, state.getBlock().getName())
                    .withStyle(ChatFormatting.GOLD), true);
                return InteractionResult.CONSUME;
            }
            Liking liking = liking(state.getBlock());
            if (liking == null) return InteractionResult.PASS;
            if (level.isClientSide) return InteractionResult.SUCCESS;
            ServerLevel server = (ServerLevel) level;
            String problem = problem(server, pos, liking);
            if (problem != null) {
                player.displayClientMessage(Component.translatable("message.starhaven.flora." + problem, state.getBlock().getName())
                    .withStyle(ChatFormatting.GOLD), true);
                return InteractionResult.CONSUME;
            }
            if (spread(server, pos, state, liking, server.random) > 0) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                server.levelEvent(1505, pos, 15);        // the bone meal sparkle
            } else {
                player.displayClientMessage(Component.translatable("message.starhaven.flora.no_room", state.getBlock().getName())
                    .withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResult.CONSUME;
        });
    }

    /** Why the plant at {@code pos} cannot spread now (a message key), or null if it can. */
    @Nullable
    public static String problem(ServerLevel level, BlockPos pos, Liking liking) {
        if (!HydroponicTrayBlock.canGrow(level, pos)) return "no_air";
        return likes(level, pos, liking) ? null : "needs_" + liking.key();
    }

    /** Whether the place suits the liking (air is checked separately). */
    public static boolean likes(Level level, BlockPos pos, Liking liking) {
        return switch (liking) {
            case ANY, UNDERWATER, HANGING -> true;
            case SUN -> level.getBrightness(LightLayer.SKY, pos.above()) >= 13;
            case SHADE -> level.getMaxLocalRawBrightness(pos) <= 9;
            case WARM -> near(level, pos, 4, 2, AlienFlora::hot);
            case COLD -> level.getBiome(pos).value().coldEnoughToSnow(pos) || near(level, pos, 3, 2, AlienFlora::cold);
            case WET -> near(level, pos, 3, 1, s -> s.getFluidState().is(FluidTags.WATER));
        };
    }

    static boolean hot(BlockState s) {
        return s.getFluidState().is(FluidTags.LAVA) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.FIRE)
            || (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) || s.is(ObsidianBlocks.MAGMA_FISSURE);
    }

    static boolean cold(BlockState s) {
        return s.is(BlockTags.ICE) || s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)
            || s.is(NyxBlocks.RIME_SNOW) || s.is(NyxBlocks.GLACIAL_ICE) || s.is(NyxBlocks.DEEP_ICE);
    }

    /** A bounded box search (at most 9×5×9 blocks). */
    static boolean near(Level level, BlockPos pos, int h, int v, java.util.function.Predicate<BlockState> test) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-h, -v, -h), pos.offset(h, v, h))) {
            if (test.test(level.getBlockState(p))) return true;
        }
        return false;
    }

    /**
     * Spreads the plant once: up to two copies on free spots within 2 blocks where it can stand (and that suit its
     * liking); a hanging plant grows one block longer instead. Returns how many were placed.
     */
    public static int spread(ServerLevel level, BlockPos pos, BlockState state, Liking liking, RandomSource r) {
        if (liking == Liking.HANGING) {
            BlockPos end = pos;
            int length = 1;
            while (level.getBlockState(end.below()).is(state.getBlock()) && length < 8) {
                end = end.below();
                length++;
            }
            BlockPos next = end.below();
            if (length >= 4 || !level.isEmptyBlock(next)) return 0;
            level.setBlock(next, state.getBlock().defaultBlockState(), Block.UPDATE_ALL);
            return 1;
        }
        int placed = 0;
        for (int i = 0; i < 16 && placed < 2; i++) {
            BlockPos t = pos.offset(r.nextInt(5) - 2, r.nextInt(3) - 1, r.nextInt(5) - 2);
            BlockState here = level.getBlockState(t);
            BlockState copy = state.getBlock().defaultBlockState();
            boolean free = liking == Liking.UNDERWATER ? here.is(Blocks.WATER) && level.getFluidState(t).isSource() : here.isAir();
            if (!free || !copy.canSurvive(level, t)) continue;
            if (state.getBlock() instanceof CarpetBlock && !level.getBlockState(t.below()).isFaceSturdy(level, t.below(), Direction.UP)) continue;
            if (!likes(level, t, liking) || !HydroponicTrayBlock.canGrow(level, t)) continue;
            level.setBlock(t, copy, Block.UPDATE_ALL);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, t.getX() + 0.5, t.getY() + 0.5, t.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0);
            placed++;
        }
        if (placed > 0) level.playSound(null, pos, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1, 1);
        return placed;
    }
}
