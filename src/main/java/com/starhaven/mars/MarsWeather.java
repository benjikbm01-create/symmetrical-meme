package com.starhaven.mars;

import com.starhaven.advancement.Milestones;
import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Martian dust storms. Calm most of the time; then a warning (90 s, with an alarm and a message), the storm itself
 * (4-6 minutes: visibility closes in, solar panels lose most of their output, oxygen use outdoors rises by half and
 * rovers slow down) and a short clearing. Stored on the Mars level and only advancing while someone is on Mars, so a
 * storm never happens while you are away (no unloaded simulation).
 */
public final class MarsWeather extends SavedData {

    public enum Phase { CALM, WARNING, STORM, CLEARING }

    public static final int WARNING_TICKS = 1800;
    public static final int CLEARING_TICKS = 600;
    private static final int FIRST_CALM = 12_000;          // 10 minutes after the first landing

    private Phase phase = Phase.CALM;
    private int left = FIRST_CALM;
    private int length = FIRST_CALM;
    private int storms;

    public static MarsWeather get(ServerLevel mars) {
        return mars.getDataStorage().computeIfAbsent(new SavedData.Factory<>(MarsWeather::new, MarsWeather::load, null), "starhaven_mars_weather");
    }

    public Phase phase() {
        return phase;
    }

    public int ticksLeft() {
        return left;
    }

    public int storms() {
        return storms;
    }

    /** 0 = clear, 1 = full storm. */
    public float intensity() {
        float t = 1 - left / (float) Math.max(1, length);
        return switch (phase) {
            case CALM -> 0;
            case WARNING -> 0.15f * t;
            case STORM -> Mth.clamp(t / 0.1f, 0.15f, 1);
            case CLEARING -> 1 - t;
        };
    }

    public void tick(ServerLevel mars) {
        if (mars.players().isEmpty()) return;          // paused while nobody is on Mars
        if (--left > 0) {
            if (left % 100 == 0) sync(mars);
            return;
        }
        // Stage 7H: with the game rule off no new storm begins (one under way still blows itself out)
        if (phase == Phase.CALM && !com.starhaven.environment.EnvironmentEvents.enabled(mars)) {
            left = 1200;
            return;
        }
        Phase next = switch (phase) {
            case CALM -> Phase.WARNING;
            case WARNING -> Phase.STORM;
            case STORM -> Phase.CLEARING;
            case CLEARING -> Phase.CALM;
        };
        enter(mars, next);
    }

    /** Moves to a phase now (also used by the automated tests). */
    public void enter(ServerLevel mars, Phase next) {
        phase = next;
        length = switch (next) {
            case CALM -> 30_000 + mars.random.nextInt(24_000);  // 25-45 minutes between storms
            case WARNING -> WARNING_TICKS;
            case STORM -> 4_800 + mars.random.nextInt(2_400);
            case CLEARING -> CLEARING_TICKS;
        };
        left = length;
        if (next == Phase.CALM) storms++;                    // a storm has passed (counted once, not per player)
        setDirty();
        for (ServerPlayer p : mars.players()) {
            switch (next) {
                case WARNING -> {
                    // the action bar, not chat: the HUD banner already counts down, and chat would cover the vehicle panel
                    p.displayClientMessage(Component.translatable("message.starhaven.storm_warning", WARNING_TICKS / 20)
                        .withStyle(ChatFormatting.GOLD), true);
                    p.playNotifySound(ModSounds.STORM_WARNING, SoundSource.AMBIENT, 1f, 1f);
                    Hints.show(p, "dust_storm");
                }
                case STORM -> p.displayClientMessage(Component.translatable("message.starhaven.storm_start").withStyle(ChatFormatting.RED), true);
                case CLEARING -> p.displayClientMessage(Component.translatable("message.starhaven.storm_clearing").withStyle(ChatFormatting.AQUA), true);
                case CALM -> Milestones.award(p, "dust_storm");
            }
        }
        sync(mars);
    }

    public void sync(ServerLevel mars) {
        for (ServerPlayer p : mars.players()) ModNetwork.sendWeather(p, phase.ordinal(), intensity(), left);
    }

    /** Solar output multiplier on Mars during a storm (dust in the air and on the panels). */
    public static double solarFactor(ServerLevel level) {
        if (!Planets.isMars(level) || Planets.isOrbit(level)) return 1;
        return 1 - 0.8 * get(level).intensity();
    }

    /** Current storm intensity at a level (0 outside Mars). */
    public static float intensity(ServerLevel level) {
        return Planets.isMars(level) && !Planets.isOrbit(level) ? get(level).intensity() : 0;
    }

    // ------------------------------------------------------------------ persistence

    private static MarsWeather load(CompoundTag tag, HolderLookup.Provider registries) {
        MarsWeather w = new MarsWeather();
        w.phase = Phase.values()[Mth.clamp(tag.getInt("Phase"), 0, Phase.values().length - 1)];
        w.left = Math.max(1, tag.getInt("Left"));
        w.length = Math.max(1, tag.getInt("Length"));
        w.storms = tag.getInt("Storms");
        return w;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Phase", phase.ordinal());
        tag.putInt("Left", left);
        tag.putInt("Length", length);
        tag.putInt("Storms", storms);
        return tag;
    }
}
