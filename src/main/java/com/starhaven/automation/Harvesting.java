package com.starhaven.automation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What the Crop Harvester may pick and how (Stage 7G), generic so other mods' crops work without naming them:
 * <ul>
 *   <li>any {@link CropBlock} (wheat, carrots, potatoes, beetroot, Starhaven's and other mods' crops) at full age: its
 *       drops are kept and one seed goes straight back into the soil (no seed in the drops → nothing is replanted);</li>
 *   <li>any block with an {@code age} property in {@code #minecraft:crops} or {@code #starhaven:harvestable_aged}
 *       (nether wart, cocoa, modded crops that are not CropBlocks) at its highest age: the same, reset to age 0;</li>
 *   <li>sweet berry bushes when ripe (back to age 1, as by hand) and glow-berry cave vines;</li>
 *   <li>melons and pumpkins ({@code #starhaven:harvestable_fruit}) only when an attached stem points at them;</li>
 *   <li>sugar cane, cactus and bamboo ({@code #starhaven:harvestable_column}): everything above the bottom block.</li>
 * </ul>
 * Never stems, double-block plants (pitcher crops), anything with a block entity, or a crop that is not ripe.
 * Drops are what the block itself drops with no tool (no fortune), so nothing is created that hand-picking would not give.
 */
public final class Harvesting {

    private Harvesting() {}

    /** One pick: the block positions changed and what they gave. Applied by {@link #apply}. */
    public record Pick(List<BlockPos> cleared, @Nullable BlockPos replanted, @Nullable BlockState replantState, List<ItemStack> drops) {}

    /** What harvesting {@code pos} would give, or null if there is nothing ripe there. Changes nothing. */
    @Nullable
    public static Pick plan(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity()) return null;
        Block block = state.getBlock();
        if (block instanceof StemBlock || block instanceof AttachedStemBlock || state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) return null;
        if (block instanceof CropBlock crop) {
            if (!crop.isMaxAge(state)) return null;
            return replant(level, pos, state, crop.getStateForAge(0), crop.getCloneItemStack(level, pos, state));
        }
        if (block instanceof SweetBerryBushBlock) {
            if (state.getValue(SweetBerryBushBlock.AGE) < 3) return null;
            int n = 2 + level.random.nextInt(2);     // a ripe bush by hand: 2-3 berries, back to age 1
            return new Pick(List.of(), pos, state.setValue(SweetBerryBushBlock.AGE, 1), List.of(new ItemStack(Items.SWEET_BERRIES, n)));
        }
        if (state.hasProperty(BlockStateProperties.BERRIES) && block instanceof CaveVines) {
            if (!state.getValue(BlockStateProperties.BERRIES)) return null;
            return new Pick(List.of(), pos, state.setValue(BlockStateProperties.BERRIES, false), List.of(new ItemStack(Items.GLOW_BERRIES)));
        }
        if (state.is(AutomationTags.HARVESTABLE_FRUIT)) {
            if (!grownFromStem(level, pos)) return null;
            return new Pick(List.of(pos), null, null, Block.getDrops(state, level, pos, null));
        }
        if (state.is(AutomationTags.HARVESTABLE_COLUMN)) {
            if (level.getBlockState(pos.below()).is(block)) return null;     // only from the bottom block, upwards
            List<BlockPos> above = new ArrayList<>();
            List<ItemStack> drops = new ArrayList<>();
            for (int dy = 1; dy <= 24; dy++) {
                BlockPos p = pos.above(dy);
                BlockState s = level.getBlockState(p);
                if (!s.is(block) || s.hasBlockEntity()) break;
                above.add(p);
                drops.addAll(Block.getDrops(s, level, p, null));
            }
            if (above.isEmpty()) return null;
            return new Pick(above.reversed(), null, null, drops);     // top first: nothing pops off unsupported
        }
        if (state.is(BlockTags.CROPS) || state.is(AutomationTags.HARVESTABLE_AGED)) {
            IntegerProperty age = ageOf(state);
            if (age == null) return null;
            int max = age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
            int min = age.getPossibleValues().stream().mapToInt(Integer::intValue).min().orElse(0);
            if (state.getValue(age) < max || max == min) return null;
            return replant(level, pos, state, state.setValue(age, min), block.getCloneItemStack(level, pos, state));
        }
        return null;
    }

    private static Pick replant(ServerLevel level, BlockPos pos, BlockState ripe, BlockState young, ItemStack seed) {
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(ripe, level, pos, null));
        boolean seeded = false;
        if (!seed.isEmpty()) {
            for (ItemStack d : drops) {
                if (d.is(seed.getItem()) && d.getCount() > 0) {
                    d.shrink(1);          // one seed goes back into the ground
                    seeded = true;
                    break;
                }
            }
        }
        drops.removeIf(ItemStack::isEmpty);
        if (seeded) return new Pick(List.of(), pos, young, drops);
        return new Pick(List.of(pos), null, null, drops);
    }

    @Nullable
    private static IntegerProperty ageOf(BlockState state) {
        for (Property<?> p : state.getProperties()) {
            if (p instanceof IntegerProperty ip && p.getName().equals("age")) return ip;
        }
        return null;
    }

    /** A melon or pumpkin with an attached stem next to it pointing at it (one the stem grew, not one someone placed). */
    public static boolean grownFromStem(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState n = level.getBlockState(pos.relative(d));
            if (n.getBlock() instanceof AttachedStemBlock && n.getValue(AttachedStemBlock.FACING) == d.getOpposite()) return true;
        }
        return false;
    }

    /** Carries out a pick (the caller has made sure the drops fit). */
    public static void apply(ServerLevel level, Pick pick) {
        for (BlockPos p : pick.cleared()) {
            BlockState s = level.getBlockState(p);
            level.levelEvent(2001, p, Block.getId(s));
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
        if (pick.replanted() != null && pick.replantState() != null) {
            BlockState s = level.getBlockState(pick.replanted());
            level.levelEvent(2001, pick.replanted(), Block.getId(s));
            level.setBlock(pick.replanted(), pick.replantState(), 3);
        }
    }
}
