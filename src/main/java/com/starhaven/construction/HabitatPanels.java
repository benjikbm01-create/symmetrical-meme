package com.starhaven.construction;

import com.starhaven.construction.RoomPurposes.Purpose;
import com.starhaven.environment.EnvironmentEvents;
import com.starhaven.environment.EnvironmentState;
import com.starhaven.guide.Hints;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.RoomScan;
import com.starhaven.habitat.Rooms;
import com.starhaven.network.ModNetwork;
import com.starhaven.oxygen.OxygenGrid;
import com.starhaven.oxygen.OxygenGrids;
import com.starhaven.power.PowerGrid;
import com.starhaven.power.PowerGrids;
import com.starhaven.space.Dock;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Server side of the Habitat Overview (Stage 7H), opened from an Atmosphere Controller or a Science Desk: the room's
 * air and shape (or where it leaks), what it is for (the purposes checklist, with what each gives), how well it is
 * prepared for this world's dangers, and the station services in reach. Read-only apart from "show the leak"; the
 * client asks for fresh figures once a second while it is open.
 */
public final class HabitatPanels {

    public static final String KIND = "habitat";
    public static final String CONTROLLER = "controller", DESK = "desk";
    /** Tones the client turns into colours: 0 good, 1 warning, 2 bad, 3 neutral. */
    public static final int GOOD = 0, WARN = 1, BAD = 2, NEUTRAL = 3;

    private HabitatPanels() {}

    static void init() {}

    public static void open(ServerPlayer player, BlockPos controller) {
        CompoundTag ref = new CompoundTag();
        ref.put("pos", NbtUtils.writeBlockPos(controller));
        ref.putString("mode", CONTROLLER);
        send(player, ref, true);
        Hints.show(player, "atmosphere_controller");
    }

    /** A Science Desk: the overview of the room it stands in. */
    public static void openDesk(ServerPlayer player, BlockPos pos, BlockState state) {
        CompoundTag ref = new CompoundTag();
        ref.put("pos", NbtUtils.writeBlockPos(pos));
        ref.putString("mode", DESK);
        send(player, ref, true);
        Hints.show(player, "room_purposes");
    }

    public static void send(ServerPlayer player, CompoundTag ref, boolean open) {
        CompoundTag data = build(player, ref);
        if (data == null) return;
        if (open && player.containerMenu != player.inventoryMenu) player.closeContainer();
        data.put("ref", ref);
        ModNetwork.sendPanel(player, KIND, data, open);
    }

    public static void act(ServerPlayer player, CompoundTag ref, String action, String arg) {
        BlockPos pos = NbtUtils.readBlockPos(ref, "pos").orElse(null);
        if (pos == null || player.distanceToSqr(pos.getCenter()) > 100) return;
        if (action.equals("leak") && player.level().getBlockEntity(pos) instanceof AtmosphereControllerBlockEntity c) {
            c.check(player.serverLevel());
            c.showLeak(player);
        }
        send(player, ref, false);
    }

    private static String json(ServerPlayer p, Component c) {
        return Component.Serializer.toJson(c, p.registryAccess());
    }

    private static void line(ServerPlayer p, ListTag list, int tone, Component text) {
        CompoundTag l = new CompoundTag();
        l.putInt("tone", tone);
        l.putString("t", json(p, text));
        list.add(l);
    }

    private static String n(long v) {
        return String.format("%,d", v);
    }

    @Nullable
    public static CompoundTag build(ServerPlayer player, CompoundTag ref) {
        BlockPos pos = NbtUtils.readBlockPos(ref, "pos").orElse(null);
        if (pos == null || player.distanceToSqr(pos.getCenter()) > 100) return null;
        ServerLevel level = player.serverLevel();
        HabitatManager manager = HabitatManager.get(level);
        boolean controller = CONTROLLER.equals(ref.getString("mode"));
        HabitatModule room = null;
        Rooms.Check check = null;
        if (controller) {
            if (!(level.getBlockEntity(pos) instanceof AtmosphereControllerBlockEntity c)) return null;
            check = c.last() != null ? c.last() : c.check(level);
            room = c.room(level);
        } else {
            BlockState s = level.getBlockState(pos);
            List<HabitatModule> rooms = RoomPurposes.roomsAt(level, pos);
            if (!rooms.isEmpty()) room = rooms.get(0);
            if (room == null && s.hasProperty(HorizontalDirectionalBlock.FACING)) room = manager.interiorAt(pos.relative(s.getValue(HorizontalDirectionalBlock.FACING)));
        }
        CompoundTag t = new CompoundTag();
        t.putString("mode", controller ? CONTROLLER : DESK);
        ListTag facts = new ListTag(), purposes = new ListTag(), protect = new ListTag(), services = new ListTag();
        t.put("facts", facts);
        t.put("purposes", purposes);
        t.put("protect", protect);
        t.put("services", services);
        Station station = nearStation(level, pos);
        t.putString("sub", json(player, station != null ? Component.translatable("screen.starhaven.habitat.station", station.name)
            : Component.translatable(Planets.isOrbit(level) ? "screen.starhaven.habitat.in_orbit" : "screen.starhaven.habitat.on_surface")));

        // ---- the air
        boolean sealed = room != null && (room.room() == null || room.room().sealed());
        if (room != null) {
            List<HabitatModule> habitat = manager.habitat(room);
            int air = manager.oxygen(habitat), cap = Math.max(1, manager.airCapacity(habitat));
            HabitatManager.Status st = manager.status(level, room);
            t.putString("chip", json(player, Component.translatable("habitat.starhaven.status." + st.name().toLowerCase())));
            t.putInt("chipTone", HabitatManager.breathable(st) ? GOOD : st == HabitatManager.Status.PRESSURISING ? NEUTRAL : WARN);
            t.putFloat("air", (float) air / cap);
            t.putString("airText", json(player, Component.translatable("screen.starhaven.habitat.air", n(air), n(cap), Math.round(100.0 * air / cap))));
            if (room.room() != null) {
                line(player, facts, NEUTRAL, Component.translatable("screen.starhaven.habitat.room_size", room.room().volume(), n(room.capacity()),
                    room.room().sizeX() - 2, room.room().sizeY() - 2, room.room().sizeZ() - 2));
            } else {
                line(player, facts, NEUTRAL, Component.translatable("screen.starhaven.habitat.module", room.type.displayName(), n(room.capacity())));
            }
            if (habitat.size() > 1) line(player, facts, NEUTRAL, Component.translatable("screen.starhaven.habitat.joined", habitat.size()));
            int people = manager.occupants(level, habitat);
            line(player, facts, NEUTRAL, people == 1 ? Component.translatable("screen.starhaven.habitat.people_one")
                : Component.translatable("screen.starhaven.habitat.people", people));
        } else {
            t.putString("chip", json(player, Component.translatable("screen.starhaven.habitat.chip_open")));
            t.putInt("chipTone", WARN);
            t.putFloat("air", 0);
            t.putString("airText", json(player, Component.translatable("screen.starhaven.habitat.no_air")));
        }
        if (controller && check != null && check.kind() != RoomScan.Kind.SEALED
            && level.getBlockEntity(pos) instanceof AtmosphereControllerBlockEntity c) {
            line(player, facts, check.kind() == RoomScan.Kind.UNLOADED || check.kind() == RoomScan.Kind.VESSEL ? NEUTRAL : WARN, c.statusLine());
            t.putBoolean("leak", !check.path().isEmpty());
        } else if (room != null && room.room() != null && room.room().problem() != null) {
            line(player, facts, WARN, Component.translatable("status.starhaven.room." + room.room().problem()));
        }

        // ---- purposes
        RoomPurposes.Survey survey = room != null ? RoomPurposes.survey(level, room) : null;
        for (Purpose p : Purpose.values()) {
            boolean ok = survey != null && survey.is(p);
            Component need = survey == null ? Component.translatable("screen.starhaven.habitat.need." + p.key(), 0, 0, 0)
                : switch (p) {
                    case LIVING -> Component.translatable("screen.starhaven.habitat.need.living", Math.min(1, survey.rest()), Math.min(1, survey.seats()),
                        Math.min(1, survey.storage()));
                    case RESEARCH -> Component.translatable("screen.starhaven.habitat.need.research", Math.min(1, survey.researchCore()),
                        Math.min(1, survey.researchAid()), 0);
                    case WORKSHOP -> Component.translatable("screen.starhaven.habitat.need.workshop", Math.min(1, survey.workshopCore()),
                        Math.min(1, survey.storage()), 0);
                    case GREENHOUSE -> Component.translatable("screen.starhaven.habitat.need.greenhouse",
                        Math.min(RoomPurposes.GREENHOUSE_MIN, survey.growing()), 0, 0);
                    case OBSERVATION -> Component.translatable("screen.starhaven.habitat.need.observation", survey.windows(),
                        Math.max(RoomPurposes.WINDOW_MIN, (survey.walls() + 3) / 4), 0);
                };
            CompoundTag l = new CompoundTag();
            l.putBoolean("ok", ok);
            l.putString("name", json(player, Component.translatable("screen.starhaven.habitat.purpose." + p.key())));
            l.putString("need", json(player, need));
            l.putString("gives", json(player, Component.translatable("screen.starhaven.habitat.gives." + p.key()
                + (p == Purpose.RESEARCH && Planets.isOrbit(level) ? "_orbit" : ""))));
            purposes.add(l);
        }
        if (Planets.isInterior(level)) line(player, facts, NEUTRAL, Component.translatable("screen.starhaven.habitat.vessel_rooms"));
        // Stage 7I: "A Room with a Purpose" for whoever reads a sealed base room that has one (vessel rooms give no bonus)
        if (sealed && survey != null && !survey.purposes().isEmpty() && !Planets.isInterior(level)) {
            com.starhaven.advancement.Milestones.award(player, "room_purpose");
        }

        // ---- protection and readiness
        protections(player, level, pos, room, sealed, protect);

        // ---- services in reach
        services(player, level, pos, room, survey, services);
        return t;
    }

    @Nullable
    private static Station nearStation(ServerLevel level, BlockPos pos) {
        if (!Planets.isOrbit(level)) return null;
        for (Station s : SpaceData.get(level.getServer()).stations()) {
            if (s.centre.distSqr(pos) < 96 * 96) return s;
        }
        return null;
    }

    private static void protections(ServerPlayer player, ServerLevel level, BlockPos pos, @Nullable HabitatModule room, boolean sealed, ListTag out) {
        HabitatManager manager = HabitatManager.get(level);
        List<HabitatModule> habitat = room == null ? List.of() : manager.habitat(room);
        boolean enabled = EnvironmentEvents.enabled(level);
        // the event now, or when the next one may come
        if (EnvironmentEvents.flares(level) || EnvironmentEvents.meteors(level)) {
            EnvironmentState s = EnvironmentEvents.state(level);
            if (!enabled) {
                line(player, out, NEUTRAL, Component.translatable("screen.starhaven.habitat.events_off"));
            } else if (s.phase() != EnvironmentEvents.Phase.NONE) {
                line(player, out, BAD, Component.translatable("screen.starhaven.habitat.event_now." + s.phase().name().toLowerCase(),
                    Component.translatable("event.starhaven." + s.kind().key()), s.left()));
            } else {
                line(player, out, NEUTRAL, Component.translatable("screen.starhaven.habitat.event_next", Math.max(1, (s.untilNext() + 59) / 60)));
            }
        }
        if (EnvironmentEvents.flares(level)) {
            boolean lined = !habitat.isEmpty() && HabitatManager.allHave(habitat, HabitatModule.Plating.RADIATION);
            line(player, out, lined ? GOOD : WARN, Component.translatable(lined ? "screen.starhaven.habitat.flare_lined" : "screen.starhaven.habitat.flare_unlined"));
        }
        if (EnvironmentEvents.meteors(level)) {
            line(player, out, sealed ? GOOD : WARN, Component.translatable(sealed ? "screen.starhaven.habitat.meteor_roofed" : "screen.starhaven.habitat.meteor_open"));
        }
        if (Planets.isMars(level) && !Planets.isOrbit(level)) {
            line(player, out, NEUTRAL, Component.translatable("screen.starhaven.habitat.dust_storms"));
        }
        if (level.dimension().equals(Planets.VENUS_KEY) || level.dimension().equals(Planets.EUROPA_KEY)) {
            boolean plated = !habitat.isEmpty() && HabitatManager.allHave(habitat, HabitatModule.Plating.PRESSURE);
            line(player, out, plated ? GOOD : BAD, Component.translatable(plated ? "screen.starhaven.habitat.pressure_ok" : "screen.starhaven.habitat.pressure_missing"));
        }
        if (Planets.has(level, com.starhaven.world.Planet.Hazard.RADIATION)) {
            boolean lined = !habitat.isEmpty() && HabitatManager.allHave(habitat, HabitatModule.Plating.RADIATION);
            line(player, out, lined ? GOOD : BAD, Component.translatable(lined ? "screen.starhaven.habitat.belts_lined" : "screen.starhaven.habitat.belts_unlined"));
        }
        // backup power: batteries on the grid this block (or the wall behind it) is on
        PowerGrid grid = PowerGrids.of(level).gridAt(level, pos);
        long stored = grid.stored();
        boolean backup = stored >= 10_000;
        line(player, out, backup ? GOOD : WARN, backup ? Component.translatable("screen.starhaven.habitat.backup_power", n(stored))
            : Component.translatable("screen.starhaven.habitat.no_backup_power"));
        // emergency air: oxygen stored on the network beside the room
        if (room != null) {
            OxygenGrid o2 = OxygenGrids.of(level).gridAt(level, pos);
            int reserve = o2.stored(), cap = Math.max(1, manager.airCapacity(habitat));
            boolean ok = reserve * 2 >= cap;
            line(player, out, ok ? GOOD : WARN, ok ? Component.translatable("screen.starhaven.habitat.o2_reserve", n(reserve), String.format("%.1f", reserve / (double) cap))
                : Component.translatable("screen.starhaven.habitat.no_o2_reserve", n(reserve)));
        }
    }

    private static void services(ServerPlayer player, ServerLevel level, BlockPos pos, @Nullable HabitatModule room,
                                 @Nullable RoomPurposes.Survey survey, ListTag out) {
        SpaceData space = SpaceData.get(level.getServer());
        boolean any = false;
        for (Dock d : space.docks()) {
            if (!d.dimension.equals(level.dimension()) || d.pos.distSqr(pos) > 40 * 40) continue;
            any = true;
            line(player, out, d.fuelSeen > 0 ? GOOD : NEUTRAL, Component.translatable("screen.starhaven.habitat.dock", d.name, n(d.fuelSeen)));
            boolean bay = StationServices.repairBay(level, d.pos) != null;
            line(player, out, bay ? GOOD : NEUTRAL, Component.translatable(bay ? "screen.starhaven.habitat.repair_bay" : "screen.starhaven.habitat.no_repair_bay", d.name));
        }
        if (!any) line(player, out, NEUTRAL, Component.translatable("screen.starhaven.habitat.no_dock"));
        if (Planets.isOrbit(level)) line(player, out, NEUTRAL, Component.translatable("screen.starhaven.habitat.orbit_note"));
    }
}
