package com.starhaven.ancient;

import com.starhaven.Starhaven;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/**
 * Stage 7E sounds: the ruins' mechanisms and traps, the guardians' voices and the tells of their attacks. Every one is
 * synthesised by {@code tools/audio/generate_audio_stage7_ancient.py} (no recordings, no vanilla samples).
 */
public final class AncientSounds {

    // the ruins
    public static final SoundEvent WARD = reg("ancient.ward");
    public static final SoundEvent DIAL = reg("ancient.dial");
    public static final SoundEvent SOCKET = reg("ancient.socket");
    public static final SoundEvent[] TONES = {reg("ancient.tone_0"), reg("ancient.tone_1"), reg("ancient.tone_2"), reg("ancient.tone_3")};
    public static final SoundEvent FAIL = reg("ancient.fail");
    public static final SoundEvent SOLVED = reg("ancient.solved");
    public static final SoundEvent SEAL_OPEN = reg("ancient.seal_open");
    public static final SoundEvent VENT_HISS = reg("ancient.vent_hiss");
    public static final SoundEvent VENT_BURST = reg("ancient.vent_burst");
    public static final SoundEvent CRUMBLE = reg("ancient.crumble");
    public static final SoundEvent RELIQUARY = reg("ancient.reliquary");
    public static final SoundEvent RUIN_AMBIENT = reg("ancient.ruin_ambient");
    // guardian cores
    public static final SoundEvent GUARDIAN_WAKE = reg("ancient.guardian_wake");
    public static final SoundEvent GUARDIAN_RISE = reg("ancient.guardian_rise");
    public static final SoundEvent GUARDIAN_REST = reg("ancient.guardian_rest");
    public static final SoundEvent GUARDIAN_FALL = reg("ancient.guardian_fall");
    // the sentinel
    public static final SoundEvent SENTINEL_IDLE = reg("ancient.sentinel.idle");
    public static final SoundEvent SENTINEL_WAKE = reg("ancient.sentinel.wake");
    public static final SoundEvent SENTINEL_CHARGE = reg("ancient.sentinel.charge");
    public static final SoundEvent SENTINEL_LEAP = reg("ancient.sentinel.leap");
    public static final SoundEvent SENTINEL_HURT = reg("ancient.sentinel.hurt");
    public static final SoundEvent SENTINEL_DEATH = reg("ancient.sentinel.death");
    // the three great guardians
    public static final SoundEvent BASTION_STEP = reg("ancient.bastion.step");
    public static final SoundEvent BASTION_WINDUP = reg("ancient.bastion.windup");
    public static final SoundEvent BASTION_SLAM = reg("ancient.bastion.slam");
    public static final SoundEvent BASTION_CHARGE = reg("ancient.bastion.charge");
    public static final SoundEvent BASTION_SHOCKWAVE = reg("ancient.bastion.shockwave");
    public static final SoundEvent BASTION_SPIN = reg("ancient.bastion.spin");
    public static final SoundEvent BASTION_HURT = reg("ancient.bastion.hurt");
    public static final SoundEvent BASTION_DEATH = reg("ancient.bastion.death");
    public static final SoundEvent MAW_ROAR = reg("ancient.maw.roar");
    public static final SoundEvent MAW_DIG = reg("ancient.maw.dig");
    public static final SoundEvent MAW_RUMBLE = reg("ancient.maw.rumble");
    public static final SoundEvent MAW_ERUPT = reg("ancient.maw.erupt");
    public static final SoundEvent MAW_RETCH = reg("ancient.maw.retch");
    public static final SoundEvent MAW_SPIT = reg("ancient.maw.spit");
    public static final SoundEvent MAW_SNAP = reg("ancient.maw.snap");
    public static final SoundEvent MAW_HURT = reg("ancient.maw.hurt");
    public static final SoundEvent MAW_DEATH = reg("ancient.maw.death");
    public static final SoundEvent GYRE_HUM = reg("ancient.gyre.hum");
    public static final SoundEvent GYRE_CHARGE = reg("ancient.gyre.charge");
    public static final SoundEvent GYRE_SHARD = reg("ancient.gyre.shard");
    public static final SoundEvent GYRE_PULL = reg("ancient.gyre.pull");
    public static final SoundEvent GYRE_BLAST = reg("ancient.gyre.blast");
    public static final SoundEvent GYRE_SWEEP = reg("ancient.gyre.sweep");
    public static final SoundEvent GYRE_HURT = reg("ancient.gyre.hurt");
    public static final SoundEvent GYRE_DEATH = reg("ancient.gyre.death");
    // the rewards
    public static final SoundEvent HAMMER_QUAKE = reg("ancient.hammer_quake");

    private AncientSounds() {}

    static void init() {}

    private static SoundEvent reg(String name) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, Starhaven.id(name), SoundEvent.createVariableRangeEvent(Starhaven.id(name)));
    }
}
