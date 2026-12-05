package com.starhaven.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.starhaven.registry.ModSounds;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 6 audio, as the game sees it (the generator's --verify checks levels, loudness and loop seams): every Starhaven
 * sound event in the registry has a definition in sounds.json, every file a definition names is in the mod, every
 * subtitle has its text, every music track has its event and file, and the Stage 6 events exist.
 */
public final class Stage6AudioGameTests implements FabricGameTest {

    private static final String[] STAGE6 = {
        "odyssey.engine_deep", "odyssey.reactor", "odyssey.ventilation", "odyssey.life_support", "odyssey.hangar_field",
        "odyssey.bridge", "odyssey.room_tone", "odyssey.vibration", "odyssey.door_open", "odyssey.door_close",
        "odyssey.hangar_mechanism", "odyssey.docking_clamps", "odyssey.docking", "odyssey.nav_beep", "odyssey.announce",
        "odyssey.announce_done", "odyssey.life_support_detail", "drive.spool_up", "drive.engage", "drive.interstellar",
        "drive.disengage", "drive.arrival", "ambient.zephyria", "ambient.aurora", "ambient.pelagia", "ambient.ferrus",
        "ambient.tempest", "ambient.infernum", "ambient.noctis", "ambient.glacius", "ambient.umbra", "ambient.derelict",
        "ambient.nebula", "ambient.black_hole", "ambient.lightning", "ambient.static_burst", "ambient.ice_groan",
        "ambient.metal_groan", "ambient.gravity_pulse", "ambient.magma_burst", "ambient.glow_chirp",
        "ambient.derelict_creak", "music.odyssey", "music.odyssey_departure", "music.interstellar", "music.deep_space",
        "music.derelict", "music.elysian", "music.obsidian", "music.nyx"};
    private static final String[] TRACKS6 = {"odyssey", "light_years", "deep_field", "zephyr_isles", "aurora_veil",
        "black_glass", "nyx_nocturne", "ghost_ship", "homeward", "hearth_of_stars"};

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static JsonObject json(String path) {
        try (InputStream in = Stage6AudioGameTests.class.getResourceAsStream(path)) {
            check(in != null, "missing resource " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new GameTestAssertException("cannot read " + path + ": " + e);
        }
    }

    private static boolean exists(String path) {
        return Stage6AudioGameTests.class.getResource(path) != null;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everySoundHasDefinitionAndFiles(GameTestHelper h) {
        ModSounds.init();
        JsonObject sounds = json("/assets/starhaven/sounds.json");
        JsonObject lang = json("/assets/starhaven/lang/en_us.json");
        List<String> problems = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (id.getNamespace().equals("starhaven") && !sounds.has(id.getPath())) problems.add("no definition: " + id);
        }
        int files = 0;
        for (var e : sounds.entrySet()) {
            JsonObject def = e.getValue().getAsJsonObject();
            if (def.has("subtitle") && !lang.has(def.get("subtitle").getAsString())) problems.add("no subtitle text: " + e.getKey());
            for (var s : def.getAsJsonArray("sounds")) {
                String name = s.isJsonObject() ? s.getAsJsonObject().get("name").getAsString() : s.getAsString();
                ResourceLocation loc = ResourceLocation.parse(name);
                if (!loc.getNamespace().equals("starhaven")) continue;
                files++;
                if (!exists("/assets/starhaven/sounds/" + loc.getPath() + ".ogg")) problems.add("missing file: " + name + " (" + e.getKey() + ")");
            }
        }
        for (String ev : STAGE6) {
            if (!BuiltInRegistries.SOUND_EVENT.containsKey(ResourceLocation.fromNamespaceAndPath("starhaven", ev))) problems.add("not registered: " + ev);
        }
        for (String t : ModSounds.MUSIC_TRACK_NAMES) {
            if (!sounds.has("music.track." + t)) problems.add("no track event: " + t);
            if (!exists("/assets/starhaven/sounds/music/" + t + ".ogg")) problems.add("no track file: " + t);
        }
        for (String t : TRACKS6) if (!ModSounds.MUSIC_TRACKS.containsKey(t)) problems.add("track not registered: " + t);
        check(problems.isEmpty(), problems.size() + " audio problems, first: " + problems.subList(0, Math.min(5, problems.size())));
        check(files > 250, "suspiciously few sound files referenced: " + files);
        h.succeed();
    }

    /**
     * Stage 7: helmet breathing was removed. Its five events stay registered (ids are permanent) but point only at the
     * silent placeholder, carry no subtitle, and none of the old breath takes is in the mod any more.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void breathingSoundsRetired(GameTestHelper h) {
        ModSounds.init();
        JsonObject sounds = json("/assets/starhaven/sounds.json");
        for (String ev : new String[] {"breath.inhale", "breath.exhale", "breath.inhale_heavy", "breath.exhale_heavy", "breath.gasp"}) {
            check(BuiltInRegistries.SOUND_EVENT.containsKey(ResourceLocation.fromNamespaceAndPath("starhaven", ev)), "still registered: " + ev);
            JsonObject def = sounds.getAsJsonObject(ev);
            check(def != null && !def.has("subtitle"), ev + ": defined, without a subtitle");
            var list = def.getAsJsonArray("sounds");
            check(list.size() == 1 && list.get(0).getAsJsonObject().get("name").getAsString().equals("starhaven:sfx/retired/silence"),
                ev + " points only at the silent placeholder: " + list);
        }
        check(exists("/assets/starhaven/sounds/sfx/retired/silence.ogg"), "the silent placeholder is in the mod");
        for (String take : new String[] {"inhale_1", "exhale_1", "inhale_heavy_1", "exhale_heavy_1", "gasp_1"}) {
            check(!exists("/assets/starhaven/sounds/sfx/breath/" + take + ".ogg"), "old breath take still shipped: " + take);
        }
        h.succeed();
    }
}
