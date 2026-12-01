package com.starhaven.client.sky.celestial;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.starhaven.Starhaven;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A destination's sky, read from {@code assets/starhaven/skies/<name>.json}. Every part is optional, so a new planet
 * only lists what it has: an atmosphere gradient, stars, a galactic band, nebulae, a sun, any number of bodies
 * (planets and moons drawn as lit spheres with clouds, night lights, atmospheres and rings), the body you orbit
 * below you, meteors, auroras and a dust-storm tint. Colours are "#rrggbb"; angles are degrees; times are ticks.
 */
public record SkyProfile(
    String name,
    @Nullable Gradient gradient,
    Stars stars,
    @Nullable Band galaxy,
    List<Nebula> nebulae,
    Sun sun,
    List<Body> bodies,
    @Nullable Meteors meteors,
    @Nullable Aurora aurora,
    float seasonTilt,
    @Nullable float[] stormColor,
    @Nullable Lightning lightning
) {

    /** Sky colours: zenith and horizon by day and by night, and the glow around a low sun. */
    public record Gradient(float[] dayZenith, float[] dayHorizon, float[] nightZenith, float[] nightHorizon,
                           float[] sunsetGlow, float sunsetSize, float[] sunsetHorizon, float hazeHeight, @Nullable Clouds clouds) {}

    /** High thin clouds drifting across a planet's sky (a tileable texture projected on the dome). */
    public record Clouds(ResourceLocation texture, float alpha, float[] tint, float speed, float scale) {}

    public record Stars(int count, float brightness, float dayVisibility, float size, float twinkle, long seed) {}

    /** The galactic band: a strip along a great circle of the celestial sphere. */
    public record Band(ResourceLocation texture, float alpha, float width, float arc, float tilt, float yaw, float[] tint) {}

    public record Nebula(ResourceLocation texture, float azimuth, float elevation, float size, float roll, float alpha, float[] tint) {}

    public record Sun(float size, float[] color, float glow, float glowAlpha) {}

    /**
     * A planet or moon. {@code anchor}: "local" stays put above the ground (azimuth/elevation), "sky" turns with the
     * stars, "orbit" circles the sky by itself every {@code period} ticks along a path tilted by {@code pathTilt}.
     * "below" is the body you orbit: a huge sphere under your feet.
     */
    public record Body(String name, ResourceLocation texture, @Nullable ResourceLocation clouds, @Nullable ResourceLocation night,
                       String anchor, float azimuth, float elevation, float size, float period, float phase, float pathTilt,
                       float spinPeriod, float axialTilt, float cloudSpinFactor,
                       @Nullable float[] atmosphere, float atmosphereStrength, float[] tint, float ambient,
                       @Nullable Rings rings, float nightOnly) {}

    public record Rings(ResourceLocation texture, float inner, float outer, float tilt, float[] tint, float alpha) {}

    public record Meteors(float perMinute, int showerEvery, float showerFactor, float[] color) {}

    public record Aurora(float chance, float alpha, float azimuth, float spread, float height, float[] tint, int period) {}

    /**
     * Stage 6F: lightning inside a storm deck (Tempest). While the renderer's storm condition is above zero, flashes come
     * {@code perMinute} times a minute at full storm (deterministic from the game time, so every player sees the same
     * flash): the cloud deck lights up around the flash's azimuth ({@code flash} = brightness of the dome glow), the
     * high clouds brighten by {@code cloudLight}, and {@code bolts} forked bolts (0..3) are drawn from the cloud base
     * to the horizon. {@code keepClouds}: how much of the cloud layer a storm leaves visible (0 = hides it, as dust).
     */
    public record Lightning(float perMinute, float[] color, float flash, float cloudLight, int bolts, float keepClouds) {}

    // ------------------------------------------------------------------ parsing

    static SkyProfile parse(String name, JsonObject o) {
        Gradient gradient = null;
        if (o.has("gradient")) {
            JsonObject g = o.getAsJsonObject("gradient");
            gradient = new Gradient(col(g, "day_zenith", "#000000"), col(g, "day_horizon", "#000000"), col(g, "night_zenith", "#000000"),
                col(g, "night_horizon", "#000000"), col(g, "sunset_glow", "#000000"), f(g, "sunset_size", 30),
                col(g, "sunset_horizon", g.has("day_horizon") ? str(g, "day_horizon", "#000000") : "#000000"), f(g, "haze_height", 30),
                g.has("clouds") ? clouds(g.getAsJsonObject("clouds")) : null);
        }
        JsonObject s = o.has("stars") ? o.getAsJsonObject("stars") : new JsonObject();
        Stars stars = new Stars(i(s, "count", 4000), f(s, "brightness", 1), f(s, "day_visibility", 0), f(s, "size", 1),
            f(s, "twinkle", 0.25f), (long) f(s, "seed", 1));
        Band band = null;
        if (o.has("galaxy")) {
            JsonObject g = o.getAsJsonObject("galaxy");
            band = new Band(tex(str(g, "texture", "galaxy_band")), f(g, "alpha", 0.6f), f(g, "width", 22), f(g, "arc", 220),
                f(g, "tilt", 60), f(g, "yaw", 0), col(g, "tint", "#ffffff"));
        }
        List<Nebula> nebulae = new ArrayList<>();
        if (o.has("nebulae")) for (JsonElement e : o.getAsJsonArray("nebulae")) {
            JsonObject n = e.getAsJsonObject();
            nebulae.add(new Nebula(tex(str(n, "texture", "nebula_violet")), f(n, "azimuth", 0), f(n, "elevation", 30), f(n, "size", 40),
                f(n, "roll", 0), f(n, "alpha", 0.5f), col(n, "tint", "#ffffff")));
        }
        JsonObject su = o.has("sun") ? o.getAsJsonObject("sun") : new JsonObject();
        Sun sun = new Sun(f(su, "size", 6), col(su, "color", "#fff6e8"), f(su, "glow", 30), f(su, "glow_alpha", 0.6f));
        List<Body> bodies = new ArrayList<>();
        if (o.has("bodies")) for (JsonElement e : o.getAsJsonArray("bodies")) bodies.add(body(e.getAsJsonObject()));
        Meteors meteors = null;
        if (o.has("meteors")) {
            JsonObject m = o.getAsJsonObject("meteors");
            meteors = new Meteors(f(m, "per_minute", 2), i(m, "shower_every_days", 0), f(m, "shower_factor", 12), col(m, "color", "#ffffff"));
        }
        Aurora aurora = null;
        if (o.has("aurora")) {
            JsonObject a = o.getAsJsonObject("aurora");
            aurora = new Aurora(f(a, "chance", 0.3f), f(a, "alpha", 0.6f), f(a, "azimuth", 0), f(a, "spread", 140), f(a, "height", 30),
                col(a, "tint", "#ffffff"), i(a, "period_days", 3));
        }
        Lightning lightning = null;
        if (o.has("lightning")) {
            JsonObject l = o.getAsJsonObject("lightning");
            lightning = new Lightning(f(l, "per_minute", 10), col(l, "color", "#d8e4ff"), f(l, "flash", 0.5f), f(l, "cloud_light", 0.8f),
                i(l, "bolts", 1), f(l, "keep_clouds", 0.8f));
        }
        return new SkyProfile(name, gradient, stars, band, nebulae, sun, bodies, meteors, aurora, f(o, "season_tilt", 0),
            o.has("storm_color") ? hex(o.get("storm_color").getAsString()) : null, lightning);
    }

    private static Clouds clouds(JsonObject c) {
        return new Clouds(tex(str(c, "texture", "mars_cirrus")), f(c, "alpha", 0.4f), col(c, "tint", "#ffffff"), f(c, "speed", 0.0003f),
            f(c, "scale", 1.5f));
    }

    private static Body body(JsonObject b) {
        Rings rings = null;
        if (b.has("rings")) {
            JsonObject r = b.getAsJsonObject("rings");
            rings = new Rings(tex(str(r, "texture", "rings")), f(r, "inner", 1.3f), f(r, "outer", 2.3f), f(r, "tilt", 20),
                col(r, "tint", "#ffffff"), f(r, "alpha", 0.9f));
        }
        return new Body(str(b, "name", "body"), tex(str(b, "texture", "moon_surface")),
            b.has("clouds") ? tex(b.get("clouds").getAsString()) : null, b.has("night") ? tex(b.get("night").getAsString()) : null,
            str(b, "anchor", "local"), f(b, "azimuth", 0), f(b, "elevation", 30), f(b, "size", 10), f(b, "period", 24000),
            f(b, "phase", 0), f(b, "path_tilt", 0), f(b, "spin_period", 0), f(b, "axial_tilt", 0), f(b, "cloud_spin", 1.4f),
            b.has("atmosphere") ? hex(b.get("atmosphere").getAsString()) : null, f(b, "atmosphere_strength", 1),
            col(b, "tint", "#ffffff"), f(b, "ambient", 0.03f), rings, f(b, "night_only", 0));
    }

    static ResourceLocation tex(String name) {
        return name.contains(":") ? ResourceLocation.parse(name) : Starhaven.id("textures/environment/sky/" + name + ".png");
    }

    private static String str(JsonObject o, String k, String d) {
        return o.has(k) ? o.get(k).getAsString() : d;
    }

    private static float f(JsonObject o, String k, float d) {
        return o.has(k) ? o.get(k).getAsFloat() : d;
    }

    private static int i(JsonObject o, String k, int d) {
        return o.has(k) ? o.get(k).getAsInt() : d;
    }

    private static float[] col(JsonObject o, String k, String d) {
        if (o.has(k) && o.get(k).isJsonArray()) {
            JsonArray a = o.getAsJsonArray(k);
            return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
        }
        return hex(str(o, k, d));
    }

    static float[] hex(String s) {
        int v = Integer.parseInt(s.replace("#", ""), 16);
        return new float[]{((v >> 16) & 255) / 255f, ((v >> 8) & 255) / 255f, (v & 255) / 255f};
    }
}
