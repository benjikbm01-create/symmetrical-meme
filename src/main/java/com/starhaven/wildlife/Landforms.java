package com.starhaven.wildlife;

import com.starhaven.discovery.Discovery;
import com.starhaven.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Stage 7F: the Stage 7C landforms as scanner discoveries, so the Discovery Log can list the geology a player has
 * really stood in front of. Aim the scanner at the rock of a formation where it stands and it recognises the shape with
 * a small, bounded test around the aimed block (at most a few hundred block reads, only while scanning):
 * <ul>
 *   <li><b>cavern</b> (lava tubes, hollows caverns, methane caves, sea pockets, glacier caves, crystal caverns,
 *       graviton vaults): a wall block of that formation in a roofed space (no sky above it) with open air beside it;</li>
 *   <li><b>spire</b> (hoodoos, ice spires, penitentes, chaos rafts, basalt columns): a column of its rock at least three
 *       blocks tall standing free (air on three or more sides);</li>
 *   <li><b>arch</b>: its rock with at least two blocks of air under it and ground below that (an overhang);</li>
 *   <li><b>fissure</b> (fumaroles, lava rifts): its rock within 3 blocks of lava;</li>
 *   <li><b>outcrop</b> (ilmenite outcrops, hematite beds, melt sheets): its ore open to the sky.</li>
 * </ul>
 * Only the world the formation belongs to counts. Natural caves or cliffs elsewhere can occasionally pass the test too —
 * the log calls it what a field geologist would.
 */
public final class Landforms {

    public enum Shape { CAVERN, SPIRE, ARCH, FISSURE, OUTCROP }

    public record Landform(String id, String planet, Shape shape, List<String> rock, Supplier<Item> icon) {
        public String discoveryId() {
            return "landform_" + id;
        }

        boolean isRock(BlockState s) {
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(s.getBlock());
            return rock.contains(key.getPath()) && key.getNamespace().equals("starhaven");
        }
    }

    private static Landform l(String id, String planet, Shape shape, Supplier<Item> icon, String... rock) {
        return new Landform(id, planet, shape, List.of(rock), icon);
    }

    public static final List<Landform> ALL = List.of(
        l("moon_lava_tube", "moon", Shape.CAVERN, () -> ModItems.LUNAR_ROCK, "lunar_basalt", "lunar_rock", "anorthosite"),
        l("moon_ilmenite_outcrop", "moon", Shape.OUTCROP, () -> ModItems.RAW_ILMENITE, "ilmenite_ore"),
        l("mars_hoodoos", "mars", Shape.SPIRE, () -> ModItems.LAYERED_SEDIMENT, "layered_sediment", "mars_rock", "mars_basalt"),
        l("mars_arch", "mars", Shape.ARCH, () -> ModItems.MARS_REGOLITH, "layered_sediment", "mars_rock", "mars_basalt"),
        l("mars_hematite_bed", "mars", Shape.OUTCROP, () -> ModItems.RAW_HEMATITE, "hematite_ore"),
        l("mars_glacier_cave", "mars", Shape.CAVERN, () -> ModItems.LUNAR_ICE_CRYSTAL, "polar_ice", "subsurface_ice"),
        l("mercury_melt_sheet", "mercury", Shape.OUTCROP, () -> ModItems.IMPACT_GLASS, "impact_glass"),
        l("mercury_hollows_cavern", "mercury", Shape.CAVERN, () -> ModItems.IMPACT_GLASS, "mercury_hollows", "impact_glass"),
        l("venus_fumarole", "venus", Shape.FISSURE, () -> ModItems.SULFUR, "sulfur_crust"),
        l("venus_lava_tube", "venus", Shape.CAVERN, () -> ModItems.SULFUR, "venus_basalt", "sulfur_crust"),
        l("titan_methane_cave", "titan", Shape.CAVERN, () -> Items.COAL, "titan_bedrock_ice", "tholin_sand"),
        l("titan_ice_spires", "titan", Shape.SPIRE, () -> Items.PACKED_ICE, "titan_bedrock_ice"),
        l("titan_arch", "titan", Shape.ARCH, () -> Items.PACKED_ICE, "titan_bedrock_ice", "tholin_sand"),
        l("enceladus_sea_pocket", "enceladus", Shape.CAVERN, () -> ModItems.PLUME_CRYSTAL, "tiger_stripe_ice", "plume_crystal_cluster"),
        l("enceladus_penitentes", "enceladus", Shape.SPIRE, () -> Items.ICE, "enceladus_ice"),
        l("enceladus_ice_arch", "enceladus", Shape.ARCH, () -> Items.ICE, "enceladus_ice", "tiger_stripe_ice"),
        l("europa_penitentes", "europa", Shape.SPIRE, () -> Items.ICE, "europa_ice", "europa_chaos_ice"),
        l("europa_chaos_rafts", "europa", Shape.ARCH, () -> Items.BLUE_ICE, "europa_chaos_ice"),
        l("glacius_crystal_cavern", "glacius", Shape.CAVERN, () -> com.starhaven.nyx.NyxItems.CRYO_CRYSTAL, "deep_ice", "rime_crystal"),
        l("umbra_graviton_vault", "umbra", Shape.CAVERN, () -> com.starhaven.nyx.NyxItems.GRAVITON_SHARD, "graviton_crystal"),
        l("vulkar_basalt_columns", "vulkar", Shape.SPIRE, () -> com.starhaven.halcyon.HalcyonItems.VULKAR_BASALT, "vulkar_basalt"),
        l("vulkar_rift", "vulkar", Shape.FISSURE, () -> com.starhaven.halcyon.HalcyonItems.RAW_RHENIUM, "rhenium_ore", "vulkar_basalt"));

    /** One scanner discovery per landform (filed under its world; matches no block on its own: see {@link #recognise}). */
    public static final List<Discovery> DISCOVERIES = ALL.stream()
        .map(f -> new Discovery(f.discoveryId(), f.planet(), f.icon().get(), s -> false)).toList();

    private Landforms() {}

    /** The landform the aimed block belongs to (by world and shape), or null. Bounded and side-independent. */
    @Nullable
    public static Discovery recognise(Level level, BlockPos pos) {
        String planet = com.starhaven.world.Planets.of(level.dimension()).map(com.starhaven.world.Planet::id).orElse("");
        BlockState s = level.getBlockState(pos);
        for (int i = 0; i < ALL.size(); i++) {
            Landform f = ALL.get(i);
            if (!f.planet().equals(planet) || !f.isRock(s)) continue;
            if (matches(level, pos, f)) return DISCOVERIES.get(i);
        }
        return null;
    }

    private static boolean matches(Level level, BlockPos pos, Landform f) {
        return switch (f.shape()) {
            case CAVERN -> !level.canSeeSky(pos.above()) && openBeside(level, pos) && roofed(level, pos);
            case SPIRE -> spire(level, pos, f);
            case ARCH -> level.getBlockState(pos.below()).isAir() && level.getBlockState(pos.below(2)).isAir() && groundBelow(level, pos.below(3));
            case FISSURE -> AlienFlora.near(level, pos, 3, 2, st -> st.getFluidState().is(FluidTags.LAVA));
            case OUTCROP -> level.canSeeSky(pos.above()) || exposed(level, pos);
        };
    }

    private static boolean openBeside(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) if (level.getBlockState(pos.relative(d)).isAir()) return true;
        return false;
    }

    /** A cave: solid rock within 12 blocks above the air next to the wall. */
    private static boolean roofed(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockPos air = pos.relative(d);
            if (!level.getBlockState(air).isAir()) continue;
            for (int k = 1; k <= 12; k++) if (!level.getBlockState(air.above(k)).isAir()) return true;
        }
        return false;
    }

    private static boolean exposed(Level level, BlockPos pos) {
        return level.getBlockState(pos.above()).isAir() && level.canSeeSky(pos.above(2));
    }

    private static boolean groundBelow(Level level, BlockPos from) {
        for (int k = 0; k < 8; k++) if (!level.getBlockState(from.below(k)).isAir()) return true;
        return false;
    }

    /** A free-standing column: the rock runs at least 3 blocks tall through {@code pos}, with air on 3+ sides mid-way. */
    private static boolean spire(Level level, BlockPos pos, Landform f) {
        int bottom = 0, top = 0;
        while (bottom < 12 && f.isRock(level.getBlockState(pos.below(bottom + 1)))) bottom++;
        while (top < 12 && f.isRock(level.getBlockState(pos.above(top + 1)))) top++;
        if (bottom + top + 1 < 3) return false;
        BlockPos mid = pos;
        int open = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(mid.relative(d)).isAir()) open++;
        return open >= 3;
    }
}
