package com.starhaven.ancient.ruin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How a world's environment shapes its ruins: what drifts against the walls, what grows on them, what the ground and
 * rock are, how worn the stone is, whether ice has crept into the lower rooms, and which glyph lamps still burn. The
 * ancient architecture is the same everywhere; preservation and atmosphere are the world's. Blocks are named by id and
 * resolved when a ruin is planned (every world block exists by then).
 *
 * @param ground  the world's surface block (rubble mounds, fills)
 * @param rock    the world's rock (foundations under a ruin on uneven ground)
 * @param drift   a loose block piled against walls and over floors (dust, sand, snow, ash); "" = none
 * @param growth  what grows on old stone (moss, roots); "" = nothing (airless and frozen worlds)
 * @param hanging what hangs from ceilings and ledges (vines); "" = nothing
 * @param ice     ice that has crept into low rooms and filled cracks; "" = none
 * @param erosion 0..1: how much of the stone has weathered, cracked or fallen (vacuum preserves; storms and roots do not)
 * @param litLamps share of the dead glyph lamps that still burn (0..1)
 * @param liquid  a liquid found pooled in low places ("" = none; lava on the volcanic worlds)
 */
public record Palette(String id, String ground, String rock, String drift, String growth, String hanging, String ice,
                      float erosion, float litLamps, String liquid) {

    public static final Map<String, Palette> ALL = new LinkedHashMap<>();

    static {
        // the Sun's system: vacuum keeps edges sharp; dust and sand bury instead
        add(new Palette("moon", "starhaven:lunar_regolith", "starhaven:lunar_rock", "starhaven:lunar_regolith", "", "", "", 0.12f, 0.05f, ""));
        add(new Palette("mars", "starhaven:mars_regolith", "starhaven:mars_rock", "starhaven:mars_dust", "", "", "", 0.35f, 0.04f, ""));
        add(new Palette("mercury", "starhaven:mercury_regolith", "starhaven:mercury_rock", "starhaven:mercury_regolith", "", "", "", 0.3f, 0.02f, ""));
        add(new Palette("venus", "starhaven:venus_regolith", "starhaven:venus_basalt", "starhaven:sulfur_crust", "", "", "", 0.55f, 0.0f, ""));
        add(new Palette("europa", "starhaven:europa_frost", "starhaven:europa_ice", "starhaven:europa_frost", "", "", "starhaven:europa_ice", 0.2f, 0.08f, ""));
        add(new Palette("titan", "starhaven:titan_pebbles", "starhaven:titan_bedrock_ice", "starhaven:tholin_sand", "", "", "", 0.4f, 0.06f, ""));
        add(new Palette("enceladus", "starhaven:enceladus_snow", "starhaven:enceladus_ice", "starhaven:enceladus_snow", "", "", "starhaven:enceladus_ice", 0.15f, 0.08f, ""));
        // Halcyon
        add(new Palette("viridia", "starhaven:viridia_soil", "starhaven:viridia_stone", "starhaven:viridia_loam", "minecraft:moss_block", "minecraft:vine", "", 0.5f, 0.1f, ""));
        add(new Palette("neridia", "starhaven:neridia_sand", "starhaven:neridia_basalt", "starhaven:neridia_sand", "starhaven:reefstone", "", "", 0.45f, 0.15f, ""));
        add(new Palette("aetheris", "starhaven:aether_turf", "starhaven:skystone", "", "minecraft:moss_block", "", "", 0.4f, 0.1f, ""));
        add(new Palette("vulkar", "starhaven:vulkar_ash", "starhaven:vulkar_basalt", "starhaven:vulkar_ash", "", "", "", 0.45f, 0.05f, "minecraft:lava"));
        // Elysian
        add(new Palette("zephyria", "starhaven:zephyr_soil", "starhaven:zephyr_stone", "", "minecraft:moss_block", "minecraft:vine", "", 0.45f, 0.1f, ""));
        add(new Palette("aurora", "starhaven:aurora_soil", "starhaven:aurora_stone", "", "minecraft:moss_block", "minecraft:vine", "", 0.5f, 0.12f, ""));
        add(new Palette("pelagia", "starhaven:pelagia_sand", "starhaven:pelagia_tuff", "starhaven:pelagia_sand", "starhaven:coralstone", "", "", 0.45f, 0.15f, ""));
        // Obsidian
        add(new Palette("ferrus", "starhaven:rust_sand", "starhaven:ferrus_rock", "starhaven:rust_sand", "", "", "", 0.35f, 0.04f, ""));
        add(new Palette("tempest", "starhaven:tempest_turf", "starhaven:tempest_stone", "", "minecraft:moss_block", "", "", 0.55f, 0.08f, ""));
        add(new Palette("infernum", "starhaven:pyroclast", "starhaven:infernum_basalt", "starhaven:pyroclast", "", "", "", 0.5f, 0.03f, "minecraft:lava"));
        // Nyx: dark worlds, so more of the old lamps are found still burning
        add(new Palette("noctis", "starhaven:noctis_soil", "starhaven:noctis_stone", "", "starhaven:noctis_moss", "minecraft:vine", "", 0.45f, 0.3f, ""));
        add(new Palette("glacius", "starhaven:rime_snow", "starhaven:glacius_rock", "starhaven:rime_snow", "", "", "starhaven:glacial_ice", 0.2f, 0.2f, ""));
        add(new Palette("umbra", "starhaven:umbra_regolith", "starhaven:umbra_stone", "starhaven:umbra_regolith", "", "", "", 0.25f, 0.3f, ""));
        // orbits: nothing drifts, nothing grows; the old machines are dimly alive
        add(new Palette("orbit", "starhaven:ancient_stone", "starhaven:ancient_stone", "", "", "", "", 0.15f, 0.35f, ""));
    }

    private static void add(Palette p) {
        ALL.put(p.id(), p);
    }

    /** The palette of a world (every orbit shares one). */
    public static Palette of(String id) {
        Palette p = ALL.get(id.endsWith("_orbit") ? "orbit" : id);
        if (p == null) throw new IllegalArgumentException("no ruin palette " + id);
        return p;
    }

    static BlockState state(String id) {
        if (id == null || id.isEmpty()) return null;
        Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        return b == Blocks.AIR ? null : b.defaultBlockState();
    }

    public BlockState groundState() { return orElse(state(ground), Blocks.GRAVEL); }
    public BlockState rockState() { return orElse(state(rock), Blocks.STONE); }
    /** Null when nothing drifts here. */
    public BlockState driftState() { return state(drift); }
    public BlockState growthState() { return state(growth); }
    public BlockState hangingState() { return state(hanging); }
    public BlockState iceState() { return state(ice); }
    public BlockState liquidState() { return state(liquid); }

    private static BlockState orElse(BlockState s, Block b) {
        return s != null ? s : b.defaultBlockState();
    }

    /** Whether this world has an atmosphere that weathers (growth or storms): used for rounding off broken tops. */
    public boolean weathers() {
        return erosion >= 0.4f;
    }
}
