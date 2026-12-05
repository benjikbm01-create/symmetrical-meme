package com.starhaven.ancient.item;

import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientItems;
import com.starhaven.ancient.AncientSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.List;

/**
 * The three guardians' unique rewards. Each follows the vanilla conventions of its kind — enchantable like any axe,
 * chestplate or bow, mended on an anvil with Ancient Alloy Ingots, no special slots — and has one plain ability of its
 * own, explained in its tooltip. (What each is and where it comes from: docs/spoilers/STAGE7_SPOILERS.md.)
 */
public final class RelicItems {

    private RelicItems() {}

    private static void tooltip(List<Component> tooltip, String id) {
        tooltip.add(Component.translatable("tooltip.starhaven." + id).withStyle(ChatFormatting.GRAY));
    }

    // ------------------------------------------------------------------ the hammer

    public static final Tier HAMMER_TIER = new Tier() {
        @Override public int getUses() { return 1800; }
        @Override public float getSpeed() { return 8.5f; }
        @Override public float getAttackDamageBonus() { return 4.0f; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_DIAMOND_TOOL; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(AncientItems.ANCIENT_ALLOY_INGOT); }
    };

    /**
     * A heavy axe. A falling (critical) blow sends a quake through the ground: every other creature within
     * {@value #QUAKE_RADIUS} blocks of the one struck takes {@value #QUAKE_DAMAGE} damage and is thrown back (not players);
     * once every {@value #QUAKE_COOLDOWN} ticks.
     */
    public static final class EngineHammer extends AxeItem {
        public static final double QUAKE_RADIUS = 3.0;
        public static final float QUAKE_DAMAGE = 5.0f;
        public static final int QUAKE_COOLDOWN = 30;

        public EngineHammer(Item.Properties p) {
            super(HAMMER_TIER, p);
        }

        public static ItemAttributeModifiers attributes() {
            return AxeItem.createAttributes(HAMMER_TIER, 5.0f, -3.1f);
        }

        @Override
        public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            super.postHurtEnemy(stack, target, attacker);
            if (!(attacker instanceof Player player) || !(attacker.level() instanceof ServerLevel level)) return;
            boolean critical = player.fallDistance > 0 && !player.onGround() && !player.onClimbable() && !player.isInWater();
            if (!critical || player.getCooldowns().isOnCooldown(this)) return;
            quake(level, player, target);
            player.getCooldowns().addCooldown(this, QUAKE_COOLDOWN);
        }

        /** The quake round a struck creature (also used by tests). Returns how many others it hit. */
        public static int quake(ServerLevel level, Player player, LivingEntity target) {
            Vec3 c = target.position();
            int n = 0;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(QUAKE_RADIUS, 1.5, QUAKE_RADIUS),
                e -> e != player && e != target && e.isAlive() && !(e instanceof Player) && e.distanceToSqr(c) <= QUAKE_RADIUS * QUAKE_RADIUS)) {
                e.hurt(level.damageSources().playerAttack(player), QUAKE_DAMAGE);
                Vec3 away = e.position().subtract(c).normalize();
                e.knockback(0.8, -away.x, -away.z);
                n++;
            }
            var below = level.getBlockState(target.blockPosition().below());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, below), c.x, c.y + 0.1, c.z, 40, QUAKE_RADIUS / 2, 0.1, QUAKE_RADIUS / 2, 0.2);
            level.playSound(null, target.blockPosition(), AncientSounds.HAMMER_QUAKE, SoundSource.PLAYERS, 1.0f, 1.0f);
            return n;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
            tooltip(tooltip, "engine_hammer");
        }
    }

    // ------------------------------------------------------------------ the carapace

    public static final Holder<ArmorMaterial> CARAPACE_MATERIAL = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL,
        Starhaven.id("hollowmaw_carapace"), new ArmorMaterial(defense(), 15, SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Ingredient.of(AncientItems.ANCIENT_ALLOY_INGOT), List.of(new ArmorMaterial.Layer(Starhaven.id("hollowmaw_carapace"))), 3.0f, 0.1f));

    private static EnumMap<ArmorItem.Type, Integer> defense() {
        EnumMap<ArmorItem.Type, Integer> m = new EnumMap<>(ArmorItem.Type.class);
        m.put(ArmorItem.Type.HELMET, 3);
        m.put(ArmorItem.Type.CHESTPLATE, 8);
        m.put(ArmorItem.Type.LEGGINGS, 6);
        m.put(ArmorItem.Type.BOOTS, 3);
        m.put(ArmorItem.Type.BODY, 11);
        return m;
    }

    /** A chestplate of diamond strength and better toughness; digs 20 % faster, and fire burns half as long on it. */
    public static final class Carapace extends ArmorItem {
        private ItemAttributeModifiers modifiers;

        public Carapace(Item.Properties p) {
            super(CARAPACE_MATERIAL, ArmorItem.Type.CHESTPLATE, p);
        }

        @Override
        public ItemAttributeModifiers getDefaultAttributeModifiers() {
            if (modifiers == null) {
                ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder();
                for (ItemAttributeModifiers.Entry e : super.getDefaultAttributeModifiers().modifiers()) b.add(e.attribute(), e.modifier(), e.slot());
                b.add(Attributes.BLOCK_BREAK_SPEED, new AttributeModifier(Starhaven.id("carapace_dig"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.CHEST);
                b.add(Attributes.BURNING_TIME, new AttributeModifier(Starhaven.id("carapace_fire"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.CHEST);
                modifiers = b.build();
            }
            return modifiers;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
            tooltip(tooltip, "hollowmaw_carapace");
        }
    }

    // ------------------------------------------------------------------ the bow

    /** A bow whose arrows fly {@value #SPEED}× as fast and far straighter (and so hit harder, as fast arrows do). */
    public static final class GyreBow extends BowItem {
        public static final float SPEED = 1.35f, SPREAD = 0.25f;

        public GyreBow(Item.Properties p) {
            super(p);
        }

        @Override
        protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float velocity, float inaccuracy, float angle,
                                       LivingEntity target) {
            super.shootProjectile(shooter, projectile, index, velocity * SPEED, inaccuracy * SPREAD, angle, target);
        }

        @Override
        public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
            return repair.is(AncientItems.ANCIENT_ALLOY_INGOT);
        }

        @Override
        public int getEnchantmentValue() {
            return 15;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
            tooltip(tooltip, "gyre_bow");
        }
    }
}
