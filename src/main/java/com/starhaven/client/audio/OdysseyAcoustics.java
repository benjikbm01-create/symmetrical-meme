package com.starhaven.client.audio;

import com.starhaven.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Room acoustics aboard the Odyssey. Each room has a kind (engineering, life support, hangar, bridge, quarters, lab,
 * corridor) with its own loop and details. Four times a second the room hook ({@link AudioHooks#ODYSSEY_ROOM}) is asked
 * about the player's own block and 32 points around it (eight directions at 4, 8, 12 and 16 blocks, on the player's
 * deck): the player's room plays at its full level, neighbouring rooms bleed in by distance (each kind has its own
 * reach: the reactor carries 20 blocks, a quiet cabin 4), each loop is placed towards the part of its room that was
 * sampled, so it comes from the right side and moves as you walk. Nothing is played through the whole ship.
 * <p>
 * At most three room loops play; loops fade (1.5 s), are never restarted while they still play, and are only let go
 * after fifteen seconds unheard, so walking through a doorway back and forth does not restart anything.
 */
public final class OdysseyAcoustics {

    /** A room's soundscape: its loop, level, reach in blocks, and an optional detail one-shot with its gaps (ticks). */
    public record Kind(SoundEvent loop, float volume, float reach, SoundEvent detail, float detailVolume, int min, int max) {}

    public static final Map<String, Kind> KINDS = new LinkedHashMap<>();
    /** Exact room id -> kind, for ids the keywords do not place (the Odyssey merge may add entries). */
    public static final Map<String, String> ROOM_KINDS = new HashMap<>();
    /** Keyword (in the room id) -> kind, checked in order. */
    private static final String[][] KEYWORDS = {
        {"airlock", "corridor"}, {"reactor", "engineering"}, {"engineering", "engineering"}, {"engine", "engineering"},
        {"drive", "engineering"}, {"power", "engineering"}, {"generator", "engineering"}, {"life", "life_support"},
        {"oxygen", "life_support"}, {"hydro", "life_support"}, {"garden", "life_support"}, {"air", "life_support"},
        {"water", "life_support"}, {"hangar", "hangar"}, {"bay", "hangar"}, {"dock", "hangar"}, {"garage", "hangar"},
        {"bridge", "bridge"}, {"helm", "bridge"}, {"nav", "bridge"}, {"comms", "bridge"}, {"command", "bridge"},
        {"quarter", "quarters"}, {"berth", "quarters"}, {"cabin", "quarters"}, {"bunk", "quarters"},
        {"lounge", "quarters"}, {"mess", "quarters"}, {"galley", "quarters"}, {"commons", "quarters"},
        {"crew", "quarters"}, {"captain", "quarters"}, {"lab", "lab"}, {"medic", "lab"}, {"med", "lab"},
        {"science", "lab"}, {"observ", "lab"}, {"research", "lab"}, {"cargo", "corridor"}, {"storage", "corridor"},
        {"hold", "corridor"}, {"corridor", "corridor"}, {"hall", "corridor"}, {"stair", "corridor"}, {"lift", "corridor"}};

    static {
        KINDS.put("engineering", new Kind(ModSounds.ODYSSEY_REACTOR, 0.85f, 20, ModSounds.ODYSSEY_VIBRATION, 0.5f, 300, 900));
        KINDS.put("life_support", new Kind(ModSounds.ODYSSEY_LIFE_SUPPORT, 0.7f, 12, ModSounds.ODYSSEY_LIFE_SUPPORT_DETAIL, 0.55f, 200, 700));
        KINDS.put("hangar", new Kind(ModSounds.ODYSSEY_HANGAR_FIELD, 0.7f, 18, null, 0, 0, 0));
        KINDS.put("bridge", new Kind(ModSounds.ODYSSEY_BRIDGE, 0.65f, 8, ModSounds.ODYSSEY_NAV_BEEP, 0.35f, 80, 320));
        KINDS.put("quarters", new Kind(ModSounds.ODYSSEY_ROOM_TONE, 0.7f, 4, null, 0, 0, 0));
        KINDS.put("lab", new Kind(ModSounds.ODYSSEY_VENTILATION, 0.4f, 6, ModSounds.ODYSSEY_NAV_BEEP, 0.25f, 300, 900));
        KINDS.put("corridor", new Kind(ModSounds.ODYSSEY_VENTILATION, 0.55f, 6, null, 0, 0, 0));
    }

    private static final int SAMPLE_EVERY = 5, LINGER = 300, MAX_LOOPS = 3;
    private static final int[] RADII = {4, 8, 12, 16};
    private static final double[][] DIRS = new double[8][];

    static {
        for (int i = 0; i < 8; i++) DIRS[i] = new double[]{Math.cos(i * Math.PI / 4), Math.sin(i * Math.PI / 4)};
    }

    /** A kind's state: what the last sampling found and its loop. */
    private static final class Voice {
        LoopSound loop;
        float target;
        double tx, ty, tz;                 // where the loop sits (towards the sampled part of its rooms)
        int unheard;
        int nextDetail = -1;
        double cx, cz;                     // centroid of the samples in this kind's rooms
    }

    private static final Map<String, Voice> voices = new HashMap<>();
    private static final Map<String, String> kindCache = new HashMap<>();
    private static final RandomSource RNG = RandomSource.create();
    private static int clock;
    private static String currentRoom;

    private OdysseyAcoustics() {}

    /** The kind of an Odyssey room id (exact override, else the first keyword it contains, else corridor). */
    public static String kindOf(String room) {
        String o = ROOM_KINDS.get(room);
        if (o != null) return o;
        return kindCache.computeIfAbsent(room, id -> {
            String s = id.toLowerCase(java.util.Locale.ROOT);
            for (String[] k : KEYWORDS) if (s.contains(k[0])) return k[1];
            return "corridor";
        });
    }

    /** For logs and tests: each playing kind and its target level, e.g. "engineering=0.85 corridor=0.21". */
    public static String levels() {
        StringBuilder sb = new StringBuilder();
        voices.entrySet().stream().sorted(Map.Entry.comparingByKey())
            .forEach(e -> sb.append(e.getKey()).append('=').append(String.format(java.util.Locale.ROOT, "%.2f", e.getValue().target)).append(' '));
        return sb.toString().trim();
    }

    /** The room the player stands in (null when not aboard the Odyssey or between rooms). */
    public static String currentRoom() {
        return currentRoom;
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        boolean aboard = Places.id(mc.level).equals("starhaven:vessel_interiors") && AudioHooks.aboardOdyssey();
        if (!aboard) {
            if (!voices.isEmpty()) releaseAll();
            currentRoom = null;
            return;
        }
        if (++clock % SAMPLE_EVERY == 0) sample(p);
        for (Iterator<Map.Entry<String, Voice>> it = voices.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            Voice v = e.getValue();
            if (v.target <= 0.001f) {
                if (++v.unheard > LINGER) {
                    if (v.loop != null) v.loop.release();
                    it.remove();
                    continue;
                }
            } else v.unheard = 0;
            if (v.loop != null && v.loop.isStopped() && v.target > 0.001f) v.loop = null;   // the engine dropped it
            if (v.loop == null && v.target > 0.001f) {
                Kind k = KINDS.get(e.getKey());
                v.loop = new LoopSound("room " + e.getKey(), k.loop(), SoundSource.AMBIENT, null, false, 30).at(v.tx, v.ty, v.tz);
                mc.getSoundManager().play(v.loop);
                AudioLog.log("odyssey room loop start {}", e.getKey());
            }
            if (v.loop != null) {
                v.loop.at(v.tx, v.ty, v.tz);
                v.loop.target(v.target, 1f);
            }
            details(e.getKey(), v, p);
        }
    }

    private static void sample(LocalPlayer p) {
        BlockPos at = p.blockPosition();
        String own = AudioHooks.room(at);
        if (own != null && !own.equals(currentRoom)) AudioLog.log("odyssey room {} ({})", own, kindOf(own));
        currentRoom = own;
        Map<String, double[]> found = new HashMap<>();            // kind -> {nearest distance, sum x, sum z, count}
        if (own != null) found.put(kindOf(own), new double[]{0, at.getX() + 0.5, at.getZ() + 0.5, 1});
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int rad : RADII) {
            for (double[] d : DIRS) {
                q.set(at.getX() + (int) Math.round(d[0] * rad), at.getY(), at.getZ() + (int) Math.round(d[1] * rad));
                String room = AudioHooks.room(q);
                if (room == null) continue;
                double[] f = found.computeIfAbsent(kindOf(room), k -> new double[]{Double.MAX_VALUE, 0, 0, 0});
                f[0] = Math.min(f[0], rad);
                f[1] += q.getX() + 0.5;
                f[2] += q.getZ() + 0.5;
                f[3]++;
            }
        }
        String ownKind = own == null ? null : kindOf(own);
        for (Voice v : voices.values()) v.target = 0f;
        // the loudest few kinds play
        List<Map.Entry<String, double[]>> ranked = found.entrySet().stream()
            .filter(e -> KINDS.containsKey(e.getKey()))
            .sorted((a, b) -> Float.compare(level(b.getKey(), b.getValue()[0], ownKind), level(a.getKey(), a.getValue()[0], ownKind)))
            .limit(MAX_LOOPS).toList();
        for (var e : ranked) {
            float lv = level(e.getKey(), e.getValue()[0], ownKind);
            if (lv <= 0.005f) continue;
            Voice v = voices.computeIfAbsent(e.getKey(), k -> new Voice());
            double[] f = e.getValue();
            v.cx = f[1] / f[3];
            v.cz = f[2] / f[3];
            double dx = v.cx - p.getX(), dz = v.cz - p.getZ(), len = Math.sqrt(dx * dx + dz * dz);
            double off = Math.min(len, 2.0);                         // a step or two towards it: direction, no fall-off
            v.tx = p.getX() + (len > 1e-3 ? dx / len * off : 0);
            v.ty = p.getEyeY();
            v.tz = p.getZ() + (len > 1e-3 ? dz / len * off : 0);
            v.target = lv;
        }
    }

    /** Volume of a kind heard from `dist` blocks (0 = the player is in one of its rooms). */
    private static float level(String kind, double dist, String ownKind) {
        Kind k = KINDS.get(kind);
        if (k == null) return 0f;
        if (kind.equals(ownKind)) return k.volume();
        float f = (float) Math.max(0, 1 - dist / k.reach());
        return k.volume() * 0.7f * f * f;
    }

    private static void details(String kind, Voice v, LocalPlayer p) {
        Kind k = KINDS.get(kind);
        if (k == null || k.detail() == null || v.target < 0.15f) return;
        if (v.nextDetail < 0) v.nextDetail = k.min() / 2 + RNG.nextInt(Math.max(1, k.max() - k.min()));
        if (--v.nextDetail > 0) return;
        v.nextDetail = k.min() + RNG.nextInt(Math.max(1, k.max() - k.min()));
        double x = v.cx + RNG.nextDouble() * 4 - 2, z = v.cz + RNG.nextDouble() * 4 - 2;
        Sfx.play(Sfx.at(k.detail(), SoundSource.AMBIENT, k.detailVolume() * Math.min(1f, v.target / k.volume()),
            0.94f + 0.12f * RNG.nextFloat(), x, p.getEyeY() + RNG.nextDouble() - 0.5, z));
    }

    private static void releaseAll() {
        for (Voice v : voices.values()) if (v.loop != null) v.loop.release();
        voices.clear();
        AudioLog.log("odyssey room loops released (left the ship)");
    }

    /** Stop at once (death, dimension change, leaving the world). */
    public static void stopAll() {
        for (Voice v : voices.values()) if (v.loop != null) v.loop.kill();
        voices.clear();
        currentRoom = null;
    }
}
