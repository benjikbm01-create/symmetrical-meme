package com.starboundfrontier.space;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.starboundfrontier.StarboundFrontier;
import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.common.planets.AdAstraData;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Server-side registry of {@link CelestialBody} definitions, loaded from data packs and keyed by surface dimension.
 * <p>
 * Planets that exist in Ad Astra but have no Starbound Frontier definition (for example planets added by another
 * Ad Astra addon) receive a synthesised definition derived from Ad Astra's gravity value, so navigation never breaks
 * when new planets appear.
 */
public final class CelestialBodies extends SimpleJsonResourceReloadListener implements IdentifiableResourceReloadListener {

    public static final CelestialBodies INSTANCE = new CelestialBodies();
    private static final ResourceLocation ID = StarboundFrontier.id("celestial_bodies");

    private volatile Map<ResourceLocation, CelestialBody> bodies = Map.of();

    private CelestialBodies() {
        super(new com.google.gson.Gson(), "starbound/celestial_bodies");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> entries, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, CelestialBody> loaded = new HashMap<>();
        entries.forEach((file, json) -> CelestialBody.CODEC.parse(JsonOps.INSTANCE, json)
            .resultOrPartial(err -> StarboundFrontier.LOG.error("Invalid celestial body {}: {}", file, err))
            .ifPresent(body -> loaded.put(body.dimension(), body)));
        bodies = Collections.unmodifiableMap(loaded);
        StarboundFrontier.LOG.info("Loaded {} celestial body definitions", loaded.size());
    }

    @Override
    public ResourceLocation getFabricId() {
        return ID;
    }

    /** Looks up a body by surface dimension, synthesising one from Ad Astra data if no definition exists. */
    @Nullable
    public CelestialBody get(ResourceLocation surfaceDimension) {
        CelestialBody body = bodies.get(surfaceDimension);
        if (body != null) return body;
        Planet planet = AdAstraData.getPlanet(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, surfaceDimension));
        if (planet == null || planet.isSpace()) return null;
        return synthesise(planet);
    }

    /** All bodies that correspond to an Ad Astra planet (surface dimension, not an orbit). */
    public List<CelestialBody> all() {
        Map<ResourceLocation, CelestialBody> result = new HashMap<>();
        for (Planet planet : AdAstraData.planets().values()) {
            if (planet.isSpace() || planet.dimension().equals(com.starboundfrontier.interior.Interiors.DIMENSION)) continue;
            CelestialBody body = get(planet.dimension().location());
            if (body != null) result.put(body.dimension(), body);
        }
        return result.values().stream()
            .sorted((a, b) -> Double.compare(sortKey(a), sortKey(b)))
            .toList();
    }

    private double sortKey(CelestialBody body) {
        double systemOffset = body.system().equals(ResourceLocation.fromNamespaceAndPath("ad_astra", "solar_system")) ? 0 : 1000;
        double radius = body.parent().map(p -> {
            CelestialBody parent = bodies.get(p);
            return parent == null ? 1.0 : parent.orbitRadius();
        }).orElse(body.orbitRadius());
        return systemOffset + radius + (body.isMoon() ? 0.001 : 0);
    }

    /**
     * Resolves which body a dimension belongs to. A surface dimension maps to itself; an orbit dimension maps to the
     * planet it orbits.
     */
    public Optional<Site> siteOf(ResourceKey<Level> dimension) {
        Planet planet = AdAstraData.getPlanet(dimension);
        if (planet == null) return Optional.empty();
        if (!planet.isSpace()) return Optional.of(new Site(planet.dimension().location(), false));
        return planet.getOrbitPlanet().map(surface -> new Site(surface.location(), true));
    }

    /** Which body a dimension belongs to, and whether it is that body's orbit. */
    public record Site(ResourceLocation body, boolean orbit) {}

    private static CelestialBody synthesise(Planet planet) {
        double gravity = planet.gravity();
        double atmosphere = planet.oxygen() ? 1.0 : 0.2;
        return new CelestialBody(
            planet.dimension().location(),
            planet.solarSystem(),
            Optional.empty(),
            1.0 + 0.4 * planet.tier(),
            0.0,
            Math.max(1.0, gravity * 0.92),
            atmosphere,
            0x9A9A9A,
            List.of(),
            planet.temperature() > 200 ? 1 : 0,
            0
        );
    }
}
