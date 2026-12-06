package com.starhaven.test;

import com.mojang.serialization.Dynamic;
import com.starhaven.Starhaven;
import com.starhaven.data.DataVersions;
import com.starhaven.data.Migrations;
import com.starhaven.elysian.ElysianItems;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Travel;
import com.starhaven.space.Upgrade;
import com.starhaven.survival.PlayerData;
import com.starhaven.survival.Suits;
import com.starhaven.wildlife.WildEffects;
import com.starhaven.wildlife.WildPotions;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.List;

/**
 * Radiation removed (DECISIONS 110 – 114): old saves with a dose load cleanly and are converted once; the retired gear
 * is not craftable, keeps its ids and salvages into its materials; the Jupiter system needs no shielding; nothing in
 * the world still speaks of a radiation hazard. (A player's time in Jupiter orbit, on Europa and on Mars runs on a real
 * server in the self-tests — the GameTest server has no Starhaven dimensions; flares and the cracked reactor core are
 * covered in HabitatGameTests and DeepSpaceGameTests.)
 */
public final class RadiationRemovedGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static int count(ServerPlayer p, Item item) {
        return p.getInventory().countItem(item);
    }

    private static void suitUp(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
    }

    /** A player tag written by 0.7 (data version 7) with a radiation dose loads, and the dose is gone when saved again. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void oldPlayerTagWithDoseLoadsCleanly(GameTestHelper h) {
        CompoundTag old = new CompoundTag();
        old.putInt("suit_oxygen", 240);
        ListTag disc = new ListTag();
        disc.add(StringTag.valueOf("research_jovian_radiation"));
        old.put("discoveries", disc);
        ListTag hints = new ListTag();
        hints.add(StringTag.valueOf("radiation"));
        hints.add(StringTag.valueOf("jovian_storm"));
        old.put("hints", hints);
        old.putBoolean("welcomed", true);
        old.putInt("radiation", 287);
        old.putInt("data_version", 7);
        var result = PlayerData.CODEC.parse(new Dynamic<>(NbtOps.INSTANCE, old));
        check(result.error().isEmpty(), "an old tag with a dose decodes: " + result.error().map(Object::toString).orElse(""));
        PlayerData d = result.getOrThrow();
        check(d.suitOxygen() == 240 && d.welcomed() && d.dataVersion() == 7 && d.hasDiscovered("research_jovian_radiation"),
            "everything else is kept: " + d);
        check(d.hasSeenHint("radiation"), "an old hint id is kept harmlessly (unlisted in the PDA)");
        Tag again = PlayerData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow();
        check(again instanceof CompoundTag c && !c.contains("radiation"), "the dose is not written again: " + again);
        check(!com.starhaven.guide.Hints.ALL.contains("radiation") && !com.starhaven.guide.Hints.ALL.contains("jovian_storm")
            && !com.starhaven.guide.Hints.ALL.contains("radiation_leak"), "no radiation hints are listed any more");
        h.succeed();
    }

    /** The one-time player migration v7 -> v8: suit module refunded, potions converted, effect cleared; never twice. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void playerMigrationConvertsRadiationGearOnce(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        suitUp(p);
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        chest.set(ModDataComponents.SUIT_MODULES, List.of(Suits.LIFE_SUPPORT, Suits.RETIRED_RADIATION_SHIELDING, Suits.THERMAL_LINING));
        ItemStack spare = new ItemStack(ModItems.SPACESUIT_CHESTPLATE);   // a second torso in the bag, also fitted
        spare.set(ModDataComponents.SUIT_MODULES, List.of(Suits.RETIRED_RADIATION_SHIELDING));
        p.getInventory().add(spare);
        p.getInventory().add(PotionContents.createItemStack(Items.POTION, WildPotions.RADIATION_WARD));
        p.getInventory().add(PotionContents.createItemStack(Items.SPLASH_POTION, WildPotions.LONG_RADIATION_WARD));
        ItemStack arrows = PotionContents.createItemStack(Items.TIPPED_ARROW, WildPotions.RADIATION_WARD);
        arrows.setCount(5);
        p.getInventory().add(arrows);
        p.getInventory().add(new ItemStack(ModItems.UPGRADE_RADIATION_SHIELDING));
        p.addEffect(new MobEffectInstance(WildEffects.RADIATION_WARD, 2000, 0));
        p.setAttached(ModAttachments.PLAYER, new PlayerData(200, List.of(), List.of(), true, DataVersions.NO_LOCAL_FLIGHT));
        int titanium = count(p, ModItems.TITANIUM_INGOT);

        Migrations.player(p);
        PlayerData d = p.getAttachedOrCreate(ModAttachments.PLAYER);
        check(d.dataVersion() == DataVersions.CURRENT && DataVersions.CURRENT == DataVersions.NO_RADIATION, "version 8 recorded");
        check(d.suitOxygen() == 200, "the suit's air is not touched (no free air): " + d.suitOxygen());
        check(Suits.modules(chest).equals(List.of(Suits.LIFE_SUPPORT, Suits.THERMAL_LINING)), "worn suit: the module came out " + Suits.modules(chest));
        check(Suits.modules(spare).isEmpty(), "the spare torso's module came out too");
        check(count(p, ModItems.TITANIUM_INGOT) - titanium == 8 && count(p, Items.GOLD_INGOT) == 4 && count(p, ModItems.CIRCUIT_BOARD) == 2,
            "two modules refunded: 8 titanium, 4 gold, 2 circuit boards");
        int awkward = 0, ward = 0;
        for (ItemStack s : p.getInventory().items) {
            PotionContents c = s.get(DataComponents.POTION_CONTENTS);
            if (c != null && c.is(Potions.AWKWARD)) awkward += s.getCount();
            if (com.starhaven.survival.RadiationRetired.wardPotion(s)) ward++;
        }
        check(ward == 0 && awkward == 2, "two Radiation Ward bottles became Awkward Potions (" + awkward + ")");
        check(count(p, ElysianItems.VITALIS_ROOT) == 2, "plus their Vitalis Root back");
        check(count(p, Items.TIPPED_ARROW) == 0 && count(p, Items.ARROW) == 5, "the tipped arrows are plain arrows");
        check(!p.hasEffect(WildEffects.RADIATION_WARD), "the inert effect is cleared");
        check(count(p, ModItems.UPGRADE_RADIATION_SHIELDING) == 1, "a retired item in the bag waits to be salvaged by its owner");

        // never twice: a module put back by hand (as an old chest might hold) is not refunded by the migration again
        chest.set(ModDataComponents.SUIT_MODULES, List.of(Suits.RETIRED_RADIATION_SHIELDING));
        int gold = count(p, Items.GOLD_INGOT);
        Migrations.player(p);
        check(count(p, Items.GOLD_INGOT) == gold, "the migration does not run twice");
        // ... but the once-a-second check frees the slot of a suit that is worn (the module's own refund, once)
        com.starhaven.survival.RadiationRetired.tick(p);
        check(Suits.modules(chest).isEmpty() && count(p, Items.GOLD_INGOT) == gold + 2, "a worn suit gives an old module back once");
        com.starhaven.survival.RadiationRetired.tick(p);
        check(count(p, Items.GOLD_INGOT) == gold + 2, "and only once");
        h.succeed();
    }

    /** The three retired items: ids kept, no recipe anywhere, hidden, salvaged by use; the potion is no longer brewed. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void retiredRadiationGearIsNotCraftableAndSalvages(GameTestHelper h) {
        List<Item> retired = List.of(ModItems.SUIT_RADIATION_SHIELDING, ModItems.UPGRADE_RADIATION_SHIELDING, ModItems.HABITAT_RADIATION_LINING);
        for (Item i : retired) {
            check(BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(Starhaven.MOD_ID), i + " keeps its id");
            for (FabricatorRecipe r : FabricatorRecipes.all()) check(r.result() != i, "no Fabricator recipe makes " + i + ": " + r.id());
            for (var holder : h.getLevel().getRecipeManager().getRecipes()) {
                check(!holder.value().getResultItem(h.getLevel().registryAccess()).is(i), "no crafting recipe makes " + i + ": " + holder.id());
            }
        }
        for (String id : List.of("suit_radiation_shielding", "suit_radiation_shielding_archive", "upgrade_radiation_shielding", "habitat_radiation_lining")) {
            check(FabricatorRecipes.byId(id).isEmpty(), "no blueprint " + id);
        }
        check(FabricatorRecipes.byId("energy_cell_jovian").filter(r -> "research_jovian_radiation".equals(r.requiresDiscovery())).isPresent(),
            "the Jovian research still unlocks something (the Jovian Energy Cell)");
        for (WildPotions.Mix m : WildPotions.MIXES) {
            check(!m.to().equals(WildPotions.RADIATION_WARD) && !m.to().equals(WildPotions.LONG_RADIATION_WARD), "Radiation Ward is not brewed");
        }
        check(BuiltInRegistries.POTION.containsKey(Starhaven.id("radiation_ward")) && BuiltInRegistries.MOB_EFFECT.containsKey(Starhaven.id("radiation_ward")),
            "the potion and effect ids stay registered");

        ServerPlayer p = h.makeMockServerPlayerInLevel();
        // the suit module: never installed, salvaged instead
        suitUp(p);
        check(Suits.install(p, Suits.RETIRED_RADIATION_SHIELDING).equals("message.starhaven.module_retired"), "the module cannot be installed");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SUIT_RADIATION_SHIELDING));
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(count(p, ModItems.SUIT_RADIATION_SHIELDING) == 0 && count(p, ModItems.TITANIUM_INGOT) == 4 && count(p, Items.GOLD_INGOT) == 2
            && count(p, ModItems.CIRCUIT_BOARD) == 1 && Suits.modules(p.getItemBySlot(EquipmentSlot.CHEST)).isEmpty(),
            "the suit module salvages into 4 titanium, 2 gold, 1 circuit board");
        p.getInventory().clearContent();
        // the ship upgrade
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.UPGRADE_RADIATION_SHIELDING));
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(count(p, ModItems.UPGRADE_RADIATION_SHIELDING) == 0 && count(p, ModItems.IRIDIUM_INGOT) == 3 && count(p, ModItems.TITANIUM_INGOT) == 6
            && count(p, ModItems.WATER_CANISTER) == 2, "the ship upgrade salvages into 3 iridium, 6 titanium, 2 water canisters");
        p.getInventory().clearContent();
        // the habitat lining: a stack of 3 (recipes made two from 1 iridium, 1 canister, 2 panels)
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HABITAT_RADIATION_LINING, 3));
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        check(count(p, ModItems.HABITAT_RADIATION_LINING) == 0 && count(p, ModItems.STRUCTURAL_PANEL) == 3 && count(p, ModItems.IRIDIUM_INGOT) == 2
            && count(p, ModItems.WATER_CANISTER) == 2, "3 linings salvage into 3 panels, 2 iridium, 2 water canisters");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Jupiter orbit and Europa need only the Deep-Space Drive; the retired upgrade fits no ship and changes nothing. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void formerlyGatedDestinationsNeedNoShielding(GameTestHelper h) {
        for (Planet.Hazard hz : Planet.Hazard.values()) check(!hz.name().equals("RADIATION"), "no radiation hazard exists");
        for (Planet p : Planets.ALL) check(p.hazards().stream().noneMatch(x -> x.name().contains("RADIATION")), p.id() + " lists no radiation");
        for (ShipClass c : ShipClass.values()) check(!Upgrade.RADIATION_SHIELDING.fits(c), "the retired upgrade fits no " + c);
        var server = h.getLevel().getServer();
        SimpleContainer slots = new SimpleContainer(3);
        slots.setItem(0, new ItemStack(ModItems.UPGRADE_DEEP_SPACE_DRIVE));
        slots.setItem(1, new ItemStack(ModItems.UPGRADE_FUEL_POD));
        ShipStats plain = ShipStats.of(ShipClass.KESTREL, slots);
        for (String dest : List.of("jupiter_orbit", "europa")) {
            var opt = Travel.options(server, new Travel.Ship(plain, Planets.ASTEROID_BELT, plain.fuelCapacity(), 100, true, -1, true))
                .stream().filter(o -> o.planet().equals(dest)).findFirst().orElseThrow();
            check(opt.problem() == null || !opt.problem().getString().contains("Radiation"),
                dest + " without Radiation Shielding: " + (opt.problem() == null ? "open" : opt.problem().getString()));
        }
        var jup = Travel.options(server, new Travel.Ship(plain, Planets.ASTEROID_BELT, plain.fuelCapacity(), 100, true, -1, true))
            .stream().filter(o -> o.planet().equals("jupiter_orbit") && o.kind() == Travel.Kind.NEW_STATION).findFirst().orElseThrow();
        check(jup.problem() == null, "Jupiter orbit (new station) is in reach with drive and fuel pod alone: " + jup.problem());
        // an old ship that still carries the upgrade: it is ignored (no effect), and nothing else changes
        SimpleContainer old = new SimpleContainer(3);
        old.setItem(0, new ItemStack(ModItems.UPGRADE_DEEP_SPACE_DRIVE));
        old.setItem(1, new ItemStack(ModItems.UPGRADE_FUEL_POD));
        old.setItem(2, new ItemStack(ModItems.UPGRADE_RADIATION_SHIELDING));
        ShipStats withOld = ShipStats.of(ShipClass.KESTREL, old);
        check(!withOld.has(Upgrade.RADIATION_SHIELDING) && withOld.fuelCapacity() == plain.fuelCapacity()
            && withOld.fuelCost(Planets.EARTH_ORBIT, Planets.JUPITER_ORBIT) == plain.fuelCost(Planets.EARTH_ORBIT, Planets.JUPITER_ORBIT),
            "an installed old upgrade has no effect");
        h.succeed();
    }
}
