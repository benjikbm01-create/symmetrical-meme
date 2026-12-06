package com.starhaven.industry;

import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Power from the place itself (Stage 5). Like solar panels, these use an environment rather than a fuel, so each one
 * only works where that environment exists, says why when it does not, and produces nothing while its chunk is
 * unloaded:
 * <ul>
 * <li><b>Hydrothermal Vent Generator</b> — in water, within 3 blocks of a hydrothermal vent (Europa's sea floor):
 *     35 E/t per vent in reach, up to 2 vents (70 E/t).</li>
 * <li><b>Geothermal Generator</b> — lava within 4 blocks below it (Venus's fissures and lava plains; also deep lava
 *     on other worlds): 25 E/t per lava block under it up to 3, ×1.4 on a hot world (Venus, Mercury).</li>
 * <li><b>Wind Turbine</b> — open sky above, an atmosphere to push it: Earth, Mars (thin air but its storms), Titan
 *     (thick air) and Venus (dense, slow winds). Output rises with height above the ground and with gusts.</li>
 * <li><b>Geyser Tap</b> — directly above or beside a geyser vent (Enceladus): each eruption spins it hard; it stores
 *     the surge and releases it evenly between eruptions (about 30 E/t on average per vent).</li>
 * <li><b>Tidal Generator</b> (Stage 5D) — in the sea: at least 12 water source blocks around it. Output follows the
 *     tide (two highs a day) and the world: Neridia's two close moons raise the strongest tides (up to 48 E/t), Earth's
 *     Moon a third of that; other seas have no tide worth having.</li>
 * <li><b>Updraft Turbine</b> (Stage 6E) — over a deep drop (open air at least 16 blocks straight down) with open sky
 *     above: the thermals that rise off sunlit valley floors and up cliff faces turn it. Zephyria's deep valleys and
 *     floating landmasses make the strongest (up to 60 E/t by day, a third of that at night); elsewhere with an
 *     atmosphere a fraction of that.</li>
 * <li><b>Wave Generator</b> (Stage 6E) — on the sea surface (water below, sky above) with a long open fetch: open sea
 *     in at least two directions for 24 blocks lets the wind build swell. Pelagia's steady trade winds raise the best
 *     waves (about 40 E/t, rising and falling with the sets); other windy seas less.</li>
 * </ul>
 */
public class EnvironmentGenerator extends PoweredBlockEntity {

    public enum Kind { VENT, GEOTHERMAL, WIND, GEYSER, TIDAL, UPDRAFT, WAVE }

    private final Kind kind;
    private long output;
    /** Status key (status.starhaven.env_gen.<key>) and its number. */
    private String status = "starting";
    private int detail;
    /** Geyser tap: energy captured from eruptions, released between them. */
    private long surge;
    /** Stage 7, wind: rotor speed step for clients; and the multi-block bookkeeping (old single-block turbines). */
    private int spin;
    /** Stage 7J, geyser tap: the stored surge as a gauge step 0-15 for clients (never saved: recomputed each second). */
    private int gauge;
    private final com.starhaven.machine.FormKeeper form = new com.starhaven.machine.FormKeeper();

    public EnvironmentGenerator(BlockEntityType<?> type, BlockPos pos, BlockState state, Kind kind) {
        super(type, pos, state);
        this.kind = kind;
    }

    public static EnvironmentGenerator vent(BlockPos pos, BlockState state) {
        return new EnvironmentGenerator(ModBlockEntities.VENT_GENERATOR, pos, state, Kind.VENT);
    }

    public static EnvironmentGenerator geothermal(BlockPos pos, BlockState state) {
        return new EnvironmentGenerator(ModBlockEntities.GEOTHERMAL_GENERATOR, pos, state, Kind.GEOTHERMAL);
    }

    public static EnvironmentGenerator wind(BlockPos pos, BlockState state) {
        return new EnvironmentGenerator(ModBlockEntities.WIND_TURBINE, pos, state, Kind.WIND);
    }

    public static EnvironmentGenerator geyser(BlockPos pos, BlockState state) {
        return new EnvironmentGenerator(ModBlockEntities.GEYSER_TAP, pos, state, Kind.GEYSER);
    }

    public static EnvironmentGenerator tidal(BlockPos pos, BlockState state) {
        return new EnvironmentGenerator(com.starhaven.halcyon.HalcyonContent.TIDAL_GENERATOR_BE, pos, state, Kind.TIDAL);
    }

    public static EnvironmentGenerator updraft(BlockPos pos, BlockState state) {
        return new EnvironmentGenerator(com.starhaven.elysian.ElysianContent.UPDRAFT_TURBINE_BE, pos, state, Kind.UPDRAFT);
    }

    public static EnvironmentGenerator wave(BlockPos pos, BlockState state) {
        return new EnvironmentGenerator(com.starhaven.elysian.ElysianContent.WAVE_GENERATOR_BE, pos, state, Kind.WAVE);
    }

    public Kind kind() {
        return kind;
    }

    public long output() {
        return output;
    }

    public String status() {
        return status;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if (kind == Kind.GEYSER) {
            geyserTick(level, pos);
        } else if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            switch (kind) {
                case VENT -> vent(level, pos);
                case GEOTHERMAL -> geothermal(level, pos);
                case WIND -> wind(level, pos);
                case TIDAL -> tidal(level, pos);
                case UPDRAFT -> updraft(level, pos);
                case WAVE -> wave(level, pos);
                default -> { }
            }
        }
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            setLit(output > 0);
            // Stage 7: the rotor's speed follows the real output (0-15), sent to watching clients when it changes. Stage 7J:
            // every generator with a moving part (vent impeller, updraft fan, wave float) sends it the same way, and the
            // geyser tap its stored surge for the gauge needle (0-15)
            int s = output <= 0 ? 0 : (int) Math.max(1, Math.min(15, Math.round(Math.sqrt(output) * 2)));
            int g = kind == Kind.GEYSER ? gaugeStep(surge) : 0;
            if (s != spin || g != gauge) {
                spin = s;
                gauge = g;
                if (synced()) level.sendBlockUpdated(pos, state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
        }
        if (kind == Kind.WIND) form.tick(level, pos, state, this::setChanged);
    }

    /** Stage 7: the turbine rotor's target speed step 0-15 (synced to clients; 0 = still). Stage 7J: every kind but
     *  geothermal and tidal (no moving part drawn) sends it: the vent impeller, updraft fan and wave float follow it. */
    public int spin() {
        return spin;
    }

    /** Stage 7J: the geyser tap's stored surge as a gauge step 0-15 (synced to clients; 0 = empty, 15 = full). */
    public int gauge() {
        return gauge;
    }

    /** The surge (0..40,000 E) as a gauge step 0-15. */
    public static int gaugeStep(long surge) {
        return (int) Math.max(0, Math.min(15, Math.round(surge * 15.0 / 40_000)));
    }

    /** Whether clients get the update tag (the kinds whose model has a moving part driven by it). */
    private boolean synced() {
        return kind == Kind.WIND || kind == Kind.VENT || kind == Kind.UPDRAFT || kind == Kind.WAVE || kind == Kind.GEYSER;
    }

    public com.starhaven.machine.FormKeeper form() {
        return form;
    }

    // client-side rotor state (the renderer integrates the angle; never read on the server)
    public float rotorAngle, rotorSpeed;
    public double rotorTime = -1;

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return synced() ? net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (synced()) tag.putInt("Spin", spin);
        if (kind == Kind.GEYSER) tag.putInt("Gauge", gauge);
        if (kind == Kind.WIND) form.save(tag);
        return tag;
    }

    @Override
    public long generate() {
        return output;
    }

    // ------------------------------------------------------------------ the four environments

    private void vent(ServerLevel level, BlockPos pos) {
        if (!level.getFluidState(pos.above()).is(FluidTags.WATER) && !level.getBlockState(pos).getFluidState().is(FluidTags.WATER)
            && !level.getFluidState(pos.north()).is(FluidTags.WATER)) {
            set(0, "vent_dry", 0);
            return;
        }
        int vents = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -3, -3), pos.offset(3, 3, 3))) {
            if (level.getBlockState(p).is(ModBlocks.HYDROTHERMAL_VENT)) vents++;
        }
        if (vents == 0) {
            set(0, "vent_none", 0);
            return;
        }
        int used = Math.min(2, vents);
        set(35L * used, used >= 2 ? "vent_max" : "vent_on", used);
    }

    private void geothermal(ServerLevel level, BlockPos pos) {
        int lava = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -4, -1), pos.offset(1, -1, 1))) {
            if (level.getFluidState(p).is(FluidTags.LAVA)) lava++;
        }
        if (lava == 0) {
            set(0, "geo_none", 0);
            return;
        }
        boolean hot = Planets.of(level.dimension()).map(p -> p.has(Planet.Hazard.HEAT)).orElse(false);
        long out = Math.round(25 * Math.min(3, lava) * (hot ? 1.4 : 1.0));
        set(out, hot ? "geo_hot" : "geo_on", Math.min(3, lava));
    }

    /** Air density for wind (Earth = 1), 0 where there is no atmosphere. */
    public static double windDensity(ServerLevel level) {
        return windDensity(level.dimension());
    }

    public static double windDensity(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> k) {
        if (k == net.minecraft.world.level.Level.OVERWORLD) return 1.0;
        if (k == Planets.MARS_KEY) return 0.35;
        if (k == Planets.TITAN_KEY) return 1.5;
        if (k == Planets.VENUS_KEY) return 1.1;
        // Stage 5D: Halcyon. Aetheris' jet-stream winds blow without pause around its islands: the best wind world.
        if (k == Planets.AETHERIS_KEY) return 2.2;
        if (k == Planets.NERIDIA_KEY) return 1.2;
        if (k == Planets.VIRIDIA_KEY) return 0.9;
        if (k == Planets.VULKAR_KEY) return 0.8;
        // Stage 6E: Elysian
        if (k == Planets.ZEPHYRIA_KEY) return 1.3;
        if (k == Planets.AURORA_KEY) return 0.9;
        if (k == Planets.PELAGIA_KEY) return 1.4;
        // Stage 6F: Obsidian. Tempest's gales are second only to Aetheris (and its storms add more).
        if (k == com.starhaven.obsidian.ObsidianPlanets.TEMPEST_KEY) return 1.8;
        if (k == com.starhaven.obsidian.ObsidianPlanets.FERRUS_KEY) return 0.4;
        if (k == com.starhaven.obsidian.ObsidianPlanets.INFERNUM_KEY) return 1.0;
        // Stage 6G: Nyx. Noctis' air flows steadily across the terminator (its power answer); Glacius' air is thin.
        if (k == Planets.NOCTIS_KEY) return 1.1;
        if (k == Planets.GLACIUS_KEY) return 0.5;
        return 0;
    }

    private void wind(ServerLevel level, BlockPos pos) {
        double density = windDensity(level);
        if (density <= 0) {
            set(0, "wind_vacuum", 0);
            return;
        }
        BlockState self = level.getBlockState(pos);
        boolean full = com.starhaven.block.MultiblockMachineBlock.assembled(self);
        // Stage 7: an assembled turbine looks for sky above its nacelle, and its blades need their sweep clear
        if (!level.canSeeSky(full ? pos.above(3) : pos.above())) {
            set(0, "wind_sheltered", 0);
            return;
        }
        if (full && !com.starhaven.block.MachineForms.WIND.clear(level, pos, self.getValue(com.starhaven.block.MachineBlock.FACING))) {
            set(0, "wind_blocked", 0);
            return;
        }
        // height above the local ground (a turbine on a mast or a hill catches more wind)
        int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX() + 6, pos.getZ() + 6);
        int above = Math.max(0, pos.getY() - Math.min(ground, pos.getY()));
        double height = Math.min(2.0, 0.6 + above / 12.0);
        // gusts: a slow, deterministic wave per place
        double t = level.getGameTime() / 400.0 + (pos.getX() * 0.013 + pos.getZ() * 0.017);
        double gust = 0.65 + 0.35 * Math.sin(t) * Math.sin(t * 0.37 + 1.3);
        double storm = 1 + 2.5 * com.starhaven.mars.MarsWeather.intensity(level);
        if (level.isThundering()) storm = Math.max(storm, 1.8);
        if (level.dimension() == com.starhaven.obsidian.ObsidianPlanets.TEMPEST_KEY) {
            storm = Math.max(storm, 1 + 1.2 * com.starhaven.obsidian.TempestStorms.intensity(level.getGameTime()));
        }
        else if (level.isRaining() && level.dimension() == net.minecraft.world.level.Level.OVERWORLD) storm = Math.max(storm, 1.3);
        long out = Math.round(14 * density * height * gust * storm);
        set(out, storm > 1.2 ? "wind_storm" : height < 1 ? "wind_low" : "wind_on", (int) Math.round(height * 100));
    }

    /** Tide strength of a world (Earth = its Moon's tides), 0 where the sea has no tide worth having. */
    public static double tideStrength(ServerLevel level) {
        var k = level.dimension();
        if (k == Planets.NERIDIA_KEY) return 1.0;
        if (k == net.minecraft.world.level.Level.OVERWORLD) return 0.35;
        return 0;
    }

    /** Height of the tide, 0 (low water) .. 1 (high water): two tides a day. */
    public static double tide(long dayTime) {
        return 0.5 + 0.5 * Math.sin(dayTime / 12000.0 * 2 * Math.PI);
    }

    private void tidal(ServerLevel level, BlockPos pos) {
        int water = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            var f = level.getFluidState(p);
            if (f.is(FluidTags.WATER) && f.isSource()) water++;
        }
        if (water < 12) {
            set(0, "tidal_dry", water);
            return;
        }
        double strength = tideStrength(level);
        if (strength <= 0) {
            set(0, "tidal_none", 0);
            return;
        }
        double t = tide(level.getDayTime());
        double flow = Math.abs(Math.cos(level.getDayTime() / 12000.0 * 2 * Math.PI));
        long out = Math.round(48 * strength * (0.4 + 0.6 * flow) * Math.min(1.0, water / 30.0));
        // the current is fastest between high and low water and slack at the turn
        set(out, t > 0.5 ? "tidal_flood" : "tidal_ebb", (int) Math.round(t * 100));
    }

    /** Thermal strength (Zephyria = 1): how strongly sunlit ground drives air up its cliffs. 0 without air. */
    public static double thermals(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> k) {
        if (k == Planets.ZEPHYRIA_KEY) return 1.0;
        return 0.2 * Math.min(1.5, windDensity(k));
    }

    /** Swell (Pelagia = 1): how steadily the wind raises waves on this world's seas. 0 where there is no wind. */
    public static double swell(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> k) {
        if (k == Planets.PELAGIA_KEY) return 1.0;
        if (k == Planets.NERIDIA_KEY) return 0.5;
        if (k == net.minecraft.world.level.Level.OVERWORLD) return 0.35;
        return 0.15 * Math.min(1.5, windDensity(k));
    }

    /** Open air straight below (up to 64 blocks): the drop an updraft turbine sits over. */
    public static int dropBelow(ServerLevel level, BlockPos pos) {
        int n = 0;
        BlockPos.MutableBlockPos m = pos.mutable();
        for (int i = 1; i <= 64; i++) {
            m.setY(pos.getY() - i);
            if (m.getY() < level.getMinBuildHeight() || !level.getBlockState(m).isAir()) break;
            n++;
        }
        return n;
    }

    private void updraft(ServerLevel level, BlockPos pos) {
        double strength = thermals(level.dimension());
        if (strength <= 0) {
            set(0, "updraft_vacuum", 0);
            return;
        }
        if (!level.canSeeSky(pos.above())) {
            set(0, "updraft_sheltered", 0);
            return;
        }
        int drop = dropBelow(level, pos);
        if (drop < 16) {
            set(0, "updraft_no_drop", drop);
            return;
        }
        // deeper drops catch more of the rising column; the sun drives it (a third at night)
        double depth = Math.min(1.0, 0.35 + drop / 64.0 * 0.65);
        double sun = level.isDay() ? 1.0 : 0.33;
        double t = level.getGameTime() / 300.0 + pos.getX() * 0.011 + pos.getZ() * 0.007;
        double pulse = 0.85 + 0.15 * Math.sin(t);
        long out = Math.round(60 * strength * depth * sun * pulse);
        set(out, level.isDay() ? "updraft_on" : "updraft_night", drop);
        if (out > 0) award(level, pos, "elysian_updraft");
    }

    /** Open water surface in a direction: sampled every 4 blocks over 24. */
    private static boolean fetch(ServerLevel level, BlockPos pos, net.minecraft.core.Direction d) {
        for (int i = 4; i <= 24; i += 4) {
            BlockPos p = pos.relative(d, i);
            if (!level.isLoaded(p)) return false;
            if (!level.getFluidState(p.below()).is(FluidTags.WATER) || !level.getBlockState(p).isAir()) return false;
        }
        return true;
    }

    private void wave(ServerLevel level, BlockPos pos) {
        if (!level.getFluidState(pos.below()).is(FluidTags.WATER)) {
            set(0, "wave_dry", 0);
            return;
        }
        if (!level.canSeeSky(pos.above())) {
            set(0, "wave_sheltered", 0);
            return;
        }
        double strength = swell(level.dimension());
        if (strength <= 0) {
            set(0, "wave_calm", 0);
            return;
        }
        int open = 0;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (fetch(level, pos, d)) open++;
        if (open < 2) {
            set(0, "wave_no_fetch", open);
            return;
        }
        // waves come in sets: a slow swell under quicker crests
        double t = level.getGameTime() / 160.0 + pos.getX() * 0.02;
        double swellSet = 0.75 + 0.25 * Math.sin(t) * Math.sin(t * 0.31 + 0.7);
        long out = Math.round(40 * strength * swellSet * (open >= 3 ? 1.0 : 0.8));
        set(out, "wave_on", open);
        if (out > 0) award(level, pos, "elysian_wave");
    }

    /** The advancement for running one of the Elysian generators, for players nearby (checked every 5 s). */
    private static void award(ServerLevel level, BlockPos pos, String id) {
        if ((level.getGameTime() + pos.asLong()) % 100 >= 20) return;
        for (net.minecraft.server.level.ServerPlayer p : level.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class,
                new net.minecraft.world.phys.AABB(pos).inflate(16))) {
            com.starhaven.advancement.Milestones.award(p, id);
        }
    }

    private void geyserTick(ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        if ((now + pos.asLong()) % 20 == 0) {
            int vents = 0;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, 0, 1))) {
                if (level.getBlockState(p).is(ModBlocks.GEYSER_VENT)) vents++;
            }
            detail = vents;
        }
        if (detail == 0) {
            set(0, "geyser_none", 0);
            surge = 0;
            return;
        }
        // an eruption of any vent below fills the buffer (3 s of 400-tick cycle)
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, 0, 1))) {
            if (level.getBlockState(p).is(ModBlocks.GEYSER_VENT) && com.starhaven.destination.GeyserVentBlock.phase(now, p) < 60) {
                surge = Math.min(40_000, surge + 200);
            }
        }
        long out = Math.min(surge, 30L * Math.min(2, detail) + surge / 400);
        surge -= out;
        output = out;
        status = out > 0 ? "geyser_on" : "geyser_wait";
        if (out > 0) setChanged();
    }

    private void set(long out, String status, int detail) {
        this.output = out;
        this.status = status;
        this.detail = detail;
    }

    @Override
    public Component statusLine() {
        Component line = Component.translatable("status.starhaven.env_gen." + status, output, detail)
            .withStyle(output > 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD);
        return Component.empty().append(line).append("  ").append(gridLine(grid()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        tag.putLong("Surge", surge);
        form.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        surge = tag.getLong("Surge");
        spin = tag.getInt("Spin");
        gauge = tag.getInt("Gauge");    // only ever present in a client update (not saved)
        form.load(tag);
    }
}
