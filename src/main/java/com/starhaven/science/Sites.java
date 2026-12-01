package com.starhaven.science;

import com.starhaven.Starhaven;
import com.starhaven.block.InteractiveBlocks.DataTerminal;
import com.starhaven.block.InteractiveBlocks.SiteKind;
import com.starhaven.discovery.Discoveries;
import com.starhaven.guide.Hints;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * Abandoned sites on the Moon: one per 320-block cell, at a position that follows from the world seed (so the
 * telescope can point at the nearest one without any stored map). Four kinds, each handcrafted and varied by the
 * seed: a crashed probe, an abandoned rover, a small research outpost, and a mineral-rich anorthosite outcrop.
 * Terminals at the first three hold the data that drives research.
 */
public final class Sites {

    public static final int CELL = 320;
    public static final ResourceKey<LootTable> OUTPOST_LOOT = ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/abandoned_outpost"));

    public enum Kind { PROBE, ROVER, OUTPOST, OUTCROP }

    public record Site(int x, int z, Kind kind, int variant) {}

    private Sites() {}

    private static long mix(long seed, int cx, int cz) {
        long h = seed ^ (cx * 0x9E3779B97F4A7C15L) ^ (cz * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }

    /** The site of a cell: anchored at a chunk centre so it never spills more than 8 blocks out of its chunk. */
    public static Site siteOf(long seed, int cellX, int cellZ) {
        long h = mix(seed, cellX, cellZ);
        int chunksPerCell = CELL / 16;
        int chunkX = cellX * chunksPerCell + 1 + (int) Math.floorMod(h, chunksPerCell - 2);
        int chunkZ = cellZ * chunksPerCell + 1 + (int) Math.floorMod(h >>> 16, chunksPerCell - 2);
        Kind kind = Kind.values()[(int) Math.floorMod(h >>> 32, 4)];
        // The cell around the origin always holds a probe: the first data core is never far from a first landing.
        if (cellX == 0 && cellZ == 0) kind = Kind.PROBE;
        if (cellX == -1 && cellZ == 0) kind = Kind.OUTCROP;
        return new Site(chunkX * 16 + 8, chunkZ * 16 + 8, kind, (int) Math.floorMod(h >>> 48, 4));
    }

    private static String visitedId(int x, int z) {
        return "site_" + x + "_" + z;
    }

    /** The nearest site with a terminal that this player has not emptied yet (searching ~1,600 blocks around). */
    @Nullable
    public static BlockPos nearestUnvisited(MinecraftServer server, ServerPlayer player) {
        ServerLevel moon = server.getLevel(Planets.MOON_KEY);
        if (moon == null) return null;
        long seed = moon.getSeed();
        int pcx = Math.floorDiv(player.getBlockX(), CELL), pcz = Math.floorDiv(player.getBlockZ(), CELL);
        Site best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            Site s = siteOf(seed, pcx + dx, pcz + dz);
            if (s.kind() == Kind.OUTCROP || Discoveries.knows(player, visitedId(s.x(), s.z()))) continue;
            double d = Math.pow(s.x() - player.getX(), 2) + Math.pow(s.z() - player.getZ(), 2);
            if (d < bestD) { bestD = d; best = s; }
        }
        return best == null ? null : new BlockPos(best.x(), 0, best.z());
    }

    // ------------------------------------------------------------------ the terminal

    public static void loot(ServerPlayer player, BlockPos pos, BlockState state) {
        ServerLevel level = player.serverLevel();
        if (state.getValue(DataTerminal.LOOTED)) {
            player.displayClientMessage(Component.translatable("message.starhaven.terminal_empty").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        Item data = switch (state.getValue(DataTerminal.KIND)) {
            case PROBE -> ModItems.PROBE_DATA_CORE;
            case ROVER -> ModItems.ROVER_DRIVE_UNIT;
            case OUTPOST -> ModItems.OUTPOST_RESEARCH_LOG;
            case SURVEY -> ModItems.SURVEY_RECORDS;
            case MINING -> ModItems.EXOSUIT_ACTUATOR_DATA;
            case CARGO -> ModItems.VEHICLE_BAY_SCHEMATICS;
            case SHELTER -> ModItems.EMERGENCY_SHELTER_PACK;
            case LAB -> ModItems.ATMOSPHERIC_SAMPLE;
            case HELIOS -> ModItems.THERMAL_SURVEY_DATA;
            case VENERA -> ModItems.PROBE_TELEMETRY;
            case PROSPECTOR -> ModItems.MINING_SURVEY_LOG;
            case MAGNETOSPHERE -> ModItems.MAGNETOSPHERE_DATA;
            case ABYSSAL -> ModItems.OCEAN_SAMPLES;
            case RING_BUOY -> ModItems.RING_PARTICLE_DATA;
            case METHANE_RIG -> ModItems.HYDROCARBON_SAMPLES;
            case PLUME -> ModItems.PLUME_CRYSTAL;
        };
        int count = state.getValue(DataTerminal.KIND) == com.starhaven.block.InteractiveBlocks.SiteKind.LAB ? 2 : 1;
        level.setBlockAndUpdate(pos, state.setValue(DataTerminal.LOOTED, true));
        ItemStack reward = new ItemStack(data, count);
        // A found shelter pack still holds half its charge: finite loot, one per site.
        if (reward.is(ModItems.EMERGENCY_SHELTER_PACK)) com.starhaven.explore.ShelterPackItem.setOxygen(reward, com.starhaven.explore.ShelterPackItem.capacity() / 2);
        player.getInventory().placeItemBackInInventory(reward);
        if (com.starhaven.world.Planets.isMars(level)) com.starhaven.advancement.Milestones.award(player, "mars_site");
        int cx = Math.floorDiv(pos.getX(), 16) * 16 + 8, cz = Math.floorDiv(pos.getZ(), 16) * 16 + 8;
        boolean stage4 = state.getValue(DataTerminal.KIND).ordinal() >= com.starhaven.block.InteractiveBlocks.SiteKind.HELIOS.ordinal();
        if (stage4) com.starhaven.advancement.Milestones.award(player, "stage4_site");
        Discoveries.unlock(player, com.starhaven.world.Planets.isMars(level) ? "mars_site_" + cx + "_" + cz
            : stage4 ? com.starhaven.destination.DestinationSites.visitedId(level, cx, cz) : visitedId(cx, cz));
        Discoveries.discover(player, Discoveries.TERMINAL);
        ModSounds.play(level, pos, ModSounds.DISCOVERY, 1f, 1f);
        player.displayClientMessage(Component.translatable("message.starhaven.terminal_" + state.getValue(DataTerminal.KIND).getSerializedName())
            .withStyle(ChatFormatting.AQUA), false);
        player.displayClientMessage(Component.translatable("message.starhaven.terminal_recovered", data.getDescription())
            .withStyle(ChatFormatting.GREEN), false);
        Hints.show(player, "research");
    }

    // ------------------------------------------------------------------ world generation

    /** Places the cell's site if its anchor lies in the chunk being decorated. */
    public static final class Feature extends net.minecraft.world.level.levelgen.feature.Feature<NoneFeatureConfiguration> {

        public Feature() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            BlockPos origin = context.origin();
            int cx = Math.floorDiv(origin.getX(), CELL), cz = Math.floorDiv(origin.getZ(), CELL);
            Site site = siteOf(level.getSeed(), cx, cz);
            if (Math.floorDiv(site.x(), 16) != Math.floorDiv(origin.getX(), 16) || Math.floorDiv(site.z(), 16) != Math.floorDiv(origin.getZ(), 16)) {
                return false;
            }
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, site.x(), site.z());
            BlockPos a = new BlockPos(site.x(), y, site.z());
            Direction facing = Direction.from2DDataValue(site.variant());
            switch (site.kind()) {
                case PROBE -> probe(level, a, facing);
                case ROVER -> rover(level, a, facing);
                case OUTPOST -> outpost(level, a, facing);
                case OUTCROP -> outcrop(level, a, site.variant());
            }
            return true;
        }

        private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
            level.setBlock(p, s, 2);
        }

        /**
         * First free block above the real terrain at x/z. Scans down from the heightmap: the heightmap is not updated
         * while this feature digs (the probe's impact bowl), so it can be stale.
         */
        private static int ground(WorldGenLevel level, int x, int z) {
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) + 2;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
            while (y > level.getMinBuildHeight() + 1 && level.getBlockState(p.setY(y - 1)).isAir()) y--;
            return y;
        }

        private static BlockState terminal(SiteKind kind, Direction facing) {
            return ModBlocks.DATA_TERMINAL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing)
                .setValue(DataTerminal.KIND, kind).setValue(DataTerminal.LOOTED, false);
        }

        private static void probe(WorldGenLevel level, BlockPos a, Direction facing) {
            // Impact scar: a shallow bowl dusted with dark basalt.
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 4.5) continue;
                int depth = d < 2.5 ? 2 : d < 3.8 ? 1 : 0;
                int gy = ground(level, a.getX() + dx, a.getZ() + dz);
                for (int k = 0; k < depth; k++) set(level, new BlockPos(a.getX() + dx, gy - 1 - k, a.getZ() + dz), Blocks.AIR.defaultBlockState());
                set(level, new BlockPos(a.getX() + dx, gy - 1 - depth, a.getZ() + dz), ModBlocks.LUNAR_BASALT.defaultBlockState());
            }
            BlockPos c = new BlockPos(a.getX(), ground(level, a.getX(), a.getZ()), a.getZ());
            // The probe body, half buried and tilted, a broken antenna and torn solar wings.
            set(level, c, ModBlocks.WEATHERED_HULL.defaultBlockState());
            set(level, c.relative(facing), ModBlocks.WEATHERED_HULL.defaultBlockState());
            set(level, c.above(), ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
            set(level, c.relative(facing).above(), Blocks.LIGHTNING_ROD.defaultBlockState());
            Direction side = facing.getClockWise();
            for (int i = 2; i <= 3; i++) {
                BlockPos w1 = c.relative(side, i), w2 = c.relative(side.getOpposite(), i);
                set(level, new BlockPos(w1.getX(), ground(level, w1.getX(), w1.getZ()), w1.getZ()), ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
                if (i == 2) set(level, new BlockPos(w2.getX(), ground(level, w2.getX(), w2.getZ()), w2.getZ()), ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
            }
            BlockPos t = c.relative(facing.getOpposite(), 2);
            set(level, new BlockPos(t.getX(), ground(level, t.getX(), t.getZ()), t.getZ()), terminal(SiteKind.PROBE, facing.getOpposite()));
        }

        private static void rover(WorldGenLevel level, BlockPos a, Direction facing) {
            Direction side = facing.getClockWise();
            int y = ground(level, a.getX(), a.getZ());
            BlockPos c = new BlockPos(a.getX(), y, a.getZ());
            // Track marks leading to where it stopped.
            for (int i = 4; i < 16; i++) {
                for (int s : new int[]{-1, 1}) {
                    BlockPos p = c.relative(facing.getOpposite(), i).relative(side, s);
                    int gy = ground(level, p.getX(), p.getZ());
                    set(level, new BlockPos(p.getX(), gy - 1, p.getZ()), ModBlocks.LUNAR_BASALT.defaultBlockState());
                }
            }
            // Chassis on four wheels, a cab, a mast.
            for (int i = -2; i <= 2; i++) for (int s = -1; s <= 1; s++) {
                set(level, c.relative(facing, i).relative(side, s).above(), ModBlocks.WEATHERED_HULL.defaultBlockState());
            }
            for (int i : new int[]{-2, 2}) for (int s : new int[]{-2, 2}) {
                set(level, c.relative(facing, i).relative(side, s), Blocks.BLACK_CONCRETE.defaultBlockState());
            }
            set(level, c.relative(facing, 1).above(2), ModBlocks.WEATHERED_HULL.defaultBlockState());
            set(level, c.relative(facing, 2).above(2), Blocks.TINTED_GLASS.defaultBlockState());
            set(level, c.relative(facing, -2).above(2), ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
            set(level, c.relative(facing, -1).above(2), Blocks.LIGHTNING_ROD.defaultBlockState());
            set(level, c.relative(side, 3).relative(facing, -1), ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
            BlockPos t = c.relative(side.getOpposite(), 2).relative(facing, 0);
            set(level, t.above(), terminal(SiteKind.ROVER, side.getOpposite()));
        }

        private static void outpost(WorldGenLevel level, BlockPos a, Direction facing) {
            int y = ground(level, a.getX(), a.getZ());
            BlockPos min = new BlockPos(a.getX() - 3, y, a.getZ() - 3);
            for (int dx = 0; dx < 7; dx++) for (int dz = 0; dz < 7; dz++) for (int dy = -1; dy < 5; dy++) {
                BlockPos p = min.offset(dx, dy, dz);
                boolean wall = dx == 0 || dx == 6 || dz == 0 || dz == 6;
                BlockState s;
                if (dy == -1) s = ModBlocks.WEATHERED_HULL.defaultBlockState();
                else if (dy == 4) s = (dx + dz) % 5 == 0 && !wall ? Blocks.AIR.defaultBlockState() : ModBlocks.WEATHERED_HULL.defaultBlockState(); // holed roof
                else if (wall) s = (dy == 2 && (dx == 3 || dz == 3)) ? Blocks.TINTED_GLASS.defaultBlockState() : ModBlocks.WEATHERED_HULL.defaultBlockState();
                else s = Blocks.AIR.defaultBlockState();
                set(level, p, s);
            }
            // A doorway on the facing side, its door long gone.
            BlockPos door = a.relative(facing, 3);
            set(level, new BlockPos(door.getX(), y, door.getZ()), Blocks.AIR.defaultBlockState());
            set(level, new BlockPos(door.getX(), y + 1, door.getZ()), Blocks.AIR.defaultBlockState());
            BlockPos back = a.relative(facing.getOpposite(), 2);
            set(level, new BlockPos(back.getX(), y, back.getZ()), terminal(SiteKind.OUTPOST, facing));
            BlockPos bunk = a.relative(facing.getClockWise(), 2);
            set(level, new BlockPos(bunk.getX(), y, bunk.getZ()), ModBlocks.BUNK.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing));
            BlockPos chest = a.relative(facing.getCounterClockWise(), 2);
            BlockPos cp = new BlockPos(chest.getX(), y, chest.getZ());
            set(level, cp, Blocks.BARREL.defaultBlockState());
            if (level.getBlockEntity(cp) instanceof RandomizableContainerBlockEntity barrel) barrel.setLootTable(OUTPOST_LOOT, level.getSeed() ^ cp.asLong());
            for (int i = 0; i < 3; i++) {
                BlockPos d = a.relative(facing, 5).relative(facing.getClockWise(), i - 1);
                set(level, new BlockPos(d.getX(), ground(level, d.getX(), d.getZ()), d.getZ()), ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
            }
        }

        private static void outcrop(WorldGenLevel level, BlockPos a, int variant) {
            int y = ground(level, a.getX(), a.getZ());
            int height = 4 + variant;
            for (int dy = 0; dy < height; dy++) {
                int r = dy < 2 ? 2 : dy < height - 1 ? 1 : 0;
                for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > r + (dy < 2 ? 1 : 0)) continue;
                    set(level, new BlockPos(a.getX() + dx, y + dy - 1, a.getZ() + dz), ModBlocks.ANORTHOSITE.defaultBlockState());
                }
            }
            // Boulders and exposed ilmenite around the spire.
            int[][] spots = {{4, 1}, {-3, 4}, {-5, -2}, {2, -5}, {6, -3}, {-1, 6}};
            for (int i = 0; i < spots.length; i++) {
                int x = a.getX() + spots[i][0], z = a.getZ() + spots[i][1];
                int gy = ground(level, x, z);
                set(level, new BlockPos(x, gy, z), (i % 2 == 0 ? ModBlocks.ANORTHOSITE : ModBlocks.ILMENITE_ORE).defaultBlockState());
                set(level, new BlockPos(x, gy - 1, z), ModBlocks.ANORTHOSITE.defaultBlockState());
            }
        }
    }

    public static void init() {
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.FEATURE, Starhaven.id("lunar_site"), new Feature());
    }
}
