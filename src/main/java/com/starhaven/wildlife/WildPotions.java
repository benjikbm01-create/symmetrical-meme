package com.starhaven.wildlife;

import com.starhaven.Starhaven;
import com.starhaven.elysian.ElysianItems;
import com.starhaven.nyx.NyxItems;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 7F: six alien potions brewed in an ordinary Brewing Stand from an Awkward Potion and an alien ingredient, each
 * with a longer version (redstone) and Delving with a stronger one (glowstone); gunpowder makes them splash and
 * dragon's breath lingering, as in vanilla. Plus an alien route to vanilla Fire Resistance (an Ember Gland).
 * Durations are vanilla-like (1:30–3:00, long 4:00–8:00). Deliberately <b>no</b> oxygen, water-breathing or
 * suit-replacing potion: finite oxygen and the suit modules stay what they are.
 *
 * <table>
 *   <tr><th>potion</th><th>ingredient (where from)</th><th>effect</th></tr>
 *   <tr><td>Skystride</td><td>Buoyant Gel (Cloudbells, Puffkins, Lantern Bells)</td><td>Jump Boost I + Slow Falling</td></tr>
 *   <tr><td>Tidecurrent</td><td>Shimmer Scale (Sunskippers, Reefdarts, Frostglints)</td><td>Dolphin's Grace</td></tr>
 *   <tr><td>Delving</td><td>Delver Claw (Ash Delvers)</td><td>Haste I (II strong)</td></tr>
 *   <tr><td>Quillguard</td><td>Predator Fang (Thornmaws, Ribbonjaws and the hunters)</td><td>melee attackers are pricked</td></tr>
 *   <tr><td>Hushed Step</td><td>Shadebloom (a Noctis flower)</td><td>wildlife does not notice you</td></tr>
 * </table>
 * Radiation Ward ({@code radiation_ward}, {@code long_radiation_ward}) was retired with radiation (DECISIONS 111): the
 * potion ids stay registered so old potions load, but nothing brews them any more, and {@code RadiationRetired} turns
 * one a player carries into an Awkward Potion plus the Vitalis Root it took.
 */
public final class WildPotions {

    public record Mix(Holder<Potion> from, Item ingredient, Holder<Potion> to) {}

    public static Holder<Potion> SKYSTRIDE, LONG_SKYSTRIDE, TIDECURRENT, LONG_TIDECURRENT, DELVING, LONG_DELVING, STRONG_DELVING,
        QUILLGUARD, LONG_QUILLGUARD, RADIATION_WARD, LONG_RADIATION_WARD, HUSHED, LONG_HUSHED;

    /** Every brewing step this workstream adds (also read by the GameTests and the PDA). */
    public static final List<Mix> MIXES = new ArrayList<>();

    private WildPotions() {}

    private static Holder<Potion> potion(String id, String name, MobEffectInstance... effects) {
        return Registry.registerForHolder(BuiltInRegistries.POTION, Starhaven.id(id), new Potion(name, effects));
    }

    private static MobEffectInstance e(Holder<net.minecraft.world.effect.MobEffect> effect, int seconds, int amp) {
        return new MobEffectInstance(effect, seconds * 20, amp);
    }

    static void init() {
        SKYSTRIDE = potion("skystride", "starhaven_skystride", e(MobEffects.JUMP, 90, 0), e(MobEffects.SLOW_FALLING, 90, 0));
        LONG_SKYSTRIDE = potion("long_skystride", "starhaven_skystride", e(MobEffects.JUMP, 240, 0), e(MobEffects.SLOW_FALLING, 240, 0));
        TIDECURRENT = potion("tidecurrent", "starhaven_tidecurrent", e(MobEffects.DOLPHINS_GRACE, 90, 0));
        LONG_TIDECURRENT = potion("long_tidecurrent", "starhaven_tidecurrent", e(MobEffects.DOLPHINS_GRACE, 240, 0));
        DELVING = potion("delving", "starhaven_delving", e(MobEffects.DIG_SPEED, 180, 0));
        LONG_DELVING = potion("long_delving", "starhaven_delving", e(MobEffects.DIG_SPEED, 480, 0));
        STRONG_DELVING = potion("strong_delving", "starhaven_delving", e(MobEffects.DIG_SPEED, 90, 1));
        QUILLGUARD = potion("quillguard", "starhaven_quillguard", e(WildEffects.QUILLGUARD, 90, 0));
        LONG_QUILLGUARD = potion("long_quillguard", "starhaven_quillguard", e(WildEffects.QUILLGUARD, 240, 0));
        RADIATION_WARD = potion("radiation_ward", "starhaven_radiation_ward", e(WildEffects.RADIATION_WARD, 180, 0));
        LONG_RADIATION_WARD = potion("long_radiation_ward", "starhaven_radiation_ward", e(WildEffects.RADIATION_WARD, 480, 0));
        HUSHED = potion("hushed", "starhaven_hushed", e(WildEffects.HUSHED, 120, 0));
        LONG_HUSHED = potion("long_hushed", "starhaven_hushed", e(WildEffects.HUSHED, 300, 0));

        mix(Potions.AWKWARD, WildItems.BUOYANT_GEL, SKYSTRIDE);
        mix(SKYSTRIDE, Items.REDSTONE, LONG_SKYSTRIDE);
        mix(Potions.AWKWARD, WildItems.SHIMMER_SCALE, TIDECURRENT);
        mix(TIDECURRENT, Items.REDSTONE, LONG_TIDECURRENT);
        mix(Potions.AWKWARD, WildItems.DELVER_CLAW, DELVING);
        mix(DELVING, Items.REDSTONE, LONG_DELVING);
        mix(DELVING, Items.GLOWSTONE_DUST, STRONG_DELVING);
        mix(Potions.AWKWARD, WildItems.PREDATOR_FANG, QUILLGUARD);
        mix(QUILLGUARD, Items.REDSTONE, LONG_QUILLGUARD);
        mix(Potions.AWKWARD, NyxItems.SHADEBLOOM, HUSHED);
        mix(HUSHED, Items.REDSTONE, LONG_HUSHED);
        // an alien route to a vanilla potion: the heat animals' gland instead of magma cream
        mix(Potions.AWKWARD, WildItems.EMBER_GLAND, Potions.FIRE_RESISTANCE);

        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            for (Mix m : MIXES) builder.addMix(m.from(), m.ingredient(), m.to());
        });
    }

    private static void mix(Holder<Potion> from, Item ingredient, Holder<Potion> to) {
        MIXES.add(new Mix(from, ingredient, to));
    }

    /** The five brewable new potion types (base versions), for the PDA and the GameTests (Radiation Ward is retired). */
    public static List<Holder<Potion>> bases() {
        return List.of(SKYSTRIDE, TIDECURRENT, DELVING, QUILLGUARD, HUSHED);
    }
}
