package com.starhaven.habitat;

import com.starhaven.block.HabitatStyleBlocks;
import com.starhaven.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/**
 * Placement, construction, deconstruction and repair of habitat modules. {@link #plan} is a pure function of the world
 * and the player's aim, so the client preview and the server agree on exactly what will be built.
 */
public final class HabitatBuilder {

    public static final double REACH = 16;

    /**
     * Where a module would go. {@code snapModule}/{@code snapPort} identify the existing port it connects to (-1 = free
     * standing); {@code ownPort} is the new module's port used for the connection.
     */
    public record Plan(ModuleType type, int rotation, BlockPos min, int snapModule, int snapPort, int ownPort,
                       @Nullable Component problem) {
        public boolean valid() {
            return problem == null;
        }

        public AABB box() {
            return new AABB(min.getX(), min.getY(), min.getZ(), min.getX() + ModuleLayout.sizeX(type, rotation),
                min.getY() + type.height, min.getZ() + ModuleLayout.sizeZ(type, rotation));
        }
    }

    private HabitatBuilder() {}

    // ------------------------------------------------------------------ planning

    /**
     * @param modules the modules of this dimension (server: the manager; client: a synced snapshot)
     */
    public static Plan plan(Level level, Player player, BlockHitResult hit, ModuleType type, Collection<HabitatModule> modules) {
        return plan(level, player, hit, type, 0, modules);
    }

    /**
     * @param turn the player's rotation choice (R key): extra quarter-turns for a free-standing module, or which of the
     *             new module's ports connects when snapping to a port
     */
    public static Plan plan(Level level, Player player, BlockHitResult hit, ModuleType type, int turn, Collection<HabitatModule> modules) {
        BlockPos target = hit.getBlockPos();
        HabitatModule host = null;
        for (HabitatModule m : modules) if (m.room == null && m.contains(target)) host = m;   // a hand-built room's wall is just ground here
        Plan plan;
        boolean onDeck = host != null && host.type == ModuleType.FOUNDATION;
        if (host != null && !onDeck) {
            int port = portAt(host, target);
            if (port < 0) {
                return new Plan(type, 0, target, -1, -1, -1, Component.translatable("builder.starhaven.aim_port"));
            }
            if (host.link(port) >= 0) {
                return new Plan(type, 0, target, -1, -1, -1, Component.translatable("builder.starhaven.port_used"));
            }
            if (type.ports.isEmpty()) {
                return new Plan(type, 0, target, -1, -1, -1, Component.translatable("builder.starhaven.no_ports"));
            }
            plan = snapped(type, host, port, Math.floorMod(turn, type.ports.size()));
        } else {
            int rotation = (rotationFacing(player.getDirection()) + turn) & 3;
            int sx = ModuleLayout.sizeX(type, rotation), sz = ModuleLayout.sizeZ(type, rotation);
            BlockPos floor;
            if (onDeck) floor = target.above(); // stand the module on the foundation deck
            else {
                floor = hit.getDirection() == Direction.UP ? target : target.below();
                if (!level.getBlockState(target).isSolid()) floor = target;
            }
            // The aimed block becomes the middle of the wall nearest the player; the module extends away from them,
            // so aiming at the ground in front of you never puts you inside the plan.
            Direction away = player.getDirection();
            int depth = away.getAxis() == Direction.Axis.X ? sx : sz;
            BlockPos min = new BlockPos(floor.getX() - sx / 2, floor.getY(), floor.getZ() - sz / 2).relative(away, depth / 2);
            plan = new Plan(type, rotation, min, -1, -1, -1, null);
        }
        Component problem = problem(level, player, plan, modules);
        return problem == null ? plan : new Plan(plan.type, plan.rotation, plan.min, plan.snapModule, plan.snapPort, plan.ownPort, problem);
    }

    /** Port of {@code module} whose opening contains {@code pos}, or -1. */
    public static int portAt(HabitatModule module, BlockPos pos) {
        for (int i = 0; i < module.type.ports.size(); i++) {
            BlockPos c = ModuleLayout.portCenter(module.type, module.rotation, module.min, i);
            Direction out = ModuleLayout.rotate(module.type.ports.get(i).side(), module.rotation);
            int dx = pos.getX() - c.getX(), dy = pos.getY() - c.getY(), dz = pos.getZ() - c.getZ();
            int along = out.getAxis() == Direction.Axis.X ? dz : dx;
            int across = out.getAxis() == Direction.Axis.X ? dx : dz;
            if (across == 0 && Math.abs(along) <= 1 && Math.abs(dy) <= 1) return i;
        }
        return -1;
    }

    /** A new module attached to {@code host}'s port: its own port faces back, openings line up, one block apart. */
    private static Plan snapped(ModuleType type, HabitatModule host, int hostPort, int ownPort) {
        Direction out = ModuleLayout.rotate(host.type.ports.get(hostPort).side(), host.rotation);
        BlockPos hostCenter = ModuleLayout.portCenter(host.type, host.rotation, host.min, hostPort);
        BlockPos wanted = hostCenter.relative(out);
        for (int rotation = 0; rotation < 4; rotation++) {
            Direction own = ModuleLayout.rotate(type.ports.get(ownPort).side(), rotation);
            if (own != out.getOpposite()) continue;
            BlockPos atZero = ModuleLayout.portCenter(type, rotation, BlockPos.ZERO, ownPort);
            BlockPos min = wanted.subtract(atZero);
            return new Plan(type, rotation, min, host.id, hostPort, ownPort, null);
        }
        return new Plan(type, 0, wanted, host.id, hostPort, ownPort, Component.translatable("builder.starhaven.cannot_connect"));
    }

    /** Rotation so that the module's local south wall (the airlock's outer door) faces the player. */
    public static int rotationFacing(Direction playerFacing) {
        for (int r = 0; r < 4; r++) if (ModuleLayout.rotate(Direction.SOUTH, r) == playerFacing.getOpposite()) return r;
        return 0;
    }

    @Nullable
    private static Component problem(Level level, Player player, Plan plan, Collection<HabitatModule> modules) {
        AABB box = plan.box();
        if (box.getCenter().distanceTo(player.position()) > REACH + 6) return Component.translatable("builder.starhaven.too_far");
        for (HabitatModule m : modules) {
            if (m.box().intersects(box.deflate(0.01))) return Component.translatable("builder.starhaven.overlaps");
        }
        if (!level.getEntitiesOfClass(Player.class, box).isEmpty()) return Component.translatable("builder.starhaven.someone_inside");
        if (plan.min.getY() <= level.getMinBuildHeight() || plan.min.getY() + plan.type.height >= level.getMaxBuildHeight()) {
            return Component.translatable("builder.starhaven.out_of_world");
        }
        int sx = ModuleLayout.sizeX(plan.type, plan.rotation), sz = ModuleLayout.sizeZ(plan.type, plan.rotation);
        int solid = 0, volume = 0, supported = 0;
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                BlockPos floor = plan.min.offset(x, 0, z);
                BlockState under = level.getBlockState(floor.below());
                if (under.isSolid() || level.getBlockState(floor).isSolid()) supported++;
                for (int y = 0; y < plan.type.height; y++) {
                    BlockPos pos = plan.min.offset(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (level.getBlockEntity(pos) != null || state.getDestroySpeed(level, pos) < 0) {
                        return Component.translatable("builder.starhaven.blocked_by", state.getBlock().getName());
                    }
                    if (y > 0) {
                        volume++;
                        if (!state.canBeReplaced()) solid++;
                    }
                }
            }
        }
        if (solid * 2 > volume && plan.type.height > 1) return Component.translatable("builder.starhaven.too_much_ground");
        // In orbit there is no ground to stand on: modules float where you put them.
        boolean orbit = com.starhaven.world.Planets.isOrbit(level);
        if (!orbit && plan.snapModule < 0 && supported * 4 < sx * sz) return Component.translatable("builder.starhaven.needs_ground");
        if (plan.type.requires != null && !player.getAbilities().instabuild
            && !com.starhaven.discovery.Discoveries.knows(player, plan.type.requires)) {
            return Component.translatable("builder.starhaven.needs_research", Component.translatable("research.starhaven." + plan.type.requires));
        }
        if (!player.getAbilities().instabuild) {
            for (ModuleType.Cost cost : plan.type.costs) {
                int have = player.getInventory().countItem(cost.item());
                if (have < cost.count()) {
                    return Component.translatable("builder.starhaven.missing", cost.count() - have, cost.item().getDescription());
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ building

    /** Builds a validated plan (server). Returns the new module. */
    public static HabitatModule build(ServerLevel level, Player player, Plan plan) {
        HabitatManager manager = HabitatManager.get(level);
        if (!player.getAbilities().instabuild) {
            for (ModuleType.Cost cost : plan.type.costs) take(player, cost.item(), cost.count());
        }
        HabitatModule module = manager.add(plan.type, plan.rotation, plan.min);
        HabitatModule host = plan.snapModule >= 0 ? manager.module(plan.snapModule) : null;
        if (host != null) manager.link(host, plan.snapPort, module, plan.ownPort);
        manager.editing = true;
        try {
            place(level, module);
            if (host != null) place(level, host);
        } finally {
            manager.editing = false;
        }
        BlockPos center = BlockPos.containing(module.box().getCenter());
        level.playSound(null, center, com.starhaven.registry.ModSounds.BUILD_MODULE, SoundSource.BLOCKS, 1.0f, 1.0f);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp && !com.starhaven.world.Planets.breathable(level)) {
            com.starhaven.advancement.Milestones.lifeSupport(sp, "ls_sealed");
        }
        return module;
    }

    /** Builds a module directly (no player, no cost): used when a station kit unfolds. */
    public static HabitatModule buildFree(ServerLevel level, ModuleType type, int rotation, BlockPos min) {
        HabitatManager manager = HabitatManager.get(level);
        HabitatModule module = manager.add(type, rotation, min);
        manager.editing = true;
        try {
            place(level, module);
        } finally {
            manager.editing = false;
        }
        return module;
    }

    /** Places every block of the module's layout (only changing blocks that differ). */
    static void place(ServerLevel level, HabitatModule m) {
        if (m.room != null || !m.type.buildable()) return;   // Stage 7H: hand-built rooms are the player's own blocks
        boolean[] connected = m.connectedPorts();
        for (int x = 0; x < m.type.width; x++) {
            for (int y = 0; y < m.type.height; y++) {
                for (int z = 0; z < m.type.length; z++) {
                    BlockPos pos = ModuleLayout.toWorld(m.type, m.rotation, m.min, x, y, z);
                    ModuleLayout.Cell cell = ModuleLayout.cell(m.type, x, y, z, connected);
                    BlockState have = level.getBlockState(pos);
                    BlockState want = cell == ModuleLayout.Cell.AIR ? null
                        : stateFor(level, pos, m, cell, ModuleLayout.style(m.type, x, y, z, connected), x, y, z);
                    if (cell == ModuleLayout.Cell.AIR) {
                        // Keep the player's furniture inside; only clear terrain and our own port caps.
                        if (!have.isAir() && (isHull(have) || !m.interior(pos) || have.canBeReplaced() || isTerrain(have))) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                        continue;
                    }
                    if (cell == ModuleLayout.Cell.DOOR_UPPER) continue; // placed with the lower half
                    if (cell == ModuleLayout.Cell.LADDER) continue; // second pass: ladders need their wall first
                    if (have != want) level.setBlock(pos, want, Block.UPDATE_CLIENTS);
                    if (cell == ModuleLayout.Cell.DOOR_LOWER) {
                        level.setBlock(pos.above(), want.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        for (int x = 0; x < m.type.width; x++) {
            for (int y = 0; y < m.type.height; y++) {
                for (int z = 0; z < m.type.length; z++) {
                    if (ModuleLayout.cell(m.type, x, y, z, connected) != ModuleLayout.Cell.LADDER) continue;
                    BlockPos pos = ModuleLayout.toWorld(m.type, m.rotation, m.min, x, y, z);
                    BlockState want = plainState(m, ModuleLayout.Cell.LADDER, x, y, z);
                    if (level.getBlockState(pos) != want) level.setBlock(pos, want, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static boolean isTerrain(BlockState state) {
        return !state.hasBlockEntity() && state.getBlock().defaultDestroyTime() >= 0 && !isHull(state);
    }

    /** A block placed by the builder as part of a module (any Stage 1 hull block or Stage 3.5 variant). */
    public static boolean isHull(BlockState state) {
        return ModBlocks.isHabitatPart(state);
    }

    /**
     * The block for one position of a module: the cell decides the family (hull, glass, light, port, floor), the
     * layout's style picks the variant. Base plates grow a support strut where the ground below falls away (not in
     * orbit, where modules float); that is the only part that depends on the world, and it is purely visual.
     */
    static BlockState stateFor(ServerLevel level, BlockPos pos, HabitatModule m, ModuleLayout.Cell cell, ModuleLayout.Style style,
                                int x, int y, int z) {
        Direction f = ModuleLayout.rotate(style.facing(), m.rotation);
        DirectionProperty facing = HabitatStyleBlocks.FACING;
        return switch (style.look()) {
            case PLAIN -> plainState(m, cell, x, y, z);
            case EDGE -> ModBlocks.HABITAT_HULL_EDGE.defaultBlockState().setValue(facing, f)
                .setValue(HabitatStyleBlocks.Edge.SHAPE, (ModuleLayout.Edge) style.kind())
                .setValue(HabitatStyleBlocks.Edge.TRIM, ModuleLayout.Trim.values()[style.bits()]);
            case RIB -> ModBlocks.HABITAT_RIB.defaultBlockState().setValue(facing, f)
                .setValue(HabitatStyleBlocks.Rib.MOUNT, (ModuleLayout.RibMount) style.kind());
            case PANEL -> ModBlocks.HABITAT_WALL_PANEL.defaultBlockState().setValue(facing, f)
                .setValue(HabitatStyleBlocks.Panel.KIND, (ModuleLayout.Panel) style.kind());
            case COLLAR -> ModBlocks.HABITAT_COLLAR.defaultBlockState().setValue(facing, f)
                .setValue(HabitatStyleBlocks.Collar.PART, (ModuleLayout.Ring) style.kind());
            case HAZARD -> ModBlocks.HABITAT_HAZARD_FRAME.defaultBlockState().setValue(facing, f)
                .setValue(HabitatStyleBlocks.Hazard.PART, (ModuleLayout.Ring) style.kind());
            case HATCH -> ModBlocks.HABITAT_PORT.defaultBlockState().setValue(facing, f)
                .setValue(HabitatStyleBlocks.Port.PART, style.bits());
            case BASE -> {
                boolean leg = (style.bits() & 2) != 0 && !com.starhaven.world.Planets.isOrbit(level)
                    && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
                yield ModBlocks.HABITAT_BASE.defaultBlockState().setValue(facing, f)
                    .setValue(HabitatStyleBlocks.CORNER, (style.bits() & 1) != 0).setValue(HabitatStyleBlocks.Base.LEG, leg);
            }
            case FLOOR_TRIM -> ModBlocks.HABITAT_FLOOR_TRIM.defaultBlockState().setValue(facing, f)
                .setValue(HabitatStyleBlocks.CORNER, style.bits() != 0);
            case ROOF -> ModBlocks.HABITAT_ROOF.defaultBlockState();
            case CEILING_LIGHT -> ModBlocks.HABITAT_CEILING_LIGHT.defaultBlockState();
            case WINDOW -> {
                BlockState s = ModBlocks.HABITAT_WINDOW.defaultBlockState().setValue(HabitatStyleBlocks.Window.AXIS, f.getAxis());
                for (Direction d : Direction.values()) {
                    if ((style.bits() & (1 << d.ordinal())) != 0) s = s.setValue(HabitatStyleBlocks.Window.side(ModuleLayout.rotate(d, m.rotation)), true);
                }
                yield s;
            }
            case DOME -> ModBlocks.HABITAT_DOME_GLASS.defaultBlockState().setValue(facing, f)
                .setValue(HabitatStyleBlocks.Dome.SHAPE, (ModuleLayout.Dome) style.kind());
        };
    }

    private static BlockState plainState(HabitatModule m, ModuleLayout.Cell cell, int x, int y, int z) {
        return switch (cell) {
            case FLOOR -> ModBlocks.HABITAT_FLOOR.defaultBlockState();
            case HULL -> ModBlocks.HABITAT_HULL.defaultBlockState();
            case GLASS -> ModBlocks.HABITAT_GLASS.defaultBlockState();
            case LIGHT -> ModBlocks.HABITAT_LIGHT.defaultBlockState();
            case PORT -> ModBlocks.HABITAT_PORT.defaultBlockState();
            case DOOR_LOWER, DOOR_UPPER -> {
                Direction local = z == 0 ? Direction.NORTH : Direction.SOUTH;
                yield ModBlocks.AIRLOCK_DOOR.defaultBlockState()
                    .setValue(DoorBlock.FACING, ModuleLayout.rotate(local, m.rotation))
                    .setValue(DoorBlock.HALF, cell == ModuleLayout.Cell.DOOR_LOWER ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            case DECK -> ModBlocks.DECK_PLATING.defaultBlockState();
            case LADDER -> Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING,
                ModuleLayout.rotate(Direction.WEST, m.rotation));
            case AIR -> Blocks.AIR.defaultBlockState();
        };
    }

    // ------------------------------------------------------------------ deconstruction and repair

    /** Removes a module and refunds its materials. Returns a problem, or null on success. */
    @Nullable
    public static Component deconstruct(ServerLevel level, Player player, HabitatModule m) {
        if (m.room != null) return Component.translatable("builder.starhaven.hand_built");
        if (m.locked) return Component.translatable("builder.starhaven.core_locked");
        if (!level.getEntitiesOfClass(Player.class, m.box()).isEmpty()) return Component.translatable("builder.starhaven.someone_inside");
        HabitatManager manager = HabitatManager.get(level);
        List<HabitatModule> neighbours = new java.util.ArrayList<>();
        for (int link : m.links) if (link >= 0 && manager.module(link) != null) neighbours.add(manager.module(link));
        manager.editing = true;
        try {
            for (int x = 0; x < m.type.width; x++) {
                for (int y = 0; y < m.type.height; y++) {
                    for (int z = 0; z < m.type.length; z++) {
                        BlockPos pos = ModuleLayout.toWorld(m.type, m.rotation, m.min, x, y, z);
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir()) continue;
                        boolean modulePart = isHull(state) || (state.is(Blocks.LADDER) && m.cell(pos) == ModuleLayout.Cell.LADDER);
                        if (modulePart) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        else level.destroyBlock(pos, true, player); // the player's own things inside drop as items
                    }
                }
            }
            manager.remove(m);
            for (HabitatModule n : neighbours) place(level, n); // their ports are capped again
        } finally {
            manager.editing = false;
        }
        for (ModuleType.Cost cost : m.type.costs) {
            player.getInventory().placeItemBackInInventory(new ItemStack(cost.item(), cost.count()));
        }
        level.playSound(null, BlockPos.containing(m.box().getCenter()), com.starhaven.registry.ModSounds.DISMANTLE_MODULE, SoundSource.BLOCKS, 1.0f, 1.0f);
        return null;
    }

    /** Restores missing hull blocks of a breached module (1 Structural Panel). */
    @Nullable
    public static Component repair(ServerLevel level, Player player, HabitatModule m) {
        if (m.room != null) return Component.translatable("builder.starhaven.hand_built");
        if (!m.breached()) return Component.translatable("builder.starhaven.intact").withStyle(ChatFormatting.GREEN);
        if (!player.getAbilities().instabuild) {
            if (player.getInventory().countItem(com.starhaven.registry.ModItems.STRUCTURAL_PANEL) < 1) {
                return Component.translatable("builder.starhaven.missing", 1, com.starhaven.registry.ModItems.STRUCTURAL_PANEL.getDescription());
            }
            take(player, com.starhaven.registry.ModItems.STRUCTURAL_PANEL, 1);
        }
        HabitatManager manager = HabitatManager.get(level);
        manager.editing = true;
        try {
            place(level, m);
        } finally {
            manager.editing = false;
        }
        manager.repaired(m);
        level.playSound(null, BlockPos.containing(m.box().getCenter()), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.8f);
        return null;
    }

    private static void take(Player player, net.minecraft.world.item.Item item, int count) {
        int left = count;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int t = Math.min(left, s.getCount());
                s.shrink(t);
                left -= t;
            }
        }
    }
}
