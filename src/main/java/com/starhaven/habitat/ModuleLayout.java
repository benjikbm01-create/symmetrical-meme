package com.starhaven.habitat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * What block goes where inside a module, in local coordinates, and the local<->world transform for the four rotations
 * (rotation r turns the module r quarter-turns clockwise, seen from above).
 */
public final class ModuleLayout {

    public enum Cell { AIR, FLOOR, HULL, GLASS, LIGHT, PORT, DOOR_LOWER, DOOR_UPPER, DECK, LADDER }

    private ModuleLayout() {}

    /** Cell at local (x, y, z); {@code connected[i]} opens port i. */
    public static Cell cell(ModuleType type, int x, int y, int z, boolean[] connected) {
        if (type == ModuleType.FOUNDATION) return Cell.DECK;
        int w = type.width, h = type.height, l = type.length;
        boolean edgeX = x == 0 || x == w - 1;
        boolean edgeZ = z == 0 || z == l - 1;
        boolean wall = edgeX || edgeZ;
        if (y == 0) return wall ? Cell.HULL : Cell.FLOOR;
        if (y == h - 1) {
            // The observation dome's roof edge is sloped glass; its four corners stay hull (the dome's frame).
            if (wall) return type == ModuleType.OBSERVATION && !(edgeX && edgeZ) ? Cell.GLASS : Cell.HULL;
            if (isLight(type, x, z)) return Cell.LIGHT;
            return roofGlass(type, x, z) ? Cell.GLASS : Cell.HULL;
        }
        if (!wall) {
            // The vertical connector's ladder runs up the east wall.
            if (type == ModuleType.VERTICAL_CONNECTOR && x == w - 2 && z == l / 2) return Cell.LADDER;
            return Cell.AIR;
        }
        // Ports
        for (int i = 0; i < type.ports.size(); i++) {
            ModuleType.Port port = type.ports.get(i);
            if (onWall(type, port.side(), x, z) && Math.abs(along(port.side(), x, z) - port.offset()) <= 1
                && y >= port.level() && y <= port.level() + 2) {
                if (type == ModuleType.AIRLOCK) return airlockInner(x, y);
                return connected[i] ? Cell.AIR : Cell.PORT;
            }
        }
        // Airlock outer door on the south wall.
        if (type == ModuleType.AIRLOCK && z == l - 1 && x == w / 2 && (y == 1 || y == 2)) return y == 1 ? Cell.DOOR_LOWER : Cell.DOOR_UPPER;
        if (edgeX && edgeZ) return Cell.HULL;
        return window(type, x, y, z) ? Cell.GLASS : Cell.HULL;
    }

    /** The airlock's inner wall: a door in the middle of the port, hull around it. */
    private static Cell airlockInner(int x, int y) {
        if (x == 2 && (y == 1 || y == 2)) return y == 1 ? Cell.DOOR_LOWER : Cell.DOOR_UPPER;
        return Cell.HULL;
    }

    private static boolean isLight(ModuleType type, int x, int z) {
        return switch (type) {
            // in the bays between the roof ribs (see roofRib)
            case ROOM -> (x == 4 && (z == 1 || z == 4 || z == 7)) || (z == 4 && (x == 1 || x == 7));
            case LARGE_ROOM -> ((x == 2 || x == 10) && (z == 2 || z == 10)) || (x == 6 && z == 6);
            case CORRIDOR -> x == 2 && (z == 2 || z == 4);
            case GLASS_CORRIDOR -> x == 2 && z == 3;
            case CORNER, T_JUNCTION, CROSS_JUNCTION, AIRLOCK, VERTICAL_CONNECTOR -> x == 2 && z == 2;
            case OBSERVATION -> (x == 1 || x == 7) && (z == 1 || z == 7);
            // grow lamps hang where the glass roof's bars cross (they used to sit in the walls)
            case GREENHOUSE -> (x == 2 || x == 6) && (z == 2 || z == 6);
            case FOUNDATION, SEALED_ROOM -> false;
        };
    }

    private static boolean roofGlass(ModuleType type, int x, int z) {
        return switch (type) {
            case OBSERVATION -> true;
            case GREENHOUSE, GLASS_CORRIDOR -> true;
            default -> false;
        };
    }

    private static boolean window(ModuleType type, int x, int y, int z) {
        return switch (type) {
            case ROOM -> (y == 2 || y == 3) && windowSpan(type, x, z);
            case LARGE_ROOM -> y >= 2 && y <= 4 && largeSpan(type, x, z);
            case CORRIDOR -> y == 2 && (x == 0 || x == type.width - 1) && z >= 2 && z <= 4;
            case GLASS_CORRIDOR -> x == 0 || x == type.width - 1;
            case CORNER, T_JUNCTION, CROSS_JUNCTION -> y == 2;
            case VERTICAL_CONNECTOR -> y == 5 && (x == 0 || x == type.width - 1);
            case AIRLOCK, FOUNDATION, SEALED_ROOM -> false;
            case OBSERVATION, GREENHOUSE -> y >= 1 && y <= 4;
        };
    }

    /** Room windows: a tall pane either side of each port's collar. */
    private static boolean windowSpan(ModuleType type, int x, int z) {
        int a = (x == 0 || x == type.width - 1) ? z : x;
        return a == 1 || a == 7;
    }

    /** Large room windows: a 3x3 pane either side of each port's collar. */
    private static boolean largeSpan(ModuleType type, int x, int z) {
        int a = (x == 0 || x == type.width - 1) ? z : x;
        return (a >= 1 && a <= 3) || (a >= 9 && a <= 11);
    }

    private static boolean onWall(ModuleType type, Direction side, int x, int z) {
        return switch (side) {
            case NORTH -> z == 0;
            case SOUTH -> z == type.length - 1;
            case WEST -> x == 0;
            case EAST -> x == type.width - 1;
            default -> false;
        };
    }

    private static int along(Direction side, int x, int z) {
        return side.getAxis() == Direction.Axis.Z ? x : z;
    }

    // ------------------------------------------------------------------ looks (purely visual)

    /**
     * Which hull variant a block of the layout uses. Every variant is a habitat block of the same {@link Cell} family
     * (hull, glass, light, port, floor), so breach detection, power and deconstruction treat them alike; the look only
     * picks the block and its block state. {@code facing} is a local direction (rotated with the module).
     */
    public enum Look { PLAIN, EDGE, RIB, PANEL, COLLAR, HAZARD, HATCH, BASE, FLOOR_TRIM, ROOF, CEILING_LIGHT, WINDOW, DOME }

    /** Rounded hull edges: up a corner of the walls, along the roof edge, or the roof's corner (facing = outward). */
    public enum Edge implements StringRepresentable {
        VERTICAL, ROOF, ROOF_CORNER;

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    /** What runs over a rounded edge: nothing, a structural rib, or a light strip. */
    public enum Trim implements StringRepresentable {
        PLAIN, RIB, LIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    /** A rib up a wall, across the roof (along its facing axis) or a roof crossing. */
    public enum RibMount implements StringRepresentable {
        WALL, ROOF, CROSS;

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    /** Wall panels: plain enamel, and the band just above the floor (accent stripe, air vent, service hatch). */
    public enum Panel implements StringRepresentable {
        PLAIN, STRIPE, VENT, HATCH;

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    /**
     * Position of a frame piece around an opening (port collars, airlock hazard frames), as seen in the model facing
     * north: WEST is the piece on the model's -x side of the opening.
     */
    public enum Ring implements StringRepresentable {
        TOP, BOTTOM, WEST, EAST, TOP_WEST, TOP_EAST, BOTTOM_WEST, BOTTOM_EAST;

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }

        /**
         * The piece at offset (p, dy) from the centre of a square frame of half-size r (|p| == r or |dy| == r); p > 0 is
         * towards the model's west.
         */
        static Ring of(int p, int dy, int r) {
            boolean side = Math.abs(p) == r;
            if (dy == r) return !side ? TOP : p > 0 ? TOP_WEST : TOP_EAST;
            if (dy == -r) return !side ? BOTTOM : p > 0 ? BOTTOM_WEST : BOTTOM_EAST;
            return p > 0 ? WEST : EAST;
        }
    }

    /** Roof glass: plain, a bar along the facing axis, a crossing, a diagonal bar, the dome's hub, or a sloped edge. */
    public enum Dome implements StringRepresentable {
        FLAT, BAR, CROSS, DIAGONAL, HUB, SLOPE, SLOPE_RIB, LAMP, LAMP_DIAGONAL;

        /** The lamps are the glass roofs' lights (a {@link Cell#LIGHT} position): they shine like a ceiling light. */
        public boolean lamp() {
            return this == LAMP || this == LAMP_DIAGONAL;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    /**
     * @param kind the look's shape (an Edge, RibMount, Panel, Ring or Dome), or null
     * @param bits EDGE: Trim ordinal; HATCH: part 0-8 (row * 3 + column, seen from outside); BASE: 1 corner, 2 leg spot;
     *             FLOOR_TRIM: 1 corner; WINDOW: frame sides (bit = local Direction ordinal)
     */
    public record Style(Look look, Direction facing, @Nullable Enum<?> kind, int bits) {
        public static final Style PLAIN = new Style(Look.PLAIN, Direction.NORTH, null, 0);
    }

    private static final java.util.Map<ModuleType, boolean[]> COLLARED = new java.util.concurrent.ConcurrentHashMap<>();

    /** The look of the block at local (x, y, z). Deterministic: the same module always looks the same. */
    public static Style style(ModuleType type, int x, int y, int z, boolean[] connected) {
        Cell cell = cell(type, x, y, z, connected);
        return switch (cell) {
            case FLOOR -> floorStyle(type, x, z);
            case LIGHT -> lightStyle(type, x, y, z);
            case PORT -> hatchStyle(type, x, y, z);
            case GLASS -> glassStyle(type, x, y, z);
            case HULL -> hullStyle(type, x, y, z, true);
            default -> Style.PLAIN;
        };
    }

    /** Ceiling lights; under a glass roof a lamp node in the glazing (on the dome's diagonal ribs in the observation dome). */
    private static Style lightStyle(ModuleType type, int x, int y, int z) {
        if (y != type.height - 1) return Style.PLAIN;
        if (!roofGlass(type, x, z)) return new Style(Look.CEILING_LIGHT, Direction.NORTH, null, 0);
        if (type == ModuleType.OBSERVATION) {
            int dx = x - (type.width - 1) / 2, dz = z - (type.length - 1) / 2;
            return new Style(Look.DOME, dx * dz > 0 ? Direction.NORTH : Direction.EAST, Dome.LAMP_DIAGONAL, 0);
        }
        return new Style(Look.DOME, Direction.NORTH, Dome.LAMP, 0);
    }

    private static Style hullStyle(ModuleType type, int x, int y, int z, boolean panelKind) {
        int w = type.width, h = type.height, l = type.length;
        boolean edgeX = x == 0 || x == w - 1, edgeZ = z == 0 || z == l - 1;
        if (!edgeX && !edgeZ) {
            if (y != h - 1) return Style.PLAIN;
            boolean alongZ = roofRibX(type, x), alongX = roofRibZ(type, z);
            if (alongZ && alongX) return new Style(Look.RIB, Direction.NORTH, RibMount.CROSS, 0);
            if (alongZ) return new Style(Look.RIB, Direction.NORTH, RibMount.ROOF, 0);
            if (alongX) return new Style(Look.RIB, Direction.EAST, RibMount.ROOF, 0);
            return new Style(Look.ROOF, Direction.NORTH, null, 0);
        }
        // Port collars: a raised ring around every opening whose surround is all hull.
        for (int i = 0; i < type.ports.size(); i++) {
            ModuleType.Port port = type.ports.get(i);
            if (!collared(type, i) || !onWall(type, port.side(), x, z)) continue;
            int da = along(port.side(), x, z) - port.offset(), dy = y - port.level() - 1;
            if (Math.max(Math.abs(da), Math.abs(dy)) != 2) continue;
            return new Style(Look.COLLAR, port.side(), Ring.of(towardCcw(port.side(), da), dy, 2), 0);
        }
        // The airlock's doors: a hazard-striped frame with a lamp above.
        if (type == ModuleType.AIRLOCK && edgeZ && !edgeX && y >= 1 && y <= 3) {
            Direction side = z == 0 ? Direction.NORTH : Direction.SOUTH;
            return new Style(Look.HAZARD, side, Ring.of(towardCcw(side, x - w / 2), y == 3 ? 1 : 0, 1), 0);
        }
        boolean corner = edgeX && edgeZ;
        Direction facing = corner ? cornerFacing(type, x, z) : wallSide(type, x, z);
        int a = corner ? 0 : along(facing, x, z);
        int n = wallLength(type, facing);
        if (y == 0) {
            boolean legSpot = corner || a == n / 2;
            return new Style(Look.BASE, facing, null, (corner ? 1 : 0) | (legSpot ? 2 : 0));
        }
        if (y == h - 1) {
            if (corner) return new Style(Look.EDGE, facing, Edge.ROOF_CORNER, Trim.RIB.ordinal());
            Trim trim = ribColumn(type, facing, a) ? Trim.RIB : (a % 2 == 1 ? Trim.LIGHT : Trim.PLAIN);
            return new Style(Look.EDGE, facing, Edge.ROOF, trim.ordinal());
        }
        if (corner) return new Style(Look.EDGE, facing, Edge.VERTICAL, Trim.RIB.ordinal());
        if (ribColumn(type, facing, a)) return new Style(Look.RIB, facing, RibMount.WALL, 0);
        if (y == 1) return new Style(Look.PANEL, facing, panelKind ? panel(type, facing, a) : null, 0);
        return new Style(Look.PANEL, facing, Panel.PLAIN, 0);
    }

    /** Band panels in a deliberate rhythm: a vent at the start of each run of panels, a service hatch at its end. */
    private static Panel panel(ModuleType type, Direction side, int a) {
        int lo = a, hi = a;
        while (isPanel(type, side, lo - 1)) lo--;
        while (isPanel(type, side, hi + 1)) hi++;
        if (lo == hi) return a * 2 < wallLength(type, side) - 1 ? Panel.VENT : Panel.HATCH;
        return a == lo ? Panel.VENT : a == hi ? Panel.HATCH : Panel.STRIPE;
    }

    private static boolean isPanel(ModuleType type, Direction side, int a) {
        if (a <= 0 || a >= wallLength(type, side) - 1) return false;
        int x = switch (side) { case WEST -> 0; case EAST -> type.width - 1; default -> a; };
        int z = switch (side) { case NORTH -> 0; case SOUTH -> type.length - 1; default -> a; };
        return cell(type, x, 1, z, new boolean[type.ports.size()]) == Cell.HULL && hullStyle(type, x, 1, z, false).look() == Look.PANEL;
    }

    private static Style glassStyle(ModuleType type, int x, int y, int z) {
        int w = type.width, h = type.height, l = type.length;
        boolean wall = x == 0 || x == w - 1 || z == 0 || z == l - 1;
        if (y == h - 1 && wall) {
            Direction side = wallSide(type, x, z);
            boolean rib = along(side, x, z) == (wallLength(type, side) - 1) / 2;
            return new Style(Look.DOME, side, rib ? Dome.SLOPE_RIB : Dome.SLOPE, 0);
        }
        if (y == h - 1) {
            if (type == ModuleType.OBSERVATION) {
                int dx = x - (w - 1) / 2, dz = z - (l - 1) / 2;
                if (dx == 0 && dz == 0) return new Style(Look.DOME, Direction.NORTH, Dome.HUB, 0);
                if (dx == 0) return new Style(Look.DOME, Direction.NORTH, Dome.BAR, 0);
                if (dz == 0) return new Style(Look.DOME, Direction.EAST, Dome.BAR, 0);
                if (Math.abs(dx) == Math.abs(dz)) return new Style(Look.DOME, dx * dz > 0 ? Direction.NORTH : Direction.EAST, Dome.DIAGONAL, 0);
                return new Style(Look.DOME, Direction.NORTH, Dome.FLAT, 0);
            }
            boolean alongZ = roofRibX(type, x), alongX = roofRibZ(type, z);
            if (alongZ && alongX) return new Style(Look.DOME, Direction.NORTH, Dome.CROSS, 0);
            if (alongZ) return new Style(Look.DOME, Direction.NORTH, Dome.BAR, 0);
            if (alongX) return new Style(Look.DOME, Direction.EAST, Dome.BAR, 0);
            return new Style(Look.DOME, Direction.NORTH, Dome.FLAT, 0);
        }
        // Wall windows: one framed pane per group of glass blocks (a frame wherever the next block is not wall glass).
        Direction side = wallSide(type, x, z);
        int frames = 0;
        for (Direction d : new Direction[]{Direction.UP, Direction.DOWN, side.getClockWise(), side.getCounterClockWise()}) {
            if (!wallGlass(type, x + d.getStepX(), y + d.getStepY(), z + d.getStepZ())) frames |= 1 << d.ordinal();
        }
        return new Style(Look.WINDOW, side, null, frames);
    }

    private static boolean wallGlass(ModuleType type, int x, int y, int z) {
        if (x < 0 || y < 1 || z < 0 || x >= type.width || y >= type.height - 1 || z >= type.length) return false;
        boolean wall = x == 0 || z == 0 || x == type.width - 1 || z == type.length - 1;
        return wall && cell(type, x, y, z, new boolean[type.ports.size()]) == Cell.GLASS;
    }

    private static Style hatchStyle(ModuleType type, int x, int y, int z) {
        for (ModuleType.Port port : type.ports) {
            if (!onWall(type, port.side(), x, z)) continue;
            int da = along(port.side(), x, z) - port.offset(), dy = y - port.level() - 1;
            if (Math.abs(da) > 1 || Math.abs(dy) > 1) continue;
            return new Style(Look.HATCH, port.side(), null, (1 - dy) * 3 + 1 + towardCcw(port.side(), da));
        }
        return Style.PLAIN;
    }

    /** Floor plates along the walls carry an edge trim (facing the wall; corners: the facing and its counter-clockwise). */
    private static Style floorStyle(ModuleType type, int x, int z) {
        boolean n = z == 1, s = z == type.length - 2, wst = x == 1, e = x == type.width - 2;
        if (n && wst) return new Style(Look.FLOOR_TRIM, Direction.NORTH, null, 1);
        if (n && e) return new Style(Look.FLOOR_TRIM, Direction.EAST, null, 1);
        if (s && e) return new Style(Look.FLOOR_TRIM, Direction.SOUTH, null, 1);
        if (s && wst) return new Style(Look.FLOOR_TRIM, Direction.WEST, null, 1);
        if (n) return new Style(Look.FLOOR_TRIM, Direction.NORTH, null, 0);
        if (s) return new Style(Look.FLOOR_TRIM, Direction.SOUTH, null, 0);
        if (wst) return new Style(Look.FLOOR_TRIM, Direction.WEST, null, 0);
        if (e) return new Style(Look.FLOOR_TRIM, Direction.EAST, null, 0);
        return Style.PLAIN;
    }

    /** Whether port {@code index} gets a collar: only when the whole ring around its opening is hull. */
    static boolean collared(ModuleType type, int index) {
        return COLLARED.computeIfAbsent(type, t -> {
            boolean[] out = new boolean[t.ports.size()];
            boolean[] none = new boolean[t.ports.size()];
            for (int i = 0; i < out.length; i++) {
                ModuleType.Port port = t.ports.get(i);
                boolean ok = true;
                for (int da = -2; da <= 2 && ok; da++) {
                    for (int dy = -2; dy <= 2 && ok; dy++) {
                        if (Math.max(Math.abs(da), Math.abs(dy)) != 2) continue;
                        int a = port.offset() + da, y = port.level() + 1 + dy;
                        int x = switch (port.side()) { case WEST -> 0; case EAST -> t.width - 1; default -> a; };
                        int z = switch (port.side()) { case NORTH -> 0; case SOUTH -> t.length - 1; default -> a; };
                        ok = x >= 0 && x < t.width && z >= 0 && z < t.length && y >= 0 && y < t.height
                            && cell(t, x, y, z, none) == Cell.HULL;
                    }
                }
                out[i] = ok;
            }
            return out;
        })[index];
    }

    /** A wall column that carries a structural rib: the sides of a collared port's ring, continued up to the roof. */
    private static boolean ribColumn(ModuleType type, Direction side, int a) {
        for (int i = 0; i < type.ports.size(); i++) {
            ModuleType.Port port = type.ports.get(i);
            if (port.side() == side && collared(type, i) && Math.abs(a - port.offset()) == 2) return true;
        }
        return false;
    }

    /** Roof ribs running along Z at this x: they join the rib columns of the north and south walls. */
    private static boolean roofRibX(ModuleType type, int x) {
        if (x <= 0 || x >= type.width - 1) return false;
        for (ModuleType.Port port : type.ports) {
            if (port.side().getAxis() == Direction.Axis.Z && Math.abs(x - port.offset()) == 2) return true;
        }
        return false;
    }

    private static boolean roofRibZ(ModuleType type, int z) {
        if (z <= 0 || z >= type.length - 1) return false;
        for (ModuleType.Port port : type.ports) {
            if (port.side().getAxis() == Direction.Axis.X && Math.abs(z - port.offset()) == 2) return true;
        }
        return false;
    }

    /** How far {@code da} (an offset along the wall facing {@code side}) points towards the side's counter-clockwise. */
    private static int towardCcw(Direction side, int da) {
        Direction ccw = side.getCounterClockWise();
        return side.getAxis() == Direction.Axis.Z ? da * ccw.getStepX() : da * ccw.getStepZ();
    }

    /** Outward side of a wall block that is not a corner. */
    private static Direction wallSide(ModuleType type, int x, int z) {
        if (z == 0) return Direction.NORTH;
        if (z == type.length - 1) return Direction.SOUTH;
        return x == 0 ? Direction.WEST : Direction.EAST;
    }

    /** A corner's facing: its two outward sides are the facing and the facing's counter-clockwise. */
    private static Direction cornerFacing(ModuleType type, int x, int z) {
        if (z == 0) return x == 0 ? Direction.NORTH : Direction.EAST;
        return x == 0 ? Direction.WEST : Direction.SOUTH;
    }

    private static int wallLength(ModuleType type, Direction side) {
        return side.getAxis() == Direction.Axis.Z ? type.width : type.length;
    }

    // ------------------------------------------------------------------ transforms

    /** World size along X for a rotation. */
    public static int sizeX(ModuleType type, int rotation) {
        return rotation % 2 == 0 ? type.width : type.length;
    }

    public static int sizeZ(ModuleType type, int rotation) {
        return rotation % 2 == 0 ? type.length : type.width;
    }

    public static BlockPos toWorld(ModuleType type, int rotation, BlockPos min, int x, int y, int z) {
        int w = type.width, l = type.length;
        int wx, wz;
        switch (rotation & 3) {
            case 1 -> { wx = l - 1 - z; wz = x; }
            case 2 -> { wx = w - 1 - x; wz = l - 1 - z; }
            case 3 -> { wx = z; wz = w - 1 - x; }
            default -> { wx = x; wz = z; }
        }
        return min.offset(wx, y, wz);
    }

    /** Local coordinates {x, y, z} of a world position inside the module's box (inverse of {@link #toWorld}). */
    public static int[] toLocal(ModuleType type, int rotation, BlockPos min, BlockPos pos) {
        int w = type.width, l = type.length;
        int wx = pos.getX() - min.getX(), wy = pos.getY() - min.getY(), wz = pos.getZ() - min.getZ();
        return switch (rotation & 3) {
            case 1 -> new int[]{wz, wy, l - 1 - wx};
            case 2 -> new int[]{w - 1 - wx, wy, l - 1 - wz};
            case 3 -> new int[]{w - 1 - wz, wy, wx};
            default -> new int[]{wx, wy, wz};
        };
    }

    public static Direction rotate(Direction local, int rotation) {
        if (local.getAxis() == Direction.Axis.Y) return local;
        Direction d = local;
        for (int i = 0; i < (rotation & 3); i++) d = d.getClockWise();
        return d;
    }

    /** World position of the centre block of port {@code index}'s opening (one above the port's bottom row). */
    public static BlockPos portCenter(ModuleType type, int rotation, BlockPos min, int index) {
        ModuleType.Port port = type.ports.get(index);
        int x, z;
        switch (port.side()) {
            case NORTH -> { x = port.offset(); z = 0; }
            case SOUTH -> { x = port.offset(); z = type.length - 1; }
            case WEST -> { x = 0; z = port.offset(); }
            default -> { x = type.width - 1; z = port.offset(); }
        }
        return toWorld(type, rotation, min, x, port.level() + 1, z);
    }
}
