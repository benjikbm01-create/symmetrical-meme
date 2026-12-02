package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.client.StarhavenClient;
import com.starhaven.ship.SkylarkEntity;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Landing-shake reproduction harness (hotfix 0.5.1), client side ({@code -Dstarhaven.landrepro=client}, joins a
 * dedicated server, ideally through a latency proxy). Plays each scenario like a player: G to take off, climb, fly
 * (fast, turning, ...), L to land, then watches the landed ship for 15 s. Logs per client tick ({@code [landcli]})
 * the client's copy of the ship next to the latest server probe, every position packet the client receives for the
 * ship ({@code [landpkt]}), and a summary per scenario ({@code [landsum]}).
 */
public final class LandReproClient implements ClientModInitializer {

    /** Scenario list: scenarios.txt in the run directory (comma separated), or all of them. */
    private static final String[] SCENARIOS = scenarios();

    private static String[] scenarios() {
        try {
            return java.nio.file.Files.readString(java.nio.file.Path.of("scenarios.txt")).trim().split(",");
        } catch (java.io.IOException e) {
            return "hover,open,fast,turn,pad,shift,moon,orbit".split(",");
        }
    }

    private static volatile LandRepro.Probe probe;
    private static volatile int shipId = -1;
    private static volatile int clientTick;

    private int scenario = -1;
    private String phase = "join";
    private int phaseTicks;
    private int landedAt = -1, landPressedAt = -1;
    private final List<Vec3> camAfterLanding = new ArrayList<>();
    private final List<Vec3> shipAfterLanding = new ArrayList<>();
    private int pktVehicle, pktTeleport, pktMove;
    private double maxErrAfterLand, maxErrDescent;
    private int prevShip = -1;
    private boolean touched;

    @Override
    public void onInitializeClient() {
        if (!"client".equals(System.getProperty("starhaven.landrepro"))) return;
        ClientPlayNetworking.registerGlobalReceiver(LandRepro.Probe.TYPE, (p, ctx) -> probe = p);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> hook(handler.getConnection()));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    // ------------------------------------------------------------------ packet log (network thread)

    private void hook(Connection connection) {
        try {
            Channel ch = null;
            for (var f : Connection.class.getDeclaredFields()) {
                if (Channel.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    ch = (Channel) f.get(connection);
                }
            }
            if (ch == null) throw new IllegalStateException("no channel");
            ch.pipeline().addBefore("packet_handler", "landrepro_log", new ChannelInboundHandlerAdapter() {
                @Override
                public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                    try {
                        log(msg);
                    } catch (Throwable ignored) {
                    }
                    super.channelRead(ctx, msg);
                }
            });
            Starhaven.LOG.info("[landpkt] packet log installed");
        } catch (Throwable t) {
            Starhaven.LOG.error("[landpkt] cannot install the packet log", t);
        }
    }

    private void log(Object msg) {
        if (msg instanceof ClientboundBundlePacket b) {
            for (Packet<?> p : b.subPackets()) log(p);
            return;
        }
        int id = shipId;
        if (id < 0) return;
        if (msg instanceof ClientboundMoveVehiclePacket v) {
            pktVehicle++;
            Starhaven.LOG.info("[landpkt] ct={} MoveVehicle {} {} {}", clientTick, f(v.getX()), f(v.getY()), f(v.getZ()));
        } else if (msg instanceof ClientboundTeleportEntityPacket t && t.getId() == id) {
            pktTeleport++;
            Starhaven.LOG.info("[landpkt] ct={} TeleportEntity {} {} {}", clientTick, f(t.getX()), f(t.getY()), f(t.getZ()));
        } else if (msg instanceof ClientboundMoveEntityPacket m) {
            var level = Minecraft.getInstance().level;
            if (level != null && m.getEntity(level) != null && m.getEntity(level).getId() == id) {
                pktMove++;
                Starhaven.LOG.info("[landpkt] ct={} MoveEntity d {} {} {} pos={} rot={}", clientTick, f(m.getXa() / 4096.0),
                    f(m.getYa() / 4096.0), f(m.getZa() / 4096.0), m.hasPosition(), m.hasRotation());
            }
        } else if (msg instanceof ClientboundSetEntityDataPacket d && d.id() == id) {
            StringBuilder sb = new StringBuilder();
            for (var v : d.packedItems()) sb.append(v.id()).append('=').append(v.value()).append(' ');
            Starhaven.LOG.info("[landpkt] ct={} EntityData {}", clientTick, sb);
        } else if (msg instanceof ClientboundSetEntityMotionPacket mo && mo.getId() == id) {
            Starhaven.LOG.info("[landpkt] ct={} EntityMotion {} {} {}", clientTick, f(mo.getXa()), f(mo.getYa()), f(mo.getZa()));
        }
    }

    private static String f(double d) {
        return String.format("%.3f", d);
    }

    // ------------------------------------------------------------------ the flight script

    private static void key(KeyMapping k, boolean down) {
        k.setDown(down);
    }

    private static void releaseAll() {
        var o = Minecraft.getInstance().options;
        key(o.keyUp, false);
        key(o.keyJump, false);
        key(o.keyShift, false);
        key(o.keyLeft, false);
        key(o.keyRight, false);
    }

    private static void press(KeyMapping k) {
        KeyMapping.click(KeyBindingHelper.getBoundKeyOf(k));
    }

    private int screenTicks;

    private void phase(String p) {
        phase = p;
        phaseTicks = 0;
        screenTicks = 0;
    }

    /** The ship the server set up for this scenario (not one left seated from an earlier run of the world). */
    private static boolean isProbedShip(SkylarkEntity ship) {
        LandRepro.Probe p = probe;
        return p != null && ship.position().distanceTo(new Vec3(p.x(), p.y(), p.z())) < 1;
    }

    private String name() {
        return SCENARIOS[scenario];
    }

    private void tick(Minecraft mc) {
        clientTick++;
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (clientTick % 200 == 0) Starhaven.LOG.info("[landcli] ct={} screen {} player {}", clientTick,
            mc.screen == null ? "none" : mc.screen.getClass().getSimpleName(), mc.player != null);
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
            Starhaven.LOG.error("[landsum] {} the pilot died (harness set-up); respawning and repeating the scenario",
                scenario >= 0 && scenario < SCENARIOS.length ? name() : "?");
            mc.player.respawn();
            mc.setScreen(null);
            if (scenario >= 0) scenario--;
            phase("join");
            phaseTicks = 60;
            return;
        }
        if (mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen) {
            Starhaven.LOG.error("[landsum] disconnected; stopping");
            mc.stop();
            return;
        }
        if (mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen onboarding && clientTick > 40) {
            Starhaven.LOG.info("[landcli] dismissing the first-run accessibility screen");
            mc.options.onboardAccessibility = false;
            onboarding.onClose();
        }
        if (mc.player == null || mc.level == null) return;
        if (clientTick > 20 * 60 * 40) {
            Starhaven.LOG.error("[landcli] giving up after 25 minutes");
            mc.stop();
            return;
        }
        phaseTicks++;
        if (mc.screen != null && !phase.equals("join") && !phase.startsWith("cockpit")) {
            Starhaven.LOG.warn("[landcli] ct={} closing screen {}", clientTick, mc.screen.getClass().getSimpleName());
            mc.setScreen(null);
        }
        SkylarkEntity ship = mc.player.getVehicle() instanceof SkylarkEntity s ? s : null;
        shipId = ship == null ? -1 : ship.getId();
        if (ship != null && !phase.equals("join") && !phase.equals("setup")) logTick(mc, ship);
        switch (phase) {
            case "join" -> {
                if (phaseTicks == 1 && java.nio.file.Files.exists(java.nio.file.Path.of("unbind-advancements"))) {
                    // like a player who moved Advancements off L (vanilla binds both to L; only one key mapping gets it)
                    mc.options.keyAdvancements.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
                    KeyMapping.resetMapping();
                    Starhaven.LOG.info("[landcli] Advancements key unbound");
                }
                if (phaseTicks > 100) next(mc);
            }
            case "setup" -> {
                if (ship != null && ship.getId() != prevShip && ship.state() == SkylarkEntity.State.LANDED && phaseTicks > 20 && isProbedShip(ship)) {
                    if (mc.screen != null) mc.setScreen(null);
                    prevShip = ship.getId();
                    // yaw 270 faces +x (away from everything); for "pad" 90 faces the pad (20 blocks west of the ship)
                    mc.player.setYRot(name().startsWith("pad") ? 90 : 270);
                    press(StarhavenClient.TAKEOFF);
                    phase("takeoff");
                } else if (phaseTicks > 2400) {
                    Starhaven.LOG.error("[landsum] {} FAIL: never seated in a landed ship", name());
                    next(mc);
                }
            }
            case "takeoff" -> {
                if (ship != null && ship.state() == SkylarkEntity.State.FLYING) phase("fly");
                else if (phaseTicks > 200) {
                    Starhaven.LOG.error("[landsum] {} FAIL: no take-off", name());
                    next(mc);
                }
            }
            case "fly" -> fly(mc, ship);
            case "landing" -> {
                if (phaseTicks == 10) releaseAll();   // the pilot keeps the keys down a moment after pressing L
                if (phaseTicks < 10 && name().startsWith("turn")) mc.player.setYRot(mc.player.getYRot() + 5);
                if (phaseTicks == 15) shot("landing");
                LandRepro.Probe dp = probe;
                if (ship != null && dp != null && phaseTicks > 10) {
                    // the probe is one trip old; the descent moves at most ~0.6 blocks a tick
                    maxErrDescent = Math.max(maxErrDescent, ship.position().distanceTo(new Vec3(dp.x(), dp.y(), dp.z())));
                }
                if (ship != null && ship.state() == SkylarkEntity.State.LANDED && landedAt < 0) {
                    landedAt = clientTick;
                    phase("landed");
                } else if (phaseTicks > 900) {
                    Starhaven.LOG.error("[landsum] {} FAIL: never landed", name());
                    next(mc);
                }
            }
            case "landed" -> {
                Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
                camAfterLanding.add(mc.player.getEyePosition());
                if (ship != null) shipAfterLanding.add(ship.position());
                LandRepro.Probe pr = probe;
                if (ship != null && pr != null) maxErrAfterLand = Math.max(maxErrAfterLand, ship.position().distanceTo(new Vec3(pr.x(), pr.y(), pr.z())));
                if (phaseTicks == 20) shot("landed_1s");
                if (phaseTicks == 200) shot("landed_10s");
                if (phaseTicks >= 300) {
                    summary(mc, ship);
                    if (name().startsWith("cockpit")) phase("cockpit_open");
                    else next(mc);
                }
            }
            case "cockpit_open", "cockpit_open2" -> {
                // what pressing jump in a landed ship does: the server opens the cockpit screen
                if (phaseTicks == 5) ClientPlayNetworking.send(new com.starhaven.network.ModNetwork.OpenCockpit());
                if (mc.screen instanceof com.starhaven.client.screen.CockpitScreen cs && ++screenTicks > 10) {   // as a player sees it, after the menu data arrived
                    var menu = cs.getMenu();
                    var e = mc.level.getEntity(menu.shipId());
                    boolean seated = e != null && e.hasPassenger(mc.player);   // exactly CockpitScreen.seated()
                    String when = phase.equals("cockpit_open") ? "after local-flight landing" : "after journey arrival";
                    Starhaven.LOG.info("[landsum] {} cockpit {}: {} (menu ship id {}, riding id {}, screen says {})", name(), when,
                        seated && ship != null && menu.shipId() == ship.getId() ? "PASS" : "FAIL", menu.shipId(),
                        ship == null ? -1 : ship.getId(), seated ? "Navigation enabled" : "sit in the pilot seat");
                    shot(phase.equals("cockpit_open") ? "cockpit_landed" : "cockpit_arrived");
                    if (phase.equals("cockpit_open")) phase("cockpit_nav");
                    else {
                        mc.setScreen(null);
                        next(mc);
                    }
                } else if (phaseTicks > 400) {
                    Starhaven.LOG.error("[landsum] {} FAIL: the cockpit screen did not open", name());
                    next(mc);
                }
            }
            case "cockpit_nav" -> {
                // the cockpit's Navigation button, then Launch to the Moon (what NavigationScreen sends)
                if (phaseTicks == 10) ClientPlayNetworking.send(new com.starhaven.network.ModNetwork.OpenNavigation());
                if (phaseTicks > 10 && mc.screen instanceof com.starhaven.client.screen.NavigationScreen && ship != null) {
                    net.minecraft.nbt.CompoundTag ref = new net.minecraft.nbt.CompoundTag();
                    ref.putInt("ship", ship.getId());
                    ClientPlayNetworking.send(new com.starhaven.network.ModNetwork.PanelAction(com.starhaven.space.Panels.NAV, ref, "launch",
                        com.starhaven.space.Destination.surface(com.starhaven.world.Planets.MOON).encode()));
                    Starhaven.LOG.info("[landcli] ct={} launch to the Moon sent from Navigation", clientTick);
                    phase("cockpit_journey");
                } else if (phaseTicks > 400) {
                    Starhaven.LOG.error("[landsum] {} FAIL: Navigation did not open", name());
                    next(mc);
                }
            }
            case "cockpit_journey" -> {
                if (mc.screen != null && phaseTicks % 20 == 0) mc.setScreen(null);
                if (phaseTicks == 200 && (ship == null || ship.state() == SkylarkEntity.State.LANDED)) {
                    Starhaven.LOG.error("[landsum] {} FAIL: did not launch", name());
                }
                if (ship != null && ship.state() == SkylarkEntity.State.LANDED && phaseTicks > 300
                    && mc.level.dimension().equals(com.starhaven.world.Planets.MOON_KEY)) {
                    Starhaven.LOG.info("[landcli] ct={} arrived on the Moon in ship id {}", clientTick, ship.getId());
                    phase("cockpit_open2");
                } else if (phaseTicks > 20 * 60 * 6) {
                    Starhaven.LOG.error("[landsum] {} FAIL: no arrival", name());
                    next(mc);
                }
            }
            default -> { }
        }
    }

    /** The scripted flight of each scenario (from the moment the client steers the ship). */
    private void fly(Minecraft mc, SkylarkEntity ship) {
        var o = mc.options;
        String n = name();
        int t = phaseTicks;
        boolean climb = t <= 25;
        key(o.keyJump, climb);
        int cruise = n.startsWith("hover") ? 0 : n.startsWith("fast") ? 150 : n.startsWith("pad") ? 20 : n.startsWith("turn") ? 90 : 80;
        key(o.keyUp, !climb && t <= 25 + cruise);
        if (n.startsWith("turn") && t > 25 + 60) mc.player.setYRot(mc.player.getYRot() + 5);
        if (n.startsWith("shift")) {
            // no L: fly down onto the ground with Shift (the manual touchdown)
            // the pilot lets go of Shift once the hull rests on the ground (holding it on a landed ship = step out)
            if (ship != null && t > 25 + cruise + 5 && ship.getDeltaMovement().y == 0 && ship.isControlledByLocalInstance()) touched = true;
            key(o.keyShift, t > 25 + cruise && !touched);
            if (ship != null && ship.state() == SkylarkEntity.State.LANDED) {
                landPressedAt = clientTick;
                phase("landing");
            } else if (t > 25 + cruise + 600) {
                Starhaven.LOG.error("[landsum] {} FAIL: never touched down", n);
                next(mc);
            }
            return;
        }
        if (t == 25 + Math.max(cruise, 20)) {
            Starhaven.LOG.info("[landcli] ct={} pressing L (speed {} b/t)", clientTick, f(ship == null ? 0 : ship.getDeltaMovement().length()));
            press(StarhavenClient.LAND);
            landPressedAt = clientTick;
            phase("landing");
        }
    }

    private void logTick(Minecraft mc, SkylarkEntity s) {
        LandRepro.Probe pr = probe;
        Vec3 base = s.getPositionCodec().getBase();
        Starhaven.LOG.info("[landcli] ct={} {} {} pos {} {} {} d {} {} {} local={} base {} {} {} | srv st={} {} {} {} {} ctrl={} | eye {} {} {}",
            clientTick, name(), s.state(), f(s.getX()), f(s.getY()), f(s.getZ()),
            f(s.getDeltaMovement().x), f(s.getDeltaMovement().y), f(s.getDeltaMovement().z), s.isControlledByLocalInstance(),
            f(base.x), f(base.y), f(base.z),
            pr == null ? -1 : pr.tick(), pr == null ? "?" : SkylarkEntity.State.values()[pr.state()],
            pr == null ? "?" : f(pr.x()), pr == null ? "?" : f(pr.y()), pr == null ? "?" : f(pr.z()), pr != null && pr.pilotControls(),
            f(mc.player.getX()), f(mc.player.getEyeY()), f(mc.player.getZ()));
    }

    private void summary(Minecraft mc, SkylarkEntity ship) {
        double camPath = 0, shipSpread = 0;
        for (int i = 1; i < camAfterLanding.size(); i++) camPath += camAfterLanding.get(i).distanceTo(camAfterLanding.get(i - 1));
        Vec3 last = shipAfterLanding.isEmpty() ? Vec3.ZERO : shipAfterLanding.getLast();
        for (Vec3 v : shipAfterLanding) shipSpread = Math.max(shipSpread, v.distanceTo(last));
        LandRepro.Probe pr = probe;
        double finalErr = ship == null || pr == null ? -1 : ship.position().distanceTo(new Vec3(pr.x(), pr.y(), pr.z()));
        boolean ok = finalErr >= 0 && finalErr < 0.05 && camPath < 0.5 && maxErrAfterLand < 0.5 && maxErrDescent < 4;
        Starhaven.LOG.info("[landsum] {} {}: L->landed {} ticks; descent max |client-server| {} (probe one trip old); after landing (15 s): eye path {} blocks, ship spread {}, max |client-server| {}, final |client-server| {}; packets: MoveVehicle {}, Teleport {}, MoveEntity {}",
            name(), ok ? "PASS" : "FAIL", landedAt - landPressedAt, f(maxErrDescent), f(camPath), f(shipSpread), f(maxErrAfterLand), f(finalErr),
            pktVehicle, pktTeleport, pktMove);
    }

    private void shot(String what) {
        Minecraft mc = Minecraft.getInstance();
        String n = "landrepro_" + name() + "_" + what;
        Screenshot.grab(mc.gameDirectory, n + ".png", mc.getMainRenderTarget(), msg -> Starhaven.LOG.info("[landcli] shot {}", n));
    }

    private void next(Minecraft mc) {
        releaseAll();
        scenario++;
        landedAt = -1;
        landPressedAt = -1;
        camAfterLanding.clear();
        shipAfterLanding.clear();
        pktVehicle = pktTeleport = pktMove = 0;
        maxErrAfterLand = 0;
        maxErrDescent = 0;
        touched = false;
        if (scenario >= SCENARIOS.length) {
            Starhaven.LOG.info("[landsum] all scenarios done");
            mc.stop();
            return;
        }
        Starhaven.LOG.info("[landcli] ct={} === scenario {} ===", clientTick, name());
        mc.player.connection.sendCommand("landrepro " + name());
        phase("setup");
    }
}
