package com.starhaven.network;

import com.starhaven.Starhaven;
import com.starhaven.fabricator.Fabrication;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleType;
import com.starhaven.item.HabitatBuilderItem;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.survival.Breathing;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** All custom packets. Every client request is re-validated on the server. */
public final class ModNetwork {

    // ------------------------------------------------------------------ server -> client

    /** Once a second: what the player is breathing (for the HUD). */
    public record Environment(int air, int flags, int radiation) implements CustomPacketPayload {
        public static final Type<Environment> TYPE = new Type<>(Starhaven.id("environment"));
        public static final StreamCodec<ByteBuf, Environment> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Environment::air,
            ByteBufCodecs.VAR_INT, Environment::flags, ByteBufCodecs.VAR_INT, Environment::radiation, Environment::new);
        @Override public Type<Environment> type() { return TYPE; }
    }

    public record Hint(String id) implements CustomPacketPayload {
        public static final Type<Hint> TYPE = new Type<>(Starhaven.id("hint"));
        public static final StreamCodec<ByteBuf, Hint> CODEC = ByteBufCodecs.STRING_UTF8.map(Hint::new, Hint::id);
        @Override public Type<Hint> type() { return TYPE; }
    }

    /** Start the transit screen: destination planet id and how long it lasts. */
    public record Transit(String planet, int ticks) implements CustomPacketPayload {
        public static final Type<Transit> TYPE = new Type<>(Starhaven.id("transit"));
        public static final StreamCodec<ByteBuf, Transit> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Transit::planet, ByteBufCodecs.VAR_INT, Transit::ticks, Transit::new);
        @Override public Type<Transit> type() { return TYPE; }
    }

    public record ModuleData(int id, String type, int rotation, BlockPos min, List<Integer> links) {
        static final StreamCodec<ByteBuf, ModuleData> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ModuleData::id, ByteBufCodecs.STRING_UTF8, ModuleData::type, ByteBufCodecs.VAR_INT, ModuleData::rotation,
            BlockPos.STREAM_CODEC, ModuleData::min, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), ModuleData::links, ModuleData::new);

        public HabitatModule toModule() {
            int[] l = links.stream().mapToInt(Integer::intValue).toArray();
            return HabitatModule.snapshot(id, ModuleType.byId(type), rotation, min, l);
        }
    }

    /** The habitat modules of the player's dimension (for the builder preview). */
    public record Habitats(List<ModuleData> modules) implements CustomPacketPayload {
        public static final Type<Habitats> TYPE = new Type<>(Starhaven.id("habitats"));
        public static final StreamCodec<ByteBuf, Habitats> CODEC = ModuleData.CODEC.apply(ByteBufCodecs.list()).map(Habitats::new, Habitats::modules);
        @Override public Type<Habitats> type() { return TYPE; }
    }

    /** Data for a station/ship panel (navigation, dock, shipyard, engineering); open = show the screen. */
    public record PanelData(String kind, CompoundTag data, boolean open) implements CustomPacketPayload {
        public static final Type<PanelData> TYPE = new Type<>(Starhaven.id("panel_data"));
        public static final StreamCodec<ByteBuf, PanelData> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PanelData::kind, ByteBufCodecs.TRUSTED_COMPOUND_TAG, PanelData::data, ByteBufCodecs.BOOL, PanelData::open,
            PanelData::new);
        @Override public Type<PanelData> type() { return TYPE; }
    }

    /** Once a second for everyone aboard a vessel: its status (HUD, interior sky). */
    public record VesselStatus(CompoundTag data) implements CustomPacketPayload {
        public static final Type<VesselStatus> TYPE = new Type<>(Starhaven.id("vessel_status"));
        public static final StreamCodec<ByteBuf, VesselStatus> CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(VesselStatus::new, VesselStatus::data);
        @Override public Type<VesselStatus> type() { return TYPE; }
    }

    // ------------------------------------------------------------------ client -> server

    /** A button on a panel. */
    public record PanelAction(String kind, CompoundTag ref, String action, String arg) implements CustomPacketPayload {
        public static final Type<PanelAction> TYPE = new Type<>(Starhaven.id("panel_action"));
        public static final StreamCodec<ByteBuf, PanelAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PanelAction::kind, ByteBufCodecs.COMPOUND_TAG, PanelAction::ref,
            ByteBufCodecs.STRING_UTF8, PanelAction::action, ByteBufCodecs.STRING_UTF8, PanelAction::arg, PanelAction::new);
        @Override public Type<PanelAction> type() { return TYPE; }
    }

    /** The cockpit's Navigation button. */
    public record OpenNavigation() implements CustomPacketPayload {
        public static final Type<OpenNavigation> TYPE = new Type<>(Starhaven.id("open_navigation"));
        public static final StreamCodec<ByteBuf, OpenNavigation> CODEC = StreamCodec.unit(new OpenNavigation());
        @Override public Type<OpenNavigation> type() { return TYPE; }
    }

    /** R pressed with the Habitat Builder: rotate the planned module / pick the connecting port. */
    public record RotateModule() implements CustomPacketPayload {
        public static final Type<RotateModule> TYPE = new Type<>(Starhaven.id("rotate_module"));
        public static final StreamCodec<ByteBuf, RotateModule> CODEC = StreamCodec.unit(new RotateModule());
        @Override public Type<RotateModule> type() { return TYPE; }
    }

    public record Fabricate(BlockPos pos, String recipe) implements CustomPacketPayload {
        public static final Type<Fabricate> TYPE = new Type<>(Starhaven.id("fabricate"));
        public static final StreamCodec<ByteBuf, Fabricate> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, Fabricate::pos, ByteBufCodecs.STRING_UTF8, Fabricate::recipe, Fabricate::new);
        @Override public Type<Fabricate> type() { return TYPE; }
    }

    public record Launch(int ship, String planet) implements CustomPacketPayload {
        public static final Type<Launch> TYPE = new Type<>(Starhaven.id("launch"));
        public static final StreamCodec<ByteBuf, Launch> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Launch::ship, ByteBufCodecs.STRING_UTF8, Launch::planet, Launch::new);
        @Override public Type<Launch> type() { return TYPE; }
    }

    public record SelectModule(String module) implements CustomPacketPayload {
        public static final Type<SelectModule> TYPE = new Type<>(Starhaven.id("select_module"));
        public static final StreamCodec<ByteBuf, SelectModule> CODEC = ByteBufCodecs.STRING_UTF8.map(SelectModule::new, SelectModule::module);
        @Override public Type<SelectModule> type() { return TYPE; }
    }

    /** Jump pressed while seated in the shuttle: reopen the cockpit. */
    public record OpenCockpit() implements CustomPacketPayload {
        public static final Type<OpenCockpit> TYPE = new Type<>(Starhaven.id("open_cockpit"));
        public static final StreamCodec<ByteBuf, OpenCockpit> CODEC = StreamCodec.unit(new OpenCockpit());
        @Override public Type<OpenCockpit> type() { return TYPE; }
    }

    private ModNetwork() {}

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Environment.TYPE, Environment.CODEC);
        PayloadTypeRegistry.playS2C().register(Hint.TYPE, Hint.CODEC);
        PayloadTypeRegistry.playS2C().register(Transit.TYPE, Transit.CODEC);
        PayloadTypeRegistry.playS2C().register(Habitats.TYPE, Habitats.CODEC);
        PayloadTypeRegistry.playC2S().register(Fabricate.TYPE, Fabricate.CODEC);
        PayloadTypeRegistry.playC2S().register(Launch.TYPE, Launch.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectModule.TYPE, SelectModule.CODEC);
        PayloadTypeRegistry.playC2S().register(OpenCockpit.TYPE, OpenCockpit.CODEC);
        PayloadTypeRegistry.playS2C().register(PanelData.TYPE, PanelData.CODEC);
        PayloadTypeRegistry.playS2C().register(VesselStatus.TYPE, VesselStatus.CODEC);
        PayloadTypeRegistry.playC2S().register(PanelAction.TYPE, PanelAction.CODEC);
        PayloadTypeRegistry.playC2S().register(OpenNavigation.TYPE, OpenNavigation.CODEC);
        PayloadTypeRegistry.playC2S().register(RotateModule.TYPE, RotateModule.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PanelAction.TYPE, (p, ctx) ->
            com.starhaven.space.Panels.act(ctx.player(), p.kind(), p.ref(), p.action(), p.arg()));
        ServerPlayNetworking.registerGlobalReceiver(OpenNavigation.TYPE, (p, ctx) -> com.starhaven.space.Panels.openShuttleNav(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(RotateModule.TYPE, (p, ctx) -> {
            ItemStack stack = ctx.player().getMainHandItem();
            if (stack.getItem() instanceof HabitatBuilderItem) stack.set(ModDataComponents.BUILDER_TURN, (stack.getOrDefault(ModDataComponents.BUILDER_TURN, 0) + 1) & 3);
        });

        ServerPlayNetworking.registerGlobalReceiver(Fabricate.TYPE, (p, ctx) -> Fabrication.craft(ctx.player(), p.pos(), p.recipe()));
        ServerPlayNetworking.registerGlobalReceiver(Launch.TYPE, (p, ctx) -> launch(ctx.player(), p.ship(), p.planet()));
        ServerPlayNetworking.registerGlobalReceiver(SelectModule.TYPE, (p, ctx) -> {
            ItemStack stack = ctx.player().getMainHandItem();
            if (stack.getItem() instanceof HabitatBuilderItem) stack.set(ModDataComponents.SELECTED_MODULE, ModuleType.byId(p.module()).id());
        });
        ServerPlayNetworking.registerGlobalReceiver(OpenCockpit.TYPE, (p, ctx) -> {
            if (ctx.player().getVehicle() instanceof SkylarkEntity ship && ship.state() == SkylarkEntity.State.LANDED) ctx.player().openMenu(ship);
        });
    }

    /** Server side of the cockpit's launch button (also used by the self-test). */
    public static void launch(ServerPlayer player, int shipId, String planetId) {
        Entity entity = player.level().getEntity(shipId);
        if (!(entity instanceof SkylarkEntity ship) || !ship.hasPassenger(player)) {
            player.displayClientMessage(Component.translatable("cockpit.starhaven.sit_first").withStyle(ChatFormatting.RED), true);
            return;
        }
        com.starhaven.space.Destination to = com.starhaven.space.Destination.decode(planetId);
        if (to == null) return;
        Component problem = ship.launchProblem(to);
        if (problem != null) {
            player.displayClientMessage(problem.copy().withStyle(ChatFormatting.RED), true);
            return;
        }
        player.closeContainer();
        ship.launch(to);
        player.displayClientMessage(Component.translatable("message.starhaven.launching", to.planetOrEarth().displayName()).withStyle(ChatFormatting.AQUA), true);
    }

    public static void sendPanel(ServerPlayer player, String kind, CompoundTag data, boolean open) {
        ServerPlayNetworking.send(player, new PanelData(kind, data, open));
    }

    public static void sendVesselStatus(ServerPlayer player, com.starhaven.space.VesselRecord v, com.starhaven.space.SpaceData data) {
        CompoundTag t = new CompoundTag();
        t.putString("name", v.name);
        t.putString("planet", v.planet().id());
        t.putString("state", v.state.name());
        t.putInt("fuel", v.fuel);
        t.putInt("capacity", v.stats().fuelCapacity());
        t.putInt("energy", v.energy);
        t.putInt("energyCapacity", v.stats().energyCapacity());
        t.putInt("condition", v.condition);
        var dock = v.dockedAt >= 0 ? data.dock(v.dockedAt) : null;
        t.putString("dock", dock == null ? "" : dock.name);
        ServerPlayNetworking.send(player, new VesselStatus(t));
    }

    public static void sendEnvironment(ServerPlayer player, Breathing.Air air, int flags, int radiation) {
        ServerPlayNetworking.send(player, new Environment(air.ordinal(), flags, radiation));
    }

    public static void sendHint(ServerPlayer player, String id) {
        ServerPlayNetworking.send(player, new Hint(id));
    }

    public static void sendTransit(ServerPlayer player, Planet to, int ticks) {
        ServerPlayNetworking.send(player, new Transit(to.id(), ticks));
    }

    public static void syncHabitats(ServerPlayer player) {
        List<ModuleData> list = new ArrayList<>();
        for (HabitatModule m : HabitatManager.get((ServerLevel) player.level()).modules()) {
            List<Integer> links = new ArrayList<>();
            for (int l : m.links()) links.add(l);
            list.add(new ModuleData(m.id, m.type.id(), m.rotation, m.min, links));
        }
        ServerPlayNetworking.send(player, new Habitats(list));
    }
}
