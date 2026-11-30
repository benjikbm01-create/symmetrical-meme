package com.starhaven.habitat;

import com.starhaven.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Prefabricated habitat modules. Sizes are exterior sizes in the module's local frame (X = width, Z = length, Y =
 * height); every module has a 1-block hull all round and a floor at local y = 0. Ports are 3x3 openings at local
 * y = 1..3 centred on a wall; two modules connect when a port of one faces a port of the other.
 */
public enum ModuleType {
    ROOM(9, 6, 9, 2_000, List.of(
        new Port(Direction.NORTH, 4), new Port(Direction.SOUTH, 4), new Port(Direction.WEST, 4), new Port(Direction.EAST, 4)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 10), new Cost(Items.GLASS, 4), new Cost(Items.COPPER_INGOT, 2))),
    CORRIDOR(5, 5, 7, 600, List.of(new Port(Direction.NORTH, 2), new Port(Direction.SOUTH, 2)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 4), new Cost(Items.GLASS, 2))),
    AIRLOCK(5, 5, 5, 400, List.of(new Port(Direction.NORTH, 2)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 6), new Cost(Items.GLASS, 2), new Cost(Items.COPPER_INGOT, 2))),
    OBSERVATION(9, 6, 9, 2_000, List.of(
        new Port(Direction.NORTH, 4), new Port(Direction.SOUTH, 4), new Port(Direction.WEST, 4), new Port(Direction.EAST, 4)),
        List.of(new Cost(ModItems.STRUCTURAL_PANEL, 8), new Cost(Items.GLASS, 16), new Cost(Items.COPPER_INGOT, 2)));

    /** A connection opening on the local wall facing {@code side}, centred at {@code offset} along that wall. */
    public record Port(Direction side, int offset) {}

    public record Cost(Item item, int count) {}

    public final int width;
    public final int height;
    public final int length;
    /** Oxygen this module holds when full (habitat air reserve). */
    public final int airCapacity;
    public final List<Port> ports;
    public final List<Cost> costs;

    ModuleType(int width, int height, int length, int airCapacity, List<Port> ports, List<Cost> costs) {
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

    public static ModuleType byId(String id) {
        for (ModuleType t : values()) if (t.id().equals(id)) return t;
        return ROOM;
    }
}
