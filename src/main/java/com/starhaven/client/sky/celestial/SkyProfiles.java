package com.starhaven.client.sky.celestial;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.starhaven.Starhaven;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads every {@code assets/<namespace>/skies/*.json} on resource reload (so a resource pack, or a future planet, can
 * add or restyle a sky without code). F3+T reloads them.
 */
public final class SkyProfiles implements SimpleSynchronousResourceReloadListener {

    private static final Map<String, SkyProfile> PROFILES = new HashMap<>();
    private static int generation;

    public static void init() {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SkyProfiles());
    }

    /** The profile for a sky name ("moon", "mars", "earth_orbit", ...), or null if none is defined. */
    public static SkyProfile get(String name) {
        return PROFILES.get(name);
    }

    /** Every loaded profile (the journey sky looks a place's body up in the other skies). */
    public static java.util.Collection<SkyProfile> all() {
        return PROFILES.values();
    }

    /** Bumped on every reload, so cached geometry (star buffers) is rebuilt. */
    public static int generation() {
        return generation;
    }

    @Override
    public ResourceLocation getFabricId() {
        return Starhaven.id("sky_profiles");
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        PROFILES.clear();
        manager.listResources("skies", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            String name = id.getPath().substring("skies/".length(), id.getPath().length() - 5);
            try (Reader r = resource.openAsReader()) {
                JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                PROFILES.put(name, SkyProfile.parse(name, o));
            } catch (Exception e) {
                Starhaven.LOG.error("Could not read sky profile {}", id, e);
            }
        });
        generation++;
        Starhaven.LOG.info("Loaded {} sky profiles: {}", PROFILES.size(), PROFILES.keySet());
    }
}
