package com.starhaven.ancient.ruin;

import com.starhaven.ancient.AncientBlocks;
import com.starhaven.ancient.block.MechanismBlockEntity;
import com.starhaven.ancient.block.PuzzleBlocks;
import com.starhaven.ancient.block.ReliquaryBlock;
import com.starhaven.ancient.block.TrapBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * The buried complexes, the research facility, the sunken temple and the vaults: an entrance on the surface (the
 * visible clue), a stair down, a hall, rooms off it and a warded puzzle room guarding a per-player reliquary. Every room
 * is written once in a frame (door at w = 0, the room ahead in +w) and turned to its place.
 */
public final class Complexes {

    private Complexes() {}

    /** What the rooms of a complex hand back to the puzzle: where its clues and cells are. */
    static final class Clues {
        final List<int[]> glyphs = new ArrayList<>();     // frame-free: plan coordinates + the symbol, for the record
        int[] symbols = new int[3];
        int cells;
    }

    // ================================================================== the shared parts

    /**
     * The surface entrance: a ruined pavilion (four corner pillars, two half-standing walls, a broken pediment with
     * glyphs) over a stair leading down along +z; returns the y of the floor the stair arrives at.
     */
    static int entrance(Build b, int steps) {
        var p = b.p;
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                p.set(x, -1, z, Math.abs(x) == 4 || Math.abs(z) == 4 ? b.stone : b.tiles);
                for (int y = 0; y <= 6; y++) p.air(x, y, z);
            }
        b.foundations(-4, -1, -4, 4, 4);
        for (int[] c : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) {
            int h = b.chance(0.7) ? 6 : b.between(2, 4);
            if (h == 6) b.column(c[0], 0, 6, c[1]);
            else b.stump(c[0], 0, h, c[1]);
        }
        // side walls standing to different heights, a pediment over the front
        for (int z = -3; z <= 3; z++) {
            int hl = 3 + (int) (2 * Math.sin(z + b.pick(4))), hr = 2 + b.pick(4);
            for (int y = 0; y <= hl; y++) p.set(-4, y, z, y == 2 ? b.glyph() : b.bricks());
            for (int y = 0; y <= hr; y++) p.set(4, y, z, y == 2 ? b.glyph() : b.bricks());
        }
        for (int x = -3; x <= 3; x++) {
            if (b.chance(0.25)) continue;
            p.set(x, 6, -4, x == 0 ? b.glyph(0) : b.bricks());
            if (Math.abs(x) <= 1) p.set(x, 7, -4, b.brickStairs(x < 0 ? Direction.EAST : x > 0 ? Direction.WEST : Direction.SOUTH, false));
        }
        b.weather(-9, -1, -5, 9, 8, 4, 0);      // the pavilion weathers; the stair is cut after, so nothing drifts into it
        // the stair down: 3 wide, stepping down along +z
        for (int k = 0; k <= steps; k++) {
            int z = -1 + k, top = -k;
            for (int x = -2; x <= 2; x++) {
                boolean wall = Math.abs(x) == 2;
                p.set(x, top - 1, z, wall ? b.stone : b.stoneStairs(Direction.NORTH, false));
                if (k == steps && !wall) p.set(x, top - 1, z, b.tiles);
                for (int y = top; y <= top + 4; y++) {
                    if (y >= 0 && z <= 4) {               // the pavilion is open above ground: keep the way clear
                        if (!wall) p.air(x, y, z);
                        continue;
                    }
                    if (wall) p.set(x, y, z, y == top + 4 ? b.stone : (k % 4 == 0 && y < top + 3 ? b.pillar(Direction.Axis.Y) : b.bricks()));
                    else if (y == top + 4) p.set(x, y, z, b.stone);
                    else p.air(x, y, z);
                }
            }
            if (k % 4 == 2 && top + 2 < 0) {
                p.set(-2, top + 2, z, b.oldLamp());
                p.set(2, top + 2, z, b.oldLamp());
            }
        }
        // exhaust stacks breaking the ground nearby: the odd terrain that gives a complex away
        for (int i = 0; i < 2; i++) {
            int sx = (i == 0 ? -1 : 1) * b.between(6, 9), sz = b.between(4, 10);
            int h = b.between(2, 4);
            for (int y = -3; y < h; y++) {
                p.set(sx, y, sz, b.alloy);
                p.set(sx + 1, y, sz, y == h - 1 ? b.grate : b.alloy);
            }
            p.air(sx, h, sz);
        }
        return -steps;
    }

    /** A corridor through a frame: 3 wide, 4 tall, w from 1 to len, alloy ribs every third step. */
    static void corridor(Build b, Build.Frame f, int len) {
        f.shell(1, 4, 1, len);
        for (int w = 1; w <= len; w++) {
            if (w % 3 != 0) continue;
            for (int v = 0; v < 4; v++) {
                f.set(-2, v, w, b.pillar(Direction.Axis.Y));
                f.set(2, v, w, b.pillar(Direction.Axis.Y));
            }
            f.set(0, 4, w, b.alloy);
        }
    }

    /** Carves a 3-wide, 3-tall doorway in a frame's wall at (0, 0, w). */
    static void doorway(Build.Frame f, int w) {
        f.door(0, w, 1, 3);
    }

    /**
     * The hall at the bottom of the stair: a pillared square with a mosaic floor, a glyph frieze along the walls, lamp
     * niches and three marked clues (a glyph above a number of marks, a burning lamp beside it) — the answer to the
     * dial puzzle if the complex has one. Interior x in [-hw, hw], z in [z0, z0 + 2 hw], y from F up 7.
     */
    static int[] hall(Build b, int F, int z0, int hw, Clues clues) {
        var p = b.p;
        Build.Frame f = b.frame(0, F, z0 - 1, Rotation.NONE);
        int d = 2 * hw + 1;
        f.shell(hw, 7, 1, d);
        int zc = hw + 1;
        for (int u = -hw; u <= hw; u++)
            for (int w = 1; w <= d; w++) {
                double r = Math.sqrt(u * u + (w - zc) * (w - zc));
                if (u == 0 || w == zc) f.set(u, -1, w, b.alloy);
                if (r > 2.3 && r < 3.3) f.set(u, -1, w, b.glyph());
            }
        f.set(0, -1, zc, b.conduit(false));
        for (int su : new int[]{-hw / 2, hw / 2})
            for (int sw : new int[]{zc - hw / 2, zc + hw / 2}) b.column(f.x(su, sw), F, F + 6, f.z(su, sw));
        // the frieze, the niches
        for (int w = 2; w < d; w += 2) {
            f.set(-hw - 1, 4, w, b.glyph());
            f.set(hw + 1, 4, w, b.glyph());
        }
        for (int u = -hw + 1; u < hw; u += 2) f.set(u, 4, d + 1, b.glyph());
        for (int w : new int[]{3, d - 2}) {
            f.niche(-hw - 1, 2, w, false);
            f.niche(hw + 1, 2, w, false);
        }
        // three clues: a glyph at eye level, its number of marks below, a burning lamp beside it
        int[][] spots = {{-hw - 1, d - 2, 1}, {hw + 1, 3, -1}, {hw - 2, d + 1, 0}};
        for (int i = 0; i < 3; i++) {
            int sym = b.pick(6);
            clues.symbols[i] = sym;
            int[] s = spots[i];
            f.set(s[0], 2, s[1], b.glyph(sym));
            f.set(s[0], 1, s[1], b.marker(i + 1));
            int lu = s[2] == 0 ? s[0] + 1 : s[0], lw = s[2] == 0 ? s[1] : s[1] + s[2];
            f.set(lu, 2, lw, b.lamp(true));
        }
        return new int[]{zc, d};
    }

    /** A puzzle kind for a seed. */
    static String puzzleKind(Build b) {
        return switch (b.pick(3)) {
            case 0 -> "dials";
            case 1 -> "sequence";
            default -> "power";
        };
    }

    /**
     * A puzzle room through a frame (door at w = 0), with the sealed vault behind it. The room is warded until solved.
     * Interior u in [-5, 5], w in [1, 13], 6 tall; the seal (3 × 4) in the back wall at w = 14; beyond it, the vault
     * (u in [-3, 3], w in [15, 21]) with the reliquary. {@code next}: when not null, the vault is instead a passage to
     * another room (the vault's chain), its seal still opened by this mechanism.
     */
    static void puzzleRoom(Build b, Build.Frame f, String kind, Clues clues, int seqLen, String reliquaryTable, String id, boolean vault) {
        f.shell(5, 6, 1, 13);
        if (vault) f.shell(3, 4, 15, 21);
        // the seal frame: alloy pillars, a glyph lintel; conduits run from the mechanism to it
        for (int v = 0; v <= 4; v++) {
            f.set(-2, v, 14, b.pillar(Direction.Axis.Y));
            f.set(2, v, 14, b.pillar(Direction.Axis.Y));
        }
        for (int u = -2; u <= 2; u++) f.set(u, 4, 14, u == 0 ? b.glyph(5) : b.alloy);
        List<BlockPos> seals = new ArrayList<>(), lights = new ArrayList<>(), parts = new ArrayList<>();
        for (int u = -1; u <= 1; u++)
            for (int v = 0; v <= 3; v++) {
                f.set(u, v, 14, AncientBlocks.ANCIENT_SEAL.defaultBlockState());
                seals.add(f.world(u, v, 14));
            }
        f.set(0, 0, 11, AncientBlocks.ANCIENT_MECHANISM.defaultBlockState());
        for (int w = 12; w <= 13; w++) {
            f.set(0, -1, w, b.conduit(false));
            lights.add(f.world(0, -1, w));
        }
        for (int v = 0; v <= 3; v++) {
            f.set(-3, v, 14, b.conduit(false));
            f.set(3, v, 14, b.conduit(false));
            lights.add(f.world(-3, v, 14));
            lights.add(f.world(3, v, 14));
        }
        for (int w : new int[]{3, 7, 11}) {
            f.set(-6, 3, w, b.lamp(false));
            f.set(6, 3, w, b.lamp(false));
            lights.add(f.world(-6, 3, w));
            lights.add(f.world(6, 3, w));
        }
        // the room's pillars and frieze
        for (int w : new int[]{4, 10}) {
            b.column(f.x(-4, w), f.cy, f.cy + 5, f.z(-4, w));
            b.column(f.x(4, w), f.cy, f.cy + 5, f.z(4, w));
        }
        for (int w = 2; w <= 12; w += 2) f.set(6, 4, w, b.glyph());
        int[] targets = new int[0], sequence = new int[0];
        switch (kind) {
            case "dials" -> {
                // three dials on the left wall, numbered by the marks under them; the answer is on the hall's walls
                for (int i = 0; i < 3; i++) {
                    int w = 5 + i * 2;
                    f.set(-6, 1, w, AncientBlocks.GLYPH_DIAL.defaultBlockState().setValue(PuzzleBlocks.Dial.FACING, Direction.EAST)
                        .setValue(PuzzleBlocks.Dial.SYMBOL, (clues.symbols[i] + 1 + b.pick(5)) % 6));
                    f.set(-6, 0, w, b.marker(i + 1));
                    parts.add(f.world(-6, 1, w));
                }
                targets = clues.symbols.clone();
            }
            case "sequence" -> {
                int[] glyphs = {0, 1, 2, 3};
                for (int i = 3; i > 0; i--) {
                    int j = b.pick(i + 1);
                    int t = glyphs[i];
                    glyphs[i] = glyphs[j];
                    glyphs[j] = t;
                }
                int[][] at = {{-2, 5}, {2, 5}, {-2, 9}, {2, 9}};
                for (int i = 0; i < 4; i++) {
                    f.set(at[i][0], -1, at[i][1], AncientBlocks.SEQUENCE_TILE.defaultBlockState().setValue(PuzzleBlocks.Tile.GLYPH, glyphs[i]));
                    parts.add(f.world(at[i][0], -1, at[i][1]));
                }
                sequence = new int[seqLen];
                for (int i = 0; i < seqLen; i++) {
                    int g;
                    do g = b.pick(4); while (i > 0 && g == sequence[i - 1]);
                    sequence[i] = g;
                }
            }
            default -> {
                // three dead sockets on pedestals; the cells that wake them lie elsewhere in the complex
                int[][] at = {{-4, 7}, {4, 7}, {0, 5}};
                Direction[] face = {Direction.EAST, Direction.WEST, Direction.SOUTH};
                for (int i = 0; i < 3; i++) {
                    f.set(at[i][0], 0, at[i][1], b.alloy);
                    f.set(at[i][0], 1, at[i][1], AncientBlocks.POWER_SOCKET.defaultBlockState().setValue(PuzzleBlocks.Socket.FACING, face[i]));
                    parts.add(f.world(at[i][0], 1, at[i][1]));
                }
            }
        }
        // the sealed vault behind
        if (vault) {
            f.set(0, 0, 20, AncientBlocks.ANCIENT_RELIQUARY.defaultBlockState().setValue(ReliquaryBlock.FACING, Direction.NORTH));
            f.setup(0, 0, 20, ReliquaryBlock.Entity.config("vault", Build.lootKey(reliquaryTable), null));
            f.coffer(-2, 0, 21, Direction.NORTH, b.loot("vault_coffer".equals(reliquaryTable) ? "complex" : tierOf(reliquaryTable)));
            f.coffer(2, 0, 21, Direction.NORTH, b.loot(tierOf(reliquaryTable)));
            for (int u : new int[]{-3, 3}) for (int w : new int[]{16, 20}) f.set(u, 2, w, b.lamp(false));
            for (int u : new int[]{-3, 3}) for (int w : new int[]{16, 20}) lights.add(f.world(u, 2, w));
            for (int w = 16; w <= 20; w += 2) {
                f.set(-4, 3, w, b.glyph());
                f.set(4, 3, w, b.glyph());
            }
        }
        f.room(id, RuinPlan.Kind.PUZZLE, -6, -1, 0, 6, 6, vault ? 22 : 14, new int[]{0, 0, 11}, 0);
        RuinPlan.Room room = b.p.rooms().get(b.p.rooms().size() - 1);
        f.setup(0, 0, 11, MechanismBlockEntity.config(kind, Wards.key(room), room.box(), parts, targets, sequence, seals, lights));
    }

    /** "reliquary_complex_mars" → "complex". */
    private static String tierOf(String reliquaryTable) {
        String t = reliquaryTable.startsWith("reliquary_") ? reliquaryTable.substring("reliquary_".length()) : reliquaryTable;
        int u = t.indexOf('_');
        return u < 0 ? t : t.substring(0, u);
    }

    /** A cradle: a coffer whose table always holds an ancient power cell (the power puzzle's cells). */
    static void cradle(Build b, Build.Frame f, int u, int v, int w, Direction facing) {
        f.coffer(u, v, w, facing, Build.lootKey("cell_cradle"));
    }

    // ================================================================== the side rooms (frame: door at w = 0, room ahead)

    /** Side room kinds of a complex (and the facility's labs). */
    enum Side { GALLERY, STORE, COLLAPSE, MACHINE, SHAFT, LAB, PIT }

    static void sideRoom(Build b, Build.Frame f, Side kind, boolean cell, String tier) {
        switch (kind) {
            case GALLERY -> {
                f.shell(4, 5, 1, 11);
                for (int w : new int[]{3, 6, 9}) {
                    b.column(f.x(-2, w), f.cy, f.cy + 4, f.z(-2, w));
                    b.column(f.x(2, w), f.cy, f.cy + 4, f.z(2, w));
                }
                for (int w = 2; w <= 10; w++) {
                    if (w % 3 == 0) continue;
                    f.set(-5, 2, w, b.glyph());
                    f.set(5, 2, w, b.glyph());
                }
                for (int w : new int[]{2, 5, 8}) {
                    f.niche(-5, 3, w, false);
                    f.niche(5, 3, w, false);
                }
                for (int u = -3; u <= 3; u++) f.set(u, 3, 12, b.glyph());
                f.set(-3, 0, 11, b.brickStairs(Direction.EAST, false));
                f.set(3, 0, 11, b.brickStairs(Direction.WEST, false));
                if (cell) cradle(b, f, 0, 0, 11, Direction.NORTH);
                else f.coffer(0, 0, 11, Direction.NORTH, b.loot(tier));
            }
            case STORE -> {
                f.shell(4, 4, 1, 9);
                for (int w = 2; w <= 8; w += 2) {
                    for (int s : new int[]{-4, 4}) {
                        f.set(s, 0, w, b.grate);
                        f.set(s, 1, w, b.slab(true));
                        f.set(s, 2, w, b.grate);
                        f.set(s, 3, w, b.slab(true));
                    }
                }
                f.coffer(-4, 0, 3, Direction.EAST, b.loot(tier));
                f.coffer(4, 0, 7, Direction.WEST, b.loot(tier));
                if (cell) cradle(b, f, -4, 0, 9, Direction.EAST);
                // a corner given way: rubble
                for (int u = 1; u <= 3; u++)
                    for (int w = 7; w <= 9; w++) {
                        int h = (u + w - 7) / 2;
                        for (int v = 0; v < h; v++) f.set(u, v, w, b.rubbleBlock());
                    }
            }
            case COLLAPSE -> {
                f.shell(4, 5, 1, 11);
                // crumbling tiles over a shallow pit with its own ladder back up and something left at the bottom
                for (int u = -2; u <= 2; u++)
                    for (int w = 4; w <= 7; w++) {
                        f.set(u, -1, w, AncientBlocks.CRUMBLING_TILES.defaultBlockState().setValue(TrapBlocks.Crumbling.STAGE, 0));
                        for (int v = -4; v <= -2; v++) f.air(u, v, w);
                        f.set(u, -5, w, b.tiles);
                    }
                for (int u = -3; u <= 3; u++) for (int v = -5; v <= -1; v++) {
                    f.set(u, v, 3, v == -1 ? b.tiles : b.bricks());
                    f.set(u, v, 8, v == -1 ? b.tiles : b.bricks());
                }
                for (int w = 3; w <= 8; w++) for (int v = -5; v <= -1; v++) {
                    f.set(-3, v, w, v == -1 ? b.tiles : b.bricks());
                    f.set(3, v, w, v == -1 ? b.tiles : b.bricks());
                }
                for (int v = -4; v <= -1; v++) f.set(0, v, 7, b.ladder(Direction.NORTH));
                f.air(0, -1, 7);
                f.set(0, -1, 7, b.ladder(Direction.NORTH));
                if (cell) cradle(b, f, 2, -4, 5, Direction.WEST);
                else f.coffer(2, -4, 5, Direction.WEST, b.loot(tier));
                // fallen ceiling heaps along the far end
                for (int u = -4; u <= 4; u++)
                    for (int w = 9; w <= 11; w++) {
                        int h = Math.max(0, 3 - Math.abs(u) / 2 - (11 - w));
                        for (int v = 0; v < h; v++) f.set(u, v, w, b.rubbleBlock());
                    }
            }
            case MACHINE -> {
                f.shell(4, 6, 1, 11);
                for (int u = -1; u <= 1; u++)
                    for (int w = 6; w <= 8; w++)
                        for (int v = 0; v <= 3; v++) f.set(u, v, w, v == 3 ? b.grate : (u == 0 && w == 7 ? b.conduit(false) : b.alloy));
                for (int v = 0; v <= 5; v++) {
                    f.set(-4, v, 7, v % 2 == 0 ? b.grate : b.alloy);
                    f.set(4, v, 7, v % 2 == 0 ? b.grate : b.alloy);
                }
                for (int u = -3; u <= 3; u++) f.set(u, 5, 7, b.alloy);
                // the vents across the way in: hissing grilles in the floor
                for (int u = -1; u <= 1; u++) f.set(u, -1, 3, AncientBlocks.VENT_TRAP.defaultBlockState());
                f.coffer(-3, 0, 10, Direction.SOUTH, b.loot("engine"));
                if (cell) cradle(b, f, 3, 0, 10, Direction.SOUTH);
                f.sentinel(2, 0, 4);
            }
            case SHAFT -> {
                f.shell(3, 4, 1, 6);
                for (int u = -1; u <= 1; u++) for (int w = 3; w <= 5; w++) {
                    f.air(u, -1, w);
                    for (int v = -9; v <= -2; v++) f.air(u, v, w);
                }
                for (int u = -2; u <= 2; u++) for (int w = 2; w <= 6; w++) for (int v = -10; v <= -1; v++) {
                    boolean edge = Math.abs(u) == 2 || w == 2 || w == 6;
                    if (edge) f.set(u, v, w, b.bricks());
                }
                for (int v = -9; v <= 0; v++) f.set(0, v, 5, b.ladder(Direction.NORTH));
                // the chamber at the bottom
                Build.Frame low = b.frame(f.x(0, 6), f.cy - 9, f.z(0, 6), f.rot);
                low.shell(3, 4, 0, 6);
                low.carve(-1, 0, -1, 1, 2, 0);
                low.coffer(0, 0, 6, Direction.NORTH, b.loot(tier));
                if (cell) cradle(b, low, 2, 0, 6, Direction.NORTH);
                low.niche(-4, 2, 3, false);
                low.sentinel(-1, 0, 4);
            }
            case LAB -> {
                f.shell(4, 5, 1, 9);
                for (int w = 3; w <= 7; w += 2) {
                    for (int u : new int[]{-2, 2}) {
                        f.set(u, 0, w, b.alloy);
                        f.set(u, 1, w, b.slab(false));
                    }
                }
                for (int w = 2; w <= 8; w += 3) {
                    f.set(-4, 0, w, b.grate);
                    f.set(-4, 1, w, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                    f.set(4, 0, w, b.grate);
                    f.set(4, 1, w, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
                }
                f.coffer(0, 0, 9, Direction.NORTH, b.loot("facility"));
                if (cell) cradle(b, f, 4, 0, 5, Direction.WEST);
                f.niche(0, 3, 10, false);
            }
            case PIT -> {
                // a wide pit crossed on stepping pillars (some crumbling) to a ledge; fall in and a ladder brings you back
                f.shell(4, 6, 1, 15);
                for (int u = -4; u <= 4; u++)
                    for (int w = 3; w <= 12; w++) {
                        for (int v = -4; v <= -1; v++) f.air(u, v, w);
                        f.set(u, -5, w, b.tiles);
                    }
                int[][] steps = {{0, 4}, {-2, 6}, {0, 8}, {2, 10}, {0, 12}};
                for (int i = 0; i < steps.length; i++) {
                    int[] s = steps[i];
                    for (int v = -4; v <= -2; v++) f.set(s[0], v, s[1], b.pillar(Direction.Axis.Y));
                    f.set(s[0], -1, s[1], i == 2 ? AncientBlocks.CRUMBLING_TILES.defaultBlockState() : b.stone);
                }
                for (int v = -4; v <= -1; v++) f.set(-4, v, 3, b.ladder(Direction.SOUTH));
                for (int v = -4; v <= -1; v++) f.set(4, v, 12, b.ladder(Direction.NORTH));
                f.set(4, -1, 12, b.ladder(Direction.NORTH));
                if (cell) cradle(b, f, 0, 0, 15, Direction.NORTH);
                else f.coffer(0, 0, 15, Direction.NORTH, b.loot(tier));
                f.coffer(-3, -4, 8, Direction.EAST, b.loot(tier));
                f.niche(-5, 3, 14, false);
                f.niche(5, 3, 14, false);
            }
        }
        doorway(f, 0);
    }

    // ================================================================== the complex

    static void complex(Build b) {
        complexOf(b, false);
    }

    /** The research facility: the same plan with laboratories where a complex has stores and galleries. */
    static void facility(Build b) {
        complexOf(b, true);
    }

    private static void complexOf(Build b, boolean facility) {
        entrance(b, 11);
        int F = -11;      // the stair's last step = the hall floor
        Clues clues = new Clues();
        Build.Frame link = b.frame(0, F, 10, Rotation.NONE);
        corridor(b, link, 2);
        int hw = 6, z0 = 14;
        int[] hall = hall(b, F, z0, hw, clues);
        int zc = z0 - 1 + hall[0], zEnd = z0 - 1 + hall[1];
        String kind = puzzleKind(b);
        boolean power = kind.equals("power");
        Side[] sides = facility ? new Side[]{Side.LAB, Side.MACHINE, Side.SHAFT, Side.LAB}
            : new Side[]{Side.GALLERY, Side.STORE, Side.COLLAPSE, Side.MACHINE, Side.SHAFT};
        Side west = sides[b.pick(sides.length)], east;
        do east = sides[b.pick(sides.length)]; while (east == west);
        // west wing
        Build.Frame wc = b.frame(-hw - 1, F, zc, Rotation.CLOCKWISE_90);
        corridor(b, wc, 4);
        Build.Frame wr = b.frame(wc.x(0, 5), F, wc.z(0, 5), Rotation.CLOCKWISE_90);
        sideRoom(b, wr, west, power, "complex");
        // east wing
        Build.Frame ec = b.frame(hw + 1, F, zc, Rotation.COUNTERCLOCKWISE_90);
        corridor(b, ec, 4);
        Build.Frame er = b.frame(ec.x(0, 5), F, ec.z(0, 5), Rotation.COUNTERCLOCKWISE_90);
        sideRoom(b, er, east, power, "complex");
        // north: the puzzle room and its vault
        Build.Frame nc = b.frame(0, F, zEnd + 1, Rotation.NONE);
        corridor(b, nc, 4);
        Build.Frame pr = b.frame(0, F, zEnd + 6, Rotation.NONE);
        puzzleRoom(b, pr, kind, clues, 4, "reliquary_complex_" + b.world, "puzzle", true);
        // a spare cell in the hall for the power puzzle (one more than the sockets need)
        if (power) {
            cradle(b, b.frame(0, F, z0 - 1, Rotation.NONE), hw - 1, 0, 2, Direction.NORTH);
            cradle(b, b.frame(0, F, z0 - 1, Rotation.NONE), -hw + 1, 0, 2, Direction.NORTH);
        }
        else b.coffer(hw - 1, F, z0 + 1, Direction.NORTH, b.loot("complex"));
        // the doors, carved last (later shells close earlier openings)
        doorway(link, 0);
        doorway(link, 3);
        doorway(wc, 0);
        doorway(wc, 5);
        doorway(ec, 0);
        doorway(ec, 5);
        doorway(nc, 0);
        doorway(nc, 5);
        doorway(pr, 0);
        // guardians
        b.p.spawn("starhaven:ancient_sentinel", 3, F, z0 + 3);
        if (b.chance(0.5)) b.p.spawn("starhaven:ancient_sentinel", -3, F, zEnd - 2);
        weatherBelow(b, -30, F - 12, -6, 30, F + 8, zEnd + 30);
    }

    /** Underground weathering: cracks only (no drifts, ice or vines in passages a player must walk). */
    static void weatherBelow(Build b, int x0, int y0, int z0, int x1, int y1, int z1) {
        float e = b.pal.erosion();
        for (var entry : b.p.blocks().long2ObjectEntrySet()) {
            BlockState s = entry.getValue();
            if (s.is(AncientBlocks.ANCIENT_BRICKS) && b.r.nextFloat() < e * 0.25f) entry.setValue(b.cracked);
        }
    }

    // ================================================================== the vault: two puzzles in a row

    /**
     * A larger complex: a great hall, side rooms (always a pit crossing and a gallery with a hidden closet behind a
     * cracked wall), and two warded puzzle rooms in a row — the first's seal opens on the second, whose seal guards
     * the vault.
     */
    static void vault(Build b) {
        int F = -15;
        entrance(b, 15);
        Clues clues = new Clues();
        Build.Frame link = b.frame(0, F, 14, Rotation.NONE);
        corridor(b, link, 2);
        int hw = 7, z0 = 18;
        int[] hall = hall(b, F, z0, hw, clues);
        int zc = z0 - 1 + hall[0], zEnd = z0 - 1 + hall[1];
        String second = b.chance(0.5) ? "sequence" : "power";
        boolean power = second.equals("power");
        // west: the pit crossing; east: the gallery with its hidden closet
        Build.Frame wc = b.frame(-hw - 1, F, zc, Rotation.CLOCKWISE_90);
        corridor(b, wc, 4);
        Build.Frame wr = b.frame(wc.x(0, 5), F, wc.z(0, 5), Rotation.CLOCKWISE_90);
        sideRoom(b, wr, Side.PIT, power, "vault");
        Build.Frame ec = b.frame(hw + 1, F, zc, Rotation.COUNTERCLOCKWISE_90);
        corridor(b, ec, 4);
        Build.Frame er = b.frame(ec.x(0, 5), F, ec.z(0, 5), Rotation.COUNTERCLOCKWISE_90);
        sideRoom(b, er, Side.GALLERY, power, "vault");
        // the hidden closet: behind cracked bricks in the gallery's side wall
        er.fill(5, 0, 6, 5, 1, 6, b.cracked);
        er.fill(6, -1, 5, 8, 3, 7, b.stone);
        er.carve(6, 0, 6, 7, 1, 6);
        er.coffer(7, 0, 6, Direction.WEST, b.loot("vault"));
        // the hall's corners: a cell and a spare for the power puzzle, or loot
        Build.Frame hf = b.frame(0, F, z0 - 1, Rotation.NONE);
        if (power) {
            cradle(b, hf, -hw + 1, 0, 2, Direction.SOUTH);
            cradle(b, hf, hw - 1, 0, 2, Direction.SOUTH);
        } else {
            hf.coffer(-hw + 1, 0, 2, Direction.SOUTH, b.loot("vault"));
            hf.coffer(hw - 1, 0, 2, Direction.SOUTH, b.loot("vault"));
        }
        // north: first puzzle (dials, its answer on the hall walls) → second puzzle → the vault
        Build.Frame nc = b.frame(0, F, zEnd + 1, Rotation.NONE);
        corridor(b, nc, 3);
        Build.Frame p1 = b.frame(0, F, zEnd + 5, Rotation.NONE);
        puzzleRoom(b, p1, "dials", clues, 0, "reliquary_vault_" + b.world, "puzzle_a", false);
        Build.Frame p2 = b.frame(0, F, zEnd + 5 + 15, Rotation.NONE);
        puzzleRoom(b, p2, second, clues, 5, "reliquary_vault_" + b.world, "puzzle_b", true);
        // between the two: the first seal opens straight into the second room's door
        doorway(p2, 0);
        doorway(link, 0);
        doorway(link, 3);
        doorway(wc, 0);
        doorway(wc, 5);
        doorway(ec, 0);
        doorway(ec, 5);
        doorway(nc, 0);
        doorway(nc, 4);
        doorway(p1, 0);
        // restore the first seal (the second room's doorway cut through it)
        for (int u = -1; u <= 1; u++) for (int v = 0; v <= 3; v++) p1.set(u, v, 14, AncientBlocks.ANCIENT_SEAL.defaultBlockState());
        b.p.spawn("starhaven:ancient_sentinel", 4, F, z0 + 4);
        b.p.spawn("starhaven:ancient_sentinel", -4, F, zEnd - 3);
        b.p.spawn("starhaven:ancient_sentinel", 0, F, zEnd + 5 + 15 + 6);
        weatherBelow(b, 0, 0, 0, 0, 0, 0);
    }

    // ================================================================== the sunken temple

    /**
     * On the sea floor: a stepped platform of three tiers, a domed hall on top open on four sides (a glyph and its marks
     * over each arch but one), dials on the hall's pillars, and under the floor a sealed sanctum with the reliquary. The
     * hall and sanctum are warded until the dials are right. Water fills everything.
     */
    static void sunken(Build b) {
        var p = b.p;
        // tiers: 19, 15, 11 wide, 2 tall each
        for (int t = 0; t < 3; t++) {
            int hw = 9 - 2 * t, y0 = t * 2;
            for (int x = -hw; x <= hw; x++)
                for (int z = -hw; z <= hw; z++)
                    for (int y = y0; y < y0 + 2; y++) {
                        boolean edge = Math.abs(x) == hw || Math.abs(z) == hw;
                        p.set(x, y, z, edge ? (y == y0 + 1 ? b.slab(false) : b.bricks()) : b.stone);
                    }
        }
        b.foundations(-9, 0, -9, 9, 9);
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) p.foundation(x, 0, z, b.pal.rockState());
        // stairs up the front of each tier
        for (int t = 0; t < 3; t++) {
            int hw = 9 - 2 * t;
            for (int x = -1; x <= 1; x++) {
                p.set(x, t * 2, -hw - 1, b.brickStairs(Direction.SOUTH, false));
                p.set(x, t * 2 + 1, -hw, b.brickStairs(Direction.SOUTH, false));
            }
        }
        // the domed hall on top (floor y = 6)
        int F = 6;
        double R = 5.5;
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++)
                for (int y = F; y <= F + 7; y++) {
                    double d = Math.sqrt(x * x + (y - F) * (y - F) * 0.9 + z * z);
                    boolean arch = (Math.abs(x) <= 1 || Math.abs(z) <= 1) && y < F + 4;
                    if (d <= R && d > R - 1) p.set(x, y, z, arch ? b.air : (Math.abs(x) == Math.abs(z) ? b.alloy : b.bricks()));
                    else if (d <= R - 1) p.air(x, y, z);
                }
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) if (x * x + z * z <= 26) p.set(x, F - 1, z, b.tiles);
        // clues over three arches, dials on three pillars
        Clues clues = new Clues();
        Direction[] archDirs = {Direction.EAST, Direction.SOUTH, Direction.WEST};
        List<BlockPos> parts = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Direction d = archDirs[i];
            int sym = b.pick(6);
            clues.symbols[i] = sym;
            int ax = d.getStepX() * 6, az = d.getStepZ() * 6;
            p.set(ax, F + 5, az, b.glyph(sym));
            p.set(ax, F + 4, az, b.marker(i + 1));
        }
        int[][] pil = {{-3, -3}, {3, -3}, {3, 3}, {-3, 3}};
        for (int i = 0; i < 4; i++) b.column(pil[i][0], F, F + 4, pil[i][1]);
        int[][] dialAt = {{-3, -2}, {3, -2}, {3, 2}};
        Direction[] dialFace = {Direction.SOUTH, Direction.SOUTH, Direction.NORTH};
        for (int i = 0; i < 3; i++) {
            p.set(dialAt[i][0], F + 1, dialAt[i][1], AncientBlocks.GLYPH_DIAL.defaultBlockState().setValue(PuzzleBlocks.Dial.FACING, dialFace[i])
                .setValue(PuzzleBlocks.Dial.SYMBOL, (clues.symbols[i] + 2) % 6));
            p.set(dialAt[i][0], F, dialAt[i][1], b.marker(i + 1));
            parts.add(p.world(dialAt[i][0], F + 1, dialAt[i][1]));
        }
        // the floor seal over the sanctum stair, the mechanism beside it
        List<BlockPos> seals = new ArrayList<>(), lights = new ArrayList<>();
        for (int x = -2; x <= 0; x++)
            for (int z = -1; z <= 1; z++) {
                p.set(x, F - 1, z, AncientBlocks.ANCIENT_SEAL.defaultBlockState());
                seals.add(p.world(x, F - 1, z));
            }
        p.set(0, F, 3, AncientBlocks.ANCIENT_MECHANISM.defaultBlockState());
        for (int[] c : new int[][]{{-4, 0}, {4, 0}, {0, -4}}) {
            p.set(c[0], F + 3, c[1], b.lamp(false));
            lights.add(p.world(c[0], F + 3, c[1]));
        }
        // the sanctum below
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++)
                for (int y = 0; y <= 4; y++) {
                    boolean edge = Math.abs(x) == 3 || Math.abs(z) == 3 || y == 0;
                    p.set(x, y, z, edge ? (y == 0 ? b.tiles : b.bricks()) : b.air);
                }
        for (int y = 1; y <= 4; y++) p.set(-2, y, 0, b.ladder(Direction.EAST));
        p.set(0, 1, 2, AncientBlocks.ANCIENT_RELIQUARY.defaultBlockState().setValue(ReliquaryBlock.FACING, Direction.NORTH));
        p.setup(0, 1, 2, ReliquaryBlock.Entity.config("vault", Build.lootKey("reliquary_sunken_" + b.world), null));
        b.coffer(2, 1, 2, Direction.NORTH, b.loot("sunken"));
        b.coffer(-2, 1, 2, Direction.NORTH, b.loot("sunken"));
        p.set(2, 3, -2, b.lamp(false));
        lights.add(p.world(2, 3, -2));
        p.room("puzzle", RuinPlan.Kind.PUZZLE, -6, 0, -6, 6, F + 7, 6, new int[]{0, F, 3}, 0);
        RuinPlan.Room room = p.rooms().get(p.rooms().size() - 1);
        p.setup(0, F, 3, MechanismBlockEntity.config("dials", Wards.key(room), room.box(), parts, clues.symbols.clone(), new int[0], seals, lights));
        b.coffer(-7, 2, 0, Direction.EAST, b.loot("sunken"));
        b.weather(-10, 0, -10, 10, F + 8, 10, -100);
    }
}
