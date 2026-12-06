package com.starhaven.odyssey;

import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModItems;
import com.starhaven.space.Shipyard;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.Upgrade;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server side of the Odyssey's screens (one generic, server-driven screen with pages): the bridge (status,
 * destinations, the departure check, the journey), people (roles, invitations, boarding, berths), engineering
 * (reactor, fuel, hull, engine upgrades), life support, and the Flagship Yard. The server sends lines and buttons; the
 * client sends back named actions, validated here (aboard that ship, role, distance).
 */
public final class OdysseyPanels {

    public static final String KIND = "odyssey";
    public static final String BRIDGE = "bridge", ROLES = "roles", REACTOR = "reactor", LIFE = "life", YARD = "yard";
    /** Stage 6D: the engine page (every engine for the flagship, with real example journeys). */
    public static final String ENGINES = "engines";
    /** Stage 6D: a bottom button the client handles itself: open the galaxy map in planning mode for this ship. */
    public static final String GALAXY_ACTION = "galaxy";

    // UiTheme colours (common code must not touch client classes)
    static final int TEXT = 0xFFE9F3F6, DIM = 0xFF92A9B8, CYAN = 0xFF7FE6F2, GO = 0xFF6BD66B, NO_GO = 0xFFF0624F, ORANGE = 0xFFF2922E,
        BLUE = 0xFF5BC8F5, AIR = 0xFF8FE3FF;

    /** The destination each player has plotted on the bridge (not saved: a screen selection). */
    private static final Map<UUID, String> PLOTTED = new HashMap<>();

    private OdysseyPanels() {}

    // ------------------------------------------------------------------ opening

    public static void open(ServerPlayer player, String page) {
        VesselRecord v = Odysseys.of(player);
        if (v == null) {
            player.displayClientMessage(Component.translatable("odyssey.starhaven.not_aboard").withStyle(ChatFormatting.GOLD), true);
            return;
        }
        CompoundTag ref = new CompoundTag();
        ref.putInt("vessel", v.id);
        ref.putString("page", page);
        send(player, ref, true);
        Hints.show(player, page.equals(LIFE) ? "odyssey_life_support" : "odyssey_bridge");
    }

    public static void openYard(ServerPlayer player, BlockPos pos) {
        CompoundTag ref = new CompoundTag();
        ref.put("pos", NbtUtils.writeBlockPos(pos));
        ref.putString("page", YARD);
        send(player, ref, true);
        Hints.show(player, "odyssey_yard");
    }

    public static void send(ServerPlayer player, CompoundTag ref, boolean open) {
        CompoundTag data = build(player, ref);
        if (data == null) return;
        if (open && player.containerMenu != player.inventoryMenu) player.closeContainer();
        data.put("ref", ref);
        ModNetwork.sendPanel(player, KIND, data, open);
    }

    // ------------------------------------------------------------------ page building

    /** Lines and buttons of one page (Stage 6I: public, the infrastructure panels use the same screen). */
    public static final class Page {
        public final CompoundTag tag = new CompoundTag();
        final ListTag lines = new ListTag(), buttons = new ListTag(), tabs = new ListTag();
        public final ServerPlayer player;

        public Page(ServerPlayer player, Component title, String page) {
            this.player = player;
            tag.putString("title", json(title));
            tag.putString("page", page);
            tag.put("lines", lines);
            tag.put("buttons", buttons);
            tag.put("tabs", tabs);
        }

        public String json(Component c) {
            return Component.Serializer.toJson(c, player.registryAccess());
        }

        public CompoundTag line(Component text, int colour) {
            CompoundTag l = new CompoundTag();
            l.putString("t", json(text));
            l.putInt("c", colour);
            lines.add(l);
            return l;
        }

        public void head(Component text) {
            line(text, CYAN).putBoolean("h", true);
        }

        public void bar(Component text, double fill, int colour) {
            CompoundTag l = line(text, TEXT);
            l.putFloat("bar", (float) Math.max(0, Math.min(1, fill)));
            l.putInt("bc", colour);
        }

        public CompoundTag rowButton(CompoundTag line, String action, String arg, Component label, boolean active) {
            String k = line.contains("a") ? "2" : "";
            line.putString("a" + k, action);
            line.putString("g" + k, arg);
            line.putString("l" + k, json(label));
            line.putBoolean("on" + k, active);
            return line;
        }

        public void button(String action, String arg, Component label, boolean active) {
            CompoundTag b = new CompoundTag();
            b.putString("a", action);
            b.putString("g", arg);
            b.putString("l", json(label));
            b.putBoolean("on", active);
            buttons.add(b);
        }

        public void tab(String page, Component label) {
            CompoundTag t = new CompoundTag();
            t.putString("k", page);
            t.putString("l", json(label));
            tabs.add(t);
        }

        public void input(String action, Component hint, String value) {
            CompoundTag i = new CompoundTag();
            i.putString("a", action);
            i.putString("l", json(hint));
            i.putString("v", value);
            tag.put("input", i);
        }
    }

    @Nullable
    private static VesselRecord vessel(ServerPlayer player, CompoundTag ref) {
        if (!ref.contains("vessel")) return null;
        VesselRecord v = SpaceData.get(player.server).vessel(ref.getInt("vessel"));
        return v != null && Odysseys.of(player) == v ? v : null;
    }

    @Nullable
    private static FlagshipYardBlockEntity yard(ServerPlayer player, CompoundTag ref) {
        BlockPos pos = NbtUtils.readBlockPos(ref, "pos").orElse(null);
        if (pos == null || player.distanceToSqr(pos.getCenter()) > 100) return null;
        return player.level().getBlockEntity(pos) instanceof FlagshipYardBlockEntity y ? y : null;
    }

    @Nullable
    public static CompoundTag build(ServerPlayer player, CompoundTag ref) {
        String page = ref.getString("page");
        if (page.equals(YARD)) {
            FlagshipYardBlockEntity y = yard(player, ref);
            return y == null ? null : yardPage(player, y).tag;
        }
        VesselRecord v = vessel(player, ref);
        if (v == null) return null;
        Page p = new Page(player, Component.literal(v.name), page);
        p.tab(BRIDGE, Component.translatable("odyssey.starhaven.tab.bridge"));
        p.tab(ROLES, Component.translatable("odyssey.starhaven.tab.people"));
        p.tab(REACTOR, Component.translatable("odyssey.starhaven.tab.engineering"));
        p.tab(LIFE, Component.translatable("odyssey.starhaven.tab.life"));
        p.tab(ENGINES, Component.translatable("propulsion.starhaven.tab_engines"));
        switch (page) {
            case ROLES -> roles(p, v);
            case REACTOR -> engineering(p, v);
            case LIFE -> life(p, v);
            case ENGINES -> engines(p, v);
            default -> bridge(p, v);
        }
        return p.tag;
    }

    private static String fmt(long n) {
        return String.format("%,d", n);
    }

    private static Component place(String where) {
        if (where.equals("transit")) return Component.translatable("odyssey.starhaven.in_transit");
        if (where.equals("offline")) return Component.translatable("odyssey.starhaven.offline");
        return Planets.byId(where).map(Planet::displayName).orElse(Component.literal(where));
    }

    private static void status(Page p, VesselRecord v, int aboard) {
        Component state = Component.translatable("engineering.starhaven.state." + v.state.name().toLowerCase());
        p.line(Component.translatable("odyssey.starhaven.where", v.planet().displayName(), state, Odysseys.role(v, p.player.getUUID()).displayName()), DIM);
        p.bar(Component.translatable("dock.starhaven.ship_fuel", v.fuel, v.stats().fuelCapacity()), v.fuel / (double) v.stats().fuelCapacity(), ORANGE);
        p.bar(Component.translatable("dock.starhaven.ship_energy", fmt(v.energy), fmt(v.stats().energyCapacity())), v.energy / (double) v.stats().energyCapacity(), BLUE);
        p.bar(Component.translatable("odyssey.starhaven.air_line", fmt(v.oxygen), fmt(v.oxygenCapacity()),
            com.starhaven.survival.Oxygen.time((int) Math.min(Integer.MAX_VALUE, Odysseys.airSeconds(v, aboard))), aboard), v.oxygen / (double) Math.max(1, v.oxygenCapacity()), AIR);
    }

    private static void bridge(Page p, VesselRecord v) {
        var server = p.player.server;
        var aboard = Odysseys.aboard(server, v);
        boolean fly = Odysseys.role(v, p.player.getUUID()).canFly();
        status(p, v, aboard.size());
        if (v.state != VesselRecord.State.LANDED) {
            Planet to = v.destination == null ? v.planet() : v.destination.planetOrEarth();
            int left = v.state == VesselRecord.State.LAUNCHING ? v.transitTicks : Odysseys.remaining(v);
            p.head(Component.translatable("odyssey.starhaven.journey_head", v.journey, to.displayName()));
            if (v.state == VesselRecord.State.TRANSIT) {
                p.bar(Component.translatable("odyssey.starhaven.eta", Travel.duration(left)), v.stateTicks / (double) Math.max(1, v.transitTicks), GO);
            } else {
                p.line(Component.translatable(v.state == VesselRecord.State.LAUNCHING ? "odyssey.starhaven.burning" : "odyssey.starhaven.approaching"), TEXT);
            }
            p.line(Component.translatable("odyssey.starhaven.participants", names(v, v.participants)), DIM);
            p.line(Component.translatable("odyssey.starhaven.walk_free"), DIM);
            return;
        }
        String plotted = PLOTTED.get(p.player.getUUID());
        Planet target = plotted == null ? null : Planets.byId(plotted).orElse(null);
        if (target != null && !target.equals(v.planet())) {
            Odysseys.Check c = Odysseys.check(server, v, target, p.player);
            p.head(Component.translatable("odyssey.starhaven.check_head", target.displayName()));
            p.line(Component.translatable("odyssey.starhaven.check_cost", c.route().fuel(), v.fuel, Travel.duration(c.route().ticks()),
                fmt(c.route().km())), c.fuelOk() ? TEXT : NO_GO);
            p.line(Component.translatable("odyssey.starhaven.check_energy", fmt(c.energyNeeded()), fmt(v.energy),
                Component.translatable(v.reactorOn ? "status.starhaven.on" : "status.starhaven.off")), c.energyOk() ? TEXT : NO_GO);
            p.line(Component.translatable("odyssey.starhaven.check_air", fmt(c.oxygenNeeded()), fmt(v.oxygen)), c.oxygenOk() ? TEXT : NO_GO);
            p.line(Component.translatable("odyssey.starhaven.check_aboard", c.aboard().size(), String.join(", ", c.aboard())), GO);
            for (String a : c.crewAway()) {
                String[] s = a.split("\\|", 2);
                p.line(Component.translatable("odyssey.starhaven.check_away", s[0], dim(s[1])), ORANGE);
            }
            for (String a : c.shuttlesAway()) {
                String[] s = a.split("\\|", 2);
                p.line(Component.translatable("odyssey.starhaven.check_shuttle_away", s[0], place(s[1])), ORANGE);
            }
            for (String a : c.docked()) {
                String[] s = a.split("\\|", 2);
                p.line(Component.translatable("odyssey.starhaven.check_docked", s[1], s[0]), DIM);
            }
            Component moor = com.starhaven.infra.Hubs.routeNote(server, v.owner, target);   // Stage 6I: a hub to moor at
            if (moor != null) p.line(moor, CYAN);
            if (c.problem() != null) p.line(c.problem(), NO_GO);
            else if (c.needsConfirm()) p.line(Component.translatable("odyssey.starhaven.check_confirm"), ORANGE);
            else p.line(Component.translatable("odyssey.starhaven.check_ready"), GO);
            boolean ok = fly && c.problem() == null;
            if (c.needsConfirm()) p.button("depart_confirm", target.id(), Component.translatable("odyssey.starhaven.depart_confirm"), ok);
            else p.button("depart", target.id(), Component.translatable("odyssey.starhaven.depart"), ok);
            p.button("clear", "", Component.translatable("odyssey.starhaven.cancel"), true);
            if (!fly) p.line(Component.translatable("odyssey.starhaven.pilots_only"), DIM);
        }
        planLines(p, v, fly);
        p.button(GALAXY_ACTION, "", Component.translatable("propulsion.starhaven.galaxy_button"), true);
        p.head(Component.translatable("odyssey.starhaven.destinations"));
        for (Odysseys.Route r : Odysseys.routes(server, v, p.player)) {
            Component text = Component.translatable("odyssey.starhaven.route", r.planet().displayName(), fmt(r.fuel()), Travel.duration(r.ticks()),
                r.depots() > 0 ? Component.translatable("odyssey.starhaven.route_depots", r.depots(), fmt(r.depotFuel())) : Component.translatable("odyssey.starhaven.route_no_depot"));
            CompoundTag l = p.line(text, r.problem() == null ? TEXT : DIM);
            p.rowButton(l, "plot", r.planet().id(), Component.translatable("odyssey.starhaven.plot"), fly);
            if (r.problem() != null) p.line(Component.literal("   ").append(r.problem()), ORANGE);
            Component hub = com.starhaven.infra.Hubs.routeNote(server, v.owner, r.planet());   // Stage 6I
            if (hub != null) p.line(Component.literal("   ").append(hub), CYAN);
        }
    }

    /** Stage 6D: the route plan made on the galaxy map, leg by leg, each with a Plot button (advisory: nothing flies by itself). */
    private static void planLines(Page p, VesselRecord v, boolean fly) {
        var stops = com.starhaven.propulsion.RoutePlan.stops(p.player.getUUID());
        if (stops.isEmpty()) {
            p.line(Component.translatable("propulsion.starhaven.plan.none_bridge"), DIM);
            return;
        }
        var r = com.starhaven.propulsion.RoutePlan.evaluate(p.player, com.starhaven.propulsion.RoutePlan.craft(v), stops);
        p.head(Component.translatable("propulsion.starhaven.plan.head", r.legs().size(), Travel.duration(r.totalTicks()), fmt(r.totalFuel())));
        int i = 1;
        for (var l : r.legs()) {
            Component energy = l.energy() > 0 ? Component.translatable("propulsion.starhaven.example_energy", fmt(l.energy())) : Component.empty();
            CompoundTag line = p.line(Component.translatable("propulsion.starhaven.plan.leg", i, l.from().displayName(), l.to().displayName(),
                Travel.duration(l.ticks()), fmt(l.fuel()), energy), l.problem() == null ? TEXT : NO_GO);
            p.rowButton(line, "plot", l.to().id(), Component.translatable("odyssey.starhaven.plot"), fly && l.to().orbit() && !l.to().equals(v.planet()));
            if (l.problem() != null) p.line(Component.literal("   ").append(l.problem()), NO_GO);
            else if (l.warning() != null) p.line(Component.literal("   ").append(l.warning()), ORANGE);
            if (!l.refuel().isEmpty()) p.line(Component.literal("   ").append(Component.translatable("propulsion.starhaven.plan.refuel", join(l.refuel()))), CYAN);
            if (!l.dangers().isEmpty()) p.line(Component.literal("   ").append(Component.translatable("propulsion.starhaven.plan.dangers", join(l.dangers()))), DIM);
            i++;
        }
        if (r.back() != null) {
            var b = r.back();
            p.line(Component.translatable("propulsion.starhaven.plan.back", b.to().displayName(), fmt(b.fuel()), Travel.duration(b.ticks()), fmt(b.fuelAfter())),
                b.problem() == null ? TEXT : ORANGE);
            if (b.problem() != null) p.line(Component.literal("   ").append(b.problem()), ORANGE);
        }
        p.line(Component.translatable("propulsion.starhaven.plan.advisory"), DIM);
    }

    private static Component join(java.util.List<Component> parts) {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) out.append(", ");
            out.append(parts.get(i));
        }
        return out;
    }

    /** Stage 6D: the Odyssey's engine page: the fitted drives with real examples, then every engine it can take. */
    private static void engines(Page p, VesselRecord v) {
        var s = v.stats();
        for (var l : com.starhaven.propulsion.EngineSheet.fitted(s)) p.line(l.text(), l.colour());
        p.line(Component.translatable("propulsion.starhaven.odyssey_help"), DIM);
        for (var e : com.starhaven.propulsion.Propulsion.Engine.values()) {
            if (!e.fits(v.shipClass)) continue;
            int have = e.upgrade == null ? -1 : Shipyard.have(p.player, e.upgrade.item());
            var lines = com.starhaven.propulsion.EngineSheet.engine(v.shipClass, s.upgrades(), e, have);
            for (int i = 0; i < lines.size(); i++) {
                if (i == 0) p.head(lines.get(i).text());
                else p.line(lines.get(i).text(), lines.get(i).colour());
            }
        }
    }

    private static Component dim(String where) {
        if (where.equals("offline")) return Component.translatable("odyssey.starhaven.offline");
        for (Planet pl : Planets.ALL) if (pl.dimension().location().getPath().equals(where)) return pl.displayName();
        if (where.equals("vessel_interiors")) return Component.translatable("odyssey.starhaven.another_vessel");
        return Component.literal(where);
    }

    private static String names(VesselRecord v, java.util.Collection<UUID> ids) {
        StringBuilder b = new StringBuilder();
        for (UUID u : ids) {
            if (!b.isEmpty()) b.append(", ");
            b.append(v.names.getOrDefault(u, "?"));
        }
        return b.isEmpty() ? "—" : b.toString();
    }

    private static void roles(Page p, VesselRecord v) {
        var server = p.player.server;
        Role mine = Odysseys.role(v, p.player.getUUID());
        boolean manage = mine.canManage();
        boolean owner = p.player.getUUID().equals(v.owner);
        p.line(Component.translatable("odyssey.starhaven.owner_line", v.names.getOrDefault(v.owner, "?")), CYAN);
        CompoundTag pub = p.line(Component.translatable(v.publicBoarding ? "odyssey.starhaven.boarding_public" : "odyssey.starhaven.boarding_invited"), TEXT);
        p.rowButton(pub, "public", "", Component.translatable("odyssey.starhaven.toggle"), manage);
        p.head(Component.translatable("odyssey.starhaven.people_head"));
        for (Map.Entry<UUID, Role> e : v.roles.entrySet()) {
            UUID u = e.getKey();
            Role r = e.getValue();
            boolean online = server.getPlayerList().getPlayer(u) != null;
            Integer berth = Odysseys.berthOf(v, u);
            CompoundTag l = p.line(Component.translatable("odyssey.starhaven.person", v.names.getOrDefault(u, "?"), r.displayName(),
                Component.translatable(online ? "odyssey.starhaven.online" : "odyssey.starhaven.offline"),
                berth == null ? Component.literal("") : Component.translatable("odyssey.starhaven.person_berth", berth)), online ? TEXT : DIM);
            Role next = next(r, owner);
            boolean canChange = manage && (owner || r.ordinal() < Role.CAPTAIN.ordinal());
            p.rowButton(l, "role", u + "|" + next.name() + "|" + v.names.getOrDefault(u, ""), next.displayName(), canChange);
            p.rowButton(l, "role", u + "|NONE|" + v.names.getOrDefault(u, ""), Component.translatable("odyssey.starhaven.remove"), canChange);
        }
        p.head(Component.translatable("odyssey.starhaven.invite_head"));
        int shown = 0;
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            if (o.getUUID().equals(v.owner) || v.roles.containsKey(o.getUUID())) continue;
            CompoundTag l = p.line(Component.literal(o.getGameProfile().getName()), TEXT);
            p.rowButton(l, "role", o.getUUID() + "|GUEST|" + o.getGameProfile().getName(), Component.translatable("odyssey.starhaven.invite_guest"), manage);
            p.rowButton(l, "role", o.getUUID() + "|CREW|" + o.getGameProfile().getName(), Component.translatable("odyssey.starhaven.invite_crew"), manage);
            shown++;
        }
        if (shown == 0) p.line(Component.translatable("odyssey.starhaven.nobody_to_invite"), DIM);
        var crew = com.starhaven.crew.Crews.get(server).crewOf(p.player.getUUID());
        if (crew != null) p.button("crew_all", "", Component.translatable("odyssey.starhaven.grant_crew", crew.name), manage);
        p.head(Component.translatable("odyssey.starhaven.berths_head"));
        for (OdysseyLayout.Berth b : OdysseyLayout.BERTHS) {
            UUID who = v.berths.get(b.number());
            p.line(Component.translatable("odyssey.starhaven.berth_line", b.number(), who == null ? Component.translatable("odyssey.starhaven.berth_free")
                : Component.literal(v.names.getOrDefault(who, "?"))), who == null ? DIM : TEXT);
        }
        p.line(Component.translatable("odyssey.starhaven.roles_help"), DIM);
        // Stage 7H: the ship's look (colour of the lights by zone), set by the owner or captain
        p.head(Component.translatable("odyssey.starhaven.look.head"));
        for (int zone = 0; zone < OdysseyLook.ZONES.length; zone++) {
            CompoundTag l = p.line(Component.translatable("odyssey.starhaven.look.line", Component.translatable("odyssey.starhaven.look.zone."
                + OdysseyLook.ZONES[zone]), OdysseyLook.themeName(v.look, zone)), TEXT);
            p.rowButton(l, "look", String.valueOf(zone), Component.translatable("odyssey.starhaven.look.next"), manage);
        }
        if (owner) {   // Stage 6I: the owner names (and renames) the ship
            p.input("rename", Component.translatable("infra.starhaven.ship_name"), "");
            p.button("rename", "$input", Component.translatable("infra.starhaven.rename_ship"), true);
        }
    }

    private static Role next(Role r, boolean owner) {
        return switch (r) {
            case GUEST -> Role.CREW;
            case CREW -> Role.PILOT;
            case PILOT -> owner ? Role.CAPTAIN : Role.GUEST;
            default -> Role.GUEST;
        };
    }

    private static void engineering(Page p, VesselRecord v) {
        var aboard = Odysseys.aboard(p.player.server, v);
        boolean crew = Odysseys.role(v, p.player.getUUID()).canModify();
        boolean manage = Odysseys.role(v, p.player.getUUID()).canManage();
        status(p, v, aboard.size());
        p.head(Component.translatable("odyssey.starhaven.reactor_head"));
        int load = Odysseys.LIFE_SUPPORT_BASE + Odysseys.LIFE_SUPPORT_PER_PERSON * Math.max(1, aboard.size());
        CompoundTag r = p.line(Component.translatable(v.reactorOn ? "odyssey.starhaven.reactor_on" : "odyssey.starhaven.reactor_off",
            Odysseys.REACTOR_FUEL_PER_SECOND, Odysseys.REACTOR_FUEL_PER_SECOND * Odysseys.ENERGY_PER_FUEL, Odysseys.ENERGY_PER_FUEL), v.reactorOn ? GO : TEXT);
        p.rowButton(r, "reactor", "", Component.translatable("odyssey.starhaven.toggle"), crew);
        p.line(Component.translatable("odyssey.starhaven.load_line", load, com.starhaven.survival.Oxygen.time((int) Math.min(Integer.MAX_VALUE, Odysseys.powerSeconds(v, aboard.size())))), DIM);
        p.line(Component.translatable("odyssey.starhaven.reactor_help"), DIM);
        p.line(Component.translatable("dock.starhaven.ship_hull", v.condition), v.condition < 40 ? ORANGE : TEXT);
        p.button("fuel", "", Component.translatable("odyssey.starhaven.load_fuel"), crew);
        p.button("repair", "", Component.translatable("engineering.starhaven.repair", Shipyard.have(p.player, ModItems.REPAIR_KIT)),
            crew && v.condition < 100 && Shipyard.have(p.player, ModItems.REPAIR_KIT) > 0);
        p.head(Component.translatable("odyssey.starhaven.upgrades_head", v.upgrades.getContainerSize()));
        for (int i = 0; i < v.upgrades.getContainerSize(); i++) {
            Upgrade u = Upgrade.of(v.upgrades.getItem(i));
            if (u == null) continue;
            CompoundTag l = p.line(Component.translatable("odyssey.starhaven.upgrade_line", u.item().getDescription(), u.effect()), GO);
            p.rowButton(l, "remove", String.valueOf(i), Component.translatable("odyssey.starhaven.remove"), manage);
        }
        for (Upgrade u : Upgrade.values()) {
            if (!u.fits(v.shipClass) || Shipyard.have(p.player, u.item()) <= 0) continue;
            CompoundTag l = p.line(Component.translatable("odyssey.starhaven.upgrade_have", u.item().getDescription(), u.effect()), TEXT);
            p.rowButton(l, "install", u.id(), Component.translatable("odyssey.starhaven.install"), manage);
        }
        p.line(Component.translatable("odyssey.starhaven.upgrades_help"), DIM);
    }

    private static void life(Page p, VesselRecord v) {
        var aboard = Odysseys.aboard(p.player.server, v);
        int n = Math.max(1, aboard.size());
        boolean crew = Odysseys.role(v, p.player.getUUID()).canModify();
        status(p, v, aboard.size());
        p.head(Component.translatable("odyssey.starhaven.life_head"));
        // offline: say why (no power, or power but no air to breathe)
        String off = v.energy <= 0 ? "engineering.starhaven.life_off" : "odyssey.starhaven.life_off_air";
        p.line(Component.translatable(v.lifeSupportOnline() ? "engineering.starhaven.life_ok" : off), v.lifeSupportOnline() ? GO : NO_GO);
        long air = Odysseys.airSeconds(v, n);
        p.line(Component.translatable("odyssey.starhaven.life_hours", aboard.size(), String.format("%.1f", air / 3600.0),
            com.starhaven.survival.Oxygen.time((int) Math.min(Integer.MAX_VALUE, air))), air < 600 ? ORANGE : TEXT);
        p.line(Component.translatable("odyssey.starhaven.life_draw", n, Odysseys.LIFE_SUPPORT_BASE + Odysseys.LIFE_SUPPORT_PER_PERSON * n), DIM);
        p.bar(Component.translatable("odyssey.starhaven.water_line", v.water, v.waterCapacity(), com.starhaven.config.StarhavenConfig.WATER_TO_OXYGEN.get()),
            v.water / (double) v.waterCapacity(), 0xFF4FA3D6);
        p.line(Component.translatable("odyssey.starhaven.electrolyser", Odysseys.ELECTROLYSIS_RATE, Odysseys.ELECTROLYSIS_ENERGY), DIM);
        if (v.water > 0 && v.energy < Odysseys.electrolysisReserve(v)) {
            p.line(Component.translatable("odyssey.starhaven.electrolyser_paused", String.format("%,d", Odysseys.electrolysisReserve(v))), ORANGE);
        }
        p.line(Component.translatable("odyssey.starhaven.taps_help", PowerTapBlockEntity.RATE, OxygenTapBlockEntity.RATE), DIM);
        p.button("water", "", Component.translatable("engineering.starhaven.load_water"), crew && v.water < v.waterCapacity());
    }

    private static Page yardPage(ServerPlayer player, FlagshipYardBlockEntity y) {
        Page p = new Page(player, Component.translatable("block.starhaven.flagship_yard"), YARD);
        Component problem = y.problem(player);
        if (!y.lastBuilt().isEmpty()) p.line(Component.translatable("odyssey.starhaven.yard_last", y.lastBuilt()), DIM);
        if (!y.ordered()) {
            p.head(Component.translatable("odyssey.starhaven.yard_new"));
            for (FlagshipYard.Stage st : FlagshipYard.STAGES) {
                StringBuilder parts = new StringBuilder();
                for (Shipyard.Part part : st.parts()) {
                    if (!parts.isEmpty()) parts.append(", ");
                    parts.append(part.count()).append(" × ").append(part.item().getDescription().getString());
                }
                p.line(Component.translatable("odyssey.starhaven.yard_stage_plan", st.title(), parts.toString()), TEXT);
            }
            p.line(Component.translatable("odyssey.starhaven.yard_time", FlagshipYard.buildTicks() / 20 / 60, FlagshipYard.PRESENCE_RANGE), DIM);
            if (problem != null) p.line(problem, NO_GO);
            else p.line(Component.translatable("odyssey.starhaven.yard_ready"), GO);
            p.input("order", Component.translatable("odyssey.starhaven.yard_name"), "");
            p.button("order", "$input", Component.translatable("odyssey.starhaven.yard_order"), problem == null);
            return p;
        }
        p.head(Component.translatable("odyssey.starhaven.yard_building", y.shipName(), y.ordererName()));
        for (int s = 0; s < FlagshipYard.STAGES.size(); s++) {
            FlagshipYard.Stage st = FlagshipYard.STAGES.get(s);
            boolean done = s < y.stage(), current = s == y.stage();
            p.line(Component.translatable(done ? "odyssey.starhaven.yard_stage_done_line" : current ? "odyssey.starhaven.yard_stage_now" : "odyssey.starhaven.yard_stage_later",
                st.title()), done ? GO : current ? CYAN : DIM);
            if (!current) continue;
            for (int i = 0; i < st.parts().size(); i++) {
                Shipyard.Part part = st.parts().get(i);
                int have = Shipyard.have(player, part.item());
                p.line(Component.translatable("odyssey.starhaven.yard_part", part.item().getDescription(), y.delivered(s, i), part.count(), have),
                    y.delivered(s, i) >= part.count() ? GO : have > 0 ? TEXT : ORANGE);
            }
        }
        if (y.building()) {
            int total = FlagshipYard.buildTicks();
            p.bar(Component.translatable("odyssey.starhaven.yard_progress", y.progress() * 100 / total, Travel.duration(Math.max(0, total - y.progress()))),
                y.progress() / (double) total, GO);
            p.line(Component.translatable("odyssey.starhaven.yard_presence", FlagshipYard.PRESENCE_RANGE), DIM);
            if (y.blocked()) p.line(Component.translatable("odyssey.starhaven.yard_no_space"), NO_GO);
        } else {
            p.button("deliver", "", Component.translatable("odyssey.starhaven.yard_deliver"), true);
        }
        if (!y.contributors().isEmpty()) p.line(Component.translatable("odyssey.starhaven.yard_contributors", String.join(", ", y.contributors())), DIM);
        return p;
    }

    // ------------------------------------------------------------------ actions

    public static void act(ServerPlayer player, CompoundTag ref, String action, String arg) {
        Component result = null;
        CompoundTag next = ref.copy();
        if (action.equals("page")) {
            next.putString("page", arg);
        } else if (ref.getString("page").equals(YARD)) {
            FlagshipYardBlockEntity y = yard(player, ref);
            if (y == null) return;
            result = switch (action) {
                case "order" -> y.order(player, arg);
                case "deliver" -> y.deliver(player);
                default -> null;
            };
        } else {
            VesselRecord v = vessel(player, ref);
            if (v == null) return;
            result = shipAction(player, v, action, arg);
        }
        if (result != null && !result.getString().isEmpty()) player.displayClientMessage(result, true);
        send(player, next, false);
    }

    @Nullable
    private static Component shipAction(ServerPlayer player, VesselRecord v, String action, String arg) {
        var server = player.server;
        Role role = Odysseys.role(v, player.getUUID());
        switch (action) {
            case "plot" -> {
                if (Planets.byId(arg).isPresent()) PLOTTED.put(player.getUUID(), arg);
                return null;
            }
            case "clear" -> {
                PLOTTED.remove(player.getUUID());
                return null;
            }
            case "depart", "depart_confirm" -> {
                Planet to = Planets.byId(arg).orElse(null);
                if (to == null) return null;
                Component why = Odysseys.launch(server, v, to, player, action.equals("depart_confirm"));
                if (why == null) {
                    PLOTTED.remove(player.getUUID());
                    return Component.translatable("odyssey.starhaven.departing_short", to.displayName()).withStyle(ChatFormatting.AQUA);
                }
                return why;
            }
            case "rename" -> {   // Stage 6I: the owner renames the ship (shell, panels, bays follow the record)
                if (!player.getUUID().equals(v.owner)) return Component.translatable("infra.starhaven.owner_only").withStyle(ChatFormatting.GOLD);
                String n = arg == null ? "" : arg.trim();
                if (n.isEmpty()) return null;
                String old = v.name;
                v.name = n.substring(0, Math.min(32, n.length()));
                SpaceData.get(server).touch();
                com.starhaven.Starhaven.LOG.info("[odyssey] '{}' renamed '{}' by its owner", old, v.name);
                return Component.translatable("infra.starhaven.ship_renamed", old, v.name).withStyle(ChatFormatting.GREEN);
            }
            case "look" -> {   // Stage 7H: the next lighting theme for a zone
                if (!role.canManage()) return Component.translatable("odyssey.starhaven.captain_only").withStyle(ChatFormatting.GOLD);
                Component set = OdysseyLook.cycle(v, arg);
                SpaceData.get(server).touch();
                return set.copy().withStyle(ChatFormatting.GREEN);
            }
            case "public" -> {
                if (!role.canManage()) return Component.translatable("odyssey.starhaven.captain_only").withStyle(ChatFormatting.GOLD);
                v.publicBoarding = !v.publicBoarding;
                SpaceData.get(server).touch();
                return Component.translatable(v.publicBoarding ? "odyssey.starhaven.boarding_public" : "odyssey.starhaven.boarding_invited").withStyle(ChatFormatting.GREEN);
            }
            case "role" -> {
                String[] a = arg.split("\\|", 3);
                if (a.length < 2) return null;
                try {
                    UUID target = UUID.fromString(a[0]);
                    Role r = a[1].equals("NONE") ? null : Role.byId(a[1]);
                    if (r == null && !a[1].equals("NONE")) return null;
                    return Odysseys.setRole(server, v, player, target, r, a.length > 2 ? a[2] : "");
                } catch (IllegalArgumentException e) {
                    return null;
                }
            }
            case "crew_all" -> {
                return Odysseys.grantCrew(server, v, player);
            }
            case "reactor" -> {
                if (!role.canModify()) return Component.translatable("odyssey.starhaven.crew_only").withStyle(ChatFormatting.GOLD);
                v.reactorOn = !v.reactorOn;
                SpaceData.get(server).touch();
                Odysseys.syncReactor(server, v);     // Stage 7J: the reactor's glow follows the switch at once
                return Component.translatable(v.reactorOn ? "odyssey.starhaven.reactor_started" : "odyssey.starhaven.reactor_stopped").withStyle(ChatFormatting.AQUA);
            }
            case "fuel" -> {
                if (!role.canModify()) return Component.translatable("odyssey.starhaven.crew_only").withStyle(ChatFormatting.GOLD);
                return Odysseys.loadFuel(player, v);
            }
            case "water" -> {
                if (!role.canModify()) return Component.translatable("odyssey.starhaven.crew_only").withStyle(ChatFormatting.GOLD);
                return Vessels.loadWater(player, v);
            }
            case "repair" -> {
                for (var s : player.getInventory().items) {
                    if (s.is(ModItems.REPAIR_KIT)) {
                        Vessels.repairWithKit(player, v, s);
                        return null;
                    }
                }
                return Component.translatable("shipyard.starhaven.need_kit").withStyle(ChatFormatting.GOLD);
            }
            case "install" -> {
                if (!role.canManage()) return Component.translatable("odyssey.starhaven.captain_only").withStyle(ChatFormatting.GOLD);
                for (Upgrade u : Upgrade.values()) if (u.id().equals(arg)) return Shipyard.install(player, v, u);
                return null;
            }
            case "remove" -> {
                if (!role.canManage()) return Component.translatable("odyssey.starhaven.captain_only").withStyle(ChatFormatting.GOLD);
                if (v.state != VesselRecord.State.LANDED) return Component.translatable("cockpit.starhaven.in_flight").withStyle(ChatFormatting.GOLD);
                try {
                    return Shipyard.remove(player, v, Integer.parseInt(arg));
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            default -> {
                return null;
            }
        }
    }
}
