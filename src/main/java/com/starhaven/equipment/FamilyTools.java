package com.starhaven.equipment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The family tools: vanilla pickaxe, axe, shovel, sword and hoe, each with its family's abilities. */
public final class FamilyTools {

    private FamilyTools() {}

    public static class Pickaxe extends PickaxeItem implements FamilyItem {
        private final Family family;
        private final Set<Ability> abilities;

        public Pickaxe(Family family, Set<Ability> abilities, Tier tier, Properties properties) {
            super(tier, properties);
            this.family = family;
            this.abilities = abilities;
        }

        @Override public Family family() { return family; }
        @Override public Set<Ability> abilities() { return abilities; }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            EquipmentTooltips.tool(this, tooltip);
        }
    }

    public static class Shovel extends ShovelItem implements FamilyItem {
        private final Family family;
        private final Set<Ability> abilities;

        public Shovel(Family family, Set<Ability> abilities, Tier tier, Properties properties) {
            super(tier, properties);
            this.family = family;
            this.abilities = abilities;
        }

        @Override public Family family() { return family; }
        @Override public Set<Ability> abilities() { return abilities; }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            EquipmentTooltips.tool(this, tooltip);
        }
    }

    public static class Axe extends AxeItem implements FamilyItem {
        private final Family family;
        private final Set<Ability> abilities;

        public Axe(Family family, Set<Ability> abilities, Tier tier, Properties properties) {
            super(tier, properties);
            this.family = family;
            this.abilities = abilities;
        }

        @Override public Family family() { return family; }
        @Override public Set<Ability> abilities() { return abilities; }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            EquipmentTooltips.tool(this, tooltip);
        }
    }

    public static class Sword extends SwordItem implements FamilyItem {
        /** Frostbite: Slowness I for this many ticks; extra damage to fire-immune targets. */
        public static final int FROSTBITE_TICKS = 40;
        public static final float HEAT_BORN_BONUS = 3.0f;
        private final Family family;
        private final Set<Ability> abilities;

        public Sword(Family family, Set<Ability> abilities, Tier tier, Properties properties) {
            super(tier, properties);
            this.family = family;
            this.abilities = abilities;
        }

        @Override public Family family() { return family; }
        @Override public Set<Ability> abilities() { return abilities; }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (abilities.contains(Ability.FROSTBITE) && !target.level().isClientSide) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FROSTBITE_TICKS, 0), attacker);
            }
            return super.hurtEnemy(stack, target, attacker);
        }

        @Override
        public float getAttackDamageBonus(Entity target, float baseDamage, DamageSource source) {
            return abilities.contains(Ability.FROSTBITE) && target.fireImmune() ? HEAT_BORN_BONUS : 0f;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            EquipmentTooltips.tool(this, tooltip);
        }
    }

    public static class Hoe extends HoeItem implements FamilyItem {
        private final Family family;
        private final Set<Ability> abilities;

        public Hoe(Family family, Set<Ability> abilities, Tier tier, Properties properties) {
            super(tier, properties);
            this.family = family;
            this.abilities = abilities;
        }

        @Override public Family family() { return family; }
        @Override public Set<Ability> abilities() { return abilities; }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            if (!abilities.contains(Ability.HARVEST)) return super.useOn(context);
            BlockState state = context.getLevel().getBlockState(context.getClickedPos());
            if (state.getBlock() instanceof CropBlock crop) {
                return harvest(context, crop, state);
            }
            InteractionResult first = super.useOn(context);
            Player player = context.getPlayer();
            if (!first.consumesAction() || player == null || player.isShiftKeyDown() || context.getLevel().isClientSide) return first;
            // till the eight neighbours on the same level too (each one costs durability, like a single use)
            BlockPos centre = context.getClickedPos();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    if (context.getItemInHand().isEmpty()) return first;
                    BlockPos at = centre.offset(dx, 0, dz);
                    BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false);
                    super.useOn(new UseOnContext(context.getLevel(), player, context.getHand(), context.getItemInHand(), hit));
                }
            }
            return first;
        }

        /**
         * Harvests a ripe crop with this hoe's loot (Fortune applies through the crop's own loot table) and replants it
         * with one seed taken out of that harvest. No seed in the harvest: nothing is replanted. Unripe: nothing happens.
         */
        private InteractionResult harvest(UseOnContext context, CropBlock crop, BlockState state) {
            if (!crop.isMaxAge(state)) return InteractionResult.PASS;
            if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            BlockPos pos = context.getClickedPos();
            Player player = context.getPlayer();
            ItemStack tool = context.getItemInHand();
            List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null, player, tool));
            boolean replant = takeSeed(drops, state.getBlock().asItem().getDefaultInstance());
            level.setBlock(pos, replant ? crop.getStateForAge(0) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            for (ItemStack drop : drops) Block.popResource(level, pos, drop);
            level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1f, 1f);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            if (player != null) tool.hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
            return InteractionResult.CONSUME;
        }

        /** Removes one seed (the crop's planting item) from the harvest; false if there was none. */
        public static boolean takeSeed(List<ItemStack> drops, ItemStack seed) {
            if (seed.isEmpty()) return false;
            for (ItemStack d : drops) {
                if (ItemStack.isSameItem(d, seed) && d.getCount() > 0) {
                    d.shrink(1);
                    drops.removeIf(ItemStack::isEmpty);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            EquipmentTooltips.tool(this, tooltip);
        }
    }
}
