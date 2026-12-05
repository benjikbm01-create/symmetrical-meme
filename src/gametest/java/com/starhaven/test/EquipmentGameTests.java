package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.config.StarhavenConfig;
import com.starhaven.equipment.EquipmentAbilities;
import com.starhaven.equipment.EquipmentItems;
import com.starhaven.equipment.Family;
import com.starhaven.equipment.FamilyItem;
import com.starhaven.equipment.FamilyTools;
import com.starhaven.equipment.SuitSeal;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.Suits;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stage 7D equipment: every family item is vanilla equipment in every respect (tags, enchanting, exclusivity, anvil
 * repair, Mending, armour values) and every ability does exactly what its tooltip says, with no duplicated drops;
 * family armour never supplies oxygen and only seals against vacuum when sealed with a spacesuit piece; recipes are
 * taught when the material is picked up. Also writes {@code equipment-balance.txt} (every family against Netherite).
 */
public class EquipmentGameTests implements FabricGameTest {

    private static void check(boolean c, String message) {
        if (!c) throw new GameTestAssertException(message);
    }

    private static Holder<Enchantment> ench(ServerLevel level, ResourceKey<Enchantment> key) {
        return level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    private static String id(Item i) {
        return BuiltInRegistries.ITEM.getKey(i).getPath();
    }

    private static List<Item> family() {
        List<Item> out = new ArrayList<>(EquipmentItems.all());
        out.remove(EquipmentItems.SUIT_SEAL_KIT);
        return out;
    }

    private static void wear(net.minecraft.world.entity.LivingEntity p, Item helmet, Item chest, Item legs, Item boots) {
        p.setItemSlot(EquipmentSlot.HEAD, helmet == null ? ItemStack.EMPTY : new ItemStack(helmet));
        p.setItemSlot(EquipmentSlot.CHEST, chest == null ? ItemStack.EMPTY : new ItemStack(chest));
        p.setItemSlot(EquipmentSlot.LEGS, legs == null ? ItemStack.EMPTY : new ItemStack(legs));
        p.setItemSlot(EquipmentSlot.FEET, boots == null ? ItemStack.EMPTY : new ItemStack(boots));
        equipmentChanged(p);
    }

    /** Applies the worn items' attribute modifiers now, as the entity's next tick would (vanilla detectEquipmentUpdates). */
    static void equipmentChanged(net.minecraft.world.entity.LivingEntity e) {
        try {
            var m = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("detectEquipmentUpdates");
            m.setAccessible(true);
            m.invoke(e);
        } catch (ReflectiveOperationException ex) {
            throw new GameTestAssertException("detectEquipmentUpdates: " + ex);
        }
    }

    private static Item[] set(Family f) {
        String n = f.id();
        return new Item[]{item(n + "_helmet"), item(n + "_chestplate"), item(n + "_leggings"), item(n + "_boots")};
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.get(Starhaven.id(path));
    }

    // ------------------------------------------------------------------ vanilla conventions

    /** Every item sits in its vanilla tool/armour tag (enchanting, trims), has enchantability and a repair material. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void familyItemsAreVanillaEquipment(GameTestHelper h) {
        Map<String, TagKey<Item>> tags = Map.of("sword", ItemTags.SWORDS, "pickaxe", ItemTags.PICKAXES, "axe", ItemTags.AXES,
            "shovel", ItemTags.SHOVELS, "hoe", ItemTags.HOES, "helmet", ItemTags.HEAD_ARMOR, "chestplate", ItemTags.CHEST_ARMOR,
            "leggings", ItemTags.LEG_ARMOR, "boots", ItemTags.FOOT_ARMOR);
        int n = 0;
        for (Item i : family()) {
            String path = id(i);
            String piece = path.substring(path.indexOf('_') + 1);
            check(new ItemStack(i).is(tags.get(piece)), path + " is not in " + tags.get(piece).location());
            check(i.getEnchantmentValue() > 0, path + " cannot be enchanted");
            check(i instanceof FamilyItem, path + " is not a family item");
            Item material = i instanceof TieredItem t ? t.getTier().getRepairIngredient().getItems()[0].getItem()
                : ((ArmorItem) i).getMaterial().value().repairIngredient().get().getItems()[0].getItem();
            check(i.isValidRepairItem(new ItemStack(i), new ItemStack(material)), path + " not repairable with " + id(material));
            check(BuiltInRegistries.ITEM.getKey(material).getNamespace().equals(Starhaven.MOD_ID), path + " repairs with a vanilla item");
            if (i instanceof ArmorItem) {
                check(new ItemStack(i).is(ItemTags.TRIMMABLE_ARMOR), path + " cannot be trimmed");
                check(new ItemStack(i).is(SuitSeal.SEALABLE), path + " cannot be sealed");
            }
            n++;
        }
        check(n == 35, "35 family items, found " + n);
        check(Set.of(Family.values()).size() == 6, "six families");
        h.succeed();
    }

    /** Every vanilla enchantment that belongs on the item applies; ones that do not are refused; the table offers some. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void vanillaEnchantmentsApply(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        List<ResourceKey<Enchantment>> tool = List.of(Enchantments.EFFICIENCY, Enchantments.FORTUNE, Enchantments.SILK_TOUCH,
            Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.VANISHING_CURSE);
        List<ResourceKey<Enchantment>> sword = List.of(Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS,
            Enchantments.KNOCKBACK, Enchantments.FIRE_ASPECT, Enchantments.LOOTING, Enchantments.SWEEPING_EDGE, Enchantments.UNBREAKING,
            Enchantments.MENDING, Enchantments.VANISHING_CURSE);
        List<ResourceKey<Enchantment>> armor = List.of(Enchantments.PROTECTION, Enchantments.FIRE_PROTECTION, Enchantments.BLAST_PROTECTION,
            Enchantments.PROJECTILE_PROTECTION, Enchantments.THORNS, Enchantments.UNBREAKING, Enchantments.MENDING,
            Enchantments.BINDING_CURSE, Enchantments.VANISHING_CURSE);
        Map<String, List<ResourceKey<Enchantment>>> extra = Map.of(
            "helmet", List.of(Enchantments.RESPIRATION, Enchantments.AQUA_AFFINITY),
            "leggings", List.of(Enchantments.SWIFT_SNEAK),
            "boots", List.of(Enchantments.FEATHER_FALLING, Enchantments.DEPTH_STRIDER, Enchantments.FROST_WALKER, Enchantments.SOUL_SPEED),
            "axe", List.of(Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS));
        var tableTag = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getTag(EnchantmentTags.IN_ENCHANTING_TABLE).orElseThrow();
        RandomSource random = RandomSource.create(7);
        int checked = 0;
        for (Item i : family()) {
            String path = id(i);
            String piece = path.substring(path.indexOf('_') + 1);
            ItemStack stack = new ItemStack(i);
            List<ResourceKey<Enchantment>> want = new ArrayList<>(i instanceof ArmorItem ? armor : piece.equals("sword") ? sword : tool);
            want.addAll(extra.getOrDefault(piece, List.of()));
            for (ResourceKey<Enchantment> k : want) {
                check(ench(level, k).value().canEnchant(stack), path + " refuses " + k.location());
                checked++;
            }
            // what does not belong is refused
            List<ResourceKey<Enchantment>> never = new ArrayList<>(List.of(Enchantments.POWER, Enchantments.LOYALTY, Enchantments.LURE));
            never.add(i instanceof ArmorItem ? Enchantments.EFFICIENCY : Enchantments.PROTECTION);
            if (!piece.equals("boots")) never.add(Enchantments.FEATHER_FALLING);
            if (!piece.equals("sword")) never.add(Enchantments.LOOTING);
            for (ResourceKey<Enchantment> k : never) check(!ench(level, k).value().canEnchant(stack), path + " accepts " + k.location());
            // the enchanting table offers something at level 30
            boolean offered = false;
            for (int t = 0; t < 5 && !offered; t++) offered = !EnchantmentHelper.selectEnchantment(random, stack, 30, tableTag.stream()).isEmpty();
            check(offered, path + ": the enchanting table offers nothing");
        }
        // exclusivity is preserved
        check(!EnchantmentHelper.isEnchantmentCompatible(List.of(ench(level, Enchantments.FORTUNE)), ench(level, Enchantments.SILK_TOUCH)),
            "Fortune and Silk Touch must exclude each other");
        check(!EnchantmentHelper.isEnchantmentCompatible(List.of(ench(level, Enchantments.PROTECTION)), ench(level, Enchantments.FIRE_PROTECTION)),
            "Protection kinds must exclude each other");
        check(!EnchantmentHelper.isEnchantmentCompatible(List.of(ench(level, Enchantments.DEPTH_STRIDER)), ench(level, Enchantments.FROST_WALKER)),
            "Depth Strider and Frost Walker must exclude each other");
        Starhaven.LOG.info("[gametest] equipment enchantments: {} item/enchantment pairs accepted", checked);
        h.succeed();
    }

    /** Anvil: a Silk Touch book on a Fortune family pickaxe is refused; repair with the material works and costs levels. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void anvilRepairAndExclusives(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        ContainerLevelAccess access = ContainerLevelAccess.create(level, h.absolutePos(new BlockPos(1, 1, 1)));
        // exclusives
        ItemStack pick = new ItemStack(EquipmentItems.INFERNITE_PICKAXE);
        pick.enchant(ench(level, Enchantments.FORTUNE), 3);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        stored.set(ench(level, Enchantments.SILK_TOUCH), 1);
        book.set(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
        AnvilMenu anvil = new AnvilMenu(1, p.getInventory(), access);
        anvil.getSlot(AnvilMenu.INPUT_SLOT).set(pick);
        anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(book);
        anvil.createResult();
        ItemStack result = anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem();
        check(result.isEmpty() || EnchantmentHelper.getItemEnchantmentLevel(ench(level, Enchantments.SILK_TOUCH), result) == 0,
            "Silk Touch was added to a Fortune pickaxe: " + result.getEnchantments());
        // compatible book is accepted (the anvil works at all on family tools)
        ItemStack book2 = new ItemStack(Items.ENCHANTED_BOOK);
        ItemEnchantments.Mutable stored2 = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        stored2.set(ench(level, Enchantments.EFFICIENCY), 4);
        book2.set(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS, stored2.toImmutable());
        anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(book2);
        anvil.createResult();
        result = anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem();
        check(EnchantmentHelper.getItemEnchantmentLevel(ench(level, Enchantments.EFFICIENCY), result) == 4, "Efficiency book refused");
        // repair: every family item with its own material
        int repaired = 0;
        for (Item i : family()) {
            ItemStack worn = new ItemStack(i);
            worn.setDamageValue(worn.getMaxDamage() - 1);
            Item material = i instanceof TieredItem t ? t.getTier().getRepairIngredient().getItems()[0].getItem()
                : ((ArmorItem) i).getMaterial().value().repairIngredient().get().getItems()[0].getItem();
            AnvilMenu a = new AnvilMenu(2, p.getInventory(), access);
            a.getSlot(AnvilMenu.INPUT_SLOT).set(worn);
            a.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(new ItemStack(material, 1));
            a.createResult();
            ItemStack out = a.getSlot(AnvilMenu.RESULT_SLOT).getItem();
            check(out.is(i) && out.getDamageValue() < worn.getDamageValue() && a.getCost() > 0,
                id(i) + " not repaired by " + id(material) + ": " + out + " cost " + a.getCost());
            check(worn.getMaxDamage() - 1 - out.getDamageValue() == Math.min(worn.getDamageValue(), worn.getMaxDamage() / 4),
                id(i) + ": one material repairs a quarter");
            repaired++;
        }
        check(repaired == 35, "repaired " + repaired);
        h.succeed();
    }

    /** Mending repairs family equipment from experience orbs. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void mendingRepairs(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        for (Item i : List.of(EquipmentItems.FERRITE_PICKAXE, EquipmentItems.CRYO_SWORD, EquipmentItems.ABYSSAL_HELMET, EquipmentItems.VERDANT_BOOTS)) {
            ItemStack stack = new ItemStack(i);
            stack.setDamageValue(200);
            stack.enchant(ench(level, Enchantments.MENDING), 1);
            EquipmentSlot slot = i instanceof ArmorItem a ? a.getEquipmentSlot() : EquipmentSlot.MAINHAND;
            p.setItemSlot(slot, stack);
            p.takeXpDelay = 0;
            ExperienceOrb orb = new ExperienceOrb(level, p.getX(), p.getY(), p.getZ(), 10);
            level.addFreshEntity(orb);
            orb.playerTouch(p);
            check(p.getItemBySlot(slot).getDamageValue() < 200, id(i) + " not mended: " + p.getItemBySlot(slot).getDamageValue());
            p.setItemSlot(slot, ItemStack.EMPTY);
        }
        h.succeed();
    }

    /** Armour values as designed (defence, toughness, knockback resistance) on a real player. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void armorValues(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Map<Family, double[]> want = Map.of(Family.TITANIUM, new double[]{15, 4, 0}, Family.INFERNITE, new double[]{19, 8, 0},
            Family.FERRITE, new double[]{18, 10, 0.2}, Family.ABYSSAL, new double[]{13, 4, 0}, Family.CRYO, new double[]{15, 6, 0});
        for (var e : want.entrySet()) {
            Item[] s = set(e.getKey());
            wear(p, s[0], s[1], s[2], s[3]);
            EquipmentAbilities.tick(p);
            double armor = p.getAttributeValue(Attributes.ARMOR), tough = p.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            double kb = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue();
            double setKb = e.getKey() == Family.FERRITE ? EquipmentAbilities.FERRITE_SET_KNOCKBACK : 0;
            check(Math.abs(armor - e.getValue()[0]) < 1e-6, e.getKey() + " armour " + armor);
            check(Math.abs(tough - e.getValue()[1]) < 1e-6, e.getKey() + " toughness " + tough);
            check(Math.abs(kb - e.getValue()[2] - setKb) < 1e-6, e.getKey() + " knockback resistance " + kb);
            // never above netherite
            check(armor <= 20 && tough < 12, e.getKey() + " outclasses netherite");
        }
        wear(p, null, null, null, EquipmentItems.VERDANT_BOOTS);
        check(p.getAttributeValue(Attributes.ARMOR) == 1, "verdant boots armour");
        h.succeed();
    }

    /** Full-set bonuses switch on with the fourth piece and off the moment one comes off. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void setBonusesSwitch(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        double base = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Item[] t = set(Family.TITANIUM);
        wear(p, t[0], t[1], t[2], t[3]);
        EquipmentAbilities.tick(p);
        check(p.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(EquipmentAbilities.TITANIUM_SET), "titanium set bonus missing");
        check(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - base * (1 + EquipmentAbilities.TITANIUM_SET_SPEED)) < 1e-6,
            "titanium set speed " + p.getAttributeValue(Attributes.MOVEMENT_SPEED));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        equipmentChanged(p);
        EquipmentAbilities.tick(p);
        check(!p.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(EquipmentAbilities.TITANIUM_SET), "bonus stayed after a piece came off");
        check(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - base) < 1e-6, "speed back to normal");
        // ferrite and infernite set bonuses, and the per-piece weight
        Item[] f = set(Family.FERRITE);
        wear(p, f[0], f[1], f[2], f[3]);
        EquipmentAbilities.tick(p);
        check(p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).hasModifier(EquipmentAbilities.FERRITE_SET), "ferrite set bonus");
        check(p.getAttributeValue(Attributes.MOVEMENT_SPEED) < base, "ferrite armour is heavy");
        Item[] i = set(Family.INFERNITE);
        wear(p, i[0], i[1], i[2], i[3]);
        EquipmentAbilities.tick(p);
        check(!p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).hasModifier(EquipmentAbilities.FERRITE_SET), "ferrite bonus stayed");
        check(p.getAttribute(Attributes.BURNING_TIME).hasModifier(EquipmentAbilities.INFERNITE_SET), "infernite set bonus");
        check(p.getAttributeValue(Attributes.BURNING_TIME) < 0.5, "infernite burning " + p.getAttributeValue(Attributes.BURNING_TIME));
        // the sea set: water movement on every piece
        Item[] a = set(Family.ABYSSAL);
        wear(p, a[0], a[1], a[2], a[3]);
        EquipmentAbilities.tick(p);
        check(Math.abs(p.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) - 0.6) < 1e-6, "abyssal swimming "
            + p.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY));
        check(!p.getAttribute(Attributes.BURNING_TIME).hasModifier(EquipmentAbilities.INFERNITE_SET), "infernite bonus stayed");
        h.succeed();
    }

    /** Protection points per piece, against the right damage only, and under the vanilla 80 % cap. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void armorProtectsWithinTheVanillaCap(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        var src = level.damageSources();
        Item[] t = set(Family.TITANIUM);
        wear(p, t[0], t[1], t[2], t[3]);
        check(EquipmentAbilities.protection(p, src.fall()) == 8, "titanium vs fall " + EquipmentAbilities.protection(p, src.fall()));
        check(EquipmentAbilities.protection(p, src.inFire()) == 0, "titanium vs fire");
        Item[] i = set(Family.INFERNITE);
        wear(p, i[0], i[1], i[2], i[3]);
        check(EquipmentAbilities.protection(p, src.lava()) == 12 && EquipmentAbilities.protection(p, src.onFire()) == 12, "infernite vs fire");
        check(EquipmentAbilities.protection(p, src.freeze()) == 0, "infernite vs cold");
        Item[] c = set(Family.CRYO);
        wear(p, c[0], c[1], c[2], c[3]);
        check(EquipmentAbilities.protection(p, src.freeze()) == 12, "cryo vs cold");
        Item[] f = set(Family.FERRITE);
        wear(p, f[0], f[1], f[2], f[3]);
        check(EquipmentAbilities.protection(p, src.fallingBlock(null)) == 12 && EquipmentAbilities.protection(p, src.explosion(null, null)) == 12,
            "ferrite vs mining hazards");
        // real damage on a wearer (a zombie: a fresh player is spawn-invulnerable): a fall bypasses armour points but
        // not protection; the titanium set's 8 points take 32 % off
        Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        wear(z, t[0], t[1], t[2], t[3]);
        z.setHealth(20);
        z.invulnerableTime = 0;
        z.hurt(src.fall(), 10f);
        check(Math.abs(z.getHealth() - (20 - 6.8f)) < 0.01, "titanium fall damage: health " + z.getHealth());
        // with Feather Falling IV (12 points) the total hits the vanilla cap of 20 points (80 %), not more
        ItemStack boots = new ItemStack(t[3]);
        boots.enchant(ench(level, Enchantments.FEATHER_FALLING), 4);
        z.setItemSlot(EquipmentSlot.FEET, boots);
        z.setHealth(20);
        z.invulnerableTime = 0;
        z.hurt(src.fall(), 10f);
        check(Math.abs(z.getHealth() - 18f) < 0.01, "capped at 80 %: health " + z.getHealth());
        // control: the same fall on the bare zombie
        wear(z, null, null, null, null);
        z.setHealth(20);
        z.invulnerableTime = 0;
        z.hurt(src.fall(), 10f);
        check(Math.abs(z.getHealth() - 10f) < 0.01, "control fall: health " + z.getHealth());
        h.succeed();
    }

    // ------------------------------------------------------------------ abilities

    /** Auto-smelting: after Fortune, one for one, never with Silk Touch or while sneaking, nothing without a recipe. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void autoSmeltRespectsSilkTouchAndFortune(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
        BlockState ore = Blocks.IRON_ORE.defaultBlockState();
        level.setBlock(at, ore, 3);
        ItemStack forge = new ItemStack(EquipmentItems.INFERNITE_PICKAXE);
        // plain: one ingot, no raw iron
        List<ItemStack> plain = Block.getDrops(ore, level, at, null, p, forge);
        check(plain.size() == 1 && plain.get(0).is(Items.IRON_INGOT) && plain.get(0).getCount() == 1, "plain: " + plain);
        // the drop list maps one for one (a stack of 3 raw iron becomes 3 ingots, gold 2 -> 2)
        List<ItemStack> mapped = EquipmentAbilities.smelt(List.of(new ItemStack(Items.RAW_IRON, 3), new ItemStack(Items.RAW_GOLD, 2),
            new ItemStack(Items.DIRT, 4)), level, p, forge);
        check(mapped.get(0).is(Items.IRON_INGOT) && mapped.get(0).getCount() == 3 && mapped.get(1).is(Items.GOLD_INGOT)
            && mapped.get(1).getCount() == 2 && mapped.get(2).is(Items.DIRT) && mapped.get(2).getCount() == 4, "mapping " + mapped);
        // Silk Touch: the ore itself
        ItemStack silk = forge.copy();
        silk.enchant(ench(level, Enchantments.SILK_TOUCH), 1);
        List<ItemStack> silky = Block.getDrops(ore, level, at, null, p, silk);
        check(silky.size() == 1 && silky.get(0).is(Items.IRON_ORE), "silk touch: " + silky);
        // sneaking keeps drops raw
        p.setShiftKeyDown(true);
        List<ItemStack> raw = Block.getDrops(ore, level, at, null, p, forge);
        check(raw.size() == 1 && raw.get(0).is(Items.RAW_IRON), "sneaking: " + raw);
        p.setShiftKeyDown(false);
        // Fortune III: the same distribution as a Fortune III diamond pickaxe gives raw iron, never more than 4
        ItemStack fortune = forge.copy();
        fortune.enchant(ench(level, Enchantments.FORTUNE), 3);
        ItemStack diamond = new ItemStack(Items.DIAMOND_PICKAXE);
        diamond.enchant(ench(level, Enchantments.FORTUNE), 3);
        int ingots = 0, raws = 0, runs = 600, max = 0;
        for (int r = 0; r < runs; r++) {
            for (ItemStack s : Block.getDrops(ore, level, at, null, p, fortune)) {
                check(s.is(Items.IRON_INGOT), "fortune smelt gave " + s);
                ingots += s.getCount();
                max = Math.max(max, s.getCount());
            }
            for (ItemStack s : Block.getDrops(ore, level, at, null, p, diamond)) raws += s.getCount();
        }
        double a = ingots / (double) runs, b = raws / (double) runs;
        check(max <= 4, "more than Fortune III allows: " + max);
        check(Math.abs(a - b) < 0.25 && a > 1.6, "Fortune averages differ: smelted " + a + " vs raw " + b);
        // a shovel smelts sand to glass; an ordinary diamond tool smelts nothing
        BlockState sand = Blocks.SAND.defaultBlockState();
        level.setBlock(at, sand, 3);
        List<ItemStack> glass = Block.getDrops(sand, level, at, null, p, new ItemStack(EquipmentItems.INFERNITE_SHOVEL));
        check(glass.size() == 1 && glass.get(0).is(Items.GLASS), "shovel: " + glass);
        check(Block.getDrops(ore, level, at, null, p, new ItemStack(Items.DIAMOND_PICKAXE)).get(0).is(Items.RAW_IRON), "diamond pick");
        Starhaven.LOG.info("[gametest] equipment auto-smelt: Fortune III over {} breaks: {} ingots smelted vs {} raw (max {})", runs, ingots, raws, max);
        h.succeed();
    }

    private static ServerPlayer miner(GameTestHelper h, BlockPos stand, float yaw, float pitch, Item tool) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, yaw, pitch);
        p.setYRot(yaw);
        p.setXRot(pitch);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
        return p;
    }

    /** Excavation: the 3×3 face, each block paid in durability; nothing harder, no block entities; sneaking mines one. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void excavationDigsThePlane(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // a 3x3 stone wall at z = 4 (x 1..3, y 1..3), the miner at z = 1 looking south (+z)
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
        h.setBlock(new BlockPos(3, 3, 4), Blocks.OBSIDIAN);              // much harder: stays
        h.setBlock(new BlockPos(1, 3, 4), Blocks.BARREL);                // a block entity: stays
        ServerPlayer p = miner(h, h.absolutePos(new BlockPos(2, 1, 1)), 0f, 0f, EquipmentItems.FERRITE_PICKAXE);
        check(EquipmentAbilities.facing(p) == Direction.Axis.Z, "facing " + EquipmentAbilities.facing(p));
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(2, 2, 4)));
        int gone = 0;
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) if (h.getBlockState(new BlockPos(x, y, 4)).isAir()) gone++;
        check(gone == 7, "excavated " + gone + " of the 7 stone blocks");
        h.assertBlockPresent(Blocks.OBSIDIAN, new BlockPos(3, 3, 4));
        h.assertBlockPresent(Blocks.BARREL, new BlockPos(1, 3, 4));
        check(p.getMainHandItem().getDamageValue() == 7, "durability paid per block: " + p.getMainHandItem().getDamageValue());
        // sneaking: one block only
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 2; y++) h.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        p.setShiftKeyDown(true);
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(2, 1, 5)));
        int left = 0;
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 2; y++) if (!h.getBlockState(new BlockPos(x, y, 5)).isAir()) left++;
        check(left == 5, "sneaking mined more than one: " + left + " left");
        p.setShiftKeyDown(false);
        // the excavation pace: slower while excavating, full speed while sneaking
        EquipmentAbilities.tick(p);
        check(Math.abs(p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) - EquipmentAbilities.EXCAVATION_PACE) < 1e-6, "excavation pace");
        p.setShiftKeyDown(true);
        EquipmentAbilities.tick(p);
        check(Math.abs(p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) - 1.0) < 1e-6, "sneaking pace");
        // looking down: the horizontal plane
        p.setXRot(80f);
        check(EquipmentAbilities.facing(p) == Direction.Axis.Y, "looking down");
        h.succeed();
    }

    /** Water mining: full speed under water and floating with the tool (or the full sea set); vanilla slowdown without. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void waterMiningSpeed(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 0; x <= 3; x++) for (int y = 1; y <= 4; y++) for (int z = 0; z <= 3; z++) h.setBlock(new BlockPos(x, y, z), Blocks.WATER);
        ServerPlayer p = miner(h, h.absolutePos(new BlockPos(1, 2, 1)), 0f, 0f, Items.DIAMOND_PICKAXE);
        p.setOnGround(false);
        p.baseTick();
        check(p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER), "the miner's eyes are under water");
        BlockState stone = Blocks.STONE.defaultBlockState();
        float diamond = p.getDestroySpeed(stone);
        check(Math.abs(diamond - 8f * 0.2f / 5f) < 1e-4, "vanilla slowdown under water, floating: " + diamond);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EquipmentItems.ABYSSAL_PICKAXE));
        float abyssal = p.getDestroySpeed(stone);
        check(Math.abs(abyssal - EquipmentItems.ABYSSAL_TIER.getSpeed()) < 1e-4, "abyssal pick under water: " + abyssal);
        // full sea set: any tool at full speed
        Item[] a = set(Family.ABYSSAL);
        wear(p, a[0], a[1], a[2], a[3]);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        check(Math.abs(p.getDestroySpeed(stone) - 8f) < 1e-4, "sea set: " + p.getDestroySpeed(stone));
        h.succeed();
    }

    /** Frostbite slows and bites heat-born creatures harder; the full cold set slows melee attackers. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void frostbiteAndFrostWard(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        Blaze blaze = h.spawnWithNoFreeWill(EntityType.BLAZE, new BlockPos(3, 1, 3));
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        FamilyTools.Sword sword = (FamilyTools.Sword) EquipmentItems.CRYO_SWORD;
        sword.hurtEnemy(new ItemStack(sword), zombie, p);
        check(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "frostbite did not slow");
        var src = level.damageSources().playerAttack(p);
        check(sword.getAttackDamageBonus(blaze, 7f, src) == FamilyTools.Sword.HEAT_BORN_BONUS, "no bonus against a blaze");
        check(sword.getAttackDamageBonus(zombie, 7f, src) == 0f, "bonus against a zombie");
        zombie.removeAllEffects();
        // frost ward on a wearer (a zombie in the full cold set, struck by another zombie)
        Zombie wearer = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 3));
        Item[] c = set(Family.CRYO);
        wear(wearer, c[0], c[1], c[2], c[3]);
        wearer.invulnerableTime = 0;
        wearer.hurt(level.damageSources().mobAttack(zombie), 2f);
        check(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "frost ward did not slow the attacker");
        // three pieces: no ward
        zombie.removeAllEffects();
        wearer.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        wearer.invulnerableTime = 0;
        wearer.hurt(level.damageSources().mobAttack(zombie), 2f);
        check(!zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "frost ward without the full set");
        // powder snow cannot freeze the wearer (vanilla freeze-immune wearables)
        wear(p, c[0], c[1], c[2], c[3]);
        check(!p.canFreeze(), "cryo armour should keep powder snow from freezing");
        h.succeed();
    }

    /** The harvesting hoe: ripe crops are harvested and replanted from their own seeds; unripe ones are left; 3×3 tilling. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void harvestAndReplant(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EquipmentItems.VERDANT_HOE));
        BlockPos soil = new BlockPos(2, 1, 2), crop = soil.above();
        h.setBlock(soil, Blocks.FARMLAND);
        h.setBlock(crop, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        BlockPos abs = h.absolutePos(crop);
        UseOnContext ctx = new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        check(p.getMainHandItem().useOn(ctx).consumesAction(), "harvest not done");
        BlockState after = h.getBlockState(crop);
        check(after.is(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(after) == 0, "not replanted: " + after);
        var items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(abs).inflate(2));
        check(items.stream().anyMatch(e -> e.getItem().is(Items.WHEAT)), "no wheat dropped");
        // unripe: nothing happens
        check(!p.getMainHandItem().useOn(ctx).consumesAction(), "harvested an unripe crop");
        check(((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(crop)) == 0, "unripe crop changed");
        // the replanting seed comes out of the harvest: [wheat, 2 seeds] -> [wheat, 1 seed]; no seed, no replanting
        List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT_SEEDS, 2)));
        check(FamilyTools.Hoe.takeSeed(drops, new ItemStack(Items.WHEAT_SEEDS)) && drops.size() == 2 && drops.get(1).getCount() == 1,
            "seed not taken from the harvest: " + drops);
        List<ItemStack> noSeed = new ArrayList<>(List.of(new ItemStack(Items.WHEAT)));
        check(!FamilyTools.Hoe.takeSeed(noSeed, new ItemStack(Items.WHEAT_SEEDS)) && noSeed.size() == 1, "a seed out of nothing");
        check(new ItemStack(Blocks.WHEAT.asItem()).is(Items.WHEAT_SEEDS), "wheat is planted from seeds");
        // 3x3 tilling
        for (int x = 4; x <= 6; x++) for (int z = 4; z <= 6; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
        ItemStack hoe = new ItemStack(EquipmentItems.VERDANT_HOE);
        p.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        BlockPos centre = h.absolutePos(new BlockPos(5, 1, 5));
        hoe.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(centre).add(0, 0.5, 0), Direction.UP, centre, false)));
        int tilled = 0;
        for (int x = 4; x <= 6; x++) for (int z = 4; z <= 6; z++) if (h.getBlockState(new BlockPos(x, 1, z)).is(Blocks.FARMLAND)) tilled++;
        check(tilled == 9, "tilled " + tilled + " of 9");
        check(hoe.getDamageValue() == 9, "tilling paid per block: " + hoe.getDamageValue());
        h.succeed();
    }

    /** Garden boots: farmland survives a landing that tramples it for anyone else. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void gardenBootsDoNotTrample(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        BlockPos a = h.absolutePos(new BlockPos(1, 1, 1)), b = h.absolutePos(new BlockPos(3, 1, 1));
        level.setBlock(a, Blocks.FARMLAND.defaultBlockState(), 3);
        level.setBlock(b, Blocks.FARMLAND.defaultBlockState(), 3);
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(EquipmentItems.VERDANT_BOOTS));
        for (int i = 0; i < 10; i++) Blocks.FARMLAND.fallOn(level, level.getBlockState(a), a, p, 3f);
        check(level.getBlockState(a).is(Blocks.FARMLAND), "the garden boots trampled farmland");
        p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        Blocks.FARMLAND.fallOn(level, level.getBlockState(b), b, p, 3f);
        check(level.getBlockState(b).is(Blocks.DIRT), "control: bare feet should trample");
        h.succeed();
    }

    // ------------------------------------------------------------------ the spacesuit

    /**
     * Ordinary family armour never seals and never supplies oxygen; sealed with a spacesuit piece it counts as that
     * piece, keeps its enchantments, takes over the suit's modules, and the suit's oxygen rules are unchanged.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void suitSealingKeepsTheOxygenRules(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Item[] t = set(Family.TITANIUM);
        wear(p, t[0], t[1], t[2], t[3]);
        check(!Oxygen.wearsFullSuit(p), "unsealed armour must not seal");
        check(Oxygen.totalCapacity(p) == 0 && Oxygen.total(p) == 0, "armour must never hold oxygen: " + Oxygen.totalCapacity(p));
        check(Suits.install(p, Suits.OXYGEN_RESERVE).equals("message.starhaven.module_need_suit"), "a module went into unsealed armour");
        // the real smithing recipe (data-driven): kit + enchanted, worn helmet + spacesuit helmet
        ItemStack helmet = new ItemStack(t[0]);
        helmet.enchant(ench(level, Enchantments.PROTECTION), 3);
        helmet.setDamageValue(17);
        SmithingRecipeInput in = new SmithingRecipeInput(new ItemStack(EquipmentItems.SUIT_SEAL_KIT), helmet, new ItemStack(ModItems.SPACESUIT_HELMET));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, in, level).orElseThrow(() -> new GameTestAssertException("no sealing recipe"));
        ItemStack sealedHelmet = recipe.value().assemble(in, level.registryAccess());
        check(sealedHelmet.is(t[0]) && SuitSeal.sealed(sealedHelmet), "not sealed: " + sealedHelmet);
        check(EnchantmentHelper.getItemEnchantmentLevel(ench(level, Enchantments.PROTECTION), sealedHelmet) == 3 && sealedHelmet.getDamageValue() == 17,
            "sealing lost enchantments or damage");
        // wrong combinations are refused
        check(level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, new SmithingRecipeInput(new ItemStack(EquipmentItems.SUIT_SEAL_KIT),
            new ItemStack(t[0]), new ItemStack(ModItems.SPACESUIT_BOOTS)), level).isEmpty(), "a helmet sealed with boots");
        check(level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, new SmithingRecipeInput(new ItemStack(EquipmentItems.SUIT_SEAL_KIT),
            sealedHelmet, new ItemStack(ModItems.SPACESUIT_HELMET)), level).isEmpty(), "sealed twice");
        check(level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, new SmithingRecipeInput(new ItemStack(EquipmentItems.SUIT_SEAL_KIT),
            new ItemStack(Items.IRON_HELMET), new ItemStack(ModItems.SPACESUIT_HELMET)), level).isEmpty(), "vanilla armour sealed");
        // a chestplate takes over the suit's modules and propellant
        ItemStack suitChest = new ItemStack(ModItems.SPACESUIT_CHESTPLATE);
        suitChest.set(ModDataComponents.SUIT_MODULES, List.of(Suits.OXYGEN_RESERVE, Suits.THERMAL_LINING));
        suitChest.set(ModDataComponents.JETPACK_FUEL, 77);
        ItemStack sealedChest = SuitSeal.seal(new ItemStack(t[1]), suitChest);
        check(Suits.modules(sealedChest).equals(List.of(Suits.OXYGEN_RESERVE, Suits.THERMAL_LINING))
            && sealedChest.getOrDefault(ModDataComponents.JETPACK_FUEL, 0) == 77, "modules not carried over");
        // mixed: sealed helmet + the rest of the spacesuit is a full suit
        p.setItemSlot(EquipmentSlot.HEAD, sealedHelmet);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        check(Oxygen.wearsFullSuit(p), "sealed helmet + spacesuit is a full suit");
        int capacitySuit = Oxygen.totalCapacity(p);
        check(capacitySuit == StarhavenConfig.SUIT_BASIC.get(), "suit capacity " + capacitySuit);
        // fully sealed family set: same capacity as the plain spacesuit (no oxygen from armour), modules work
        p.setItemSlot(EquipmentSlot.CHEST, sealedChest);
        p.setItemSlot(EquipmentSlot.LEGS, SuitSeal.seal(new ItemStack(t[2]), new ItemStack(ModItems.SPACESUIT_LEGGINGS)));
        p.setItemSlot(EquipmentSlot.FEET, SuitSeal.seal(new ItemStack(t[3]), new ItemStack(ModItems.SPACESUIT_BOOTS)));
        check(Oxygen.wearsFullSuit(p), "a fully sealed set is a full suit");
        check(Suits.has(p, Suits.OXYGEN_RESERVE) && Oxygen.suitCapacity(p) == StarhavenConfig.SUIT_IMPROVED.get(),
            "the Oxygen Reserve module works in a sealed chestplate");
        check(Oxygen.total(p) == Oxygen.suit(p), "sealed armour adds no oxygen: total " + Oxygen.total(p) + " suit " + Oxygen.suit(p));
        check(Suits.install(p, Suits.HELMET_LAMP).equals("message.starhaven.module_installed"), "module install into a sealed chestplate");
        check(Suits.install(p, Suits.MANEUVERING_UNIT).equals("message.starhaven.module_full"), "a fourth module must not fit");
        // one unsealed piece breaks the seal again
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(t[2]));
        check(!Oxygen.wearsFullSuit(p) && !Suits.has(p, Suits.OXYGEN_RESERVE), "an unsealed piece must break the suit");
        check(!Suits.isSuitPiece(new ItemStack(Items.NETHERITE_HELMET), EquipmentSlot.HEAD), "netherite is no suit piece");
        // the kit itself is a Fabricator blueprint (no research)
        var bp = FabricatorRecipes.byId("suit_seal_kit").orElseThrow();
        check(bp.result() == EquipmentItems.SUIT_SEAL_KIT && bp.requiresDiscovery() == null, "kit blueprint");
        h.succeed();
    }

    // ------------------------------------------------------------------ acquisition

    /** Picking up a family's material teaches its recipes (the vanilla recipe-book unlock advancement). */
    @GameTest(template = EMPTY_STRUCTURE)
    public void recipesUnlockOnPickup(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Map<Family, Item> materials = Map.of(Family.TITANIUM, ModItems.TITANIUM_INGOT,
            Family.INFERNITE, com.starhaven.obsidian.ObsidianItems.INFERNITE_INGOT, Family.FERRITE, com.starhaven.obsidian.ObsidianItems.FERRITE_INGOT,
            Family.ABYSSAL, com.starhaven.halcyon.HalcyonItems.ABYSSAL_NODULE, Family.CRYO, com.starhaven.nyx.NyxItems.CRYO_CRYSTAL,
            Family.VERDANT, com.starhaven.elysian.ElysianItems.VITALIS_ROOT);
        for (Family f : Family.values()) {
            List<Item> items = family().stream().filter(i -> ((FamilyItem) i).family() == f).toList();
            for (Item i : items) check(!p.getRecipeBook().contains(BuiltInRegistries.ITEM.getKey(i)), id(i) + " known too early");
            ItemStack stack = new ItemStack(materials.get(f));
            p.getInventory().add(stack.copy());
            CriteriaTriggers.INVENTORY_CHANGED.trigger(p, p.getInventory(), stack);
            for (Item i : items) {
                ResourceLocation rid = BuiltInRegistries.ITEM.getKey(i);
                check(p.getRecipeBook().contains(rid), id(i) + " not unlocked by " + id(materials.get(f)));
                check(p.server.getRecipeManager().byKey(rid).isPresent(), "no recipe " + rid);
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ balance table

    /** Writes every family against Netherite (numbers read from the items) to equipment-balance.txt. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void balanceTable(GameTestHelper h) {
        List<String> out = new ArrayList<>();
        out.add("| item | durability | mining speed | attack damage | attack speed | enchantability | armour | toughness | knockback res. |");
        out.add("|---|---|---|---|---|---|---|---|---|");
        List<Item> rows = new ArrayList<>(family());
        rows.addAll(List.of(Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE,
            Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.DIAMOND_PICKAXE,
            Items.DIAMOND_SWORD, Items.IRON_PICKAXE));
        for (Item i : rows) {
            ItemStack s = new ItemStack(i);
            String dmg = "", spd = "", armor = "", tough = "", kb = "", mine = "";
            if (i instanceof ArmorItem a) {
                armor = String.valueOf(a.getDefense());
                tough = String.valueOf(a.getToughness());
                kb = String.valueOf(a.getMaterial().value().knockbackResistance());
            } else {
                double[] d = {1, 4};
                s.forEachModifier(EquipmentSlot.MAINHAND, (attr, mod) -> {
                    if (attr.equals(Attributes.ATTACK_DAMAGE)) d[0] += mod.amount();
                    if (attr.equals(Attributes.ATTACK_SPEED)) d[1] += mod.amount();
                });
                dmg = String.format("%.1f", d[0]);
                spd = String.format("%.1f", d[1]);
                if (i instanceof TieredItem t && !(i instanceof net.minecraft.world.item.SwordItem)) mine = String.valueOf(t.getTier().getSpeed());
            }
            out.add("| " + BuiltInRegistries.ITEM.getKey(i) + " | " + s.getMaxDamage() + " | " + mine + " | " + dmg + " | " + spd + " | "
                + i.getEnchantmentValue() + " | " + armor + " | " + tough + " | " + kb + " |");
        }
        try {
            Files.write(Path.of("equipment-balance.txt"), out, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new GameTestAssertException("could not write the balance table: " + e);
        }
        // nothing beats netherite on its own terms: durability (except the deliberately durable, slow excavators),
        // armour sum, toughness, attack damage
        for (Item i : family()) {
            ItemStack s = new ItemStack(i);
            if (i instanceof TieredItem t) {
                check(t.getTier().getSpeed() < 9.0f, id(i) + " mines as fast as netherite");
                check(s.getMaxDamage() <= 2031 || FamilyItem.has(s, FamilyItem.Ability.EXCAVATE), id(i) + " outlasts netherite");
            }
        }
        h.succeed();
    }
}
