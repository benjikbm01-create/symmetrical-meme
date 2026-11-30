package com.starboundfrontier.interior;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.ship.ShipExterior;
import com.starboundfrontier.ship.ShipLocation;
import com.starboundfrontier.ship.SpacecraftRecord;
import com.starboundfrontier.ship.SpacecraftRegistry;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.util.ServerTasks;
import earth.terrarium.adastra.api.events.AdAstraEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Spacecraft interiors: one fixed plot per crewed ship in {@code starbound_frontier:spacecraft_interiors}. The plot never
 * moves; travel only changes the ship record's location, which is where the airlock leads. Plots load only while a
 * player is inside (no forced chunk loading).
 */
public final class Interiors {

    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, StarboundFrontier.id("spacecraft_interiors"));
    /** Plots are this far apart along x so they never share chunks. */
    public static final int PLOT_SPACING = 1024;
    public static final int PLOT_Y = 64;
    public static final TagKey<Block> PROHIBITED = TagKey.create(Registries.BLOCK, StarboundFrontier.id("spacecraft_prohibited"));
    /** Items that would smuggle containers or vehicles aboard (chest minecarts, chest boats, hulls, rockets). */
    public static final TagKey<net.minecraft.world.item.Item> PROHIBITED_ITEMS =
        TagKey.create(Registries.ITEM, StarboundFrontier.id("spacecraft_prohibited_items"));

    /** Life support consumption per occupant per second. */
    public static final long OXYGEN_PER_SECOND = 2;
    public static final long ENERGY_PER_SECOND = 4;

    private Interiors() {}

    public static BlockPos origin(int index) {
        return new BlockPos(index * PLOT_SPACING, PLOT_Y, 0);
    }

    /** True if plot {@code index} (with margin) lies inside the interior dimension's world border. */
    public static boolean plotFits(MinecraftServer server, int index) {
        ServerLevel interior = server.getLevel(DIMENSION);
        if (interior == null) return false;
        BlockPos o = origin(index);
        var border = interior.getWorldBorder();
        return border.isWithinBounds(o.offset(-8, 0, -8)) && border.isWithinBounds(o.offset(32, 0, 32));
    }

    public static boolean isInterior(Level level) {
        return level.dimension().equals(DIMENSION);
    }

    public static InteriorLayout layout(SpacecraftRecord record) {
        return InteriorLayout.byId(record.hull().interior().orElse("shuttle"));
    }

    /** The ship whose plot contains {@code pos}, if any. */
    @Nullable
    public static SpacecraftRecord recordAt(MinecraftServer server, BlockPos pos) {
        int index = Math.floorDiv(pos.getX() + PLOT_SPACING / 2, PLOT_SPACING);
        if (index < 0) return null;
        SpacecraftRecord record = SpacecraftRegistry.get(server).byInterior(index);
        if (record == null) return null;
        BlockPos o = origin(index);
        InteriorLayout l = layout(record);
        int x = pos.getX() - o.getX(), y = pos.getY() - o.getY(), z = pos.getZ() - o.getZ();
        return x >= 0 && x < l.width() && y >= 0 && y < l.height() && z >= 0 && z < l.length() ? record : null;
    }

    public static boolean insideHull(SpacecraftRecord record, BlockPos pos) {
        BlockPos o = origin(record.interiorIndex());
        return layout(record).insideHull(pos.getX() - o.getX(), pos.getY() - o.getY(), pos.getZ() - o.getZ());
    }

    // ------------------------------------------------------------------ boarding

    public static void board(ServerPlayer player, SpacecraftRecord record) {
        ServerLevel interior = player.server.getLevel(DIMENSION);
        if (interior == null || record.interiorIndex() < 0) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.interior.unavailable").withStyle(ChatFormatting.RED), true);
            return;
        }
        BlockPos origin = origin(record.interiorIndex());
        InteriorLayout layout = layout(record);
        if (!record.interiorBuilt()) {
            InteriorBuilder.build(interior, origin, layout);
            record.markInteriorBuilt();
        }
        BlockPos spawn = origin.offset(layout.spawn());
        player.teleportTo(interior, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, layout.spawnYaw(), 0);
        interior.playSound(null, spawn, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1, 0.6f);
        player.displayClientMessage(Component.translatable("message.starbound_frontier.interior.welcome", record.displayName())
            .withStyle(ChatFormatting.AQUA), true);
    }

    /** Leaves through the airlock to wherever the ship is parked now. Sealed while travelling. */
    public static void exit(ServerPlayer player, SpacecraftRecord record) {
        if (!record.serviceable()) {
            int pct = record.transit() == null ? 0 : record.transit().elapsed() * 100 / Math.max(1, record.transit().total());
            player.displayClientMessage(Component.translatable("message.starbound_frontier.interior.sealed", pct).withStyle(ChatFormatting.GOLD), true);
            return;
        }
        ShipLocation loc = record.location();
        ServerLevel level = player.server.getLevel(loc.dimension());
        if (level == null) return;
        level.getChunk(loc.pos()); // load the ship's chunk once
        BlockPos safe = null;
        float facing = loc.yaw() + 180;
        // In front of the airlock first, then the other sides; never off the edge of a station or into the void.
        for (int turn = 0; turn < 4 && safe == null; turn++) {
            float yaw = loc.yaw() + turn * 90;
            BlockPos target = BlockPos.containing(Vec3.atBottomCenterOf(loc.pos()).add(Vec3.directionFromRotation(0, yaw).scale(3.2)));
            if (!level.isLoaded(target)) level.getChunk(target);
            safe = safeStand(level, target);
            facing = yaw + 180;
        }
        if (safe == null) safe = loc.pos(); // the ship's own resting spot: the exterior has no collision
        player.teleportTo(level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, facing, 0);
        level.playSound(null, safe, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1, 0.6f);
        // Recovery: if the exterior was lost, re-create it once its chunk is ready.
        ServerTasks.schedule(player.server, 20, () -> ShipExterior.ensure(level, record));
    }

    @Nullable
    private static BlockPos safeStand(ServerLevel level, BlockPos near) {
        for (int dy = 0; dy <= 3; dy++) {
            for (BlockPos p : new BlockPos[]{near.above(dy), near.below(dy)}) {
                if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.below()).isSolid()) return p;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ life support

    /**
     * Breathable when a working life-support unit has power and oxygen. Never "free" oxygen. Life support never draws the
     * power reserved for the next launch, so a crew can always fly out (to a Docking Clamp) instead of being stranded.
     */
    public static boolean lifeSupportOnline(SpacecraftRecord record) {
        SpacecraftStats stats = record.stats();
        return stats.oxygenCapacity() > 0 && record.oxygenMb() > 0 && record.energy() > launchReserve(record);
    }

    /** Power life support leaves untouched: one launch. */
    public static long launchReserve(SpacecraftRecord record) {
        // In flight the crew cannot leave anyway: life support may use everything rather than let a sealed crew suffocate.
        if (record.transit() != null) return 0;
        return com.starboundfrontier.navigation.NavigationService.launchEnergy(record.stats());
    }

    public static void init() {
        // Interior air comes from the ship's life support, through Ad Astra's own oxygen system (suits still work).
        AdAstraEvents.EntityOxygenEvent.register((entity, hasOxygen) -> {
            if (!(entity.level() instanceof ServerLevel level) || !isInterior(level)) return hasOxygen;
            SpacecraftRecord record = recordAt(level.getServer(), entity.blockPosition());
            return record != null && lifeSupportOnline(record);
        });

        // Once a second: occupants consume oxygen and power; warn on failure. Only ticks ships with someone aboard.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) return;
            ServerLevel level = server.getLevel(DIMENSION);
            if (level == null) return;
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator()) continue;
                SpacecraftRecord record = recordAt(server, player.blockPosition());
                if (record == null) {
                    // Outside every hull (chorus fruit, ender pearl onto the roof...): back inside, or home if no ship is here.
                    if (!player.isCreative()) returnToSafety(player);
                    continue;
                }
                if (lifeSupportOnline(record)) {
                    record.setOxygen(record.oxygenMb() - OXYGEN_PER_SECOND);
                    record.setEnergy(record.energy() - ENERGY_PER_SECOND);
                    long seconds = record.oxygenMb() / OXYGEN_PER_SECOND;
                    if (seconds == 120 || seconds == 30) warn(player, "message.starbound_frontier.ls.low_oxygen", seconds);
                } else if (server.getTickCount() % 100 == 0 && !player.isCreative()) {
                    warn(player, record.stats().oxygenCapacity() <= 0 ? "message.starbound_frontier.ls.none"
                        : record.energy() <= launchReserve(record) ? "message.starbound_frontier.ls.no_power" : "message.starbound_frontier.ls.no_oxygen", 0);
                }
            }
        });

        // Bunks: set the respawn point aboard (the interior has no night to sleep through).
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!isInterior(world) || world.isClientSide() || player.isSecondaryUseActive()) return InteractionResult.PASS;
            if (!(world.getBlockState(hit.getBlockPos()).getBlock() instanceof net.minecraft.world.level.block.BedBlock)) return InteractionResult.PASS;
            SpacecraftRecord record = recordAt(world.getServer(), hit.getBlockPos());
            if (record == null || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            sp.setRespawnPosition(DIMENSION, hit.getBlockPos(), sp.getYRot(), false, true);
            return InteractionResult.SUCCESS;
        });
        // Respawning aboard a ship that cannot keep you alive and cannot be left (in transit, no life support): go home.
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> {
            if (!isInterior(player.level())) return;
            SpacecraftRecord record = recordAt(player.server, player.blockPosition());
            if (record == null || (!lifeSupportOnline(record) && !record.serviceable())) returnToSafety(player);
        });
        // No container minecarts/boats, hulls or rockets aboard (they would bypass the hold's cargo limits).
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, world, hand) -> {
            net.minecraft.world.item.ItemStack stack = player.getItemInHand(hand);
            if (isInterior(world) && !player.isCreative() && stack.is(PROHIBITED_ITEMS)) {
                if (!world.isClientSide()) {
                    player.displayClientMessage(Component.translatable("message.starbound_frontier.interior.no_industry").withStyle(ChatFormatting.RED), true);
                }
                return net.minecraft.world.InteractionResultHolder.fail(stack);
            }
            return net.minecraft.world.InteractionResultHolder.pass(stack);
        });

        // Build restrictions: only inside the hull, and no industrial machinery or extra containers aboard.
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!isInterior(world) || player.isCreative() || world.isClientSide()) return InteractionResult.PASS;
            if (player.getItemInHand(hand).is(PROHIBITED_ITEMS)) {
                player.displayClientMessage(Component.translatable("message.starbound_frontier.interior.no_industry").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            if (!(player.getItemInHand(hand).getItem() instanceof BlockItem blockItem)) return InteractionResult.PASS;
            if (world.getBlockState(hit.getBlockPos()).getMenuProvider(world, hit.getBlockPos()) != null && !player.isSecondaryUseActive()) {
                return InteractionResult.PASS;
            }
            BlockPos target = new BlockPlaceContext(player, hand, player.getItemInHand(hand), hit).getClickedPos();
            SpacecraftRecord record = recordAt(world.getServer(), target);
            if (blockItem.getBlock().defaultBlockState().is(PROHIBITED)) {
                player.displayClientMessage(Component.translatable("message.starbound_frontier.interior.no_industry").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            if (record == null || !insideHull(record, target)) {
                player.displayClientMessage(Component.translatable("message.starbound_frontier.interior.hull").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> {
            if (!isInterior(world) || player.isCreative()) return true;
            SpacecraftRecord record = recordAt(world.getServer(), pos);
            return record != null && insideHull(record, pos);
        });
    }

    /** Puts a player who is in the interior dimension but not inside a hull back into the nearest ship, or home. */
    private static void returnToSafety(ServerPlayer player) {
        int index = Math.floorDiv(player.getBlockX() + PLOT_SPACING / 2, PLOT_SPACING);
        SpacecraftRecord record = index >= 0 ? SpacecraftRegistry.get(player.server).byInterior(index) : null;
        if (record != null && record.interiorBuilt()) {
            BlockPos spawn = origin(index).offset(layout(record).spawn());
            player.teleportTo(player.serverLevel(), spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, layout(record).spawnYaw(), 0);
            return;
        }
        ServerLevel overworld = player.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, spawn.getX() + 0.5, overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ()),
            spawn.getZ() + 0.5, player.getYRot(), 0);
    }

    private static void warn(Player player, String key, long seconds) {
        player.displayClientMessage(Component.translatable(key, seconds).withStyle(ChatFormatting.RED), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.6f, 0.5f);
    }
}
