package com.starhaven.habitat;

import com.starhaven.registry.ModItems;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

import static net.minecraft.core.Direction.*;

/**
 * Prefabricated habitat modules. Sizes are exterior sizes in the module's local frame (X = width, Z = length, Y =
 * height); every module has a 1-block hull all round and a floor at local y = 0 (the foundation is just a deck).
 * Ports are 3x3 openings centred on a wall; two modules connect when a port of one faces a port of the other.
 */
public enum ModuleType {
    ROOM(9, 6, 9, 2_000, null, List.of(port(NORTH, 4), port(SOUTH, 4), port(WEST, 4), port(EAST, 4)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 10), new Cost(Items.GLASS, 4), new Cost(Items.COPPER_INGOT, 2))),
    LARGE_ROOM(13, 7, 13, 4_500, "research_life_support", List.of(port(NORTH, 6), port(SOUTH, 6), port(WEST, 6), port(EAST, 6)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 18), new Cost(Items.GLASS, 8), new Cost(Items.COPPER_INGOT, 4))),
    CORRIDOR(5, 5, 7, 600, null, List.of(port(NORTH, 2), port(SOUTH, 2)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 4), new Cost(Items.GLASS, 2))),
    GLASS_CORRIDOR(5, 5, 7, 600, null, List.of(port(NORTH, 2), port(SOUTH, 2)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 3), new Cost(Items.GLASS, 10))),
    CORNER(5, 5, 5, 300, null, List.of(port(NORTH, 2), port(EAST, 2)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 3), new Cost(Items.GLASS, 1))),
    T_JUNCTION(5, 5, 5, 300, null, List.of(port(NORTH, 2), port(EAST, 2), port(WEST, 2)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 4), new Cost(Items.GLASS, 1))),
    CROSS_JUNCTION(5, 5, 5, 300, null, List.of(port(NORTH, 2), port(EAST, 2), port(SOUTH, 2), port(WEST, 2)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 4))),
    VERTICAL_CONNECTOR(5, 10, 5, 900, null, List.of(port(NORTH, 2), new Port(SOUTH, 2, 6)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 8), new Cost(Items.GLASS, 2), new Cost(Items.LADDER, 4))),
    AIRLOCK(5, 5, 5, 400, null, List.of(port(NORTH, 2)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 6), new Cost(Items.GLASS, 2), new Cost(Items.COPPER_INGOT, 2))),
    OBSERVATION(9, 6, 9, 2_000, null, List.of(port(NORTH, 4), port(SOUTH, 4), port(WEST, 4), port(EAST, 4)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 8), new Cost(Items.GLASS, 16), new Cost(Items.COPPER_INGOT, 2))),
    GREENHOUSE(9, 6, 9, 2_000, "research_life_support", List.of(port(NORTH, 4), port(SOUTH, 4), port(WEST, 4), port(EAST, 4)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 8), new Cost(Items.GLASS, 20), new Cost(Items.COPPER_INGOT, 2))),
    FOUNDATION(15, 1, 15, 0, null, List.of(),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 12))),
    /**
     * Stage 7H: a room the player built block by block and sealed with an Atmosphere Controller. Its shape is its own
     * ({@link RoomShape}, from a flood fill); it is never placed by the builder (not in the picker) and holds
     * {@link RoomShape#AIR_PER_BLOCK} O₂ per block of air. Appended: ids are saved by name.
     */
    SEALED_ROOM(1, 1, 1, 0, null, List.of(), List.of());

    private static Port port(Direction side, int offset) {
        return new Port(side, offset, 1);
    }

    /**
     * A 3x3 connection opening on the local wall facing {@code side}, centred at {@code offset} along that wall, with
     * its bottom row at local y = {@code level}.
     */
    public record Port(Direction side, int offset, int level) {}

    public record Cost(Item item, int count) {}

    public final int width;
    public final int height;
    public final int length;
    /** Oxygen this module holds when full (habitat air reserve). */
    public final int airCapacity;
    public final List<Port> ports;
    public final List<Cost> costs;
    /** Discovery/research id that unlocks this module, or null (available from the start). */
    @Nullable public final String requires;

    ModuleType(int width, int height, int length, int airCapacity, @Nullable String requires, List<Port> ports, List<Cost> costs) {
        this.requires = requires;
        this.width = width;
        this.height = height;
        this.length = length;
        this.airCapacity = airCapacity;
        this.ports = ports;
        this.costs = costs;
    }

    public String id() {
        return name().toLowerCase();
    }

    public Component displayName() {
        return Component.translatable("module.starhaven." + id());
    }

    public Component description() {
        return Component.translatable("module.starhaven." + id() + ".desc");
    }

    /** Pressurised modules hold air; the foundation is an open deck. */
    public boolean pressurised() {
        return airCapacity > 0 || this == SEALED_ROOM;
    }

    /** Placed with the Habitat Builder (every prefab module; not a hand-built sealed room). */
    public boolean buildable() {
        return this != SEALED_ROOM;
    }

    /** The prefab modules the Habitat Builder offers, in order (every type but the hand-built sealed room). */
    public static ModuleType[] buildables() {
        return java.util.Arrays.stream(values()).filter(ModuleType::buildable).toArray(ModuleType[]::new);
    }

    public static ModuleType byId(String id) {
        for (ModuleType t : values()) if (t.id().equals(id)) return t;
        return ROOM;
    }
}
