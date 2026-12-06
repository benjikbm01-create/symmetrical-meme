package com.starhaven.ancient.ruin;

import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientBlocks;
import com.starhaven.ancient.block.CofferBlock;
import com.starhaven.ancient.block.DecorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.function.Supplier;

/**
 * The toolkit the ruin designs are written with: the ancient architecture's vocabulary (worn brick walls on a stone
 * plinth, fluted pillars with alloy capitals, tiled floors with alloy inlays, glyph friezes, lamp niches, coffers),
 * frames to write a room once and turn it to face any way, and the weathering pass that lets the world's environment
 * finish the ruin (cracks, fallen stones, drifts, growth, ice). Local frame: x right, y up, z forward; y = 0 is the
 * ground the ruin stands on.
 */
public final class Build {

    public final RuinPlan p;
    public final Palette pal;
    public final RuinDesigns.Design design;
    public final String world;
    public final RandomSource r;

    public final BlockState stone = AncientBlocks.ANCIENT_STONE.defaultBlockState();
    public final BlockState brick = AncientBlocks.ANCIENT_BRICKS.defaultBlockState();
    public final BlockState cracked = AncientBlocks.CRACKED_ANCIENT_BRICKS.defaultBlockState();
    public final BlockState tiles = AncientBlocks.ANCIENT_TILES.defaultBlockState();
    public final BlockState alloy = AncientBlocks.ANCIENT_ALLOY_BLOCK.defaultBlockState();
    public final BlockState grate = AncientBlocks.ANCIENT_ALLOY_GRATE.defaultBlockState();
    public final BlockState pillar = AncientBlocks.ANCIENT_PILLAR.defaultBlockState();
    public final BlockState air = Blocks.AIR.defaultBlockState();

    public Build(RuinPlan p, Palette pal, RuinDesigns.Design design) {
        this(p, pal, design, pal.id());
    }

    public Build(RuinPlan p, Palette pal, RuinDesigns.Design design, String world) {
        this.p = p;
        this.pal = pal;
        this.design = design;
        this.world = world;
        this.r = p.random;
    }

    // ------------------------------------------------------------------ the vocabulary

    /** A wall brick, worn as the world wears it. */
    public BlockState bricks() {
        return r.nextFloat() < pal.erosion() * 0.45f ? cracked : brick;
    }

    public BlockState glyph(int symbol) {
        return AncientBlocks.ANCIENT_GLYPH_STONE.defaultBlockState().setValue(DecorBlocks.GlyphStone.SYMBOL, symbol);
    }

    public BlockState glyph() {
        return glyph(r.nextInt(6));
    }

    public BlockState lamp(boolean lit) {
        return AncientBlocks.ANCIENT_LAMP.defaultBlockState().setValue(DecorBlocks.Lamp.LIT, lit);
    }

    /** A lamp found in the ruin: most are dead, a few (more on the dark worlds) still burn. */
    public BlockState oldLamp() {
        return lamp(r.nextFloat() < pal.litLamps());
    }

    public BlockState conduit(boolean on) {
        return AncientBlocks.ANCIENT_CONDUIT.defaultBlockState().setValue(DecorBlocks.Conduit.POWERED, on);
    }

    public BlockState marker(int n) {
        return AncientBlocks.ANCIENT_MARKER.defaultBlockState().setValue(DecorBlocks.Marker.COUNT, n);
    }

    public BlockState stairs(Block b, Direction facing, Half half) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
    }

    public BlockState brickStairs(Direction facing, boolean top) {
        return stairs(AncientBlocks.ANCIENT_BRICK_STAIRS, facing, top ? Half.TOP : Half.BOTTOM);
    }

    public BlockState stoneStairs(Direction facing, boolean top) {
        return stairs(AncientBlocks.ANCIENT_STONE_STAIRS, facing, top ? Half.TOP : Half.BOTTOM);
    }

    public BlockState slab(boolean top) {
        return AncientBlocks.ANCIENT_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    public BlockState stoneSlab(boolean top) {
        return AncientBlocks.ANCIENT_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    public BlockState pillar(Direction.Axis axis) {
        return pillar.setValue(BlockStateProperties.AXIS, axis);
    }

    public BlockState wall() {
        return AncientBlocks.ANCIENT_BRICK_WALL.defaultBlockState();
    }

    public BlockState ladder(Direction facing) {
        return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
    }

    public BlockState cofferState(Direction facing) {
        return AncientBlocks.ANCIENT_COFFER.defaultBlockState().setValue(CofferBlock.FACING, facing);
    }

    /** {@code starhaven:chests/ruins/<name>}. */
    public static ResourceKey<LootTable> lootKey(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/ruins/" + name));
    }

    /** This world's table of a tier ({@code chests/ruins/<tier>_<world>}). */
    public ResourceKey<LootTable> loot(String tier) {
        return lootKey(tier + "_" + world);
    }

    public int between(int lo, int hi) {
        return lo + r.nextInt(hi - lo + 1);
    }

    public void foundation(int x, int y, int z, BlockState s) {
        p.foundation(x, y, z, s);
    }

    public int pick(int n) {
        return r.nextInt(n);
    }

    public boolean chance(double c) {
        return r.nextDouble() < c;
    }

    // ------------------------------------------------------------------ shapes in the plan's own frame

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Supplier<BlockState> s) {
        p.fill(x0, y0, z0, x1, y1, z1, s);
    }

    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        p.fill(x0, y0, z0, x1, y1, z1, s);
    }

    /** Whether (x, z) lies inside an octagon of half-width {@code r} (corners cut at 45°). */
    public static boolean oct(double x, double z, double r) {
        return Math.abs(x) <= r && Math.abs(z) <= r && Math.abs(x) + Math.abs(z) <= r * 1.42;
    }

    /** On the rim of an octagon of half-width r (inside r, not inside r - 1). */
    public static boolean octRim(double x, double z, double r) {
        return oct(x, z, r) && !oct(x, z, r - 1);
    }

    /** A pillar from y0 to y1: stone base, fluted shaft, alloy capital. */
    public void column(int x, int y0, int y1, int z) {
        p.set(x, y0, z, stone);
        for (int y = y0 + 1; y < y1; y++) p.set(x, y, z, pillar(Direction.Axis.Y));
        if (y1 > y0) p.set(x, y1, z, alloy);
    }

    /** A broken pillar: base and a stump of the shaft, the top chipped to a slab. */
    public void stump(int x, int y0, int h, int z) {
        p.set(x, y0, z, stone);
        for (int y = y0 + 1; y <= y0 + h; y++) p.set(x, y, z, pillar(Direction.Axis.Y));
        if (h > 0 && chance(0.5)) p.set(x, y0 + h + 1, z, stoneSlab(false));
    }

    /** A fallen pillar lying along {@code dir}, broken in two. */
    public void fallen(int x, int y, int z, Direction dir, int len) {
        Direction.Axis axis = dir.getAxis();
        int gap = 1 + pick(Math.max(1, len - 2));
        for (int i = 0; i < len + 1; i++) {
            if (i == gap) continue;
            int px = x + dir.getStepX() * i, pz = z + dir.getStepZ() * i;
            if (!p.solid(px, y, pz)) p.set(px, y, pz, i == len ? alloy : pillar(axis));
            p.foundation(px, y, pz, pal.groundState());
        }
    }

    /** A low heap of fallen stone round (x, y, z): cracked bricks, stone, slabs and the world's own ground. */
    public void rubble(int x, int y, int z, int radius) {
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > radius + 0.3 || p.solid(x + dx, y, z + dz)) continue;
                double h = (radius - d) * 0.8 + r.nextDouble() * 0.7;
                int top = (int) Math.floor(h);
                for (int k = 0; k < top; k++) if (!p.solid(x + dx, y + k, z + dz)) p.set(x + dx, y + k, z + dz, rubbleBlock());
                if (h - top > 0.5 && !p.solid(x + dx, y + top, z + dz)) p.set(x + dx, y + top, z + dz, chance(0.5) ? slab(false) : stoneSlab(false));
                p.foundation(x + dx, y, z + dz, pal.groundState());
            }
    }

    public BlockState rubbleBlock() {
        int k = pick(5);
        return k == 0 ? stone : k == 1 ? pal.groundState() : cracked;
    }

    /** A wall-mounted vine (or the world's hanging growth) at an air cell, holding onto the wall on {@code toWall}. */
    public void vine(int x, int y, int z, Direction toWall) {
        BlockState h = pal.hangingState();
        if (h == null || !h.is(Blocks.VINE)) return;
        var prop = VineBlock.PROPERTY_BY_DIRECTION.get(toWall);
        if (prop != null) p.set(x, y, z, h.setValue(prop, true));
    }

    public void sentinel(int x, int y, int z) {
        p.spawn("starhaven:ancient_sentinel", x, y, z);
    }

    public void coffer(int x, int y, int z, Direction facing, ResourceKey<LootTable> table) {
        p.container(x, y, z, cofferState(facing), table);
    }

    /** Foundations under every planned solid block of one layer in a box (no ruin floats over a dip). */
    public void foundations(int x0, int y, int z0, int x1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++)
                if (p.solid(x, y, z)) p.foundation(x, y, z, pal.rockState());
    }

    // ------------------------------------------------------------------ weathering (the world finishes the ruin)

    /**
     * Weathers the planned blocks in a box (local coordinates): exposed tops crack or fall (by the world's erosion),
     * growth spreads over them, vines hang from walls, drifts pile on floors and against walls, ice creeps into low
     * interiors. Containers, mechanisms and seals are never touched; nothing is added outside the box.
     */
    public void weather(int x0, int y0, int z0, int x1, int y1, int z1, int groundY) {
        float e = pal.erosion();
        BlockState growth = pal.growthState(), drift = pal.driftState(), ice = pal.iceState();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int y = y1; y >= y0; y--) {
                    BlockState s = p.get(x, y, z);
                    boolean planned = p.has(x, y, z);
                    if (planned && !s.isAir() && !fixed(s)) {
                        boolean topOpen = !p.solid(x, y + 1, z);
                        if (topOpen && y > groundY) {
                            if (s.is(AncientBlocks.ANCIENT_BRICKS) && chance(e * 0.3)) p.set(x, y, z, cracked);
                            if (growth != null && chance(e * 0.45) && (s.is(AncientBlocks.ANCIENT_BRICKS) || s.is(AncientBlocks.ANCIENT_STONE)
                                || s.is(AncientBlocks.ANCIENT_TILES) || s.is(AncientBlocks.CRACKED_ANCIENT_BRICKS))) p.set(x, y, z, growth);
                        }
                        // vines on walls facing open air
                        if (pal.hangingState() != null && y > groundY + 1 && chance(e * 0.12)) {
                            for (Direction d : Direction.Plane.HORIZONTAL) {
                                int ax = x + d.getStepX(), az = z + d.getStepZ();
                                if (p.has(ax, y, az) && p.get(ax, y, az).isAir() || !p.has(ax, y, az) && y > groundY + 2) {
                                    for (int k = 0; k < 1 + pick(3); k++) {
                                        if (p.solid(ax, y - k, az) || y - k <= groundY) break;
                                        vine(ax, y - k, az, d.getOpposite());
                                    }
                                    break;
                                }
                            }
                        }
                    } else if (planned && s.isAir()) {
                        boolean floor = p.solid(x, y - 1, z) && !fixed(p.get(x, y - 1, z));
                        if (floor && drift != null && y <= groundY + 1 && chance(0.12 + e * 0.25)) p.set(x, y, z, drift);
                        else if (floor && ice != null && y < groundY - 1 && chance(0.2)) p.set(x, y, z, ice);
                    }
                }
    }

    /** Blocks the weathering never touches (anything with a job). */
    static boolean fixed(BlockState s) {
        return s.is(AncientBlocks.ANCIENT_COFFER) || s.is(AncientBlocks.ANCIENT_SEAL) || s.is(AncientBlocks.GLYPH_DIAL)
            || s.is(AncientBlocks.POWER_SOCKET) || s.is(AncientBlocks.SEQUENCE_TILE) || s.is(AncientBlocks.ANCIENT_MECHANISM)
            || s.is(AncientBlocks.GUARDIAN_CORE) || s.is(AncientBlocks.ANCIENT_RELIQUARY) || s.is(AncientBlocks.VENT_TRAP)
            || s.is(AncientBlocks.CRUMBLING_TILES) || s.is(AncientBlocks.ANCIENT_MARKER) || s.is(AncientBlocks.ANCIENT_GLYPH_STONE)
            || s.is(Blocks.LADDER) || s.is(AncientBlocks.ANCIENT_LAMP) || s.is(AncientBlocks.ANCIENT_CONDUIT);
    }

    /** Knocks blocks off above a sloping plane: a collapsed side ({@code dx, dz} the direction it fell toward). */
    public int collapse(int x0, int y0, int z0, int x1, int y1, int z1, int dx, int dz, double base, double slope) {
        int n = 0;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int y = y0; y <= y1; y++) {
                    double cut = base - (x * dx + z * dz) * slope + (r.nextDouble() - 0.5) * 1.6;
                    if (y > cut && p.solid(x, y, z) && !fixed(p.get(x, y, z))) {
                        p.keep(x, y, z);
                        n++;
                    }
                }
        return n;
    }

    // ------------------------------------------------------------------ frames: a room written once, turned any way

    public Frame frame(int cx, int cy, int cz, Rotation rot) {
        return new Frame(cx, cy, cz, rot);
    }

    /** A turned frame: (u, v, w) = right, up, forward; written as if facing south (+z). */
    public final class Frame {
        public final int cx, cy, cz;
        public final Rotation rot;

        Frame(int cx, int cy, int cz, Rotation rot) {
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.rot = rot;
        }

        public int x(int u, int w) {
            return cx + new BlockPos(u, 0, w).rotate(rot).getX();
        }

        public int z(int u, int w) {
            return cz + new BlockPos(u, 0, w).rotate(rot).getZ();
        }

        public Direction dir(Direction local) {
            return local.getAxis().isVertical() ? local : rot.rotate(local);
        }

        public void set(int u, int v, int w, BlockState s) {
            if (s == null) return;
            p.set(x(u, w), cy + v, z(u, w), s.rotate(rot));
        }

        public void air(int u, int v, int w) {
            p.air(x(u, w), cy + v, z(u, w));
        }

        public boolean solid(int u, int v, int w) {
            return p.solid(x(u, w), cy + v, z(u, w));
        }

        public void fill(int u0, int v0, int w0, int u1, int v1, int w1, Supplier<BlockState> s) {
            for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++)
                for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++)
                    for (int w = Math.min(w0, w1); w <= Math.max(w0, w1); w++) set(u, v, w, s.get());
        }

        public void fill(int u0, int v0, int w0, int u1, int v1, int w1, BlockState s) {
            fill(u0, v0, w0, u1, v1, w1, () -> s);
        }

        public void carve(int u0, int v0, int w0, int u1, int v1, int w1) {
            fill(u0, v0, w0, u1, v1, w1, air);
        }

        /** World position of a frame cell (for mechanism and core configurations). */
        public BlockPos world(int u, int v, int w) {
            return p.world(x(u, w), cy + v, z(u, w));
        }

        public void coffer(int u, int v, int w, Direction facing, ResourceKey<LootTable> table) {
            p.container(x(u, w), cy + v, z(u, w), cofferState(facing).rotate(rot), table);
        }

        public void setup(int u, int v, int w, net.minecraft.nbt.CompoundTag tag) {
            p.setup(x(u, w), cy + v, z(u, w), tag);
        }

        public void sentinel(int u, int v, int w) {
            p.spawn("starhaven:ancient_sentinel", x(u, w), cy + v, z(u, w));
        }

        /** A room of the plan from two frame corners. */
        public void room(String id, RuinPlan.Kind kind, int u0, int v0, int w0, int u1, int v1, int w1, int[] controller, float gravity) {
            int[] c = controller == null ? null : new int[]{x(controller[0], controller[2]), cy + controller[1], z(controller[0], controller[2])};
            p.room(id, kind, x(u0, w0), cy + v0, z(u0, w0), x(u1, w1), cy + v1, z(u1, w1), c, gravity);
        }

        /**
         * A room shell: walls of worn brick on a stone plinth course, a tiled floor, a stone ceiling; the inside carved
         * out. Interior u in [-hw, hw], v in [0, h-1], w in [w0, w1]; the shell one block outside that.
         */
        public void shell(int hw, int h, int w0, int w1) {
            for (int u = -hw - 1; u <= hw + 1; u++)
                for (int w = w0 - 1; w <= w1 + 1; w++)
                    for (int v = -1; v <= h; v++) {
                        boolean edge = u == -hw - 1 || u == hw + 1 || w == w0 - 1 || w == w1 + 1;
                        if (v == -1) set(u, v, w, edge ? stone : tiles);
                        else if (v == h) set(u, v, w, stone);
                        else if (edge) set(u, v, w, v == 0 ? stone : bricks());
                        else air(u, v, w);
                    }
        }

        /** A doorway through the wall at w (3 wide by default, 3 tall) with a lintel. */
        public void door(int u, int w, int halfWidth, int height) {
            for (int du = -halfWidth; du <= halfWidth; du++)
                for (int v = 0; v < height; v++) air(u + du, v, w);
            for (int du = -halfWidth; du <= halfWidth; du++) set(u + du, height, w, stone);
        }

        /** A lamp niche in the wall at (u, v, w): the lamp recessed, a slab over it. */
        public void niche(int u, int v, int w, boolean lit) {
            set(u, v, w, lit ? lamp(true) : oldLamp());
        }
    }
}
