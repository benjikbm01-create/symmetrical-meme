package com.starhaven.elysian;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Items of the Elysian system: block items, the crops' seeds and harvests, the resources, the three research samples
 * from the Pathfinder sites, the two medicines (Vitalis Salve, Reef Tonic) and the Gossamer Glider.
 */
public final class ElysianItems {

    /** Creative tab order (the "Starhaven: Elysian" tab). */
    static final List<Item> TAB = new ArrayList<>();

    // ---------------------------------------------------------------- Zephyria
    public static final Item ZEPHYR_STONE = block(ElysianBlocks.ZEPHYR_STONE);
    public static final Item AEROLITH = block(ElysianBlocks.AEROLITH);
    public static final Item ZEPHYR_TURF = block(ElysianBlocks.ZEPHYR_TURF);
    public static final Item ZEPHYR_SOIL = block(ElysianBlocks.ZEPHYR_SOIL);
    public static final Item CLOUDWOOD = block(ElysianBlocks.CLOUDWOOD);
    public static final Item CLOUDWOOD_PLANKS = block(ElysianBlocks.CLOUDWOOD_PLANKS);
    public static final Item PLUME_LEAVES = block(ElysianBlocks.PLUME_LEAVES);
    public static final Item WINDGLASS = block(ElysianBlocks.WINDGLASS);
    public static final Item ZEPHYR_GRASS = block(ElysianBlocks.ZEPHYR_GRASS);
    public static final Item SKYBLOSSOM = block(ElysianBlocks.SKYBLOSSOM);
    public static final Item GOSSAMER_PUFF = block(ElysianBlocks.GOSSAMER_PUFF);
    public static final Item CASCADE_FERN = block(ElysianBlocks.CASCADE_FERN);
    public static final Item CLIFFBELL = block(ElysianBlocks.CLIFFBELL);
    public static final Item UPDRAFT_TURBINE = block(ElysianBlocks.UPDRAFT_TURBINE);
    public static final Item GOSSAMER_SEEDS = seeds("gossamer_seeds", ElysianBlocks.GOSSAMER_CROP);
    /** Gossamer silk: Zephyria's unique fibre, light as air and stronger than steel wire. */
    public static final Item GOSSAMER_SILK = simple("gossamer_silk", new Item.Properties());
    /** Windglass shard: lightning-fused glass-ceramic, heat-proof and light: aerospace parts. */
    public static final Item WINDGLASS_SHARD = simple("windglass_shard", new Item.Properties());
    public static final Item AEROSTAT_LOG = register("aerostat_log", new Sample("aerostat_log", new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final Item GOSSAMER_GLIDER = register("gossamer_glider", new GliderItem(new Item.Properties().durability(600).rarity(Rarity.UNCOMMON)));

    // ---------------------------------------------------------------- Aurora
    public static final Item AURORA_STONE = block(ElysianBlocks.AURORA_STONE);
    public static final Item AURORA_TURF = block(ElysianBlocks.AURORA_TURF);
    public static final Item AURORA_SOIL = block(ElysianBlocks.AURORA_SOIL);
    public static final Item GLOWWOOD = block(ElysianBlocks.GLOWWOOD);
    public static final Item GLOWWOOD_PLANKS = block(ElysianBlocks.GLOWWOOD_PLANKS);
    public static final Item GLOWWOOD_LEAVES = block(ElysianBlocks.GLOWWOOD_LEAVES);
    public static final Item DUSKBLOOM_LEAVES = block(ElysianBlocks.DUSKBLOOM_LEAVES);
    public static final Item BIOLUME_LAMP = block(ElysianBlocks.BIOLUME_LAMP);
    public static final Item PRISM_GRASS = block(ElysianBlocks.PRISM_GRASS);
    public static final Item AURORA_LILY = block(ElysianBlocks.AURORA_LILY);
    public static final Item LUMEN_FERN = block(ElysianBlocks.LUMEN_FERN);
    public static final Item MISTREED = block(ElysianBlocks.MISTREED);
    public static final Item GLOWCAP = block(ElysianBlocks.GLOWCAP);
    public static final Item VITALIS_SEEDS = seeds("vitalis_seeds", ElysianBlocks.VITALIS_CROP);
    /** Vitalis root: the medicinal root of Aurora's meadows (the Vitalis Salve). */
    public static final Item VITALIS_ROOT = simple("vitalis_root", new Item.Properties());
    public static final Item SWEETGLOW_SEEDS = seeds("sweetglow_seeds", ElysianBlocks.SWEETGLOW_CROP);
    /** Sweetglow berry: food that lets you see in the dark for a while. */
    public static final Item SWEETGLOW_BERRY = simple("sweetglow_berry", new Item.Properties().food(new FoodProperties.Builder()
        .nutrition(4).saturationModifier(0.6f).alwaysEdible().effect(new MobEffectInstance(MobEffects.NIGHT_VISION, 900, 0), 1.0f).build()));
    /** Biolume: luminous gel from glowcaps. Lamps; the Vitalis Salve. */
    public static final Item BIOLUME = simple("biolume", new Item.Properties());
    public static final Item VITALIS_SALVE = register("vitalis_salve", new Medicine("vitalis_salve", new Item.Properties().stacksTo(16), 6f,
        List.of(new MobEffectInstance(MobEffects.REGENERATION, 200, 0)),
        List.of(MobEffects.POISON, MobEffects.WEAKNESS, MobEffects.CONFUSION, MobEffects.HUNGER, MobEffects.WITHER, MobEffects.DIG_SLOWDOWN)));
    public static final Item BIOSURVEY_SAMPLE = register("biosurvey_sample", new Sample("biosurvey_sample", new Item.Properties().rarity(Rarity.UNCOMMON)));

    // ---------------------------------------------------------------- Pelagia
    public static final Item PELAGIA_TUFF = block(ElysianBlocks.PELAGIA_TUFF);
    public static final Item PELAGIA_SAND = block(ElysianBlocks.PELAGIA_SAND);
    public static final Item PELAGIA_SOIL = block(ElysianBlocks.PELAGIA_SOIL);
    public static final Item CORALSTONE = block(ElysianBlocks.CORALSTONE);
    public static final Item CORALSTONE_BRICKS = block(ElysianBlocks.CORALSTONE_BRICKS);
    public static final Item SUNREEF_CORAL = block(ElysianBlocks.SUNREEF_CORAL);
    public static final Item SPIRALPALM = block(ElysianBlocks.SPIRALPALM);
    public static final Item SPIRALPALM_FRONDS = block(ElysianBlocks.SPIRALPALM_FRONDS);
    public static final Item SUNFROND = block(ElysianBlocks.SUNFROND);
    public static final Item TIDEBLOOM = block(ElysianBlocks.TIDEBLOOM);
    public static final Item BRIGHTKELP = block(ElysianBlocks.BRIGHTKELP);
    public static final Item WAVE_GENERATOR = block(ElysianBlocks.WAVE_GENERATOR);
    public static final Item SEAGRAPE_CUTTING = seeds("seagrape_cutting", ElysianBlocks.SEAGRAPE_CROP);
    public static final Item SEAGRAPE = simple("seagrape", new Item.Properties().food(new FoodProperties.Builder()
        .nutrition(3).saturationModifier(0.5f).fast().build()));
    public static final Item REEF_TONIC = register("reef_tonic", new Medicine("reef_tonic", new Item.Properties().stacksTo(16), 4f,
        List.of(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1800, 0)),
        List.of(MobEffects.POISON, MobEffects.CONFUSION, MobEffects.HUNGER)));
    public static final Item REEF_SURVEY_CORE = register("reef_survey_core", new Sample("reef_survey_core", new Item.Properties().rarity(Rarity.UNCOMMON)));

    private ElysianItems() {}

    static void init() {}

    private static Item simple(String name, Item.Properties p) {
        return register(name, new HintItem(name, p));
    }

    private static Item seeds(String name, Block crop) {
        return register(name, new ItemNameBlockItem(crop, new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
                tip.add(Component.translatable("tooltip.starhaven." + name).withStyle(ChatFormatting.GRAY));
            }
        });
    }

    private static Item block(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return register(name, new HintBlockItem(block, name, new Item.Properties()));
    }

    private static Item register(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        TAB.add(registered);
        return registered;
    }

    /** A research sample from a Pathfinder site: carrying one for the first time earns the Elysian survey milestone. */
    public static class Sample extends HintItem {
        public Sample(String id, Properties p) {
            super(id, p);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            if (!level.isClientSide && entity instanceof ServerPlayer p && level.getGameTime() % 40 == 0) {
                Milestones.award(p, "elysian_survey");
            }
        }
    }

    /**
     * A medicine you drink: heals at once, adds its effects and clears the listed ailments; the bottle comes back.
     * Both are renewable (crops and reef plants), made in the Fabricator.
     */
    public static class Medicine extends HintItem {
        private final float heal;
        private final List<MobEffectInstance> effects;
        private final List<Holder<MobEffect>> cures;

        public Medicine(String id, Properties p, float heal, List<MobEffectInstance> effects, List<Holder<MobEffect>> cures) {
            super(id, p);
            this.heal = heal;
            this.effects = effects;
            this.cures = cures;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.DRINK;
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity entity) {
            return 32;
        }

        @Override
        public SoundEvent getDrinkingSound() {
            return SoundEvents.HONEY_DRINK;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
            if (!level.isClientSide) {
                user.heal(heal);
                for (Holder<MobEffect> cure : cures) user.removeEffect(cure);
                for (MobEffectInstance e : effects) user.addEffect(new MobEffectInstance(e));
                if (user instanceof ServerPlayer sp) Milestones.award(sp, "elysian_medicine");
            }
            if (user instanceof Player p && p.getAbilities().instabuild) return stack;
            stack.shrink(1);
            if (stack.isEmpty()) return new ItemStack(Items.GLASS_BOTTLE);
            if (user instanceof Player p && !p.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) p.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            return stack;
        }
    }

    /**
     * Gossamer Glider: a canopy of gossamer silk on a windglass frame. Held in either hand while falling, it opens and
     * lets you float down (slow falling), costing durability while open; shift to fold it and drop. Common code: the
     * effect is applied by the server and synced, so the client never predicts on its own.
     */
    public static class GliderItem extends HintItem {
        public GliderItem(Properties p) {
            super("gossamer_glider", p);
        }

        /** Airborne and dropping (the server knows the fall from the player's moves), not sneaking, not flying. */
        public static boolean gliding(Player p) {
            if (p.onGround() || p.isInWater() || p.isFallFlying() || p.getAbilities().flying || p.getVehicle() != null || p.isShiftKeyDown()) {
                return false;
            }
            return p.fallDistance > 1.0f || p.hasEffect(MobEffects.SLOW_FALLING);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
            if (level.isClientSide || !(entity instanceof ServerPlayer p)) return;
            boolean held = selected || p.getOffhandItem() == stack;
            if (!held || !gliding(p)) return;
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 12, 0, false, false, true));
            p.resetFallDistance();
            if (level.getGameTime() % 20 == 0) {
                stack.hurtAndBreak(1, p, p.getOffhandItem() == stack ? net.minecraft.world.entity.EquipmentSlot.OFFHAND
                    : net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            }
            if (level.getGameTime() % 40 == 0) Milestones.award(p, "elysian_glider");
        }
    }
}
