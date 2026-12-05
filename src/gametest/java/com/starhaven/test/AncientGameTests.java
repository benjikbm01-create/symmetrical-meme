package com.starhaven.test;

import com.starhaven.automation.ExcavationRules;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientBlocks;
import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.AncientItems;
import com.starhaven.ancient.block.DecorBlocks;
import com.starhaven.ancient.block.GuardianCoreBlockEntity;
import com.starhaven.ancient.block.MechanismBlockEntity;
import com.starhaven.ancient.block.PuzzleBlocks;
import com.starhaven.ancient.block.ReliquaryBlock;
import com.starhaven.ancient.entity.AncientGuardian;
import com.starhaven.ancient.entity.BastionEngine;
import com.starhaven.ancient.entity.GyreWarden;
import com.starhaven.ancient.entity.Hollowmaw;
import com.starhaven.ancient.entity.Sentinel;
import com.starhaven.ancient.item.RelicItems;
import com.starhaven.ancient.ruin.Build;
import com.starhaven.ancient.ruin.RuinDesigns;
import com.starhaven.ancient.ruin.RuinPiece;
import com.starhaven.ancient.ruin.RuinPlan;
import com.starhaven.ancient.ruin.RuinPlans;
import com.starhaven.ancient.ruin.RuinState;
import com.starhaven.ancient.ruin.RuinStructure;
import com.starhaven.ancient.ruin.Wards;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Stage 7E GameTests: ruin designs build and place correctly; wards stop mining, building, buckets and explosions in an
 * active puzzle room or arena and lift when it is completed; no warded room can shut a player in (every standing place
 * inside has a walkable way out with every seal closed); the three puzzle kinds solve and open their seals; guardians'
 * damage lands only when their wind-up ends and a player who moves out of the marked area is not hit; fights reset when
 * everyone is gone; reliquaries give every eligible player their own share once and nothing to anyone else; loot tables
 * roll; the unique rewards follow vanilla conventions.
 */
public class AncientGameTests implements FabricGameTest {

    private static void check(boolean c, String message) {
        if (!c) throw new GameTestAssertException(message);
    }

    /** A survival player in the level, connected through an embedded channel (a fake client: tests and the encounter check). */
    public static ServerPlayer survivor(ServerLevel level, String name) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        level.getServer().getPlayerList().placeNewPlayer(c, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    /**
     * Answers the server's keep-alive for a scripted player (an embedded connection has no client to answer it, and the
     * server drops a silent connection after 30 s). Call it once a second or so.
     */
    public static void keepAlive(ServerPlayer p) {
        try {
            var c = p.connection;
            var cls = net.minecraft.server.network.ServerCommonPacketListenerImpl.class;
            var pending = cls.getDeclaredField("keepAlivePending");
            pending.setAccessible(true);
            if (!pending.getBoolean(c)) return;
            var challenge = cls.getDeclaredField("keepAliveChallenge");
            challenge.setAccessible(true);
            c.handleKeepAlive(new net.minecraft.network.protocol.common.ServerboundKeepAlivePacket(challenge.getLong(c)));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot answer the keep-alive of a scripted player", e);
        }
    }

    /**
     * Builds a design's plan at a position, places it into the level, and registers it as a real structure start in
     * every chunk it touches (start in its own chunk, references everywhere), so wards find it as they do in a world.
     */
    public static RuinPlan placeRuin(ServerLevel level, String design, String palette, BlockPos origin, long seed) {
        RuinPlan plan = RuinPlans.build(design, palette, origin, Rotation.NONE, seed);
        BoundingBox box = plan.box();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) level.getChunk(cx, cz);
        RuinPiece.place(level, plan, box, Integer.MIN_VALUE, seed);
        RuinStructure structure = (RuinStructure) level.registryAccess().registryOrThrow(Registries.STRUCTURE)
            .get(Starhaven.id("ruin_complex_moon"));
        RuinPiece piece = new RuinPiece(design, palette, origin, Rotation.NONE, seed, plan);
        ChunkPos home = new ChunkPos(origin);
        StructureStart start = new StructureStart(structure, home, 0, new PiecesContainer(List.of(piece)));
        level.getChunk(home.x, home.z).setStartForStructure(structure, start);
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++)
            for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) level.getChunk(cx, cz).addReferenceForStructure(structure, home.toLong());
        return plan;
    }

    // ================================================================== designs

    // ================================================================== automation (Stage 7G's Excavator)

    /** The Excavator never digs into a ruin: not its rooms, not natural ground inside its pieces, not after solving it. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void excavatorNeverDigsIntoARuin(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO).offset(-1400, 60, 1400);
        RuinPlan plan = placeRuin(level, "complex", "moon", origin, 13L);
        BoundingBox box = plan.box();
        // natural stone nobody placed, inside the ruin's box where the plan has nothing (ground between its rooms)
        BlockPos inside = null;
        for (BlockPos q : BlockPos.betweenClosed(box.minX() + 2, box.minY() + 2, box.minZ() + 2, box.maxX() - 2, box.maxY() - 2, box.maxZ() - 2)) {
            boolean free = true;
            for (BlockPos n : BlockPos.betweenClosed(q.offset(-2, -2, -2), q.offset(2, 2, 2)))
                if (plan.blocks().containsKey(n.asLong())) { free = false; break; }
            if (free) { inside = q.immutable(); break; }
        }
        check(inside != null, "the ruin's box has ground between its rooms");
        BlockPos outside = new BlockPos(box.maxX() + 40, inside.getY(), inside.getZ());
        for (BlockPos c : List.of(inside, outside))
            for (BlockPos n : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) level.setBlock(n, Blocks.STONE.defaultBlockState(), 3);
        check(ExcavationRules.judge(level, outside) == ExcavationRules.Verdict.DIG, "the same stone outside any ruin may be dug ("
            + ExcavationRules.judge(level, outside) + ")");
        check(ExcavationRules.judge(level, inside) == ExcavationRules.Verdict.PROTECTED, "natural stone inside a ruin is protected ("
            + ExcavationRules.judge(level, inside) + ")");
        // a room's wall and the ground one block beyond the ruin's edge
        RuinPlan.Room room = plan.rooms().stream().filter(r -> r.kind() == RuinPlan.Kind.PUZZLE).findFirst().orElseThrow();
        check(ExcavationRules.protectedAt(level, room.box().getCenter()), "a puzzle room is protected");
        check(ExcavationRules.protectedAt(level, new BlockPos(box.maxX() + AncientContent.EXCAVATION_MARGIN, inside.getY(), inside.getZ())),
            "the ground right beside the ruin is protected");
        check(!ExcavationRules.protectedAt(level, new BlockPos(box.maxX() + AncientContent.EXCAVATION_MARGIN + 1, inside.getY(), inside.getZ())),
            "ground two blocks beyond the ruin is not");
        // solving the ruin lifts its wards for players, never for the Excavator
        for (RuinPlan.Room r : plan.rooms()) RuinState.get(level).complete(Wards.key(r));
        check(!Wards.isWarded(level, room.box().getCenter()), "the solved room is no longer warded for players");
        check(ExcavationRules.judge(level, inside) == ExcavationRules.Verdict.PROTECTED, "a solved ruin is still protected from the Excavator");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void everyDesignBuildsConsistently(GameTestHelper h) {
        var server = h.getLevel().getServer();
        int designs = 0;
        for (var d : RuinDesigns.ALL.values()) {
            for (String palette : List.of("mars", "viridia", "glacius", "lunar_orbit", "neridia")) {
                RuinPlan plan = RuinPlans.build(d.id(), palette, new BlockPos(0, 80, 0), Rotation.CLOCKWISE_90, 99L);
                BoundingBox b = plan.box();
                check(plan.size() > 150, d.id() + "/" + palette + " has substance (" + plan.size() + " blocks)");
                check(b.getXSpan() <= 160 && b.getZSpan() <= 160, d.id() + " fits the structure reference range (" + b + ")");
                // every container's table exists; every mechanism and core is where its room says
                for (var e : plan.lootAt().entrySet()) {
                    check(server.reloadableRegistries().getLootTable(e.getValue()) != LootTable.EMPTY, d.id() + " loot table " + e.getValue().location());
                }
                for (RuinPlan.Room room : plan.rooms()) {
                    if (room.kind() == RuinPlan.Kind.GRAVITY) continue;
                    BlockState c = plan.at(room.controller());
                    check(c != null && (c.is(AncientBlocks.ANCIENT_MECHANISM) || c.is(AncientBlocks.GUARDIAN_CORE)),
                        d.id() + " room " + room.id() + " has its controller (" + c + ")");
                    check(plan.setupAt(room.controller()) != null, d.id() + " room " + room.id() + " controller configured");
                }
                for (var e : plan.setups().entrySet()) {
                    BlockState s = plan.at(e.getKey());
                    var tag = e.getValue();
                    if (s.is(AncientBlocks.ANCIENT_MECHANISM)) {
                        String kind = tag.getString("kind");
                        long[] parts = tag.getLongArray("parts"), seals = tag.getLongArray("seals");
                        check(parts.length >= 3, d.id() + " mechanism has its parts");
                        check(seals.length >= 3, d.id() + " mechanism has seals to open");
                        for (long l : parts) {
                            BlockState ps = plan.at(BlockPos.of(l));
                            boolean ok = switch (kind) {
                                case "dials" -> ps.is(AncientBlocks.GLYPH_DIAL);
                                case "sequence" -> ps.is(AncientBlocks.SEQUENCE_TILE);
                                default -> ps.is(AncientBlocks.POWER_SOCKET);
                            };
                            check(ok, d.id() + " " + kind + " part is the right block (" + ps + ")");
                        }
                        for (long l : seals) check(plan.at(BlockPos.of(l)).is(AncientBlocks.ANCIENT_SEAL), d.id() + " seal planned");
                        if (kind.equals("dials")) check(tag.getIntArray("targets").length == parts.length, d.id() + " dial targets");
                        if (kind.equals("power")) {
                            int cells = 0;
                            for (var le : plan.lootAt().values()) if (le.location().getPath().endsWith("cell_cradle")) cells++;
                            check(cells > parts.length, d.id() + " has more cells (" + cells + ") than sockets (" + parts.length + ")");
                        }
                    } else if (s.is(AncientBlocks.GUARDIAN_CORE)) {
                        check(!tag.getString("boss").isEmpty() && tag.getLongArray("seals").length > 0, d.id() + " core configured");
                        BlockPos rel = BlockPos.of(tag.getLong("reliquary"));
                        check(plan.at(rel) != null && plan.at(rel).is(AncientBlocks.ANCIENT_RELIQUARY), d.id() + " core's reliquary planned");
                    } else if (s.is(AncientBlocks.ANCIENT_RELIQUARY)) {
                        check(tag.contains("loot"), d.id() + " reliquary has a table");
                    }
                }
                designs++;
            }
        }
        Starhaven.LOG.info("[gametest] ancient: {} design/palette plans consistent", designs);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void smallRuinPlacesChunkByChunk(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(1, 2, 1)).offset(400, 0, 400);
        RuinPlan plan = RuinPlans.build("shrine", "mars", origin, Rotation.COUNTERCLOCKWISE_90, 7L);
        BoundingBox b = plan.box();
        int placed = 0;
        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
            for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
                level.getChunk(cx, cz);
                placed += RuinPiece.place(level, plan, new BoundingBox(cx << 4, b.minY(), cz << 4, (cx << 4) + 15, b.maxY(), (cz << 4) + 15), Integer.MIN_VALUE, 7L);
            }
        check(placed >= plan.size(), "every planned block placed (" + placed + "/" + plan.size() + ")");
        int coffers = 0;
        for (var e : plan.lootAt().entrySet()) {
            check(level.getBlockEntity(e.getKey()) instanceof net.minecraft.world.RandomizableContainer c && c.getLootTable() != null, "coffer has its table");
            coffers++;
        }
        check(coffers >= 1, "the shrine hides a coffer");
        for (var e : plan.blocks().long2ObjectEntrySet()) {
            BlockPos p = BlockPos.of(e.getLongKey());
            if (e.getValue().isAir() || e.getValue().is(Blocks.VINE)) continue;
            check(level.getBlockState(p).getBlock() == e.getValue().getBlock(), "placed as planned at " + p);
        }
        h.succeed();
    }

    // ================================================================== never shut in

    /**
     * Every standing place inside every warded room (and the rock round it) of every design reaches the outside on foot
     * — with every seal closed and every crumbling tile solid, and again with the crumbling tiles fallen.
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void wardedRoomsAlwaysHaveAWayOut(GameTestHelper h) {
        int rooms = 0, starts = 0;
        for (var d : RuinDesigns.ALL.values()) {
            for (long seed : new long[]{1L, 2L, 3L}) {
                String palette = d.mode() == RuinDesigns.Mode.ORBITAL ? "jupiter_orbit" : d.mode() == RuinDesigns.Mode.UNDERWATER ? "neridia" : "mars";
                RuinPlan plan = RuinPlans.build(d.id(), palette, BlockPos.ZERO, Rotation.NONE, seed);
                for (RuinPlan.Room room : plan.rooms()) {
                    if (room.kind() == RuinPlan.Kind.GRAVITY) continue;
                    for (boolean fallen : new boolean[]{false, true}) {
                        Walk w = new Walk(plan, d.mode(), fallen);
                        BlockPos stuck = w.firstStuck(room.box());
                        if (stuck != null) {
                            // behind a closed seal: nobody can be there before it opens (wards stop digging, seals never
                            // close again), so the way out is checked with the seals open
                            Walk open = new Walk(plan, d.mode(), fallen);
                            open.sealsOpen = true;
                            if (!w.reachableFromOutside(stuck)) stuck = open.firstStuck(room.box());
                        }
                        if (stuck != null) {
                            Set<Long> seen = new HashSet<>();
                            w.reachesOutside(stuck, seen, new HashSet<>());
                            int maxY = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE;
                            BlockPos top = null;
                            for (long l : seen) {
                                BlockPos q = BlockPos.of(l);
                                if (q.getY() > maxY) { maxY = q.getY(); top = q; }
                                minZ = Math.min(minZ, q.getZ());
                            }
                            Starhaven.LOG.error("[gametest] way-out debug {} seed {}: {} places reached, highest {}, min z {}", d.id(), seed, seen.size(), top, minZ);
                        }
                        check(stuck == null, d.id() + " seed " + seed + " room " + room.id() + (fallen ? " (tiles fallen)" : "") + ": no way out from " + stuck);
                        starts += w.starts;
                    }
                    rooms++;
                }
            }
        }
        Starhaven.LOG.info("[gametest] ancient: {} warded rooms, {} standing places, every one has a way out", rooms, starts);
        check(rooms >= 10, "rooms were checked (" + rooms + ")");
        h.succeed();
    }

    /** A walk through a plan: what a player can stand in and move between (up one block, down any, ladders, water). */
    static final class Walk {
        final RuinPlan plan;
        final RuinDesigns.Mode mode;
        final boolean fallen;
        boolean sealsOpen;
        int starts;

        Walk(RuinPlan plan, RuinDesigns.Mode mode, boolean fallen) {
            this.plan = plan;
            this.mode = mode;
            this.fallen = fallen;
        }

        /** Unplanned space: open sky above the ground, open water or space round sunken and orbital ruins, rock below. */
        boolean open(BlockPos p) {
            BlockState s = plan.at(p);
            if (s == null) return mode == RuinDesigns.Mode.ORBITAL || (mode == RuinDesigns.Mode.UNDERWATER ? p.getY() >= 0 : p.getY() >= 1);
            if (s.isAir() || s.is(Blocks.LADDER) || s.is(Blocks.WATER) || s.is(Blocks.VINE)) return true;
            if (fallen && s.is(AncientBlocks.CRUMBLING_TILES)) return true;
            if (sealsOpen && s.is(AncientBlocks.ANCIENT_SEAL)) return true;
            return s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
        }

        boolean climb(BlockPos p) {
            BlockState s = plan.at(p);
            return s != null && s.is(Blocks.LADDER) || mode == RuinDesigns.Mode.UNDERWATER || mode == RuinDesigns.Mode.ORBITAL;
        }

        boolean outside(BlockPos p) {
            return plan.at(p) == null && open(p);
        }

        boolean stand(BlockPos p) {
            return open(p) && open(p.above()) && (!open(p.below()) || climb(p) || climb(p.below()));
        }

        BlockPos firstStuck(BoundingBox room) {
            List<BlockPos> inside = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ())) {
                if (plan.at(p) != null && stand(p)) inside.add(p.immutable());
            }
            starts += inside.size();
            // one flood from outside-reachable space backwards would be faster; the rooms are small enough to walk forward
            Set<Long> good = new HashSet<>();
            for (BlockPos s : inside) {
                if (good.contains(s.asLong())) continue;
                Set<Long> seen = new HashSet<>();
                if (!reachesOutside(s, seen, good)) return s;
                good.addAll(seen);
            }
            return null;
        }

        /** Whether a place can be reached on foot from anywhere this walk can reach without passing it (seals closed). */
        boolean reachableFromOutside(BlockPos target) {
            // walk from every standing place in the plan that reaches outside, and see whether the target is met
            Set<Long> seen = new HashSet<>();
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            for (var e : plan.blocks().long2ObjectEntrySet()) {
                BlockPos p = BlockPos.of(e.getLongKey());
                if (e.getValue().isAir() && stand(p) && outside(p.above(3))) {
                    q.add(p);
                    seen.add(p.asLong());
                }
            }
            int guard = 0;
            while (!q.isEmpty() && guard++ < 2_000_000) {
                BlockPos c = q.poll();
                if (c.equals(target)) return true;
                for (BlockPos n : moves(c)) if (plan.at(n) != null && seen.add(n.asLong())) q.add(n);
            }
            return seen.contains(target.asLong());
        }

        private List<BlockPos> moves(BlockPos c) {
            List<BlockPos> next = new ArrayList<>();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = c.relative(d);
                if (open(n) && open(n.above())) {
                    BlockPos f = n;
                    int k = 0;
                    while (open(f.below()) && !climb(f) && k++ < 40 && !outside(f)) f = f.below();
                    next.add(f);
                } else if (!open(n) && open(n.above()) && open(n.above(2)) && open(c.above(2))) {
                    next.add(n.above());
                }
            }
            if (climb(c) || climb(c.above())) {
                if (open(c.above()) && open(c.above(2))) next.add(c.above());
                if (open(c.below())) next.add(c.below());
            }
            return next;
        }

        private boolean reachesOutside(BlockPos from, Set<Long> seen, Set<Long> good) {
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            q.add(from);
            seen.add(from.asLong());
            int guard = 0;
            while (!q.isEmpty() && guard++ < 400_000) {
                BlockPos c = q.poll();
                if (good.contains(c.asLong()) || outside(c)) return true;
                List<BlockPos> next = new ArrayList<>();
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos n = c.relative(d);
                    if (open(n) && open(n.above())) {
                        // walk on, or drop down to the next floor
                        BlockPos f = n;
                        int k = 0;
                        while (open(f.below()) && !climb(f) && k++ < 40 && !outside(f)) f = f.below();
                        next.add(f);
                    } else if (!open(n) && open(n.above()) && open(n.above(2)) && open(c.above(2))) {
                        next.add(n.above());   // a one-block step up
                    }
                }
                if (climb(c) || climb(c.above())) {
                    if (open(c.above()) && open(c.above(2))) next.add(c.above());
                    if (open(c.below())) next.add(c.below());
                }
                for (BlockPos n : next) if (seen.add(n.asLong())) q.add(n);
            }
            return false;
        }
    }

    // ================================================================== wards

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void wardsHoldUntilTheMechanismIsSolved(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(BlockPos.ZERO).offset(1200, 60, 1200);
        RuinPlan plan = placeRuin(level, "complex", "moon", origin, 11L);
        RuinPlan.Room room = plan.rooms().stream().filter(r -> r.kind() == RuinPlan.Kind.PUZZLE).findFirst().orElseThrow();
        ServerPlayer p = survivor(level, "ward-tester");
        try {
            BlockPos wall = null;
            for (BlockPos q : BlockPos.betweenClosed(room.box().minX(), room.box().minY(), room.box().minZ(), room.box().maxX(), room.box().maxY(), room.box().maxZ())) {
                BlockState s = level.getBlockState(q);
                if (s.is(AncientBlocks.ANCIENT_BRICKS) || s.is(AncientBlocks.CRACKED_ANCIENT_BRICKS)) {
                    wall = q.immutable();
                    break;
                }
            }
            check(wall != null, "the puzzle room has brick walls");
            check(Wards.isWarded(level, wall), "the wall is warded");
            check(Wards.isWarded(level, wall.offset(0, -Wards.SHELL, 0)) || Wards.isWarded(level, room.box().getCenter()), "the shell round the room is warded");
            p.teleportTo(level, wall.getX() + 0.5, wall.getY() + 1, wall.getZ() + 2.5, 0, 0);
            boolean broke = p.gameMode.destroyBlock(wall);
            check(!broke && !level.getBlockState(wall).isAir(), "a survival player cannot mine a warded wall");
            // building: a block item placed against the wall
            BlockPos inside = room.box().getCenter();
            while (!level.getBlockState(inside).isAir() && inside.getY() < room.box().maxY()) inside = inside.above();
            ItemStack stone = new ItemStack(Items.COBBLESTONE, 4);
            p.setItemInHand(InteractionHand.MAIN_HAND, stone);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(inside.below()), Direction.UP, inside.below(), false);
            stone.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
            check(!level.getBlockState(inside).is(Blocks.COBBLESTONE), "nothing can be built in a warded room");
            // a bucket
            ItemStack lava = new ItemStack(Items.LAVA_BUCKET);
            p.setItemInHand(InteractionHand.MAIN_HAND, lava);
            ((net.minecraft.world.item.BucketItem) Items.LAVA_BUCKET).emptyContents(p, level, inside, hit);
            check(!level.getBlockState(inside).is(Blocks.LAVA), "no liquid can be poured into a warded room");
            // an explosion right in the room
            level.explode(null, inside.getX() + 0.5, inside.getY() + 0.5, inside.getZ() + 0.5, 4.0f, Level.ExplosionInteraction.TNT);
            check(!level.getBlockState(wall).isAir(), "an explosion leaves a warded wall standing");
            // pistons
            check(!net.minecraft.world.level.block.piston.PistonBaseBlock.isPushable(level.getBlockState(wall), level, wall, Direction.UP, true, Direction.UP),
                "a piston cannot move a warded block");
            // outside the ruin nothing is warded
            check(!Wards.isWarded(level, origin.offset(60, 30, -60)), "no ward outside the ruin");
            // solve: the ward lifts for good
            MechanismBlockEntity mech = (MechanismBlockEntity) level.getBlockEntity(room.controller());
            check(mech != null, "the mechanism block entity is configured");
            mech.solve(level, p);
            check(!Wards.isWarded(level, wall), "the ward lifts when the mechanism is solved");
            check(RuinState.get(level).isComplete(Wards.key(room)), "completion is recorded");
            boolean broken = p.gameMode.destroyBlock(wall);
            check(broken && level.getBlockState(wall).isAir(), "after completion the wall can be mined as normal");
        } finally {
            level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    // ================================================================== the three puzzles

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void puzzlesSolveAndOpenTheirSeals(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(BlockPos.ZERO).offset(-1600, 60, 1600);
        ServerPlayer p = survivor(level, "puzzle-tester");
        List<MechanismBlockEntity> mechs = new ArrayList<>();
        try {
            int i = 0;
            for (long seed = 1; mechs.size() < 3 && seed < 60; seed++) {
                RuinPlan plan = RuinPlans.build("complex", "moon", base, Rotation.NONE, seed);
                String kind = null;
                for (var e : plan.setups().entrySet()) if (plan.at(e.getKey()).is(AncientBlocks.ANCIENT_MECHANISM)) kind = e.getValue().getString("kind");
                String k = kind;
                if (kind == null || mechs.stream().anyMatch(m -> m.kind().equals(k))) continue;
                BlockPos origin = base.offset(i++ * 160, 0, 0);
                RuinPlan placed = placeRuin(level, "complex", "moon", origin, seed);
                RuinPlan.Room room = placed.rooms().stream().filter(r -> r.kind() == RuinPlan.Kind.PUZZLE).findFirst().orElseThrow();
                mechs.add((MechanismBlockEntity) level.getBlockEntity(room.controller()));
            }
            check(mechs.size() == 3, "all three puzzle kinds found in complexes (" + mechs.size() + ")");
            for (MechanismBlockEntity m : mechs) {
                switch (m.kind()) {
                    case "dials" -> {
                        // a wrong dial first: not solved; then each dial turned (used) until it shows its target
                        BlockPos d0 = m.parts().get(0);
                        check(!m.solved(), "dials start unsolved");
                        for (int k = 0; k < m.parts().size(); k++) {
                            BlockPos d = m.parts().get(k);
                            int guard = 0;
                            while (level.getBlockState(d).getValue(PuzzleBlocks.Dial.SYMBOL) != m.targets()[k] && guard++ < 6) {
                                level.getBlockState(d).useWithoutItem(level, p, new BlockHitResult(Vec3.atCenterOf(d), Direction.UP, d, false));
                            }
                        }
                        check(m.solved(), "the dials solve when every dial shows the clue's glyph (" + d0 + ")");
                    }
                    case "sequence" -> {
                        int[] seq = m.sequence();
                        // one wrong step resets; then the right order solves
                        BlockPos wrong = tile(level, m, (seq[0] + 1) % 4);
                        m.stepped(level, wrong, p);
                        check(!m.solved(), "a wrong first tile does not solve");
                        for (int k = 0; k < seq.length; k++) m.stepped(level, tile(level, m, seq[k]), p);
                        check(m.solved(), "walking the tiles in the shown order solves (" + java.util.Arrays.toString(seq) + ")");
                    }
                    default -> {
                        for (BlockPos s : m.parts()) {
                            check(!m.solved(), "not solved before every socket is charged");
                            ItemStack cell = new ItemStack(AncientItems.ANCIENT_POWER_CELL);
                            p.setItemInHand(InteractionHand.MAIN_HAND, cell);
                            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(s), Direction.NORTH, s, false);
                            p.gameMode.useItemOn(p, level, cell, InteractionHand.MAIN_HAND, hit);
                            check(level.getBlockState(s).getValue(PuzzleBlocks.Socket.CHARGED), "a power cell charges the socket");
                            check(cell.isEmpty(), "the cell is used up");
                        }
                        check(m.solved(), "every socket charged solves the power puzzle");
                    }
                }
            }
        } finally {
            level.getServer().getPlayerList().remove(p);
        }
        // the seals open ring by ring within a couple of seconds of mechanism time
        for (MechanismBlockEntity m : mechs)
            for (int t = 0; t < 60; t++) MechanismBlockEntity.tick(level, m.getBlockPos(), level.getBlockState(m.getBlockPos()), m);
        h.runAfterDelay(2, () -> {
            for (MechanismBlockEntity m : mechs) {
                for (BlockPos s : m.seals()) check(!level.getBlockState(s).is(AncientBlocks.ANCIENT_SEAL), m.kind() + " seal at " + s + " opened");
                check(level.getBlockState(m.getBlockPos()).getValue(com.starhaven.ancient.block.MechanismBlock.SOLVED), "the mechanism shows it is solved");
            }
            h.succeed();
        });
    }

    private static BlockPos tile(ServerLevel level, MechanismBlockEntity m, int glyph) {
        for (BlockPos p : m.parts()) if (level.getBlockState(p).getValue(PuzzleBlocks.Tile.GLYPH) == glyph) return p;
        throw new GameTestAssertException("no tile with glyph " + glyph);
    }

    // ================================================================== guardians

    /** A flat arena floor and a guardian core configured over it (no ward: tests only the fight rules). */
    private static GuardianCoreBlockEntity arena(ServerLevel level, BlockPos c, String boss) {
        for (int x = -14; x <= 14; x++)
            for (int z = -14; z <= 14; z++) {
                level.setBlock(c.offset(x, -1, z), AncientBlocks.ANCIENT_TILES.defaultBlockState(), 2);
                for (int y = 0; y <= 8; y++) level.setBlock(c.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
            }
        BlockPos core = c.offset(0, 0, 12);
        BlockPos rel = c.offset(0, 0, 13);
        level.setBlock(core, AncientBlocks.GUARDIAN_CORE.defaultBlockState(), 3);
        level.setBlock(rel, AncientBlocks.ANCIENT_RELIQUARY.defaultBlockState(), 3);
        GuardianCoreBlockEntity be = (GuardianCoreBlockEntity) level.getBlockEntity(core);
        BoundingBox arena = new BoundingBox(c.getX() - 12, c.getY(), c.getZ() - 12, c.getX() + 12, c.getY() + 8, c.getZ() + 11);
        be.configure(GuardianCoreBlockEntity.config(boss, "", arena, c, rel, List.of(), List.of()));
        ((ReliquaryBlock.Entity) level.getBlockEntity(rel)).configure(ReliquaryBlock.Entity.config("guardian",
            Build.lootKey("reliquary_bastion"), core));
        return be;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "ancient_arena")
    public void guardianWakesResetsAndTelegraphs(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // its own batch, in the ticking area round the test (block entities and mobs only tick in ticking chunks)
        BlockPos c = h.absolutePos(BlockPos.ZERO).offset(0, 24, 0);
        level.getChunk(c);
        GuardianCoreBlockEntity core = arena(level, c, "starhaven:bastion_engine");
        ServerPlayer a = survivor(level, "fighter-a");
        ServerPlayer b = survivor(level, "fighter-b");
        a.teleportTo(level, c.getX() + 5.5, c.getY(), c.getZ() + 0.5, 0, 0);
        b.teleportTo(level, c.getX() - 6.5, c.getY(), c.getZ() + 0.5, 0, 0);
        a.setHealth(a.getMaxHealth());
        b.setHealth(b.getMaxHealth());
        long[] wokeAt = {-1};
        float[] health = new float[2];
        int[] phase = {0};
        h.onEachTick(() -> {
            long now = level.getGameTime();
            for (ServerPlayer pl : List.of(a, b)) if (!pl.isRemoved() && pl.connection != null) keepAlive(pl);
            AncientGuardian g = core.guardian(level);
            switch (phase[0]) {
                case 0 -> {
                    if (core.awakening() && wokeAt[0] < 0) wokeAt[0] = now;
                    if (g != null) {
                        check(now - wokeAt[0] >= GuardianCoreBlockEntity.AWAKEN_TICKS - 1, "the guardian rises only after the awakening");
                        check(g.scaledFor() == 2, "scaled for the two players in the arena (" + g.scaledFor() + ")");
                        check(Math.abs(g.getMaxHealth() - 300 * 1.6f) < 1, "co-op health 300 x 1.6 (" + g.getMaxHealth() + ")");
                        // telegraph: force a slam at player a, then b steps... a stays, b far away
                        g.forceAttack(BastionEngine.SLAM);
                        health[0] = a.getHealth();
                        health[1] = b.getHealth();
                        phase[0] = 1;
                    }
                }
                case 1 -> {
                    if (g == null) throw new GameTestAssertException("the guardian vanished mid-fight");
                    if (g.attack() == BastionEngine.SLAM) {
                        check(a.getHealth() == health[0], "no damage during the slam's wind-up (tick " + g.attackTicks() + ")");
                        // a player who steps out of the marked ring halfway through the wind-up is never hit
                        if (g.attackTicks() == BastionEngine.SLAM_WINDUP / 2 && g instanceof BastionEngine be && be.slamTarget() != null) {
                            Vec3 t = be.slamTarget();
                            double dx = a.getX() - t.x, dz = a.getZ() - t.z;
                            check(Math.sqrt(dx * dx + dz * dz) <= BastionEngine.SLAM_RADIUS, "the slam is aimed where player a stood");
                            a.teleportTo(level, t.x + BastionEngine.SLAM_RADIUS + 2, c.getY(), t.z, 0, 0);
                        }
                    } else {
                        check(a.getHealth() == health[0], "stepping out of the ring avoided the slam (" + a.getHealth() + " / " + health[0] + ")");
                        check(g.exposed(), "the guardian lies open after its slam");
                        phase[0] = 2;
                        // now everyone leaves: a disconnects, b walks out
                        level.getServer().getPlayerList().remove(a);
                        b.teleportTo(level, c.getX() + 40.5, c.getY() + 5, c.getZ() + 0.5, 0, 0);
                        wokeAt[0] = now;
                    }
                }
                case 2 -> {
                    if (core.state() == GuardianCoreBlockEntity.DORMANT) {
                        check(now - wokeAt[0] >= GuardianCoreBlockEntity.RESET_TICKS - 10, "reset only after " + GuardianCoreBlockEntity.RESET_TICKS
                            + " ticks with nobody in the arena (" + (now - wokeAt[0]) + ")");
                        check(g == null || !g.isAlive(), "the guardian is gone after the reset");
                        check(core.participants().isEmpty() && core.eligible().isEmpty(), "nobody earned anything from a lost fight");
                        level.getServer().getPlayerList().remove(b);
                        phase[0] = 3;
                        h.succeed();
                    }
                }
                default -> {}
            }
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "ancient_reliquary")
    public void reliquariesGiveEachEligiblePlayerOneShare(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = h.absolutePos(BlockPos.ZERO).offset(0, 24, 0);
        level.getChunk(c);
        GuardianCoreBlockEntity core = arena(level, c, "starhaven:hollowmaw");
        ServerPlayer a = survivor(level, "claim-a"), b = survivor(level, "claim-b"), late = survivor(level, "claim-late");
        try {
            for (ServerPlayer p : List.of(a, b)) p.teleportTo(level, c.getX() + 0.5, c.getY(), c.getZ() + 3.5, 0, 0);
            late.teleportTo(level, c.getX() + 60.5, c.getY(), c.getZ() + 0.5, 0, 0);
            // a won fight: the core wakes for the two fighters, its guardian rises and dies
            core.wake(level);
            for (int i = 0; i < GuardianCoreBlockEntity.AWAKEN_TICKS + 2; i++)
                GuardianCoreBlockEntity.tick(level, core.getBlockPos(), level.getBlockState(core.getBlockPos()), core);
            AncientGuardian g = core.guardian(level);
            check(g instanceof Hollowmaw, "the core raised its guardian");
            g.hurt(level.damageSources().playerAttack(a), 100000f);
            check(core.state() == GuardianCoreBlockEntity.DEFEATED, "the guardian's death defeats the core");
            check(core.isEligible(a.getUUID()) && core.isEligible(b.getUUID()) && !core.isEligible(late.getUUID()), "the two fighters are eligible, the late one is not");
            ReliquaryBlock.Entity rel = (ReliquaryBlock.Entity) level.getBlockEntity(core.reliquary());
            check(level.getBlockState(core.reliquary()).getValue(ReliquaryBlock.OPEN), "the reliquary opens on victory");
            int before = count(a);
            check(rel.claim(level, a), "player a takes a share");
            int got = count(a) - before;
            check(got >= 3, "a share holds several items (" + got + ")");
            check(a.getInventory().contains(new ItemStack(AncientItems.ENGINE_HAMMER)), "the share holds the table's unique reward");
            check(!rel.claim(level, a) && count(a) - before == got, "a second claim gives nothing (no duplication)");
            check(rel.claim(level, b), "player b still gets their own share after a took theirs");
            check(b.getInventory().contains(new ItemStack(AncientItems.ENGINE_HAMMER)), "b's share has its own unique reward");
            check(!rel.claim(level, late), "a player who did not fight gets nothing");
            check(rel.claimed().size() == 2, "two claims recorded");
            // the late player can wake the guardian again from the core (a rematch), and only then earns a share
            late.teleportTo(level, c.getX() + 0.5, c.getY(), c.getZ() + 3.5, 0, 0);
            core.use(level, late);
            check(core.state() == GuardianCoreBlockEntity.ACTIVE, "a non-eligible player in the arena can wake the guardian again");
        } finally {
            for (ServerPlayer p : List.of(a, b, late)) level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    private static int count(ServerPlayer p) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) n += s.isEmpty() ? 0 : 1;
        return n;
    }

    /** Wind-ups are long enough to react to, and every damage is delivered at the end of one. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void telegraphsAreReadable(GameTestHelper h) {
        int[] windups = {BastionEngine.SLAM_WINDUP, BastionEngine.WAVE_WINDUP, BastionEngine.SPIN_WINDUP, Hollowmaw.MARK, Hollowmaw.SPIT_WINDUP,
            Hollowmaw.LUNGE_WINDUP, GyreWarden.VOLLEY_WINDUP, GyreWarden.PULSE_WINDUP, GyreWarden.SWEEP_WINDUP, Sentinel.CHARGE};
        for (int w : windups) check(w >= 12, "every wind-up lasts at least 0.6 s (" + w + " ticks)");
        check(Hollowmaw.UNDER <= 40, "never long out of reach under the floor (" + Hollowmaw.UNDER + ")");
        check(Hollowmaw.MARK_LOCK >= 14, "a burrow's mark holds still long enough to walk off it (" + Hollowmaw.MARK_LOCK + " ticks)");
        check(BastionEngine.STUCK_TICKS >= 20 && Hollowmaw.DAZE >= 20 && GyreWarden.COOL_TICKS >= 30 && GyreWarden.OPEN_TICKS >= 20,
            "every great guardian has real openings");
        check(Sentinel.STUN >= 20, "a sentinel that misses is open long enough to punish");
        check(GuardianCoreBlockEntity.RESET_TICKS >= 100, "a short absence (a respawn walk is not counted) does not reset a fight at once");
        h.succeed();
    }

    // ================================================================== loot and rewards

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void ruinLootTablesRoll(GameTestHelper h) {
        var server = h.getLevel().getServer();
        int n = 0;
        for (var rl : server.reloadableRegistries().getKeys(Registries.LOOT_TABLE)) {
            if (!rl.getNamespace().equals(Starhaven.MOD_ID) || !rl.getPath().startsWith("chests/ruins/")) continue;
            LootTable t = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, rl));
            for (int roll = 0; roll < 5; roll++) {
                var items = t.getRandomItems(new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST));
                check(!items.isEmpty(), rl + " gives something");
            }
            n++;
        }
        check(n >= 200, "every ruin table present (" + n + ")");
        Map<String, net.minecraft.world.item.Item> unique = Map.of("reliquary_bastion", AncientItems.ENGINE_HAMMER,
            "reliquary_hollowmaw", AncientItems.HOLLOWMAW_CARAPACE, "reliquary_gyre", AncientItems.GYRE_BOW, "cell_cradle", AncientItems.ANCIENT_POWER_CELL);
        for (var e : unique.entrySet()) {
            LootTable t = server.reloadableRegistries().getLootTable(Build.lootKey(e.getKey()));
            for (int roll = 0; roll < 10; roll++) {
                var items = t.getRandomItems(new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST));
                check(items.stream().filter(s -> s.is(e.getValue())).count() == 1, e.getKey() + " always holds exactly one " + e.getValue());
            }
        }
        Starhaven.LOG.info("[gametest] ancient: {} ruin loot tables roll", n);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void relicsFollowVanillaConventions(GameTestHelper h) {
        ItemStack hammer = new ItemStack(AncientItems.ENGINE_HAMMER), carapace = new ItemStack(AncientItems.HOLLOWMAW_CARAPACE),
            bow = new ItemStack(AncientItems.GYRE_BOW), ingot = new ItemStack(AncientItems.ANCIENT_ALLOY_INGOT);
        check(hammer.is(ItemTags.AXES) && hammer.is(ItemTags.MINING_ENCHANTABLE) && hammer.is(ItemTags.SHARP_WEAPON_ENCHANTABLE), "the hammer enchants as an axe");
        check(carapace.is(ItemTags.CHEST_ARMOR) && carapace.is(ItemTags.CHEST_ARMOR_ENCHANTABLE), "the carapace enchants as a chestplate");
        check(bow.is(ItemTags.BOW_ENCHANTABLE) && bow.is(ItemTags.DURABILITY_ENCHANTABLE), "the bow enchants as a bow");
        for (ItemStack s : List.of(hammer, carapace, bow)) {
            check(s.isDamageableItem(), BuiltInRegistries.ITEM.getKey(s.getItem()) + " wears and can be mended");
            check(s.getItem().isValidRepairItem(s, ingot), BuiltInRegistries.ITEM.getKey(s.getItem()) + " mends with ancient alloy");
            check(s.getItem().getEnchantmentValue() > 0, "enchantable at a table");
        }
        check(RelicItems.GyreBow.SPEED > 1 && RelicItems.EngineHammer.QUAKE_RADIUS <= 4, "abilities are modest");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void decorBlocksTurnButNotInsideAWard(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = h.absolutePos(new BlockPos(1, 2, 1));
        level.setBlock(p, AncientBlocks.ANCIENT_GLYPH_STONE.defaultBlockState(), 3);
        ServerPlayer pl = survivor(level, "decor-tester");
        try {
            level.getBlockState(p).useWithoutItem(level, pl, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
            check(level.getBlockState(p).getValue(DecorBlocks.GlyphStone.SYMBOL) == 1, "a built glyph stone turns to its next glyph");
            check(AncientContent.SENTINEL != null && BuiltInRegistries.ENTITY_TYPE.containsKey(Starhaven.id("gyre_warden")), "entities registered");
        } finally {
            level.getServer().getPlayerList().remove(pl);
        }
        h.succeed();
    }
}
