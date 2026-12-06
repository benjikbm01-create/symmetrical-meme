package com.starhaven.client.compat;

import com.starhaven.Starhaven;
import com.starhaven.client.sky.celestial.SkyProfile;
import com.starhaven.client.sky.celestial.SkyProfiles;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Stage 7A sky fixes (DECISIONS 92): dimension-specific settings for foreign shader packs, applied automatically.
 * <p>
 * Iris runs one pipeline per dimension, and packs built around the Overworld (Complementary Reimagined/Unbound, any
 * version) give every unknown dimension their Overworld programs: volumetric clouds at a fixed altitude (r5.4 ignores
 * Iris' {@code cloudHeight}, so they sit at y 192, twelve blocks above the transit lane), light shafts that fill vacuum
 * with grey haze, atmospheric and border fog, auroras, nebulae and rainbows. None of it can be switched off from
 * outside the programs, and the pack's options are global (turning clouds off would also take them from the
 * Overworld). So when Iris builds the pipeline for a Starhaven dimension, it builds it from a second copy of the same
 * pack with the user's own settings plus a few overrides, and every other dimension keeps the pack exactly as the user
 * set it:
 * <ul>
 *   <li>{@link Kind#SPACE} (airless places: orbits, the vessel interiors with the transit lane, deep space, the Moon and
 *       other airless worlds): no clouds, light shafts, atmospheric or border fog, auroras, nebulae, rainbows or pack
 *       stars. Lighting, shadows, ambient occlusion, reflections, water, bloom and anti-aliasing stay as set.</li>
 *   <li>{@link Kind#AIR} (worlds with an atmosphere): only the pack's clouds go (Starhaven draws each world's own
 *       clouds; none of its worlds has Overworld clouds).</li>
 * </ul>
 * Only options the pack really has, with values it allows, are overridden; a pack without any of them (or Starhaven
 * Shaders, or no pack) is left alone. Iris is optional: everything is reached by reflection from a mixin that is only
 * applied when Iris is installed, and any failure leaves Iris' own pipeline in place.
 */
public final class IrisSpacePipelines {

    public enum Kind { SPACE, AIR }

    /** Overrides per kind, as option name → value (Complementary Reimagined/Unbound names, r5.4 to r5.10). */
    private static final Map<Kind, Map<String, String>> OVERRIDES = new EnumMap<>(Kind.class);

    static {
        Map<String, String> space = new LinkedHashMap<>();
        space.put("CLOUD_STYLE_DEFINE", "0");          // no volumetric clouds
        space.put("LIGHTSHAFT_QUALI_DEFINE", "0");     // no light-shaft haze in vacuum
        space.put("BORDER_FOG", "false");              // no fog at the edge of the view
        space.put("ATMOSPHERIC_FOG", "false");         // no atmospheric fog
        space.put("ATM_FOG_ALTITUDE", "0");            // (where the fog itself is not an option: none above y 0)
        space.put("AURORA_STYLE_DEFINE", "0");         // no aurora
        space.put("NIGHT_NEBULA", "false");            // no pack nebula over Starhaven's sky
        space.put("RAINBOWS", "0");                    // no rainbows
        space.put("NIGHT_STAR_AMOUNT", "0");           // no second starfield (r5.10; r5.4 cannot turn its stars off)
        // Starhaven's planets, moons and suns are drawn in the pack's moon stage (see bodies()): keep that stage drawn
        // (Unbound's styles 2 and 3 discard it) and let it fade gently below the horizon instead of a hard cut at -6°
        space.put("SUN_MOON_STYLE_DEFINE", "1");
        space.put("SUN_MOON_HORIZON", "false");
        OVERRIDES.put(Kind.SPACE, space);
        Map<String, String> air = new LinkedHashMap<>();
        air.put("CLOUD_STYLE_DEFINE", "0");
        air.put("SUN_MOON_STYLE_DEFINE", "1");          // Unbound's own sun/moon discs would double Starhaven's
        OVERRIDES.put(Kind.AIR, air);
    }

    private static final Object NONE = new Object();
    /** Iris' current pack the variants were made from (a reload makes a new one). */
    @Nullable private static Object basePack;
    private static final Map<Kind, Object> VARIANTS = new EnumMap<>(Kind.class);
    private static final List<FileSystem> ZIPS = new ArrayList<>();
    /** Pipelines built here whose pack draws the moon stage as Starhaven's bodies need (space kind, style forced). */
    private static final java.util.Set<Object> MOON_STAGE_PIPELINES = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static boolean phaseLooked;
    @Nullable private static Method getPipelineManager, getPipeline, getPhase, setPhase;
    @Nullable private static Object moonPhase;
    @Nullable private static Object savedPhase;
    @Nullable private static Object phasePipeline;
    /** What the last variant overrode, for logs and tests ("CLOUD_STYLE_DEFINE=0 ..."). */
    public static volatile String lastApplied = "";

    private IrisSpacePipelines() {}

    /** The kind of a Starhaven dimension (by its sky profile), or null for a dimension that is not Starhaven's. */
    @Nullable
    public static Kind kind(ResourceLocation dimension) {
        if (!dimension.getNamespace().equals(Starhaven.MOD_ID)) return null;
        SkyProfile p = SkyProfiles.get(dimension.getPath());
        return p == null || p.gradient() == null ? Kind.SPACE : Kind.AIR;
    }

    /**
     * Called by Iris (through {@code IrisPipelineMixin}) when it is about to build the pipeline of the dimension the
     * client is in: a pipeline built from the variant pack, or null to let Iris build its own.
     */
    @Nullable
    public static Object pipeline() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Kind kind = kind(mc.level.dimension().location());
        if (kind == null) return null;
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            Optional<?> current = (Optional<?>) iris.getMethod("getCurrentPack").invoke(null);
            if (current.isEmpty()) return null;
            String name = String.valueOf(iris.getMethod("getCurrentPackName").invoke(null));
            if (name.toLowerCase(Locale.ROOT).contains("starhaven")) return null;   // written for these skies
            Object variant = variant(iris, current.get(), name, kind);
            if (variant == null) return null;
            Object dim = iris.getMethod("getCurrentDimension").invoke(null);
            Class<?> idClass = Class.forName("net.irisshaders.iris.shaderpack.materialmap.NamespacedId");
            Object programs = variant.getClass().getMethod("getProgramSet", idClass).invoke(variant, dim);
            Class<?> programSet = Class.forName("net.irisshaders.iris.shaderpack.programs.ProgramSet");
            Object pipeline = Class.forName("net.irisshaders.iris.pipeline.IrisRenderingPipeline")
                .getConstructor(programSet).newInstance(programs);
            if (kind == Kind.SPACE && lastApplied.contains("SUN_MOON_STYLE_DEFINE")) MOON_STAGE_PIPELINES.add(pipeline);
            Starhaven.LOG.info("[shaders] {}: {} pipeline from {} with {}", dim, kind.name().toLowerCase(Locale.ROOT), name, lastApplied);
            return pipeline;
        } catch (Throwable t) {
            Throwable cause = t instanceof java.lang.reflect.InvocationTargetException ite && ite.getCause() != null ? ite.getCause() : t;
            Starhaven.LOG.warn("[shaders] could not build the {} pipeline for {}; the pack runs unchanged: {}", kind,
                mc.level.dimension().location(), cause.toString());
            return null;
        }
    }

    @Nullable
    private static Object variant(Class<?> iris, Object pack, String name, Kind kind) throws Exception {
        if (pack != basePack) {
            for (FileSystem fs : ZIPS) {
                try {
                    fs.close();
                } catch (Exception ignored) {
                }
            }
            ZIPS.clear();
            VARIANTS.clear();
            basePack = pack;
        }
        Object cached = VARIANTS.get(kind);
        if (cached != null) return cached == NONE ? null : cached;

        Class<?> optionValuesClass = Class.forName("net.irisshaders.iris.shaderpack.option.values.OptionValues");
        Object options = pack.getClass().getMethod("getShaderPackOptions").invoke(pack);
        Object optionSet = options.getClass().getMethod("getOptionSet").invoke(options);
        Map<?, ?> booleans = (Map<?, ?>) optionSet.getClass().getMethod("getBooleanOptions").invoke(optionSet);
        Map<?, ?> strings = (Map<?, ?>) optionSet.getClass().getMethod("getStringOptions").invoke(optionSet);
        Object values = options.getClass().getMethod("getOptionValues").invoke(options);
        Method boolOrDefault = optionValuesClass.getMethod("getBooleanValueOrDefault", String.class);
        Method stringOrDefault = optionValuesClass.getMethod("getStringValueOrDefault", String.class);

        Map<String, String> applied = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : OVERRIDES.get(kind).entrySet()) {
            String key = e.getKey(), value = e.getValue();
            if (booleans.containsKey(key)) {
                if (!String.valueOf(boolOrDefault.invoke(values, key)).equals(value)) applied.put(key, value);
            } else if (strings.containsKey(key)) {
                Object merged = strings.get(key);
                Object option = merged.getClass().getMethod("getOption").invoke(merged);
                List<?> allowed = (List<?>) option.getClass().getMethod("getAllowedValues").invoke(option);
                if (allowed.contains(value) && !value.equals(stringOrDefault.invoke(values, key))) applied.put(key, value);
            }
        }
        if (applied.isEmpty()) {
            VARIANTS.put(kind, NONE);
            Starhaven.LOG.info("[shaders] {}: nothing to change for {} places, the pack runs as set", name, kind.name().toLowerCase(Locale.ROOT));
            return null;
        }

        // the user's own settings (as Iris saves them), then the overrides
        Object mutable = optionValuesClass.getMethod("mutableCopy").invoke(values);
        Map<String, String> configs = new HashMap<>();
        ((Map<?, ?>) mutable.getClass().getMethod("getBooleanValues").invoke(mutable))
            .forEach((k, v) -> configs.put(String.valueOf(k), String.valueOf(v)));
        ((Map<?, ?>) mutable.getClass().getMethod("getStringValues").invoke(mutable))
            .forEach((k, v) -> configs.put(String.valueOf(k), String.valueOf(v)));
        configs.putAll(applied);

        Path packPath = ((Path) iris.getMethod("getShaderpacksDirectory").invoke(null)).resolve(name);
        boolean zip = !Files.isDirectory(packPath);
        Path root = zip ? zipRoot(packPath) : packPath.resolve("shaders");
        if (root == null) throw new IllegalStateException("no shaders directory in " + packPath.getFileName());
        Object defines = Class.forName("net.irisshaders.iris.gl.shader.StandardMacros")
            .getMethod("createStandardEnvironmentDefines").invoke(null);
        Class<?> packClass = Class.forName("net.irisshaders.iris.shaderpack.ShaderPack");
        Object variant = packClass.getConstructor(Path.class, Map.class, com.google.common.collect.ImmutableList.class, boolean.class)
            .newInstance(root, configs, defines, zip);
        StringBuilder sb = new StringBuilder();
        applied.forEach((k, v) -> sb.append(sb.isEmpty() ? "" : " ").append(k).append('=').append(v));
        lastApplied = sb.toString();
        VARIANTS.put(kind, variant);
        return variant;
    }

    /**
     * Starts drawing Starhaven's sky bodies (planets, moons, suns, rings, their atmospheres). In a space pipeline built
     * here the pack is told it is drawing the moon: Complementary gives custom sky geometry ("Custom Sky") the square of
     * its colour times a steep fade towards the horizon, which left the Moon ahead of a ship nearly black and the planet
     * below invisible; its moon stage keeps the colours (brightest parts a little brighter) and, with
     * {@code SUN_MOON_HORIZON} off, only fades gently below the horizon. Everywhere else (no shaders, Starhaven Shaders,
     * other packs, the Overworld) nothing changes. Always pair with {@link #bodiesEnd()}.
     */
    public static void bodiesBegin() {
        phasePipeline = null;
        if (MOON_STAGE_PIPELINES.isEmpty()) return;
        try {
            if (!phaseLooked) {
                phaseLooked = true;
                Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
                getPipelineManager = iris.getMethod("getPipelineManager");
                getPipeline = Class.forName("net.irisshaders.iris.pipeline.PipelineManager").getMethod("getPipelineNullable");
                Class<?> wrp = Class.forName("net.irisshaders.iris.pipeline.WorldRenderingPipeline");
                Class<?> phase = Class.forName("net.irisshaders.iris.pipeline.WorldRenderingPhase");
                getPhase = wrp.getMethod("getPhase");
                setPhase = wrp.getMethod("setPhase", phase);
                moonPhase = phase.getField("MOON").get(null);
            }
            if (setPhase == null) return;
            Object pipeline = getPipeline.invoke(getPipelineManager.invoke(null));
            if (pipeline == null || !MOON_STAGE_PIPELINES.contains(pipeline)) return;
            savedPhase = getPhase.invoke(pipeline);
            setPhase.invoke(pipeline, moonPhase);
            phasePipeline = pipeline;
        } catch (Throwable t) {
            setPhase = null;   // incompatible Iris: never try again
            Starhaven.LOG.warn("[shaders] cannot set Iris' render stage; sky bodies keep the custom-sky look: {}", t.toString());
        }
    }

    /** Ends {@link #bodiesBegin()}: the pipeline's previous stage again. */
    public static void bodiesEnd() {
        Object pipeline = phasePipeline;
        if (pipeline == null) return;
        phasePipeline = null;
        try {
            setPhase.invoke(pipeline, savedPhase);
        } catch (Throwable ignored) {
        }
    }

    /** The pack's {@code shaders} folder inside its ZIP (at the root or one folder down, as Iris accepts). */
    @Nullable
    private static Path zipRoot(Path zip) throws Exception {
        FileSystem fs = FileSystems.newFileSystem(zip, IrisSpacePipelines.class.getClassLoader());
        ZIPS.add(fs);
        Path top = fs.getRootDirectories().iterator().next();
        Path direct = top.resolve("shaders");
        if (Files.isDirectory(direct)) return direct;
        try (Stream<Path> walk = Files.walk(top, 2)) {
            return walk.filter(Files::isDirectory)
                .filter(p -> p.getFileName() != null && p.getFileName().toString().equals("shaders"))
                .findFirst().orElse(null);
        }
    }
}
