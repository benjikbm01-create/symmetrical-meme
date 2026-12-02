package com.starhaven.infra;

import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.odyssey.OdysseyPanels.Page;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.power.PowerGrid;
import com.starhaven.space.Shipyard;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.VesselRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Server side of the Stage 6I screens: the Fusion Reactor, the Hub Console and the Project Console. They use the
 * Odyssey's generic server-driven screen (lines, bars, row buttons, a text input, bottom buttons) under their own panel
 * kind; the client sends back named actions, validated here (the block is still there, the player within reach). The
 * open screen asks for fresh figures once a second.
 */
public final class InfraPanels {

    public static final String KIND = "infra";
    public static final String FUSION = "fusion", HUB = "hub", PROJECT = "project";

    static final int TEXT = 0xFFE9F3F6, DIM = 0xFF92A9B8, CYAN = 0xFF7FE6F2, GO = 0xFF6BD66B, NO_GO = 0xFFF0624F, ORANGE = 0xFFF2922E,
        BLUE = 0xFF5BC8F5, AIR = 0xFF8FE3FF, VIOLET = 0xFFC9A6FF;

    private InfraPanels() {}

    static void init() {}

    public static void open(ServerPlayer player, BlockPos pos, String page) {
        CompoundTag ref = new CompoundTag();
        ref.put("pos", NbtUtils.writeBlockPos(pos));
        ref.putString("page", page);
        if (page.equals(HUB) && player.level().getBlockEntity(pos) instanceof HubConsole hub) {
            hub.refresh((ServerLevel) player.level(), true);
            hub.hint(player);
        }
        send(player, ref, true);
        Hints.show(player, switch (page) {
            case FUSION -> "fusion_reactor";
            case HUB -> "transport_hub";
            default -> "science_project";
        });
    }

    public static void send(ServerPlayer player, CompoundTag ref, boolean open) {
        CompoundTag data = build(player, ref);
        if (data == null) return;
        if (open && player.containerMenu != player.inventoryMenu) player.closeContainer();
        data.put("ref", ref);
        ModNetwork.sendPanel(player, KIND, data, open);
    }

    @Nullable
    private static <T> T at(ServerPlayer player, CompoundTag ref, Class<T> type) {
        BlockPos pos = NbtUtils.readBlockPos(ref, "pos").orElse(null);
        if (pos == null || player.distanceToSqr(pos.getCenter()) > 100) return null;
        var be = player.level().getBlockEntity(pos);
        return type.isInstance(be) ? type.cast(be) : null;
    }

    @Nullable
    public static CompoundTag build(ServerPlayer player, CompoundTag ref) {
        return switch (ref.getString("page")) {
            case FUSION -> {
                FusionReactor r = at(player, ref, FusionReactor.class);
                yield r == null ? null : fusion(player, r).tag;
            }
            case HUB -> {
                HubConsole h = at(player, ref, HubConsole.class);
                yield h == null ? null : hub(player, h).tag;
            }
            case PROJECT -> {
                ProjectConsole c = at(player, ref, ProjectConsole.class);
                yield c == null ? null : project(player, c).tag;
            }
            default -> null;
        };
    }

    private static String fmt(long n) {
        return String.format("%,d", n);
    }

    /** "3 h 12 min", "45 min", "more than 99 h". */
    static Component hours(long seconds) {
        if (seconds == Long.MAX_VALUE) return Component.translatable("infra.starhaven.time_idle");
        if (seconds >= 99 * 3600) return Component.translatable("infra.starhaven.time_long");
        long h = seconds / 3600, m = seconds % 3600 / 60;
        return h > 0 ? Component.translatable("infra.starhaven.time_hm", h, m) : Component.translatable("infra.starhaven.time_m", Math.max(m, seconds > 0 ? 1 : 0));
    }

    private static void grid(Page p, PowerGrid grid) {
        p.line(Component.translatable("status.starhaven.grid", grid.generation(), grid.consumption(), fmt(grid.stored()), fmt(grid.capacity())), DIM);
    }

    // ------------------------------------------------------------------ fusion reactor

    private static Page fusion(ServerPlayer player, FusionReactor r) {
        Page p = new Page(player, Component.translatable("block.starhaven.fusion_reactor"), FUSION);
        String st = r.status();
        int colour = st.equals("running") ? GO : st.equals("standby") ? CYAN : NO_GO;
        p.line(Component.translatable("infra.starhaven.fusion_state." + st), colour);
        p.bar(Component.translatable("infra.starhaven.fusion_output", r.lastOutput(), FusionReactor.MAX_OUTPUT),
            r.lastOutput() / (double) FusionReactor.MAX_OUTPUT, ORANGE);
        p.line(Component.translatable("infra.starhaven.fusion_coolant", r.coolant(), FusionReactor.MIN_COOLANT),
            r.coolant() >= FusionReactor.MIN_COOLANT ? GO : NO_GO);
        p.head(Component.translatable("infra.starhaven.fusion_fuel_head"));
        var fuel = r.fuel();
        if (fuel.isEmpty()) p.line(Component.translatable("infra.starhaven.fusion_bay_none"), r.charge() > 0 ? ORANGE : NO_GO);
        else p.line(Component.translatable("infra.starhaven.fusion_bay", fuel.getCount(), fuel.getHoverName(), fmt(FusionReactor.energyOf(fuel))), TEXT);
        long cap = r.charge() + (fuel.isEmpty() ? 0 : FusionReactor.energyOf(fuel) * fuel.getMaxStackSize());
        p.bar(Component.translatable("infra.starhaven.fusion_left", fmt(r.fuelLeft())), cap <= 0 ? 0 : r.fuelLeft() / (double) cap, BLUE);
        p.line(Component.translatable("infra.starhaven.fusion_lasts", hours(r.secondsAt(r.lastOutput())), hours(r.secondsAt(FusionReactor.MAX_OUTPUT))), TEXT);
        p.line(Component.translatable("infra.starhaven.fusion_produced", fmt(r.produced()), r.pelletsUsed()), DIM);
        grid(p, r.grid());
        p.line(Component.translatable("infra.starhaven.fusion_note_load"), DIM);
        p.line(Component.translatable("infra.starhaven.fusion_note_safe"), DIM);
        p.button("load", "", Component.translatable("infra.starhaven.fusion_load"), true);
        p.button("unload", "", Component.translatable("infra.starhaven.fusion_unload"), !fuel.isEmpty());
        p.button("toggle", "", Component.translatable(r.on() ? "infra.starhaven.switch_off" : "infra.starhaven.switch_on"), true);
        return p;
    }

    // ------------------------------------------------------------------ hub console

    private static Component check(boolean ok, Component text) {
        return Component.literal(ok ? "✔ " : "✘ ").append(text);
    }

    private static Page hub(ServerPlayer player, HubConsole c) {
        InfraData.Hub hub = c.hub();
        Page p = new Page(player, hub == null ? Component.translatable("block.starhaven.hub_console") : Component.literal(hub.name), HUB);
        var server = player.server;
        if (hub == null) {
            p.line(Component.translatable("infra.starhaven.hub_status." + c.status()), NO_GO);
            p.line(Component.translatable("infra.starhaven.hub_how"), DIM);
            return p;
        }
        boolean manage = player.getUUID().equals(hub.owner) || hub.owner == null || player.hasPermissions(2);
        p.line(Component.translatable("infra.starhaven.hub_station", Hubs.stationName(server, hub), hub.ownerName.isEmpty() ? "—" : hub.ownerName,
            Component.translatable(hub.open ? "infra.starhaven.hub_open" : "infra.starhaven.hub_crew")), DIM);
        Hubs.Facilities f = c.facilities();
        VesselRecord moored = Hubs.moored(server, hub);
        p.head(Component.translatable(hub.recognised ? "infra.starhaven.hub_recognised_head" : "infra.starhaven.hub_facilities_head"));
        if (f != null) {
            p.line(check(f.mooringClear(), Component.translatable(moored != null ? "infra.starhaven.fac_mooring_used"
                : f.mooringClear() ? "infra.starhaven.fac_mooring" : "infra.starhaven.fac_mooring_blocked", Hubs.MOOR_DISTANCE)), f.mooringClear() ? GO : NO_GO);
            p.line(check(f.depot(), Component.translatable("infra.starhaven.fac_depot", f.fuelTanks(), fmt(f.fuel()))), f.depot() ? GO : ORANGE);
            p.line(check(f.airStore(), Component.translatable("infra.starhaven.fac_air", f.oxygenTanks(), fmt(f.oxygen()))), f.airStore() ? GO : ORANGE);
            p.line(check(f.cargo(), Component.translatable("infra.starhaven.fac_cargo", f.cargoSlots(), Hubs.CARGO_SLOTS)), f.cargo() ? GO : ORANGE);
            p.line(check(f.meeting(), Component.translatable("infra.starhaven.fac_meeting", f.seats(), Hubs.SEATS)), f.meeting() ? GO : ORANGE);
            p.line(check(f.docks(), Component.translatable("infra.starhaven.fac_docks", f.shuttleDocks())), f.docks() ? GO : ORANGE);
            if (!hub.recognised) p.line(Component.translatable("infra.starhaven.hub_missing"), DIM);
        }
        // the moored flagship
        if (moored != null) {
            p.head(Component.translatable("infra.starhaven.hub_moored", moored.name, moored.names.getOrDefault(moored.owner, "?")));
            p.bar(Component.translatable("dock.starhaven.ship_fuel", moored.fuel, moored.stats().fuelCapacity()), moored.fuel / (double) moored.stats().fuelCapacity(), ORANGE);
            p.bar(Component.translatable("dock.starhaven.ship_energy", fmt(moored.energy), fmt(moored.stats().energyCapacity())),
                moored.energy / (double) moored.stats().energyCapacity(), BLUE);
            p.bar(Component.translatable("infra.starhaven.ship_air", fmt(moored.oxygen), fmt(moored.oxygenCapacity())),
                moored.oxygen / (double) Math.max(1, moored.oxygenCapacity()), AIR);
            boolean allowed = Hubs.allows(server, hub, moored.owner);
            if (!allowed) p.line(Component.translatable("infra.starhaven.hub_crew_only"), NO_GO);
            p.line(Component.translatable(c.service() ? "infra.starhaven.service_running" : "infra.starhaven.service_stopped",
                c.lastFuel(), c.lastOxygen(), fmt(c.lastEnergy()), Hubs.FUEL_PER_SECOND, Hubs.OXYGEN_PER_SECOND, Hubs.ENERGY_PER_TICK * 20),
                c.service() ? GO : DIM);
            p.line(Component.translatable("infra.starhaven.service_note"), DIM);
            boolean crew = Odysseys.role(moored, player.getUUID()).canModify();
            p.button("service", "", Component.translatable(c.service() ? "infra.starhaven.service_off" : "infra.starhaven.service_on"), crew && allowed);
            p.button("board", "", Component.translatable("infra.starhaven.board", moored.name), Odysseys.mayBoard(moored, player.getUUID()));
        } else {
            p.head(Component.translatable("infra.starhaven.hub_no_ship"));
            boolean any = false;
            for (VesselRecord v : SpaceData.get(server).vessels()) {
                if (v.shipClass != ShipClass.ODYSSEY || !v.dimension.equals(player.level().dimension()) || v.state != VesselRecord.State.LANDED) continue;
                if (!Odysseys.role(v, player.getUUID()).canFly()) continue;
                any = true;
                var l = p.line(Component.translatable("infra.starhaven.moor_line", v.name, fmt(v.fuel)), TEXT);
                p.rowButton(l, "moor", String.valueOf(v.id), Component.translatable("infra.starhaven.moor", Hubs.MOOR_FUEL), f != null && f.mooringClear());
            }
            p.line(Component.translatable(any ? "infra.starhaven.moor_note" : "infra.starhaven.moor_arrive"), DIM);
        }
        if (manage) {
            p.input("rename", Component.translatable("infra.starhaven.hub_name"), "");
            p.button("rename", "$input", Component.translatable("infra.starhaven.rename"), true);
            p.button("access", "", Component.translatable(hub.open ? "infra.starhaven.make_crew" : "infra.starhaven.make_open"), true);
        }
        return p;
    }

    // ------------------------------------------------------------------ project console

    private static String parts(Projects.Stage st) {
        StringBuilder b = new StringBuilder();
        for (Shipyard.Part part : st.parts()) {
            if (!b.isEmpty()) b.append(", ");
            b.append(part.count()).append(" × ").append(part.item().getDescription().getString());
        }
        return b.toString();
    }

    private static Page project(ServerPlayer player, ProjectConsole c) {
        Projects.Project pr = c.project();
        Page p = new Page(player, pr == null ? Component.translatable("block.starhaven.project_console") : pr.title(), PROJECT);
        ServerLevel level = (ServerLevel) player.level();
        if (pr == null) {
            p.line(Component.translatable("infra.starhaven.projects_intro"), DIM);
            for (Projects.Project x : Projects.ALL) {
                boolean here = Projects.rightPlace(level, c.getBlockPos(), x);
                var l = p.line(x.title().copy().withStyle(ChatFormatting.BOLD), here ? CYAN : TEXT);
                p.rowButton(l, "begin", x.id(), Component.translatable("infra.starhaven.project_begin"), here);
                p.line(Component.translatable("infra.starhaven.project_where", x.placeName(), x.power(), x.scaledTicks() / 20 / 60), here ? GO : ORANGE);
                p.line(Component.translatable("infra.starhaven.project_reward", Component.translatable("infra.starhaven.reward." + x.id())), VIOLET);
                for (Projects.Stage st : x.stages()) p.line(Component.literal("  ").append(st.title()).append(": " + parts(st)), DIM);
            }
            return p;
        }
        p.line(Component.translatable("infra.starhaven.project_by", c.ownerName(), pr.placeName()), DIM);
        p.line(Component.translatable("infra.starhaven.project_reward", Component.translatable("infra.starhaven.reward." + pr.id())), VIOLET);
        for (int s = 0; s < pr.stages().size(); s++) {
            Projects.Stage st = pr.stages().get(s);
            boolean done = s < c.stage(), current = s == c.stage();
            p.line(Component.translatable(done ? "infra.starhaven.stage_done" : current ? "infra.starhaven.stage_now" : "infra.starhaven.stage_later", st.title()),
                done ? GO : current ? CYAN : DIM);
            if (!current) continue;
            for (int i = 0; i < st.parts().size(); i++) {
                Shipyard.Part part = st.parts().get(i);
                int have = Shipyard.have(player, part.item());
                p.line(Component.translatable("infra.starhaven.project_part", part.item().getDescription(), c.delivered(s, i), part.count(), have),
                    c.delivered(s, i) >= part.count() ? GO : have > 0 ? TEXT : ORANGE);
            }
        }
        int total = pr.scaledTicks();
        if (c.complete()) {
            p.head(Component.translatable("infra.starhaven.project_complete_head"));
            p.line(Component.translatable("infra.starhaven.project_complete", pr.title()), GO);
            p.line(Component.translatable("infra.starhaven.project_visit", ProjectConsole.VISIT_RANGE), DIM);
        } else if (c.running()) {
            p.bar(Component.translatable("infra.starhaven.project_progress", c.progress() * 100 / total, Travel.duration(Math.max(0, total - c.progress()))),
                c.progress() / (double) total, GO);
            p.line(Component.translatable("infra.starhaven.project_status." + c.status(), pr.title(), c.progress() * 100 / total, pr.power()),
                c.status().equals("working") ? GO : NO_GO);
            p.line(Component.translatable("infra.starhaven.project_loaded"), DIM);
            grid(p, c.grid());
        } else {
            if (!Projects.rightPlace(level, c.getBlockPos(), pr)) p.line(Component.translatable("infra.starhaven.project_status.wrong_place", pr.title(), 0, pr.power()), NO_GO);
            p.line(Component.translatable("infra.starhaven.project_run_plan", total / 20 / 60, pr.power()), DIM);
            p.button("deliver", "", Component.translatable("infra.starhaven.deliver"), true);
        }
        if (!c.contributors().isEmpty()) p.line(Component.translatable("infra.starhaven.contributors", String.join(", ", c.contributors())), DIM);
        if (!c.complete() && !(c.running() && c.progress() > 0)) p.button("abandon", "", Component.translatable("infra.starhaven.abandon"), true);
        return p;
    }

    // ------------------------------------------------------------------ actions

    public static void act(ServerPlayer player, CompoundTag ref, String action, String arg) {
        Component result = null;
        switch (ref.getString("page")) {
            case FUSION -> {
                FusionReactor r = at(player, ref, FusionReactor.class);
                if (r == null) return;
                result = switch (action) {
                    case "load" -> r.load(player);
                    case "unload" -> r.unload(player);
                    case "toggle" -> {
                        r.setOn(!r.on());
                        yield Component.translatable(r.on() ? "infra.starhaven.fusion_on" : "infra.starhaven.fusion_off").withStyle(ChatFormatting.AQUA);
                    }
                    default -> null;
                };
            }
            case HUB -> {
                HubConsole c = at(player, ref, HubConsole.class);
                if (c == null) return;
                result = hubAction(player, c, action, arg);
            }
            case PROJECT -> {
                ProjectConsole c = at(player, ref, ProjectConsole.class);
                if (c == null) return;
                result = switch (action) {
                    case "begin" -> c.begin(player, arg);
                    case "deliver" -> c.deliver(player);
                    case "abandon" -> c.abandon(player);
                    default -> null;
                };
            }
            default -> {
                return;
            }
        }
        if (result != null && !result.getString().isEmpty()) player.displayClientMessage(result, true);
        send(player, ref, false);
    }

    @Nullable
    private static Component hubAction(ServerPlayer player, HubConsole c, String action, String arg) {
        InfraData.Hub hub = c.hub();
        if (hub == null) return null;
        var server = player.server;
        ServerLevel level = (ServerLevel) player.level();
        boolean manage = player.getUUID().equals(hub.owner) || hub.owner == null || player.hasPermissions(2);
        VesselRecord moored = Hubs.moored(server, hub);
        switch (action) {
            case "service" -> {
                if (moored == null) return null;
                if (!Odysseys.role(moored, player.getUUID()).canModify()) return Component.translatable("odyssey.starhaven.crew_only").withStyle(ChatFormatting.GOLD);
                c.setService(!c.service());
                return Component.translatable(c.service() ? "infra.starhaven.service_started" : "infra.starhaven.service_ended", moored.name)
                    .withStyle(ChatFormatting.GREEN);
            }
            case "board" -> {
                if (moored != null) Odysseys.board(player, moored);
                return null;
            }
            case "moor" -> {
                VesselRecord v;
                try {
                    v = SpaceData.get(server).vessel(Integer.parseInt(arg));
                } catch (NumberFormatException e) {
                    return null;
                }
                if (v == null || v.shipClass != ShipClass.ODYSSEY) return null;
                Component why = Hubs.moor(player, level, hub, v);
                if (why != null) return why.copy().withStyle(ChatFormatting.GOLD);
                c.refresh(level, true);
                return Component.translatable("infra.starhaven.moored", v.name, hub.name).withStyle(ChatFormatting.GREEN);
            }
            case "rename" -> {
                if (!manage) return null;
                String n = arg == null ? "" : arg.trim();
                if (n.isEmpty()) return null;
                hub.name = n.substring(0, Math.min(32, n.length()));
                InfraData.get(server).touch();
                return Component.translatable("infra.starhaven.renamed", hub.name).withStyle(ChatFormatting.GREEN);
            }
            case "access" -> {
                if (!manage) return null;
                hub.open = !hub.open;
                InfraData.get(server).touch();
                return Component.translatable(hub.open ? "infra.starhaven.now_open" : "infra.starhaven.now_crew").withStyle(ChatFormatting.GREEN);
            }
            default -> {
                return null;   // "refresh" and anything unknown: just send fresh figures
            }
        }
    }
}
