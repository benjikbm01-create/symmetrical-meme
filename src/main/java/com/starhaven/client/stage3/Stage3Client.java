package com.starhaven.client.stage3;

import com.starhaven.explore.Jetpack;
import com.starhaven.mars.ClientWeatherView;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModSounds;
import com.starhaven.vehicle.VehicleControls;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Client side of Stage 3: driving input, jetpack thrust, dust storms (fog is a mixin), detector and waypoint data. */
public final class Stage3Client {

    /** Last detector/scanner result: target block id ("" = nothing in range), where, when (game time). */
    public static String detectTarget = "";
    public static BlockPos detectPos;
    public static int detectRange;
    public static long detectAt = -1000;
    public static CompoundTag waypoints = new CompoundTag();
    public static int weatherLeft;

    private static int jetTicks;
    /** Stage 7J: whether the server was last told this player's jetpack is firing; the other players it sees firing. */
    private static boolean jetReported;
    private static final java.util.Set<Integer> FIRING = new java.util.HashSet<>();

    /**
     * Stage 7J: whether {@code e}'s jetpack is firing as this client sees it: its own thrust for the local player,
     * the server's broadcast for everyone else (for the flames on the jetpack model).
     */
    public static boolean jetpackFiring(net.minecraft.world.entity.Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player) return jetReported;
        return FIRING.contains(e.getId());
    }
    private static StormSound storm;

    private Stage3Client() {}

    public static void init() {
        VehicleControls.install(() -> {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p == null) return VehicleControls.Input.NONE;
            return new VehicleControls.Input(p.input.forwardImpulse, p.input.leftImpulse, p.input.jumping, p.input.shiftKeyDown);
        }, v -> ClientPlayNetworking.send(new ModNetwork.VehicleBoost(v.getId())));

        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Weather.TYPE, (p, ctx) -> {
            ClientWeatherView.set(p.phase(), p.intensity());
            weatherLeft = p.left();
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Detection.TYPE, (p, ctx) -> {
            detectTarget = p.target();
            detectPos = p.target().isEmpty() ? null : new BlockPos(p.x(), p.y(), p.z());
            detectRange = p.range();
            detectAt = ctx.client().level == null ? 0 : ctx.client().level.getGameTime();
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Waypoints.TYPE, (p, ctx) -> waypoints = p.data());
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.OpenBeacon.TYPE, (p, ctx) ->
            ctx.client().setScreen(new BeaconScreen(p.pos(), p.name(), p.colour())));

        ClientTickEvents.END_CLIENT_TICK.register(Stage3Client::tick);
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.JetpackFlames.TYPE, (p, ctx) -> {
            if (p.on()) FIRING.add(p.entity());
            else FIRING.remove(p.entity());
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> {
            FIRING.clear();
            jetReported = false;
        });
    }

    private static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        boolean mars = mc.level.dimension().equals(Planets.MARS_KEY);
        if (!mars && ClientWeatherView.intensity() > 0) ClientWeatherView.set(0, 0);
        jetpack(mc, player);
        if (!FIRING.isEmpty() && mc.level.getGameTime() % 4 == 0) {
            // Stage 7J: other players' jetpacks show the same exhaust as your own
            for (int id : FIRING) {
                var other = mc.level.getEntity(id);
                if (other != null && other != player) {
                    mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.FLAME, other.getX(), other.getY() + 0.6, other.getZ(), 0, -0.2, 0);
                }
            }
        }
        if (mars) dust(mc, player);
        float intensity = ClientWeatherView.intensity();
        if (player.getVehicle() instanceof com.starhaven.vehicle.RoverEntity rover && (motor == null || motor.isStopped())) {
            motor = new MotorSound(rover);
            mc.getSoundManager().play(motor);
        }
        if (mars && intensity > 0.05f && (storm == null || storm.isStopped())) {
            storm = new StormSound();
            mc.getSoundManager().play(storm);
        }
    }

    /** Jetpack: hold jump in the air; thrust pushes up only (no free flight) while propellant lasts. */
    private static void jetpack(Minecraft mc, LocalPlayer player) {
        boolean thrust = mc.options.keyJump.isDown() && !player.onGround() && !player.isPassenger() && !player.getAbilities().flying
            && !player.isInWater() && Jetpack.worn(player) && Jetpack.fuel(player) - jetTicks > 0 && mc.screen == null;
        if (thrust) {
            Vec3 v = player.getDeltaMovement();
            double g = 0.08 * Planets.gravity(player.level());
            player.setDeltaMovement(v.x, Math.min(0.28, v.y + g + 0.035), v.z);
            player.resetFallDistance();
            jetTicks++;
            if (jetTicks % 4 == 0) {
                mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.FLAME, player.getX(), player.getY() + 0.6, player.getZ(), 0, -0.2, 0);
            }
            if (jetTicks % 8 == 1) player.playSound(ModSounds.EXOSUIT_JETS, 0.35f, 1.4f);
        }
        if (jetTicks > 0 && (!thrust || jetTicks >= 10)) {
            ClientPlayNetworking.send(new ModNetwork.JetpackBurn(jetTicks));
            jetTicks = 0;
        }
        if (thrust != jetReported) {                     // Stage 7J: other players see the flames (one packet per change)
            jetReported = thrust;
            ClientPlayNetworking.send(new ModNetwork.JetpackState(thrust));
        }
    }

    /** Dust carried on the wind around the player (more in a storm; a few motes on calm days). */
    private static void dust(Minecraft mc, LocalPlayer player) {
        float i = ClientWeatherView.intensity();
        // fine motes, many of them, blown along by the wind (big particles read as confetti, not dust)
        int count = i > 0.02f ? (int) (i * 70) : (mc.level.random.nextInt(6) == 0 ? 1 : 0);
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(0.80f, 0.55f, 0.36f), 0.45f + 0.35f * i);
        for (int k = 0; k < count; k++) {
            double x = player.getX() + (mc.level.random.nextDouble() - 0.5) * 24;
            double y = player.getY() + mc.level.random.nextDouble() * 8 - 1;
            double z = player.getZ() + (mc.level.random.nextDouble() - 0.5) * 24;
            mc.level.addParticle(dust, x, y, z, 0.5 + i, 0.02, 0.15);
        }
    }

    /** The storm's wind, looping while it blows, as loud as the storm is strong. */
    private static MotorSound motor;

    /** The rover's electric motor for its driver: a seamless loop, louder and higher with speed, silent at rest. */
    static final class MotorSound extends AbstractTickableSoundInstance {
        private final com.starhaven.vehicle.RoverEntity rover;

        MotorSound(com.starhaven.vehicle.RoverEntity rover) {
            super(ModSounds.ROVER_MOTOR, SoundSource.NEUTRAL, net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom());
            this.rover = rover;
            looping = true;
            delay = 0;
            volume = 0.01f;
            relative = true;
        }

        @Override
        public void tick() {
            var p = Minecraft.getInstance().player;
            if (p == null || p.getVehicle() != rover || rover.isRemoved()) {
                stop();
                return;
            }
            double speed = new net.minecraft.world.phys.Vec3(rover.getX() - rover.xo, 0, rover.getZ() - rover.zo).length();
            float f = (float) Math.min(1, speed / com.starhaven.vehicle.RoverEntity.TOP_SPEED);
            volume = Mth.lerp(0.15f, volume, rover.energy() > 0 ? 0.06f + 0.42f * f : 0);   // Stage 7 mix: was 0.08 + 0.55 f
            pitch = Mth.lerp(0.15f, pitch, 0.75f + 0.55f * f);
        }
    }

    static final class StormSound extends AbstractTickableSoundInstance {
        StormSound() {
            super(ModSounds.STORM_WIND, SoundSource.AMBIENT, net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.01f;
            relative = true;
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            boolean mars = mc.level != null && mc.level.dimension().equals(Planets.MARS_KEY);
            float target = mars ? ClientWeatherView.intensity() * 0.9f : 0;
            // muffled indoors (habitat, vehicle cab, shelter)
            if (com.starhaven.client.ClientState.air != com.starhaven.survival.Breathing.Air.VACUUM) target *= 0.25f;
            volume = Mth.lerp(0.05f, volume, target);
            if (!mars || ClientWeatherView.intensity() <= 0.0f && volume < 0.01f) stop();
        }
    }
}
