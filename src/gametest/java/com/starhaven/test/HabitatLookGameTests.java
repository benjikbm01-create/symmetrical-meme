package com.starhaven.test;

import com.starhaven.block.HabitatGlassBlock;
import com.starhaven.block.HabitatStyleBlocks;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.HabitatTestAccess;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Stage 3.5 habitat looks: every module is built from hull variants that belong to the right family and face the right
 * way, Stage 1 worlds (plain hull blocks) keep working, and a demo base is dumped for the offline preview renderer
 * (build/gametest/habitat_preview/base.txt, read by tools/art/render_habitat_preview.py).
 */
public final class HabitatLookGameTests implements FabricGameTest {

    private static final Set<Block> OPAQUE_HULL = Set.of(ModBlocks.HABITAT_HULL, ModBlocks.HABITAT_HULL_EDGE, ModBlocks.HABITAT_RIB,
        ModBlocks.HABITAT_WALL_PANEL, ModBlocks.HABITAT_COLLAR, ModBlocks.HABITAT_HAZARD_FRAME, ModBlocks.HABITAT_BASE, ModBlocks.HABITAT_ROOF);

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void pad(ServerLevel level, BlockPos base, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                level.setBlockAndUpdate(base.offset(x, -1, z), ModBlocks.LUNAR_REGOLITH.defaultBlockState());
                for (int y = 0; y < 14; y++) if (!level.getBlockState(base.offset(x, y, z)).isAir()) level.setBlockAndUpdate(base.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void everyModuleUsesMatchingHullVariants(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(0, 0, 0)).offset(0, 60, 0);
        int i = 0;
        for (ModuleType type : ModuleType.buildables()) {
            if (type == ModuleType.FOUNDATION) continue;
            BlockPos min = base.offset((i % 4) * 18, 0, (i / 4) * 18);
            pad(level, min, -1, -1, 15, 15);
            HabitatModule m = HabitatBuilder.buildFree(level, type, i % 4, min);
            boolean[] connected = m.connectedPorts();
            for (int x = 0; x < type.width; x++) {
                for (int y = 0; y < type.height; y++) {
                    for (int z = 0; z < type.length; z++) {
                        BlockPos pos = ModuleLayout.toWorld(type, m.rotation, m.min, x, y, z);
                        BlockState s = level.getBlockState(pos);
                        ModuleLayout.Cell cell = ModuleLayout.cell(type, x, y, z, connected);
                        String at = type + " r" + m.rotation + " (" + x + "," + y + "," + z + ") " + s;
                        switch (cell) {
                            case HULL -> check(OPAQUE_HULL.contains(s.getBlock()), "hull family: " + at);
                            case GLASS -> check(s.getBlock() instanceof HabitatGlassBlock && HabitatBuilder.isHull(s), "glass family: " + at);
                            case LIGHT -> check(HabitatBuilder.isHull(s) && s.getLightEmission() == 15, "light: " + at);
                            case PORT -> check(s.is(ModBlocks.HABITAT_PORT) && s.getValue(HabitatStyleBlocks.Port.PART) < 9, "port hatch: " + at);
                            case FLOOR -> check(s.is(ModBlocks.HABITAT_FLOOR) || s.is(ModBlocks.HABITAT_FLOOR_TRIM), "floor: " + at);
                            default -> {
                            }
                        }
                        checkOrientation(level, m, pos, s, at);
                    }
                }
            }
            i++;
        }
        check(ModuleLayout.style(ModuleType.AIRLOCK, 2, 3, 4, new boolean[1]).look() == ModuleLayout.Look.HAZARD, "airlock door has a lamp frame");
        dump(level, base.offset(-2, -2, -2), base.offset(4 * 18, 12, 3 * 18), Path.of("habitat_preview", "modules.txt"));
        check(ModuleLayout.style(ModuleType.OBSERVATION, 4, 5, 4, new boolean[4]).kind() == ModuleLayout.Dome.HUB, "dome hub");
        h.succeed();
    }

    /** A port opening (capped or open) or, in the airlock, its door and hazard frame. */
    private static boolean isOpening(ServerLevel level, HabitatModule m, BlockPos pos) {
        if (!m.contains(pos)) return false;
        ModuleLayout.Cell cell = m.cell(pos);
        BlockState s = level.getBlockState(pos);
        return cell == ModuleLayout.Cell.PORT || (cell == ModuleLayout.Cell.AIR && !m.interior(pos))
            || s.is(ModBlocks.HABITAT_HAZARD_FRAME) || s.is(ModBlocks.AIRLOCK_DOOR);
    }

    /** Outward faces really face out of the module, and frame pieces sit on the right side of their opening. */
    private static void checkOrientation(ServerLevel level, HabitatModule m, BlockPos pos, BlockState s, String at) {
        if (s.is(ModBlocks.HABITAT_HULL_EDGE)) {
            Direction f = s.getValue(HabitatStyleBlocks.FACING);
            ModuleLayout.Edge shape = s.getValue(HabitatStyleBlocks.Edge.SHAPE);
            check(!m.contains(pos.relative(f)), "edge faces out: " + at);
            if (shape != ModuleLayout.Edge.ROOF) check(!m.contains(pos.relative(f.getCounterClockWise())), "corner faces out: " + at);
            if (shape != ModuleLayout.Edge.VERTICAL) check(!m.contains(pos.above()), "roof edge on top: " + at);
        }
        if (s.is(ModBlocks.HABITAT_RIB) && s.getValue(HabitatStyleBlocks.Rib.MOUNT) == ModuleLayout.RibMount.WALL
            || s.is(ModBlocks.HABITAT_WALL_PANEL) || s.is(ModBlocks.HABITAT_COLLAR) || s.is(ModBlocks.HABITAT_HAZARD_FRAME)
            || s.is(ModBlocks.HABITAT_PORT)) {
            check(!m.contains(pos.relative(s.getValue(HabitatStyleBlocks.FACING))), "faces out: " + at);
        }
        if (s.is(ModBlocks.HABITAT_BASE)) {
            Direction f = s.getValue(HabitatStyleBlocks.FACING);
            check(!m.contains(pos.relative(f)), "base faces out: " + at);
            if (s.getValue(HabitatStyleBlocks.CORNER)) check(!m.contains(pos.relative(f.getCounterClockWise())), "base corner: " + at);
        }
        if (s.is(ModBlocks.HABITAT_FLOOR_TRIM)) {
            Direction f = s.getValue(HabitatStyleBlocks.FACING);
            check(!m.interior(pos.relative(f).above()), "trim towards the wall: " + at);
            if (s.getValue(HabitatStyleBlocks.CORNER)) check(!m.interior(pos.relative(f.getCounterClockWise()).above()), "trim corner: " + at);
        }
        if (s.is(ModBlocks.HABITAT_COLLAR)) {
            Direction f = s.getValue(HabitatStyleBlocks.FACING);
            ModuleLayout.Ring part = s.getValue(HabitatStyleBlocks.Collar.PART);
            // facing north, model west (-x) is the facing's counter-clockwise: the opening lies clockwise of a WEST piece
            String name = part.getSerializedName();
            Direction horizontal = name.endsWith("west") ? f.getClockWise() : name.endsWith("east") ? f.getCounterClockWise() : null;
            Direction vertical = name.startsWith("top") ? Direction.DOWN : name.startsWith("bottom") ? Direction.UP : null;
            BlockPos opening = pos;
            if (horizontal != null) opening = opening.relative(horizontal);
            if (vertical != null) opening = opening.relative(vertical);
            check(isOpening(level, m, opening), "collar beside its opening: " + at + " -> " + m.cell(opening));
            // a corner touches the opening only diagonally: straight across from it are more collar pieces
            if (horizontal != null && vertical != null) {
                check(!isOpening(level, m, pos.relative(horizontal)) && !isOpening(level, m, pos.relative(vertical)), "collar corner: " + at);
            } else {
                Direction away = horizontal != null ? horizontal.getOpposite() : vertical.getOpposite();
                check(!isOpening(level, m, pos.relative(away)), "collar on the ring, not inside it: " + at);
            }
        }
        if (s.is(ModBlocks.HABITAT_PORT)) {
            int part = s.getValue(HabitatStyleBlocks.Port.PART);
            Direction f = s.getValue(HabitatStyleBlocks.FACING);
            // seen from outside, the texture's left column (0) is the model's east: the next column lies counter-clockwise
            if (part % 3 < 2) {
                BlockState next = m.cell(pos.relative(f.getCounterClockWise())) == ModuleLayout.Cell.PORT
                    ? level.getBlockState(pos.relative(f.getCounterClockWise())) : null;
                check(next == null || next.getValue(HabitatStyleBlocks.Port.PART) == part + 1, "hatch columns in order: " + at);
            }
        }
        if (s.is(ModBlocks.HABITAT_WINDOW)) {
            Direction.Axis axis = s.getValue(HabitatStyleBlocks.Window.AXIS);
            Direction out = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
            check(!m.contains(pos.relative(out)) || !m.contains(pos.relative(out.getOpposite())), "window across its wall: " + at);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void stageOneHullStillWorks(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos min = h.absolutePos(new BlockPos(0, 0, 0)).offset(0, 50, 0);
        pad(level, min, -1, -1, 10, 10);
        HabitatManager manager = HabitatManager.get(level);
        HabitatModule room = HabitatBuilder.buildFree(level, ModuleType.ROOM, 0, min);
        // Recreate the room as a Stage 1 world holds it: plain hull, glass, light, port and floor blocks.
        boolean[] connected = room.connectedPorts();
        for (int x = 0; x < 9; x++) {
            for (int y = 0; y < 6; y++) {
                for (int z = 0; z < 9; z++) {
                    BlockPos pos = ModuleLayout.toWorld(room.type, 0, room.min, x, y, z);
                    BlockState old = switch (ModuleLayout.cell(room.type, x, y, z, connected)) {
                        case HULL -> ModBlocks.HABITAT_HULL.defaultBlockState();
                        case GLASS -> ModBlocks.HABITAT_GLASS.defaultBlockState();
                        case LIGHT -> ModBlocks.HABITAT_LIGHT.defaultBlockState();
                        case PORT -> ModBlocks.HABITAT_PORT.defaultBlockState();
                        case FLOOR -> ModBlocks.HABITAT_FLOOR.defaultBlockState();
                        default -> null;
                    };
                    if (old != null) HabitatTestAccess.setQuietly(level, pos, old);
                }
            }
        }
        check(level.getBlockState(min).is(ModBlocks.HABITAT_HULL), "Stage 1 hull in place");
        check(level.getBlockState(ModuleLayout.portCenter(room.type, 0, room.min, 0)).getValue(HabitatStyleBlocks.Port.PART) == 9,
            "a Stage 1 port cap loads as the single-block hatch");
        check(manager.status(level, room) == HabitatManager.Status.NO_OXYGEN, "Stage 1 room is sealed: " + manager.status(level, room));
        // Damage to a Stage 1 block is still a breach, and repairing restyles the room with the new variants.
        level.setBlockAndUpdate(min.offset(0, 2, 3), Blocks.AIR.defaultBlockState());
        check(manager.status(level, room) == HabitatManager.Status.BREACH, "breach on a Stage 1 block");
        Player p = h.makeMockPlayer(GameType.CREATIVE);
        p.getAbilities().instabuild = true;
        check(HabitatBuilder.repair(level, p, room) == null, "repaired");
        check(manager.status(level, room) == HabitatManager.Status.NO_OXYGEN, "sealed again");
        check(level.getBlockState(min).is(ModBlocks.HABITAT_BASE), "restyled corner: " + level.getBlockState(min));
        check(level.getBlockState(min.offset(0, 5, 0)).is(ModBlocks.HABITAT_HULL_EDGE), "restyled roof corner");
        // A restyled block that is destroyed is a breach too.
        level.setBlockAndUpdate(min.offset(0, 3, 0), Blocks.AIR.defaultBlockState());
        check(manager.status(level, room) == HabitatManager.Status.BREACH, "breach on a rounded corner");
        check(HabitatBuilder.repair(level, p, room) == null, "repaired again");
        // Mixed old/new blocks deconstruct completely with the usual refund.
        HabitatTestAccess.setQuietly(level, min.offset(0, 4, 4), ModBlocks.HABITAT_HULL.defaultBlockState());
        p.getAbilities().instabuild = false;
        int panels = p.getInventory().countItem(ModItems.STRUCTURAL_PANEL), glass = p.getInventory().countItem(Items.GLASS);
        check(HabitatBuilder.deconstruct(level, p, room) == null, "deconstructed");
        check(p.getInventory().countItem(ModItems.STRUCTURAL_PANEL) == panels + 10 && p.getInventory().countItem(Items.GLASS) == glass + 4,
            "refund unchanged");
        for (BlockPos pos : BlockPos.betweenClosed(min, min.offset(8, 5, 8))) {
            check(!HabitatBuilder.isHull(level.getBlockState(pos)), "nothing left at " + pos);
        }
        check(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, room.box().inflate(2)).isEmpty(), "no drops");
        h.succeed();
    }

    /** Builds a small base and writes every block for tools/art/render_habitat_preview.py. Also checks connections. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void demoBaseForThePreview(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(0, 0, 0)).offset(0, 70, 0);
        pad(level, base, -30, -34, 30, 26);
        // a shallow dip under the east end shows the support struts
        for (int x = 14; x <= 30; x++) for (int z = -12; z <= 6; z++) level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.AIR.defaultBlockState());
        Player p = h.makeMockPlayer(GameType.CREATIVE);
        p.getAbilities().instabuild = true;
        HabitatManager manager = HabitatManager.get(level);
        List<HabitatModule> built = new ArrayList<>();
        HabitatModule room = HabitatBuilder.buildFree(level, ModuleType.ROOM, 0, base.offset(-4, 0, -4));
        built.add(room);
        HabitatModule lock = attach(level, p, room, Direction.SOUTH, ModuleType.AIRLOCK, 0, built);
        HabitatModule east = attach(level, p, room, Direction.EAST, ModuleType.CORRIDOR, 0, built);
        attach(level, p, east, Direction.EAST, ModuleType.OBSERVATION, 0, built);
        HabitatModule west = attach(level, p, room, Direction.WEST, ModuleType.GLASS_CORRIDOR, 0, built);
        attach(level, p, west, Direction.WEST, ModuleType.GREENHOUSE, 0, built);
        HabitatModule north = attach(level, p, room, Direction.NORTH, ModuleType.CORRIDOR, 0, built);
        attach(level, p, north, Direction.NORTH, ModuleType.LARGE_ROOM, 0, built);
        check(manager.habitat(room).size() == built.size(), "all connected: " + manager.habitat(room).size());
        check(lock.type == ModuleType.AIRLOCK, "airlock");
        // connected ports are open, and their collars meet face to face
        BlockPos joint = ModuleLayout.portCenter(room.type, room.rotation, room.min, 3);
        check(level.getBlockState(joint).isAir() && level.getBlockState(joint.east()).isAir(), "open joint");
        check(level.getBlockState(joint.above(2)).is(ModBlocks.HABITAT_COLLAR) && level.getBlockState(joint.above(2).east()).is(ModBlocks.HABITAT_COLLAR),
            "collars meet at the joint");
        boolean leg = false;
        for (HabitatModule m : built) {
            for (BlockPos pos : BlockPos.betweenClosed(m.min, m.max())) {
                BlockState s = level.getBlockState(pos);
                if (s.is(ModBlocks.HABITAT_BASE) && s.getValue(HabitatStyleBlocks.Base.LEG)) leg = true;
            }
        }
        check(leg, "struts where the ground falls away");
        dump(level, base.offset(-30, -2, -34), base.offset(30, 14, 26), Path.of("habitat_preview", "base.txt"));
        h.succeed();
    }

    private static HabitatModule attach(ServerLevel level, Player p, HabitatModule host, Direction worldSide, ModuleType type, int turn,
                                        List<HabitatModule> built) {
        int port = -1;
        for (int i = 0; i < host.type.ports.size(); i++) {
            if (ModuleLayout.rotate(host.type.ports.get(i).side(), host.rotation) == worldSide && host.link(i) < 0) port = i;
        }
        check(port >= 0, "free " + worldSide + " port on " + host.type);
        BlockPos c = ModuleLayout.portCenter(host.type, host.rotation, host.min, port);
        p.moveTo(c.getX() + 0.5, c.getY() + 14, c.getZ() + 0.5);
        HabitatBuilder.Plan plan = HabitatBuilder.plan(level, p, new BlockHitResult(Vec3.atCenterOf(c), worldSide, c, false), type, turn,
            HabitatManager.get(level).modules());
        check(plan.valid(), type + " fits on " + host.type + ": " + plan.problem());
        HabitatModule m = HabitatBuilder.build(level, p, plan);
        built.add(m);
        return m;
    }

    private static void dump(ServerLevel level, BlockPos from, BlockPos to, Path file) {
        StringBuilder out = new StringBuilder("# x y z block[state] - Starhaven habitat preview dump\n");
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            BlockState s = level.getBlockState(pos);
            if (s.isAir()) continue;
            String props = s.getValues().entrySet().stream()
                .map(e -> e.getKey().getName() + "=" + name(e.getKey(), e.getValue()))
                .collect(Collectors.joining(","));
            out.append(pos.getX() - from.getX()).append(' ').append(pos.getY() - from.getY()).append(' ').append(pos.getZ() - from.getZ())
                .append(' ').append(BuiltInRegistries.BLOCK.getKey(s.getBlock())).append('[').append(props).append("]\n");
        }
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, out);
        } catch (IOException e) {
            throw new GameTestAssertException("could not write " + file + ": " + e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String name(Property property, Comparable value) {
        return property.getName(value);
    }
}
