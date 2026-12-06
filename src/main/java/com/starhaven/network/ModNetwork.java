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
    /** Mars weather for players on Mars: phase, storm intensity 0..1, ticks left in the phase. */
    public record Weather(int phase, float intensity, int left) implements CustomPacketPayload {
        public static final Type<Weather> TYPE = new Type<>(Starhaven.id("weather"));
        public static final StreamCodec<ByteBuf, Weather> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Weather::phase,
            ByteBufCodecs.FLOAT, Weather::intensity, ByteBufCodecs.VAR_INT, Weather::left, Weather::new);
        @Override public Type<Weather> type() { return TYPE; }
    }

    /** A detector or rover scanner result: found (target block id, x, y, z) or not (empty id). */
    public record Detection(String target, int x, int y, int z, int range) implements CustomPacketPayload {
        public static final Type<Detection> TYPE = new Type<>(Starhaven.id("detection"));
        public static final StreamCodec<ByteBuf, Detection> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Detection::target,
            ByteBufCodecs.VAR_INT, Detection::x, ByteBufCodecs.VAR_INT, Detection::y, ByteBufCodecs.VAR_INT, Detection::z,
            ByteBufCodecs.VAR_INT, Detection::range, Detection::new);
        @Override public Type<Detection> type() { return TYPE; }
    }

    /** Waypoints for the HUD compass and the PDA map (this dimension only): a list of (name, colour, kind, x, y, z). */
    public record Waypoints(net.minecraft.nbt.CompoundTag data) implements CustomPacketPayload {
        public static final Type<Waypoints> TYPE = new Type<>(Starhaven.id("waypoints"));
        public static final StreamCodec<ByteBuf, Waypoints> CODEC = ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Waypoints::new, Waypoints::data);
        @Override public Type<Waypoints> type() { return TYPE; }
    }

    /** Client → server: jetpack thrust used since the last report (ticks). */
    public record JetpackBurn(int ticks) implements CustomPacketPayload {
        public static final Type<JetpackBurn> TYPE = new Type<>(Starhaven.id("jetpack_burn"));
        public static final StreamCodec<ByteBuf, JetpackBurn> CODEC = ByteBufCodecs.VAR_INT.map(JetpackBurn::new, JetpackBurn::ticks);
        @Override public Type<JetpackBurn> type() { return TYPE; }
    }

    /** Stage 7J, client → server: the jetpack started (true) or stopped (false) thrusting (the flames other players see). */
    public record JetpackState(boolean on) implements CustomPacketPayload {
        public static final Type<JetpackState> TYPE = new Type<>(Starhaven.id("jetpack_state"));
        public static final StreamCodec<ByteBuf, JetpackState> CODEC = ByteBufCodecs.BOOL.map(JetpackState::new, JetpackState::on);
        @Override public Type<JetpackState> type() { return TYPE; }
    }

    /** Stage 7J, server → the players who see {@code entity}: its jetpack's flames are on or off. */
    public record JetpackFlames(int entity, boolean on) implements CustomPacketPayload {
        public static final Type<JetpackFlames> TYPE = new Type<>(Starhaven.id("jetpack_flames"));
        public static final StreamCodec<ByteBuf, JetpackFlames> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, JetpackFlames::entity, ByteBufCodecs.BOOL, JetpackFlames::on, JetpackFlames::new);
        @Override public Type<JetpackFlames> type() { return TYPE; }
    }

    /** Client → server: the exosuit pilot fires the jump jets this tick (power is drawn on the server). */
    public record VehicleBoost(int entity) implements CustomPacketPayload {
        public static final Type<VehicleBoost> TYPE = new Type<>(Starhaven.id("vehicle_boost"));
        public static final StreamCodec<ByteBuf, VehicleBoost> CODEC = ByteBufCodecs.VAR_INT.map(VehicleBoost::new, VehicleBoost::entity);
        @Override public Type<VehicleBoost> type() { return TYPE; }
    }

    /** Client → server: name and colour typed into a Survey Beacon. */
    /**
     * Stage 7: an operator changes one server gameplay setting from the Starhaven settings screen. The server checks the
     * sender's permission (operator, or the host of a single-player world), that the key is one of the editable ones
     * ({@link com.starhaven.config.StarhavenConfig#EDITABLE}) and that the value is inside its range, then saves it and
     * sends every player the new values. Clients never change a rule themselves.
     */
    public record ServerSetting(String key, int value) implements CustomPacketPayload {
        public static final Type<ServerSetting> TYPE = new Type<>(Starhaven.id("server_setting"));
        public static final StreamCodec<ByteBuf, ServerSetting> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ServerSetting::key,
            ByteBufCodecs.VAR_INT, ServerSetting::value, ServerSetting::new);
        @Override public Type<ServerSetting> type() { return TYPE; }
    }

    public record BeaconEdit(net.minecraft.core.BlockPos pos, String name, int colour) implements CustomPacketPayload {
        public static final Type<BeaconEdit> TYPE = new Type<>(Starhaven.id("beacon_edit"));
        public static final StreamCodec<ByteBuf, BeaconEdit> CODEC = StreamCodec.composite(net.minecraft.core.BlockPos.STREAM_CODEC, BeaconEdit::pos,
            ByteBufCodecs.STRING_UTF8, BeaconEdit::name, ByteBufCodecs.VAR_INT, BeaconEdit::colour, BeaconEdit::new);
        @Override public Type<BeaconEdit> type() { return TYPE; }
    }

    /** Server → client: open the beacon editor for a beacon. */
    public record OpenBeacon(net.minecraft.core.BlockPos pos, String name, int colour) implements CustomPacketPayload {
        public static final Type<OpenBeacon> TYPE = new Type<>(Starhaven.id("open_beacon"));
        public static final StreamCodec<ByteBuf, OpenBeacon> CODEC = StreamCodec.composite(net.minecraft.core.BlockPos.STREAM_CODEC, OpenBeacon::pos,
            ByteBufCodecs.STRING_UTF8, OpenBeacon::name, ByteBufCodecs.VAR_INT, OpenBeacon::colour, OpenBeacon::new);
        @Override public Type<OpenBeacon> type() { return TYPE; }
    }

    /** @param supply O₂ in the air supply around the player (habitat, ship, vehicle, vessel, shelter), -1 if none */
    /** {@code habitat}: 0 outside a habitat, else 1 + {@link com.starhaven.habitat.HabitatManager.Status} ordinal of the
     *  habitat around the player (sent even when it is not breathable, with its air in supply/supplyCapacity). */
    /** Stage 7: {@code rate} is the suit's breathing rate in hundredths of O₂ per second while it is being drawn on (the
     *  same rate the server's low-oxygen warnings use: heat, cold and dust storms raise it), 0 while it is not. */
    public record Environment(int air, int flags, int radiation, int supply, int supplyCapacity, int habitat, int rate) implements CustomPacketPayload {
        public static final Type<Environment> TYPE = new Type<>(Starhaven.id("environment"));
        public static final StreamCodec<ByteBuf, Environment> CODEC = StreamCodec.of((buf, e) -> {
            ByteBufCodecs.VAR_INT.encode(buf, e.air());
            ByteBufCodecs.VAR_INT.encode(buf, e.flags());
            ByteBufCodecs.VAR_INT.encode(buf, e.radiation());
            ByteBufCodecs.INT.encode(buf, e.supply());
            ByteBufCodecs.VAR_INT.encode(buf, e.supplyCapacity());
            ByteBufCodecs.VAR_INT.encode(buf, e.habitat());
            ByteBufCodecs.VAR_INT.encode(buf, Math.max(0, e.rate()));
        }, buf -> new Environment(ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
            ByteBufCodecs.INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf)));
        @Override public Type<Environment> type() { return TYPE; }
    }

    /** The server's balance settings (oxygen capacities), sent on join. */
    public record Balance(java.util.Map<String, Integer> values) implements CustomPacketPayload {
        public static final Type<Balance> TYPE = new Type<>(Starhaven.id("balance"));
        public static final StreamCodec<ByteBuf, Balance> CODEC = ByteBufCodecs.map(java.util.HashMap::new, ByteBufCodecs.STRING_UTF8,
            ByteBufCodecs.VAR_INT).map(Balance::new, b -> new java.util.HashMap<>(b.values()));
        @Override public Type<Balance> type() { return TYPE; }
    }

    public static void sendBalance(ServerPlayer player) {
        ServerPlayNetworking.send(player, new Balance(com.starhaven.config.StarhavenConfig.values()));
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

    /** Stage 7K: the pilot's ship key ("maneuver": ground maneuvering / set down / abort the countdown); validated by the server. */
    /** Client → server: the player on an Elevator Pad jumped (up) or sneaked (down). The server checks everything. */
    public record ElevatorRide(boolean up) implements CustomPacketPayload {
        public static final Type<ElevatorRide> TYPE = new Type<>(Starhaven.id("elevator_ride"));
        public static final StreamCodec<ByteBuf, ElevatorRide> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, ElevatorRide::up, ElevatorRide::new);
        @Override public Type<ElevatorRide> type() { return TYPE; }
    }

    public record ShipCommand(int ship, String command) implements CustomPacketPayload {
        public static final Type<ShipCommand> TYPE = new Type<>(Starhaven.id("ship_command"));
        public static final StreamCodec<ByteBuf, ShipCommand> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ShipCommand::ship,
            ByteBufCodecs.STRING_UTF8, ShipCommand::command, ShipCommand::new);
        @Override public Type<ShipCommand> type() { return TYPE; }
    }

    /**
     * Stage 7K: the keys the pilot holds while ground maneuvering (forward, slide, turn: -1, 0 or 1 each), sent while
     * they change and every few ticks while held. The server moves the ship; it ignores anyone but the pilot.
     */
    public record ShipManeuver(int ship, byte forward, byte strafe, byte turn) implements CustomPacketPayload {
        public static final Type<ShipManeuver> TYPE = new Type<>(Starhaven.id("ship_maneuver"));
        public static final StreamCodec<ByteBuf, ShipManeuver> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ShipManeuver::ship,
            ByteBufCodecs.BYTE, ShipManeuver::forward, ByteBufCodecs.BYTE, ShipManeuver::strafe, ByteBufCodecs.BYTE, ShipManeuver::turn,
            ShipManeuver::new);
        @Override public Type<ShipManeuver> type() { return TYPE; }
    }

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
        PayloadTypeRegistry.playS2C().register(Balance.TYPE, Balance.CODEC);
        PayloadTypeRegistry.playS2C().register(Weather.TYPE, Weather.CODEC);
        PayloadTypeRegistry.playS2C().register(Detection.TYPE, Detection.CODEC);
        PayloadTypeRegistry.playS2C().register(Waypoints.TYPE, Waypoints.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenBeacon.TYPE, OpenBeacon.CODEC);
        PayloadTypeRegistry.playC2S().register(JetpackBurn.TYPE, JetpackBurn.CODEC);
        PayloadTypeRegistry.playC2S().register(VehicleBoost.TYPE, VehicleBoost.CODEC);
        PayloadTypeRegistry.playC2S().register(JetpackState.TYPE, JetpackState.CODEC);
        PayloadTypeRegistry.playS2C().register(JetpackFlames.TYPE, JetpackFlames.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(JetpackState.TYPE, (p, ctx) -> com.starhaven.explore.Jetpack.setFiring(ctx.player(), p.on()));
        com.starhaven.explore.Jetpack.registerFlames();
        PayloadTypeRegistry.playC2S().register(BeaconEdit.TYPE, BeaconEdit.CODEC);
        PayloadTypeRegistry.playC2S().register(ServerSetting.TYPE, ServerSetting.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ServerSetting.TYPE, (p, ctx) -> com.starhaven.config.StarhavenConfig.edit(ctx.player(), p.key(), p.value()));
        ServerPlayNetworking.registerGlobalReceiver(JetpackBurn.TYPE, (p, ctx) -> com.starhaven.explore.Jetpack.burn(ctx.player(), p.ticks()));
        ServerPlayNetworking.registerGlobalReceiver(VehicleBoost.TYPE, (p, ctx) -> {
            if (ctx.player().getVehicle() instanceof com.starhaven.vehicle.ExosuitEntity e && e.getId() == p.entity()) e.boost();
        });
        ServerPlayNetworking.registerGlobalReceiver(BeaconEdit.TYPE, (p, ctx) -> com.starhaven.explore.SurveyBeaconBlockEntity.edit(ctx.player(), p.pos(), p.name(), p.colour()));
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
        PayloadTypeRegistry.playC2S().register(ShipCommand.TYPE, ShipCommand.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ShipCommand.TYPE, (p, ctx) -> {
            if (ctx.player().level().getEntity(p.ship()) instanceof com.starhaven.ship.SkylarkEntity ship) ship.command(ctx.player(), p.command());
        });
        PayloadTypeRegistry.playC2S().register(ShipManeuver.TYPE, ShipManeuver.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ShipManeuver.TYPE, (p, ctx) -> {
            if (ctx.player().getVehicle() instanceof com.starhaven.ship.SkylarkEntity ship && ship.getId() == p.ship()) {
                ship.maneuverInput(ctx.player(), p.forward(), p.strafe(), p.turn());
            }
        });
        PayloadTypeRegistry.playC2S().register(ElevatorRide.TYPE, ElevatorRide.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ElevatorRide.TYPE, (p, ctx) -> com.starhaven.habitat.Elevators.ride(ctx.player(), p.up()));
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
        if (ship.getFirstPassenger() != player) {
            player.displayClientMessage(Component.translatable("cockpit.starhaven.pilot_only").withStyle(ChatFormatting.RED), true);
            return;
        }
        // Stage 7K: every launch starts with the countdown (validated now, and again at ignition)
        Component problem = ship.beginLaunch(to);
        if (problem != null) {
            player.displayClientMessage(problem.copy().withStyle(ChatFormatting.RED), true);
            return;
        }
        player.closeContainer();
    }

    public static void sendPanel(ServerPlayer player, String kind, CompoundTag data, boolean open) {
        ServerPlayNetworking.send(player, new PanelData(kind, data, open));
    }

    public static void sendVesselStatus(ServerPlayer player, com.starhaven.space.VesselRecord v, com.starhaven.space.SpaceData data) {
        CompoundTag t = new CompoundTag();
        t.putString("name", v.name);
        t.putString("planet", v.planet().id());
        t.putString("state", v.state.name());
        t.putString("class", v.shipClass.id());   // the client's audio tells the Odyssey from other vessels
        t.putInt("look", v.look);                 // Stage 7H: the Odyssey's lighting themes
        t.putInt("cell", v.cell);
        t.putInt("fuel", v.fuel);
        t.putInt("capacity", v.stats().fuelCapacity());
        t.putInt("energy", v.energy);
        t.putInt("energyCapacity", v.stats().energyCapacity());
        t.putInt("condition", v.condition);
        var dock = v.dockedAt >= 0 ? data.dock(v.dockedAt) : null;
        t.putString("dock", dock == null ? "" : dock.name);
        // Stage 6 (journey sky): where the journey goes from and to, and how far along it is (the windows show the
        // place left receding and the destination approaching; the client interpolates between these updates)
        if (v.state != com.starhaven.space.VesselRecord.State.LANDED) {
            boolean leaving = v.state == com.starhaven.space.VesselRecord.State.LAUNCHING;
            t.putString("from", leaving ? v.planet().id() : v.transitFrom);
            t.putString("to", leaving ? (v.destination == null ? v.planet() : v.destination.planetOrEarth()).id() : v.planet().id());
            t.putInt("elapsed", v.stateTicks);
            t.putInt("total", v.transitTicks);
        }
        ServerPlayNetworking.send(player, new VesselStatus(t));
    }

    public static void sendWeather(ServerPlayer player, int phase, float intensity, int left) {
        ServerPlayNetworking.send(player, new Weather(phase, intensity, left));
    }

    public static void sendDetection(ServerPlayer player, String target, net.minecraft.core.BlockPos at, int range) {
        ServerPlayNetworking.send(player, new Detection(target, at == null ? 0 : at.getX(), at == null ? 0 : at.getY(),
            at == null ? 0 : at.getZ(), range));
    }

    public static void sendEnvironment(ServerPlayer player, Breathing.Air air, int flags, int radiation, int supply, int supplyCapacity, int habitat) {
        sendEnvironment(player, air, flags, radiation, supply, supplyCapacity, habitat, 0);
    }

    /** {@code rate}: O₂ per second the suit is breathing now (0 when it is not drawn on). */
    public static void sendEnvironment(ServerPlayer player, Breathing.Air air, int flags, int radiation, int supply, int supplyCapacity, int habitat,
                                       double rate) {
        ServerPlayNetworking.send(player, new Environment(air.ordinal(), flags, radiation, supply, supplyCapacity, habitat,
            (int) Math.round(Math.max(0, rate) * 100)));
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
            if (m.room() != null) continue;   // Stage 7H: hand-built rooms have no prefab shape to preview against
            List<Integer> links = new ArrayList<>();
            for (int l : m.links()) links.add(l);
            list.add(new ModuleData(m.id, m.type.id(), m.rotation, m.min, links));
        }
        ServerPlayNetworking.send(player, new Habitats(list));
    }
}
