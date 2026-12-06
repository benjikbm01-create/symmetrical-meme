package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.capstone.InterstellarNavArray;
import com.starhaven.client.galaxy.GalaxyMapScreen;
import com.starhaven.client.galaxy.ObservatoryScreen;
import com.starhaven.discovery.Discoveries;
import com.starhaven.galaxy.DeepSpaceObservatory;
import com.starhaven.galaxy.GalaxyContent;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 6D real-client screenshots ({@code -Dstarhaven.galaxyshot=true} and a {@code galaxy-shots} marker file in the
 * run directory, {@code ./gradlew runGalaxyshots}): the galaxy map at a fresh start, with the Halcyon route, and after
 * the Deep-Space Observatory has really charted Elysian on the integrated server (Earth orbit, battery power, an Aether
 * Crystal sample; only the survey's length is skipped), hover tooltips, side panels, GUI scales 2 and 3, and the
 * observatory block and screen. Screenshots land in {@code build/galaxyshots/screenshots/}.
 */
public final class GalaxyShots implements ClientModInitializer {

    /** Set on the server once the stage is built: beside a station founded for the shots (the suit tether needs one). */
    private static volatile int X, Y, Z;
    private static volatile BlockPos OBS = BlockPos.ZERO;

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("starhaven.galaxyshot") || !java.nio.file.Files.exists(java.nio.file.Path.of("galaxy-shots"))) return;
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
        if (++total > 20 * 60 * 10) {
            Starhaven.LOG.error("[galaxyshot] giving up after 10 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1200) {
                Starhaven.LOG.error("[galaxyshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[galaxyshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[galaxyshot] {} -> {}", name, msg.getString()));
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
            Starhaven.LOG.error("[galaxyshot] cannot move the mouse", e);
        }
    }

    private static void mouseAway() {
        Minecraft mc = Minecraft.getInstance();
        mouseAt(mc.getWindow().getGuiScaledWidth() - 2, mc.getWindow().getGuiScaledHeight() - 2);
    }

    private static GalaxyMapScreen map() {
        return Minecraft.getInstance().screen instanceof com.starhaven.client.galaxy.GalaxyScreen gs ? gs.map() : Minecraft.getInstance().screen instanceof GalaxyMapScreen m ? m : null;
    }

    private static void hoverStar(Planets.Star s) {
        GalaxyMapScreen m = map();
        if (m == null) return;
        int[] p = m.screenPos(s);
        mouseAt(p[0], p[1]);
    }

    /** Forgets every star route and the Halcyon places (a fresh start for the map); keeps the rest of the world. */
    private static void freshStart(ServerPlayer p) {
        var data = p.getAttachedOrCreate(ModAttachments.PLAYER);
        var list = new java.util.ArrayList<>(data.discoveries());
        list.removeIf(id -> id.startsWith("research_route_") || id.equals(InterstellarNavArray.ROUTE)
            || Planets.aroundStar(Planets.HALCYON_STAR).stream().anyMatch(pl -> id.equals("visited_" + pl.id())));
        p.setAttached(ModAttachments.PLAYER, new com.starhaven.survival.PlayerData(data.suitOxygen(), list, data.hints(), data.welcomed(),
            data.radiation(), data.dataVersion()));
    }

    private static boolean playing() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean inOrbit() {
        Minecraft mc = Minecraft.getInstance();
        return playing() && mc.level.dimension().equals(Planets.EARTH_ORBIT_KEY) && Math.abs(mc.player.getX() - X) < 8;
    }

    private void mapShots(String prefix, int scale) {
        then(5, GalaxyShots::playing, () -> guiScale(scale));
        then(5, GalaxyShots::playing, () -> {
            Minecraft.getInstance().setScreen(new com.starhaven.client.galaxy.GalaxyScreen(null));
            mouseAway();
        });
        then(30, () -> map() != null, () -> shot(prefix + "_gui" + scale));
    }

    private void plan() {
        BooleanSupplier ready = GalaxyShots::playing;
        // the stage: a deck in Earth orbit with an observatory, two charged battery banks and open sky
        then(80, ready, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(Planets.EARTH_ORBIT_KEY);
            var data = com.starhaven.space.SpaceData.get(p.server);
            var st = data.stations().stream().filter(s -> s.orbit.equals("earth_orbit")).findFirst()
                .orElseGet(() -> data.createStation("earth_orbit", "Kepler Station", l.getGameTime()));
            X = st.centre.getX() + 24;
            Y = st.centre.getY() + 20;
            Z = st.centre.getZ() + 24;
            OBS = new BlockPos(X, Y, Z);
            l.getChunk(X >> 4, Z >> 4);
            for (int dx = -5; dx <= 5; dx++) for (int dz = -6; dz <= 5; dz++) {
                l.setBlock(new BlockPos(X + dx, Y - 1, Z + dz), ModBlocks.LANDING_PAD.defaultBlockState(), 2);
                for (int dy = 0; dy < 6; dy++) l.setBlock(new BlockPos(X + dx, Y + dy, Z + dz), Blocks.AIR.defaultBlockState(), 2);
            }
            l.setBlockAndUpdate(OBS, GalaxyContent.DEEP_SPACE_OBSERVATORY.defaultBlockState());
            for (int i = 1; i <= 2; i++) {
                l.setBlockAndUpdate(OBS.east(i), ModBlocks.BATTERY_BANK.defaultBlockState());
                if (l.getBlockEntity(OBS.east(i)) instanceof com.starhaven.machine.BatteryBlockEntity b) b.setStored(100_000);
            }
            freshStart(p);
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(HalcyonItems.AETHER_CRYSTAL, 6));
            p.getInventory().add(new ItemStack(ModItems.SUPERCONDUCTOR, 4));
            p.getInventory().add(new ItemStack(ModItems.PHOTONIC_CRYSTAL, 3));
            p.getInventory().add(new ItemStack(GalaxyContent.DEEP_SPACE_OBSERVATORY_ITEM, 1));
            p.teleportTo(l, X + 0.5, Y, Z - 3.5, 0, 20);
            Starhaven.LOG.info("[galaxyshot] stage ready in Earth orbit at {}", OBS);
        }));
        then(80, GalaxyShots::inOrbit, () -> Minecraft.getInstance().options.hideGui = false);
        // 1. a fresh start: only Sol charted, Halcyon named, the rest unknown
        mapShots("g01_map_fresh", 2);
        then(5, () -> map() != null, () -> hoverStar(Planets.ELYSIAN_STAR));
        then(10, () -> map() != null, () -> shot("g02_map_fresh_hover_unknown_gui2"));
        then(5, () -> map() != null, () -> hoverStar(Planets.HALCYON_STAR));
        then(10, () -> map() != null, () -> shot("g03_map_fresh_hover_halcyon_gui2"));
        mapShots("g04_map_fresh", 3);
        then(5, () -> map() != null, () -> Minecraft.getInstance().setScreen(null));
        // 2. the Halcyon route is known (as from the navigation array): Elysian and Obsidian become resolvable
        then(5, ready, () -> onServer(p -> Discoveries.unlock(p, InterstellarNavArray.ROUTE)));
        mapShots("g05_map_halcyon_route", 2);
        then(5, () -> map() != null, () -> hoverStar(Planets.ELYSIAN_STAR));
        then(10, () -> map() != null, () -> shot("g06_map_halcyon_route_hover_elysian_gui2"));
        then(5, () -> map() != null, () -> Minecraft.getInstance().setScreen(null));
        // 3. the observatory: in the world, its screen before and during the survey
        then(5, ready, () -> {
            guiScale(2);
            Minecraft.getInstance().options.hideGui = true;
        });
        then(30, ready, () -> shot("g07_observatory_block_idle"));
        then(5, ready, () -> {
            Minecraft.getInstance().options.hideGui = false;
            guiScale(3);
            onServer(p -> {
                if (p.serverLevel().getBlockEntity(OBS) instanceof DeepSpaceObservatory o) p.openMenu(o);
            });
        });
        then(20, () -> Minecraft.getInstance().screen instanceof ObservatoryScreen, GalaxyShots::mouseAway);
        then(5, ready, () -> shot("g08_observatory_pick_gui3"));
        then(5, ready, () -> onServer(p -> {
            if (p.serverLevel().getBlockEntity(OBS) instanceof DeepSpaceObservatory o) o.select(p, SurveyTargets.indexOf(SurveyTargets.ELYSIAN));
        }));
        then(20, ready, () -> shot("g09_observatory_needs_sample_gui3"));
        then(5, ready, () -> {
            // point at the locked Nyx row: it says what it needs, without naming anything unknown
            var sc = Minecraft.getInstance().screen;
            if (sc instanceof ObservatoryScreen os) {
                int left = (sc.width - 276) / 2, top = (sc.height - 218) / 2;
                mouseAt(left + 30, top + 34 + 2 * 20 + 4);
            }
        });
        then(10, ready, () -> shot("g10_observatory_locked_tip_gui3"));
        then(5, ready, () -> onServer(p -> {
            if (p.serverLevel().getBlockEntity(OBS) instanceof DeepSpaceObservatory o) o.setItem(0, new ItemStack(HalcyonItems.AETHER_CRYSTAL, 2));
            p.getInventory().removeItem(0, 2);
        }));
        then(55, ready, GalaxyShots::mouseAway);
        then(5, ready, () -> shot("g11_observatory_working_gui3"));
        then(5, ready, () -> guiScale(2));
        then(20, ready, () -> shot("g12_observatory_working_gui2"));
        then(5, ready, () -> Minecraft.getInstance().player.closeContainer());
        then(5, ready, () -> Minecraft.getInstance().options.hideGui = true);
        then(30, ready, () -> shot("g13_observatory_block_surveying"));
        // 4. the survey completes for real on the server (its 15 minutes skipped): the route is taught, chat says so
        then(5, ready, () -> {
            Minecraft.getInstance().options.hideGui = false;
            onServer(p -> {
                if (p.serverLevel().getBlockEntity(OBS) instanceof DeepSpaceObservatory o) {
                    o.setProgressForTest(SurveyTargets.ELYSIAN, SurveyTargets.ELYSIAN.scaledTicks() - 5);
                }
            });
        });
        then(40, ready, () -> {
            boolean knows = Discoveries.knows(Minecraft.getInstance().player, "research_route_elysian");
            Starhaven.LOG.info("[galaxyshot] after the survey the client knows the Elysian route: {}", knows);
            shot("g14_elysian_charted_chat");
        });
        // 5. the galaxy map after charting Elysian
        mapShots("g15_map_elysian", 2);
        then(5, () -> map() != null, () -> hoverStar(Planets.ELYSIAN_STAR));
        then(10, () -> map() != null, () -> shot("g16_map_elysian_hover_gui2"));
        then(5, () -> map() != null, () -> {
            map().select(Planets.ELYSIAN_STAR);
        });
        then(3, () -> map() != null, GalaxyShots::mouseAway);
        then(10, () -> map() != null, () -> shot("g17_map_elysian_selected_gui2"));
        then(5, () -> map() != null, () -> map().select(Planets.SOL));
        then(10, () -> map() != null, () -> shot("g18_map_sol_selected_gui2"));
        mapShots("g19_map_elysian", 3);
        then(5, () -> map() != null, () -> {
            map().select(Planets.HALCYON_STAR);
            hoverStar(Planets.NYX_STAR);
        });
        then(10, () -> map() != null, () -> shot("g20_map_halcyon_selected_hover_nyx_gui3"));
        then(5, () -> map() != null, () -> {
            map().mouseScrolled(map().screenPos(Planets.HALCYON_STAR)[0], map().screenPos(Planets.HALCYON_STAR)[1], 0, 4);
        });
        then(3, () -> map() != null, GalaxyShots::mouseAway);
        then(10, () -> map() != null, () -> shot("g21_map_zoomed_gui3"));
        // the PDA's Galaxy button opens the map (and Esc returns to the PDA)
        then(5, ready, () -> Minecraft.getInstance().setScreen(new com.starhaven.client.screen.PdaScreen()));
        then(10, ready, () -> shot("g22_pda_galaxy_button_gui3"));
        then(40, ready, () -> {
            Starhaven.LOG.info("[galaxyshot] done");
            Minecraft.getInstance().stop();
        });
    }
}
