package com.starhaven.equipment;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * What the equipment families do, all server-side and all with vanilla mechanics:
 * <ul>
 *   <li><b>armour protection</b> against the family's damage kind, as protection points added to the enchantments'
 *       (so the vanilla cap of 20 points / 80 % still holds: {@code LivingEntityProtectionMixin});</li>
 *   <li><b>full-set bonuses</b> as transient attribute modifiers, refreshed every tick and removed the moment a piece
 *       comes off;</li>
 *   <li><b>auto-smelting</b> of mined drops after the loot table (Fortune) ran, never with Silk Touch or while sneaking,
 *       one smelted item per drop item ({@code BlockDropsMixin});</li>
 *   <li><b>excavation</b>: the block broken plus its 3×3 plane facing the player, each one broken by the player's own
 *       game mode (drops, enchantments, durability, protection rules), slower while excavating;</li>
 *   <li><b>water mining</b>: no under-water or floating slowdown ({@code PlayerDestroySpeedMixin});</li>
 *   <li><b>frost ward</b> (full cold set): melee attackers are slowed.</li>
 * </ul>
 * Nothing here supplies oxygen or answers a Starhaven hazard: vacuum, cold breathing, pressure, radiation and radiant
 * heat are still met by the spacesuit and its modules (sealed family armour counts as suit pieces, see {@link SuitSeal}).
 */
public final class EquipmentAbilities {

    /** Full-set bonuses. */
    public static final double TITANIUM_SET_SPEED = 0.05, INFERNITE_SET_BURNING = -0.2, FERRITE_SET_KNOCKBACK = 0.1;
    /** Mining pace while excavating a 3×3 plane (the block-break-speed multiplier). */
    public static final double EXCAVATION_PACE = 0.4;
    /** Frost ward: Slowness I on a melee attacker for this many ticks. */
    public static final int FROST_WARD_TICKS = 40;
    /** Excavation only takes neighbours this much harder than the block broken (so a stone face never eats obsidian). */
    public static final float EXCAVATION_HARDNESS_MARGIN = 1.6f;

    private static final ThreadLocal<Boolean> EXCAVATING = ThreadLocal.withInitial(() -> false);

    private EquipmentAbilities() {}

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) tick(p);
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) excavate(sl, sp, pos, state);
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> frostWard(entity, source, damageTaken));
    }

    // ------------------------------------------------------------------ worn pieces

    /** How many armour pieces of a family this entity wears. */
    public static int pieces(LivingEntity entity, Family family) {
        int n = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (entity.getItemBySlot(slot).getItem() instanceof FamilyArmorItem a && a.family() == family) n++;
        }
        return n;
    }

    public static boolean fullSet(LivingEntity entity, Family family) {
        return family.hasFullSet() && pieces(entity, family) == 4;
    }

    public static boolean wearsAbility(LivingEntity entity, FamilyItem.Ability ability) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (FamilyItem.has(entity.getItemBySlot(slot), ability)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ protection points

    /**
     * Protection points the worn family armour adds against this damage: {@link Family#pointsPerPiece()} for each piece
     * whose family protects against the damage's kind. Added to the enchantments' points before the vanilla cap.
     */
    public static float protection(LivingEntity entity, DamageSource source) {
        float points = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (entity.getItemBySlot(slot).getItem() instanceof FamilyArmorItem a) {
                Family f = a.family();
                if (f.protects() != null && source.is(f.protects())) points += f.pointsPerPiece();
            }
        }
        return points;
    }

    // ------------------------------------------------------------------ per-tick bonuses

    public static final ResourceLocation TITANIUM_SET = Family.TITANIUM.modifier("set_speed");
    public static final ResourceLocation INFERNITE_SET = Family.INFERNITE.modifier("set_burning");
    public static final ResourceLocation FERRITE_SET = Family.FERRITE.modifier("set_knockback");
    public static final ResourceLocation EXCAVATION_STANCE = Family.FERRITE.modifier("excavating");

    public static void tick(Player p) {
        toggle(p, Attributes.MOVEMENT_SPEED, TITANIUM_SET, fullSet(p, Family.TITANIUM), TITANIUM_SET_SPEED,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        toggle(p, Attributes.BURNING_TIME, INFERNITE_SET, fullSet(p, Family.INFERNITE), INFERNITE_SET_BURNING,
            AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        toggle(p, Attributes.KNOCKBACK_RESISTANCE, FERRITE_SET, fullSet(p, Family.FERRITE), FERRITE_SET_KNOCKBACK,
            AttributeModifier.Operation.ADD_VALUE);
        toggle(p, Attributes.BLOCK_BREAK_SPEED, EXCAVATION_STANCE, excavating(p), EXCAVATION_PACE - 1.0,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void toggle(LivingEntity e, Holder<Attribute> attribute, ResourceLocation id, boolean on, double amount,
                               AttributeModifier.Operation op) {
        AttributeInstance inst = e.getAttribute(attribute);
        if (inst == null) return;
        if (on && !inst.hasModifier(id)) inst.addTransientModifier(new AttributeModifier(id, amount, op));
        else if (!on && inst.hasModifier(id)) inst.removeModifier(id);
    }

    /** Holding an excavating tool and not sneaking (and not in creative, where blocks break at once anyway). */
    public static boolean excavating(Player p) {
        return FamilyItem.has(p.getMainHandItem(), FamilyItem.Ability.EXCAVATE) && !p.isShiftKeyDown() && !p.getAbilities().instabuild;
    }

    // ------------------------------------------------------------------ water mining

    /** Mining under water / while floating is as fast as on dry ground: a water-mining tool in hand, or the full sea set. */
    public static boolean ignoresWater(Player p) {
        return FamilyItem.has(p.getMainHandItem(), FamilyItem.Ability.WATER_MINING) || fullSet(p, Family.ABYSSAL);
    }

    /** For the floating check: in water counts as standing for a player who ignores water. */
    public static boolean standsInWater(Player p) {
        return ignoresWater(p) && (p.isInWater() || p.isEyeInFluid(FluidTags.WATER));
    }

    // ------------------------------------------------------------------ auto-smelting

    /**
     * Replaces each drop with its furnace result (count for count), after the loot table has applied Fortune; nothing
     * changes with Silk Touch, while sneaking, or for a drop without a smelting recipe. Returns the original list when
     * nothing applies.
     */
    public static List<ItemStack> smelt(List<ItemStack> drops, ServerLevel level, net.minecraft.world.entity.Entity breaker, ItemStack tool) {
        if (tool == null || !FamilyItem.has(tool, FamilyItem.Ability.AUTO_SMELT) || drops.isEmpty()) return drops;
        if (breaker != null && breaker.isShiftKeyDown()) return drops;
        var silk = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH);
        if (EnchantmentHelper.getItemEnchantmentLevel(silk, tool) > 0) return drops;
        List<ItemStack> out = new ArrayList<>(drops.size());
        for (ItemStack drop : drops) out.add(smeltOne(level, drop));
        return out;
    }

    public static ItemStack smeltOne(Level level, ItemStack drop) {
        if (drop.isEmpty()) return drop;
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(drop), level)
            .map(r -> r.value().getResultItem(level.registryAccess()))
            .filter(r -> !r.isEmpty())
            .map(r -> r.copyWithCount(r.getCount() * drop.getCount()))
            .orElse(drop);
    }

    // ------------------------------------------------------------------ excavation

    /** The face plane the player is mining into: the axis the player looks along most. */
    public static Direction.Axis facing(Player p) {
        float pitch = p.getXRot();
        if (pitch > 50 || pitch < -50) return Direction.Axis.Y;
        return p.getDirection().getAxis();
    }

    static void excavate(ServerLevel level, ServerPlayer player, BlockPos centre, BlockState broken) {
        if (EXCAVATING.get()) return;
        ItemStack tool = player.getMainHandItem();
        if (!FamilyItem.has(tool, FamilyItem.Ability.EXCAVATE) || player.isShiftKeyDown()) return;
        if (player.gameMode.isCreative() || player.isSpectator()) return;
        float hardness = broken.getDestroySpeed(level, centre);
        if (hardness < 0 || !tool.isCorrectToolForDrops(broken)) return;
        Direction.Axis axis = facing(player);
        EXCAVATING.set(true);
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) continue;
                    BlockPos at = switch (axis) {
                        case X -> centre.offset(0, a, b);
                        case Y -> centre.offset(a, 0, b);
                        case Z -> centre.offset(a, b, 0);
                    };
                    if (tool.isEmpty() || tool.getDamageValue() >= tool.getMaxDamage() - 1) return;   // never break the tool here
                    if (!canExcavate(level, player, at, tool, hardness)) continue;
                    player.gameMode.destroyBlock(at);
                }
            }
        } finally {
            EXCAVATING.set(false);
        }
    }

    /** A neighbour is taken only if the tool is right for it, it is not much harder, has no block entity and may be broken. */
    public static boolean canExcavate(ServerLevel level, ServerPlayer player, BlockPos at, ItemStack tool, float centreHardness) {
        BlockState s = level.getBlockState(at);
        if (s.isAir() || level.getBlockEntity(at) != null) return false;
        float h = s.getDestroySpeed(level, at);
        if (h < 0 || h > centreHardness * EXCAVATION_HARDNESS_MARGIN + 0.5f) return false;
        if (!tool.isCorrectToolForDrops(s)) return false;
        return level.mayInteract(player, at) && !player.blockActionRestricted(level, at, player.gameMode.getGameModeForPlayer());
    }

    // ------------------------------------------------------------------ frost ward

    static void frostWard(LivingEntity victim, DamageSource source, float taken) {
        if (taken <= 0 || !fullSet(victim, Family.CRYO)) return;
        if (source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker && attacker != victim) {
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FROST_WARD_TICKS, 0), victim);
        }
    }
}
