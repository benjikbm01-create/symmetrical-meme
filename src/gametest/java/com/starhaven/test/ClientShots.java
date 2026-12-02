package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.client.screen.FabricatorScreen;
import com.starhaven.client.screen.ModulePickerScreen;
import com.starhaven.client.screen.PdaScreen;
import com.starhaven.habitat.ModuleType;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.survival.Oxygen;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Drives the real client (dev only, {@code -Dstarhaven.clientshot=true}) through the self-test world: Earth base,
 * screens, a real flight to the Moon, the Moon's sky and terrain, the habitat, the builder preview and the HUD.
 * Screenshots land in {@code build/clientrun/screenshots/}. Coordinates are where the world self-test built things.
 */
public final class ClientShots implements ClientModInitializer {

    private static final BlockPos BASE = new BlockPos(1000, 200, 1000);
    private static final BlockPos PAD = new BlockPos(1000, 200, 1006);
    private static final BlockPos FABRICATOR = new BlockPos(1000, 200, 997);
    private static final BlockPos REFINERY = new BlockPos(1002, 200, 994);
    /** Where the self-test built the Moon habitat (copied from build/selftest/selftest-expect.properties). */
    private static final BlockPos ROOM_MIN = roomMin();
    private static final BlockPos GENERATOR = ROOM_MIN.offset(3, 1, 2);

    private static BlockPos roomMin() {
        java.util.Properties p = new java.util.Properties();
        try (var r = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("selftest-expect.properties"))) {
            p.load(r);
        } catch (java.io.IOException e) {
            Starhaven.LOG.error("[clientshot] copy selftest-expect.properties into the client run directory", e);
            return BlockPos.ZERO;
        }
        String[] a = p.getProperty("roomMin").split(",\\s*");
        return new BlockPos(Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim()));
    }

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, total;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("starhaven.clientshot")) return;
        if (NyxShots.active()) return;            // Stage 6G: the Nyx plan runs on its own (NyxShots)
        if (InfraShots.active()) return;          // Stage 6I: the infrastructure plan runs on its own (InfraShots)
        // Stage 6F: the Obsidian system has its own plan and step queue (ObsidianShots)
        if (java.nio.file.Files.exists(java.nio.file.Path.of("obsidian-shots"))) {
            ObsidianShots.start();
            return;
        }
        if (java.nio.file.Files.exists(java.nio.file.Path.of("elysian-shots"))) return;     // ElysianShots drives this run
        if (OdysseyShots.active()) return; // Stage 6: the Odyssey screenshot run is driven by OdysseyShots
        if (OdysseyLiveShots.active()) return; // Stage 6 merge: a real commissioned Odyssey (OdysseyLiveShots)
        if (java.nio.file.Files.exists(java.nio.file.Path.of("audio6-walk"))) planAudio6();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("audio-walk"))) planAudio();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("creature-shots"))) planCreatures();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("stage4-shots"))) planStage4();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("earth-sky-shots"))) planEarthSky();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("halcyon-shots"))) planHalcyonShots();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("kestrel-shots"))) planKestrelShots();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("vehicle-seat-shots"))) planVehicleSeatShots();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("transit-shots"))) planTransitShots();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("dock-landing"))) planDockLanding();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("stage5-screens"))) planStage5Screens();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("sky-shots"))) planSky();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("cockpit-shots"))) planCockpits();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("selftest-expect-stage3.properties"))) planStage3();
        else if (java.nio.file.Files.exists(java.nio.file.Path.of("selftest-expect-stage2.properties"))) planStage2();
        else plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private int stuck;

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
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
            Starhaven.LOG.error("[clientshot] the camera player died; respawning");
            mc.player.respawn();
            mc.setScreen(null);
        }
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++total > 20 * 60 * 20) {
            Starhaven.LOG.error("[clientshot] giving up after 20 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            // A step that never becomes ready is reported and skipped, so one problem does not cost the other shots.
            if (++stuck % 200 == 0) Starhaven.LOG.warn("[clientshot] waiting {} ticks; screen {}", stuck, mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
            if (stuck > 1500) {
                Starhaven.LOG.error("[clientshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[clientshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[clientshot] {} -> {}", name, msg.getString()));
    }

    private static void gui(boolean visible) {
        Minecraft.getInstance().options.hideGui = !visible;
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
    }

    private static void go(ServerPlayer p, ResourceKeyLevel where, double x, double y, double z, float yaw, float pitch) {
        ServerLevel level = p.server.getLevel(where == ResourceKeyLevel.EARTH ? Level.OVERWORLD : Planets.MOON_KEY);
        p.teleportTo(level, x, y, z, yaw, pitch);
    }

    private enum ResourceKeyLevel { EARTH, MOON }

    private static SkylarkEntity ship(ServerPlayer p) {
        List<SkylarkEntity> ships = p.serverLevel().getEntitiesOfClass(SkylarkEntity.class, new AABB(p.blockPosition()).inflate(64));
        return ships.isEmpty() ? null : ships.getFirst();
    }

    private static void hand(ServerPlayer p, Item item) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
    }

    private static boolean onMoon() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == Planets.MOON_KEY && mc.screen == null;
    }

    /**
     * Stage 5 audio walk ({@code audio-walk} marker): suit on Earth, out into the Moon's vacuum, into the habitat and
     * out again, the PDA's audio settings, a seat in the Skylark, a dimension change to Mars, death and respawn. The
     * sandbox has no audio device, so this checks the managers' decisions through the audio log ({@code [audio]} lines),
     * not what is heard.
     */
    private void planAudio() {
        com.starhaven.client.audio.AudioLog.ON = true;
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        BooleanSupplier playing = () -> inWorld.getAsBoolean() && Minecraft.getInstance().screen == null;
        then(60, inWorld, () -> onServer(p -> {
            Starhaven.LOG.info("[audiowalk] 1 kit out on Earth");
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (Item item : List.of(ModItems.OXYGEN_TANK, ModItems.OXYGEN_TANK, ModItems.PDA)) {
                ItemStack stack = new ItemStack(item);
                if (Oxygen.capacity(stack) > 0) Oxygen.setStored(stack, Oxygen.capacity(stack));
                p.getInventory().add(stack);
            }
            go(p, ResourceKeyLevel.EARTH, BASE.getX() + 9.5, BASE.getY() + 1, BASE.getZ() + 12.5, 145, 18);
        }));
        then(300, playing, () -> onServer(p -> {
            Starhaven.LOG.info("[audiowalk] 2 out into the Moon's vacuum");
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() - 6.5, ROOM_MIN.getY() + 2, ROOM_MIN.getZ() + 19.5, 210, 15);
        }));
        then(500, playing, () -> onServer(p -> {
            // the largest habitat module on the Moon (or Mars) in this world, whatever stage built it
            ServerLevel where = p.server.getLevel(Planets.MOON_KEY);
            var habitats = com.starhaven.habitat.HabitatManager.get(where);
            if (habitats.modules().isEmpty()) {
                where = p.server.getLevel(Planets.MARS_KEY);
                habitats = com.starhaven.habitat.HabitatManager.get(where);
            }
            var room = habitats.modules().stream().max(java.util.Comparator.comparingDouble(m -> m.box().getSize())).orElse(null);
            if (room == null) {                                // harness: this world has no habitat: build a room
                where = p.server.getLevel(Planets.MOON_KEY);
                habitats = com.starhaven.habitat.HabitatManager.get(where);
                int x = p.getBlockX() + 12, z = p.getBlockZ() + 12;
                int y = where.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
                room = com.starhaven.habitat.HabitatBuilder.buildFree(where, ModuleType.ROOM, 0, new BlockPos(x, y, z));
                Starhaven.LOG.info("[audiowalk] 3a built a room at {}", room.box());
            }
            if (room != null) {
                var c = room.box().getCenter();
                p.teleportTo(where, c.x, room.box().minY + 1, c.z, 135, 12);
            }
            // harness: make sure the room has air (the copied world's habitat may have been breathed empty)
            BlockPos eye = BlockPos.containing(p.getEyePosition());
            var module = habitats.interiorAt(eye);
            int added = module == null ? 0 : habitats.addOxygen(habitats.habitat(module), 3000);
            Starhaven.LOG.info("[audiowalk] 3 into the habitat: module {}, +{} O2 (harness), breathable {}",
                module == null ? "none" : module.box(), added, habitats.isBreathable(where, eye));
        }));
        then(1500, playing, () -> onServer(p -> {
            Starhaven.LOG.info("[audiowalk] 4 back out into vacuum (24 blocks from the habitat)");
            p.teleportTo(p.serverLevel(), p.getX() + 24, p.getY() + 3, p.getZ() + 24, 210, 15);
        }));
        then(300, playing, () -> {
            Starhaven.LOG.info("[audiowalk] 5 PDA and audio settings");
            gui(true);
            Minecraft.getInstance().setScreen(new PdaScreen());
        });
        then(30, inWorld, () -> shot("a5_pda_audio_button"));
        then(10, inWorld, () -> {
            var mc = Minecraft.getInstance();
            mc.setScreen(new com.starhaven.client.audio.AudioSettingsScreen(mc.screen));
        });
        then(30, inWorld, () -> shot("a5_audio_settings"));
        then(10, inWorld, () -> Minecraft.getInstance().screen.onClose());
        then(10, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(20, playing, () -> onServer(p -> {
            Starhaven.LOG.info("[audiowalk] 6 to the Skylark on Earth (dimension change)");
            go(p, ResourceKeyLevel.EARTH, PAD.getX() - 5.5, PAD.getY() + 1.5, PAD.getZ() + 5.5, 225, 14);
        }));
        then(100, playing, () -> onServer(p -> {
            SkylarkEntity s = ship(p);
            if (s == null) {                                   // harness: the copied world has no shuttle here
                s = com.starhaven.registry.ModEntities.SKYLARK.create(p.serverLevel());
                s.moveTo(p.getX() + 4, p.getY(), p.getZ() + 4, 0, 0);
                p.serverLevel().addFreshEntity(s);
            }
            Starhaven.LOG.info("[audiowalk] 6b seat in ship {}", s.getId());
            if (s != null) p.startRiding(s, true);
        }));
        then(200, inWorld, () -> onServer(p -> {
            Starhaven.LOG.info("[audiowalk] 6c climb out");
            p.stopRiding();
        }));
        then(100, inWorld, () -> onServer(p -> {
            Starhaven.LOG.info("[audiowalk] 7 to Mars (dimension change)");
            ServerLevel mars = p.server.getLevel(Planets.MARS_KEY);
            mars.getChunk(0, 0);
            int y = mars.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
            p.teleportTo(mars, 0.5, y + 1, 0.5, 0, 10);
        }));
        then(400, playing, () -> onServer(p -> {
            Starhaven.LOG.info("[audiowalk] 8 death");
            p.getAbilities().invulnerable = false;
            p.onUpdateAbilities();
            p.kill();
        }));
        then(300, playing, () -> Starhaven.LOG.info("[audiowalk] 9 respawned, waiting"));
        then(200, inWorld, () -> {
            Starhaven.LOG.info("[audiowalk] done");
            Minecraft.getInstance().stop();
        });
    }

    /**
     * Stage 6 audio walk ({@code audio6-walk} marker). The Odyssey, the new worlds and the deep-space sites are other
     * workstreams', so this sets the audio hooks the way they will (harness): a stand-in Odyssey cell whose rooms are
     * three slabs (engineering, a corridor, crew quarters), a "derelict" site on the Moon, and a client-side journey from
     * Earth to Viridia (another star) driven through the synced transit fields. Checks the managers' decisions through
     * the audio log; nothing is heard (no audio device in the sandbox).
     */
    private void planAudio6() {
        com.starhaven.client.audio.AudioLog.ON = true;
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        BooleanSupplier playing = () -> inWorld.getAsBoolean() && Minecraft.getInstance().screen == null;
        final int cell = 900, ox = cell * 128;
        Runnable levels = () -> Starhaven.LOG.info("[audio6] room {} levels: {}", com.starhaven.client.audio.OdysseyAcoustics.currentRoom(),
            com.starhaven.client.audio.OdysseyAcoustics.levels());
        then(60, inWorld, () -> onServer(p -> {
            Starhaven.LOG.info("[audio6] 1 on Earth");
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            go(p, ResourceKeyLevel.EARTH, BASE.getX() + 9.5, BASE.getY() + 1, BASE.getZ() + 12.5, 145, 18);
        }));
        then(200, playing, () -> {
            com.starhaven.client.audio.AudioHooks.ODYSSEY_ROOM = pos -> {
                if (Math.floorDiv(pos.getX(), 128) != cell) return null;
                BlockPos l = com.starhaven.client.audio.AudioHooks.local(pos);
                if (l.getY() < 0 || l.getY() > 8 || l.getZ() < 0 || l.getZ() > 30 || l.getX() > 44) return null;
                return l.getX() < 16 ? "engineering_reactor" : l.getX() < 24 ? "corridor_lower" : "crew_quarters_2";
            };
            onServer(p -> {
                Starhaven.LOG.info("[audio6] 2 aboard the stand-in Odyssey: engineering");
                p.teleportTo(p.server.getLevel(Planets.INTERIORS_KEY), ox + 6.5, 66, 15.5, 90, 0);
            });
        });
        then(200, playing, levels);
        then(5, playing, () -> onServer(p -> {
            Starhaven.LOG.info("[audio6] 3 corridor");
            p.teleportTo(ox + 20.5, 66, 15.5);
        }));
        then(200, playing, levels);
        then(5, playing, () -> onServer(p -> {
            Starhaven.LOG.info("[audio6] 4 crew quarters, far end");
            p.teleportTo(ox + 40.5, 66, 15.5);
        }));
        then(200, playing, levels);
        then(5, playing, () -> onServer(p -> {
            Starhaven.LOG.info("[audio6] 5 back to the corridor (loops must not restart)");
            p.teleportTo(ox + 20.5, 66, 15.5);
        }));
        then(200, playing, levels);
        then(5, playing, () -> {
            var mc = Minecraft.getInstance();
            Starhaven.LOG.info("[audio6] 6 a journey to Viridia begins (client transit fields, harness)");
            com.starhaven.client.ClientState.transitPlanet = "viridia";
            com.starhaven.client.ClientState.transitTicks = 700;
            com.starhaven.client.ClientState.transitStart = mc.level.getGameTime();
        });
        then(200, playing, () -> Starhaven.LOG.info("[audio6] 6b interstellar() = {}", com.starhaven.client.audio.AudioHooks.interstellar()));
        then(560, playing, () -> Starhaven.LOG.info("[audio6] 6c journey over"));
        then(100, playing, () -> {
            com.starhaven.client.audio.AudioHooks.DEEP_SPACE_SITE = (dim, pos) -> "starhaven:moon".equals(dim) ? "derelict" : null;
            onServer(p -> {
                Starhaven.LOG.info("[audio6] 7 a derelict (the Moon stands in)");
                go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() - 6.5, ROOM_MIN.getY() + 2, ROOM_MIN.getZ() + 19.5, 210, 15);
            });
        });
        then(400, playing, () -> {
            Starhaven.LOG.info("[audio6] done");
            Minecraft.getInstance().stop();
        });
    }

    private void plan() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;

        // Kit the player out like the self-test pilot.
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            // A camera, not a test subject: hover in place (survival HUD kept) and never die mid-shoot.
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (Item item : List.of(ModItems.SCANNER, ModItems.PDA, ModItems.HABITAT_BUILDER, ModItems.OXYGEN_TANK,
                ModItems.HIGH_CAPACITY_OXYGEN_TANK, ModItems.FUEL_CANISTER, ModItems.SOLAR_PANEL, ModItems.BATTERY,
                ModItems.OXYGEN_GENERATOR, ModItems.FUEL_REFINERY, ModItems.POWER_CABLE, ModItems.CIRCUIT_BOARD,
                ModItems.STRUCTURAL_PANEL, ModItems.SKYLARK_KIT, ModItems.TITANIUM_INGOT, ModItems.RAW_ILMENITE,
                ModItems.LUNAR_ICE_CRYSTAL, ModItems.LUNAR_REGOLITH, ModItems.EMERGENCY_BEACON, ModItems.FABRICATOR)) {
                ItemStack stack = new ItemStack(item, item == ModItems.STRUCTURAL_PANEL ? 32 : 1);
                if (Oxygen.capacity(stack) > 0) Oxygen.setStored(stack, Oxygen.capacity(stack));
                p.getInventory().add(stack);
            }
            for (Item item : List.of(Items.IRON_INGOT, Items.COPPER_INGOT, Items.GLASS, Items.REDSTONE)) p.getInventory().add(new ItemStack(item, 32));
            p.getInventory().add(new ItemStack(Items.WHITE_WOOL, 8));
            go(p, ResourceKeyLevel.EARTH, BASE.getX() + 9.5, BASE.getY() + 1, BASE.getZ() + 12.5, 145, 18);
        }));
        then(200, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("01_earth_base"));
        then(5, inWorld, () -> onServer(p -> go(p, ResourceKeyLevel.EARTH, PAD.getX() - 5.5, PAD.getY() + 1.5, PAD.getZ() + 5.5, 225, 14)));
        then(80, inWorld, () -> shot("02_skylark"));
        then(5, inWorld, () -> onServer(p -> {
            p.serverLevel().setDayTime(13800);
            go(p, ResourceKeyLevel.EARTH, PAD.getX() - 6.5, PAD.getY() + 1.5, PAD.getZ() + 4.5, 235, 10);
        }));
        then(80, inWorld, () -> shot("03_skylark_dusk_lights"));
        then(5, inWorld, () -> onServer(p -> {
            p.serverLevel().setDayTime(3000);
            hand(p, ModItems.SCANNER);
            go(p, ResourceKeyLevel.EARTH, BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5, 180, 25);
        }));
        then(60, inWorld, () -> gui(true));
        then(10, inWorld, () -> shot("04_hud_earth"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(new FabricatorScreen(FABRICATOR)));
        then(30, inWorld, () -> shot("05_fabricator"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(new PdaScreen()));
        then(30, inWorld, () -> shot("06_pda"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            if (p.serverLevel().getBlockEntity(REFINERY) instanceof FuelRefineryBlockEntity r) {
                r.setItem(FuelRefineryBlockEntity.INPUT, new ItemStack(Items.COAL, 9));
                p.openMenu((MenuProvider) r);
            }
        }));
        then(60, inWorld, () -> shot("07_fuel_refinery"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
        // Board, fuel and fly to the Moon for real.
        then(10, inWorld, () -> onServer(p -> {
            go(p, ResourceKeyLevel.EARTH, PAD.getX() + 3.5, PAD.getY(), PAD.getZ() + 0.5, 90, 0);
            SkylarkEntity s = ship(p);
            if (s == null) { Starhaven.LOG.error("[clientshot] no shuttle on the pad"); return; }
            s.setFuel(700);
            s.interact(p, InteractionHand.MAIN_HAND);
        }));
        then(60, inWorld, () -> shot("08_cockpit"));
        then(5, inWorld, () -> onServer(p -> {
            SkylarkEntity s = ship(p);
            if (s != null) ModNetwork.launch(p, s.getId(), Planets.MOON.id());
        }));
        then(5, inWorld, () -> camera(CameraType.THIRD_PERSON_BACK));
        then(40, inWorld, () -> gui(false));
        then(5, inWorld, () -> shot("09_launch"));
        then(1, inWorld, () -> gui(true));
        then(25, () -> inWorld.getAsBoolean() && com.starhaven.client.ClientState.transitPlanet != null
            && Minecraft.getInstance().level.getGameTime() - com.starhaven.client.ClientState.transitStart > 30
            && Minecraft.getInstance().level.getGameTime() - com.starhaven.client.ClientState.transitStart < 120,
            () -> shot("10_transit_overlay"));
        then(1, inWorld, () -> gui(false));
        then(10, () -> Minecraft.getInstance().level != null && Minecraft.getInstance().level.dimension() == Planets.MOON_KEY
            && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.ARRIVING
            && s.stateTicks() > 70, () -> shot("11_moon_descent"));
        then(20, () -> onMoon() && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.LANDED, () -> shot("12_moon_landed"));
        then(5, inWorld, () -> camera(CameraType.FIRST_PERSON));
        then(5, inWorld, () -> onServer(p -> p.stopRiding()));
        // The sky in four directions (one shows Earth), and the terrain.
        float[] yaws = {0, 90, 180, 270};
        for (float yaw : yaws) {
            then(5, inWorld, () -> onServer(p -> go(p, ResourceKeyLevel.MOON, p.getX(), p.getY(), p.getZ(), yaw, -32)));
            then(40, inWorld, () -> shot("13_moon_sky_yaw" + (int) yaw));
        }
        then(5, inWorld, () -> onServer(p -> go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() - 30.5, ROOM_MIN.getY() + 14, ROOM_MIN.getZ() - 30.5, -45, 12)));
        then(120, inWorld, () -> shot("14_moon_terrain"));
        then(5, inWorld, () -> onServer(p -> go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() - 6.5, ROOM_MIN.getY() + 4, ROOM_MIN.getZ() + 19.5, 210, 15)));
        then(100, inWorld, () -> shot("15_moon_base"));
        then(5, inWorld, () -> onServer(p -> {
            p.server.overworld().setDayTime(13800);
        }));
        then(60, inWorld, () -> shot("16_moon_base_dusk"));
        then(5, inWorld, () -> onServer(p -> {
            p.server.overworld().setDayTime(3000);
            hand(p, ModItems.PDA);
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() + 6.5, ROOM_MIN.getY() + 1, ROOM_MIN.getZ() + 6.5, 135, 12);
        }));
        then(75, inWorld, () -> gui(true));
        then(5, inWorld, () -> shot("17_habitat_interior_hud"));
        then(5, inWorld, () -> onServer(p -> {
            if (p.serverLevel().getBlockEntity(GENERATOR) instanceof MenuProvider gen) p.openMenu(gen);
        }));
        then(40, inWorld, () -> shot("18_oxygen_generator"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
        // Builder preview: a corridor snapped to the room's free east port, seen from outside.
        then(5, inWorld, () -> onServer(p -> {
            ItemStack builder = new ItemStack(ModItems.HABITAT_BUILDER);
            builder.set(ModDataComponents.SELECTED_MODULE, ModuleType.CORRIDOR.id());
            p.setItemInHand(InteractionHand.MAIN_HAND, builder);
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() + 12.5, ROOM_MIN.getY() + 1, ROOM_MIN.getZ() + 4.5, 90, 2);
        }));
        then(120, inWorld, () -> shot("19_builder_preview_port"));
        then(5, inWorld, () -> onServer(p -> {
            ItemStack builder = new ItemStack(ModItems.HABITAT_BUILDER);
            builder.set(ModDataComponents.SELECTED_MODULE, ModuleType.OBSERVATION.id());
            p.setItemInHand(InteractionHand.MAIN_HAND, builder);
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() + 4.5, ROOM_MIN.getY() + 1, ROOM_MIN.getZ() - 1.5, 180, 38);
        }));
        then(80, inWorld, () -> shot("20_builder_preview_ground"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(new ModulePickerScreen()));
        then(30, inWorld, () -> shot("21_module_picker"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            hand(p, ModItems.SCANNER);
            go(p, ResourceKeyLevel.MOON, ROOM_MIN.getX() - 4.5, ROOM_MIN.getY() + 1, ROOM_MIN.getZ() + 14.5, 200, 20);
        }));
        then(80, inWorld, () -> shot("22_hud_vacuum"));
        then(5, inWorld, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new InventoryScreen(mc.player));
        });
        then(30, inWorld, () -> shot("23_inventory"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    // ================================================================== Stage 2

    private static ServerLevel orbitLevel(ServerPlayer p) {
        return p.server.getLevel(Planets.EARTH_ORBIT_KEY);
    }

    private static void at(ServerPlayer p, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim, double x, double y, double z, float yaw, float pitch) {
        p.teleportTo(p.server.getLevel(dim), x, y, z, yaw, pitch);
    }

    private void planStage2() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        var ORBIT = Planets.EARTH_ORBIT_KEY;
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (Item item : List.of(ModItems.HABITAT_BUILDER, ModItems.SCANNER, ModItems.PDA, ModItems.STRUCTURAL_PANEL, ModItems.TITANIUM_INGOT,
                ModItems.PHOTONIC_CRYSTAL, ModItems.UPGRADE_HEAT_SHIELD, ModItems.UPGRADE_CARGO_POD, ModItems.REPAIR_KIT, ModItems.FUEL_CANISTER)) {
                p.getInventory().add(new ItemStack(item, item == ModItems.STRUCTURAL_PANEL || item == ModItems.TITANIUM_INGOT ? 32 : 2));
            }
            ItemStack tank = new ItemStack(ModItems.OXYGEN_TANK);
            Oxygen.setStored(tank, Oxygen.capacity(tank));
            p.getInventory().add(tank);
            at(p, ORBIT, -16.5, 109, -16.5, -45, 22);
        }));
        then(240, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("s2_01_station"));
        then(5, inWorld, () -> onServer(p -> at(p, ORBIT, -34.5, 116, -30.5, -50, 24)));
        then(120, inWorld, () -> shot("s2_02_station_wide"));
        then(5, inWorld, () -> onServer(p -> at(p, ORBIT, 30.5, 107, 16.5, 125, 14)));
        then(100, inWorld, () -> shot("s2_03_wayfarer_docked"));
        then(5, inWorld, () -> onServer(p -> at(p, ORBIT, 24.5, 105, -17.5, 38, 12)));
        then(80, inWorld, () -> shot("s2_04_kestrel_docked"));
        then(5, inWorld, () -> onServer(p -> at(p, ORBIT, 0.5, 118, -26.5, 0, 62)));
        then(80, inWorld, () -> shot("s2_05_earth_below"));
        then(5, inWorld, () -> onServer(p -> {
            // From one end of the room looking along it (the room may be rotated: aim at the far end).
            BlockPos c = roomLocal(4, 1, 1), far = roomLocal(4, 1, 8);
            float yaw = (float) Math.toDegrees(Math.atan2(-(far.getX() - c.getX()), far.getZ() - c.getZ()));
            at(p, ORBIT, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, yaw, 12);
        }));
        then(80, inWorld, () -> gui(true));
        then(5, inWorld, () -> shot("s2_06_station_room"));
        // Screens
        then(5, inWorld, () -> onServer(p -> {
            at(p, ORBIT, 3.5, 101, -4.5, 90, 0);
            SkylarkEntity s = ship(p);
            if (s != null) s.interact(p, InteractionHand.MAIN_HAND);
        }));
        then(40, inWorld, () -> shot("s2_07_cockpit"));
        then(5, inWorld, () -> onServer(com.starhaven.space.Panels::openShuttleNav));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.NavigationScreen, () -> shot("s2_08_navigation"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            p.stopRiding();
            at(p, ORBIT, 0.5, 101, -5.5, 180, 0);
            com.starhaven.space.Panels.openDock(p, new BlockPos(0, 101, -7));
        }));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.DockScreen, () -> shot("s2_09_docking_port"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            at(p, ORBIT, 11.5, 103, 5.5, 0, 0);
            com.starhaven.space.Panels.openShipyard(p, new BlockPos(11, 102, 7));
        }));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.ShipyardScreen, () -> shot("s2_10_shipyard"));
        then(5, inWorld, () -> onServer(p -> {
            at(p, ORBIT, 11.5, 103, -5.5, 180, 0);
            com.starhaven.space.Panels.openShipyard(p, new BlockPos(11, 102, -7));
        }));
        then(30, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.ShipyardScreen, () -> {
            Minecraft mc = Minecraft.getInstance();
            for (var child : List.copyOf(mc.screen.children())) {
                if (child instanceof net.minecraft.client.gui.components.Button b
                    && b.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable("shipyard.starhaven.tab_ship").getString())) {
                    b.onPress();
                    break;
                }
            }
        });
        then(30, inWorld, () -> shot("s2_11_shipyard_docked_ship"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(p -> {
            BlockPos lab = roomLocal(3, 1, 1);
            at(p, ORBIT, lab.getX() + 0.5, lab.getY(), lab.getZ() + 2.5, 180, 20);
            if (p.serverLevel().getBlockEntity(lab) instanceof MenuProvider m) {
                if (m instanceof com.starhaven.machine.ResearchStationBlockEntity r) r.setItem(0, new ItemStack(ModItems.ANORTHOSITE, 2));
                p.openMenu(m);
            }
        }));
        then(40, inWorld, () -> shot("s2_12_research_station"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
        // The Wayfarer
        then(5, inWorld, () -> onServer(p -> {
            var data = com.starhaven.space.SpaceData.get(p.server);
            var v = data.vessels().iterator().next();
            com.starhaven.space.Vessels.board(p, v);
        }));
        then(120, inWorld, () -> onServer(p -> {
            BlockPos o = com.starhaven.space.SpaceData.get(p.server).vessels().iterator().next().cellOrigin();
            at(p, Planets.INTERIORS_KEY, o.getX() + 5.5, o.getY() + 1, o.getZ() + 9.5, 180, 4);
        }));
        then(60, inWorld, () -> shot("s2_13_wayfarer_bridge_view"));
        then(5, inWorld, () -> onServer(p -> {
            BlockPos o = com.starhaven.space.SpaceData.get(p.server).vessels().iterator().next().cellOrigin();
            at(p, Planets.INTERIORS_KEY, o.getX() + 5.5, o.getY() + 1, o.getZ() + 6.5, 0, 6);
        }));
        then(60, inWorld, () -> shot("s2_14_wayfarer_aft_view"));
        then(5, inWorld, () -> onServer(com.starhaven.space.Panels::openEngineering));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.EngineeringScreen, () -> shot("s2_15_engineering"));
        then(5, inWorld, () -> onServer(com.starhaven.space.Panels::openHelm));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.NavigationScreen, () -> shot("s2_16_helm_navigation"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(5, inWorld, () -> onServer(com.starhaven.space.Vessels::exit));
        // Spacewalk HUD and the builder
        then(120, inWorld, () -> onServer(p -> {
            ItemStack builder = new ItemStack(ModItems.HABITAT_BUILDER);
            builder.set(ModDataComponents.SELECTED_MODULE, ModuleType.GREENHOUSE.id());
            p.setItemInHand(InteractionHand.MAIN_HAND, builder);
            at(p, ORBIT, -2.5, 101.5, -9.5, 200, 30);
        }));
        then(80, inWorld, () -> shot("s2_17_spacewalk_builder"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(new ModulePickerScreen()));
        then(30, inWorld, () -> shot("s2_18_module_picker"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        // A lunar site
        then(5, inWorld, () -> onServer(p -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); // no builder preview over the site views
            at(p, ResourceKeyLevelMoon.MOON, 140.5, 72, 194.5, 150, 25);
        }));
        then(160, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("s2_19_crashed_probe"));
        then(5, inWorld, () -> onServer(p -> at(p, ResourceKeyLevelMoon.MOON, 274.5, 63, -96.5, 135, 18)));
        then(160, inWorld, () -> shot("s2_20_abandoned_outpost"));
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ cockpit views (Stage 3A)

    /** Turns the camera player's head relative to the vehicle it sits in (client side, as the mouse would): a positive
     *  yaw offset turns to the right (starboard), a negative one to the left. */
    private static void look(float yawOffset, float pitch) {
        var pl = Minecraft.getInstance().player;
        if (pl == null) return;
        float base = pl.getVehicle() != null ? pl.getVehicle().getYRot() : pl.getYRot();
        pl.setYRot(base + yawOffset);
        pl.setYHeadRot(base + yawOffset);
        pl.setXRot(pitch);
        pl.yRotO = pl.getYRot();
        pl.xRotO = pl.getXRot();
    }

    private static SkylarkEntity nearestShip(ServerPlayer p, com.starhaven.space.ShipClass cls) {
        return p.serverLevel().getEntitiesOfClass(SkylarkEntity.class, p.getBoundingBox().inflate(80),
            s -> s.shipClass() == cls).stream().min(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(p))).orElse(null);
    }

    /** Seat views of every crewed spacecraft: first person in all directions, third person, flight phases, exit. */
    private void planCockpits() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        var ORBIT = Planets.EARTH_ORBIT_KEY;
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            at(p, ORBIT, 3.5, 102, -4.5, 90, 0);
        }));
        for (var cls : new com.starhaven.space.ShipClass[]{com.starhaven.space.ShipClass.SKYLARK, com.starhaven.space.ShipClass.KESTREL}) {
            String n = cls.id();
            then(80, inWorld, () -> onServer(p -> {
                p.stopRiding();
                SkylarkEntity s = nearestShip(p, cls);
                if (s == null) { at(p, ORBIT, 14.5, 103, -8.5, 0, 0); s = nearestShip(p, cls); }
                if (s != null) p.startRiding(s, true);
                Starhaven.LOG.info("[clientshot] seated in {}: {}", n, s);
            }));
            then(40, inWorld, () -> { camera(net.minecraft.client.CameraType.FIRST_PERSON); gui(true); look(0, 4); });
            then(20, inWorld, () -> shot("cp_" + n + "_1_forward"));
            then(5, inWorld, () -> look(0, 4));
            then(5, inWorld, () -> { gui(false); });
            then(5, inWorld, () -> shot("cp_" + n + "_2_forward_nohud"));
            then(5, inWorld, () -> { gui(true); look(-75, 6); });
            then(10, inWorld, () -> shot("cp_" + n + "_3_left"));
            then(5, inWorld, () -> look(75, 6));
            then(10, inWorld, () -> shot("cp_" + n + "_4_right"));
            then(5, inWorld, () -> look(0, 45));
            then(10, inWorld, () -> shot("cp_" + n + "_5_down_dashboard"));
            then(5, inWorld, () -> look(0, -40));
            then(10, inWorld, () -> shot("cp_" + n + "_6_up"));
            then(5, inWorld, () -> look(170, 10));
            then(10, inWorld, () -> shot("cp_" + n + "_7_behind"));
            then(5, inWorld, () -> { look(0, 12); camera(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
            then(20, inWorld, () -> shot("cp_" + n + "_8_third_back"));
            then(5, inWorld, () -> camera(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            then(20, inWorld, () -> shot("cp_" + n + "_9_third_front"));
            then(5, inWorld, () -> camera(net.minecraft.client.CameraType.FIRST_PERSON));
        }
        // Flight phases in the Skylark: launch to Earth, transit, descent; then back to the station's Main Dock.
        then(5, inWorld, () -> onServer(p -> {
            p.stopRiding();
            SkylarkEntity s = nearestShip(p, com.starhaven.space.ShipClass.SKYLARK);
            if (s == null) return;
            p.startRiding(s, true);
            s.setFuel(1000);
            s.launch(com.starhaven.space.Destination.surface(Planets.EARTH));
        }));
        then(5, inWorld, () -> look(0, 4));
        then(45, inWorld, () -> shot("cp_flight_1_liftoff"));
        then(5, inWorld, () -> look(0, 4));
        then(45, inWorld, () -> shot("cp_flight_2_climb"));
        then(5, inWorld, () -> look(0, 4));
        then(70, inWorld, () -> shot("cp_flight_3_transit"));
        then(5, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.ARRIVING, () -> look(0, 10));
        then(60, inWorld, () -> shot("cp_flight_4_descent"));
        then(5, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.LANDED, () -> look(0, 4));
        then(20, inWorld, () -> shot("cp_flight_5_landed_earth"));
        then(5, inWorld, () -> onServer(p -> {
            if (p.getVehicle() instanceof SkylarkEntity s) {
                var dock = com.starhaven.space.SpaceData.get(p.server).dock(1);
                if (dock != null) s.launch(com.starhaven.space.Destination.dock(dock, Planets.EARTH_ORBIT));
            }
        }));
        then(5, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.ARRIVING && Minecraft.getInstance().player.level().dimension() == Planets.EARTH_ORBIT_KEY,
            () -> look(0, 15));
        then(90, inWorld, () -> shot("cp_flight_6_docking_approach"));
        then(5, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.LANDED, () -> look(0, 4));
        then(20, inWorld, () -> shot("cp_flight_7_docked"));
        // Exit: where does the pilot stand, and is it clear?
        then(5, inWorld, () -> onServer(p -> {
            p.stopRiding();
            boolean clear = p.level().noCollision(p, p.getBoundingBox());
            Starhaven.LOG.info("[clientshot] dismounted at {} clear={}", p.position(), clear);
        }));
        then(20, inWorld, () -> look(-90, 10));
        then(20, inWorld, () -> shot("cp_exit_beside_ship"));
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ Stage 3: Mars

    private static java.util.Properties stage3() {
        java.util.Properties p = new java.util.Properties();
        try (var r = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("selftest-expect-stage3.properties"))) {
            p.load(r);
        } catch (java.io.IOException e) {
            Starhaven.LOG.error("[clientshot] selftest-expect-stage3.properties missing", e);
        }
        return p;
    }

    private static BlockPos pos(String s) {
        String[] a = s.split(",\\s*");
        return new BlockPos(Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim()));
    }

    private static ServerLevel marsLevel(ServerPlayer p) {
        return p.server.getLevel(Planets.MARS_KEY);
    }

    /** Teleports to (x, z) on Mars, `up` blocks above the ground. */
    private static void overMars(ServerPlayer p, int x, int z, int up, float yaw, float pitch) {
        ServerLevel m = marsLevel(p);
        m.getChunk(x >> 4, z >> 4);
        int y = m.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
        p.teleportTo(m, x + 0.5, y + up, z + 0.5, yaw, pitch);
    }

    /** The nearest column of each Mars region around (x, z) (searched on the biome source, no chunks needed). */
    private static java.util.Map<String, int[]> regionsAround(ServerLevel m, int x, int z) {
        java.util.Map<String, int[]> found = new java.util.TreeMap<>();
        var rs = m.getChunkSource().randomState();
        var source = m.getChunkSource().getGenerator().getBiomeSource();
        for (int r = 0; r <= 40; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                int bx = x + dx * 48, bz = z + dz * 48;
                String id = source.getNoiseBiome(bx >> 2, 16, bz >> 2, rs.sampler()).unwrapKey().map(k -> k.location().getPath()).orElse("?");
                if (found.containsKey(id)) continue;
                // the middle of the region, not its edge: all four neighbours 64 blocks away agree
                boolean inside = true;
                for (int[] o : new int[][]{{64, 0}, {-64, 0}, {0, 64}, {0, -64}}) {
                    String n = source.getNoiseBiome((bx + o[0]) >> 2, 16, (bz + o[1]) >> 2, rs.sampler()).unwrapKey().map(k -> k.location().getPath()).orElse("?");
                    if (!n.equals(id)) inside = false;
                }
                if (inside) found.put(id, new int[]{bx, bz});
            }
        }
        return found;
    }

    private void planStage3() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        java.util.Properties e = stage3();
        BlockPos room = pos(e.getProperty("roomMin"));
        BlockPos beacon = pos(e.getProperty("beacon"));
        BlockPos extractor = pos(e.getProperty("extractor"));
        BlockPos exoPos = pos(e.getProperty("exosuitPos"));
        BlockPos garage = pos(e.getProperty("garage", "10, 47, -23"));
        int marsStation = Integer.parseInt(e.getProperty("marsStation"));
        java.util.Map<String, int[]> regions = new java.util.TreeMap<>();
        var MARS = Planets.MARS_KEY;

        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (Item item : List.of(ModItems.RESOURCE_DETECTOR, ModItems.PDA, ModItems.SURVEY_BEACON, ModItems.SAMPLE_CANISTER,
                ModItems.EMERGENCY_SHELTER_PACK, ModItems.PATHFINDER_ROVER_KIT, ModItems.WATER_CANISTER, ModItems.FUEL_CANISTER)) {
                p.getInventory().add(new ItemStack(item));
            }
            ItemStack tank = new ItemStack(ModItems.OXYGEN_TANK);
            Oxygen.setStored(tank, Oxygen.capacity(tank));
            p.getInventory().add(tank);
            ServerLevel m = marsLevel(p);
            p.server.overworld().setDayTime(1500);
            com.starhaven.mars.MarsWeather.get(m).enter(m, com.starhaven.mars.MarsWeather.Phase.CALM);
            regions.putAll(regionsAround(m, room.getX(), room.getZ()));
            Starhaven.LOG.info("[clientshot] Mars regions near the base: {}", regions.keySet());
            // generate the region views in the background while the base shots run
            for (int[] at : regions.values()) {
                var c = new net.minecraft.world.level.ChunkPos(new BlockPos(at[0], 0, at[1]));
                m.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.FORCED, c, 3, c);   // no timeout
            }
            overMars(p, room.getX() - 14, room.getZ() + 18, 6, 215, 14);
        }));
        then(240, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("m_01_base_morning"));
        then(5, inWorld, () -> onServer(p -> overMars(p, room.getX() - 30, room.getZ() + 40, 30, 200, 18)));
        then(160, inWorld, () -> shot("m_02_base_from_above"));
        // the sky through the day
        then(5, inWorld, () -> onServer(p -> { p.server.overworld().setDayTime(6000); overMars(p, room.getX(), room.getZ() + 30, 3, 180, -35); }));
        then(80, inWorld, () -> shot("m_03_sky_noon"));
        then(5, inWorld, () -> onServer(p -> { p.server.overworld().setDayTime(12150); overMars(p, room.getX(), room.getZ() + 30, 3, 90, -6); }));
        then(60, inWorld, () -> shot("m_04_blue_sunset"));
        then(5, inWorld, () -> onServer(p -> { p.server.overworld().setDayTime(17500); overMars(p, room.getX(), room.getZ() + 30, 3, 0, -45); }));
        then(60, inWorld, () -> shot("m_05_night_sky"));
        then(5, inWorld, () -> onServer(p -> { p.server.overworld().setDayTime(14500); overMars(p, room.getX() - 14, room.getZ() + 18, 6, 215, 14); }));
        then(60, inWorld, () -> shot("m_06_base_night_lights"));
        then(5, inWorld, () -> onServer(p -> p.server.overworld().setDayTime(3500)));
        // the regions
        String[] names = {"mars_plains", "mars_canyons", "mars_highlands", "mars_polar", "mars_volcanic", "mars_dust_basin"};
        for (int i = 0; i < names.length; i++) {
            String n = names[i];
            int k = i;
            then(5, inWorld, () -> {
                int[] at = regions.get(n);
                if (at != null) target = new int[]{at[0], at[1]};
                onServer(p -> {
                    if (at == null) { Starhaven.LOG.warn("[clientshot] no {} within reach", n); return; }
                    overMars(p, at[0], at[1], 24, 135 + k * 40, 22);
                });
            });
            then(60, () -> arrived() && chunksAround(), () -> shot("m_1" + k + "_region_" + n.substring(5)));
        }
        // a dust storm at the base
        then(5, inWorld, () -> onServer(p -> {
            ServerLevel m = marsLevel(p);
            com.starhaven.mars.MarsWeather.get(m).enter(m, com.starhaven.mars.MarsWeather.Phase.WARNING);
            overMars(p, room.getX() - 14, room.getZ() + 18, 4, 215, 10);
        }));
        then(60, ClientShots::chunksAround, () -> gui(true));
        then(10, inWorld, () -> {
            Starhaven.LOG.info("[clientshot] client weather: phase {} intensity {}", com.starhaven.mars.ClientWeatherView.phase(), com.starhaven.mars.ClientWeatherView.intensity());
            shot("m_20_storm_warning_hud");
        });
        then(5, inWorld, () -> onServer(p -> com.starhaven.mars.MarsWeather.get(marsLevel(p)).enter(marsLevel(p), com.starhaven.mars.MarsWeather.Phase.STORM)));
        then(5, () -> com.starhaven.mars.ClientWeatherView.intensity() > 0.95f, () -> gui(false));
        then(20, inWorld, () -> shot("m_21_dust_storm"));
        then(5, inWorld, () -> gui(true));
        then(10, inWorld, () -> shot("m_22_dust_storm_hud"));
        then(5, inWorld, () -> onServer(p -> {
            ServerLevel m = marsLevel(p);
            com.starhaven.mars.MarsWeather.get(m).enter(m, com.starhaven.mars.MarsWeather.Phase.CALM);
            var site = com.starhaven.mars.MarsSites.nearest(m.getSeed(), room.getX(), room.getZ(), 3, com.starhaven.mars.MarsSites.Kind.CARGO);
            if (site != null) overMars(p, site.x() - 10, site.z() + 10, 7, 225, 25);
        }));
        then(200, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("m_23_site_cargo"));
        then(5, inWorld, () -> onServer(p -> {
            var site = com.starhaven.mars.MarsSites.nearest(marsLevel(p).getSeed(), room.getX(), room.getZ(), 3, com.starhaven.mars.MarsSites.Kind.SURVEY);
            if (site != null) overMars(p, site.x() - 10, site.z() + 10, 7, 225, 25);
        }));
        then(200, inWorld, () -> shot("m_24_site_survey"));
        // inside the habitat, HUD
        then(5, inWorld, () -> onServer(p -> {
            var m = marsLevel(p);
            var mod = com.starhaven.habitat.HabitatManager.get(m).moduleAt(room);
            BlockPos c = mod == null ? room.offset(4, 1, 1) : com.starhaven.habitat.ModuleLayout.toWorld(mod.type, mod.rotation, mod.min, 4, 1, 1);
            BlockPos far = mod == null ? room.offset(4, 1, 8) : com.starhaven.habitat.ModuleLayout.toWorld(mod.type, mod.rotation, mod.min, 4, 1, 8);
            float yaw = (float) Math.toDegrees(Math.atan2(-(far.getX() - c.getX()), far.getZ() - c.getZ()));
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            p.teleportTo(m, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, yaw, 10);
        }));
        then(80, inWorld, () -> gui(true));
        then(10, inWorld, () -> shot("m_25_habitat_interior"));
        // machines
        then(5, inWorld, () -> onServer(p -> {
            var m = marsLevel(p);
            p.teleportTo(m, extractor.getX() + 0.5, extractor.getY() + 1, extractor.getZ() + 3.5, 180, 30);
            if (m.getBlockEntity(extractor) instanceof MenuProvider mp) p.openMenu(mp);
        }));
        then(40, inWorld, () -> shot("m_26_water_extractor"));
        then(5, inWorld, () -> onServer(p -> {
            p.closeContainer();
            var m = marsLevel(p);
            if (m.getBlockEntity(extractor.west()) instanceof MenuProvider mp) p.openMenu(mp);
        }));
        then(40, inWorld, () -> shot("m_27_atmospheric_processor"));
        then(5, inWorld, () -> onServer(p -> {
            p.closeContainer();
            hand(p, ModItems.PDA);
            p.teleportTo(marsLevel(p), extractor.getX() - 4.5, extractor.getY() + 3, extractor.getZ() - 5.5, -40, 28);
        }));
        then(40, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("m_28_machines_outside"));
        then(5, inWorld, () -> gui(true));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(PdaScreen.map()));
        then(60, inWorld, () -> shot("m_29_pda_map"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        // detector and compass
        then(5, inWorld, () -> onServer(p -> {
            p.teleportTo(marsLevel(p), beacon.getX() + 0.5, beacon.getY(), beacon.getZ() + 6.5, 180, 15);
            hand(p, ModItems.RESOURCE_DETECTOR);
            com.starhaven.explore.Detector.pulse(p, ModBlocks.HEMATITE_ORE, 24);
        }));
        then(30, inWorld, () -> shot("m_30_detector_compass_beacon"));
        // the rover: a fresh one at the base, every seat direction
        then(5, inWorld, () -> onServer(p -> {
            var m = marsLevel(p);
            BlockPos g = garage;   // the levelled garage spot (9×9, clear 5 high)
            var rover = com.starhaven.registry.ModEntities.ROVER.create(m);
            rover.moveTo(g.getX() + 0.5, g.getY(), g.getZ() + 0.5, 200, 0);
            m.addFreshEntity(rover);
            rover.setEnergy(rover.capacity() * 3 / 4);
            p.teleportTo(m, g.getX() - 2.5, g.getY() + 3, g.getZ() + 4.5, -150, 25);
        }));
        then(60, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("m_31_rover"));
        then(5, inWorld, () -> onServer(p -> {
            var rv = p.serverLevel().getEntitiesOfClass(com.starhaven.vehicle.RoverEntity.class, p.getBoundingBox().inflate(20));
            if (!rv.isEmpty()) p.startRiding(rv.getFirst(), true);
        }));
        vehicleViews("rover", inWorld);
        then(5, inWorld, () -> onServer(p -> { if (p.getVehicle() instanceof com.starhaven.vehicle.VehicleEntity v) v.openCustomInventoryScreen(p); }));
        then(40, inWorld, () -> shot("m_41_rover_screen"));
        then(5, inWorld, () -> onServer(p -> { p.closeContainer(); p.stopRiding(); }));
        // the exosuit the self-test built
        then(5, inWorld, () -> onServer(p -> {
            var m = marsLevel(p);
            p.teleportTo(m, garage.getX() + 3.5, garage.getY() + 2.5, garage.getZ() + 1.5, -75, 14);
        }));
        then(80, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("m_50_exosuit"));
        then(5, inWorld, () -> onServer(p -> {
            var ex = p.serverLevel().getEntitiesOfClass(com.starhaven.vehicle.ExosuitEntity.class, p.getBoundingBox().inflate(20));
            if (!ex.isEmpty()) { ex.getFirst().setEnergy(ex.getFirst().capacity() / 2); p.startRiding(ex.getFirst(), true); }
        }));
        vehicleViews("exosuit", inWorld);
        then(5, inWorld, () -> onServer(p -> p.stopRiding()));
        // Mars orbit station with the rover on its deck, Mars below
        then(5, inWorld, () -> onServer(p -> {
            var st = com.starhaven.space.SpaceData.get(p.server).station(marsStation);
            if (st == null) return;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.server.getLevel(Planets.MARS_ORBIT_KEY), st.centre.getX() - 14.5, st.centre.getY() + 8, st.centre.getZ() - 14.5, -45, 25);
        }));
        then(200, inWorld, () -> gui(false));
        then(10, inWorld, () -> shot("m_60_mars_orbit_station"));
        then(5, inWorld, () -> onServer(p -> {
            var st = com.starhaven.space.SpaceData.get(p.server).station(marsStation);
            if (st != null) p.teleportTo(p.server.getLevel(Planets.MARS_ORBIT_KEY), st.centre.getX() + 0.5, st.centre.getY() + 14, st.centre.getZ() - 20.5, 0, 70);
        }));
        then(80, inWorld, () -> shot("m_61_mars_below"));
        // navigation from Earth orbit: Mars as a destination
        then(5, inWorld, () -> onServer(p -> {
            p.teleportTo(p.server.getLevel(Planets.EARTH_ORBIT_KEY), 14.5, 104, -8.5, 90, 0);
        }));
        then(80, inWorld, () -> onServer(p -> {
            SkylarkEntity s = p.serverLevel().getEntitiesOfClass(SkylarkEntity.class, p.getBoundingBox().inflate(80),
                k -> k.shipClass() == com.starhaven.space.ShipClass.KESTREL).stream().findFirst().orElse(null);
            Starhaven.LOG.info("[clientshot] Kestrel for the navigation shot: {}", s);
            if (s != null) p.startRiding(s, true);
        }));
        then(60, inWorld, () -> gui(true));
        then(5, inWorld, () -> onServer(com.starhaven.space.Panels::openShuttleNav));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.NavigationScreen, () -> shot("m_70_navigation_mars"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    private static volatile int[] target;
    private static volatile net.minecraft.resources.ResourceKey<Level> targetDim;

    /** The camera player has reached the last teleport target (the server may still be generating it). */
    private static boolean arrived() {
        var pl = Minecraft.getInstance().player;
        int[] t = target;
        var dim = targetDim;
        return pl != null && t != null && Math.abs(pl.getX() - t[0]) < 8 && Math.abs(pl.getZ() - t[1]) < 8
            && (dim == null || pl.level().dimension().equals(dim));
    }

    /** The client holds the chunks around the camera (a far teleport takes a while to stream in). */
    private static boolean chunksAround() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return true;
    }

    /** First-person views in all directions from a vehicle seat, the HUD, and third person. */
    private void vehicleViews(String n, BooleanSupplier inWorld) {
        then(40, inWorld, () -> { camera(CameraType.FIRST_PERSON); gui(true); look(0, 6); });
        then(20, inWorld, () -> shot("m_v_" + n + "_1_forward_hud"));
        then(5, inWorld, () -> { gui(false); look(0, 6); });
        then(10, inWorld, () -> shot("m_v_" + n + "_2_forward"));
        then(5, inWorld, () -> look(-75, 8));
        then(10, inWorld, () -> shot("m_v_" + n + "_3_left"));
        then(5, inWorld, () -> look(75, 8));
        then(10, inWorld, () -> shot("m_v_" + n + "_4_right"));
        then(5, inWorld, () -> look(0, 45));
        then(10, inWorld, () -> shot("m_v_" + n + "_5_down"));
        then(5, inWorld, () -> look(0, -40));
        then(10, inWorld, () -> shot("m_v_" + n + "_6_up"));
        then(5, inWorld, () -> look(165, 10));
        then(10, inWorld, () -> shot("m_v_" + n + "_7_behind"));
        then(5, inWorld, () -> { look(0, 15); camera(CameraType.THIRD_PERSON_BACK); });
        then(20, inWorld, () -> shot("m_v_" + n + "_8_third_back"));
        then(5, inWorld, () -> camera(CameraType.THIRD_PERSON_FRONT));
        then(20, inWorld, () -> shot("m_v_" + n + "_9_third_front"));
        then(5, inWorld, () -> camera(CameraType.FIRST_PERSON));
    }

    // ------------------------------------------------------------------ Stage 4: the destinations

    /** A view placed relative to a destination's abandoned site (dx, dz from the site; up = above the ground there). */
    private record SiteView(String name, net.minecraft.resources.ResourceKey<Level> dim, com.starhaven.block.InteractiveBlocks.SiteKind site,
                            int dx, int dz, int up, long time, float yaw, float pitch, boolean seabed) {}

    private void planStage4() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        List<SiteView> views = List.of(
            new SiteView("s4_mercury_day", Planets.MERCURY_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.HELIOS, 40, 40, 3, 2000, 225, -6, false),
            new SiteView("s4_mercury_sun", Planets.MERCURY_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.HELIOS, 40, 40, 3, 1000, -90, -18, false),
            new SiteView("s4_mercury_site", Planets.MERCURY_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.HELIOS, 10, 14, 4, 3000, 150, 18, false),
            new SiteView("s4_mercury_night", Planets.MERCURY_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.HELIOS, 40, 40, 3, 17000, 30, -35, false),
            new SiteView("s4_venus_day", Planets.VENUS_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.VENERA, 30, -30, 4, 4000, 315, -4, false),
            new SiteView("s4_venus_site", Planets.VENUS_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.VENERA, 9, 9, 4, 6000, 135, 15, false),
            new SiteView("s4_venus_dusk", Planets.VENUS_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.VENERA, 30, -30, 4, 12400, 270, -6, false),
            new SiteView("s4_venus_night", Planets.VENUS_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.VENERA, 30, -30, 4, 18000, 0, -10, false),
            new SiteView("s4_belt_field", Planets.ASTEROID_BELT_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.PROSPECTOR, 20, 20, 3, 4000, 225, -8, false),
            new SiteView("s4_belt_site", Planets.ASTEROID_BELT_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.PROSPECTOR, 8, 10, 4, 4000, 150, 18, false),
            new SiteView("s4_jupiter_orbit_down", Planets.JUPITER_ORBIT_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.MAGNETOSPHERE, 0, 30, 0, 4000, 180, 20, false),
            new SiteView("s4_jupiter_orbit_horizon", Planets.JUPITER_ORBIT_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.MAGNETOSPHERE, 0, 30, 0, 4000, 180, 4, false),
            new SiteView("s4_europa_jupiter", Planets.EUROPA_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.ABYSSAL, 30, 30, 3, 18000, 0, -40, false),
            new SiteView("s4_europa_plains", Planets.EUROPA_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.ABYSSAL, 30, 30, 3, 15000, 225, -4, false),
            new SiteView("s4_europa_ocean_lab", Planets.EUROPA_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.ABYSSAL, 12, 12, 5, 6000, 135, 12, true),
            new SiteView("s4_europa_vents", Planets.EUROPA_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.ABYSSAL, 0, 0, 4, 6000, 270, 20, true),
            new SiteView("s4_saturn_orbit_rings", Planets.SATURN_ORBIT_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.RING_BUOY, 0, 30, 0, 4000, 180, 18, false),
            new SiteView("s4_saturn_orbit_buoy", Planets.SATURN_ORBIT_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.RING_BUOY, 8, 8, 0, 4000, 135, 5, false),
            new SiteView("s4_titan_dunes", Planets.TITAN_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.METHANE_RIG, 40, 40, 4, 5000, 225, -4, false),
            new SiteView("s4_titan_site", Planets.TITAN_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.METHANE_RIG, 10, 12, 5, 5000, 140, 18, false),
            new SiteView("s4_enceladus_saturn", Planets.ENCELADUS_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.PLUME, 20, 20, 3, 17000, 0, -35, false),
            new SiteView("s4_enceladus_site", Planets.ENCELADUS_KEY, com.starhaven.block.InteractiveBlocks.SiteKind.PLUME, 8, -14, 4, 4000, 210, 10, false));
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, inWorld, () -> gui(false));
        for (SiteView v : views) {
            then(5, inWorld, () -> onServer(p -> {
                ServerLevel l = p.server.getLevel(v.dim());
                var site = com.starhaven.destination.DestinationSites.siteOf(l.getSeed(), v.site(), 0, 0);
                int x = site.x() + v.dx(), z = site.z() + v.dz();
                target = new int[]{x, z};
                targetDim = v.dim();
                p.server.overworld().setDayTime(v.time());
                for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) l.getChunk((x >> 4) + cx, (z >> 4) + cz);
                int y;
                if (Planets.isOrbit(l)) y = 116 + v.up();
                else if (v.seabed()) y = seaFloor(l, x, z) + v.up();
                else if (v.dim() == Planets.ASTEROID_BELT_KEY) y = beltRock(l, site.x(), site.z()) + v.up();
                else y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) + v.up();
                p.teleportTo(l, x + 0.5, y, z + 0.5, v.yaw(), v.pitch());
                Starhaven.LOG.info("[clientshot] {} at {},{},{} (site {},{})", v.name(), x, y, z, site.x(), site.z());
            }));
            then(80, () -> arrived() && chunksAround(), () -> {
                var pl = Minecraft.getInstance().player;
                pl.setYRot(v.yaw());
                pl.setXRot(v.pitch());
            });
            then(10, inWorld, () -> shot(v.name()));
        }
        then(40, inWorld, () -> Minecraft.getInstance().stop());
    }

    /** Europa: down through the ice shell and the ocean to the first solid block of the sea floor. */
    private static int seaFloor(ServerLevel l, int x, int z) {
        boolean water = false;
        for (int y = 160; y > l.getMinBuildHeight(); y--) {
            var st = l.getBlockState(new BlockPos(x, y, z));
            if (st.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) water = true;
            else if (water && !st.isAir()) return y + 1;
        }
        return com.starhaven.destination.WorldShapes.EUROPA_SEA;
    }

    /** The asteroid belt has no ground column: the height of the prospector camp's terminal (or its rock). */
    private static int beltRock(ServerLevel l, int sx, int sz) {
        for (int y = 230; y > 0; y--) {
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
                if (l.getBlockState(new BlockPos(sx + dx, y, sz + dz)).is(com.starhaven.registry.ModBlocks.DATA_TERMINAL)) return y;
            }
        }
        return 110;
    }

    // ------------------------------------------------------------------ Stage 5C: wildlife

    /** A close-up: shot name, species, distance in front of the camera (blocks), its yaw relative to the camera, display. */
    private record Pose(String name, net.minecraft.world.entity.EntityType<com.starhaven.creature.AquaticCreature> type,
                        double dist, float turn, int display, float pitch) {}

    private static final List<net.minecraft.world.entity.Entity> staged = new java.util.ArrayList<>();
    private static volatile net.minecraft.world.phys.Vec3 cameraAt;
    private static volatile float cameraYaw;

    /**
     * Europa wildlife (marker file {@code creature-shots}): the camera (a spectator with night vision and conduit
     * power, as the Selkie's floodlights give) goes to open water over the vent field at the abyssal site. The harness
     * places each species in front of the camera with its AI off for a close-up (it still animates), then shows a
     * scene with live AI, a school under the ice, and the PDA after scanning.
     */
    private void planCreatures() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        List<Pose> poses = List.of(
            new Pose("c_1_frostglint", com.starhaven.registry.ModEntities.FROSTGLINT, 1.2, 125, 0, 24),
            new Pose("c_2_frostglint_side", com.starhaven.registry.ModEntities.FROSTGLINT, 1.1, 90, 0, 24),
            new Pose("c_3_ventshell", com.starhaven.registry.ModEntities.VENTSHELL, 2.2, 140, 0, 28),
            new Pose("c_4_lantern_bell", com.starhaven.registry.ModEntities.LANTERN_BELL, 2.8, 20, 0, 12),
            new Pose("c_5_ribbonjaw", com.starhaven.registry.ModEntities.RIBBONJAW, 3.0, 115, 0, 24),
            new Pose("c_6_ribbonjaw_warning", com.starhaven.registry.ModEntities.RIBBONJAW, 2.5, 145, 100, 22),
            new Pose("c_7_veilwhale", com.starhaven.registry.ModEntities.VEILWHALE, 6.5, 115, 0, 16),
            new Pose("c_8_veilwhale_feeding", com.starhaven.registry.ModEntities.VEILWHALE, 6.0, 150, 100, 14));
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, inWorld, () -> gui(false));
        then(5, inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(Planets.EUROPA_KEY);
            var site = com.starhaven.destination.DestinationSites.siteOf(l.getSeed(), com.starhaven.block.InteractiveBlocks.SiteKind.ABYSSAL, 0, 0);
            for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) l.getChunk((site.x() >> 4) + cx, (site.z() >> 4) + cz);
            BlockPos best = null;
            for (int r = 0; r <= 40 && best == null; r += 4) {
                for (int dx = -r; dx <= r && best == null; dx += 4) for (int dz = -r; dz <= r && best == null; dz += 4) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = site.x() + dx, z = site.z() + dz;
                    l.getChunk(x >> 4, z >> 4);
                    BlockPos cam = new BlockPos(x, seaFloor(l, x, z) + 4, z);
                    if (openWater(l, cam, 7) && com.starhaven.creature.CreatureSpawning.nearestVent(l, cam, 14, 8) != null) best = cam;
                }
            }
            if (best == null) best = new BlockPos(site.x(), seaFloor(l, site.x(), site.z()) + 6, site.z());
            cameraAt = net.minecraft.world.phys.Vec3.atBottomCenterOf(best);
            cameraYaw = bestYaw(l, best);
            target = new int[]{best.getX(), best.getZ()};
            targetDim = Planets.EUROPA_KEY;
            p.teleportTo(l, cameraAt.x, cameraAt.y, cameraAt.z, cameraYaw, 0);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 60 * 20, 0, false, false));
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONDUIT_POWER, 20 * 60 * 20, 0, false, false));
            Starhaven.LOG.info("[clientshot] creatures: camera at {} yaw {} (abyssal site {},{})", best, cameraYaw, site.x(), site.z());
        }));
        then(100, () -> arrived() && chunksAround(), () -> face(cameraYaw, 0));
        then(20, inWorld, () -> shot("c_0_vent_field"));
        for (Pose pose : poses) {
            then(5, inWorld, () -> onServer(p -> {
                clearStaged();
                ServerLevel l = (ServerLevel) p.level();
                var c = pose.type().create(l);
                // on the camera's view ray, looking a little down so the sea floor is the backdrop
                var ray = net.minecraft.world.phys.Vec3.directionFromRotation(pose.pitch(), cameraYaw);
                var at = cameraAt.add(0, p.getEyeHeight(), 0).add(ray.scale(pose.dist()));
                c.moveTo(at.x, at.y - c.getBbHeight() * 0.5, at.z, cameraYaw + pose.turn(), 0);
                c.setYHeadRot(cameraYaw + pose.turn());
                c.setYBodyRot(cameraYaw + pose.turn());
                c.setNoAi(true);
                l.addFreshEntity(c);
                c.setDisplay(pose.display());
                staged.add(c);
                Starhaven.LOG.info("[clientshot] {}: {} at {} (in water: {})", pose.name(), c.getType().getDescriptionId(), c.blockPosition(),
                    com.starhaven.creature.CreatureSpawning.isWater(l, c.blockPosition()));
            }));
            then(60, inWorld, () -> face(cameraYaw, pose.pitch()));
            then(10, inWorld, () -> shot(pose.name()));
        }
        // a live scene: a school, grazers at a vent, an eel and a drifter, all with their AI running
        then(5, inWorld, () -> onServer(p -> {
            clearStaged();
            ServerLevel l = (ServerLevel) p.level();
            var fwd = net.minecraft.world.phys.Vec3.directionFromRotation(0, cameraYaw);
            var at = cameraAt.add(fwd.scale(7));
            for (int i = 0; i < 7; i++) stage(l, com.starhaven.registry.ModEntities.FROSTGLINT, at.add(i % 3 - 1, 1 + i % 2, i / 3 - 1));
            BlockPos vent = com.starhaven.creature.CreatureSpawning.nearestVent(l, BlockPos.containing(at), 14, 8);
            if (vent != null) {
                stage(l, com.starhaven.registry.ModEntities.VENTSHELL, net.minecraft.world.phys.Vec3.atBottomCenterOf(vent.above()).add(1.5, 0, 0));
                stage(l, com.starhaven.registry.ModEntities.VENTSHELL, net.minecraft.world.phys.Vec3.atBottomCenterOf(vent.above()).add(-1.5, 0, 1));
            }
            stage(l, com.starhaven.registry.ModEntities.RIBBONJAW, at.add(3, 0, 2));
            stage(l, com.starhaven.registry.ModEntities.LANTERN_BELL, at.add(-2, 2, 0));
        }));
        then(140, inWorld, () -> face(cameraYaw, 5));
        then(10, inWorld, () -> shot("c_9_scene"));
        then(60, inWorld, () -> face(cameraYaw, 5));
        then(10, inWorld, () -> shot("c_9_scene_later"));
        // the same water without the floodlight vision (no night vision, no conduit power): only the animals' own light
        then(5, inWorld, () -> onServer(p -> {
            p.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
            p.removeEffect(net.minecraft.world.effect.MobEffects.CONDUIT_POWER);
        }));
        then(40, inWorld, () -> face(cameraYaw, 5));
        then(10, inWorld, () -> shot("c_9_scene_glow_only"));
        then(5, inWorld, () -> onServer(p -> {
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 60 * 20, 0, false, false));
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONDUIT_POWER, 20 * 60 * 20, 0, false, false));
        }));
        // a school just under the ice
        then(5, inWorld, () -> onServer(p -> {
            clearStaged();
            ServerLevel l = (ServerLevel) p.level();
            BlockPos ice = BlockPos.containing(cameraAt);
            while (com.starhaven.creature.CreatureSpawning.isWater(l, ice.above()) && ice.getY() < 90) ice = ice.above();
            var cam = net.minecraft.world.phys.Vec3.atBottomCenterOf(ice.below(6));
            var fwd = net.minecraft.world.phys.Vec3.directionFromRotation(0, cameraYaw);
            for (int i = 0; i < 8; i++) {
                stage(l, com.starhaven.registry.ModEntities.FROSTGLINT, cam.add(fwd.scale(5)).add(i % 4 - 1.5, 3 + (i % 3) * 0.6, i / 4));
            }
            p.teleportTo(l, cam.x, cam.y, cam.z, cameraYaw, -25);
            Starhaven.LOG.info("[clientshot] under the ice at {} (ice at {})", cam, ice.above());
        }));
        then(80, inWorld, () -> face(cameraYaw, -25));
        then(10, inWorld, () -> shot("c_10_under_the_ice"));
        // the PDA after scanning every species
        then(5, inWorld, () -> onServer(p -> {
            clearStaged();
            p.setGameMode(GameType.SURVIVAL);
            for (var d : com.starhaven.discovery.Discoveries.CREATURES) com.starhaven.discovery.Discoveries.discover(p, d);
        }));
        then(40, inWorld, () -> {
            try {
                var tab = PdaScreen.class.getDeclaredField("lastTab");
                tab.setAccessible(true);
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object database = Enum.valueOf((Class) tab.getType(), "DATABASE");
                tab.set(null, database);
                PdaScreen screen = new PdaScreen();
                Minecraft.getInstance().setScreen(screen);
                var sel = PdaScreen.class.getDeclaredField("selected");
                sel.setAccessible(true);
                var data = Minecraft.getInstance().player.getAttachedOrCreate(com.starhaven.registry.ModAttachments.PLAYER);
                int index = (int) com.starhaven.discovery.Discoveries.ALL.stream()
                    .takeWhile(d -> !d.id().equals("creature_ribbonjaw"))
                    .filter(d -> !d.isCreature() || data.hasDiscovered(d.id())).count();
                sel.setInt(screen, index);
                var scroll = PdaScreen.class.getDeclaredField("scroll");
                scroll.setAccessible(true);
                scroll.setInt(screen, Math.max(0, index - 5));
            } catch (ReflectiveOperationException e) {
                Starhaven.LOG.error("[clientshot] PDA", e);
            }
            gui(true);
        });
        then(20, () -> Minecraft.getInstance().screen instanceof PdaScreen, () -> shot("c_11_pda_ribbonjaw"));
        then(40, inWorld, () -> Minecraft.getInstance().stop());
    }

    private static void face(float yaw, float pitch) {
        var pl = Minecraft.getInstance().player;
        if (pl == null) return;
        pl.setYRot(yaw);
        pl.setYHeadRot(yaw);
        pl.setXRot(pitch);
        pl.yRotO = yaw;
        pl.xRotO = pitch;
    }

    private static void stage(ServerLevel l, net.minecraft.world.entity.EntityType<com.starhaven.creature.AquaticCreature> type,
                              net.minecraft.world.phys.Vec3 at) {
        var c = type.create(l);
        c.moveTo(at.x, at.y, at.z, l.random.nextFloat() * 360, 0);
        l.addFreshEntity(c);
        staged.add(c);
    }

    private static void clearStaged() {
        staged.forEach(net.minecraft.world.entity.Entity::discard);
        staged.clear();
    }

    /** Water all around (a cube of half-size r, sampled every other block). */
    private static boolean openWater(ServerLevel l, BlockPos c, int r) {
        for (int dx = -r; dx <= r; dx += 2) for (int dy = -2; dy <= 4; dy += 2) for (int dz = -r; dz <= r; dz += 2) {
            if (!com.starhaven.creature.CreatureSpawning.isWater(l, c.offset(dx, dy, dz))) return false;
        }
        return true;
    }

    /** The yaw toward the nearest vent within 14 blocks (or north). */
    private static float bestYaw(ServerLevel l, BlockPos c) {
        BlockPos vent = com.starhaven.creature.CreatureSpawning.nearestVent(l, c, 14, 8);
        if (vent != null) return (float) (Math.atan2(-(vent.getX() - c.getX()), vent.getZ() - c.getZ()) * 180 / Math.PI);
        return 0;
    }

    // ------------------------------------------------------------------ Stage 3.5: skies

    private record SkyScene(String name, net.minecraft.resources.ResourceKey<Level> dim, int x, int z, int up, long time, float yaw, float pitch) {}

    /** The first day from 6 on whose night has a Martian aurora (same draw as CelestialRenderer.drawAurora). */
    private static long auroraDay() {
        for (long day = 6; day < 200; day++) {
            var rnd = net.minecraft.util.RandomSource.create(day / 2 * 341873128712L + 132897987541L);
            if (rnd.nextFloat() <= 0.35f) return day;
        }
        return 6;
    }

    /** Every destination's sky at chosen times and directions (fast iteration on the celestial renderer). */
    // ================================================================== Stage 5 screens

    /** Puts the mouse at a GUI position (scaled coordinates), so hover tooltips show in the screenshot. */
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
            Starhaven.LOG.error("[clientshot] cannot move the mouse", e);
        }
    }

    private static void guiScale(int scale) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    /** Screen origin of a centred panel of this size (as PanelScreen lays it out). */
    private static int[] panelOrigin(int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        return new int[]{(mc.getWindow().getGuiScaledWidth() - w) / 2, (mc.getWindow().getGuiScaledHeight() - h) / 2};
    }

    private static void press(String translationKey) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) return;
        String label = net.minecraft.network.chat.Component.translatable(translationKey).getString();
        for (var child : List.copyOf(mc.screen.children())) {
            if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().startsWith(label)) {
                b.onPress();
                return;
            }
        }
        Starhaven.LOG.warn("[clientshot] no button '{}'", label);
    }

    /**
     * Stage 5 UI proof: the screens the user reported (Shipyard overflow/tooltips, Navigation overlaps and hints,
     * Docking Port with a ship beside the pad) plus the new ones (Crew, PDA Manual, capstone machines), at GUI scales
     * 2 and 3, with a full set of upgrade modules in the inventory.
     */
    private void planStage5Screens() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        var E = Level.OVERWORLD;
        int X = 3000, Z = 3000;
        int[] y0 = new int[1];
        BlockPos[] port = new BlockPos[2];
        then(60, inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.overworld();
            l.getChunk(X >> 4, Z >> 4);
            y0[0] = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, X, Z) + 2;
            for (int dx = -12; dx <= 40; dx++) for (int dz = -16; dz <= 16; dz++) {
                l.setBlock(new BlockPos(X + dx, y0[0] - 1, Z + dz), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int dy = 0; dy < 12; dy++) l.setBlock(new BlockPos(X + dx, y0[0] + dy, Z + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            p.setGameMode(GameType.CREATIVE);
            p.getInventory().clearContent();
            for (com.starhaven.space.Upgrade u : com.starhaven.space.Upgrade.values()) p.getInventory().add(new ItemStack(u.item(), 2));
            p.setGameMode(GameType.SURVIVAL);
            port[0] = new BlockPos(X, y0[0], Z);
            port[1] = new BlockPos(X + 26, y0[0], Z);
            for (BlockPos bp : port) {
                l.setBlockAndUpdate(bp, ModBlocks.DOCKING_PORT.defaultBlockState());
                if (l.getBlockEntity(bp) instanceof com.starhaven.machine.DockingPortBlockEntity d) d.ensureRegistered(bp == port[0] ? "Pad Alpha" : "Pad Beta");
            }
            l.setBlockAndUpdate(new BlockPos(X - 3, y0[0], Z + 2), ModBlocks.SHIPYARD_CONSOLE.defaultBlockState());
            var docks = com.starhaven.space.SpaceData.get(p.server).docks();
            for (var d : docks) {
                if (!d.dimension.equals(E) || !(d.pos.equals(port[0]) || d.pos.equals(port[1]))) continue;
                boolean alpha = d.pos.equals(port[0]);
                SkylarkEntity s = (alpha ? com.starhaven.registry.ModEntities.KESTREL : com.starhaven.registry.ModEntities.SKYLARK).create(l);
                var at = com.starhaven.space.Docks.park(d.pos, d.facing, alpha ? com.starhaven.space.ShipClass.KESTREL : com.starhaven.space.ShipClass.SKYLARK);
                if (!alpha) at = at.add(9, 0, 4);   // landed beside Pad Beta, not on it
                s.moveTo(at.x, at.y, at.z, com.starhaven.space.Docks.parkYaw(d.facing), 0);
                s.setFuel(alpha ? 1800 : 40);
                l.addFreshEntity(s);
            }
            target = new int[]{X, Z};
            targetDim = E;
            at(p, E, X - 2.5, y0[0], Z + 4.5, 180, 10);
        }));
        then(80, () -> arrived() && chunksAround(), () -> gui(true));
        for (int scale : new int[]{2, 3}) {
            String sfx = "_gui" + scale;
            then(10, inWorld, () -> guiScale(scale));
            // Shipyard: the docked Kestrel, every module in the inventory (the list scrolls), a tooltip on one row
            then(10, inWorld, () -> onServer(p -> {
                at(p, Level.OVERWORLD, X - 2.5, y0[0], Z + 4.5, 180, 10);
                com.starhaven.space.Panels.openShipyard(p, new BlockPos(X - 3, y0[0], Z + 2));
            }));
            then(30, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.ShipyardScreen, () -> press("shipyard.starhaven.tab_ship"));
            then(20, inWorld, () -> {
                int[] o = panelOrigin(400, 236);
                mouseAt(o[0] + 260, o[1] + 74 + 9);
            });
            then(10, inWorld, () -> shot("s5_shipyard_modules" + sfx));
            then(5, inWorld, () -> {
                var sc = Minecraft.getInstance().screen;
                if (sc != null) sc.mouseScrolled(0, 0, 0, -3);
                int[] o = panelOrigin(400, 236);
                mouseAt(o[0] + 60, o[1] + 120);
            });
            then(10, inWorld, () -> shot("s5_shipyard_scrolled" + sfx));
            then(5, inWorld, () -> press("shipyard.starhaven.tab_build"));
            then(10, inWorld, () -> shot("s5_shipyard_build" + sfx));
            then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
            // Docking Port with a ship beside its pad
            then(10, inWorld, () -> onServer(p -> {
                at(p, Level.OVERWORLD, port[1].getX() + 0.5, port[1].getY(), port[1].getZ() + 3.5, 180, 10);
                com.starhaven.space.Panels.openDock(p, port[1]);
            }));
            then(30, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.DockScreen, () -> shot("s5_dock_ship_beside" + sfx));
            then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
            // Navigation from the Kestrel: the solar map with a gas giant under the mouse
            then(10, inWorld, () -> onServer(p -> {
                SkylarkEntity k = ship(p);
                for (SkylarkEntity s : p.serverLevel().getEntitiesOfClass(SkylarkEntity.class, new AABB(port[0]).inflate(8))) k = s;
                if (k != null) p.startRiding(k, true);
                com.starhaven.space.Panels.openShuttleNav(p);
            }));
            then(30, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.NavigationScreen, () -> press("nav.starhaven.view_solar"));
            then(10, inWorld, () -> {
                int[] o = panelOrigin(400, 236);
                mouseAt(o[0] + 8 + 133, o[1] + 22 + 84);
            });
            then(10, inWorld, () -> shot("s5_nav_jupiter_hover" + sfx));
            then(5, inWorld, () -> {
                int[] o = panelOrigin(400, 236);
                var sc = Minecraft.getInstance().screen;
                if (sc != null) sc.mouseClicked(o[0] + 8 + 160, o[1] + 22 + 130, 0);
                mouseAt(o[0] + 300, o[1] + 200);
            });
            then(10, inWorld, () -> shot("s5_nav_saturn_selected" + sfx));
            then(5, inWorld, () -> {
                Minecraft.getInstance().setScreen(null);
                onServer(ServerPlayer::stopRiding);
            });
            // Crew panel and the PDA Manual
            then(10, inWorld, () -> onServer(p -> com.starhaven.space.Panels.act(p, com.starhaven.space.Panels.CREW, new net.minecraft.nbt.CompoundTag(), "open", "")));
            then(30, () -> Minecraft.getInstance().screen instanceof com.starhaven.client.screen.CrewScreen, () -> shot("s5_crew" + sfx));
            then(5, inWorld, () -> {
                try {
                    var f = com.starhaven.client.screen.PdaScreen.class.getDeclaredField("lastTab");
                    f.setAccessible(true);
                    @SuppressWarnings({"unchecked", "rawtypes"}) Object tab = Enum.valueOf((Class) f.getType(), "HANDBOOK");
                    f.set(null, tab);
                } catch (ReflectiveOperationException e) {
                    Starhaven.LOG.error("[clientshot] PDA tab", e);
                }
                Minecraft.getInstance().setScreen(new PdaScreen());
            });
            then(20, inWorld, () -> shot("s5_pda_manual" + sfx));
            then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        }
        // capstone machines (power status visible)
        then(5, inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.overworld();
            BlockPos a = new BlockPos(X + 4, y0[0], Z - 6), b = new BlockPos(X + 6, y0[0], Z - 6);
            l.setBlockAndUpdate(a, ModBlocks.DEEP_SPACE_RELAY.defaultBlockState());
            l.setBlockAndUpdate(b, ModBlocks.INTERSTELLAR_NAV_ARRAY.defaultBlockState());
            l.setBlockAndUpdate(new BlockPos(X + 8, y0[0], Z - 6), ModBlocks.HABITAT_ELEVATOR.defaultBlockState());
            l.setBlockAndUpdate(new BlockPos(X + 10, y0[0], Z - 6), ModBlocks.SURVEY_SCANNER.defaultBlockState());
            l.setBlockAndUpdate(new BlockPos(X + 12, y0[0], Z - 6), ModBlocks.ARC_FURNACE.defaultBlockState());
            at(p, E, X + 8.5, y0[0], Z - 1.5, 180, 15);
        }));
        then(60, inWorld, () -> shot("s5_machines_row"));
        then(5, inWorld, () -> onServer(p -> {
            if (p.serverLevel().getBlockEntity(new BlockPos(X + 6, y0[0], Z - 6)) instanceof MenuProvider m) p.openMenu(m);
        }));
        then(30, inWorld, () -> shot("s5_nav_array_screen"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    /** Stage 5 bug hunt: local flight, then an assisted landing onto a dock; logs client vs server every tick. */
    private void planDockLanding() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        SkylarkEntity[] ship = new SkylarkEntity[1];
        int X = 5000, Z = 5000;
        int[] y0 = new int[1];
        then(60, inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.overworld();
            l.getChunk(X >> 4, Z >> 4);
            y0[0] = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, X, Z) + 1;
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
                l.setBlock(new BlockPos(X + dx, y0[0] - 1, Z + dz), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int dy = 0; dy < 20; dy++) l.setBlock(new BlockPos(X + dx, y0[0] + dy, Z + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            BlockPos port = new BlockPos(X, y0[0], Z);
            l.setBlockAndUpdate(port, ModBlocks.DOCKING_PORT.defaultBlockState());
            if (l.getBlockEntity(port) instanceof com.starhaven.machine.DockingPortBlockEntity d) d.ensureRegistered("Test Pad");
            p.setGameMode(GameType.SURVIVAL);
            SkylarkEntity s = com.starhaven.registry.ModEntities.SKYLARK.create(l);
            s.moveTo(X + 8.5, y0[0], Z + 8.5, 0, 0);
            l.addFreshEntity(s);
            s.setFuel(1000);
            s.putOxygen(s.oxygenCapacity());
            ship[0] = s;
            target = new int[]{X + 11, Z + 8};
            targetDim = Level.OVERWORLD;
            p.teleportTo(l, X + 11.5, y0[0], Z + 8.5, 90, 0);
        }));
        then(60, () -> arrived() && chunksAround(), () -> onServer(p -> {
            p.startRiding(ship[0], true);
            ship[0].command(p, "takeoff");
        }));
        then(40, inWorld, () -> {
            Minecraft.getInstance().setScreen(null);
            gui(true);
            camera(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        then(20, inWorld, () -> onServer(p -> ship[0].command(p, "land")));
        for (int i = 0; i < 200; i++) {
            int tick = i;
            then(1, inWorld, () -> {
                var mc = Minecraft.getInstance();
                if (mc.player != null && mc.player.getVehicle() instanceof SkylarkEntity c) {
                    SkylarkEntity sv = ship[0];
                    Starhaven.LOG.info("[docklog] t={} client {} pos {} {} {} yaw {} | server {} pos {} {} {} yaw {} | player yaw {} local={}",
                        tick, c.state(), String.format("%.3f", c.getX()), String.format("%.3f", c.getY()), String.format("%.3f", c.getZ()),
                        String.format("%.1f", c.getYRot()), sv.state(), String.format("%.3f", sv.getX()), String.format("%.3f", sv.getY()),
                        String.format("%.3f", sv.getZ()), String.format("%.1f", sv.getYRot()), String.format("%.1f", mc.player.getYRot()),
                        c.isControlledByLocalInstance());
                } else {
                    Starhaven.LOG.info("[docklog] t={} not riding", tick);
                }
                if (tick == 60 || tick == 150) shot("s5_dock_landing_" + tick);
            });
        }
        then(5, inWorld, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ 0.5.1: Kestrel (and Condor) cabin seats

    private static final List<net.minecraft.client.player.RemotePlayer> STAND_INS = new java.util.ArrayList<>();

    private static SkylarkEntity clientShip(com.starhaven.space.ShipClass cls) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return mc.level.getEntitiesOfClass(SkylarkEntity.class, mc.player.getBoundingBox().inflate(64), s -> s.shipClass() == cls)
            .stream().min(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(mc.player))).orElse(null);
    }

    /**
     * Fills every seat of a ship on this client: the camera player in seat {@code self} (0 = pilot, -1 = standing
     * outside) and suited stand-in players (client-only RemotePlayers) everywhere else, in boarding order, so the real
     * passenger code ({@code getPassengerAttachmentPoint} on the client) places them exactly as it places other players.
     */
    private static void seatCrew(com.starhaven.space.ShipClass cls, int self) {
        var mc = Minecraft.getInstance();
        SkylarkEntity ship = clientShip(cls);
        if (ship == null) {
            Starhaven.LOG.error("[clientshot] no {} near the camera", cls);
            return;
        }
        for (var r : STAND_INS) {
            if (r.getVehicle() != null && r.getVehicle() != ship) continue;    // stand-ins of another ship stay seated
            r.stopRiding();
            mc.level.removeEntity(r.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        STAND_INS.removeIf(net.minecraft.world.entity.Entity::isRemoved);
        ship.ejectPassengers();
        for (int i = 0; i < ship.seats(); i++) {
            if (i == self) {
                mc.player.startRiding(ship, true);
                continue;
            }
            var r = new net.minecraft.client.player.RemotePlayer(mc.level,
                new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(("starhaven-crew-" + cls + i).getBytes()), "Crew" + i));
            r.setId(-4200 - 10 * cls.ordinal() - i);
            r.moveTo(ship.getX(), ship.getY(), ship.getZ(), ship.getYRot(), 0);
            r.setYHeadRot(ship.getYRot() + (i % 2 == 0 ? 12 : -12));
            r.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            r.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            r.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            r.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            mc.level.addEntity(r);
            r.startRiding(ship, true);
            STAND_INS.add(r);
        }
        Starhaven.LOG.info("[clientshot] {} crew seated, camera in seat {}: {}", cls, self, ship.getPassengers().stream()
            .map(e -> e.getName().getString() + "@" + String.format("%.2f,%.2f,%.2f", e.getX() - ship.getX(), e.getY() - ship.getY(), e.getZ() - ship.getZ()))
            .toList());
    }

    /** Where the stand-ins really are (logged a moment after seating, once the vehicle has positioned them). */
    private static void logCrew() {
        var mc = Minecraft.getInstance();
        java.util.Set<net.minecraft.world.entity.Entity> drawn = new java.util.HashSet<>();
        mc.level.entitiesForRendering().forEach(drawn::add);
        for (var r : STAND_INS) {
            var v = r.getVehicle();
            Starhaven.LOG.info("[clientshot] stand-in {} removed={} ticks={} inLevel={} vehicle={} rel={} bodyYaw={} invisible={}",
                r.getName().getString(), r.isRemoved(), r.tickCount, drawn.contains(r), v == null ? null : v.getType(),
                v == null ? null : r.position().subtract(v.position()), r.yBodyRot, r.isInvisible());
        }
    }

    /** Puts the (flying, creative) camera at a point and aims it at a target. */
    private static void viewFrom(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        p.teleportTo(p.serverLevel(), x, y, z, yaw, pitch);
    }

    /**
     * 0.5.1 cabin check (marker {@code kestrel-shots}): a Kestrel and a Condor on a flat pad, every seat filled; the
     * landed ships from outside, first and third person from the pilot's and the passengers' seats, then the Kestrel
     * in transit. Runs on any world (it builds its own pad at 6000, 6000).
     */
    private void planKestrelShots() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        var K = com.starhaven.space.ShipClass.KESTREL;
        var C = com.starhaven.space.ShipClass.CONDOR;
        int X = 6000, Z = 6000;
        int[] y0 = new int[1];
        SkylarkEntity[] ships = new SkylarkEntity[2];
        then(60, inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.overworld();
            l.setDayTime(5000);
            l.setWeatherParameters(20000, 0, false, false);
            for (int cx = -2; cx <= 3; cx++) for (int cz = -2; cz <= 2; cz++) l.getChunk((X >> 4) + cx, (Z >> 4) + cz);
            y0[0] = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, X, Z) + 1;
            for (int dx = -14; dx <= 32; dx++) for (int dz = -14; dz <= 14; dz++) {
                var floor = Math.floorMod(dx + dz, 7) == 0 ? net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE
                    : net.minecraft.world.level.block.Blocks.SMOOTH_STONE;
                l.setBlock(new BlockPos(X + dx, y0[0] - 1, Z + dz), floor.defaultBlockState(), 2);
                for (int dy = 0; dy < 24; dy++) l.setBlock(new BlockPos(X + dx, y0[0] + dy, Z + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            SkylarkEntity k = com.starhaven.registry.ModEntities.KESTREL.create(l);
            k.moveTo(X + 0.5, y0[0], Z + 0.5, 0, 0);
            l.addFreshEntity(k);
            k.setFuel(2000);
            k.putOxygen(k.oxygenCapacity());
            SkylarkEntity c = com.starhaven.registry.ModEntities.CONDOR.create(l);
            c.moveTo(X + 18.5, y0[0], Z + 0.5, 0, 0);
            l.addFreshEntity(c);
            ships[0] = k;
            ships[1] = c;
            target = new int[]{X + 8, Z + 1};
            targetDim = Level.OVERWORLD;
            p.teleportTo(l, X + 8.5, y0[0] + 2, Z + 0.5, 90, 10);
        }));
        // --- landed, from outside: both seats taken (the nose points south, +z; the port side is +x)
        then(80, () -> arrived() && chunksAround(), () -> { gui(false); camera(CameraType.FIRST_PERSON); seatCrew(K, -1); });
        then(20, inWorld, ClientShots::logCrew);
        double[][] kViews = {{7.5, 1.6, 0.5}, {6.5, 3.2, 8.5}, {-5.5, 4.5, -7.5}, {-6.5, 2.2, 3.5}, {1.5, 7.0, 6.5}, {0.5, 1.4, 10.5}};
        String[] kNames = {"port_side", "front_quarter_high", "aft_quarter_high", "starboard", "above_canopy", "head_on"};
        for (int i = 0; i < kViews.length; i++) {
            double[] v = kViews[i];
            String n = kNames[i];
            then(5, inWorld, () -> onServer(p -> viewFrom(p, X + v[0], y0[0] + v[1], Z + v[2], X + 0.5, y0[0] + 1.6, Z + 0.3)));
            then(25, inWorld, () -> shot("kc_kestrel_landed_" + n));
        }
        // --- seated: the camera as pilot (a stand-in passenger behind), then as the passenger (a stand-in pilot ahead)
        then(5, inWorld, () -> onServer(p -> p.startRiding(ships[0], true)));
        then(30, inWorld, () -> { seatCrew(K, 0); camera(CameraType.FIRST_PERSON); look(0, 6); });
        then(20, inWorld, () -> shot("kc_kestrel_pilot_fp_forward"));
        then(5, inWorld, () -> look(75, 6));
        then(15, inWorld, () -> shot("kc_kestrel_pilot_fp_right"));
        then(5, inWorld, () -> look(-150, 10));
        then(15, inWorld, () -> shot("kc_kestrel_pilot_fp_behind_passenger"));
        then(5, inWorld, () -> { camera(CameraType.THIRD_PERSON_BACK); look(0, 15); });
        then(20, inWorld, () -> shot("kc_kestrel_pilot_3p_back"));
        then(5, inWorld, () -> look(90, 20));
        then(20, inWorld, () -> shot("kc_kestrel_pilot_3p_side_head_turned_right"));
        then(5, inWorld, () -> look(-130, 25));
        then(20, inWorld, () -> shot("kc_kestrel_pilot_3p_front_quarter"));
        then(5, inWorld, () -> { seatCrew(K, 1); camera(CameraType.FIRST_PERSON); look(0, 8); });
        then(20, inWorld, ClientShots::logCrew);
        then(1, inWorld, () -> shot("kc_kestrel_passenger_fp_forward"));
        then(5, inWorld, () -> look(22, 6));
        then(15, inWorld, () -> shot("kc_kestrel_passenger_fp_ahead_right"));
        then(5, inWorld, () -> look(80, 6));
        then(15, inWorld, () -> shot("kc_kestrel_passenger_fp_right"));
        then(5, inWorld, () -> look(-80, 6));
        then(15, inWorld, () -> shot("kc_kestrel_passenger_fp_left"));
        then(5, inWorld, () -> look(0, 50));
        then(15, inWorld, () -> shot("kc_kestrel_passenger_fp_down"));
        then(5, inWorld, () -> { camera(CameraType.THIRD_PERSON_BACK); look(-60, 20); });
        then(20, inWorld, () -> shot("kc_kestrel_passenger_3p_quarter"));
        then(5, inWorld, () -> look(100, 12));
        then(20, inWorld, () -> shot("kc_kestrel_passenger_3p_side"));
        // --- the Condor: a pilot and five passengers, from outside and from the seats
        then(5, inWorld, () -> onServer(p -> {
            p.stopRiding();
            viewFrom(p, X + 27.5, y0[0] + 3.5, Z + 7.5, X + 18.5, y0[0] + 1.8, Z + 0.5);
        }));
        then(30, inWorld, () -> { camera(CameraType.FIRST_PERSON); seatCrew(K, -1); seatCrew(C, -1); });
        double[][] cViews = {{27.5, 3.5, 7.5}, {9.5, 5.0, -8.5}, {18.5, 9.5, 2.5}, {26.5, 2.4, 0.5}};
        String[] cNames = {"front_quarter", "aft_quarter_high", "above", "port_side"};
        for (int i = 0; i < cViews.length; i++) {
            double[] v = cViews[i];
            String n = cNames[i];
            then(5, inWorld, () -> onServer(p -> viewFrom(p, X + v[0], y0[0] + v[1], Z + v[2], X + 18.5, y0[0] + 1.8, Z + 0.5)));
            then(25, inWorld, () -> shot("kc_condor_landed_" + n));
        }
        then(5, inWorld, () -> onServer(p -> p.startRiding(ships[1], true)));
        int[][] cSeats = {{1, 0}, {3, 0}, {5, 0}, {4, 80}};
        for (int[] cs : cSeats) {
            then(30, inWorld, () -> { seatCrew(C, cs[0]); camera(CameraType.FIRST_PERSON); look(cs[1], 6); });
            then(20, inWorld, () -> shot("kc_condor_pax" + cs[0] + "_fp_" + (cs[1] == 0 ? "forward" : "right")));
        }
        then(5, inWorld, () -> { seatCrew(C, 3); camera(CameraType.THIRD_PERSON_BACK); look(-40, 25); });
        then(20, inWorld, () -> shot("kc_condor_pax3_3p_quarter"));
        then(5, inWorld, () -> look(90, 15));
        then(20, inWorld, () -> shot("kc_condor_pax3_3p_side"));
        // --- the Kestrel in transit (the player's report: the passenger in the wall on the way to orbit)
        then(5, inWorld, () -> onServer(p -> {
            p.stopRiding();
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.startRiding(ships[0], true);
            ships[0].launch(com.starhaven.space.Destination.surface(Planets.MOON));
        }));
        then(20, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.TRANSIT, () -> Minecraft.getInstance().setScreen(null));
        then(40, inWorld, () -> { Minecraft.getInstance().setScreen(null); seatCrew(K, 0); camera(CameraType.THIRD_PERSON_BACK); look(0, 15); });
        then(20, inWorld, () -> shot("kc_kestrel_transit_3p_back"));
        then(5, inWorld, () -> look(110, 18));
        then(20, inWorld, () -> shot("kc_kestrel_transit_3p_side"));
        then(5, inWorld, () -> look(-150, 20));
        then(20, inWorld, () -> shot("kc_kestrel_transit_3p_front_quarter"));
        then(5, inWorld, () -> { seatCrew(K, 1); camera(CameraType.FIRST_PERSON); look(15, 6); });
        then(20, inWorld, () -> shot("kc_kestrel_transit_passenger_fp"));
        then(5, inWorld, () -> { camera(CameraType.THIRD_PERSON_BACK); look(70, 15); });
        then(20, inWorld, () -> shot("kc_kestrel_transit_passenger_3p"));
        then(10, inWorld, () -> Minecraft.getInstance().stop());
    }

    /**
     * 0.6 vehicle cabins (marker {@code vehicle-seat-shots}): the camera player, suited, drives the Pathfinder Rover,
     * the Strider Exosuit and the Selkie Submersible (once parked on the pad, once submerged in a pool) and is shot in
     * third person from behind, the side, the front quarter and the front, plus a first-person look down at the legs:
     * the seated body must stay clear of the dash screens, side console, O2 rack and chin (check_occupants). Runs on
     * any world (it builds its own pad at 7000, 7000).
     */
    private void planVehicleSeatShots() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        int X = 7000, Z = 7000;
        int[] y0 = new int[1];
        net.minecraft.world.entity.Entity[] rides = new net.minecraft.world.entity.Entity[4];
        then(60, inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.overworld();
            l.setDayTime(5000);
            l.setWeatherParameters(20000, 0, false, false);
            for (int cx = -2; cx <= 4; cx++) for (int cz = -2; cz <= 2; cz++) l.getChunk((X >> 4) + cx, (Z >> 4) + cz);
            y0[0] = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, X, Z) + 1;
            var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            for (int dx = -10; dx <= 46; dx++) for (int dz = -12; dz <= 12; dz++) {
                var floor = Math.floorMod(dx + dz, 7) == 0 ? net.minecraft.world.level.block.Blocks.POLISHED_ANDESITE
                    : net.minecraft.world.level.block.Blocks.SMOOTH_STONE;
                l.setBlock(new BlockPos(X + dx, y0[0] - 1, Z + dz), floor.defaultBlockState(), 2);
                for (int dy = 0; dy < 20; dy++) l.setBlock(new BlockPos(X + dx, y0[0] + dy, Z + dz), air, 2);
            }
            // a clear pool for the submerged Selkie: 13 x 13, 7 deep, glass floor and walls under the pad
            for (int dx = 28; dx <= 42; dx++) for (int dz = -7; dz <= 7; dz++) for (int dy = -9; dy <= -1; dy++) {
                boolean wall = dx == 28 || dx == 42 || dz == -7 || dz == 7 || dy == -9;
                l.setBlock(new BlockPos(X + dx, y0[0] + dy, Z + dz), wall ? net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState()
                    : net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2);
            }
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            var rover = com.starhaven.registry.ModEntities.ROVER.create(l);
            rover.moveTo(X + 0.5, y0[0], Z + 0.5, 0, 0);
            l.addFreshEntity(rover);
            rover.setEnergy(rover.capacity() / 2);
            var exo = com.starhaven.registry.ModEntities.EXOSUIT.create(l);
            exo.moveTo(X + 10.5, y0[0], Z + 0.5, 0, 0);
            l.addFreshEntity(exo);
            exo.setEnergy(exo.capacity() / 2);
            var dry = com.starhaven.registry.ModEntities.SUBMERSIBLE.create(l);
            dry.moveTo(X + 20.5, y0[0], Z + 0.5, 0, 0);
            l.addFreshEntity(dry);
            dry.setEnergy(dry.capacity() / 2);
            var wet = com.starhaven.registry.ModEntities.SUBMERSIBLE.create(l);
            wet.moveTo(X + 35.5, y0[0] - 6, Z + 0.5, 0, 0);
            l.addFreshEntity(wet);
            wet.setEnergy(wet.capacity() / 2);
            rides[0] = rover;
            rides[1] = exo;
            rides[2] = dry;
            rides[3] = wet;
            target = new int[]{X + 18, Z - 12};
            targetDim = Level.OVERWORLD;
            p.teleportTo(l, X + 18.5, y0[0] + 6, Z - 12.5, 0, 20);
        }));
        then(80, () -> arrived() && chunksAround(), () -> { gui(false); camera(CameraType.FIRST_PERSON); });
        then(20, inWorld, () -> { gui(false); shot("vs_00_lineup"); });
        String[] names = {"rover", "exosuit", "submersible_parked", "submersible_submerged"};
        // vehicle centres relative to (X, y0, Z) as placed above; the noses point south (+z), the port side is +x
        double[][] at = {{0.5, 0, 0.5}, {10.5, 0, 0.5}, {20.5, 0, 0.5}, {35.5, -6, 0.5}};
        double[] seatUp = {com.starhaven.vehicle.VehicleSeats.ROVER_UP, com.starhaven.vehicle.VehicleSeats.EXOSUIT_UP,
            com.starhaven.vehicle.VehicleSeats.SUBMARINE_UP, com.starhaven.vehicle.VehicleSeats.SUBMARINE_UP};
        double[] seatFwd = {com.starhaven.vehicle.VehicleSeats.ROVER_FORWARD, com.starhaven.vehicle.VehicleSeats.EXOSUIT_FORWARD,
            com.starhaven.vehicle.VehicleSeats.SUBMARINE_FORWARD, com.starhaven.vehicle.VehicleSeats.SUBMARINE_FORWARD};
        // the client copy of vehicle k (client entity ids differ from the server's, so it is found by type and place)
        java.util.function.IntFunction<com.starhaven.vehicle.VehicleEntity> clientRide = k -> {
            var mc = Minecraft.getInstance();
            var c = new net.minecraft.world.phys.Vec3(X + at[k][0], y0[0] + at[k][1], Z + at[k][2]);
            var type = rides[k].getType();
            return mc.level.getEntitiesOfClass(com.starhaven.vehicle.VehicleEntity.class, new AABB(c, c).inflate(4),
                    e -> e.getType() == type).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(c))).orElse(null);
        };
        // --- 1. the camera player drives each vehicle: third person around the driver, and a first-person look down
        for (int i = 0; i < rides.length; i++) {
            int k = i;
            String n = "vs_" + (i + 1) + "_" + names[i];
            then(5, inWorld, () -> onServer(p -> {
                p.stopRiding();
                Starhaven.LOG.info("[clientshot] {}: server boards {} -> {}", n, rides[k].getType(), p.startRiding(rides[k], true));
            }));
            // the client links the rider too (as seatCrew does for the ships): the server's teleport into the seat can
            // arrive before the passenger packet, leaving the camera player standing in the cockpit
            then(30, inWorld, () -> {
                var mc = Minecraft.getInstance();
                var v = clientRide.apply(k);
                if (mc.player.getVehicle() != null && mc.player.getVehicle() != v) mc.player.stopRiding();
                boolean linked = v != null && (mc.player.getVehicle() == v || mc.player.startRiding(v, true));
                Starhaven.LOG.info("[clientshot] {}: client vehicle {} (server id {}), linked {}, riding {}", n,
                    v == null ? null : v.getId(), rides[k].getId(), linked, mc.player.getVehicle());
            });
            then(20, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() != null, () -> {
                var pl = Minecraft.getInstance().player;
                var v = pl.getVehicle();
                Starhaven.LOG.info("[clientshot] {}: driver at {} relative to the vehicle, body yaw {} (vehicle {})", n,
                    pl.position().subtract(v.position()), pl.yBodyRot, v.getYRot());
                camera(CameraType.THIRD_PERSON_BACK);
                look(0, 15);
            });
            then(20, inWorld, () -> shot(n + "_3p_back"));
            then(5, inWorld, () -> look(-100, 20));
            then(20, inWorld, () -> shot(n + "_3p_from_port"));
            then(5, inWorld, () -> look(100, 20));
            then(20, inWorld, () -> shot(n + "_3p_from_starboard"));
            then(5, inWorld, () -> { camera(CameraType.THIRD_PERSON_FRONT); look(0, 20); });
            then(20, inWorld, () -> shot(n + "_3p_front"));
            then(5, inWorld, () -> { camera(CameraType.FIRST_PERSON); look(0, 60); });
            then(20, inWorld, () -> shot(n + "_fp_down"));
        }
        // --- 2. a suited stand-in (client-only RemotePlayer, placed by the vehicle's own passenger code) in every seat,
        // the camera close by: port, starboard, front quarter from above, and straight down into the cabin
        then(5, inWorld, () -> onServer(p -> p.stopRiding()));
        then(20, inWorld, () -> {
            var mc = Minecraft.getInstance();
            mc.player.stopRiding();
            camera(CameraType.FIRST_PERSON);
            for (int k = 0; k < rides.length; k++) {
                var v = clientRide.apply(k);
                if (v == null) {
                    Starhaven.LOG.error("[clientshot] no client copy of {}", names[k]);
                    continue;
                }
                var r = new net.minecraft.client.player.RemotePlayer(mc.level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(("starhaven-driver-" + k).getBytes()), "Driver" + k));
                r.setId(-4300 - k);
                r.moveTo(v.getX(), v.getY(), v.getZ(), v.getYRot(), 0);
                r.setYHeadRot(v.getYRot());
                r.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
                r.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
                r.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
                r.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
                mc.level.addEntity(r);
                r.startRiding(v, true);
                STAND_INS.add(r);
            }
        });
        then(20, inWorld, ClientShots::logCrew);
        // camera EYE offsets from the seat surface (dx, dy, dz; the feet go 1.62 lower), level with the side windows
        double[][] views = {{2.8, 0.9, 0.2}, {-2.8, 0.9, 0.2}, {2.0, 1.5, 2.4}, {0.0, 1.1, 3.0}};
        String[] viewNames = {"port", "starboard", "front_quarter_high", "front"};
        for (int i = 0; i < rides.length; i++) {
            int k = i;
            for (int j = 0; j < views.length; j++) {
                double[] o = views[j];
                String n = "vs_" + (i + 1) + "_" + names[i] + "_seated_" + viewNames[j];
                then(5, inWorld, () -> onServer(p -> {
                    double sx = X + at[k][0], sy = y0[0] + at[k][1] + seatUp[k], sz = Z + at[k][2] + seatFwd[k];
                    viewFrom(p, sx + o[0], sy + o[1] - 1.62, sz + o[2], sx, sy + 0.45 - 1.62, sz + 0.1);
                }));
                then(25, inWorld, () -> shot(n));
            }
        }
        then(10, inWorld, () -> Minecraft.getInstance().stop());
    }

    /** Stage 5: riding a Skylark through the transit lane (the ship must be visible around you). */
    private void planTransitShots() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        SkylarkEntity[] ship = new SkylarkEntity[1];
        then(60, inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.overworld();
            int x = 4000, z = 4000;
            l.getChunk(x >> 4, z >> 4);
            int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) + 1;
            p.setGameMode(GameType.SURVIVAL);
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            SkylarkEntity s = com.starhaven.registry.ModEntities.SKYLARK.create(l);
            s.moveTo(x + 0.5, y, z + 0.5, 0, 0);
            l.addFreshEntity(s);
            s.setFuel(1000);
            s.putOxygen(s.oxygenCapacity());
            ship[0] = s;
            target = new int[]{x, z};
            targetDim = Level.OVERWORLD;
            p.teleportTo(l, x + 3.5, y, z + 0.5, 90, 0);
        }));
        then(60, () -> arrived() && chunksAround(), () -> onServer(p -> {
            p.startRiding(ship[0], true);
            net.minecraft.nbt.CompoundTag ref = new net.minecraft.nbt.CompoundTag();
            ref.putInt("ship", ship[0].getId());
            com.starhaven.space.Panels.act(p, com.starhaven.space.Panels.NAV, ref, "launch", com.starhaven.space.Destination.surface(Planets.MOON).encode());
        }));
        then(20, () -> Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && s.state() == SkylarkEntity.State.TRANSIT && chunksAround(), () -> {
            Minecraft.getInstance().setScreen(null);
            gui(true);
            camera(net.minecraft.client.CameraType.FIRST_PERSON);
        });
        then(30, inWorld, () -> shot("s5_transit_first_person"));
        then(5, inWorld, () -> camera(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        then(30, inWorld, () -> shot("s5_transit_third_person"));
        then(5, inWorld, () -> Minecraft.getInstance().stop());
    }

    /** Stage 5D: the Halcyon worlds in a real client (day and night, looking around and up). */
    private void planHalcyonShots() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        Object[][] scenes = {
            {"halcyon_viridia_day", Planets.VIRIDIA_KEY, 5000L, 30f, 5f}, {"halcyon_viridia_sky", Planets.VIRIDIA_KEY, 5000L, 120f, -40f},
            {"halcyon_viridia_night", Planets.VIRIDIA_KEY, 17000L, 60f, -10f},
            {"halcyon_neridia_day", Planets.NERIDIA_KEY, 5000L, 200f, 8f}, {"halcyon_neridia_dusk", Planets.NERIDIA_KEY, 12300L, -90f, 0f},
            {"halcyon_aetheris_day", Planets.AETHERIS_KEY, 5000L, 45f, 20f}, {"halcyon_aetheris_below", Planets.AETHERIS_KEY, 5000L, 0f, 50f},
            {"halcyon_vulkar_day", Planets.VULKAR_KEY, 5000L, 160f, 10f}, {"halcyon_vulkar_night", Planets.VULKAR_KEY, 17000L, 20f, 5f},
            {"halcyon_orbit", Planets.HALCYON_ORBIT_KEY, 5000L, 180f, 25f}, {"halcyon_orbit_b", Planets.HALCYON_ORBIT_KEY, 5000L, 0f, 25f}};
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, inWorld, () -> gui(false));
        for (Object[] sc : scenes) {
            @SuppressWarnings("unchecked") var dim = (net.minecraft.resources.ResourceKey<Level>) sc[1];
            then(5, inWorld, () -> {
                target = new int[]{0, 0};
                targetDim = dim;
                onServer(p -> {
                    p.server.overworld().setDayTime((long) sc[2]);
                    ServerLevel l = p.server.getLevel(dim);
                    l.getChunk(0, 0);
                    int top = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
                    int y = Planets.isOrbit(l) || top <= l.getMinBuildHeight() + 1 ? 120 : top + 3;
                    p.teleportTo(l, 0.5, y, 0.5, (float) sc[3], (float) sc[4]);
                });
            });
            then(120, () -> arrived() && chunksAround(), () -> {
                var pl = Minecraft.getInstance().player;
                pl.setYRot((float) sc[3]);
                pl.setXRot((float) sc[4]);
            });
            then(20, inWorld, () -> shot((String) sc[0]));
        }
        then(5, inWorld, () -> Minecraft.getInstance().stop());
    }

    /** Stage 5 Overworld sky: day, sunset, a full and a quarter moon, the Milky Way, and rain. */
    private void planEarthSky() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        var E = Level.OVERWORLD;
        Object[][] scenes = {
            {"sky_earth_day", 4000L, 0f, -35f, false}, {"sky_earth_sunset", 12300L, -90f, -6f, false},
            {"sky_earth_full_moon", 18000L, 90f, -60f, false}, {"sky_earth_quarter_moon", 2 * 24000L + 15500L, 90f, -40f, false},
            {"sky_earth_milky_way", 3 * 24000L + 18000L, 180f, -50f, false}, {"sky_earth_rain", 6000L, 0f, -30f, true},
            {"sky_earth_sun_morning", 1500L, -90f, -25f, false}, {"sky_earth_sun_noon", 5000L, -90f, -75f, false}};
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, inWorld, () -> gui(false));
        for (Object[] sc : scenes) {
            then(5, inWorld, () -> {
                target = new int[]{0, 0};
                targetDim = E;
                onServer(p -> {
                    p.server.overworld().setDayTime((long) sc[1]);
                    if ((boolean) sc[4]) p.server.overworld().setWeatherParameters(0, 6000, true, false);
                    else p.server.overworld().setWeatherParameters(6000, 0, false, false);
                    ServerLevel l = p.server.overworld();
                    int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0) + 4;
                    p.teleportTo(l, 0.5, y, 0.5, (float) sc[2], (float) sc[3]);
                });
            });
            then(80, () -> arrived() && chunksAround(), () -> {
                var pl = Minecraft.getInstance().player;
                pl.setYRot((float) sc[2]);
                pl.setXRot((float) sc[3]);
            });
            then(10, inWorld, () -> shot((String) sc[0]));
        }
        then(5, inWorld, () -> Minecraft.getInstance().stop());
    }

    private void planSky() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        var MOON = Planets.MOON_KEY;
        var MARS = Planets.MARS_KEY;
        List<SkyScene> scenes = List.of(
            new SkyScene("sky_moon_day_earth", MOON, 40, 40, 2, 3000, 52, -30),
            new SkyScene("sky_moon_day_horizon", MOON, 40, 40, 2, 3000, 45, -8),
            new SkyScene("sky_moon_night", MOON, 40, 40, 2, 16000, 52, -30),
            new SkyScene("sky_moon_galaxy", MOON, 40, 40, 2, 16000, 150, -55),
            new SkyScene("sky_moon_eclipse", MOON, 40, 40, 2, 4 * 24000 + 9500, 52, -38),
            new SkyScene("sky_mars_sunrise", MARS, 0, 0, 3, 23350, -90, -4),
            new SkyScene("sky_mars_meteor_shower", MARS, 0, 0, 3, 5 * 24000 + 17800, 100, -45),
            new SkyScene("sky_mars_aurora", MARS, 0, 0, 3, auroraDay() * 24000L + 16500, 180, -12),
            new SkyScene("sky_mars_midday", MARS, 0, 0, 3, 5000, 0, -8),
            new SkyScene("sky_mars_sunset", MARS, 0, 0, 3, 12350, 90, -4),
            new SkyScene("sky_mars_night", MARS, 0, 0, 3, 17200, 10, -38),
            new SkyScene("sky_earth_orbit_down", Planets.EARTH_ORBIT_KEY, 0, 0, 106, 4000, 180, 12),
            new SkyScene("sky_earth_orbit_horizon", Planets.EARTH_ORBIT_KEY, 0, 0, 106, 4000, 160, 2),
            new SkyScene("sky_earth_orbit_night", Planets.EARTH_ORBIT_KEY, 0, 0, 106, 16000, 180, 20),
            new SkyScene("sky_lunar_orbit_earth", Planets.LUNAR_ORBIT_KEY, 0, 0, 100, 4000, -20, -10),
            new SkyScene("sky_lunar_orbit_down", Planets.LUNAR_ORBIT_KEY, 0, 0, 100, 4000, 210, 8),
            new SkyScene("sky_mars_orbit_down", Planets.MARS_ORBIT_KEY, 0, 0, 100, 4000, 180, 8),
            new SkyScene("sky_mars_orbit_giant", Planets.MARS_ORBIT_KEY, 0, 0, 100, 4000, 130, -20));
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, inWorld, () -> gui(false));
        for (SkyScene sc : scenes) {
            then(5, inWorld, () -> {
                target = new int[]{sc.x(), sc.z()};
                targetDim = sc.dim();
                onServer(p -> {
                    p.server.overworld().setDayTime(sc.time());
                    ServerLevel l = p.server.getLevel(sc.dim());
                    l.getChunk(sc.x() >> 4, sc.z() >> 4);
                    boolean orbit = Planets.isOrbit(l);
                    int y = orbit ? sc.up() : l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, sc.x(), sc.z()) + sc.up();
                    p.teleportTo(l, sc.x() + 0.5, y, sc.z() + 0.5, sc.yaw(), sc.pitch());
                });
            });
            then(60, () -> arrived() && chunksAround(), () -> {
                var pl = Minecraft.getInstance().player;
                pl.setYRot(sc.yaw());
                pl.setXRot(sc.pitch());
            });
            then(10, inWorld, () -> shot(sc.name()));
        }
        // views out of an observation dome: built in Earth orbit, on the Moon and on Mars, then seen from inside
        int[][] domes = new int[3][];
        then(5, inWorld, () -> onServer(p -> {
            Object[][] where = {{Planets.EARTH_ORBIT_KEY, 40, -40}, {Planets.MOON_KEY, 70, 70}, {Planets.MARS_KEY, 30, 30}};
            for (int i = 0; i < 3; i++) {
                @SuppressWarnings("unchecked") var key = (net.minecraft.resources.ResourceKey<Level>) where[i][0];
                ServerLevel l = p.server.getLevel(key);
                int x = (int) where[i][1], z = (int) where[i][2];
                l.getChunk(x >> 4, z >> 4);
                int y = Planets.isOrbit(l) ? 100 : l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x + 4, z + 4) + 1;
                for (int dx = -1; dx <= 9; dx++) for (int dz = -1; dz <= 9; dz++) for (int dy = 0; dy <= 7; dy++) {
                    l.setBlock(new BlockPos(x + dx, y + dy, z + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }
                var m = com.starhaven.habitat.HabitatBuilder.buildFree(l, com.starhaven.habitat.ModuleType.OBSERVATION, 0, new BlockPos(x, y, z));
                domes[i] = new int[]{x + 4, y + 1, z + 4};
                Starhaven.LOG.info("[clientshot] observation dome {} at {}", key.location(), m == null ? "FAILED" : m.min);
            }
        }));
        record Obs(String name, net.minecraft.resources.ResourceKey<Level> dim, int dome, long time, float yaw, float pitch) {}
        for (Obs o : List.of(new Obs("obs_earth_orbit_dome", Planets.EARTH_ORBIT_KEY, 0, 4000, 180, 18),
                             new Obs("obs_moon_dome_earth", MOON, 1, 16000, 52, -30),
                             new Obs("obs_moon_dome_day", MOON, 1, 3000, 52, -20),
                             new Obs("obs_mars_dome_sunset", MARS, 2, 12350, 90, -8))) {
            then(5, inWorld, () -> {
                int[] d = domes[o.dome()];
                if (d == null) return;
                target = new int[]{d[0], d[2]};
                targetDim = o.dim();
                onServer(p -> {
                    p.setGameMode(GameType.SPECTATOR);
                    p.server.overworld().setDayTime(o.time());
                    p.teleportTo(p.server.getLevel(o.dim()), d[0] + 0.5, d[1] + 0.2, d[2] + 0.5, o.yaw(), o.pitch());
                });
            });
            then(60, () -> arrived() && chunksAround(), () -> {
                var pl = Minecraft.getInstance().player;
                pl.setYRot(o.yaw());
                pl.setXRot(o.pitch());
            });
            then(10, inWorld, () -> shot(o.name()));
        }
        // freshly generated Mars terrain (far from the old save): each region from above, morning light
        java.util.Map<String, int[]> fresh = new java.util.TreeMap<>();
        then(5, inWorld, () -> onServer(p -> {
            ServerLevel m = p.server.getLevel(Planets.MARS_KEY);
            fresh.putAll(regionsAround(m, 6000, 6000));
            Starhaven.LOG.info("[clientshot] fresh Mars regions: {}", fresh);
        }));
        String[] regionNames = {"mars_plains", "mars_canyons", "mars_highlands", "mars_polar", "mars_volcanic", "mars_dust_basin"};
        for (String n : regionNames) {
            // generate the spot on the server first (a small ticket), then move the camera there
            then(5, inWorld, () -> onServer(p -> {
                int[] at = fresh.get(n);
                if (at == null) return;
                ServerLevel m = p.server.getLevel(Planets.MARS_KEY);
                var c = new net.minecraft.world.level.ChunkPos(new BlockPos(at[0] - 40, 0, at[1] - 40));
                m.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.FORCED, c, 3, c);
            }));
            then(20, () -> {
                int[] at = fresh.get(n);
                var server = Minecraft.getInstance().getSingleplayerServer();
                if (at == null || server == null) return true;
                ServerLevel m = server.getLevel(Planets.MARS_KEY);
                int cx = (at[0] - 40) >> 4, cz = (at[1] - 40) >> 4;
                for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) if (m.getChunkSource().getChunkNow(cx + dx, cz + dz) == null) return false;
                return true;
            }, () -> {});
            then(5, inWorld, () -> {
                int[] at = fresh.get(n);
                if (at == null) return;
                target = new int[]{at[0] - 40, at[1] - 40};
                targetDim = Planets.MARS_KEY;
                onServer(p -> {
                    p.setGameMode(GameType.SPECTATOR);
                    p.server.overworld().setDayTime(2500);
                    ServerLevel m = p.server.getLevel(Planets.MARS_KEY);
                    m.getChunk((at[0] - 40) >> 4, (at[1] - 40) >> 4);
                    int y = m.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at[0] - 40, at[1] - 40);
                    p.teleportTo(m, at[0] - 40 + 0.5, y + 28, at[1] - 40 + 0.5, -45, 20);
                });
            });
            then(80, () -> arrived() && chunksAround(), () -> {
                var pl = Minecraft.getInstance().player;
                pl.setYRot(-45);
                pl.setXRot(20);
            });
            then(10, inWorld, () -> shot("terrain_" + n.substring(5)));
        }
        // HUD at every GUI scale: in a rover on Mars at night (cold, radiation), a storm warning, oxygen and a hint
        then(5, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (Item item : List.of(ModItems.RESOURCE_DETECTOR, ModItems.PDA, ModItems.SURVEY_BEACON, ModItems.FUEL_CANISTER)) p.getInventory().add(new ItemStack(item));
            ItemStack tank = new ItemStack(ModItems.OXYGEN_TANK);
            Oxygen.setStored(tank, Oxygen.capacity(tank) / 2);
            p.getInventory().add(tank);
            p.server.overworld().setDayTime(17000);
            ServerLevel m = p.server.getLevel(Planets.MARS_KEY);
            int y = m.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 3, 3);
            var rover = com.starhaven.registry.ModEntities.ROVER.create(m);
            rover.moveTo(3.5, y, 3.5, 30, 0);
            m.addFreshEntity(rover);
            rover.setEnergy(rover.capacity() * 2 / 3);
            p.teleportTo(m, 3.5, y + 1, 6.5, 30, 0);
            p.startRiding(rover, true);
            com.starhaven.mars.MarsWeather.get(m).enter(m, com.starhaven.mars.MarsWeather.Phase.WARNING);
        }));
        then(80, inWorld, () -> { gui(true); camera(CameraType.FIRST_PERSON); });
        for (int scale = 1; scale <= 4; scale++) {
            int sc = scale;
            then(10, inWorld, () -> {
                Minecraft mc = Minecraft.getInstance();
                mc.options.guiScale().set(sc);
                mc.resizeDisplay();
            });
            then(20, inWorld, () -> shot("hud_scale" + sc));
        }
        then(5, inWorld, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
        });
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    private static final class ResourceKeyLevelMoon {
        static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> MOON = Planets.MOON_KEY;
    }

    /** A position inside the station's first room (from the Stage 2 self-test's expectations). */
    private static BlockPos roomLocal(int x, int y, int z) {
        java.util.Properties p = new java.util.Properties();
        try (var r = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("selftest-expect-stage2.properties"))) {
            p.load(r);
        } catch (java.io.IOException e) {
            return BlockPos.ZERO;
        }
        String[] a = p.getProperty("roomMin").split(",\\s*");
        BlockPos min = new BlockPos(Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim()));
        var server = Minecraft.getInstance().getSingleplayerServer();
        var m = com.starhaven.habitat.HabitatManager.get(server.getLevel(Planets.EARTH_ORBIT_KEY)).moduleAt(min);
        return m == null ? min.offset(x, y, z) : com.starhaven.habitat.ModuleLayout.toWorld(m.type, m.rotation, m.min, x, y, z);
    }
}
