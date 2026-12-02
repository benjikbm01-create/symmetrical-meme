package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.world.Planets;
import io.netty.buffer.ByteBuf;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Landing-shake reproduction harness (hotfix 0.5.1), server side. Enabled with {@code -Dstarhaven.landrepro=server} on
 * a dedicated server (and {@code =client} on the client, see {@link LandReproClient}). The client asks for a scenario
 * with {@code /landrepro <name>}: a flat pad of stone (and a Docking Port for "pad"), a fuelled Skylark, the player
 * seated in it. Every server tick the ship's state and position are logged ({@code [landsrv]}) and sent to the pilot
 * as a {@link Probe}, so the client log can put its own copy next to the server's.
 */
public final class LandRepro implements ModInitializer {

    /** Server tick, ship state ordinal, position, whether the server lets the pilot steer it. */
    public record Probe(int tick, int state, double x, double y, double z, boolean pilotControls) implements CustomPacketPayload {
        public static final Type<Probe> TYPE = new Type<>(Starhaven.id("landrepro_probe"));
        public static final StreamCodec<ByteBuf, Probe> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Probe::tick, ByteBufCodecs.VAR_INT, Probe::state,
            ByteBufCodecs.DOUBLE, Probe::x, ByteBufCodecs.DOUBLE, Probe::y, ByteBufCodecs.DOUBLE, Probe::z,
            ByteBufCodecs.BOOL, Probe::pilotControls, Probe::new);
        @Override public Type<Probe> type() { return TYPE; }
    }

    public static boolean enabled() {
        return System.getProperty("starhaven.landrepro") != null;
    }

    private static SkylarkEntity ship;
    private static ServerPlayer pilot;
    private static int mountIn = -1;
    private static SkylarkEntity.State last;

    @Override
    public void onInitialize() {
        if (!enabled()) return;
        PayloadTypeRegistry.playS2C().register(Probe.TYPE, Probe.CODEC);
        if (!"server".equals(System.getProperty("starhaven.landrepro"))) return;
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> d.register(Commands.literal("landrepro")
            .then(Commands.argument("scenario", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c -> {
                setup(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "scenario"));
                return 1;
            }))));
        ServerTickEvents.END_SERVER_TICK.register(LandRepro::tick);
    }

    private static int index(String scenario) {
        return Math.abs(scenario.hashCode() % 20);
    }

    private static void setup(ServerPlayer p, String scenario) {
        MinecraftServer server = p.server;
        ResourceKey<Level> dim = scenario.startsWith("moon") ? Planets.MOON_KEY
            : scenario.startsWith("orbit") ? Planets.EARTH_ORBIT_KEY : Level.OVERWORLD;
        ServerLevel l = server.getLevel(dim);
        int x = 1000 + index(scenario) * 200, z = 1000;
        l.getChunk(x >> 4, z >> 4);
        int y0 = dim == Planets.EARTH_ORBIT_KEY ? 100 : Math.max(l.getMinBuildHeight() + 5,
            l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1);
        for (int dx = -40; dx <= 40; dx++) for (int dz = -12; dz <= 12; dz++) {
            l.getChunk((x + dx) >> 4, (z + dz) >> 4);
            l.setBlock(new BlockPos(x + dx, y0 - 1, z + dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
            for (int dy = 0; dy < 24; dy++) l.setBlock(new BlockPos(x + dx, y0 + dy, z + dz), Blocks.AIR.defaultBlockState(), 2);
        }
        double sx = x + 0.5, sz = z + 0.5;
        if (scenario.startsWith("pad")) {
            BlockPos port = new BlockPos(x - 20, y0, z);
            l.setBlockAndUpdate(port, ModBlocks.DOCKING_PORT.defaultBlockState());
            if (l.getBlockEntity(port) instanceof com.starhaven.machine.DockingPortBlockEntity d) d.ensureRegistered("Repro Pad " + scenario);
            sx = x + 12.5;
        }
        p.stopRiding();
        if (ship != null && !ship.isRemoved()) ship.discard();
        p.setGameMode(GameType.SURVIVAL);
        p.teleportTo(l, sx + 3, y0, sz, 90, 0);
        if (scenario.startsWith("cockpit")) {
            // a server that has run a while: entity ids past 32767 (menu data travels as 16-bit shorts)
            try {
                for (var f : net.minecraft.world.entity.Entity.class.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getType() == java.util.concurrent.atomic.AtomicInteger.class) {
                        f.setAccessible(true);
                        java.util.concurrent.atomic.AtomicInteger counter = (java.util.concurrent.atomic.AtomicInteger) f.get(null);
                        if (counter.get() < 40_000) counter.addAndGet(40_000);
                        Starhaven.LOG.info("[landsrv] entity id counter now {}", counter.get());
                    }
                }
            } catch (ReflectiveOperationException e) {
                Starhaven.LOG.error("[landsrv] cannot raise the entity id counter", e);
            }
        }
        SkylarkEntity s = (scenario.contains("kestrel") ? ModEntities.KESTREL : ModEntities.SKYLARK).create(l);
        s.moveTo(sx, y0, sz, 270, 0);   // nose towards +x
        l.addFreshEntity(s);
        s.setFuel(1000);
        s.putOxygen(s.oxygenCapacity());
        ship = s;
        pilot = p;
        mountIn = 2;   // seated at once: nobody waits outside in vacuum or over the void
        last = null;
        Starhaven.LOG.info("[landsrv] setup {} in {} at {} {} {} (ship id {})", scenario, dim.location(), sx, y0, sz, s.getId());
    }

    private static void tick(MinecraftServer server) {
        if (ship == null || pilot == null) return;
        if (mountIn > 0 && --mountIn == 0) {
            pilot.startRiding(ship, true);
            Starhaven.LOG.info("[landsrv] pilot seated: {}", pilot.getVehicle() == ship);
        }
        if (ship.isRemoved()) return;
        SkylarkEntity.State st = ship.state();
        if (st != last) Starhaven.LOG.info("[landsrv] st={} state {} -> {}", server.getTickCount(), last, st);
        last = st;
        boolean ctrl = ship.getControllingPassenger() == pilot;
        Starhaven.LOG.info("[landsrv] st={} {} pos {} {} {} ctrl={}", server.getTickCount(), st,
            String.format("%.3f", ship.getX()), String.format("%.3f", ship.getY()), String.format("%.3f", ship.getZ()), ctrl);
        if (pilot.connection != null) {
            ServerPlayNetworking.send(pilot, new Probe(server.getTickCount(), st.ordinal(), ship.getX(), ship.getY(), ship.getZ(), ctrl));
        }
    }
}
