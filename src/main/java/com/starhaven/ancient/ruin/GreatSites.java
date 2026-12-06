package com.starhaven.ancient.ruin;

import com.starhaven.ancient.AncientBlocks;
import com.starhaven.ancient.block.GuardianCoreBlockEntity;
import com.starhaven.ancient.block.ReliquaryBlock;
import com.starhaven.ancient.block.TrapBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * The three great sites, each the home of one great guardian, each shaped by where it stands. What they look like
 * inside and what waits there is described only in docs/spoilers/STAGE7_SPOILERS.md. Common to all three: the way in
 * passes a warded puzzle room; the arena is warded until its guardian falls; the arena's way out never closes; the
 * reward lies behind a seal that opens when the guardian is defeated, in a reliquary that gives every participant
 * their own share.
 */
public final class GreatSites {

    private GreatSites() {}

    /**
     * The guardian core and its arena: an ARENA room (the ward, with the reward chamber), the core's configuration
     * (who, where it rises, the presence box, the reliquary, the treasure seal and the lamps lit on victory).
     */
    static void arena(Build b, String boss, int[] core, int[] spawn, int[] reliquary, String table, BoundingBox wardLocal,
                      BoundingBox presenceLocal, List<BlockPos> seals, List<BlockPos> lights) {
        var p = b.p;
        p.set(core[0], core[1], core[2], AncientBlocks.GUARDIAN_CORE.defaultBlockState());
        p.set(reliquary[0], reliquary[1], reliquary[2], AncientBlocks.ANCIENT_RELIQUARY.defaultBlockState()
            .setValue(ReliquaryBlock.FACING, Direction.NORTH));
        p.room("arena", RuinPlan.Kind.ARENA, wardLocal.minX(), wardLocal.minY(), wardLocal.minZ(), wardLocal.maxX(), wardLocal.maxY(),
            wardLocal.maxZ(), core, 0);
        RuinPlan.Room room = p.rooms().get(p.rooms().size() - 1);
        BlockPos a = p.world(presenceLocal.minX(), presenceLocal.minY(), presenceLocal.minZ());
        BlockPos c = p.world(presenceLocal.maxX(), presenceLocal.maxY(), presenceLocal.maxZ());
        BoundingBox presence = BoundingBox.fromCorners(a, c);
        BlockPos corePos = p.world(core[0], core[1], core[2]);
        p.setup(core[0], core[1], core[2], GuardianCoreBlockEntity.config(boss, Wards.key(room), presence, p.world(spawn[0], spawn[1], spawn[2]),
            p.world(reliquary[0], reliquary[1], reliquary[2]), seals, lights));
        p.setup(reliquary[0], reliquary[1], reliquary[2], ReliquaryBlock.Entity.config("guardian", Build.lootKey(table), corePos));
    }

    // ================================================================== the first: a fortress under the red dust

    /** how high the Bastion's gate cut clears: above the highest ground its footprint allows (max slope 7) */
    private static final int CUT = 11;

    static void bastion(Build b) {
        var p = b.p;
        // the ring of leaning fins round a sunken gate: what a traveller sees from afar
        int broken1 = b.pick(6), broken2 = (broken1 + 2 + b.pick(3)) % 6;
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + 0.3;
            double cx = Math.cos(a), cz = Math.sin(a);
            int top = (i == broken1 || i == broken2) ? 5 : 13;
            for (int rr = 9; rr <= 14; rr++) {
                int h = (int) Math.round(top - (rr - 9) * (top - 2) / 5.0);
                for (int t = -1; t <= 0; t++) {
                    int x = (int) Math.round(cx * rr - cz * t), z = (int) Math.round(cz * rr + cx * t);
                    if (Math.abs(x) <= 3 && z < 0 && z > -16) continue;     // keep the gate's approach clear
                    p.set(x, -1, z, b.stone);
                    for (int y = 0; y < h; y++) p.set(x, y, z, y % 4 == 3 ? b.alloy : b.bricks());
                    p.set(x, h, z, b.slab(false));
                    p.foundation(x, -1, z, b.pal.rockState());
                }
            }
            if (i == broken1) b.rubble((int) (cx * 16), 0, (int) (cz * 16), 2);
        }
        // the gate: two tall pillars and a glyph lintel over the stair
        for (int s : new int[]{-4, 4}) {
            b.column(s, -1, 8, -2);
            b.column(s, -1, 8, -1);
            p.foundation(s, -1, -2, b.pal.rockState());
            p.foundation(s, -1, -1, b.pal.rockState());
        }
        for (int x = -4; x <= 4; x++) {
            p.set(x, 9, -2, Math.abs(x) <= 1 ? b.glyph(x + 2) : b.alloy);
            p.set(x, 10, -2, b.slab(false));
        }
        // the grand stair: five wide, down 18 along +z
        int steps = 18, F = -steps;
        for (int k = 0; k <= steps; k++) {
            int z = -1 + k, top = -k;
            for (int x = -3; x <= 3; x++) {
                boolean wall = Math.abs(x) == 3;
                p.set(x, top - 1, z, wall ? b.stone : (k == steps ? b.tiles : b.stoneStairs(Direction.NORTH, false)));
                for (int y = top; y <= top + 5; y++) {
                    if (y >= 0) continue;
                    if (wall) p.set(x, y, z, y == top + 5 ? b.stone : (k % 3 == 0 ? b.pillar(Direction.Axis.Y) : b.bricks()));
                    else if (y == top + 5) p.set(x, y, z, k % 3 == 0 ? b.alloy : b.stone);
                    else p.air(x, y, z);
                }
            }
            if (k % 6 == 3 && top + 3 < 0) {
                p.set(-3, top + 3, z, b.oldLamp());
                p.set(3, top + 3, z, b.oldLamp());
            }
        }
        // the sunken gate itself: an apron of tiles and a clear cut down to the first steps (the stair never starts buried)
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                if (Math.abs(x) <= 3 && z >= -1 || Math.abs(x) == 4 && (z == -2 || z == -1)) continue;
                p.set(x, -1, z, Math.abs(x) == 4 || z == -4 ? b.stone : b.tiles);
                // cleared above the highest ground the footprint allows (max slope 7), never through the lintel
                for (int y = 0; y <= CUT; y++) if (!(z == -2 && y >= 9)) p.air(x, y, z);
            }
        for (int k = 0; k <= 6; k++)
            for (int x = -2; x <= 2; x++)
                for (int y = Math.max(0, -k); y <= CUT; y++) p.air(x, y, -1 + k);
        b.foundations(-4, -1, -4, 4, 4);
        // the gate room: a warded sequence puzzle; its seal opens on the long hall
        Complexes.Clues none = new Complexes.Clues();
        Build.Frame gate = b.frame(0, F, steps, Rotation.NONE);
        Complexes.puzzleRoom(b, gate, "sequence", none, 5, "", "gate", false);
        Complexes.doorway(gate, 0);
        // the long hall: columns, vents down the middle (the sides stay safe), sentinels and side niches
        Build.Frame hall = b.frame(0, F, steps + 15, Rotation.NONE);
        hall.shell(3, 6, 1, 17);
        Complexes.doorway(hall, 0);
        for (int w = 2; w <= 16; w += 4) {
            for (int v = 0; v <= 5; v++) {
                hall.set(-3, v, w, b.pillar(Direction.Axis.Y));
                hall.set(3, v, w, b.pillar(Direction.Axis.Y));
            }
            hall.set(-4, 3, w + 1, b.oldLamp());
            hall.set(4, 3, w + 1, b.oldLamp());
        }
        for (int w : new int[]{6, 12}) for (int u = -1; u <= 1; u++) hall.set(u, -1, w, AncientBlocks.VENT_TRAP.defaultBlockState());
        hall.coffer(-3, 0, 9, Direction.EAST, b.loot("complex"));
        hall.sentinel(2, 0, 8);
        hall.sentinel(-2, 0, 14);
        // the arena: a domed round hall
        int zc = steps + 15 + 18 + 14, R = 12;
        List<BlockPos> lights = new ArrayList<>(), seals = new ArrayList<>();
        for (int x = -15; x <= 15; x++)
            for (int z = -15; z <= 15; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 14.5) continue;
                double hIn = 11 + 4 * Math.sqrt(Math.max(0, 1 - (d / 13.5) * (d / 13.5)));
                for (int y = -2; y <= 17; y++) {
                    int wy = F + y;
                    boolean inside = d <= R + 0.5 && y >= 0 && y < hIn;
                    boolean shell = !inside && (d <= 14.5) && y >= -2 && y <= hIn + 1.5;
                    if (y < 0 && d <= 14.5) {
                        p.set(x, wy, zc + z, y == -1 ? (d < R + 0.5 ? (Math.abs(d - 4) < 0.5 || Math.abs(d - 9) < 0.5 ? b.alloy : b.tiles) : b.stone) : b.stone);
                    } else if (inside) {
                        p.air(x, wy, zc + z);
                    } else if (shell) {
                        double ang = Math.atan2(z, x);
                        boolean rib = Math.abs(Math.sin(ang * 6)) < 0.18;
                        p.set(x, wy, zc + z, rib ? b.alloy : (y == 3 && d < 13.6 ? b.glyph() : b.bricks()));
                    }
                }
            }
        // lamps round the wall (dark until the guardian falls; a few still glow), cover pillars
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 / 12 * i;
            int x = (int) Math.round(Math.cos(a) * (R + 1)), z = (int) Math.round(Math.sin(a) * (R + 1));
            boolean lit = i % 3 == 0;
            p.set(x, F + 5, zc + z, b.lamp(lit));
            if (!lit) lights.add(p.world(x, F + 5, zc + z));
        }
        for (int[] c : new int[][]{{-6, -6}, {6, -6}, {-6, 6}, {6, 6}})
            for (int dx = 0; dx <= 1; dx++)
                for (int dz = 0; dz <= 1; dz++)
                    for (int y = 0; y < 14; y++) p.set(c[0] + dx, F + y, zc + c[1] + dz, y % 5 == 4 ? b.alloy : b.pillar(Direction.Axis.Y));
        // the way in from the long hall (always open)
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 3; y++) for (int z = steps + 15 + 18; z <= zc - R; z++) p.air(x, F + y, z);
        // the dais and the core, the treasure seal behind it, the reliquary chamber
        for (int x = -3; x <= 3; x++)
            for (int z = 8; z <= 11; z++) if (Math.abs(x) + Math.max(0, z - 9) <= 4) p.set(x, F, zc + z, z == 8 ? b.brickStairs(Direction.SOUTH, false) : b.stone);
        for (int x = -1; x <= 1; x++)
            for (int y = 0; y <= 3; y++) {
                for (int z = R + 1; z <= R + 2; z++) p.air(x, F + y, zc + z);
                p.set(x, F + y, zc + R + 2, AncientBlocks.ANCIENT_SEAL.defaultBlockState());
                seals.add(p.world(x, F + y, zc + R + 2));
            }
        for (int x = -4; x <= 4; x++)
            for (int z = R + 3; z <= R + 10; z++)
                for (int y = -1; y <= 5; y++) {
                    boolean edge = Math.abs(x) == 4 || z == R + 10 || y == -1 || y == 5;
                    p.set(x, F + y, zc + z, edge ? (y == -1 ? b.tiles : b.bricks()) : b.air);
                }
        for (int x : new int[]{-3, 3}) {
            p.set(x, F + 3, zc + R + 6, b.lamp(false));
            lights.add(p.world(x, F + 3, zc + R + 6));
        }
        b.coffer(-2, F, zc + R + 9, Direction.NORTH, b.loot("vault"));
        b.coffer(2, F, zc + R + 9, Direction.NORTH, b.loot("vault"));
        arena(b, "starhaven:bastion_engine", new int[]{0, F + 1, zc + 10}, new int[]{0, F, zc}, new int[]{0, F, zc + R + 8},
            "reliquary_bastion", new BoundingBox(-15, F - 2, zc - 15, 15, F + 17, zc + R + 10),
            new BoundingBox(-R, F, zc - R, R, F + 14, zc + R), seals, lights);
        Complexes.weatherBelow(b, 0, 0, 0, 0, 0, 0);
        b.weather(-16, -1, -16, 16, 14, 16, 0);
    }

    // ================================================================== the second: an overgrown temple over a nest

    static void temple(Build b) {
        var p = b.p;
        // the stepped pyramid (base sunk three blocks by the design), overgrown
        int[] hws = {14, 11, 8, 5};
        for (int t = 0; t < 4; t++) {
            int hw = hws[t];
            for (int x = -hw; x <= hw; x++)
                for (int z = -hw; z <= hw; z++)
                    for (int y = 3 * t; y < 3 * t + 3; y++) {
                        boolean edge = Math.abs(x) == hw || Math.abs(z) == hw;
                        p.set(x, y, z, edge ? (y == 3 * t + 2 ? b.brickStairs(Math.abs(x) == hw ? (x > 0 ? Direction.WEST : Direction.EAST)
                            : (z > 0 ? Direction.NORTH : Direction.SOUTH), false) : b.bricks()) : b.stone);
                    }
        }
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) p.foundation(x, 0, z, b.pal.rockState());
        // the grand stair up the front
        for (int k = 0; k < 12; k++)
            for (int x = -2; x <= 2; x++) p.set(x, k, -15 + k, Math.abs(x) == 2 ? b.stone : b.stoneStairs(Direction.SOUTH, false));
        // the shrine on top: a roofed gate over the way down
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                if (corner) b.column(x, 12, 16, z);
                p.set(x, 17, z, Math.abs(x) == 3 || Math.abs(z) == 3 ? b.slab(false) : b.stone);
            }
        p.set(0, 18, 0, b.oldLamp());
        // the way down inside: from the top (y 12) stepping down along +z to the clue hall
        int steps = 22, F1 = 12 - steps;
        for (int k = 0; k <= steps; k++) {
            int z = -2 + k, top = 12 - k;
            for (int x = -2; x <= 2; x++) {
                boolean wall = Math.abs(x) == 2;
                p.set(x, top - 1, z, wall ? b.stone : (k == steps ? b.tiles : b.stoneStairs(Direction.NORTH, false)));
                for (int y = top; y <= top + 4; y++) {
                    if (y >= 12 && z <= 3) continue;
                    if (wall) p.set(x, y, z, b.bricks());
                    else if (y == top + 4) p.set(x, y, z, b.stone);
                    else p.air(x, y, z);
                }
            }
        }
        // the clue hall, the dial puzzle, then the second stair down to the nest
        Complexes.Clues clues = new Complexes.Clues();
        Build.Frame link = b.frame(0, F1, steps - 2, Rotation.NONE);
        Complexes.corridor(b, link, 2);
        int z0 = steps + 2;
        int[] hall = Complexes.hall(b, F1, z0, 5, clues);
        int zEnd = z0 - 1 + hall[1];
        Complexes.doorway(link, 0);
        Complexes.doorway(link, 3);
        Build.Frame nc = b.frame(0, F1, zEnd + 1, Rotation.NONE);
        Complexes.corridor(b, nc, 3);
        Build.Frame pr = b.frame(0, F1, zEnd + 5, Rotation.NONE);
        Complexes.puzzleRoom(b, pr, "dials", clues, 0, "", "puzzle", false);
        Complexes.doorway(nc, 0);
        Complexes.doorway(nc, 4);
        Complexes.doorway(pr, 0);
        // behind the seal: down again, twelve steps, into the nest
        int s2z = zEnd + 5 + 15, F2 = F1 - 12;
        for (int k = 0; k <= 12; k++) {
            int z = s2z + k, top = F1 - k;
            for (int x = -2; x <= 2; x++) {
                boolean wall = Math.abs(x) == 2;
                p.set(x, top - 1, z, wall ? b.stone : (k == 12 ? b.pal.groundState() : b.stoneStairs(Direction.NORTH, false)));
                for (int y = top; y <= top + 4; y++) {
                    if (wall) p.set(x, y, z, b.bricks());
                    else if (y == top + 4) p.set(x, y, z, b.stone);
                    else p.air(x, y, z);
                }
            }
        }
        // the nest: an uneven cavern with roots for pillars and the old temple floor showing through the soil
        int zc = s2z + 12 + 14;
        double ph = b.r.nextDouble() * Math.PI * 2;
        List<BlockPos> lights = new ArrayList<>(), seals = new ArrayList<>();
        BlockState soil = b.pal.groundState(), loam = b.pal.driftState() != null ? b.pal.driftState() : soil, moss = b.pal.growthState();
        for (int x = -17; x <= 17; x++)
            for (int z = -17; z <= 17; z++) {
                double a = Math.atan2(z, x), d = Math.sqrt(x * x + z * z);
                double rw = 12.5 + 1.8 * Math.sin(3 * a + ph) + 1.0 * Math.sin(7 * a + ph * 2);
                if (d > rw + 2) continue;
                double h = 9 + 4 * Math.sqrt(Math.max(0, 1 - (d / rw) * (d / rw))) + 1.2 * Math.sin(5 * a + ph);
                for (int y = -2; y <= 16; y++) {
                    int wy = F2 + y;
                    if (d <= rw && y >= 0 && y < h) p.air(x, wy, zc + z);
                    else if (y == -1 && d <= rw) {
                        boolean temple = (Math.abs(x) + Math.abs(z)) % 9 < 3 && d < rw - 2;
                        p.set(x, wy, zc + z, temple ? b.tiles : ((x * 7 + z * 3) % 5 == 0 && moss != null ? moss : (x + z) % 3 == 0 ? loam : soil));
                    } else if (y == -2 || d > rw) p.set(x, wy, zc + z, y >= 0 && moss != null && (x + y + z) % 4 == 0 ? moss : b.pal.rockState());
                }
            }
        // the way in from the stair's foot, cut after the cavern (whose rock shell would otherwise close it)
        for (int z = s2z + 8; z <= zc - 6; z++)
            for (int x = -2; x <= 2; x++) {
                int k = z - s2z, top = k <= 12 ? F1 - k : F2;
                if (k <= 12) {
                    p.set(x, top - 1, z, Math.abs(x) == 2 ? b.stone : k == 12 ? b.pal.groundState() : b.stoneStairs(Direction.NORTH, false));
                    for (int y = top; y <= top + 3; y++) if (Math.abs(x) < 2) p.air(x, y, z);
                } else {
                    if (!p.solid(x, F2 - 1, z)) p.set(x, F2 - 1, z, b.tiles);
                    for (int y = F2; y <= F2 + 3; y++) p.air(x, y, z);
                }
            }
        // roots as pillars (cover), broken ancient columns, lamps that still burn at the edge
        for (int[] c : new int[][]{{-6, -5}, {6, -4}, {-5, 6}, {5, 6}}) {
            for (int y = 0; y < 14; y++) {
                p.set(c[0], F2 + y, zc + c[1], moss != null ? (y % 4 == 0 ? b.pal.rockState() : moss) : b.pal.rockState());
                p.set(c[0] + 1, F2 + y, zc + c[1], moss != null ? moss : b.pal.rockState());
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 4 * i + ph;
            int x = (int) Math.round(Math.cos(a) * 9.5), z = (int) Math.round(Math.sin(a) * 9.5);
            if (z > 6 && Math.abs(x) < 4) continue;
            b.stump(x, F2, 1 + b.pick(3), zc + z);
            if (i % 2 == 0) {
                p.set(x, F2 + 5, zc + z, b.lamp(true));
                p.set(x, F2 + 4, zc + z, b.alloy);
            } else {
                p.set(x, F2 + 4, zc + z, b.lamp(false));
                lights.add(p.world(x, F2 + 4, zc + z));
            }
        }
        // hanging growth from the ceiling
        for (int i = 0; i < 30; i++) {
            int x = b.pick(21) - 10, z = b.pick(21) - 10;
            for (int y = 14; y > 8; y--) {
                if (p.solid(x, F2 + y + 1, zc + z) && !p.solid(x, F2 + y, zc + z)) {
                    for (int k = 0; k < 2 + b.pick(4); k++) if (!p.solid(x, F2 + y - k, zc + z)) b.vine(x, F2 + y - k, zc + z, Direction.UP);
                    break;
                }
            }
        }
        // the altar and core at the far side, the treasure seal behind, the reliquary chamber
        int zf = zc + 12;
        // (the altar is set after the passage is carved)
        for (int x = -2; x <= 2; x++)
            for (int z = zc + 8; z <= zf + 2; z++)
                for (int y = 0; y <= 4; y++) if (z >= zf || !p.solid(x, F2 + y, z) || y > 0) p.air(x, F2 + y, z);
        for (int x = -2; x <= 2; x++) for (int z = zc + 8; z <= zf + 2; z++) if (!p.solid(x, F2 - 1, z)) p.set(x, F2 - 1, z, b.tiles);
        for (int x = -2; x <= 2; x++) for (int z = zf - 3; z <= zf - 1; z++) p.set(x, F2, z, b.stone);
        for (int x = -1; x <= 1; x++)
            for (int y = 0; y <= 3; y++) {
                p.set(x, F2 + y, zf + 3, AncientBlocks.ANCIENT_SEAL.defaultBlockState());
                seals.add(p.world(x, F2 + y, zf + 3));
            }
        for (int x = -3; x <= 3; x++)
            for (int z = zf + 4; z <= zf + 10; z++)
                for (int y = -1; y <= 5; y++) {
                    boolean edge = Math.abs(x) == 3 || z == zf + 10 || y == -1 || y == 5;
                    p.set(x, F2 + y, z, edge ? (y == -1 ? b.tiles : b.bricks()) : b.air);
                }
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 4; y++) if (Math.abs(x) <= 1 && y <= 3) p.air(x, F2 + y, zf + 4);
        b.coffer(2, F2, zf + 9, Direction.NORTH, b.loot("vault"));
        p.set(-2, F2 + 3, zf + 7, b.lamp(false));
        lights.add(p.world(-2, F2 + 3, zf + 7));
        arena(b, "starhaven:hollowmaw", new int[]{0, F2 + 1, zf - 2}, new int[]{0, F2, zc}, new int[]{0, F2, zf + 8},
            "reliquary_hollowmaw", new BoundingBox(-18, F2 - 2, zc - 18, 18, F2 + 17, zf + 10),
            new BoundingBox(-14, F2, zc - 14, 14, F2 + 14, zc + 14), seals, lights);
        b.weather(-15, 0, -16, 15, 19, 15, 0);
    }

    // ================================================================== the third: a citadel adrift in orbit

    static void citadel(Build b) {
        var p = b.p;
        int R = 12, floorY = -5;
        List<BlockPos> lights = new ArrayList<>(), seals = new ArrayList<>();
        // the sphere: a ribbed shell; inside, a floor disk over machinery
        for (int x = -R - 1; x <= R + 1; x++)
            for (int y = -R - 1; y <= R + 1; y++)
                for (int z = -R - 1; z <= R + 1; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d > R + 0.6) continue;
                    if (d > R - 0.6) {
                        double lon = Math.atan2(z, x);
                        boolean rib = Math.abs(Math.sin(lon * 4)) < 0.15 || Math.abs(y) <= 0 && d > R - 0.2;
                        p.set(x, y, z, rib ? b.alloy : (y == 2 ? b.glyph() : b.bricks()));
                    } else if (y < floorY) {
                        p.set(x, y, z, (x * x + z * z) % 7 == 0 ? b.conduit(true) : (y == floorY - 1 ? b.stone : b.grate));
                    } else if (y == floorY) {
                        double r = Math.sqrt(x * x + z * z);
                        p.set(x, y, z, Math.abs(r - 4) < 0.5 || Math.abs(r - 8) < 0.5 ? b.alloy : b.tiles);
                    } else p.air(x, y, z);
                }
        // cover pillars, lamps round the inner wall
        for (int[] c : new int[][]{{-5, -5}, {5, -5}, {-5, 5}, {5, 5}})
            for (int y = floorY + 1; y <= 9; y++) p.set(c[0], y, c[1], y % 4 == 0 ? b.alloy : b.pillar(Direction.Axis.Y));
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 / 10 * i;
            int x = (int) Math.round(Math.cos(a) * 9.6), z = (int) Math.round(Math.sin(a) * 9.6);
            boolean lit = i % 2 == 0;
            p.set(x, floorY + 1, z, b.lamp(lit));
            if (!lit) lights.add(p.world(x, floorY + 1, z));
        }
        // the gate room outside the sphere (a warded power puzzle): its door faces away, its seal opens into the sphere
        Build.Frame gate = b.frame(0, floorY + 1, -28, Rotation.NONE);
        Complexes.puzzleRoom(b, gate, "power", new Complexes.Clues(), 0, "", "gate", false);
        Complexes.doorway(gate, 0);
        for (int x = -1; x <= 1; x++) for (int y = floorY + 1; y <= floorY + 4; y++) for (int z = -13; z <= -11; z++) p.air(x, y, z);
        // the ring: a broken torus of corridor round it all (no gravity in it: fly), pods with the cells
        double RR = 31;
        int gapA = b.pick(4) * 90 + 45, gapB = (gapA + 180) % 360;
        for (int deg = 0; deg < 360; deg++) {
            if (Math.abs(((deg - gapA + 540) % 360) - 180) < 6 || Math.abs(((deg - gapB + 540) % 360) - 180) < 4) continue;
            double a = Math.toRadians(deg);
            int cx = (int) Math.round(Math.cos(a) * RR), cz = (int) Math.round(Math.sin(a) * RR);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    for (int dy = -2; dy <= 2; dy++) {
                        int x = cx + dx, z = cz + dz, y = floorY + 2 + dy;
                        double rr = Math.sqrt(x * x + z * z);
                        if (Math.abs(rr - RR) > 2.4) continue;
                        boolean edge = Math.abs(rr - RR) > 1.4 || Math.abs(dy) == 2;
                        if (edge) {
                            if (!p.solid(x, y, z)) p.set(x, y, z, deg % 15 == 0 ? b.alloy : b.bricks());
                        } else p.air(x, y, z);
                    }
        }
        // the spoke from the gate room's door to the ring
        for (int x = -1; x <= 1; x++) for (int y = floorY + 1; y <= floorY + 3; y++) for (int z = -30; z <= -28; z++) p.air(x, y, z);
        // pods outward of the ring: east, south, west — a cradle in each, one torn open
        int torn = b.pick(3);
        int[][] pods = {{36, 0}, {0, 36}, {-36, 0}};
        for (int i = 0; i < 3; i++) {
            int px = pods[i][0], pz = pods[i][1];
            for (int x = -3; x <= 3; x++)
                for (int y = -3; y <= 3; y++)
                    for (int z = -3; z <= 3; z++) {
                        double d = Math.sqrt(x * x + y * y + z * z);
                        if (d > 3.4) continue;
                        p.set(px + x, floorY + 2 + y, pz + z, d > 2.4 ? b.bricks() : b.air);
                    }
            int sx = Integer.signum(px), sz = Integer.signum(pz);
            for (int k = 2; k <= 5; k++) p.air(px - sx * k, floorY + 2, pz - sz * k);
            Direction toRing = sx > 0 ? Direction.WEST : sx < 0 ? Direction.EAST : Direction.NORTH;
            b.coffer(px + sx, floorY + 1, pz + sz, toRing, Build.lootKey("cell_cradle"));
            p.set(px, floorY + 4, pz, b.lamp(true));
            if (i == torn) for (int y = 0; y <= 2; y++) for (int t = -1; t <= 1; t++) p.keep(px + sx * 3 + (sz != 0 ? t : 0), floorY + 2 + y, pz + sz * 3 + (sx != 0 ? t : 0));
        }
        // a spare cell where the gate room's door meets the spoke
        b.coffer(2, floorY + 1, -29, Direction.WEST, Build.lootKey("cell_cradle"));
        // the treasure seal on the far side of the sphere, the reliquary pod beyond
        for (int x = -1; x <= 1; x++)
            for (int y = floorY + 1; y <= floorY + 4; y++) {
                for (int z = R - 1; z <= R + 1; z++) p.air(x, y, z);
                p.set(x, y, R + 1, AncientBlocks.ANCIENT_SEAL.defaultBlockState());
                seals.add(p.world(x, y, R + 1));
            }
        for (int x = -3; x <= 3; x++)
            for (int y = floorY; y <= floorY + 5; y++)
                for (int z = R + 2; z <= R + 8; z++) {
                    boolean edge = Math.abs(x) == 3 || y == floorY || y == floorY + 5 || z == R + 8;
                    p.set(x, y, z, edge ? (y == floorY ? b.tiles : b.bricks()) : b.air);
                }
        for (int x = -1; x <= 1; x++) for (int y = floorY + 1; y <= floorY + 4; y++) p.air(x, y, R + 2);
        b.coffer(2, floorY + 1, R + 7, Direction.NORTH, b.loot("vault"));
        p.set(-2, floorY + 3, R + 7, b.lamp(false));
        lights.add(p.world(-2, floorY + 3, R + 7));
        // core on a plinth at the back of the floor
        p.set(0, floorY + 1, R - 3, b.stone);
        arena(b, "starhaven:gyre_warden", new int[]{0, floorY + 2, R - 3}, new int[]{0, floorY + 1, 0}, new int[]{0, floorY + 1, R + 6},
            "reliquary_gyre", new BoundingBox(-R - 1, -R - 1, -R - 1, R + 1, R + 1, R + 8),
            new BoundingBox(-R + 1, floorY + 1, -R + 1, R - 1, R - 1, R - 1), seals, lights);
        // gravity fields: the sphere and its reward pod, and the gate room (the ring has none: fly)
        p.room("sphere_field", RuinPlan.Kind.GRAVITY, -R - 1, -R - 1, -R - 1, R + 1, R + 1, R + 8, null, 0.5f);
        p.room("gate_field", RuinPlan.Kind.GRAVITY, -6, floorY - 1, -29, 6, floorY + 8, -13, null, 0.5f);
    }
}
