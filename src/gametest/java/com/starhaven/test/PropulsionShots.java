package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.capstone.InterstellarNavArray;
import com.starhaven.client.galaxy.GalaxyMapScreen;
import com.starhaven.client.odyssey.OdysseyScreen;
import com.starhaven.client.propulsion.PlanClient;
import com.starhaven.client.screen.NavigationScreen;
import com.starhaven.client.screen.ShipyardScreen;
import com.starhaven.discovery.Discoveries;
import com.starhaven.machine.DockingPortBlockEntity;
import com.starhaven.odyssey.OdysseyPanels;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.propulsion.PropulsionContent;
import com.starhaven.propulsion.RoutePlan;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.space.Dock;
import com.starhaven.space.Panels;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Upgrade;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 6D (propulsion) real-client screenshots ({@code -Dstarhaven.propulsionshot=true} and a {@code propulsion-shots}
 * marker file in the run directory, {@code ./gradlew runPropulsionshots}): the Shipyard Console's Engines tab for a
 * Wayfarer (fitted summary, Fusion, Fold Drive Mk II, Ion), the Wayfarer helm's Navigation with its Galaxy button, the
 * galaxy map in planning mode with a real three-leg plan (places and plan tabs, GUI scales 2 and 3), "Go" back to
 * Navigation, and a commissioned Odyssey's bridge with its plan, its Engines page and its planner. Everything is set up
 * on the integrated server with the real code paths (Vessels.create, Odysseys.create + the ticked interior build,
 * Panels/OdysseyPanels, the plan packet). Screenshots land in {@code build/propulsionshots/screenshots/}.
 */
public final class PropulsionShots implements ClientModInitializer {

    private static volatile int X, Y, Z;
    private static volatile BlockPos CONSOLE = BlockPos.ZERO;
    private static volatile int VESSEL = -1, ODYSSEY = -1;

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("starhaven.propulsionshot") || !java.nio.file.Files.exists(java.nio.file.Path.of("propulsion-shots"))) return;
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
        if (++total > 20 * 60 * 14) {
            Starhaven.LOG.error("[propshot] giving up after 14 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 2400) {
                Starhaven.LOG.error("[propshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[propshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[propshot] {} -> {}", name, msg.getString()));
    }

    private static void guiScale(int scale) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    private static void mouseAt(double guiX, double guiY) {
        Minecraft mc = Minecraft.getInstance();
        double s = mc.getWindow().getGuiScale();
        try {
            var xf = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
            var yf = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
            xf.setAccessible(true);
            yf.setAccessible(true);
            xf.setDouble(mc.mouseHandler, guiX * s);
            yf.setDouble(mc.mouseHandler, guiY * s);
        } catch (ReflectiveOperationException e) {
            Starhaven.LOG.error("[propshot] cannot move the mouse", e);
        }
    }

    private static void mouseAway() {
        Minecraft mc = Minecraft.getInstance();
        mouseAt(mc.getWindow().getGuiScaledWidth() - 2, mc.getWindow().getGuiScaledHeight() - 2);
    }

    private static boolean playing() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static GalaxyMapScreen map() {
        return Minecraft.getInstance().screen instanceof com.starhaven.client.galaxy.GalaxyScreen gs ? gs.map() : Minecraft.getInstance().screen instanceof GalaxyMapScreen m ? m : null;
    }

    private static VesselRecord vessel(ServerPlayer p, int id) {
        return SpaceData.get(p.server).vessel(id);
    }

    /** The shipyard opened on its Engines tab with one row selected (0 = the ship as fitted). */
    private void engines(int row, String name) {
        then(5, PropulsionShots::playing, () -> {
            ShipyardScreen.showEngines(row);
            onServer(p -> Panels.openShipyard(p, CONSOLE));
        });
        then(20, () -> Minecraft.getInstance().screen instanceof ShipyardScreen, PropulsionShots::mouseAway);
        then(5, PropulsionShots::playing, () -> shot(name));
        then(3, PropulsionShots::playing, () -> Minecraft.getInstance().setScreen(null));
    }

    private void plan() {
        BooleanSupplier ready = PropulsionShots::playing;
        // ---- the stage: a deck in Earth orbit with a pad, a Shipyard Console and a Wayfarer on it; a pad with fuel at Mars
        then(80, ready, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(Planets.EARTH_ORBIT_KEY);
            SpaceData data = SpaceData.get(p.server);
            var st = data.stations().stream().filter(s -> s.orbit.equals("earth_orbit")).findFirst()
                .orElseGet(() -> data.createStation("earth_orbit", "Kepler Station", l.getGameTime()));
            X = st.centre.getX() + 60;
            Y = st.centre.getY() + 24;
            Z = st.centre.getZ() + 60;
            l.getChunk(X >> 4, Z >> 4);
            for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
                l.setBlock(new BlockPos(X + dx, Y - 1, Z + dz), ModBlocks.LANDING_PAD.defaultBlockState(), 2);
                for (int dy = 0; dy < 16; dy++) l.setBlock(new BlockPos(X + dx, Y + dy, Z + dz), Blocks.AIR.defaultBlockState(), 2);
            }
            BlockPos port = new BlockPos(X, Y, Z - 8);
            l.setBlockAndUpdate(port, ModBlocks.DOCKING_PORT.defaultBlockState().setValue(com.starhaven.block.MachineBlock.FACING, Direction.SOUTH));
            Dock dock = ((DockingPortBlockEntity) l.getBlockEntity(port)).ensureRegistered("Kepler Yard");
            CONSOLE = new BlockPos(X - 4, Y, Z - 8);
            l.setBlockAndUpdate(CONSOLE, ModBlocks.SHIPYARD_CONSOLE.defaultBlockState());
            VesselRecord v = Vessels.create(p.server, l, dock, "Meridian", p);
            v.upgrades.setItem(0, new ItemStack(PropulsionContent.UPGRADE_FUSION_DRIVE));
            v.upgrades.setItem(1, new ItemStack(ModItems.UPGRADE_DEEP_SPACE_DRIVE));
            v.upgrades.setItem(2, new ItemStack(ModItems.UPGRADE_FUEL_POD));
            v.upgrades.setItem(3, new ItemStack(ModItems.UPGRADE_INTERSTELLAR_DRIVE));
            v.fuel = v.stats().fuelCapacity();
            v.energy = v.stats().energyCapacity();
            v.oxygen = v.stats().oxygenCapacity();
            VESSEL = v.id;
            // Mars orbit: a station pad whose tanks were last seen holding fuel (the plan lists it as a refuelling stop)
            var ares = data.stations().stream().filter(s -> s.orbit.equals("mars_orbit")).findFirst()
                .orElseGet(() -> data.createStation("mars_orbit", "Ares Station", l.getGameTime()));
            if (data.docks().stream().noneMatch(d -> d.dimension.equals(Planets.MARS_ORBIT_KEY))) {
                Dock pad = data.addDock("Ares Pad", Planets.MARS_ORBIT_KEY, ares.centre.offset(6, 0, 0), Direction.NORTH, ares.id);
                pad.fuelSeen = 2400;
            }
            data.touch();
            Discoveries.unlock(p, InterstellarNavArray.ROUTE);
            Discoveries.unlock(p, "research_deep_space");
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(PropulsionContent.UPGRADE_FOLD_DRIVE));
            p.getInventory().add(new ItemStack(ModItems.UPGRADE_ION_DRIVE));
            p.getInventory().add(new ItemStack(ModItems.UPGRADE_EFFICIENT_ENGINE));
            p.teleportTo(l, X - 3.5, Y, Z - 5.5, 180, 10);
            Starhaven.LOG.info("[propshot] stage ready in Earth orbit at {} {} {}; Wayfarer {} fuel {} energy {}", X, Y, Z, v.id, v.fuel, v.energy);
        }));
        then(80, () -> playing() && Minecraft.getInstance().level.dimension().equals(Planets.EARTH_ORBIT_KEY), () -> {
            Minecraft.getInstance().options.hideGui = false;
            guiScale(2);
        });
        // ---- 1. the Shipyard's Engines tab
        engines(0, "p01_shipyard_engines_fitted_gui2");
        engines(5, "p02_shipyard_engines_fusion_gui2");
        engines(7, "p03_shipyard_engines_fold_gui2");
        then(5, ready, () -> guiScale(3));
        engines(4, "p04_shipyard_engines_ion_gui3");
        engines(5, "p05_shipyard_engines_fusion_gui3");
        then(5, ready, () -> guiScale(2));
        // ---- 2. aboard the Wayfarer: the helm's Navigation and its Galaxy button
        then(10, ready, () -> onServer(p -> {
            Vessels.board(p, vessel(p, VESSEL));
            RoutePlan.set(p.getUUID(), List.of("moon", "mars_orbit", "asteroid_belt"));
        }));
        then(60, () -> playing() && Minecraft.getInstance().level.dimension().equals(Planets.INTERIORS_KEY), () -> onServer(Panels::openHelm));
        then(20, () -> Minecraft.getInstance().screen instanceof NavigationScreen, () -> {
            var nav = (NavigationScreen) Minecraft.getInstance().screen;
            mouseAt(nav.width / 2.0 + 200 - 126, nav.height / 2.0 + 118 - 17);   // over the Galaxy button: its tooltip
        });
        then(10, ready, () -> shot("p06_navigation_galaxy_button_gui2"));
        // ---- 3. the galaxy map in planning mode with the three-leg plan
        then(5, () -> Minecraft.getInstance().screen instanceof NavigationScreen, () -> {
            var nav = (NavigationScreen) Minecraft.getInstance().screen;
            PlanClient.openPlanner(nav, nav.ref(), false);
        });
        then(30, () -> map() != null && PlanClient.fresh, () -> {
            map().select(Planets.SOL);
            mouseAway();
        });
        then(10, () -> map() != null, () -> shot("p07_planner_places_sol_gui2"));
        then(5, () -> map() != null, () -> map().showPlan(true));
        then(10, () -> map() != null, () -> shot("p08_planner_plan_3legs_gui2"));
        then(5, () -> map() != null, () -> map().select(Planets.HALCYON_STAR));
        then(5, () -> map() != null, () -> map().showPlan(false));
        then(10, () -> map() != null, () -> shot("p09_planner_places_halcyon_gui2"));
        then(5, ready, () -> guiScale(3));
        then(10, () -> map() != null, () -> map().showPlan(true));
        then(10, () -> map() != null, () -> shot("p10_planner_plan_3legs_gui3"));
        then(5, () -> map() != null, () -> {
            map().select(Planets.SOL);
            map().showPlan(false);
        });
        then(10, () -> map() != null, () -> shot("p11_planner_places_sol_gui3"));
        // "Go" on Mars orbit: back in Navigation with it selected
        then(5, () -> map() != null, () -> map().go(Planets.MARS_ORBIT));
        then(15, () -> Minecraft.getInstance().screen instanceof NavigationScreen, () -> {
            Starhaven.LOG.info("[propshot] after Go the navigation shows {}", ((NavigationScreen) Minecraft.getInstance().screen).focus());
            mouseAway();
        });
        then(5, ready, () -> shot("p12_navigation_after_go_mars_orbit_gui3"));
        then(5, ready, () -> {
            Minecraft.getInstance().setScreen(null);
            guiScale(2);
        });
        // ---- 4. a commissioned Odyssey: its bridge with the plan, its Engines page, its planner
        then(10, ready, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(Planets.EARTH_ORBIT_KEY);
            Vec3 at = new Vec3(X + 400.5, Odysseys.PARK_Y, Z + 0.5);
            VesselRecord o = Odysseys.create(p.server, l, at, 0, "Odyssey Aurora", p.getUUID(), p.getGameProfile().getName());
            o.upgrades.setItem(0, new ItemStack(ModItems.UPGRADE_DEEP_SPACE_DRIVE));
            o.upgrades.setItem(1, new ItemStack(PropulsionContent.UPGRADE_FUSION_DRIVE));
            o.upgrades.setItem(2, new ItemStack(ModItems.UPGRADE_RADIATION_SHIELDING));
            o.upgrades.setItem(3, new ItemStack(ModItems.UPGRADE_ION_DRIVE));
            o.upgrades.setItem(4, new ItemStack(ModItems.UPGRADE_FUEL_POD));
            o.fuel = 30_000;
            o.energy = o.stats().energyCapacity();
            o.oxygen = o.oxygenCapacity();
            ODYSSEY = o.id;
            Starhaven.LOG.info("[propshot] Odyssey {} commissioned; interior building", o.id);
        }));
        then(20, () -> {
            var server = Minecraft.getInstance().getSingleplayerServer();
            VesselRecord o = ODYSSEY < 0 ? null : SpaceData.get(server).vessel(ODYSSEY);
            return o != null && o.interiorBuilt;
        }, () -> onServer(p -> {
            Odysseys.board(p, vessel(p, ODYSSEY));
            RoutePlan.set(p.getUUID(), List.of("mars_orbit", "jupiter_orbit", "saturn_orbit"));
        }));
        then(60, () -> playing() && Minecraft.getInstance().level.dimension().equals(Planets.INTERIORS_KEY), () -> onServer(p -> OdysseyPanels.open(p, OdysseyPanels.BRIDGE)));
        then(20, () -> Minecraft.getInstance().screen instanceof OdysseyScreen, PropulsionShots::mouseAway);
        then(5, ready, () -> shot("p13_odyssey_bridge_gui2"));
        then(5, () -> Minecraft.getInstance().screen instanceof OdysseyScreen, () -> {
            var s = Minecraft.getInstance().screen;
            s.mouseScrolled(s.width / 2.0, s.height / 2.0, 0, -2);
        });
        then(10, ready, () -> shot("p14_odyssey_bridge_plan_gui2"));
        then(5, () -> Minecraft.getInstance().screen instanceof OdysseyScreen, () -> {
            var s = Minecraft.getInstance().screen;
            s.mouseScrolled(s.width / 2.0, s.height / 2.0, 0, -3);
        });
        then(10, ready, () -> shot("p15_odyssey_bridge_plan_more_gui2"));
        then(5, ready, () -> onServer(p -> OdysseyPanels.open(p, OdysseyPanels.ENGINES)));
        then(20, () -> Minecraft.getInstance().screen instanceof OdysseyScreen, PropulsionShots::mouseAway);
        then(5, ready, () -> shot("p16_odyssey_engines_gui2"));
        then(5, ready, () -> onServer(p -> OdysseyPanels.open(p, OdysseyPanels.BRIDGE)));
        then(20, () -> Minecraft.getInstance().screen instanceof OdysseyScreen, () -> {
            var s = (OdysseyScreen) Minecraft.getInstance().screen;
            PlanClient.openPlanner(s, s.ref(), true);
        });
        then(30, () -> map() != null && PlanClient.fresh, () -> {
            map().showPlan(true);
            mouseAway();
        });
        then(10, () -> map() != null, () -> shot("p17_odyssey_planner_plan_gui2"));
        then(5, ready, () -> guiScale(3));
        then(10, () -> map() != null, () -> shot("p18_odyssey_planner_plan_gui3"));
        then(5, () -> map() != null, () -> map().go(Planets.JUPITER_ORBIT));
        then(30, () -> Minecraft.getInstance().screen instanceof OdysseyScreen, PropulsionShots::mouseAway);
        then(5, ready, () -> shot("p19_odyssey_bridge_plotted_gui3"));
        then(40, ready, () -> {
            Starhaven.LOG.info("[propshot] done");
            Minecraft.getInstance().stop();
        });
    }
}
