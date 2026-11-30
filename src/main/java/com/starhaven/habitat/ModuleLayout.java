package com.starhaven.habitat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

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
            if (wall) return Cell.HULL;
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
        if (wallLight(type, x, y, z)) return Cell.LIGHT;
        return window(type, x, y, z) ? Cell.GLASS : Cell.HULL;
    }

    /** The airlock's inner wall: a door in the middle of the port, hull around it. */
    private static Cell airlockInner(int x, int y) {
        if (x == 2 && (y == 1 || y == 2)) return y == 1 ? Cell.DOOR_LOWER : Cell.DOOR_UPPER;
        return Cell.HULL;
    }

    private static boolean isLight(ModuleType type, int x, int z) {
        return switch (type) {
            case ROOM -> (x == 2 || x == 6) && (z == 2 || z == 6);
            case LARGE_ROOM -> ((x == 3 || x == 9) && (z == 3 || z == 9)) || (x == 6 && z == 6);
            case CORRIDOR -> x == 2 && (z == 2 || z == 4);
            case GLASS_CORRIDOR -> x == 2 && z == 3;
            case CORNER, T_JUNCTION, CROSS_JUNCTION, AIRLOCK, VERTICAL_CONNECTOR -> x == 2 && z == 2;
            case OBSERVATION -> (x == 1 || x == 7) && (z == 1 || z == 7);
            case GREENHOUSE, FOUNDATION -> false;
        };
    }

    private static boolean roofGlass(ModuleType type, int x, int z) {
        return switch (type) {
            case OBSERVATION -> x >= 2 && x <= type.width - 3 && z >= 2 && z <= type.length - 3;
            case GREENHOUSE, GLASS_CORRIDOR -> true;
            default -> false;
        };
    }

    /** Greenhouse grow lights sit in the walls just under the glass roof. */
    private static boolean wallLight(ModuleType type, int x, int y, int z) {
        if (type != ModuleType.GREENHOUSE || y != type.height - 2) return false;
        int a = (x == 0 || x == type.width - 1) ? z : x;
        return a == 2 || a == 6;
    }

    private static boolean window(ModuleType type, int x, int y, int z) {
        return switch (type) {
            case ROOM -> (y == 2 || y == 3) && windowSpan(type, x, z);
            case LARGE_ROOM -> y >= 2 && y <= 4 && largeSpan(type, x, z);
            case CORRIDOR -> y == 2 && (x == 0 || x == type.width - 1) && z >= 2 && z <= 4;
            case GLASS_CORRIDOR -> x == 0 || x == type.width - 1;
            case CORNER, T_JUNCTION, CROSS_JUNCTION -> y == 2;
            case VERTICAL_CONNECTOR -> y == 5 && (x == 0 || x == type.width - 1);
            case AIRLOCK, FOUNDATION -> false;
            case OBSERVATION, GREENHOUSE -> y >= 1 && y <= 4;
        };
    }

    /** Room windows: two panes either side of each port. */
    private static boolean windowSpan(ModuleType type, int x, int z) {
        int a = (x == 0 || x == type.width - 1) ? z : x;
        return a == 1 || a == 2 || a == 6 || a == 7;
    }

    private static boolean largeSpan(ModuleType type, int x, int z) {
        int a = (x == 0 || x == type.width - 1) ? z : x;
        return (a >= 2 && a <= 4) || (a >= 8 && a <= 10);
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
