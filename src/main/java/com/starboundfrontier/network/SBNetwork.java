package com.starboundfrontier.network;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.navigation.NavigationService;
import com.starboundfrontier.navigation.RecordContext;
import com.starboundfrontier.navigation.ShipContext;
import com.starboundfrontier.ship.ShipTravel;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Navigation-computer packets. Ships are addressed by key ({@code rocket:<entity id>} or {@code ship:<uuid>}); every
 * request is re-validated on the server (the player must be at the ship), and all decisions are made there.
 */
public final class SBNetwork {

    /** Client asks to open the navigation computer of a ship. */
    public record RequestNavigation(String ship) implements CustomPacketPayload {
        public static final Type<RequestNavigation> TYPE = new Type<>(StarboundFrontier.id("request_navigation"));
        public static final StreamCodec<FriendlyByteBuf, RequestNavigation> CODEC =
            ByteBufCodecs.STRING_UTF8.map(RequestNavigation::new, RequestNavigation::ship).cast();

        public RequestNavigation(int rocketEntityId) {
            this("rocket:" + rocketEntityId);
        }

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client files (or clears, with an empty key) a course. */
    public record SetCourse(String ship, String destinationKey) implements CustomPacketPayload {
        public static final Type<SetCourse> TYPE = new Type<>(StarboundFrontier.id("set_course"));
        public static final StreamCodec<FriendlyByteBuf, SetCourse> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SetCourse::ship, ByteBufCodecs.STRING_UTF8, SetCourse::destinationKey, SetCourse::new);

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client confirms launch of a crewed spacecraft on its filed course (basic rockets launch with SPACE). */
    public record Launch(String ship) implements CustomPacketPayload {
        public static final Type<Launch> TYPE = new Type<>(StarboundFrontier.id("launch"));
        public static final StreamCodec<FriendlyByteBuf, Launch> CODEC = ByteBufCodecs.STRING_UTF8.map(Launch::new, Launch::ship).cast();

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server sends navigation data; the client opens or refreshes the navigation screen. */
    public record NavigationPayload(CompoundTag data) implements CustomPacketPayload {
        public static final Type<NavigationPayload> TYPE = new Type<>(StarboundFrontier.id("navigation"));
        public static final StreamCodec<FriendlyByteBuf, NavigationPayload> CODEC =
            ByteBufCodecs.COMPOUND_TAG.map(NavigationPayload::new, NavigationPayload::data).cast();

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private SBNetwork() {}

    public static void init() {
        PayloadTypeRegistry.playC2S().register(RequestNavigation.TYPE, RequestNavigation.CODEC);
        PayloadTypeRegistry.playC2S().register(SetCourse.TYPE, SetCourse.CODEC);
        PayloadTypeRegistry.playC2S().register(Launch.TYPE, Launch.CODEC);
        PayloadTypeRegistry.playS2C().register(NavigationPayload.TYPE, NavigationPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestNavigation.TYPE, (payload, context) ->
            NavigationService.resolve(context.player(), payload.ship()).ifPresent(ctx -> sendNavigation(context.player(), ctx)));
        ServerPlayNetworking.registerGlobalReceiver(SetCourse.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            NavigationService.resolve(player, payload.ship()).ifPresent(ctx -> {
                if (ctx instanceof RecordContext rc && !NavigationService.aboard(player, rc.record())) {
                    player.displayClientMessage(Component.translatable("message.starbound_frontier.board_first").withStyle(ChatFormatting.RED), true);
                    return;
                }
                player.displayClientMessage(NavigationService.setCourse(player, ctx, payload.destinationKey()), false);
                sendNavigation(player, ctx);
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(Launch.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            NavigationService.resolve(player, payload.ship()).ifPresent(ctx -> {
                if (ctx instanceof RecordContext rc) {
                    // Flown from its own cockpit only: no crewless launches, no launching other people's crew from outside.
                    if (!NavigationService.aboard(player, rc.record())) {
                        player.displayClientMessage(Component.translatable("message.starbound_frontier.board_first").withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    player.displayClientMessage(ShipTravel.launch(player, rc.record()), false);
                    player.closeContainer();
                }
            });
        });
    }

    public static void sendNavigation(ServerPlayer player, Rocket rocket) {
        sendNavigation(player, NavigationService.contextFor(rocket));
    }

    public static void sendNavigation(ServerPlayer player, ShipContext ctx) {
        ServerPlayNetworking.send(player, new NavigationPayload(NavigationService.build(player, ctx).toTag()));
    }
}
