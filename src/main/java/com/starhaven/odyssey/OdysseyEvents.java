package com.starhaven.odyssey;

import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModBlocks;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * The Odyssey's server events: protection of its cell (crew and up build and break; system blocks and bay ports are
 * nobody's to break in survival), private berths and lockers, the transit display for someone rejoining mid-journey,
 * and the berth respawn rule (only at your own claimed berth while life support is online, else the normal spawn).
 */
public final class OdysseyEvents {

    private OdysseyEvents() {}

    public static void init() {
        OdysseyFitout.install();
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
            if (!(player instanceof ServerPlayer sp) || Odysseys.at(level, pos) == null) return true;
            if (sp.isCreative()) return true;
            if (Odysseys.protectedBlock(level, pos, state)) {
                sp.displayClientMessage(Component.translatable("odyssey.starhaven.protected").withStyle(ChatFormatting.GOLD), true);
                return false;
            }
            if (!Odysseys.mayModify(sp, level, pos)) {
                sp.displayClientMessage(Component.translatable("odyssey.starhaven.crew_only_build").withStyle(ChatFormatting.GOLD), true);
                return false;
            }
            return true;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            VesselRecord v = Odysseys.at(level, pos);
            if (v == null) return InteractionResult.PASS;
            return useInside(sp, v, pos, level.getBlockState(pos));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> rejoin(handler.player)));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive) return;
            if (Odysseys.at(newPlayer.level(), newPlayer.blockPosition()) == null) return;
            if (Odysseys.safeRespawn(newPlayer)) return;
            // not your berth, or no air aboard: the ordinary world spawn instead (never a vacuum or someone else's bunk)
            ServerLevel earth = newPlayer.server.overworld();
            BlockPos spawn = earth.getSharedSpawnPos();
            int y = earth.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spawn.getX(), spawn.getZ());
            newPlayer.teleportTo(earth, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, 0, 0);
            newPlayer.displayClientMessage(Component.translatable("odyssey.starhaven.respawn_unsafe").withStyle(ChatFormatting.GOLD), false);
        });
    }

    /** Berth bunks and lockers inside an Odyssey belong to their claimant. */
    static InteractionResult useInside(ServerPlayer player, VesselRecord v, BlockPos pos, BlockState state) {
        boolean bunk = state.is(ModBlocks.BUNK), locker = state.is(ModBlocks.LOCKER);
        if (!bunk && !locker) return InteractionResult.PASS;
        OdysseyLayout.Berth b = Odysseys.berthAt(v, pos);
        if (b == null) return InteractionResult.PASS;   // an ordinary bunk or locker someone built aboard
        UUID who = (bunk ? v.berths : v.lockers).get(b.number());
        if (player.getUUID().equals(who) || player.isCreative() && locker) return InteractionResult.PASS;
        if (who != null) {
            player.displayClientMessage(Component.translatable(locker ? "odyssey.starhaven.locker_private" : "odyssey.starhaven.berth_taken",
                b.number(), v.names.getOrDefault(who, "?")).withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        // a free berth: resting on its bunk claims it (and its locker)
        Component why = Odysseys.claim(player, v, b);
        if (why != null) {
            player.displayClientMessage(why, true);
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    /** Back online aboard a ship that is under way: the journey display picks up where it is. */
    static void rejoin(ServerPlayer player) {
        VesselRecord v = Odysseys.of(player);
        if (v == null) return;
        v.names.put(player.getUUID(), player.getGameProfile().getName());
        if (v.state == VesselRecord.State.TRANSIT) {
            var to = v.destination == null ? v.planet() : v.destination.planetOrEarth();
            ModNetwork.sendTransit(player, to, Odysseys.remaining(v));
        }
        ModNetwork.sendVesselStatus(player, v, SpaceData.get(player.server));
        player.displayClientMessage(Component.translatable("odyssey.starhaven.welcome_back", v.name).withStyle(ChatFormatting.AQUA), true);
    }
}
