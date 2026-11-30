package com.starhaven.explore;

import com.starhaven.guide.Hints;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Emergency Shelter Pack: right-click to inflate a small pressurised pod around you (3×3×3 inside) with 5 minutes of
 * oxygen — shelter from vacuum, cold, radiation and dust storms when you are far from a habitat. Sneak-right-click its
 * core to pack it up again (the oxygen left goes with it). It refills slowly in breathable air (a habitat, Earth).
 * Not a home: no power, no storage, and the air runs out.
 */
public class ShelterPackItem extends Item {

    public static final int CAPACITY = 5 * 60 * 20;

    public ShelterPackItem(Properties properties) {
        super(properties);
    }

    public static int oxygen(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.OXYGEN, CAPACITY);
    }

    public static void setOxygen(ItemStack stack, int value) {
        stack.set(ModDataComponents.OXYGEN, Mth.clamp(value, 0, CAPACITY));
    }

    /** Called each second in breathable air: packs in the inventory refill. */
    public static void refill(Player player) {
        for (ItemStack s : player.getInventory().items) {
            if (s.getItem() instanceof ShelterPackItem && oxygen(s) < CAPACITY) setOxygen(s, oxygen(s) + 200);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        BlockPos floor = player.blockPosition();
        if (!fits(sl, floor)) {
            sp.displayClientMessage(Component.translatable("message.starhaven.shelter_no_room").withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.fail(stack);
        }
        build(sl, floor, oxygen(stack));
        sp.teleportTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5);
        ModSounds.play(sl, floor, ModSounds.SHELTER_DEPLOY, 1f, 1f);
        Hints.show(sp, "shelter");
        stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }

    /** The shell is 5×5×5 around the standing spot (floor = the ground under it). */
    static boolean fits(ServerLevel level, BlockPos floor) {
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 3; y++) for (int z = -2; z <= 2; z++) {
            BlockState s = level.getBlockState(floor.offset(x, y, z));
            if (!s.isAir() && !s.canBeReplaced()) return false;
        }
        return true;
    }

    static void build(ServerLevel level, BlockPos floor, int oxygen) {
        BlockState wall = ModBlocks.SHELTER_WALL.defaultBlockState();
        for (int x = -2; x <= 2; x++) for (int y = 0; y <= 4; y++) for (int z = -2; z <= 2; z++) {
            boolean shell = Math.abs(x) == 2 || Math.abs(z) == 2 || y == 4;
            BlockPos p = floor.offset(x, y, z);
            if (shell) level.setBlock(p, wall, 3);
            else if (y > 0 || level.getBlockState(p).isAir()) level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
        // a floor seal where the ground is uneven
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos p = floor.offset(x, -1, z);
            if (level.getBlockState(p).isAir()) level.setBlock(p, wall, 3);
        }
        BlockPos core = floor.offset(1, 0, 1);
        level.setBlock(core, ModBlocks.SHELTER_CORE.defaultBlockState(), 3);
        if (level.getBlockEntity(core) instanceof ShelterCoreBlockEntity c) c.setup(floor, oxygen);
    }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13f * oxygen(stack) / CAPACITY); }
    @Override public int getBarColor(ItemStack stack) { return 0x6FD2E8; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.shelter_oxygen", Oxygen.seconds(oxygen(stack))).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.shelter").withStyle(ChatFormatting.GRAY));
    }
}
