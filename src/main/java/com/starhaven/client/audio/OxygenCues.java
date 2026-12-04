package com.starhaven.client.audio;

import com.starhaven.client.ClientState;
import com.starhaven.block.MachineBlock;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Oxygen sounds the client can tell from synced state (the server already plays refills and the low/critical warnings;
 * {@link AudioMixer} rate-limits their repeats):
 * <ul>
 *   <li>suit pressurises: the helmet seals as you step from breathable air into vacuum with the full suit on;</li>
 *   <li>tank depleted: one of your oxygen tanks runs dry while others still have air;</li>
 *   <li>emergency reserve: the last tank runs dry and you are on the suit's own supply;</li>
 *   <li>air rushing out: the habitat or craft air you breathe drops sharply (a breach), then a leak hiss while it keeps
 *   falling;</li>
 *   <li>generator loop: working Oxygen Generators within 16 blocks bubble (at most three loops).</li>
 * </ul>
 * Each cue has a cooldown so none can chatter.
 */
public final class OxygenCues {

    private static Breathing.Air lastAir = Breathing.Air.ATMOSPHERE;
    private static boolean lastSealed;
    private static int lastTanksWithAir = -1;
    private static int lastSupply = -1;
    private static long pressuriseAt, depletedAt, reserveAt, escapeAt;
    private static LoopSound leak;
    private static int leakTicks;
    private static final Map<BlockPos, LoopSound> generators = new HashMap<>();
    private static int ticks;

    private OxygenCues() {}

    /** Whether the helmet is sealed: the full suit on, with no breathable air around you. */
    static boolean sealed(LocalPlayer p) {
        return p != null && p.isAlive() && !p.isSpectator() && ClientState.air == Breathing.Air.VACUUM
            && Oxygen.wearsFullSuit(p);
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !p.isAlive()) return;
        long now = mc.level.getGameTime();
        ticks++;
        Breathing.Air air = ClientState.air;
        boolean sealed = sealed(p);
        if (sealed && !lastSealed && lastAir != Breathing.Air.VACUUM && now - pressuriseAt > 100) {
            pressuriseAt = now;
            Sfx.play(Sfx.head(ModSounds.OXYGEN_SUIT_PRESSURISE, SoundSource.PLAYERS, 0.7f, 1f));
        }
        int withAir = 0;
        for (ItemStack t : Oxygen.tanks(p)) if (Oxygen.stored(t) > 0) withAir++;
        if (lastTanksWithAir > 0 && withAir < lastTanksWithAir && air == Breathing.Air.VACUUM) {
            if (withAir == 0 && Oxygen.suit(p) > 0 && now - reserveAt > 200) {
                reserveAt = now;
                Sfx.play(Sfx.head(ModSounds.OXYGEN_TANK_DEPLETED, SoundSource.PLAYERS, 0.8f, 1f));
                Sfx.play(Sfx.head(ModSounds.OXYGEN_RESERVE, SoundSource.PLAYERS, 0.85f, 1f));
            } else if (now - depletedAt > 60) {
                depletedAt = now;
                Sfx.play(Sfx.head(ModSounds.OXYGEN_TANK_DEPLETED, SoundSource.PLAYERS, 0.8f, 1f));
            }
        }
        lastTanksWithAir = withAir;
        breach(mc, p, air, now);
        lastAir = air;
        lastSealed = sealed;
        if (ticks % 20 == 0) generators(mc, p);
    }

    /** A sharp fall of the air you breathe (at least 8 % of the habitat or craft in one update) is a breach. */
    private static void breach(Minecraft mc, LocalPlayer p, Breathing.Air air, long now) {
        int supply = ClientState.supply, cap = ClientState.supplyCapacity;
        boolean enclosed = air == Breathing.Air.HABITAT || air == Breathing.Air.VESSEL || air == Breathing.Air.SHELTER;
        if (enclosed && cap > 0 && lastSupply >= 0 && supply >= 0) {
            int drop = lastSupply - supply;
            if (drop > Math.max(20, cap * 8 / 100) && now - escapeAt > 200) {
                escapeAt = now;
                Sfx.play(Sfx.head(ModSounds.OXYGEN_ESCAPE, SoundSource.PLAYERS, 0.9f, 1f));
            }
            if (drop > Math.max(4, cap / 200)) leakTicks = 60;           // still falling fast: keep the hiss going
        }
        lastSupply = enclosed ? supply : -1;
        if (leakTicks > 0) {
            leakTicks--;
            if (leak == null) {
                leak = new LoopSound("leak", ModSounds.OXYGEN_LEAK, SoundSource.PLAYERS, null, true, 20);
                leak.target(0.45f, 1f);
                mc.getSoundManager().play(leak);
                AudioLog.log("loop leak start");
            }
        } else if (leak != null) {
            leak.release();
            leak = null;
        }
    }

    /** Working Oxygen Generators nearby (their LIT state is synced to the client). */
    private static void generators(Minecraft mc, LocalPlayer p) {
        Map<BlockPos, Double> found = new HashMap<>();
        BlockPos at = p.blockPosition();
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk c = mc.level.getChunkSource().getChunk(cx + dx, cz + dz, false);
                if (c == null) continue;
                for (BlockEntity be : c.getBlockEntities().values()) {
                    if (!(be instanceof OxygenGeneratorBlockEntity)) continue;
                    var st = be.getBlockState();
                    if (!st.hasProperty(MachineBlock.LIT) || !st.getValue(MachineBlock.LIT)) continue;
                    double d = be.getBlockPos().distSqr(at);
                    if (d < 16 * 16) found.put(be.getBlockPos().immutable(), d);
                }
            }
        }
        var nearest = found.entrySet().stream().sorted(Map.Entry.comparingByValue()).limit(3).map(Map.Entry::getKey).toList();
        for (Iterator<Map.Entry<BlockPos, LoopSound>> it = generators.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (!nearest.contains(e.getKey())) {
                e.getValue().release();
                it.remove();
            }
        }
        for (BlockPos pos : nearest) {
            if (generators.containsKey(pos)) continue;
            LoopSound s = new LoopSound("generator " + pos.toShortString(), ModSounds.OXYGEN_GENERATOR, SoundSource.BLOCKS, null, false, 20)
                .at(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            s.target(0.6f, 1f);
            generators.put(pos, s);
            mc.getSoundManager().play(s);
            AudioLog.log("loop generator start at {}", pos.toShortString());
        }
    }

    /** Stop everything (death, leaving the world, changing dimension). */
    public static void stopAll() {
        if (leak != null) leak.kill();
        leak = null;
        leakTicks = 0;
        for (LoopSound s : generators.values()) s.kill();
        generators.clear();
        lastSupply = -1;
        lastTanksWithAir = -1;
        lastAir = Breathing.Air.ATMOSPHERE;
        lastSealed = false;
    }
}
