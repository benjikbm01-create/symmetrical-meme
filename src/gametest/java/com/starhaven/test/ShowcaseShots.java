package com.starhaven.test;

import com.mojang.blaze3d.platform.NativeImage;
import com.starhaven.Starhaven;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import com.starhaven.odyssey.OdysseyPanels;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.odyssey.Role;
import com.starhaven.registry.ModEntities;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Showcase: cinematic real-client screenshots of the whole mod (dev only: {@code -Dstarhaven.showcase=true} and a
 * {@code showcase-shots} marker in the run directory {@code build/showcase}; {@code ./gradlew runShowcaseShots
 * -PshowcaseWorld=<save>} under Xvfb at 1920x1080 on a copy of a test world in {@code build/showcase/saves/<save>}).
 * <p>
 * The plan is a small command script so compositions can be refined without rebuilding: the client reads
 * {@code showcase-cmd.txt} from the run directory whenever its queue is empty, runs it and deletes it (one command per
 * line, {@code #} comments). The camera is a spectator with the HUD hidden; every {@code cam} waits until the chunks
 * around it are loaded, every section is compiled and the light has had time to settle. Screenshots land in
 * {@code screenshots/<name>.png}. Commands:
 * <pre>
 * init                                   spectator, HUD off, no day/weather cycle, cinematic options
 * opt rd|fov|clouds|graphics|gamma|blend &lt;v&gt;
 * time &lt;ticks&gt; | weather clear|rain|thunder | nv on|off | storm &lt;0..1&gt;|off
 * cam &lt;dim&gt; &lt;x&gt; &lt;y|~dy&gt; &lt;z&gt; &lt;yaw&gt; &lt;pitch&gt;        camera (y "~3" = 3 above the surface there)
 * camlook &lt;dim&gt; &lt;x&gt; &lt;y|~dy&gt; &lt;z&gt; &lt;tx&gt; &lt;ty|~dy&gt; &lt;tz&gt;
 * turn &lt;yaw&gt; &lt;pitch&gt; | wait &lt;ticks&gt; | settle [ticks] | shot &lt;name&gt;
 * pose &lt;entity&gt; &lt;x&gt; &lt;y|~dy&gt; &lt;z&gt; &lt;yaw&gt; [display] [ai]   harness-placed creature (AI off unless "ai")
 * unpose | place &lt;block&gt; &lt;x&gt; &lt;y&gt; &lt;z&gt;
 * find &lt;dim&gt; &lt;block&gt; &lt;x&gt; &lt;z&gt; &lt;r&gt; [n]           logs the nearest surface-ish blocks
 * map &lt;dim&gt; &lt;x&gt; &lt;z&gt; &lt;r&gt;                          maps/&lt;dim&gt;_&lt;x&gt;_&lt;z&gt;.png, top-down terrain
 * odyssey captain | odyssey go &lt;dest&gt; | odyssey in &lt;x y z tx ty tz&gt; | odyssey out &lt;ahead side up&gt; [tahead tside tup]
 * journey &lt;from&gt; &lt;to&gt; &lt;progress&gt; [yaw] | look &lt;yawOffset&gt; &lt;pitch&gt; | camtype first|back|front | dismount
 * moonbase &lt;dim&gt; &lt;x&gt; &lt;z&gt;                           a habitat base built with the real module builder
 * quit
 * </pre>
 */
public final class ShowcaseShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, idle;
    private static volatile Vec3 target;
    private static volatile ResourceKey<Level> targetDim;
    private static volatile float camYaw, camPitch;
    private static volatile boolean placed;
    private static final List<Entity> POSED = new ArrayList<>();
    private static volatile SkylarkEntity ship;
    private static volatile VesselRecord odyssey;

    static boolean active() {
        return Boolean.getBoolean("starhaven.showcase") && Files.exists(Path.of("showcase-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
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
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
            mc.player.respawn();
            mc.setScreen(null);
        }
        mc.getToasts().clear();
        if (steps.isEmpty()) {
            if (!inWorld()) return;
            Path cmd = Path.of("showcase-cmd.txt");
            if (Files.exists(cmd)) {
                try {
                    List<String> lines = Files.readAllLines(cmd);
                    Files.delete(cmd);
                    Starhaven.LOG.info("[showcase] running {} lines", lines.size());
                    for (String line : lines) parse(line.strip());
                    then(0, () -> true, () -> Starhaven.LOG.info("[showcase] idle"));
                } catch (Throwable t) {
                    Starhaven.LOG.error("[showcase] bad command file", t);
                }
            } else if (++idle > 20 * 60 * 40) {
                Starhaven.LOG.error("[showcase] idle for 40 minutes; stopping");
                mc.stop();
            }
            return;
        }
        idle = 0;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck % 200 == 0) Starhaven.LOG.warn("[showcase] waiting {} ticks", stuck);
            if (stuck > 1600) {
                Starhaven.LOG.error("[showcase] step never became ready; going on");
                stuck = 0;
                steps.poll();
                steps.addFirst(new Step(() -> true, step.action(), 0));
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
            Starhaven.LOG.error("[showcase] step failed", t);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static MinecraftServer server() {
        return Minecraft.getInstance().getSingleplayerServer();
    }

    private static ServerPlayer camera(MinecraftServer server) {
        ServerPlayer p = server.getPlayerList().getPlayer(Minecraft.getInstance().getUser().getProfileId());
        return p != null ? p : server.getPlayerList().getPlayers().getFirst();
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        MinecraftServer server = server();
        server.execute(() -> {
            try {
                action.accept(camera(server));
            } catch (Throwable t) {
                Starhaven.LOG.error("[showcase] server step failed", t);
            }
        });
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && server() != null;
    }

    private static ResourceKey<Level> dim(String id) {
        if (!id.contains(":")) id = (id.equals("overworld") ? "minecraft:" : "starhaven:") + id;
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(id));
    }

    private static int surface(ServerLevel l, int x, int z) {
        l.getChunk(x >> 4, z >> 4);
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** "~3": three above the surface at (x, z); otherwise an absolute height. */
    private static double y(ServerLevel l, String s, double x, double z) {
        if (s.startsWith("~")) return surface(l, Mth.floor(x), Mth.floor(z)) + (s.length() > 1 ? Double.parseDouble(s.substring(1)) : 0);
        return Double.parseDouble(s);
    }

    private static float[] look(Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
        return new float[]{yaw, pitch};
    }

    private static void face(float yaw, float pitch) {
        var pl = Minecraft.getInstance().player;
        if (pl == null || pl.getVehicle() != null) return;   // seated: "look" turns the head relative to the seat
        turnHead(yaw, pitch);
    }

    private static void turnHead(float yaw, float pitch) {
        var pl = Minecraft.getInstance().player;
        if (pl == null) return;
        pl.setYRot(yaw);
        pl.setXRot(pitch);
        pl.setYHeadRot(yaw);
        pl.yRotO = yaw;
        pl.xRotO = pitch;
        pl.yHeadRotO = yaw;
    }

    /** Every chunk within {@code r} of the camera is on the client and every section in view has been compiled. */
    private static boolean loaded(int r) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz > r * r) continue;
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return mc.levelRenderer.hasRenderedAllSections();
    }

    private static boolean arrived() {
        var pl = Minecraft.getInstance().player;
        Vec3 t = target;
        return placed && pl != null && t != null && pl.position().distanceTo(t) < 3
            && (targetDim == null || pl.level().dimension().equals(targetDim));
    }

    private static int loadRadius() {
        return Math.max(2, Math.min(Minecraft.getInstance().options.getEffectiveRenderDistance() - 2, 10));
    }

    /** After a camera move: wait for the place, the chunks and the compiled sections, then let the light settle. */
    private void settle(int ticks) {
        then(10, () -> arrived() && loaded(loadRadius()), () -> face(camYaw, camPitch));
        then(ticks, () -> true, () -> face(camYaw, camPitch));
        then(5, () -> loaded(loadRadius()), () -> face(camYaw, camPitch));
    }

    private static void place(ServerPlayer p, ResourceKey<Level> d, Vec3 at, float yaw, float pitch) {
        ServerLevel l = p.server.getLevel(d);
        target = at;
        targetDim = d;
        camYaw = yaw;
        camPitch = pitch;
        p.teleportTo(l, at.x, at.y, at.z, yaw, pitch);
        placed = true;
        Starhaven.LOG.info("[showcase] camera {} {} yaw {} pitch {}", d.location(), String.format("%.1f %.1f %.1f", at.x, at.y, at.z), yaw, pitch);
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        mc.getToasts().clear();
        mc.gui.getChat().clearMessages(false);
        var pl = mc.player;
        Starhaven.LOG.info("[showcase] shot {} at {} {} yaw {} pitch {}", name, pl.level().dimension().location(),
            String.format("%.1f %.1f %.1f", pl.getX(), pl.getY(), pl.getZ()), pl.getYRot(), pl.getXRot());
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[showcase] {} -> {}", name, msg.getString()));
    }

    // ------------------------------------------------------------------ the command language

    private void parse(String line) {
        if (line.isEmpty() || line.startsWith("#")) return;
        String[] a = line.split("\\s+");
        Starhaven.LOG.info("[showcase] > {}", line);
        switch (a[0]) {
            case "init" -> then(40, ShowcaseShots::inWorld, () -> {
                Minecraft mc = Minecraft.getInstance();
                mc.options.hideGui = true;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.bobView().set(false);
                mc.options.graphicsMode().set(GraphicsStatus.FANCY);
                mc.options.cloudStatus().set(CloudStatus.FANCY);
                mc.options.ambientOcclusion().set(true);
                mc.options.entityShadows().set(true);
                mc.options.entityDistanceScaling().set(5.0);
                onServer(p -> {
                    p.setGameMode(GameType.SPECTATOR);
                    p.getInventory().clearContent();
                    p.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server);
                    p.server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.server);
                    p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
                    p.server.getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, p.server);
                    p.server.overworld().setWeatherParameters(200000, 0, false, false);
                });
            });
            case "opt" -> then(2, () -> true, () -> {
                var o = Minecraft.getInstance().options;
                switch (a[1]) {
                    case "rd" -> o.renderDistance().set(Integer.parseInt(a[2]));
                    case "fov" -> o.fov().set(Integer.parseInt(a[2]));
                    case "clouds" -> o.cloudStatus().set(CloudStatus.valueOf(a[2].toUpperCase()));
                    case "graphics" -> o.graphicsMode().set(GraphicsStatus.valueOf(a[2].toUpperCase()));
                    case "gamma" -> o.gamma().set(Double.parseDouble(a[2]));
                    case "blend" -> o.biomeBlendRadius().set(Integer.parseInt(a[2]));
                    default -> Starhaven.LOG.warn("[showcase] unknown option {}", a[1]);
                }
            });
            case "time" -> then(1, () -> true, () -> onServer(p -> p.server.overworld().setDayTime(Long.parseLong(a[1]))));
            case "weather" -> then(1, () -> true, () -> onServer(p -> {
                switch (a[1]) {
                    case "rain" -> p.server.overworld().setWeatherParameters(0, 200000, true, false);
                    case "thunder" -> p.server.overworld().setWeatherParameters(0, 200000, true, true);
                    default -> p.server.overworld().setWeatherParameters(200000, 0, false, false);
                }
            }));
            case "nv" -> then(1, () -> true, () -> onServer(p -> {
                if (a[1].equals("on")) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60 * 60, 0, false, false, false));
                else p.removeEffect(MobEffects.NIGHT_VISION);
            }));
            case "storm" -> then(1, () -> true, () -> com.starhaven.obsidian.TempestStorms.forced = a[1].equals("off") ? null : Float.parseFloat(a[1]));
            case "cam" -> {
                then(1, () -> true, () -> placed = false);
                then(1, () -> true, () -> onServer(p -> {
                    ResourceKey<Level> d = dim(a[1]);
                    ServerLevel l = p.server.getLevel(d);
                    double x = Double.parseDouble(a[2]), z = Double.parseDouble(a[4]);
                    place(p, d, new Vec3(x, y(l, a[3], x, z), z), Float.parseFloat(a[5]), Float.parseFloat(a[6]));
                }));
                settle(60);
            }
            case "camlook" -> {
                then(1, () -> true, () -> placed = false);
                then(1, () -> true, () -> onServer(p -> {
                    ResourceKey<Level> d = dim(a[1]);
                    ServerLevel l = p.server.getLevel(d);
                    double x = Double.parseDouble(a[2]), z = Double.parseDouble(a[4]);
                    double tx = Double.parseDouble(a[5]), tz = Double.parseDouble(a[7]);
                    Vec3 from = new Vec3(x, y(l, a[3], x, z), z);
                    float[] lk = look(from.add(0, 1.62, 0), new Vec3(tx, y(l, a[6], tx, tz), tz));
                    place(p, d, from, lk[0], lk[1]);
                }));
                settle(60);
            }
            case "turn" -> then(2, () -> true, () -> {
                camYaw = Float.parseFloat(a[1]);
                camPitch = Float.parseFloat(a[2]);
                face(camYaw, camPitch);
            });
            case "wait" -> then(Integer.parseInt(a[1]), () -> true, () -> face(camYaw, camPitch));
            case "settle" -> settle(a.length > 1 ? Integer.parseInt(a[1]) : 60);
            case "shot" -> {
                then(2, () -> true, () -> face(camYaw, camPitch));
                then(3, () -> true, () -> shot(a[1]));
            }
            case "pose" -> then(1, () -> true, () -> onServer(p -> pose(p, a)));
            case "astronaut" -> then(1, () -> true, () -> onServer(p -> astronaut(p, a)));
            case "unpose" -> then(1, () -> true, () -> onServer(p -> {
                POSED.forEach(Entity::discard);
                POSED.clear();
            }));
            case "place" -> then(1, () -> true, () -> onServer(p -> {
                Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(a[1]));
                p.serverLevel().setBlockAndUpdate(new BlockPos(Integer.parseInt(a[2]), Integer.parseInt(a[3]), Integer.parseInt(a[4])), b.defaultBlockState());
            }));
            case "find" -> then(1, () -> true, () -> onServer(p -> find(p, a)));
            case "map" -> then(1, () -> true, () -> onServer(p -> map(p, a)));
            case "odyssey" -> odysseyCommand(a);
            case "site" -> {
                then(1, () -> true, () -> placed = false);
                then(1, () -> true, () -> onServer(p -> {
                    ResourceKey<Level> d = dim(a[1]);
                    ServerLevel l = p.server.getLevel(d);
                    var plan = com.starhaven.deepspace.DeepSpaceSites.plan(com.starhaven.deepspace.DeepSpaceSites.byId(a[2]), l.getSeed());
                    Vec3 from = siteLocal(plan, Double.parseDouble(a[3]), Double.parseDouble(a[4]), Double.parseDouble(a[5]));
                    Vec3 to = siteLocal(plan, Double.parseDouble(a[6]), Double.parseDouble(a[7]), Double.parseDouble(a[8]));
                    float[] lk = look(from.add(0, 1.62, 0), to);
                    place(p, d, from, lk[0], lk[1]);
                }));
                settle(60);
            }
            case "journey" -> journey(a);
            case "look" -> then(2, () -> true, () -> {
                var pl = Minecraft.getInstance().player;
                float base = pl.getVehicle() != null ? pl.getVehicle().getYRot() : 0;
                turnHead(base + Float.parseFloat(a[1]), Float.parseFloat(a[2]));
            });
            case "camtype" -> then(2, () -> true, () -> Minecraft.getInstance().options.setCameraType(switch (a[1]) {
                case "back" -> CameraType.THIRD_PERSON_BACK;
                case "front" -> CameraType.THIRD_PERSON_FRONT;
                default -> CameraType.FIRST_PERSON;
            }));
            case "dismount" -> then(5, () -> true, () -> onServer(p -> {
                if (p.getVehicle() != null) p.stopRiding();
                if (ship != null) ship.discard();
                ship = null;
                p.setGameMode(GameType.SPECTATOR);
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
            }));
            case "pad" -> then(1, () -> true, () -> onServer(p -> pad(p, a)));
            case "moonbase" -> then(1, () -> true, () -> onServer(p -> moonbase(p, dim(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]))));
            case "quit" -> then(20, () -> true, () -> Minecraft.getInstance().stop());
            default -> Starhaven.LOG.warn("[showcase] unknown command {}", line);
        }
    }

    // ------------------------------------------------------------------ creatures and lookups

    private static void pose(ServerPlayer p, String[] a) {
        ServerLevel l = p.serverLevel();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(a[1].contains(":") ? a[1] : "starhaven:" + a[1]));
        double x = Double.parseDouble(a[2]), z = Double.parseDouble(a[4]);
        double yy = y(l, a[3], x, z);
        float yaw = Float.parseFloat(a[5]);
        Entity e = type.create(l);
        if (e == null) return;
        e.moveTo(x, yy, z, yaw, 0);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        boolean ai = a.length > 7 && a[7].equals("ai");
        if (e instanceof Mob m) {
            m.setNoAi(!ai);
            m.setPersistenceRequired();
        }
        l.addFreshEntity(e);
        if (a.length > 6 && e instanceof com.starhaven.creature.Wildlife w) w.setDisplay(Integer.parseInt(a[6]));
        POSED.add(e);
        Starhaven.LOG.info("[showcase] posed {} at {} {} {}", a[1], x, yy, z);
    }

    private static ServerPlayer stand;

    /**
     * Harness-staged (reported): a second, server-side player in a full spacesuit standing at a spot for scale (the
     * "lone astronaut"), name tag hidden. {@code astronaut off} sends them away.
     */
    private static void astronaut(ServerPlayer p, String[] a) {
        var server = p.server;
        if (a[1].equals("off")) {
            if (stand != null) stand.teleportTo(server.overworld(), 0.5, 320, 0.5, 0, 0);
            return;
        }
        if (stand == null) {
            var profile = new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5a7a7e00-0000-4000-8000-0000000a57a0"), "Astronaut");
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false);
            stand = new ServerPlayer(server, server.overworld(), profile, net.minecraft.server.level.ClientInformation.createDefault());
            var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(connection);
            server.getPlayerList().placeNewPlayer(connection, stand, cookie);
            var board = server.getScoreboard();
            var team = board.getPlayerTeam("showcase");
            if (team == null) team = board.addPlayerTeam("showcase");
            team.setNameTagVisibility(net.minecraft.world.scores.Team.Visibility.NEVER);
            board.addPlayerToTeam(stand.getScoreboardName(), team);
            stand.setGameMode(GameType.CREATIVE);
            stand.getAbilities().flying = true;
            stand.getAbilities().invulnerable = true;
            stand.onUpdateAbilities();
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SPACESUIT_HELMET));
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SPACESUIT_CHESTPLATE));
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SPACESUIT_LEGGINGS));
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SPACESUIT_BOOTS));
        }
        ServerLevel l = p.serverLevel();
        double x = Double.parseDouble(a[1]), z = Double.parseDouble(a[3]);
        double yy = y(l, a[2], x, z);
        float yaw = Float.parseFloat(a[4]), pitch = a.length > 5 ? Float.parseFloat(a[5]) : 0;
        stand.getAbilities().flying = !a[2].startsWith("~") || a.length > 6;
        stand.onUpdateAbilities();
        if (stand.level() != l) stand.teleportTo(l, x, yy, z, yaw, pitch);
        stand.moveTo(x, yy, z, yaw, pitch);
        stand.setYHeadRot(yaw);
        stand.setYBodyRot(yaw);
        stand.connection.teleport(x, yy, z, yaw, pitch);
        Starhaven.LOG.info("[showcase] astronaut at {} {} {} in {}", x, yy, z, l.dimension().location());
    }

    private static void find(ServerPlayer p, String[] a) {
        ServerLevel l = p.server.getLevel(dim(a[1]));
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(a[2].contains(":") ? a[2] : "starhaven:" + a[2]));
        int x0 = Integer.parseInt(a[3]), z0 = Integer.parseInt(a[4]), r = Integer.parseInt(a[5]), n = a.length > 6 ? Integer.parseInt(a[6]) : 8;
        int depth = a.length > 7 ? Integer.parseInt(a[7]) : 24;
        List<BlockPos> hits = new ArrayList<>();
        for (int x = x0 - r; x <= x0 + r; x += 2) for (int z = z0 - r; z <= z0 + r; z += 2) {
            int top = l.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
            for (int y = top + 1; y > top - depth && y > l.getMinBuildHeight(); y--) {
                if (l.getBlockState(new BlockPos(x, y, z)).is(block)) {
                    hits.add(new BlockPos(x, y, z));
                    break;
                }
            }
        }
        hits.sort(java.util.Comparator.comparingDouble(b -> (b.getX() - x0) * (double) (b.getX() - x0) + (b.getZ() - z0) * (double) (b.getZ() - z0)));
        Starhaven.LOG.info("[showcase] find {} near {},{} r{}: {} hits, nearest {}", a[2], x0, z0, r, hits.size(), hits.subList(0, Math.min(n, hits.size())));
    }

    /** A top-down picture of the terrain (map colours, shaded by height like a map) for planning a composition. */
    private static void map(ServerPlayer p, String[] a) {
        ServerLevel l = p.server.getLevel(dim(a[1]));
        int x0 = Integer.parseInt(a[2]), z0 = Integer.parseInt(a[3]), r = Integer.parseInt(a[4]);
        int size = 2 * r + 1;
        int[][] h = new int[size][size];
        int lo = 999, hi = -999;
        try (NativeImage img = new NativeImage(size, size, false)) {
            for (int i = 0; i < size; i++) for (int j = 0; j < size; j++) {
                int x = x0 - r + i, z = z0 - r + j;
                int top = l.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15) - 1;
                h[i][j] = top;
                lo = Math.min(lo, top);
                hi = Math.max(hi, top);
            }
            for (int i = 0; i < size; i++) for (int j = 0; j < size; j++) {
                int x = x0 - r + i, z = z0 - r + j;
                BlockPos pos = new BlockPos(x, h[i][j], z);
                BlockState s = l.getBlockState(pos);
                MapColor c = s.getMapColor(l, pos);
                if (c == MapColor.NONE) c = MapColor.COLOR_BLACK;
                int north = j > 0 ? h[i][j - 1] : h[i][j];
                MapColor.Brightness b = h[i][j] > north ? MapColor.Brightness.HIGH : h[i][j] < north ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
                int col = c.calculateRGBColor(b);
                if ((i == r && Math.abs(j - r) < 4) || (j == r && Math.abs(i - r) < 4)) col = 0xFF0000FF;   // the centre (red)
                if (((x & 15) == 0 && (z & 1) == 0) || ((z & 15) == 0 && (x & 1) == 0)) col = (col & 0xFEFEFEFE) >>> 1 | 0xFF000000;   // chunk grid
                img.setPixelRGBA(i, j, col);
            }
            Path out = Path.of("maps", a[1].replace(':', '_') + "_" + x0 + "_" + z0 + ".png");
            Files.createDirectories(out.getParent());
            img.writeToFile(out);
            Starhaven.LOG.info("[showcase] map {} around {},{} r{}: heights {}..{} (north up, x right) -> {}", a[1], x0, z0, r, lo, hi, out);
        } catch (IOException e) {
            Starhaven.LOG.error("[showcase] map failed", e);
        }
    }

    /** A point in a deep-space site's local frame (x across, y up, z bow to stern), as DeepSpaceShots frames them. */
    private static Vec3 siteLocal(com.starhaven.deepspace.SitePlan p, double x, double y, double z) {
        BlockPos a = p.world((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        BlockPos o = p.world(0, 0, 0);
        BlockPos dx = p.world(1, 0, 0).subtract(o), dz = p.world(0, 0, 1).subtract(o);
        double fx = x - Math.floor(x), fz = z - Math.floor(z);
        return Vec3.atBottomCenterOf(a).add(dx.getX() * (fx - 0.5) + dz.getX() * (fz - 0.5), y - Math.floor(y),
            dx.getZ() * (fx - 0.5) + dz.getZ() * (fz - 0.5));
    }

    // ------------------------------------------------------------------ the Odyssey

    private static CompoundTag ref(String page) {
        CompoundTag r = new CompoundTag();
        r.putInt("vessel", odyssey.id);
        r.putString("page", page);
        return r;
    }

    private void odysseyCommand(String[] a) {
        switch (a[1]) {
            case "captain" -> then(1, () -> true, () -> onServer(p -> {
                odyssey = Odysseys.all(p.server).stream().findFirst().orElse(null);
                if (odyssey == null) {
                    Starhaven.LOG.error("[showcase] no Odyssey in this world");
                    return;
                }
                odyssey.roles.put(p.getUUID(), Role.CAPTAIN);   // harness: the camera is the ship's captain
                odyssey.names.put(p.getUUID(), p.getGameProfile().getName());
                SpaceData.get(p.server).touch();
                Starhaven.LOG.info("[showcase] Odyssey '{}' in {} at {} yaw {} state {}", odyssey.name, odyssey.dimension.location(), odyssey.ground,
                    odyssey.yaw, odyssey.state);
            }));
            case "go" -> {
                then(1, () -> odyssey != null, () -> onServer(p -> {
                    // harness (reported): tanks and battery topped up, the routes known; the departure is the real bridge action
                    odyssey.fuel = odyssey.stats().fuelCapacity();
                    odyssey.energy = Math.max(odyssey.energy, 300_000);
                    odyssey.oxygen = Math.max(odyssey.oxygen, 20_000);
                    if (!odyssey.reactorOn) OdysseyPanels.act(p, ref(OdysseyPanels.REACTOR), "reactor", "");
                    com.starhaven.discovery.Discoveries.unlock(p, "research_route_elysian");
                    p.setGameMode(GameType.CREATIVE);
                    var why = Odysseys.launch(p.server, odyssey, Planets.byId(a[2]).orElseThrow(), p, true);
                    if (why != null) Starhaven.LOG.warn("[showcase] departure refused: {}", why.getString());
                    p.setGameMode(GameType.SPECTATOR);
                    Starhaven.LOG.info("[showcase] Odyssey departs for {}: state {}, {} ticks", a[2], odyssey.state, odyssey.transitTicks);
                }));
                double f = a.length > 3 ? Double.parseDouble(a[3]) : 0.995;
                then(20, () -> odyssey.state == VesselRecord.State.TRANSIT, () -> onServer(p -> {
                    odyssey.stateTicks = (int) (odyssey.transitTicks * f);   // harness: the crossing fast-forwarded
                    SpaceData.get(p.server).touch();
                }));
                if (a.length > 3) then(100, () -> true, () -> { });   // mid-crossing: let the journey view catch up
                else then(20, () -> odyssey.state == VesselRecord.State.LANDED, () -> Starhaven.LOG.info("[showcase] Odyssey arrived in {} at {}",
                    odyssey.dimension.location(), odyssey.ground));
            }
            case "finish" -> {
                then(1, () -> odyssey != null && odyssey.state == VesselRecord.State.TRANSIT, () -> onServer(p -> {
                    odyssey.stateTicks = (int) (odyssey.transitTicks * 0.995);
                    SpaceData.get(p.server).touch();
                }));
                then(20, () -> odyssey.state == VesselRecord.State.LANDED, () -> Starhaven.LOG.info("[showcase] Odyssey arrived in {} at {}",
                    odyssey.dimension.location(), odyssey.ground));
            }
            case "upgrade" -> then(1, () -> odyssey != null, () -> onServer(p -> {
                // harness (reported): an upgrade fitted into a free slot, as the Shipyard would
                var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("starhaven:" + a[2]));
                for (int i = 0; i < odyssey.upgrades.getContainerSize(); i++) {
                    if (odyssey.upgrades.getItem(i).is(item)) return;
                    if (odyssey.upgrades.getItem(i).isEmpty()) {
                        odyssey.upgrades.setItem(i, new net.minecraft.world.item.ItemStack(item));
                        SpaceData.get(p.server).touch();
                        Starhaven.LOG.info("[showcase] Odyssey fitted with {}", a[2]);
                        return;
                    }
                }
                Starhaven.LOG.warn("[showcase] no free upgrade slot for {}", a[2]);
            }));
            case "in" -> {
                then(1, () -> true, () -> placed = false);
                then(1, () -> odyssey != null, () -> onServer(p -> {
                    Vec3 o = Vec3.atLowerCornerOf(odyssey.cellOrigin());
                    Vec3 from = o.add(Double.parseDouble(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4]));
                    Vec3 to = o.add(Double.parseDouble(a[5]), Double.parseDouble(a[6]), Double.parseDouble(a[7]));
                    float[] lk = look(from.add(0, 1.62, 0), to);
                    place(p, Planets.INTERIORS_KEY, from, lk[0], lk[1]);
                }));
                settle(60);
            }
            case "out" -> {
                then(1, () -> true, () -> placed = false);
                then(1, () -> odyssey != null, () -> onServer(p -> {
                    Vec3 nose = Vec3.directionFromRotation(0, odyssey.yaw);
                    Vec3 right = new Vec3(-nose.z, 0, nose.x);
                    Vec3 from = odyssey.ground.add(nose.scale(Double.parseDouble(a[2]))).add(right.scale(Double.parseDouble(a[3])))
                        .add(0, Double.parseDouble(a[4]), 0);
                    double ta = a.length > 5 ? Double.parseDouble(a[5]) : 0, ts = a.length > 6 ? Double.parseDouble(a[6]) : 0,
                        tu = a.length > 7 ? Double.parseDouble(a[7]) : 6;
                    Vec3 to = odyssey.ground.add(nose.scale(ta)).add(right.scale(ts)).add(0, tu, 0);
                    float[] lk = look(from.add(0, 1.62, 0), to);
                    place(p, odyssey.dimension, from, lk[0], lk[1]);
                }));
                settle(80);
            }
            default -> Starhaven.LOG.warn("[showcase] unknown odyssey command {}", a[1]);
        }
    }

    // ------------------------------------------------------------------ a shuttle mid-journey

    @SuppressWarnings("unchecked")
    private static void setStateTicks(SkylarkEntity s, int ticks) {
        try {
            var f = SkylarkEntity.class.getDeclaredField("STATE_TICKS");
            f.setAccessible(true);
            s.getEntityData().set((EntityDataAccessor<Integer>) f.get(null), ticks);
        } catch (ReflectiveOperationException e) {
            Starhaven.LOG.error("[showcase] cannot set the shuttle's progress", e);
        }
    }

    /** A shuttle loaded mid-crossing in the transit lane (as after a restart), the camera player in its seat. */
    private void journey(String[] a) {
        Planet from = Planets.byId(a[1]).orElseThrow(), to = Planets.byId(a[2]).orElseThrow();
        float f = Float.parseFloat(a[3]);
        float heading = a.length > 4 ? Float.parseFloat(a[4]) : 0;
        then(1, () -> true, () -> placed = false);
        then(5, () -> true, () -> onServer(p -> {
            if (p.getVehicle() != null) p.stopRiding();
            if (ship != null) ship.discard();
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            ServerLevel lane = p.server.getLevel(Planets.INTERIORS_KEY);
            SkylarkEntity s = ModEntities.SKYLARK.create(lane);
            Vec3 pos = SkylarkEntity.lanePosition(s.getUUID());
            s.moveTo(pos.x, pos.y, pos.z, heading, 0);
            int length = Math.max(6000, Travel.ticks(from, to, null));
            CompoundTag tag = s.saveWithoutId(new CompoundTag());
            tag.putInt("State", SkylarkEntity.State.TRANSIT.ordinal());
            tag.putString("TransitFrom", from.id());
            tag.putInt("TransitTicks", length);
            tag.putInt("StateTicks", (int) (length * f));
            tag.putString("Destination", Destination.surface(to).encode());
            tag.putInt("Fuel", 1000);
            tag.putInt("Oxygen", 4000);
            s.load(tag);
            lane.getChunk(BlockPos.containing(pos));
            lane.addFreshEntity(s);
            p.teleportTo(lane, pos.x, pos.y, pos.z, heading, 0);
            p.startRiding(s, true);
            ship = s;
            target = pos;
            targetDim = Planets.INTERIORS_KEY;
            placed = true;
            Starhaven.LOG.info("[showcase] shuttle {} -> {} at {} %", from.id(), to.id(), (int) (f * 100));
        }));
        then(20, () -> arrived() && com.starhaven.client.sky.celestial.JourneyView.update(0), () -> onServer(p -> {
            if (ship != null) setStateTicks(ship, (int) (ship.journeyTicks() * f));
        }));
        then(60, () -> com.starhaven.client.sky.celestial.JourneyView.update(0)
            && Math.abs(com.starhaven.client.sky.celestial.JourneyView.progress - f) < 0.03f && loaded(1), () -> {});
    }

    /**
     * Harness-staged (reported): a landing pad (pad blocks, edge markings, corner landing lights) levelled at the surface
     * of (x, z) in the camera's dimension, half-size h, optionally with a Skylark of the given heading standing on it.
     */
    private static void pad(ServerPlayer p, String[] a) {
        ServerLevel l = p.serverLevel();
        int px = Integer.parseInt(a[1]), pz = Integer.parseInt(a[2]), h = Integer.parseInt(a[3]);
        int py = surface(l, px, pz);
        for (int dx = -h; dx <= h; dx++) for (int dz = -h; dz <= h; dz++) {
            BlockPos b = new BlockPos(px + dx, py - 1, pz + dz);
            boolean edge = Math.abs(dx) == h || Math.abs(dz) == h;
            l.setBlockAndUpdate(b, (edge ? com.starhaven.registry.ModBlocks.LANDING_PAD_MARKING : com.starhaven.registry.ModBlocks.LANDING_PAD).defaultBlockState());
            for (int k = -3; k < 0; k++) if (!l.getBlockState(b.above(k)).isSolid()) l.setBlockAndUpdate(b.above(k), Blocks.STONE.defaultBlockState());
            for (int k = 1; k < 12; k++) l.setBlockAndUpdate(b.above(k), Blocks.AIR.defaultBlockState());
            if (Math.abs(dx) == h && Math.abs(dz) == h) l.setBlockAndUpdate(b.above(), com.starhaven.registry.ModBlocks.LANDING_LIGHT.defaultBlockState());
        }
        if (a.length > 4) {
            SkylarkEntity sky = ModEntities.SKYLARK.create(l);
            sky.moveTo(px + 0.5, py, pz + 0.5, Float.parseFloat(a[4]), 0);
            l.addFreshEntity(sky);
            POSED.add(sky);
        }
        Starhaven.LOG.info("[showcase] pad at {} {} {}", px, py, pz);
    }

    // ------------------------------------------------------------------ a habitat base

    private static HabitatModule attach(ServerLevel level, ServerPlayer p, HabitatModule host, Direction side, ModuleType type, List<HabitatModule> built) {
        int port = -1;
        for (int i = 0; i < host.type.ports.size(); i++) {
            if (ModuleLayout.rotate(host.type.ports.get(i).side(), host.rotation) == side && host.link(i) < 0) port = i;
        }
        if (port < 0) {
            Starhaven.LOG.warn("[showcase] no free {} port on {}", side, host.type);
            return null;
        }
        BlockPos c = ModuleLayout.portCenter(host.type, host.rotation, host.min, port);
        p.teleportTo(level, c.getX() + 0.5, c.getY() + 14, c.getZ() + 0.5, 0, 0);
        HabitatBuilder.Plan plan = HabitatBuilder.plan(level, p, new BlockHitResult(Vec3.atCenterOf(c), side, c, false), type, 0,
            HabitatManager.get(level).modules());
        if (!plan.valid()) {
            Starhaven.LOG.warn("[showcase] {} does not fit on {}: {}", type, host.type, plan.problem().getString());
            return null;
        }
        HabitatModule m = HabitatBuilder.build(level, p, plan);
        built.add(m);
        return m;
    }

    /**
     * Harness-staged (reported): a habitat base built with the real module builder as a creative player would (room,
     * airlock, corridors, observation module, greenhouse, large room), a landing pad with a Skylark, a rover and solar
     * panels, centred on (x, z).
     */
    private static void moonbase(ServerPlayer p, ResourceKey<Level> d, int x, int z) {
        ServerLevel l = p.server.getLevel(d);
        for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) l.getChunk((x >> 4) + cx, (z >> 4) + cz);
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().instabuild = true;
        p.onUpdateAbilities();
        p.teleportTo(l, x + 0.5, surface(l, x, z) + 14, z + 0.5, 0, 0);
        int y = surface(l, x, z);
        List<HabitatModule> built = new ArrayList<>();
        HabitatModule room = HabitatBuilder.buildFree(l, ModuleType.ROOM, 0, new BlockPos(x - 4, y, z - 4));
        built.add(room);
        attach(l, p, room, Direction.SOUTH, ModuleType.AIRLOCK, built);
        HabitatModule east = attach(l, p, room, Direction.EAST, ModuleType.CORRIDOR, built);
        if (east != null) attach(l, p, east, Direction.EAST, ModuleType.OBSERVATION, built);
        HabitatModule west = attach(l, p, room, Direction.WEST, ModuleType.GLASS_CORRIDOR, built);
        if (west != null) attach(l, p, west, Direction.WEST, ModuleType.GREENHOUSE, built);
        HabitatModule north = attach(l, p, room, Direction.NORTH, ModuleType.CORRIDOR, built);
        if (north != null) attach(l, p, north, Direction.NORTH, ModuleType.LARGE_ROOM, built);
        Starhaven.LOG.info("[showcase] base: {} modules around {},{},{}", built.size(), x, y, z);
        // a landing pad south-east with a Skylark on it
        int px = x + 16, pz = z + 14;
        int py = surface(l, px, pz);
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            BlockPos b = new BlockPos(px + dx, py - 1, pz + dz);
            boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
            l.setBlockAndUpdate(b, (edge ? com.starhaven.registry.ModBlocks.LANDING_PAD_MARKING : com.starhaven.registry.ModBlocks.LANDING_PAD).defaultBlockState());
            for (int k = -3; k < 0; k++) if (l.getBlockState(b.above(k)).isAir()) l.setBlockAndUpdate(b.above(k), com.starhaven.registry.ModBlocks.LUNAR_ROCK.defaultBlockState());
            for (int k = 1; k < 12; k++) l.setBlockAndUpdate(b.above(k), Blocks.AIR.defaultBlockState());
            if (Math.abs(dx) == 4 && Math.abs(dz) == 4) l.setBlockAndUpdate(b.above(), com.starhaven.registry.ModBlocks.LANDING_LIGHT.defaultBlockState());
        }
        SkylarkEntity sky = ModEntities.SKYLARK.create(l);
        sky.moveTo(px + 0.5, py, pz + 0.5, 200, 0);
        l.addFreshEntity(sky);
        sky.setFuel(1000);
        // a rover beside the airlock
        var rover = ModEntities.ROVER.create(l);
        int rx = x + 3, rz = z + 15;
        rover.moveTo(rx + 0.5, surface(l, rx, rz), rz + 0.5, 150, 0);
        l.addFreshEntity(rover);
        // solar panels west of the greenhouse
        for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) {
            int sx = x - 30 + i * 2, sz = z + 8 + j * 2;
            int sy = surface(l, sx, sz);
            l.setBlockAndUpdate(new BlockPos(sx, sy, sz), com.starhaven.registry.ModBlocks.SOLAR_PANEL.defaultBlockState());
        }
        p.setGameMode(GameType.SPECTATOR);
        Starhaven.LOG.info("[showcase] pad at {},{},{}; rover at {},{}", px, py, pz, rx, rz);
    }
}
