package com.starhaven.deepspace;

import com.starhaven.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndRodBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.Supplier;

/**
 * The hand-designed deep-space sites, written in a site's local frame (x across, y up, z from bow to stern; the bow
 * faces local north). Every room has a purpose and something in it: consoles, bunks, lockers with loot, machinery, logs.
 * <ul>
 *   <li>{@link #brightwater} — the bulk freighter <i>Brightwater</i>: bridge, crew deck, two cargo holds (one torn open),
 *       engineering, twin engines. Dark plating with an orange livery stripe.</li>
 *   <li>{@link #lantern} — the survey ship <i>Lantern</i>: grey-white science hull, sensor dome, labs; broken in two, its
 *       probe bay and engine drifting a few blocks behind.</li>
 *   <li>{@link #amaranth} — the seed ark <i>Amaranth</i>: a long spine, a sleeper bay of empty cryo pods, three glass
 *       garden drums (one shattered, one still green), the seed vault.</li>
 *   <li>{@link #threshold} — Threshold Station: a hub with a comms mast and four arms (observatory, reactor with a
 *       cracked, now harmless core, power room with arcing conduits, habitation ring with a hull breach).</li>
 *   <li>{@link #erebusWatch} — the observation post at Erebus: a crew module, an observation dome and the instrument
 *       platform with its Horizon Array, all facing the hole.</li>
 *   <li>{@link #cinderRig} — a gas-skimming rig in the Ember Nebula with its old Nebula Gas Collector.</li>
 *   <li>{@link #eddy}, {@link #lattice}, {@link #strangeObject} — the anomalies' settings.</li>
 * </ul>
 */
public final class Designs {

    private Designs() {}

    // ------------------------------------------------------------------ palette

    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    private static Supplier<BlockState> darkHull(SitePlan p) {
        return () -> p.chance(0.12) ? s(DeepSpaceBlocks.SCORCHED_HULL) : s(DeepSpaceBlocks.DERELICT_HULL);
    }

    private static Supplier<BlockState> paleHull(SitePlan p) {
        return () -> p.chance(0.08) ? s(DeepSpaceBlocks.SCORCHED_HULL) : p.chance(0.2) ? s(ModBlocks.WEATHERED_HULL) : s(DeepSpaceBlocks.WEATHERED_PANEL);
    }

    private static Supplier<BlockState> debris(SitePlan p) {
        return () -> p.chance(0.5) ? s(ModBlocks.SALVAGE_DEBRIS) : p.chance(0.5) ? s(DeepSpaceBlocks.SCORCHED_HULL) : s(DeepSpaceBlocks.DERELICT_HULL);
    }

    private static BlockState facing(Block b, Direction d) {
        BlockState st = s(b);
        if (st.hasProperty(HorizontalDirectionalBlock.FACING)) return st.setValue(HorizontalDirectionalBlock.FACING, d);
        if (st.hasProperty(com.starhaven.block.MachineBlock.FACING)) return st.setValue(com.starhaven.block.MachineBlock.FACING, d);
        return st;
    }

    private static ResourceKey<LootTable> loot(String name) {
        return DeepSpaceSites.loot(name);
    }

    private static void locker(SitePlan p, int x, int y, int z, Direction d, String table) {
        p.container(x, y, z, facing(ModBlocks.LOCKER, d), loot(table));
    }

    private static void log(SitePlan p, int x, int y, int z, Direction d, int n) {
        p.set(x, y, z, ShipLog.of(n, d));
    }

    // ------------------------------------------------------------------ hull sections

    /**
     * One slice of a hull at z: a chamfered rectangle |x| ≤ hw, 0 ≤ y ≤ h (floor at y 0). Walls from {@code wall},
     * floor from {@code floor}; the inside is left empty.
     */
    static void slice(SitePlan p, int z, int hw, int h, Supplier<BlockState> wall, Supplier<BlockState> floor) {
        for (int x = -hw; x <= hw; x++) {
            for (int y = 0; y <= h; y++) {
                boolean outer = Math.abs(x) == hw && (y == 0 || y == h);
                if (outer) continue;
                boolean inside = Math.abs(x) <= hw - 1 && y >= 1 && y <= h - 1 && !(Math.abs(x) == hw - 1 && (y == 1 || y == h - 1));
                if (inside) continue;
                p.set(x, y, z, y == 0 && Math.abs(x) <= hw - 2 ? floor.get() : wall.get());
            }
        }
    }

    static void section(SitePlan p, int z0, int z1, int hw, int h, Supplier<BlockState> wall, Supplier<BlockState> floor) {
        for (int z = z0; z <= z1; z++) slice(p, z, hw, h, wall, floor);
    }

    /** A wall across the hull at z with a door (2 wide, 3 high) in the middle; {@code jammed}: the door is shut plating. */
    static void bulkhead(SitePlan p, int z, int hw, int h, Supplier<BlockState> wall, boolean jammed) {
        for (int x = -hw + 1; x <= hw - 1; x++) {
            for (int y = 1; y <= h - 1; y++) {
                boolean door = (x == 0 || x == -1) && y <= 3;
                if (door && !jammed) continue;
                if (Math.abs(x) == hw - 1 && (y == 1 || y == h - 1)) continue;
                p.set(x, y, z, door ? s(DeepSpaceBlocks.SCORCHED_HULL) : wall.get());
            }
        }
    }

    /** Ceiling lights every {@code step} blocks along z; some still burn red, the rest are dead. */
    static void lights(SitePlan p, int z0, int z1, int y, int step, double alive) {
        for (int z = z0 + step / 2; z <= z1; z += step) {
            p.set(0, y, z, p.chance(alive) ? s(DeepSpaceBlocks.EMERGENCY_LIGHT) : s(ModBlocks.WALL_LAMP));
        }
    }

    /** Side windows on both walls at height y every {@code step}. */
    static void windows(SitePlan p, int z0, int z1, int hw, int y, int step, Block glass) {
        for (int z = z0; z <= z1; z++) {
            if (Math.floorMod(z - z0, step) >= step / 2) continue;
            for (int side : new int[]{-hw, hw}) p.set(side, y, z, p.chance(0.3) ? s(DeepSpaceBlocks.CRACKED_VIEWPORT) : s(glass));
        }
    }

    /** A cylinder along z (an engine nacelle or a module), radius r around (cx, cy). */
    static void cylinderZ(SitePlan p, int cx, int cy, int z0, int z1, double r, Supplier<BlockState> shell, Supplier<BlockState> core) {
        int ri = (int) Math.ceil(r);
        for (int z = z0; z <= z1; z++) for (int x = -ri; x <= ri; x++) for (int y = -ri; y <= ri; y++) {
            double d = Math.sqrt(x * x + y * y);
            if (d <= r && d > r - 1.0) p.set(cx + x, cy + y, z, shell.get());
            else if (d <= r - 1.0 && core != null && (z == z0 || z == z1)) p.set(cx + x, cy + y, z, core.get());
        }
    }

    /** A dome (upper hemisphere) of radius r centred at (cx, cy, cz). */
    static void dome(SitePlan p, int cx, int cy, int cz, double r, Supplier<BlockState> shell) {
        int ri = (int) Math.ceil(r);
        for (int x = -ri; x <= ri; x++) for (int y = 0; y <= ri; y++) for (int z = -ri; z <= ri; z++) {
            double d = Math.sqrt(x * x + y * y + z * z);
            if (d <= r && d > r - 1.0) p.set(cx + x, cy + y, cz + z, shell.get());
        }
    }

    /** A box room: walls, floor and ceiling from the suppliers, hollow inside. */
    static void room(SitePlan p, int x0, int y0, int z0, int x1, int y1, int z1, Supplier<BlockState> wall, Supplier<BlockState> floor) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) {
            boolean edgeX = x == x0 || x == x1, edgeY = y == y0 || y == y1, edgeZ = z == z0 || z == z1;
            if (!edgeX && !edgeY && !edgeZ) continue;
            p.set(x, y, z, y == y0 && !edgeX && !edgeZ ? floor.get() : wall.get());
        }
    }

    // ================================================================== Brightwater (freighter)

    /** The bulk freighter Brightwater, ~70 blocks bow to nozzles. */
    public static void brightwater(SitePlan p) {
        Supplier<BlockState> hull = darkHull(p), grate = () -> s(DeepSpaceBlocks.RUSTED_GRATING), deck = () -> s(ModBlocks.DECK_PLATING);
        // bridge (tapered bow), z 0..9
        for (int z = 0; z <= 9; z++) slice(p, z, 3 + z / 3, 6 + z / 4, hull, deck);
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 5; y++) p.set(x, y, 0, y >= 3 && y <= 4 ? s(DeepSpaceBlocks.CRACKED_VIEWPORT) : hull.get());
        for (int x = -3; x <= 3; x++) p.set(x, 4, 1, s(DeepSpaceBlocks.CRACKED_VIEWPORT));
        for (int x = -2; x <= 2; x++) p.set(x, 1, 2, facing(DeepSpaceBlocks.DEAD_CONSOLE, Direction.SOUTH));
        p.set(-1, 1, 4, facing(ModBlocks.CHAIR, Direction.NORTH));
        p.set(1, 1, 4, facing(ModBlocks.CHAIR, Direction.NORTH));
        p.set(0, 1, 2, facing(ModBlocks.HELM_CONSOLE, Direction.SOUTH));
        log(p, 4, 1, 6, Direction.WEST, 0);
        locker(p, -4, 1, 7, Direction.EAST, "derelict_bridge");
        p.set(0, 7, 5, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        // antenna mast above the bridge
        for (int y = 9; y <= 14; y++) p.set(0, y, 6, s(ModBlocks.WEATHERED_HULL));
        p.set(0, 15, 6, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        for (int x = -2; x <= 2; x++) p.set(x, 13, 6, s(ModBlocks.WEATHERED_HULL));
        // crew deck, z 10..17
        section(p, 10, 17, 6, 8, hull, deck);
        bulkhead(p, 10, 6, 8, hull, false);
        windows(p, 11, 17, 6, 4, 3, ModBlocks.VESSEL_WINDOW);
        for (int z : new int[]{11, 13}) {
            p.set(-5, 1, z, facing(ModBlocks.BUNK, Direction.EAST));
            p.set(5, 1, z, facing(ModBlocks.BUNK, Direction.WEST));
        }
        p.set(-5, 1, 15, facing(ModBlocks.LOCKER, Direction.EAST));
        locker(p, 5, 1, 15, Direction.WEST, "derelict_crew");
        p.set(0, 1, 14, s(ModBlocks.TABLE));
        p.set(-1, 1, 14, facing(ModBlocks.CHAIR, Direction.EAST));
        p.set(1, 1, 15, facing(ModBlocks.CHAIR, Direction.WEST));
        log(p, -5, 1, 17, Direction.EAST, 1);
        lights(p, 10, 17, 7, 4, 0.6);
        // cargo holds, z 18..47 (two holds), wider and taller
        section(p, 18, 47, 8, 12, hull, grate);
        bulkhead(p, 18, 8, 12, hull, false);
        bulkhead(p, 33, 8, 12, hull, false);
        for (int z = 18; z <= 47; z++) for (int side : new int[]{-8, 8}) p.set(side, 3, z, s(DeepSpaceBlocks.LIVERY_HULL));
        // the hull steps down to the bridge and engine sections: close the shoulders
        for (int x = -7; x <= 7; x++) for (int y = 1; y <= 11; y++) {
            if (Math.abs(x) > 5 || y > 7) {
                if (!p.has(x, y, 18)) p.set(x, y, 18, hull.get());
                if (!p.has(x, y, 47)) p.set(x, y, 47, hull.get());
            }
        }
        // catwalk along the starboard wall at mid-height, lights
        for (int z = 19; z <= 46; z++) for (int x = 5; x <= 7; x++) p.set(x, 6, z, grate.get());
        lights(p, 18, 47, 11, 5, 0.45);
        // containers: two rows of 3x3x5 boxes (concrete in the line's colours), a barrel hatch at the aisle end
        Block[] paint = {Blocks.ORANGE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.WHITE_CONCRETE};
        int k = 0;
        for (int z0 : new int[]{20, 26, 35, 41}) {
            for (int x0 : new int[]{-7, -3}) {
                Block c = paint[k++ % paint.length];
                boolean burst = p.chance(0.25);
                for (int x = x0; x <= x0 + 2; x++) for (int y = 1; y <= 3; y++) for (int z = z0; z <= z0 + 4; z++) {
                    if (burst && p.chance(0.45)) continue;
                    p.set(x, y, z, s(c));
                }
                if (!burst) p.container(x0 + 1, 2, z0, s(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.NORTH), loot("derelict_cargo"));
                else for (int i = 0; i < 4; i++) p.set(x0 + p.random.nextInt(3), 1, z0 - 1 - p.random.nextInt(2), s(ModBlocks.SALVAGE_DEBRIS));
                // a second tier on some
                if (p.chance(0.4)) for (int x = x0; x <= x0 + 2; x++) for (int y = 4; y <= 6; y++) for (int z = z0; z <= z0 + 4; z++) p.set(x, y, z, s(c));
            }
        }
        log(p, 6, 7, 30, Direction.WEST, 2);
        // the torn starboard side of the second hold: debris drifting out
        p.tear(8, 6, 40, 5.2, 1, 0, debris(p));
        for (int i = 0; i < 3; i++) {
            // a container that drifted out through the tear
            int bx = 14 + i * 5, by = 2 + i * 4, bz = 36 + i * 3;
            for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) for (int z = 0; z < 4; z++) p.set(bx + x, by + y, bz + z, s(paint[i]));
            if (i == 1) p.container(bx + 1, by + 1, bz - 1, s(Blocks.BARREL).setValue(BarrelBlock.FACING, Direction.NORTH), loot("derelict_cargo"));
        }
        // engineering, z 48..59
        section(p, 48, 59, 6, 9, hull, deck);
        bulkhead(p, 48, 6, 9, hull, false);
        bulkhead(p, 59, 6, 9, hull, true);
        for (int x = -1; x <= 1; x++) for (int y = 1; y <= 7; y++) for (int z = 52; z <= 54; z++) {
            p.set(x, y, z, x == 0 && z == 53 && y > 2 && y < 6 ? s(Blocks.SHROOMLIGHT) : s(DeepSpaceBlocks.BROKEN_MACHINERY));
        }
        for (int z = 49; z <= 58; z++) {
            p.set(-3, 8, z, s(DeepSpaceBlocks.BROKEN_MACHINERY));
            p.set(3, 8, z, s(DeepSpaceBlocks.BROKEN_MACHINERY));
        }
        p.set(-4, 1, 50, facing(ModBlocks.ENGINEERING_CONSOLE, Direction.EAST));
        p.set(-4, 1, 51, facing(DeepSpaceBlocks.DEAD_CONSOLE, Direction.EAST));
        locker(p, 5, 1, 57, Direction.WEST, "derelict_engineering");
        for (int i = 0; i < 5; i++) p.set(-4 + p.random.nextInt(9), 1, 49 + p.random.nextInt(9), s(ModBlocks.SALVAGE_DEBRIS));
        p.set(0, 1, 50, s(Blocks.AIR));
        p.set(-1, 8, 56, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        // twin engines
        for (int cx : new int[]{-3, 3}) {
            cylinderZ(p, cx, 4, 60, 68, 2.8, () -> s(DeepSpaceBlocks.SCORCHED_HULL), () -> s(DeepSpaceBlocks.BROKEN_MACHINERY));
            cylinderZ(p, cx, 4, 69, 70, 3.8, () -> s(DeepSpaceBlocks.SCORCHED_HULL), null);
        }
        // radiator fins over the holds
        for (int z = 21; z <= 45; z += 4) for (int x = -6; x <= 6; x++) p.set(x, 13, z, s(ModBlocks.WEATHERED_HULL));
        // a few missing plates
        for (int i = 0; i < 18; i++) {
            int z = 19 + p.random.nextInt(28), y = 1 + p.random.nextInt(11);
            p.remove(p.random.nextBoolean() ? -8 : 8, y, z);
        }
    }

    // ================================================================== Lantern (survey ship)

    /** The survey ship Lantern: forward section z 0..25, the broken-off stern section drifting behind. */
    public static void lantern(SitePlan p) {
        Supplier<BlockState> hull = paleHull(p), deck = () -> s(ModBlocks.VESSEL_FLOOR);
        for (int z = 0; z <= 6; z++) slice(p, z, 3 + z / 3, 5 + z / 3, hull, deck);
        for (int x = -2; x <= 2; x++) for (int y = 2; y <= 4; y++) p.set(x, y, 0, s(DeepSpaceBlocks.CRACKED_VIEWPORT));
        for (int x = -1; x <= 1; x++) p.set(x, 1, 2, facing(DeepSpaceBlocks.DEAD_CONSOLE, Direction.SOUTH));
        p.set(0, 1, 4, facing(ModBlocks.CHAIR, Direction.NORTH));
        p.set(0, 6, 3, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        // the sensor dome, z 7..15
        section(p, 7, 25, 5, 7, hull, deck);
        bulkhead(p, 7, 5, 7, hull, false);
        for (int x = -3; x <= 3; x++) for (int z = 8; z <= 14; z++) p.remove(x, 7, z);
        dome(p, 0, 7, 11, 4.6, () -> p.chance(0.3) ? s(DeepSpaceBlocks.CRACKED_VIEWPORT) : s(ModBlocks.HABITAT_DOME_GLASS));
        for (int y = 1; y <= 3; y++) p.set(0, y, 11, s(ModBlocks.WEATHERED_HULL));
        p.set(0, 4, 11, facing(ModBlocks.TELESCOPE, Direction.NORTH));
        p.set(-3, 1, 9, facing(ModBlocks.LAB_BENCH, Direction.EAST));
        p.set(3, 1, 13, facing(ModBlocks.LAB_BENCH, Direction.WEST));
        log(p, -3, 1, 13, Direction.EAST, 3);
        // labs, z 16..25
        bulkhead(p, 16, 5, 7, hull, false);
        windows(p, 17, 25, 5, 3, 4, ModBlocks.VESSEL_WINDOW);
        for (int z = 17; z <= 24; z += 2) {
            p.set(-4, 1, z, facing(ModBlocks.LAB_BENCH, Direction.EAST));
            p.set(4, 1, z, facing(z == 19 ? ModBlocks.EQUIPMENT_RACK : ModBlocks.LAB_BENCH, Direction.WEST));
        }
        locker(p, -4, 1, 18, Direction.EAST, "derelict_science");
        p.set(4, 1, 24, facing(ModBlocks.RESEARCH_STATION, Direction.WEST));
        log(p, -4, 2, 20, Direction.EAST, 4);
        lights(p, 16, 25, 6, 4, 0.5);
        // the break: the forward section's stern end torn away
        p.tear(0, 4, 25, 4.5, 0, 1, debris(p));
        // ---- stern section, drifting 7 blocks behind and 4 lower, a little to port
        int ox = 3, oy = -4, oz = 8;
        p.shift(ox, oy, oz);
        SitePlan aft = p;
        section(aft, 26, 38, 5, 7, hull, deck);
        aft.tear(0, 4, 26, 4.0, 0, -1, debris(p));
        // probe bay: the port wall open, a probe still on its cradle
        for (int z = 29; z <= 35; z++) for (int y = 1; y <= 5; y++) aft.remove(-5, y, z);
        for (int z = 30; z <= 34; z++) aft.set(-2, 1, z, s(DeepSpaceBlocks.RUSTED_GRATING));
        aft.set(-2, 2, 32, s(ModBlocks.WEATHERED_HULL));
        aft.set(-2, 3, 32, s(ModBlocks.SURVEY_BEACON));
        aft.set(-3, 2, 32, s(Blocks.LIGHT_BLUE_STAINED_GLASS));
        aft.set(-1, 2, 32, s(Blocks.LIGHT_BLUE_STAINED_GLASS));
        log(aft, 3, 1, 34, Direction.WEST, 5);
        locker(aft, 4, 1, 28, Direction.WEST, "derelict_engineering");
        bulkhead(aft, 38, 5, 7, hull, true);
        cylinderZ(aft, 0, 3, 39, 44, 3.2, () -> s(DeepSpaceBlocks.SCORCHED_HULL), () -> s(DeepSpaceBlocks.BROKEN_MACHINERY));
        cylinderZ(aft, 0, 3, 45, 46, 4.0, () -> s(DeepSpaceBlocks.SCORCHED_HULL), null);
        aft.set(0, 6, 31, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        p.shift(0, 0, 0);
        // a teal survey stripe on the forward hull
        for (int z = 7; z <= 24; z++) for (int side : new int[]{-5, 5}) if (p.has(side, 2, z)) p.set(side, 2, z, s(Blocks.CYAN_TERRACOTTA));
        // a solar wing on each side of the dome, one snapped
        for (int x = 6; x <= 13; x++) for (int z = 9; z <= 13; z++) p.set(x, 5, z, x % 4 == 1 ? s(ModBlocks.WEATHERED_HULL) : s(Blocks.BLUE_STAINED_GLASS));
        for (int x = -11; x <= -6; x++) for (int z = 9; z <= 13; z++) if (x > -9 || z < 11) p.set(x, 5 - (x < -8 ? 1 : 0), z, x % 4 == -1 ? s(ModBlocks.WEATHERED_HULL) : s(Blocks.BLUE_STAINED_GLASS));
    }

    // ================================================================== Amaranth (seed ark)

    public static void amaranth(SitePlan p) {
        Supplier<BlockState> hull = paleHull(p), deck = () -> s(ModBlocks.VESSEL_FLOOR);
        // bridge
        for (int z = 0; z <= 6; z++) slice(p, z, 2 + z / 2, 5 + z / 4, hull, deck);
        for (int x = -1; x <= 1; x++) for (int y = 2; y <= 3; y++) p.set(x, y, 0, s(DeepSpaceBlocks.CRACKED_VIEWPORT));
        for (int x = -2; x <= 2; x++) p.set(x, 1, 2, facing(DeepSpaceBlocks.DEAD_CONSOLE, Direction.SOUTH));
        log(p, 3, 1, 5, Direction.WEST, 6);
        p.set(0, 6, 4, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        // the spine, z 7..90
        section(p, 7, 90, 4, 6, hull, deck);
        bulkhead(p, 7, 4, 6, hull, false);
        lights(p, 7, 90, 5, 6, 0.55);
        // sleeper bay: empty cryo pods both sides
        for (int z = 9; z <= 15; z++) {
            p.set(-3, 1, z, facing(DeepSpaceBlocks.CRYO_POD, Direction.EAST));
            p.set(3, 1, z, facing(DeepSpaceBlocks.CRYO_POD, Direction.WEST));
            p.set(-3, 2, z, facing(DeepSpaceBlocks.CRYO_POD, Direction.EAST));
            p.set(3, 2, z, facing(DeepSpaceBlocks.CRYO_POD, Direction.WEST));
        }
        log(p, -3, 3, 12, Direction.EAST, 7);
        // three garden drums around the spine
        int[] drums = {18, 40, 62};
        for (int i = 0; i < drums.length; i++) garden(p, drums[i], i);
        // the seed vault, z 78..86: armoured room
        bulkhead(p, 78, 4, 6, hull, false);
        bulkhead(p, 87, 4, 6, hull, false);
        for (int z = 79; z <= 86; z++) for (int side : new int[]{-4, 4}) for (int y = 1; y <= 5; y++) p.set(side, y, z, s(ModBlocks.HABITAT_HAZARD_FRAME));
        locker(p, 0, 1, 85, Direction.NORTH, "ark_seed_vault");
        locker(p, -3, 1, 82, Direction.EAST, "ark_stores");
        locker(p, 3, 1, 82, Direction.WEST, "ark_stores");
        log(p, 2, 1, 85, Direction.NORTH, 9);
        p.set(0, 5, 82, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        // engines
        cylinderZ(p, 0, 3, 91, 96, 4.2, () -> s(DeepSpaceBlocks.SCORCHED_HULL), () -> s(DeepSpaceBlocks.BROKEN_MACHINERY));
        cylinderZ(p, 0, 3, 97, 98, 5.2, () -> s(DeepSpaceBlocks.SCORCHED_HULL), null);
    }

    /** A garden drum: a cylinder (radius 9) around the spine, glass above, planters on a floor at spine level. */
    private static void garden(SitePlan p, int z0, int index) {
        int z1 = z0 + 14, cy = 4;
        Supplier<BlockState> hull = paleHull(p);
        for (int z = z0; z <= z1; z++) for (int x = -10; x <= 10; x++) for (int y = cy - 10; y <= cy + 10; y++) {
            double d = Math.sqrt(x * x + (y - cy) * (y - cy));
            boolean end = z == z0 || z == z1;
            if (d <= 9.3 && d > 8.3 || end && d <= 8.3 && (y < 0 || d > 6.5)) {
                if (y > cy && !end && Math.floorMod(z - z0, 4) != 0) p.set(x, y, z, p.chance(0.25) ? s(DeepSpaceBlocks.CRACKED_VIEWPORT) : s(ModBlocks.HABITAT_GLASS));
                else p.set(x, y, z, hull.get());
            } else if (d <= 8.3 && y == 0) {
                p.set(x, y, z, s(ModBlocks.VESSEL_FLOOR));
            } else if (d <= 8.3 && y < 0 && y > -6 && p.chance(0.08)) {
                p.set(x, y, z, s(DeepSpaceBlocks.BROKEN_MACHINERY));
            } else if (d <= 8.3 && y > 0 && Math.abs(x) >= 5) {
                p.remove(x, y, z);          // the drum's open garden space beside the spine
            }
        }
        // open the spine into the garden: doorways both sides
        for (int z = z0 + 2; z <= z1 - 2; z += 4) for (int y = 1; y <= 3; y++) for (int side : new int[]{-4, 4}) p.remove(side, y, z);
        // planters: soil beds with dead growth (index 2: the one that still lives)
        boolean alive = index == 2;
        for (int z = z0 + 2; z <= z1 - 2; z++) for (int x : new int[]{-8, -7, -6, 6, 7, 8}) {
            if (Math.sqrt(x * x + 16) > 8.3) continue;
            if (Math.floorMod(z - z0, 5) == 0) continue;
            p.set(x, 0, z, s(alive ? Blocks.MOSS_BLOCK : Blocks.COARSE_DIRT));
            if (alive) p.set(x, 1, z, p.chance(0.3) ? s(Blocks.FLOWERING_AZALEA) : p.chance(0.5) ? s(Blocks.MOSS_CARPET) : s(Blocks.FERN));
            else if (p.chance(0.6)) p.set(x, 1, z, s(Blocks.DEAD_BUSH));
        }
        if (alive) {
            // the last tree: a small azalea tree in the drum, under the glass
            for (int y = 1; y <= 4; y++) p.set(7, y, z0 + 7, s(Blocks.OAK_LOG));
            for (int x = 5; x <= 8; x++) for (int y = 4; y <= 6; y++) for (int z = z0 + 5; z <= z0 + 9; z++) {
                if (Math.abs(x - 7) + Math.abs(y - 5) + Math.abs(z - z0 - 7) <= 3 && !p.has(x, y, z)) {
                    p.set(x, y, z, s(Blocks.FLOWERING_AZALEA_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                }
            }
            log(p, -3, 1, z0 + 7, Direction.EAST, 8);
        }
        if (index == 1) p.tear(7, 9, z0 + 7, 5.0, 1, 0, debris(p));     // the shattered drum
        for (int y = 1; y <= 2; y++) p.set(-8 + (index == 0 ? 0 : 16), y, z0 + 7, s(Blocks.AIR));
        p.set(0, cy + 8, z0 + 7, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
    }

    // ================================================================== Threshold Station

    public static void threshold(SitePlan p) {
        Supplier<BlockState> panel = paleHull(p), floor = () -> s(DeepSpaceBlocks.WEATHERED_FLOOR);
        // hub: an octagonal room, radius 8, height 8
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (int y = 0; y <= 8; y++) {
            int r = Math.max(Math.abs(x), Math.abs(z));
            boolean oct = Math.abs(x) + Math.abs(z) <= 12 && r <= 8;
            if (!oct) continue;
            boolean edge = r == 8 || Math.abs(x) + Math.abs(z) == 12 || y == 0 || y == 8;
            if (edge) p.set(x, y, z, y == 0 ? floor.get() : y == 8 ? s(ModBlocks.HABITAT_ROOF) : y == 4 && r == 8 && Math.abs(x + z) % 3 == 0 ? s(ModBlocks.HABITAT_WINDOW) : panel.get());
        }
        // command ring: consoles facing the centre, a table, logs
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int i = -2; i <= 2; i++) {
                int x = d.getStepX() * 6 + (d.getStepZ() != 0 ? i : 0), z = d.getStepZ() * 6 + (d.getStepX() != 0 ? i : 0);
                if (i == 0) continue;     // the walkway to each arm
                p.set(x, 1, z, facing(i % 2 == 0 ? ModBlocks.STATUS_DISPLAY : DeepSpaceBlocks.DEAD_CONSOLE, d.getOpposite()));
            }
        }
        p.set(0, 1, 0, s(ModBlocks.TABLE));
        p.set(0, 7, 0, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        p.set(4, 7, 4, s(ModBlocks.HABITAT_CEILING_LIGHT));
        p.set(-4, 7, -4, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        log(p, 2, 1, -2, Direction.SOUTH, 10);
        log(p, -2, 1, 2, Direction.NORTH, 11);
        // the comms mast with the signal source in its cage
        for (int y = 9; y <= 22; y++) p.set(0, y, 0, s(ModBlocks.WEATHERED_HULL));
        for (int y = 16; y <= 20; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && z == 0) continue;
            if (y == 16 || y == 20) p.set(x, y, z, s(ModBlocks.WEATHERED_HULL));
            else p.set(x, y, z, s(Blocks.IRON_BARS));
        }
        p.set(0, 18, 0, s(DeepSpaceBlocks.SIGNAL_SOURCE));
        p.set(0, 17, 0, s(Blocks.AIR));
        p.set(0, 19, 0, s(Blocks.AIR));
        for (int a = 0; a < 24; a++) {
            double ang = a * Math.PI / 12;
            p.set((int) Math.round(Math.cos(ang) * 4), 23, (int) Math.round(Math.sin(ang) * 4), s(ModBlocks.WEATHERED_HULL));
        }
        p.set(0, 23, 0, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        // four arms (corridor 5 wide 5 tall) to the modules
        for (Direction d : Direction.Plane.HORIZONTAL) arm(p, d, panel, floor);
        // north: observatory (glass dome), the archive
        int[] n = moduleAt(Direction.NORTH);
        module(p, n, panel, floor, 9);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) p.remove(n[0] + x, 9, n[1] + z);
        dome(p, n[0], 9, n[1], 5.6, () -> p.chance(0.25) ? s(DeepSpaceBlocks.CRACKED_VIEWPORT) : s(ModBlocks.HABITAT_DOME_GLASS));
        for (int y = 1; y <= 3; y++) p.set(n[0], y, n[1], s(ModBlocks.WEATHERED_HULL));
        p.set(n[0], 4, n[1], facing(ModBlocks.TELESCOPE, Direction.NORTH));
        p.set(n[0] - 4, 1, n[1] - 3, facing(ModBlocks.LAB_BENCH, Direction.EAST));
        p.set(n[0] + 4, 1, n[1] - 3, facing(ModBlocks.LAB_BENCH, Direction.WEST));
        locker(p, n[0] + 4, 1, n[1] + 2, Direction.WEST, "station_archive");
        log(p, n[0] - 4, 1, n[1] + 2, Direction.EAST, 12);
        // east: the reactor with its cracked core (harmless since radiation was removed; layout unchanged)
        int[] e = moduleAt(Direction.EAST);
        module(p, e, panel, floor, 9);
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y : new int[]{1, 8}) {
            if (Math.max(Math.abs(x), Math.abs(z)) == 6 && (x + z) % 2 == 0) p.set(e[0] + x, y, e[1] + z, s(ModBlocks.HABITAT_HAZARD_FRAME));
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = 1; y <= 7; y++) {
            boolean core = x == 0 && z == 0 && y == 4;
            if (core) p.set(e[0], 4, e[1], s(DeepSpaceBlocks.LEAKING_REACTOR_CORE));
            else if (x != 0 || z != 0 || y == 1 || y == 7) p.set(e[0] + x, y, e[1] + z, p.chance(0.2) ? s(Blocks.AIR) : s(DeepSpaceBlocks.BROKEN_MACHINERY));
        }
        p.remove(e[0] + 1, 4, e[1]);
        p.remove(e[0], 4, e[1] + 1);
        locker(p, e[0] + 4, 1, e[1] + 4, Direction.WEST, "station_reactor");
        log(p, e[0] - 13, 1, e[1] + 2, Direction.NORTH, 13);
        // west: the power room with arcing conduits
        int[] w = moduleAt(Direction.WEST);
        module(p, w, panel, floor, 8);
        for (int z = -5; z <= 5; z += 2) p.set(w[0] - 6 + 1, 1, w[1] + z, facing(ModBlocks.BATTERY_BANK, Direction.EAST));
        p.set(w[0] - 3, 1, w[1] - 5, s(DeepSpaceBlocks.ARC_CONDUIT));
        p.set(w[0] + 2, 7, w[1], s(DeepSpaceBlocks.ARC_CONDUIT));
        p.set(w[0] - 3, 1, w[1] + 5, s(DeepSpaceBlocks.ARC_CONDUIT));
        for (int x = -4; x <= 4; x++) p.set(w[0] + x, 7, w[1] - 3, s(DeepSpaceBlocks.BROKEN_MACHINERY));
        locker(p, w[0] + 4, 1, w[1] + 4, Direction.NORTH, "station_engineering");
        log(p, w[0] + 4, 1, w[1] - 4, Direction.SOUTH, 14);
        // south: habitation with the hull breach in its far wall
        int[] h = moduleAt(Direction.SOUTH);
        module(p, h, panel, floor, 8);
        for (int x = -5; x <= 5; x += 2) {
            p.set(h[0] + x, 1, h[1] - 5, facing(ModBlocks.BUNK, Direction.SOUTH));
            p.set(h[0] + x, 1, h[1] + 5, facing(ModBlocks.BUNK, Direction.NORTH));
        }
        p.set(h[0], 1, h[1], s(ModBlocks.TABLE));
        p.set(h[0] - 1, 1, h[1], facing(ModBlocks.CHAIR, Direction.EAST));
        p.set(h[0] + 1, 1, h[1], facing(ModBlocks.CHAIR, Direction.WEST));
        locker(p, h[0] - 5, 1, h[1] + 2, Direction.EAST, "station_stores");
        locker(p, h[0] + 5, 1, h[1] - 2, Direction.WEST, "station_stores");
        p.set(h[0], 3, h[1] + 6, s(DeepSpaceBlocks.HULL_BREACH));
        log(p, h[0] - 5, 1, h[1] - 2, Direction.EAST, 15);
        // two solar wings on trusses over the east and west modules, out beyond them; the east one snapped
        for (int side : new int[]{-1, 1}) {
            for (int i = 1; i <= 54; i++) {
                int x = side * i;
                if (side > 0 && i > 44) continue;     // snapped
                p.set(x, 11, 0, s(ModBlocks.WEATHERED_HULL));
                if (i >= 32) for (int z = -6; z <= 6; z++) if (z != 0) p.set(x, 11, z, (i % 5 == 0) ? s(ModBlocks.WEATHERED_HULL) : s(Blocks.BLUE_STAINED_GLASS));
            }
        }
        for (int i = 0; i < 10; i++) p.set(47 + i * 2, 12 + i, -3 + p.random.nextInt(7), s(Blocks.BLUE_STAINED_GLASS));
        // the north corridor broke: a gap to cross on a spacewalk
        p.tear(0, 2, -16, 2.6, 1, 0, debris(p));
        // docking ring below the hub
        for (int a = 0; a < 32; a++) {
            double ang = a * Math.PI / 16;
            p.set((int) Math.round(Math.cos(ang) * 5), -3, (int) Math.round(Math.sin(ang) * 5), s(ModBlocks.WEATHERED_HULL));
        }
        for (int y = -2; y <= -1; y++) p.set(0, y, 0, s(ModBlocks.WEATHERED_HULL));
    }

    /** The centre of an arm's module (x, z), 24 blocks from the hub centre. */
    private static int[] moduleAt(Direction d) {
        return new int[]{d.getStepX() * 24, d.getStepZ() * 24};
    }

    private static void arm(SitePlan p, Direction d, Supplier<BlockState> panel, Supplier<BlockState> floor) {
        for (int i = 8; i <= 18; i++) for (int a = -2; a <= 2; a++) for (int y = 0; y <= 5; y++) {
            int x = d.getStepX() * i + (d.getStepZ() != 0 ? a : 0), z = d.getStepZ() * i + (d.getStepX() != 0 ? a : 0);
            boolean wall = Math.abs(a) == 2 || y == 0 || y == 5;
            if (wall) p.set(x, y, z, y == 0 ? floor.get() : y == 3 && Math.abs(a) == 2 && i % 4 == 0 ? s(ModBlocks.HABITAT_WINDOW) : panel.get());
            else p.remove(x, y, z);
        }
        int lx = d.getStepX() * 13, lz = d.getStepZ() * 13;
        p.set(lx, 4, lz, p.chance(0.5) ? s(DeepSpaceBlocks.EMERGENCY_LIGHT) : s(ModBlocks.HABITAT_CEILING_LIGHT));
    }

    /** A module: a 13x13 room of height {@code h} with doorways on all four sides (the arm side open). */
    private static void module(SitePlan p, int[] c, Supplier<BlockState> panel, Supplier<BlockState> floor, int h) {
        room(p, c[0] - 6, 0, c[1] - 6, c[0] + 6, h, c[1] + 6, panel, floor);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int ex = c[0] + d.getStepX() * 6, ez = c[1] + d.getStepZ() * 6;
            // the doorway toward the hub
            if (Math.abs(ex) < Math.abs(c[0]) || Math.abs(ez) < Math.abs(c[1])) {
                for (int a = -1; a <= 1; a++) for (int y = 1; y <= 4; y++) p.remove(ex + (d.getStepZ() != 0 ? a : 0), y, ez + (d.getStepX() != 0 ? a : 0));
            }
        }
        p.set(c[0], h - 1, c[1] + 3, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        p.set(c[0] + 3, h - 1, c[1] - 3, s(ModBlocks.WALL_LAMP));
    }

    // ================================================================== Erebus Watch

    /** The observation post: crew module along z (0 at the dome, facing the hole), platform in front with the array. */
    public static void erebusWatch(SitePlan p) {
        Supplier<BlockState> panel = paleHull(p), floor = () -> s(DeepSpaceBlocks.WEATHERED_FLOOR);
        cylinderZ(p, 0, 4, 0, 22, 5.3, panel, null);
        for (int z = 0; z <= 22; z++) for (int x = -4; x <= 4; x++) if (p.get(x, 0, z).isAir() || p.has(x, 0, z)) p.set(x, 0, z, floor.get());
        for (int x = -5; x <= 5; x++) for (int y = -1; y <= 9; y++) {
            if (Math.sqrt(x * x + (y - 4) * (y - 4)) <= 5.3) p.set(x, y, 22, panel.get());
        }
        // the observation dome at the front (z < 0): a glass half-sphere
        for (int x = -6; x <= 6; x++) for (int y = -2; y <= 10; y++) for (int z = -6; z <= 0; z++) {
            double d = Math.sqrt(x * x + (y - 4) * (y - 4) + z * z);
            if (d <= 5.3 && d > 4.3) p.set(x, y, z, s(ModBlocks.HABITAT_DOME_GLASS));
            else if (d <= 4.3 && y == 0) p.set(x, y, z, floor.get());
            else if (d <= 4.3) p.remove(x, y, z);
        }
        p.set(-2, 1, -2, facing(ModBlocks.CHAIR, Direction.NORTH));
        p.set(2, 1, -2, facing(ModBlocks.CHAIR, Direction.NORTH));
        p.set(0, 1, -1, facing(ModBlocks.TELESCOPE, Direction.NORTH));
        log(p, -3, 1, 1, Direction.EAST, 16);
        // crew module: bunks, galley, lockers, consoles
        for (int z = 6; z <= 10; z += 2) {
            p.set(-3, 1, z, facing(ModBlocks.BUNK, Direction.EAST));
            p.set(3, 1, z, facing(DeepSpaceBlocks.DEAD_CONSOLE, Direction.WEST));
        }
        p.set(0, 1, 14, s(ModBlocks.TABLE));
        p.set(-1, 1, 14, facing(ModBlocks.CHAIR, Direction.EAST));
        locker(p, -3, 1, 17, Direction.EAST, "erebus_watch");
        locker(p, 3, 1, 17, Direction.WEST, "erebus_watch");
        log(p, 3, 1, 13, Direction.WEST, 17);
        log(p, 0, 1, 20, Direction.NORTH, 18);
        for (int z = 4; z <= 20; z += 5) p.set(0, 8, z, s(ModBlocks.HABITAT_CEILING_LIGHT));
        // the instrument platform in front of the dome, reached by a short walkway
        for (int x = -6; x <= 6; x++) for (int z = -17; z <= -8; z++) p.set(x, -1, z, s(DeepSpaceBlocks.RUSTED_GRATING));
        for (int z = -8; z <= -5; z++) for (int x = -1; x <= 1; x++) p.set(x, -1, z, s(DeepSpaceBlocks.RUSTED_GRATING));
        p.set(0, 0, -13, facing(DeepSpaceBlocks.HORIZON_ARRAY, Direction.NORTH));
        p.set(-1, 0, -13, s(ModBlocks.POWER_CABLE));
        p.set(-2, 0, -13, s(ModBlocks.BATTERY));
        p.set(2, 0, -11, facing(DeepSpaceBlocks.DEAD_CONSOLE, Direction.NORTH));
        for (int x = -6; x <= 6; x++) for (int z : new int[]{-17, -8}) if (Math.abs(x) > 1 || z == -17) p.set(x, 0, z, s(Blocks.IRON_BARS));
        for (int z = -16; z <= -9; z++) for (int x : new int[]{-6, 6}) p.set(x, 0, z, s(Blocks.IRON_BARS));
        for (int x : new int[]{-6, 6}) for (int z : new int[]{-17, -8}) p.set(x, 1, z, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        // radiators and an antenna on the crew module
        for (int z = 6; z <= 18; z += 3) for (int x = 6; x <= 11; x++) p.set(x, 4, z, s(ModBlocks.WEATHERED_HULL));
        for (int z = 6; z <= 18; z += 3) for (int x = -11; x <= -6; x++) p.set(x, 4, z, s(ModBlocks.WEATHERED_HULL));
        for (int y = 10; y <= 15; y++) p.set(0, y, 12, s(ModBlocks.WEATHERED_HULL));
        p.set(0, 16, 12, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
    }

    // ================================================================== Cinder Rig (nebula)

    public static void cinderRig(SitePlan p) {
        Supplier<BlockState> frame = () -> s(ModBlocks.WEATHERED_HULL), grate = () -> s(DeepSpaceBlocks.RUSTED_GRATING);
        // the deck, 17x17, with a railing of bars
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
            boolean edge = Math.abs(x) == 8 || Math.abs(z) == 8;
            p.set(x, 0, z, edge ? frame.get() : grate.get());
            if (edge && (x + z) % 2 == 0) p.set(x, 1, z, s(Blocks.IRON_BARS));
        }
        // truss legs down to the tank deck
        for (int x : new int[]{-7, 7}) for (int z : new int[]{-7, 7}) for (int y = -9; y <= -1; y++) p.set(x, y, z, frame.get());
        for (int x = -7; x <= 7; x++) for (int z : new int[]{-7, 7}) p.set(x, -9, z, frame.get());
        for (int z = -7; z <= 7; z++) for (int x : new int[]{-7, 7}) p.set(x, -9, z, frame.get());
        // three spherical gas tanks under the deck
        for (int[] t : new int[][]{{-3, -4}, {3, -4}, {0, 3}}) {
            for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
                double d = Math.sqrt(x * x + y * y + z * z);
                if (d <= 3.2 && d > 2.2) p.set(t[0] + x, -5 + y, t[1] + z, (y == 0) ? s(DeepSpaceBlocks.LIVERY_HULL) : s(DeepSpaceBlocks.DERELICT_HULL));
            }
        }
        // the intake mast and funnel at a corner, the old collector at its foot
        for (int y = 1; y <= 12; y++) p.set(5, y, -5, frame.get());
        for (int y = 9; y <= 13; y++) {
            double r = 1 + (y - 9) * 0.9;
            for (int a = 0; a < 24; a++) {
                double ang = a * Math.PI / 12;
                p.set(5 + (int) Math.round(Math.cos(ang) * r), y, -5 + (int) Math.round(Math.sin(ang) * r), s(DeepSpaceBlocks.SCORCHED_HULL));
            }
        }
        // the collector stands clear of the funnel: it needs open space above it
        p.set(5, 1, 2, facing(DeepSpaceBlocks.NEBULA_GAS_COLLECTOR, Direction.SOUTH));
        p.set(4, 1, 2, s(ModBlocks.POWER_CABLE));
        p.set(3, 1, 2, facing(DeepSpaceBlocks.DEAD_CONSOLE, Direction.SOUTH));
        for (int z = -3; z <= 1; z++) p.set(5, 1, z, s(DeepSpaceBlocks.BROKEN_MACHINERY));     // the feed line from the intake
        // the crew hut with the stores and the rig's log
        room(p, -7, 0, 1, -1, 5, 7, () -> s(DeepSpaceBlocks.WEATHERED_PANEL), () -> s(DeepSpaceBlocks.WEATHERED_FLOOR));
        for (int y = 1; y <= 3; y++) p.remove(-4, y, 1);
        p.remove(-3, 1, 1);
        p.set(-1, 3, 4, s(ModBlocks.HABITAT_WINDOW));
        locker(p, -6, 1, 6, Direction.EAST, "nebula_rig");
        p.set(-2, 1, 6, facing(ModBlocks.BUNK, Direction.WEST));
        log(p, -6, 1, 3, Direction.EAST, 19);
        p.set(-4, 4, 4, s(DeepSpaceBlocks.EMERGENCY_LIGHT));
        // ember rock grappled to the deck edge (what the rig was anchored to)
        for (int x = -5; x <= 5; x++) for (int y = -5; y <= 4; y++) for (int z = -5; z <= 5; z++) {
            double d = Math.sqrt(x * x + y * y * 1.4 + z * z);
            if (d <= 4.6 + (p.random.nextDouble() - 0.5)) p.set(14 + x, -4 + y, 10 + z, p.chance(0.15) ? s(ModBlocks.ASTEROID_ROCK) : s(DeepSpaceBlocks.EMBER_ROCK));
        }
        for (int i = 9; i <= 11; i++) p.set(i, 0, 8, s(Blocks.CHAIN.defaultBlockState().getBlock()));
        log(p, 6, 1, 6, Direction.WEST, 20);
    }

    // ================================================================== anomaly settings

    /** The gravity eddy: the core and a slow ring of captured debris around it. */
    public static void eddy(SitePlan p) {
        p.set(0, 0, 0, s(DeepSpaceBlocks.GRAVITY_EDDY));
        for (int a = 0; a < 40; a++) {
            double ang = a * Math.PI * 2 / 40 + p.random.nextDouble() * 0.1;
            double r = 7 + p.random.nextDouble() * 3;
            int x = (int) Math.round(Math.cos(ang) * r), z = (int) Math.round(Math.sin(ang) * r), y = (int) Math.round(Math.sin(ang * 2) * 1.5);
            if (p.chance(0.7)) p.set(x, y, z, debris(p).get());
        }
    }

    /** The plasma lattice: the core and six filament arms (light rods) along the axes, with diagonal sparks. */
    public static void lattice(SitePlan p) {
        p.set(0, 0, 0, s(DeepSpaceBlocks.PLASMA_LATTICE));
        for (Direction d : Direction.values()) {
            for (int i = 1; i <= 4; i++) {
                p.set(d.getStepX() * i, d.getStepY() * i, d.getStepZ() * i, s(Blocks.END_ROD).setValue(EndRodBlock.FACING, d));
            }
        }
        for (int[] c : new int[][]{{2, 2, 0}, {-2, 2, 0}, {0, 2, 2}, {0, -2, -2}, {2, -2, 0}, {-2, -2, 0}, {0, 2, -2}, {0, -2, 2}}) {
            p.set(c[0], c[1], c[2], s(Blocks.END_ROD).setValue(EndRodBlock.FACING, Direction.UP));
        }
    }

    /** The strange object: a lightless ovoid shell of tinted glass around its core. */
    public static void strangeObject(SitePlan p) {
        for (int x = -2; x <= 2; x++) for (int y = -3; y <= 3; y++) for (int z = -2; z <= 2; z++) {
            double d = Math.sqrt(x * x + y * y * 0.45 + z * z);
            if (d <= 2.2 && d > 1.2) p.set(x, y, z, s(Blocks.TINTED_GLASS));
        }
        p.set(0, 0, 0, s(DeepSpaceBlocks.STRANGE_OBJECT));
        p.set(0, 1, 0, s(Blocks.AIR));
        p.set(0, -1, 0, s(Blocks.AIR));
    }

    static IronBarsBlock bars() {
        return (IronBarsBlock) Blocks.IRON_BARS;
    }
}
