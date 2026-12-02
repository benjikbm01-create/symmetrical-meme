package com.starhaven.odyssey;

import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * STUB (workstream O-sys) — replaced at the merge by O-art's generated file ({@code tools/art/generate_odyssey.py}).
 * <p>
 * The Odyssey interior's anchors, with exactly the API of the Stage 6 contract ({@code docs/STAGE6_PLAN.md}). This stub
 * describes a plain two-deck box so the systems can be built and tested: coordinates are local to the cell origin
 * ({@code VesselRecord.cellOrigin()}), {@code x} across the ship (0 = starboard wall), {@code z} along it (0 = bow),
 * {@code y} up from the lower deck floor. Anchors are block positions that the interior build leaves as air for the
 * fit-out ({@link OdysseyInterior#FITOUT}) to fill. Floor blocks are at {@link #DECK_FLOOR_Y}; anchors standing on a
 * deck are one above.
 * <p>
 * Stub box: 48 × 16 × 112. Lower deck (floor 0): boarding hall, engineering (reactor, life support, taps) and the
 * hangar at the stern (z 80–110), open to space above. Upper deck (floor 8, z 1–78): bridge at the bow, berths, lab and
 * medical bay. Four bays, two along each hangar wall, each taking a ship up to 9 blocks wide.
 */
public final class OdysseyLayout {

    public static final int W = 48, H = 16, L = 112;
    public static final int[] DECK_FLOOR_Y = {0, 8};

    public record Anchor(int x, int y, int z, Direction facing) {}

    public record Bay(int number, Anchor port, int maxWidth, Anchor pad) {}

    public record Berth(int number, Anchor bunk, Anchor locker, Anchor plaque) {}

    public record Room(String id, int deck, int x0, int z0, int x1, int z1, int colour) {}

    /** Where you stand after boarding (feet). */
    public static final Anchor BOARDING = new Anchor(24, 1, 40, Direction.NORTH);
    public static final List<Anchor> AIRLOCKS = List.of(new Anchor(0, 1, 40, Direction.EAST), new Anchor(0, 2, 40, Direction.EAST));

    public static final Anchor HELM = new Anchor(24, 9, 4, Direction.SOUTH);
    public static final Anchor NAV_TABLE = new Anchor(24, 9, 9, Direction.SOUTH);
    public static final Anchor COMMS = new Anchor(18, 9, 7, Direction.EAST);
    public static final Anchor ENGINEERING = new Anchor(24, 1, 66, Direction.SOUTH);
    public static final Anchor LIFE_SUPPORT = new Anchor(16, 1, 66, Direction.SOUTH);
    public static final Anchor REACTOR = new Anchor(32, 1, 66, Direction.SOUTH);
    public static final Anchor LAB = new Anchor(10, 9, 66, Direction.SOUTH);
    public static final Anchor MEDICAL = new Anchor(38, 9, 66, Direction.SOUTH);

    public static final List<Anchor> POWER_TAPS = List.of(new Anchor(28, 1, 66, Direction.SOUTH), new Anchor(30, 1, 30, Direction.WEST));
    public static final List<Anchor> OXYGEN_TAPS = List.of(new Anchor(20, 1, 66, Direction.SOUTH), new Anchor(18, 1, 30, Direction.EAST));
    /** Deck-map terminals: placed by the interior build (O-art), not by the fit-out. */
    public static final List<Anchor> DECK_MAPS = List.of(new Anchor(46, 3, 44, Direction.WEST), new Anchor(46, 11, 44, Direction.WEST));
    public static final List<Anchor> STATUS_DISPLAYS = List.of(new Anchor(1, 3, 44, Direction.EAST), new Anchor(1, 11, 12, Direction.EAST));
    public static final List<Anchor> VEHICLE_PADS = List.of(new Anchor(20, 1, 107, Direction.NORTH), new Anchor(27, 1, 107, Direction.NORTH));

    public static final List<Bay> BAYS = List.of(
        new Bay(1, new Anchor(46, 1, 86, Direction.WEST), 9, new Anchor(41, 1, 86, Direction.WEST)),
        new Bay(2, new Anchor(46, 1, 99, Direction.WEST), 9, new Anchor(41, 1, 99, Direction.WEST)),
        new Bay(3, new Anchor(1, 1, 86, Direction.EAST), 9, new Anchor(6, 1, 86, Direction.EAST)),
        new Bay(4, new Anchor(1, 1, 99, Direction.EAST), 9, new Anchor(6, 1, 99, Direction.EAST)));

    public static final List<Berth> BERTHS;
    public static final List<Room> ROOMS = List.of(
        new Room("boarding_hall", 0, 1, 30, 46, 52, 0x4FD1E8),
        new Room("engineering", 0, 1, 53, 46, 78, 0xEC8D38),
        new Room("hangar", 0, 1, 80, 46, 110, 0x8D9CAA),
        new Room("bridge", 1, 1, 1, 46, 16, 0x62B9E8),
        new Room("quarters", 1, 1, 30, 46, 56, 0x6BD66B),
        new Room("lab", 1, 1, 57, 23, 78, 0x9D7CF0),
        new Room("medical", 1, 24, 57, 46, 78, 0xFF4A3D));

    static {
        List<Berth> b = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            int z = 32 + i * 6;
            b.add(new Berth(i + 1, new Anchor(2, 9, z, Direction.EAST), new Anchor(2, 9, z + 2, Direction.EAST), new Anchor(4, 9, z + 3, Direction.EAST)));
            b.add(new Berth(i + 5, new Anchor(45, 9, z, Direction.WEST), new Anchor(45, 9, z + 2, Direction.WEST), new Anchor(43, 9, z + 3, Direction.WEST)));
        }
        b.sort(java.util.Comparator.comparingInt(Berth::number));
        BERTHS = List.copyOf(b);
    }

    private OdysseyLayout() {}

    public static Optional<Room> roomAt(int x, int y, int z) {
        int deck = y >= DECK_FLOOR_Y[1] ? 1 : 0;
        for (Room r : ROOMS) if (r.deck() == deck && x >= r.x0() && x <= r.x1() && z >= r.z0() && z <= r.z1()) return Optional.of(r);
        return Optional.empty();
    }
}
