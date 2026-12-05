package com.starhaven.wildlife;

import com.starhaven.Starhaven;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Stage 7F: the three status effects of the alien potions (the others use vanilla effects). None touches oxygen, fuel
 * or power, and none replaces equipment:
 * <ul>
 *   <li><b>Radiation Ward</b> ({@code radiation_ward}): the radiation dose builds half as fast (the suit's Radiation
 *       Shielding and a lined habitat still do the real work; see {@code SurvivalTicker.radiation});</li>
 *   <li><b>Hushed Step</b> ({@code hushed}): wildlife does not notice you — skittish animals stay, territorial ones do
 *       not warn, hunters only notice you within 3 blocks — until you hurt one;</li>
 *   <li><b>Quillguard</b> ({@code quillguard}): something that strikes you in melee is pricked back (2 damage, +1 per
 *       level).</li>
 * </ul>
 */
public final class WildEffects {

    @Nullable public static Holder<MobEffect> RADIATION_WARD;
    @Nullable public static Holder<MobEffect> HUSHED;
    @Nullable public static Holder<MobEffect> QUILLGUARD;

    private WildEffects() {}

    /** A plain effect: what it does is checked where it matters (radiation, wildlife goals, the damage event). */
    static final class Plain extends MobEffect {
        Plain(MobEffectCategory category, int colour) {
            super(category, colour);
        }
    }

    static void init() {
        RADIATION_WARD = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Starhaven.id("radiation_ward"),
            new Plain(MobEffectCategory.BENEFICIAL, 0x7FD04A));
        HUSHED = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Starhaven.id("hushed"),
            new Plain(MobEffectCategory.BENEFICIAL, 0x6A5A9A));
        QUILLGUARD = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Starhaven.id("quillguard"),
            new Plain(MobEffectCategory.BENEFICIAL, 0xC86A2A));
        // Quillguard: a melee attacker (the direct attacker is the one that struck) is pricked back
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (taken <= 0 || QUILLGUARD == null || !entity.hasEffect(QUILLGUARD)) return;
            if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker == entity || !attacker.isAlive()) return;
            int level = entity.getEffect(QUILLGUARD).getAmplifier();
            attacker.hurt(entity.damageSources().thorns(entity), 2 + level);
        });
    }

    /** Whether radiation builds half as fast for this player (Radiation Ward). */
    public static boolean radiationWard(LivingEntity e) {
        return RADIATION_WARD != null && e.hasEffect(RADIATION_WARD);
    }
}
