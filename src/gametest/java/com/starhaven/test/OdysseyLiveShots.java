package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.odyssey.OdysseyLayout;
import com.starhaven.odyssey.OdysseyPanels;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.odyssey.Role;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.Panels;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 6 merge: real-client screenshots of a <b>real commissioned Odyssey</b> ({@code odyssey-live-shots} marker in the
 * client run directory {@code build/clientrun-odyssey}, world {@code saves/odyssey} = a copy of the phase 8/8b world, so
 * the ship was ordered, built at the Flagship Yard, commissioned, built slice by slice and fitted by the ordinary code).
 * <p>
 * The camera is the dev client's player (creative, flying, given the captain's role by the harness). The ship's owner
 * from the self-test ({@code starhaven-pilot}) joins as a server-side player to fly Scout out of the hangar. Shots: the
 * hull in Earth orbit from a spacewalk position, the bridge with the orbit outside, the hangar with Scout in bay 1,
 * Scout lifting off through the hangar field, the bridge panel's departure check with its warnings, both main
 * corridors, rooms with their machines, the life-support core panel, the deck map, the observation lounge during the
 * journey (transit sky), then the bridge and the hull in lunar orbit. Screenshots land in
 * {@code build/clientrun-odyssey/screenshots/live_*.png}.
 */
public final class OdysseyLiveShots implements ClientModInitializer {

    static final UUID PILOT_ID = UUID.fromString("5a7a7e00-0000-4000-8000-00000000c0de");
    static final String PILOT_NAME = "starhaven-pilot";

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private VesselRecord ship;
    private Dock bay1;
    private ServerPlayer owner;

    static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("odyssey-live-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private void tick(Minecraft mc) {
        if (mc.screen != null && mc.level == null) {
            String skip = net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton").getString();
            for (var child : mc.screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(skip)) {
                    b.onPress();
                    return;
                }
            }
        }
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++total > 20 * 60 * 25) {
            Starhaven.LOG.error("[liveshot] giving up after 25 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck % 200 == 0) Starhaven.LOG.warn("[liveshot] waiting {} ticks", stuck);
            if (stuck > 2400) {
                Starhaven.LOG.error("[liveshot] step never became ready; skipped");
                steps.poll();
                stuck = 0;
            }
            return;
        }
        stuck = 0;
        if (wait++ < step.delay()) return;
        wait = 0;
        steps.poll();
        try {
            step.action().run();
        } catch (Throwable t) {
            Starhaven.LOG.error("[liveshot] step failed", t);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static MinecraftServer server() {
        return Minecraft.getInstance().getSingleplayerServer();
    }

    /** The camera: the client's own player on the integrated server. */
    private static ServerPlayer camera(MinecraftServer server) {
        UUID me = Minecraft.getInstance().getUser().getProfileId();
        ServerPlayer p = server.getPlayerList().getPlayer(me);
        return p != null ? p : server.getPlayerList().getPlayers().getFirst();
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        MinecraftServer server = server();
        server.execute(() -> action.accept(camera(server)));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "live_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[liveshot] {} -> {}", name, msg.getString()));
    }

    private static void gui(boolean visible) {
        Minecraft.getInstance().options.hideGui = !visible;
    }

    private static float[] look(Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
        return new float[]{yaw, pitch};
    }

    private Vec3 local(double x, double y, double z) {
        return Vec3.atLowerCornerOf(ship.cellOrigin()).add(x, y, z);
    }

    /** Stand aboard at a local position looking at another local position. */
    private void aboard(String name, double x, double y, double z, double tx, double ty, double tz, boolean withGui) {
        then(5, () -> true, () -> {
            gui(withGui);
            Minecraft.getInstance().gui.getChat().clearMessages(false);
            Minecraft.getInstance().getToasts().clear();
        });
        then(1, () -> true, () -> onServer(p -> {
            Vec3 from = local(x, y, z);
            float[] l = look(from.add(0, 1.62, 0), local(tx, ty, tz));
            p.teleportTo(p.server.getLevel(Planets.INTERIORS_KEY), from.x, from.y, from.z, l[0], l[1]);
        }));
        then(60, () -> Minecraft.getInstance().level != null && Minecraft.getInstance().level.dimension() == Planets.INTERIORS_KEY
            && Minecraft.getInstance().screen == null, () -> shot(name));
    }

    /** Float in the ship's orbit at {@code side} blocks to its right, {@code ahead} ahead of its keel and {@code up} above. */
    private void outside(String name, double ahead, double side, double up) {
        then(5, () -> true, () -> {
            gui(false);
            Minecraft.getInstance().getToasts().clear();
        });
        then(1, () -> true, () -> onServer(p -> {
            ServerLevel orbit = p.server.getLevel(ship.dimension);
            Vec3 nose = Vec3.directionFromRotation(0, ship.yaw);
            Vec3 right = new Vec3(-nose.z, 0, nose.x);
            Vec3 centre = ship.ground.add(0, 6, 0);
            Vec3 from = ship.ground.add(nose.scale(ahead)).add(right.scale(side)).add(0, up, 0);
            float[] l = look(from.add(0, 1.62, 0), centre);
            Starhaven.LOG.info("[liveshot] {}: ship at {} yaw {} in {}, camera at {}", name, ship.ground, ship.yaw, ship.dimension.location(), from);
            p.teleportTo(orbit, from.x, from.y, from.z, l[0], l[1]);
        }));
        then(140, () -> Minecraft.getInstance().level != null && Minecraft.getInstance().level.dimension() == ship.dimension
            && Minecraft.getInstance().screen == null, () -> shot(name));
    }

    private static ServerPlayer join(MinecraftServer server, UUID id, String name) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(id, name), false);
        ServerPlayer player = new ServerPlayer(server, server.overworld(), cookie.gameProfile(), ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    private CompoundTag ref(String page) {
        CompoundTag r = new CompoundTag();
        r.putInt("vessel", ship.id);
        r.putString("page", page);
        return r;
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && server() != null;
        BooleanSupplier playing = () -> inWorld.getAsBoolean() && Minecraft.getInstance().screen == null;
        then(80, inWorld, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.fov().set(80);
            onServer(p -> {
                ship = Odysseys.all(p.server).stream().findFirst().orElse(null);
                if (ship == null) {
                    Starhaven.LOG.error("[liveshot] no Odyssey in this world: copy the phase 8/8b world into saves/odyssey");
                    Minecraft.getInstance().execute(() -> Minecraft.getInstance().stop());
                    return;
                }
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.getAbilities().invulnerable = true;
                p.onUpdateAbilities();
                p.getInventory().clearContent();
                ship.roles.put(p.getUUID(), Role.CAPTAIN);   // harness: the camera is the ship's captain
                ship.names.put(p.getUUID(), p.getGameProfile().getName());
                bay1 = Odysseys.bays(p.server, ship).getFirst();
                SpaceData.get(p.server).touch();
                Starhaven.LOG.info("[liveshot] ship '{}' vessel {} cell {} in {} at {} state {}; fuel {}, O2 {}, E {}", ship.name, ship.id, ship.cell,
                    ship.dimension.location(), ship.ground, ship.state, ship.fuel, ship.oxygen, ship.energy);
            });
        });
        then(20, () -> ship != null, () -> {});

        // Two parts (the sandbox's memory is shared, so a shorter client run is less likely to be stopped): part 1 (default)
        // = Earth orbit, the hangar, Scout's departure, the panels and the rooms; part 2 (marker odyssey-live-part2 in
        // the run directory, on a fresh copy of the same world) = the journey to lunar orbit and the shots there.
        if (Files.exists(Path.of("odyssey-live-part2"))) {
            planJourney(playing);
            return;
        }
        // Stage 6J (marker odyssey-live-part3): an interstellar journey Earth orbit -> Elysian orbit seen from the
        // observation lounge, then the Odyssey in the new system's orbit
        if (Files.exists(Path.of("odyssey-live-part3"))) {
            planInterstellar(playing);
            return;
        }
        // ---- Earth orbit: the hull from a spacewalk, then aboard
        outside("exterior_earth_orbit_side", -10, 105, 22);
        outside("exterior_earth_orbit_bow", 85, 45, 14);
        outside("exterior_earth_orbit_stern", -100, -40, 26);
        aboard("bridge_earth_orbit", 24.5, 9, 14.5, 33.5, 11, 1, false);
        aboard("bridge_helm", 27.5, 8, 9.5, 31.5, 8.5, 4.5, false);
        aboard("hangar_kestrel_bay1", 29.5, 3, 63.5, 20.5, 2.5, 70.5, false);
        aboard("hangar_floor", 31.5, 1, 87.5, 22, 3, 70.5, false);

        // ---- Scout leaves the hangar through the field (the owner flies, the camera watches from the floor)
        then(5, playing, () -> onServer(p -> {
            owner = join(p.server, PILOT_ID, PILOT_NAME);
            owner.setGameMode(GameType.SURVIVAL);
            ServerLevel in = p.server.getLevel(Planets.INTERIORS_KEY);
            SkylarkEntity scout = Docks.shuttleAt(in, bay1);
            if (scout == null) {
                Starhaven.LOG.error("[liveshot] no shuttle in bay 1");
                return;
            }
            int moved = 0;
            for (int i = 0; i < 30; i++) moved += com.starhaven.odyssey.BayService.service(ship, scout)[0];   // 30 s of bay service
            Starhaven.LOG.info("[liveshot] bay service moved {} fuel from the ship into Scout (ship now {})", moved, ship.fuel);
            Vec3 from = local(30.5, 1, 78.5);
            float[] l = look(from.add(0, 1.62, 0), scout.position().add(0, 6, 0));
            p.teleportTo(in, from.x, from.y, from.z, l[0], l[1]);
            owner.teleportTo(in, scout.getX() + 3.5, scout.getY(), scout.getZ(), 90, 0);
            scout.interact(owner, InteractionHand.MAIN_HAND);
            CompoundTag nref = new CompoundTag();
            nref.putInt("ship", scout.getId());
            Panels.act(owner, Panels.NAV, nref, "launch", Destination.surface(Planets.MOON).encode());
            Starhaven.LOG.info("[liveshot] Scout {} with {} fuel: state {}", scout.getUUID(), scout.fuel(), scout.state());
        }));
        then(30, playing, () -> shot("shuttle_departing_1"));
        then(30, playing, () -> shot("shuttle_departing_2"));
        then(40, playing, () -> shot("shuttle_departing_3"));

        // ---- the bridge: plot lunar orbit; the departure check warns (the owner and Scout are away)
        aboard("bridge_stations", 40.5, 8, 14.5, 31.5, 9, 3.5, false);
        then(5, playing, () -> onServer(p -> {
            Minecraft.getInstance().execute(() -> gui(true));
            Vec3 at = local(31.5, 8, 6.5);
            p.teleportTo(p.server.getLevel(Planets.INTERIORS_KEY), at.x, at.y, at.z, 180, 20);
            OdysseyPanels.act(p, ref(OdysseyPanels.BRIDGE), "plot", "lunar_orbit");
            OdysseyPanels.open(p, OdysseyPanels.BRIDGE);
        }));
        then(40, () -> Minecraft.getInstance().screen != null, () -> shot("bridge_panel_departure_check"));
        then(5, () -> true, () -> Minecraft.getInstance().setScreen(null));

        // ---- life support: the room and the core's panel
        aboard("life_support_room", 53.5, 1, 35.8, 48.5, 1.6, 37.5, false);
        then(5, playing, () -> onServer(p -> {
            Minecraft.getInstance().execute(() -> gui(true));
            Vec3 at = local(48.5, 1, 39.5);
            p.teleportTo(p.server.getLevel(Planets.INTERIORS_KEY), at.x, at.y, at.z, 180, 25);
            OdysseyPanels.open(p, OdysseyPanels.LIFE);
        }));
        then(40, () -> Minecraft.getInstance().screen != null, () -> shot("life_support_panel"));
        then(5, () -> true, () -> Minecraft.getInstance().setScreen(null));

        // ---- while parked: the lower corridor and rooms with their machines
        aboard("corridor_lower", 31.5, 1, 30.5, 31.5, 2.5, 44.5, false);
        aboard("lab", 26.5, 8, 43.5, 15, 9, 33, false);
        aboard("medical", 36.5, 8, 43.5, 47, 9, 33, false);
        aboard("hydroponics", 26.5, 1, 44.5, 10, 1.5, 33, false);
        aboard("workshop", 41.5, 1, 27.5, 52, 2, 19, false);
        aboard("reactor", 21.5, 1, 93.5, 31.5, 3, 96.5, false);
        aboard("engineering", 37.5, 8, 103.5, 28, 3, 112, false);
        aboard("galley", 22.5, 8, 101.5, 45, 9, 94, false);
        aboard("berth", 6.5, 8, 62.5, 1.5, 9.5, 60, false);
        aboard("embarkation", 31.5, 1, 16.5, 31.5, 2, 3, false);
        then(20, () -> true, () -> {
            Starhaven.LOG.info("[liveshot] part 1 done");
            Minecraft.getInstance().stop();
        });
    }

    /** Sets the crossing's progress (harness: a 28-minute crossing is shot at 10/50/90 %; the server runs on from there). */
    private void progress(float f) {
        then(5, () -> ship.state == VesselRecord.State.TRANSIT, () -> onServer(p -> {
            ship.stateTicks = (int) (ship.transitTicks * f);
            SpaceData.get(p.server).touch();
            Starhaven.LOG.info("[liveshot] journey progress set to {} % ({} of {} ticks)", (int) (f * 100), ship.stateTicks, ship.transitTicks);
        }));
        then(100, () -> true, () -> {});   // let the clients' journey view catch up
    }

    private void planInterstellar(BooleanSupplier playing) {
        aboard("interstellar_helm_before", 27.5, 8, 9.5, 31.5, 8.5, 4.5, false);
        then(5, playing, () -> onServer(p -> {
            // harness (reported): the Interstellar Drive goes into a free upgrade slot, tanks and battery are filled, the
            // captain learns the Elysian route (as from a charted observatory survey); the departure itself is the real
            // bridge action with its real checks
            for (int i = 0; i < ship.upgrades.getContainerSize(); i++) {
                if (ship.upgrades.getItem(i).isEmpty()) {
                    ship.upgrades.setItem(i, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.UPGRADE_INTERSTELLAR_DRIVE));
                    break;
                }
            }
            ship.fuel = ship.stats().fuelCapacity();
            ship.energy = Math.max(ship.energy, 300_000);
            ship.oxygen = Math.max(ship.oxygen, 20_000);
            if (!ship.reactorOn) OdysseyPanels.act(p, ref(OdysseyPanels.REACTOR), "reactor", "");
            com.starhaven.discovery.Discoveries.unlock(p, "research_route_elysian");
            SpaceData.get(p.server).touch();
            OdysseyPanels.act(p, ref(OdysseyPanels.BRIDGE), "depart_confirm", "elysian_orbit");
            Starhaven.LOG.info("[liveshot] interstellar departure: state {}, transit {} ticks, fuel {}, from {}", ship.state, ship.transitTicks,
                ship.fuel, ship.transitFrom);
        }));
        then(20, () -> ship.state == VesselRecord.State.TRANSIT, () -> Starhaven.LOG.info("[liveshot] crossing to Elysian ({} ticks)", ship.transitTicks));
        for (float f : new float[]{0.1f, 0.5f, 0.9f}) {
            String pct = String.valueOf((int) (f * 100));
            progress(f);
            aboard("interstellar_" + pct + "_observation", 31.5, 8, 51.5, 0, 11, 51.5, false);
            aboard("interstellar_" + pct + "_dome", 31.5, 8, 48.5, 31.5, 18, 54.5, false);
            aboard("interstellar_" + pct + "_lounge", 52.5, 8, 47.5, 20, 9, 56.5, false);
            aboard("interstellar_" + pct + "_bridge", 24.5, 9, 14.5, 33.5, 11, 1, false);
        }
        progress(0.995f);
        then(20, () -> ship.state == VesselRecord.State.LANDED && ship.dimension.equals(Planets.ELYSIAN_ORBIT_KEY),
            () -> Starhaven.LOG.info("[liveshot] arrived in Elysian orbit at {}", ship.ground));
        aboard("elysian_orbit_bridge", 24.5, 9, 14.5, 33.5, 11, 1, false);
        aboard("elysian_orbit_observation", 31.5, 8, 51.5, 62, 11, 51.5, false);
        aboard("elysian_orbit_dome", 31.5, 8, 48.5, 31.5, 18, 54.5, false);
        outside("exterior_elysian_orbit_side", -10, 105, 22);
        outside("exterior_elysian_orbit_bow", 85, 45, 14);
        outside("exterior_elysian_orbit_below", 0, 60, -30);
        then(20, () -> true, () -> {
            Starhaven.LOG.info("[liveshot] part 3 done");
            Minecraft.getInstance().stop();
        });
    }

    private void planJourney(BooleanSupplier playing) {
        aboard("helm_before_departure", 27.5, 8, 9.5, 31.5, 8.5, 4.5, false);   // aboard, on the bridge, before departing
        then(5, playing, () -> onServer(p -> {
            // harness: the phase 8b ship arrives with its battery below a tenth (electrolyser paused, air running out);
            // the camera switches the reactor on (real) and the harness charges the battery to 150,000 E (reported)
            OdysseyPanels.act(p, ref(OdysseyPanels.REACTOR), "reactor", "");
            ship.energy = Math.max(ship.energy, 150_000);
            Starhaven.LOG.info("[liveshot] harness: battery set to {} E, reactor on {}; air {}", ship.energy, ship.reactorOn, ship.oxygen);
        }));
        then(100, playing, () -> Starhaven.LOG.info("[liveshot] air {} O2, battery {} E before departure", ship.oxygen, ship.energy));
        // ---- depart for lunar orbit (confirmed); the observation lounge, the upper corridor and the deck map in transit
        then(10, playing, () -> onServer(p -> {
            OdysseyPanels.act(p, ref(OdysseyPanels.BRIDGE), "depart_confirm", "lunar_orbit");
            Starhaven.LOG.info("[liveshot] departing: state {}, transit {} ticks", ship.state, ship.transitTicks);
        }));
        then(10, () -> ship.state == VesselRecord.State.TRANSIT, () -> Starhaven.LOG.info("[liveshot] in transit ({} ticks)", ship.transitTicks));
        aboard("observation_transit", 31.5, 8, 51.5, 0, 11, 51.5, false);
        aboard("observation_dome_transit", 31.5, 8, 48.5, 31.5, 18, 54.5, false);
        aboard("observation_lounge_transit", 52.5, 8, 47.5, 20, 9, 56.5, false);
        aboard("corridor_upper", 31.5, 8, 30.5, 31.5, 9.5, 44.5, false);
        then(5, playing, () -> onServer(p -> {
            Vec3 at = local(36.5, 8, 47.5);
            p.teleportTo(p.server.getLevel(Planets.INTERIORS_KEY), at.x, at.y, at.z, 180, 0);
        }));
        then(40, playing, () -> {
            gui(true);
            Minecraft.getInstance().setScreen(new com.starhaven.client.odyssey.DeckMapScreen());
        });
        then(30, () -> Minecraft.getInstance().screen != null, () -> shot("deck_map_upper"));
        then(5, () -> true, () -> Minecraft.getInstance().setScreen(null));

        // ---- lunar orbit: the bridge with the Moon outside, then the hull from a spacewalk
        then(20, () -> ship.state == VesselRecord.State.LANDED && ship.dimension.equals(Planets.LUNAR_ORBIT_KEY),
            () -> Starhaven.LOG.info("[liveshot] arrived in lunar orbit at {}", ship.ground));
        aboard("bridge_lunar_orbit", 24.5, 9, 14.5, 33.5, 11, 1, false);
        aboard("observation_lunar_orbit", 31.5, 8, 51.5, 62, 11, 51.5, false);
        outside("exterior_lunar_orbit_side", -10, -105, 22);
        outside("exterior_lunar_orbit_bow", 85, -45, 14);
        then(20, () -> true, () -> {
            Starhaven.LOG.info("[liveshot] done");
            Minecraft.getInstance().stop();
        });
    }
}
