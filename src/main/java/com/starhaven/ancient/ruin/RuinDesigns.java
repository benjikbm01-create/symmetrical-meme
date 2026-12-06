package com.starhaven.ancient.ruin;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Every ruin design, by tier. Small surface ruins are hand-composed from the ancient vocabulary with seeded variation
 * (which pillars still stand, which side collapsed, where the rubble lies, what the world has drifted over them);
 * complexes, vaults and the great sites are assembled from rooms ({@link Complexes}, {@link GreatSites}). Placement
 * rules (how much slope, how deep, how far down the entrance leads) are part of each design.
 */
public final class RuinDesigns {

    public enum Tier { SMALL, COMPLEX, VAULT, GREAT }

    public enum Mode { SURFACE, BURIED, UNDERWATER, ORBITAL }

    /**
     * @param radius   half-size of the footprint the ground is checked over
     * @param maxSlope how much the ground may rise across the footprint
     * @param yOffset  where y = 0 of the design sits relative to the lowest ground point
     * @param depth    how far below y = 0 the design reaches (bedrock check)
     * @param minDepth sunken designs: the least water over the sea floor
     */
    public record Design(String id, Tier tier, Mode mode, int radius, int maxSlope, int yOffset, int depth, int minDepth,
                         Consumer<Build> builder) {}

    public static final Map<String, Design> ALL = new LinkedHashMap<>();

    static {
        add(new Design("shrine", Tier.SMALL, Mode.SURFACE, 6, 4, -1, 6, 0, RuinDesigns::shrine));
        add(new Design("tower", Tier.SMALL, Mode.SURFACE, 4, 4, -1, 2, 0, RuinDesigns::tower));
        add(new Design("dome", Tier.SMALL, Mode.SURFACE, 6, 5, -1, 4, 0, RuinDesigns::dome));
        add(new Design("monoliths", Tier.SMALL, Mode.SURFACE, 7, 4, -1, 6, 0, RuinDesigns::monoliths));
        add(new Design("engine", Tier.SMALL, Mode.SURFACE, 7, 5, -1, 3, 0, RuinDesigns::engine));
        add(new Design("fragment", Tier.SMALL, Mode.ORBITAL, 12, 0, 0, 0, 0, RuinDesigns::fragment));
        add(new Design("complex", Tier.COMPLEX, Mode.BURIED, 5, 5, 0, 24, 0, Complexes::complex));
        add(new Design("facility", Tier.COMPLEX, Mode.BURIED, 5, 5, 0, 24, 0, Complexes::facility));
        add(new Design("sunken", Tier.COMPLEX, Mode.UNDERWATER, 9, 9, 0, 2, 16, Complexes::sunken));
        add(new Design("vault", Tier.VAULT, Mode.BURIED, 6, 5, 0, 34, 0, Complexes::vault));
        add(new Design("bastion", Tier.GREAT, Mode.BURIED, 10, 7, 0, 30, 0, GreatSites::bastion));
        add(new Design("hollow_temple", Tier.GREAT, Mode.SURFACE, 14, 9, -3, 34, 0, GreatSites::temple));
        add(new Design("citadel", Tier.GREAT, Mode.ORBITAL, 26, 0, 0, 0, 0, GreatSites::citadel));
    }

    private static void add(Design d) {
        ALL.put(d.id(), d);
    }

    public static Design get(String id) {
        Design d = ALL.get(id);
        if (d == null) throw new IllegalArgumentException("no ruin design " + id);
        return d;
    }

    private RuinDesigns() {}

    // ================================================================== small: the shrine

    /**
     * An octagonal platform with a ring of eight pillars — some standing to full height under a broken lintel, most
     * fallen to stumps — a raised dais and an altar with a lamp; a cracked tile beside the altar hides a small chamber.
     */
    static void shrine(Build b) {
        var p = b.p;
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++) {
                if (!Build.oct(x, z, 5.5)) continue;
                boolean rim = !Build.oct(x, z, 4.5);
                p.set(x, -1, z, b.stone);
                if (rim) {
                    Direction in = Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
                    p.set(x, 0, z, b.brickStairs(in, false));
                } else {
                    p.set(x, 0, z, (x == 0 || z == 0) && Math.abs(x + z) > 2 ? b.alloy : b.tiles);
                }
                for (int y = 1; y <= 7; y++) p.air(x, y, z);
            }
        b.foundations(-6, -1, -6, 6, 6);
        // the dais and the altar
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                if (!Build.oct(x, z, 2.5)) continue;
                boolean edge = !Build.oct(x, z, 1.5);
                p.set(x, 1, z, edge ? b.slab(false) : b.stone);
            }
        p.set(0, 2, 0, b.alloy);
        p.set(0, 3, 0, b.oldLamp());
        for (Direction d : Direction.Plane.HORIZONTAL) p.set(d.getStepX(), 2, d.getStepZ(), b.brickStairs(d.getOpposite(), false));
        // the ring of pillars: which still stand is the seed's choice
        int[][] ring = {{4, 0}, {3, 3}, {0, 4}, {-3, 3}, {-4, 0}, {-3, -3}, {0, -4}, {3, -3}};
        boolean[] tall = new boolean[8];
        for (int i = 0; i < 8; i++) {
            int[] c = ring[i];
            tall[i] = b.chance(0.45);
            if (tall[i]) b.column(c[0], 1, 6, c[1]);
            else b.stump(c[0], 1, b.pick(3), c[1]);
        }
        // lintels over neighbouring standing pillars
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) % 8;
            if (!tall[i] || !tall[j]) continue;
            int[] a = ring[i], c = ring[j];
            int n = Math.max(Math.abs(c[0] - a[0]), Math.abs(c[1] - a[1]));
            for (int k = 1; k < n; k++) {
                int x = a[0] + (c[0] - a[0]) * k / n, z = a[1] + (c[1] - a[1]) * k / n;
                p.set(x, 6, z, k == n / 2 ? b.glyph() : b.bricks());
            }
        }
        // a fallen pillar or two outside the ring
        for (int i = 0; i < 1 + b.pick(2); i++) {
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(b.r);
            int sx = d.getStepX() * 6 + d.getClockWise().getStepX() * (b.pick(5) - 2), sz = d.getStepZ() * 6 + d.getClockWise().getStepZ() * (b.pick(5) - 2);
            b.fallen(sx, 0, sz, d, 3 + b.pick(2));
        }
        // the hidden chamber under the altar, reached through a cracked tile
        p.carve(-1, -4, -1, 1, -2, 1);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 || Math.abs(z) == 2) for (int y = -5; y <= -2; y++) p.set(x, y, z, b.bricks());
                p.set(x, -5, z, b.tiles);
            }
        p.set(1, -1, 1, b.cracked);
        p.set(1, 0, 1, b.cracked);
        b.coffer(-1, -4, 0, Direction.EAST, b.loot("small"));
        p.set(-1, -3, -1, b.oldLamp());
        b.weather(-6, -1, -6, 6, 7, 6, 0);
    }

    // ================================================================== small: the watchtower

    /** An octagonal tower, its top half fallen to one side; a stair of ladders to a middle floor with a coffer. */
    static void tower(Build b) {
        var p = b.p;
        int h = b.between(10, 14);
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                if (!Build.oct(x, z, 4)) continue;
                p.set(x, -1, z, b.stone);
                if (!Build.oct(x, z, 3)) {
                    Direction in = Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
                    p.set(x, 0, z, b.stoneStairs(in, false));
                    continue;
                }
                boolean wall = !Build.oct(x, z, 2);
                for (int y = 0; y <= h; y++) {
                    if (wall) p.set(x, y, z, y == 0 ? b.stone : y == h ? b.alloy : (y % 5 == 0 ? b.stone : b.bricks()));
                    else p.air(x, y, z);
                }
                if (!wall) {
                    p.set(x, 0, z, b.tiles);
                    p.set(x, 6, z, b.tiles);
                }
            }
        b.foundations(-4, -1, -4, 4, 4);
        // the door (front, -z) and the slit windows
        for (int y = 1; y <= 3; y++) p.air(0, y, -3);
        p.set(0, 4, -3, b.glyph());
        for (int y : new int[]{4, 9}) {
            p.air(3, y, 0); p.air(3, y + 1, 0);
            p.air(-3, y, 0); p.air(-3, y + 1, 0);
            p.air(0, y, 3); p.air(0, y + 1, 3);
        }
        // ladder up the inner back wall to the middle floor (a hole in it), a coffer up there
        for (int y = 1; y <= 6; y++) p.set(0, y, 2, b.ladder(Direction.NORTH));
        p.air(0, 6, 2);
        p.set(0, 6, 2, b.ladder(Direction.NORTH));
        p.set(0, 7, 2, b.air);
        b.coffer(-2, 7, 0, Direction.EAST, b.loot("small"));
        p.set(2, 7, 0, b.oldLamp());
        // merlons on the crown
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) if (Build.octRim(x, z, 3) && (x + z) % 2 == 0) p.set(x, h + 1, z, b.slab(false));
        // the fall: everything above a sloping plane on one side, rubble fanned out below it
        Direction fall = Direction.Plane.HORIZONTAL.getRandomDirection(b.r);
        b.collapse(-4, 4, -4, 4, h + 1, 4, fall.getStepX(), fall.getStepZ(), h * 0.62, 1.6);
        b.rubble(fall.getStepX() * 6, 0, fall.getStepZ() * 6, 3);
        b.fallen(fall.getStepX() * 5 + fall.getClockWise().getStepX() * 2, 0, fall.getStepZ() * 5 + fall.getClockWise().getStepZ() * 2, fall, 3);
        b.weather(-7, -1, -7, 7, h + 1, 7, 0);
    }

    // ================================================================== small: the half-buried dome

    /** A ribbed dome sunk to its waist, an arched way in, a skylight torn in its top; a dead machine and a coffer inside. */
    static void dome(Build b) {
        var p = b.p;
        double R = 5.4;
        for (int x = -6; x <= 6; x++)
            for (int z = -6; z <= 6; z++)
                for (int y = -3; y <= 6; y++) {
                    double d = Math.sqrt(x * x + y * y * 1.1 + z * z);
                    if (y == -3 && x * x + z * z <= 26) p.set(x, y, z, b.stone);
                    else if (y == -2 && x * x + z * z <= 24) p.set(x, y, z, (x == 0 || z == 0) ? b.conduit(false) : b.tiles);
                    else if (y >= -2 && d <= R && d > R - 1.1) {
                        boolean rib = x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
                        p.set(x, y, z, rib ? b.alloy : (y == 1 ? b.glyph() : b.bricks()));
                    } else if (y >= -1 && d <= R - 1.1) p.air(x, y, z);
                }
        // the way in: an arched tunnel down a step from the ground on the front side
        for (int z = -8; z <= -4; z++) {
            for (int x = -1; x <= 1; x++) {
                p.set(x, -2, z, b.tiles);
                for (int y = -1; y <= 1; y++) p.air(x, y, z);
            }
            for (int y = -2; y <= 2; y++) {
                p.set(-2, y, z, y == 2 ? b.stone : b.bricks());
                p.set(2, y, z, y == 2 ? b.stone : b.bricks());
            }
            for (int x = -1; x <= 1; x++) p.set(x, 2, z, x == 0 ? b.glyph() : b.stone);
        }
        p.set(0, -1, -8, b.stoneStairs(Direction.SOUTH, false));
        for (int x = -1; x <= 1; x++) p.air(x, 0, -9);
        // the skylight, its fallen stones below
        int sx = b.pick(3) - 1, sz = b.pick(3);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                for (int y = 3; y <= 6; y++) if ((x - sx) * (x - sx) + (z - sz) * (z - sz) + (y - 5) * (y - 5) < 4.5) p.keep(x + sx, y, z + sz);
        b.rubble(sx, -1, sz, 1);
        // a dead machine in the middle, lamps on posts, a coffer at the back
        b.column(0, -1, 1, 0);
        p.set(0, 2, 0, b.oldLamp());
        for (int[] c : new int[][]{{3, 3}, {-3, 3}, {3, -2}, {-3, -2}}) {
            p.set(c[0], -1, c[1], b.alloy);
            p.set(c[0], 0, c[1], b.oldLamp());
        }
        b.coffer(0, -1, 3, Direction.NORTH, b.loot("small"));
        if (b.chance(0.5)) b.sentinel(2, -1, -1);
        b.foundations(-6, -3, -6, 6, 6);
        b.weather(-6, -3, -9, 6, 6, 6, 0);
    }

    // ================================================================== small: the ring of monoliths

    /** Six monoliths on a ring round a glyph floor, one fallen; a cracked stone at the centre hides a chamber. */
    static void monoliths(Build b) {
        var p = b.p;
        int n = 6;
        double off = b.r.nextDouble() * Math.PI;
        int fallenOne = b.pick(n);
        for (int i = 0; i < n; i++) {
            double a = off + i * Math.PI * 2 / n;
            int cx = (int) Math.round(Math.cos(a) * 5.5), cz = (int) Math.round(Math.sin(a) * 5.5);
            int h = b.between(4, 7);
            boolean alongX = Math.abs(Math.sin(a)) > Math.abs(Math.cos(a));     // the broad face toward the centre
            if (i == fallenOne) {
                Direction out = Math.abs(cx) >= Math.abs(cz) ? (cx > 0 ? Direction.EAST : Direction.WEST) : (cz > 0 ? Direction.SOUTH : Direction.NORTH);
                p.set(cx, 0, cz, b.stone);
                for (int k = 1; k <= h; k++) {
                    if (k == h / 2) continue;
                    int x = cx + out.getStepX() * k, z = cz + out.getStepZ() * k;
                    p.set(x, 0, z, k % 3 == 1 ? b.glyph() : b.stone);
                    p.foundation(x, 0, z, b.pal.groundState());
                }
                continue;
            }
            for (int w = 0; w <= 1; w++) {
                int x = cx + (alongX ? w : 0), z = cz + (alongX ? 0 : w);
                p.set(x, -1, z, b.stone);
                for (int y = 0; y < h; y++) p.set(x, y, z, y == 2 ? b.glyph() : y == h - 1 ? b.stone : (y % 3 == 0 ? b.stone : b.bricks()));
                p.set(x, h, z, w == 0 ? b.slab(false) : b.stoneStairs(alongX ? Direction.WEST : Direction.NORTH, false));
                p.foundation(x, -1, z, b.pal.rockState());
            }
            if (b.chance(b.pal.litLamps() * 3)) p.set(cx, 3, cz, b.lamp(true));
        }
        // the glyph floor
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > 3.2) continue;
                p.set(x, -1, z, b.tiles);
                if (d > 2.2) p.set(x, -1, z, b.glyph());
            }
        b.foundations(-3, -1, -3, 3, 3);
        p.set(0, -1, 0, b.cracked);
        // the chamber below
        p.carve(-1, -4, -1, 1, -2, 1);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 || Math.abs(z) == 2) for (int y = -5; y <= -2; y++) p.set(x, y, z, b.bricks());
                p.set(x, -5, z, b.tiles);
            }
        b.coffer(1, -4, 0, Direction.WEST, b.loot("small"));
        p.set(-1, -4, 1, b.alloy);
        p.set(-1, -3, 1, b.oldLamp());
        b.weather(-8, -1, -8, 8, 8, 8, 0);
    }

    // ================================================================== small: the broken engine

    /** A great alloy wheel half sunk in its frame, spokes snapped, a conduit to a dead core housing with salvage. */
    static void engine(Build b) {
        var p = b.p;
        int cy = 3;
        double R = 4.5;
        int breakAt = b.pick(16);
        for (int x = -6; x <= 6; x++)
            for (int y = -2; y <= 9; y++) {
                double d = Math.sqrt(x * x + (y - cy) * (y - cy));
                double ang = Math.atan2(y - cy, x);
                int seg = (int) Math.floor((ang + Math.PI) / (Math.PI * 2) * 16);
                boolean broken = Math.abs(seg - breakAt) <= 1 || Math.abs(seg - breakAt) >= 15;
                if (Math.abs(d - R) < 0.6 && !broken) p.set(x, y, 0, seg % 4 == 0 ? b.conduit(false) : b.alloy);
                else if (d < R - 0.6 && d > 0.9) {
                    boolean spoke = x == 0 || y == cy || Math.abs(x) == Math.abs(y - cy);
                    if (spoke && !broken && b.chance(0.8)) p.set(x, y, 0, b.grate);
                }
            }
        // the axle and its frame
        for (int z = -2; z <= 2; z++) p.set(0, cy, z, z == 0 ? b.alloy : b.pillar(Direction.Axis.Z));
        for (int s : new int[]{-2, 2}) {
            for (int y = -1; y <= cy - 1; y++) {
                p.set(-2, y, s, b.pillar(Direction.Axis.Y));
                p.set(2, y, s, b.pillar(Direction.Axis.Y));
            }
            for (int x = -2; x <= 2; x++) p.set(x, cy, s, x == 0 ? b.alloy : b.stone);
            p.set(-3, -1, s, b.stone);
            p.set(3, -1, s, b.stone);
        }
        // its bed: a sunken plinth
        for (int x = -5; x <= 5; x++)
            for (int z = -3; z <= 3; z++) {
                p.set(x, -2, z, b.stone);
                if (!p.solid(x, -1, z)) p.set(x, -1, z, (Math.abs(x) + Math.abs(z)) % 3 == 0 ? b.alloy : b.tiles);
            }
        b.foundations(-5, -2, -3, 5, 3);
        // the conduit to the core housing, and the housing itself
        for (int x = 6; x <= 8; x++) p.set(x, -1, 0, b.conduit(false));
        for (int x = 9; x <= 10; x++)
            for (int z = -1; z <= 1; z++)
                for (int y = -1; y <= 1; y++) p.set(x, y, z, (y == 1) ? b.slab(false) : b.alloy);
        p.set(9, 0, 0, b.oldLamp());
        b.foundations(9, -1, -1, 10, 1);
        b.coffer(8, 0, 1, Direction.SOUTH, b.loot("engine"));
        p.set(8, -1, 1, b.stone);
        b.foundation(8, -1, 1, b.pal.rockState());
        // fragments flung off the wheel
        for (int i = 0; i < 4 + b.pick(4); i++) {
            int x = b.pick(15) - 7, z = b.pick(13) - 6;
            if (Math.abs(z) < 3 && Math.abs(x) < 6) continue;
            BlockState s = b.chance(0.5) ? b.grate : b.alloy;
            p.set(x, 0, z, s);
            p.foundation(x, 0, z, b.pal.groundState());
        }
        if (b.chance(0.35)) b.sentinel(-4, 0, 4);
        b.weather(-8, -2, -7, 11, 9, 7, 0);
    }

    // ================================================================== small: an orbital fragment

    /**
     * Adrift in orbit: a quarter-arc of a vast broken ring — a hollow square-section hull with a walkway inside —
     * one end torn open, a pod chamber in its middle with a coffer and a lamp still faintly alive.
     */
    static void fragment(Build b) {
        var p = b.p;
        double R = 16;
        for (int deg = 0; deg <= 70; deg += 2) {
            double a = Math.toRadians(deg);
            int cx = (int) Math.round(Math.cos(a) * R - R), cz = (int) Math.round(Math.sin(a) * R);
            for (int dx = -2; dx <= 2; dx++)
                for (int dy = -2; dy <= 2; dy++) {
                    boolean shellPart = Math.abs(dx) == 2 || Math.abs(dy) == 2;
                    int x = cx + dx;
                    if (shellPart) {
                        if (!p.solid(x, dy, cz)) p.set(x, dy, cz, (Math.abs(dx) == 2 && Math.abs(dy) == 2) ? b.alloy : (deg % 10 == 0 ? b.stone : b.bricks()));
                    } else p.air(x, dy, cz);
                }
            if (deg % 10 == 0) p.set(cx, -1, cz, b.conduit(b.chance(0.3)));
            else p.set(cx, -1, cz, b.tiles);
            p.set(cx - 1, -1, cz, b.tiles);
            p.set(cx + 1, -1, cz, b.tiles);
        }
        // the pod in the middle of the arc
        int px = (int) Math.round(Math.cos(Math.toRadians(36)) * R - R), pz = (int) Math.round(Math.sin(Math.toRadians(36)) * R);
        for (int x = -3; x <= 3; x++)
            for (int y = -3; y <= 3; y++)
                for (int z = -3; z <= 3; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d <= 3.4 && d > 2.4) p.set(px + x, y + 4, pz + z, b.bricks());
                    else if (d <= 2.4) p.air(px + x, y + 4, pz + z);
                }
        for (int y = 1; y <= 2; y++) p.air(px, y, pz);
        p.set(px, 2, pz, b.ladder(Direction.NORTH));
        b.coffer(px + 1, 2, pz, Direction.WEST, b.loot("orbital"));
        p.set(px - 1, 2, pz, b.alloy);
        p.set(px - 1, 3, pz, b.lamp(true));
        // the torn end and drifting pieces
        for (int i = 0; i < 2; i++) {
            int x = (int) Math.round(Math.cos(Math.toRadians(70)) * R - R), z = (int) Math.round(Math.sin(Math.toRadians(70)) * R);
            for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) if (b.chance(0.5)) p.keep(x + dx, dy, z - i);
        }
        for (int i = 0; i < 6; i++) p.set(b.pick(21) - 18, b.pick(9) - 4, b.pick(21) - 4, b.chance(0.5) ? b.bricks() : b.grate);
        p.room("field", RuinPlan.Kind.GRAVITY, (int) -R - 4, -4, -2, 3, 8, (int) R + 2, null, 0.4f);
        b.weather(-20, -3, -3, 4, 8, 18, -100);
    }

    /** The rotations a design's sub-parts are written in (helpers). */
    static Rotation rot(Direction facing) {
        return switch (facing) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }
}
