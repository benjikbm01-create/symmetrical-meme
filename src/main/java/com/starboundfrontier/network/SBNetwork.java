package com.starboundfrontier.network;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.navigation.NavigationService;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** Navigation-computer packets. All decisions are made on the server. */
public final class SBNetwork {

    /** Client asks to open the navigation computer of a rocket it is riding or standing next to. */
    public record RequestNavigation(int rocketId) implements CustomPacketPayload {
        public static final Type<RequestNavigation> TYPE = new Type<>(StarboundFrontier.id("request_navigation"));
        public static final StreamCodec<FriendlyByteBuf, RequestNavigation> CODEC =
            ByteBufCodecs.VAR_INT.map(RequestNavigation::new, RequestNavigation::rocketId).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client files (or clears, with an empty key) a course. */
    public record SetCourse(int rocketId, String destinationKey) implements CustomPacketPayload {
        public static final Type<SetCourse> TYPE = new Type<>(StarboundFrontier.id("set_course"));
        public static final StreamCodec<FriendlyByteBuf, SetCourse> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetCourse::rocketId,
            ByteBufCodecs.STRING_UTF8, SetCourse::destinationKey,
            SetCourse::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Server sends navigation data; the client opens or refreshes the navigation screen. */
    public record NavigationPayload(CompoundTag data) implements CustomPacketPayload {
        public static final Type<NavigationPayload> TYPE = new Type<>(StarboundFrontier.id("navigation"));
        public static final StreamCodec<FriendlyByteBuf, NavigationPayload> CODEC =
            ByteBufCodecs.COMPOUND_TAG.map(NavigationPayload::new, NavigationPayload::data).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private SBNetwork() {}

    public static void init() {
        PayloadTypeRegistry.playC2S().register(RequestNavigation.TYPE, RequestNavigation.CODEC);
        PayloadTypeRegistry.playC2S().register(SetCourse.TYPE, SetCourse.CODEC);
        PayloadTypeRegistry.playS2C().register(NavigationPayload.TYPE, NavigationPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestNavigation.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (player.level().getEntity(payload.rocketId()) instanceof Rocket rocket && NavigationService.canUse(player, rocket)) {
                sendNavigation(player, rocket);
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(SetCourse.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (player.level().getEntity(payload.rocketId()) instanceof Rocket rocket && NavigationService.canUse(player, rocket)) {
                player.displayClientMessage(NavigationService.setCourse(player, rocket, payload.destinationKey()), false);
                sendNavigation(player, rocket);
            }
        });
    }

    public static void sendNavigation(ServerPlayer player, Rocket rocket) {
        ServerPlayNetworking.send(player, new NavigationPayload(NavigationService.build(player, rocket).toTag()));
    }
}
