package com.starhaven.propulsion;

import com.starhaven.Starhaven;
import com.starhaven.guide.Hints;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * The galaxy map's planning round trip (Stage 6D). The client names the ship (the screen reference of the Navigation
 * or the Odyssey bridge it came from) and, when it changes the plan, the new list of stops; the server checks that the
 * player may plan for that ship, stores the plan and answers with {@link RoutePlan#info} — every figure computed with
 * the ship's real engines, reserves and the pilot's route knowledge. Nothing here starts a journey.
 */
public final class PlanNet {

    private PlanNet() {}

    /** Client → server: {ref, set: whether {@code stops} replaces the plan, stops: [planet ids]}. */
    public record Request(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Starhaven.id("route_plan_request"));
        public static final StreamCodec<ByteBuf, Request> CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Request::new, Request::data);
        @Override public Type<Request> type() { return TYPE; }
    }

    /** Server → client: {@link RoutePlan#info}, or {ok: false} when the ship is not one the player can plan for. */
    public record Info(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Info> TYPE = new Type<>(Starhaven.id("route_plan_info"));
        public static final StreamCodec<ByteBuf, Info> CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Info::new, Info::data);
        @Override public Type<Info> type() { return TYPE; }
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Info.TYPE, Info.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (payload, ctx) -> {
            ServerPlayer player = ctx.player();
            ServerPlayNetworking.send(player, new Info(answer(player, payload.data())));
        });
    }

    /** Handles one request (also used by tests): validates, stores the plan if asked, answers. */
    public static CompoundTag answer(ServerPlayer player, CompoundTag req) {
        RoutePlan.Craft craft = RoutePlan.craft(player, req.getCompound("ref"));
        if (craft == null) {
            CompoundTag no = new CompoundTag();
            no.putBoolean("ok", false);
            return no;
        }
        if (req.getBoolean("set")) {
            List<String> ids = new ArrayList<>();
            ListTag list = req.getList("stops", Tag.TAG_STRING);
            for (int i = 0; i < list.size() && i < RoutePlan.MAX_LEGS; i++) ids.add(list.getString(i));
            RoutePlan.set(player.getUUID(), ids);
            if (!ids.isEmpty()) Hints.show(player, "route_plan");
        }
        return RoutePlan.info(player, craft);
    }
}
