package com.starhaven.industry;

import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Orbital Survey Scanner (Stage 5): built on a station, it maps the world below (Earth orbit → nothing to find;
 * lunar orbit → the Moon; Mars orbit → Mars; Jupiter orbit → Europa; Saturn orbit → Titan) one abandoned site per
 * minute of scanning at 60 E/t, searching outward from the station's own coordinates. Each find becomes a marker on
 * the PDA map of everyone near the scanner and their crew — its position is approximate (±24 blocks), so you still
 * have to go and look. It reveals at most {@link #MAX_FINDS} sites (the nearest ones), never the whole world.
 */
public class SurveyScanner extends ProcessMachine {

    public static final int POWER = 60, TICKS = 1200, MAX_FINDS = 24, ACCURACY = 48;
    public static final String[] STATUSES = {"idle", "working", "no_power", "wrong_place", "nothing_below", "done"};

    private int finds;

    public SurveyScanner(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SURVEY_SCANNER, pos, state, 1);
    }

    public SurveyScanner(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 1);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS; }
    @Override protected int extra() { return finds; }
    @Override protected MenuType<ProcessMenu> menuType() { return ModMenus.SURVEY_SCANNER; }
    @Override protected boolean acceptsInput(ItemStack stack) { return false; }
    @Override protected String key() { return "survey_scanner"; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    public int finds() {
        return finds;
    }

    public String statusKey() {
        return status;
    }

    /** The world this orbit looks down on, or null (not in orbit / nothing to survey). */
    @Nullable
    public static Planet target(ServerLevel level) {
        Planet here = Planets.of(level.dimension()).orElse(null);
        if (here == null || !here.orbit()) return null;
        Planet below = Planets.surfaceOf(here);
        return below == null || below == Planets.EARTH ? null : below;
    }

    /** Sites in cells spiralling outward from (x, z): the order the scanner finds them in. */
    public static List<int[]> sitesNear(long seed, Planet target, int x, int z, int count) {
        List<int[]> out = new ArrayList<>();
        int cell = cellOf(target);
        if (cell <= 0) return out;
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        for (int r = 0; out.size() < count && r < 12; r++) {
            for (int dx = -r; dx <= r && out.size() < count; dx++) {
                for (int dz = -r; dz <= r && out.size() < count; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int[] s = site(seed, target, cx + dx, cz + dz);
                    if (s != null) out.add(s);
                }
            }
        }
        return out;
    }

    private static int cellOf(Planet p) {
        if (p == Planets.MOON) return com.starhaven.science.Sites.CELL;
        if (p == Planets.MARS) return com.starhaven.mars.MarsSites.CELL;
        var halcyon = com.starhaven.halcyon.HalcyonSites.worldOf(p.dimension());
        if (halcyon != null) return com.starhaven.halcyon.HalcyonSites.cell(halcyon);
        var elysian = com.starhaven.elysian.ElysianSites.worldOf(p.dimension());
        if (elysian != null) return com.starhaven.elysian.ElysianSites.cell(elysian);
        var nyx = com.starhaven.nyx.NyxSites.worldOf(p.dimension());       // Stage 6G
        if (nyx != null) return com.starhaven.nyx.NyxSites.cell(nyx);
        var kind = com.starhaven.destination.DestinationSites.kindOf(p.dimension());
        return kind == null ? 0 : com.starhaven.destination.DestinationSites.cell(kind);
    }

    @Nullable
    private static int[] site(long seed, Planet p, int cx, int cz) {
        if (p == Planets.MOON) {
            var s = com.starhaven.science.Sites.siteOf(seed, cx, cz);
            return s == null ? null : new int[]{s.x(), s.z()};
        }
        if (p == Planets.MARS) {
            var s = com.starhaven.mars.MarsSites.siteOf(seed, cx, cz);
            return s == null ? null : new int[]{s.x(), s.z()};
        }
        var halcyon = com.starhaven.halcyon.HalcyonSites.worldOf(p.dimension());
        if (halcyon != null) {   // Stage 5: Halcyon orbit looks down on Viridia's survey-probe wrecks
            var h = com.starhaven.halcyon.HalcyonSites.siteOf(seed, halcyon, cx, cz);
            return new int[]{h.x(), h.z()};
        }
        var elysian = com.starhaven.elysian.ElysianSites.worldOf(p.dimension());
        if (elysian != null) {   // Stage 6E: Elysian orbit looks down on Aurora's Pathfinder sites
            var e = com.starhaven.elysian.ElysianSites.siteOf(seed, elysian, cx, cz);
            return new int[]{e.x(), e.z()};
        }
        var nyx = com.starhaven.nyx.NyxSites.worldOf(p.dimension());       // Stage 6G: Nyx orbit looks down on Noctis
        if (nyx != null) {
            var n = com.starhaven.nyx.NyxSites.siteOf(seed, nyx, cx, cz);
            return new int[]{n.x(), n.z()};
        }
        var kind = com.starhaven.destination.DestinationSites.kindOf(p.dimension());
        if (kind == null) return null;
        var s = com.starhaven.destination.DestinationSites.siteOf(seed, kind, cx, cz);
        return new int[]{s.x(), s.z()};
    }

    /** The discovery id of a survey find: "survey_<dimension path>_<x>_<z>" with x/z on the accuracy grid. */
    public static String findId(Planet p, int x, int z) {
        int ax = Math.floorDiv(x, ACCURACY) * ACCURACY + ACCURACY / 2, az = Math.floorDiv(z, ACCURACY) * ACCURACY + ACCURACY / 2;
        return "survey_" + p.dimension().location().getPath() + "_" + ax + "_" + az;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        Planet target = target(level);
        if (!Planets.isOrbit(level)) {
            status = "wrong_place";
        } else if (target == null) {
            status = "nothing_below";
        } else if (finds >= com.starhaven.infra.Projects.scannerFinds(level, pos, MAX_FINDS)) {   // Stage 6I: 40 with the Gravitational Observatory
            status = "done";
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            grid.draw(POWER);
            status = "working";
            progress += com.starhaven.infra.Projects.scannerStep(level, pos);   // Stage 6I: twice as fast with the Gravitational Observatory
            if (progress >= TICKS) {
                progress = 0;
                reveal(level, pos, target);
            }
            if (level.getGameTime() % 100 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.3f, 1.6f);
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    private void reveal(ServerLevel level, BlockPos pos, Planet target) {
        var sites = sitesNear(level.getSeed(), target, pos.getX(), pos.getZ(), finds + 1);
        if (sites.size() <= finds) {
            finds = MAX_FINDS;
            return;
        }
        int[] s = sites.get(finds);
        finds++;
        String id = findId(target, s[0], s[1]);
        int ax = Math.floorDiv(s[0], ACCURACY) * ACCURACY + ACCURACY / 2, az = Math.floorDiv(s[1], ACCURACY) * ACCURACY + ACCURACY / 2;
        java.util.Set<ServerPlayer> told = new java.util.HashSet<>();
        for (ServerPlayer p : com.starhaven.capstone.Capstones.near(level, pos, 24)) {
            told.add(p);
            var crew = com.starhaven.crew.Crews.get(level.getServer()).crewOf(p.getUUID());
            if (crew != null) told.addAll(com.starhaven.crew.Crews.online(level.getServer(), crew));
        }
        for (ServerPlayer p : told) {
            if (com.starhaven.discovery.Discoveries.unlock(p, id)) {
                p.displayClientMessage(Component.translatable("message.starhaven.survey_find", target.displayName(), ax, az, ACCURACY / 2)
                    .withStyle(ChatFormatting.AQUA), false);
            }
            com.starhaven.advancement.Milestones.award(p, "orbital_survey");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        tag.putInt("Finds", finds);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        finds = tag.getInt("Finds");
    }
}
