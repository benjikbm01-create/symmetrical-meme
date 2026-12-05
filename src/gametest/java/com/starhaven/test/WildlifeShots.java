package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.client.wildlife.DiscoveryLogScreen;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.HalcyonSpecies;
import com.starhaven.creature.Species;
import com.starhaven.creature.Wildlife;
import com.starhaven.discovery.Discoveries;
import com.starhaven.elysian.ElysianBlocks;
import com.starhaven.elysian.ElysianItems;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.nyx.NyxSpecies;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.obsidian.ObsidianPlanets;
import com.starhaven.wildlife.AlienSapling;
import com.starhaven.wildlife.DiscoveryLog;
import com.starhaven.wildlife.GalleyBlockEntity;
import com.starhaven.wildlife.WildBlocks;
import com.starhaven.wildlife.WildItems;
import com.starhaven.wildlife.WildPotions;
import com.starhaven.wildlife.WildlifeSpecies;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 7F real-client screenshots ({@code wildlife-shots} marker in build/wildlifeshots, {@code ./gradlew
 * runWildlifeShots} under Xvfb on a copy of the creature-check world in saves/wildlife; dev only). Builds an alien farm
 * in the Overworld (crops on farmland, alien flowers and glowing plants on grass, trees grown from the new saplings, a
 * Galley) and shoots it by day and by night; the Galley screen cooking a stew; the new foods and potions in the
 * inventory; the Discovery Log (lifeforms, the completionist view, plants); and the hunters and a defending herd on
 * their own worlds (the harness places the animals, AI off, in their fighting pose). Saves screenshots/wl_*.png.
 */
public final class WildlifeShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("wildlife-shots"));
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
            Starhaven.LOG.error("[wildlifeshot] giving up after 25 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 3000) {
                Starhaven.LOG.error("[wildlifeshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[wildlifeshot] step failed", t);
        }
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = mc().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = mc();
        Screenshot.grab(mc.gameDirectory, "wl_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[wildlifeshot] {} -> {}", name, msg.getString()));
    }

    private static boolean inWorld() {
        Minecraft mc = mc();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean inDim(ResourceKey<Level> key) {
        return inWorld() && mc().level.dimension().equals(key) && mc().player.position().y > -60;
    }

    private static void fill(ServerLevel l, BlockPos a, BlockPos b, BlockState s) {
        for (BlockPos p : BlockPos.betweenClosed(a, b)) l.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    // ------------------------------------------------------------------ the Overworld farm

    /** Where the farm stands: the surface near (300, 300), levelled. */
    static volatile BlockPos FARM = new BlockPos(300, 100, 300);

    private static void buildFarm(ServerPlayer p) {
        ServerLevel l = p.server.overworld();
        p.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server);
        p.server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.server);
        p.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
        l.setWeatherParameters(6000, 0, false, false);
        l.getChunk(300 >> 4, 300 >> 4);
        int y = Math.max(64, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 300, 300));
        BlockPos o = new BlockPos(300, y, 300);
        FARM = o;
        // a levelled grass plot (32 x 24), dirt under it, air over it
        fill(l, o.offset(-16, -4, -12), o.offset(16, -2, 12), Blocks.DIRT.defaultBlockState());
        fill(l, o.offset(-16, -1, -12), o.offset(16, -1, 12), Blocks.GRASS_BLOCK.defaultBlockState());
        fill(l, o.offset(-16, 0, -12), o.offset(16, 30, 12), Blocks.AIR.defaultBlockState());
        // crop rows on farmland with a water channel between them
        Block[] crops = {HalcyonBlocks.SUNPOD_CROP, HalcyonBlocks.THREADLEAF_CROP, ElysianBlocks.VITALIS_CROP, ElysianBlocks.SWEETGLOW_CROP,
            ElysianBlocks.GOSSAMER_CROP};
        for (int r = 0; r < crops.length; r++) {
            int z = -10 + r * 2;
            for (int x = -14; x <= -4; x++) {
                l.setBlock(o.offset(x, -1, z), Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
                CropBlock c = (CropBlock) crops[r];
                l.setBlock(o.offset(x, 0, z), c.getStateForAge(c.getMaxAge()), 2);
            }
            if (r < crops.length - 1) for (int x = -14; x <= -4; x++) l.setBlock(o.offset(x, -1, z + 1), Blocks.WATER.defaultBlockState(), 2);
        }
        // flower beds: the alien plants on ordinary grass
        Block[] flowers = {ElysianBlocks.SKYBLOSSOM, ElysianBlocks.AURORA_LILY, HalcyonBlocks.GLOWFROND, ElysianBlocks.LUMEN_FERN,
            NyxBlocks.SHADEBLOOM, NyxBlocks.DUSKFERN, ElysianBlocks.PRISM_GRASS, HalcyonBlocks.SPOREBELL, NyxBlocks.VOIDBLOOM,
            ElysianBlocks.GOSSAMER_PUFF, ObsidianBlocks.STATIC_BLOOM, NyxBlocks.GLIMMERSHROOM, ElysianBlocks.ZEPHYR_GRASS, ObsidianBlocks.STORM_GRASS};
        RandomSource r = RandomSource.create(42);
        for (int i = 0; i < 70; i++) {
            BlockPos at = o.offset(-14 + r.nextInt(12), 0, 1 + r.nextInt(10));
            if (l.getBlockState(at).isAir()) l.setBlock(at, flowers[r.nextInt(flowers.length)].defaultBlockState(), 2);
        }
        // a fire-loving corner by a campfire, and a frost corner by snow
        l.setBlock(o.offset(-2, -1, 9), Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
        for (int i = 0; i < 4; i++) l.setBlock(o.offset(-3 + i % 2, 0, 8 + i / 2), (i % 2 == 0 ? HalcyonBlocks.EMBERBLOOM : ObsidianBlocks.PYRE_CAP).defaultBlockState(), 2);
        // trees grown from the new saplings (the real growth code), along the back
        Block[] saplings = {WildBlocks.PARASOL_SPROUT, WildBlocks.CLOUDWOOD_SAPLING, WildBlocks.SPIRALPALM_SPROUT, WildBlocks.GLOWWOOD_SAPLING,
            WildBlocks.GLOOMWOOD_SAPLING, WildBlocks.LUMICAP_SPORE};
        for (int i = 0; i < saplings.length; i++) {
            BlockPos at = o.offset(1 + i * 3 - (i > 2 ? 0 : 0), 0, -9 + (i % 2) * 2);
            l.setBlock(at, saplings[i].defaultBlockState(), 2);
            ((AlienSapling) saplings[i]).growTree(l, at, l.getBlockState(at), r);
        }
        // young saplings in a nursery row
        for (int i = 0; i < saplings.length; i++) l.setBlock(o.offset(2 + i * 2, 0, 3), saplings[i].defaultBlockState(), 2);
        // the Galley under a little roof, with lamps
        BlockPos g = o.offset(6, 0, 8);
        l.setBlock(g, WildBlocks.GALLEY.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 3);
        l.setBlock(g.east(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 2);
        l.setBlock(g.west(), Blocks.BARREL.defaultBlockState(), 2);
        for (int x = -1; x <= 1; x++) l.setBlock(g.offset(x, 3, 0), Blocks.SPRUCE_SLAB.defaultBlockState(), 2);
        l.setBlock(g.offset(-2, 0, 0), Blocks.LANTERN.defaultBlockState(), 2);
        for (int x = -15; x <= 15; x += 6) l.setBlock(o.offset(x, 0, 12), Blocks.TORCH.defaultBlockState(), 2);
        for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(o).inflate(40))) e.discard();
        Starhaven.LOG.info("[wildlifeshot] farm built at {}", o);
    }

    private static void camera(ServerPlayer p, ResourceKey<Level> dim, double x, double y, double z, float yaw, float pitch) {
        ServerLevel l = p.server.getLevel(dim);
        p.setGameMode(GameType.SPECTATOR);
        p.teleportTo(l, x, y, z, yaw, pitch);
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60 * 10, 0, false, false));
    }

    // ------------------------------------------------------------------ creatures on their worlds

    /** A pad of {@code ground} at the surface near (x, z) of a world; returns the standing position on it. */
    private static BlockPos pad(ServerLevel l, int x, int z, BlockState ground) {
        l.getChunk(x >> 4, z >> 4);
        int y = Math.max(l.getMinBuildHeight() + 10, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
        BlockPos o = new BlockPos(x, y, z);
        fill(l, o.offset(-6, -2, -6), o.offset(6, -1, 6), ground);
        fill(l, o.offset(-6, 0, -6), o.offset(6, 6, 6), Blocks.AIR.defaultBlockState());
        return o;
    }

    private static Mob pose(ServerLevel l, Species sp, double x, double y, double z, float yaw, boolean fighting) {
        Mob m = Creatures.type(sp).create(l);
        m.moveTo(x, y, z, yaw, 0);
        m.setYHeadRot(yaw);
        m.setNoAi(true);
        m.setPersistenceRequired();
        l.addFreshEntity(m);
        if (fighting && m instanceof Wildlife w) w.setDisplay(100);
        return m;
    }

    private void creatureScene(String name, ResourceKey<Level> dim, int x, int z, BlockState ground, Species sp, int count, boolean fighting,
                               float time) {
        BlockPos[] at = new BlockPos[1];
        then(5, WildlifeShots::inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(dim);
            p.server.overworld().setDayTime((long) time);
            at[0] = pad(l, x, z, ground);
            for (var e : l.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(at[0]).inflate(24), e -> e instanceof Wildlife)) e.discard();
            for (int i = 0; i < count; i++) {
                pose(l, sp, at[0].getX() + 0.5 + i * 1.8 - (count - 1) * 0.9, at[0].getY(), at[0].getZ() + 0.5 + (i % 2) * 1.2, 180, fighting);
            }
            double back = 3.2 + sp.width() * 2.2 + count * 0.6;
            camera(p, dim, at[0].getX() + 0.5 + back * 0.55, at[0].getY() + 1.3 + sp.height() * 0.6, at[0].getZ() + 0.5 - back * 0.83, 33, 16);
        }));
        then(120, () -> inDim(dim), () -> shot(name));
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(40, WildlifeShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.CREATIVE);
            buildFarm(p);
        }));
        // the farm by day and by night
        then(20, WildlifeShots::inWorld, () -> onServer(p -> {
            p.server.overworld().setDayTime(5000);
            camera(p, Level.OVERWORLD, FARM.getX() + 12.5, FARM.getY() + 7, FARM.getZ() + 15.5, 150, 22);
        }));
        then(120, () -> inDim(Level.OVERWORLD), () -> shot("farm_day"));
        then(5, WildlifeShots::inWorld, () -> onServer(p -> camera(p, Level.OVERWORLD, FARM.getX() - 6.5, FARM.getY() + 2.2, FARM.getZ() + 13.5, 200, 18)));
        then(60, () -> inDim(Level.OVERWORLD), () -> shot("farm_flowers"));
        then(5, WildlifeShots::inWorld, () -> onServer(p -> {
            p.removeEffect(MobEffects.NIGHT_VISION);
            p.server.overworld().setDayTime(18000);
            p.setGameMode(GameType.SPECTATOR);
            p.teleportTo(p.server.overworld(), FARM.getX() + 12.5, FARM.getY() + 7, FARM.getZ() + 15.5, 150, 22);
        }));
        then(80, () -> inDim(Level.OVERWORLD), () -> shot("farm_night"));
        // the galley cooking a stew, its screen
        then(5, WildlifeShots::inWorld, () -> onServer(p -> {
            p.server.overworld().setDayTime(5000);
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            BlockPos g = FARM.offset(6, 0, 8);
            p.teleportTo(p.server.overworld(), g.getX() + 0.5, g.getY(), g.getZ() - 1.5, 0, 20);
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(WildItems.RAW_GRAZER_MEAT, 7));
            p.getInventory().add(new ItemStack(HalcyonItems.SUNPOD, 12));
            p.getInventory().add(new ItemStack(Items.CARROT, 9));
            p.getInventory().add(new ItemStack(Items.BOWL, 6));
            p.getInventory().add(new ItemStack(WildItems.RAW_ALIEN_FILLET, 5));
            p.getInventory().add(new ItemStack(ElysianItems.SEAGRAPE, 8));
            if (p.serverLevel().getBlockEntity(g) instanceof GalleyBlockEntity be) {
                be.items().setItem(0, new ItemStack(WildItems.GRAZER_STEAK, 3));
                be.items().setItem(1, new ItemStack(HalcyonItems.SUNPOD, 3));
                be.items().setItem(2, new ItemStack(Items.POTATO, 3));
                be.items().setItem(GalleyBlockEntity.SLOT_BOWL, new ItemStack(Items.BOWL, 3));
                be.items().setItem(GalleyBlockEntity.SLOT_OUT, new ItemStack(WildItems.GRAZER_STEW));
                p.openMenu(be);
            }
        }));
        then(50, () -> mc().screen instanceof com.starhaven.client.wildlife.GalleyScreen, () -> shot("galley_screen"));
        then(5, () -> true, () -> {
            if (mc().screen instanceof com.starhaven.client.wildlife.GalleyScreen s) s.show("frontier_chili");
        });
        then(10, () -> true, () -> shot("galley_screen_chili"));
        // the foods and potions in the inventory
        then(5, () -> true, () -> {
            mc().player.closeContainer();
            onServer(p -> {
                p.getInventory().clearContent();
                for (Item i : WildItems.FOODS) p.getInventory().add(new ItemStack(i, i.getDefaultMaxStackSize() > 1 ? 8 : 1));
                for (Item i : List.of(WildItems.BUOYANT_GEL, WildItems.EMBER_GLAND, WildItems.SHIMMER_SCALE, WildItems.DELVER_CLAW, WildItems.PREDATOR_FANG)) {
                    p.getInventory().add(new ItemStack(i, 4));
                }
                for (var pot : List.of(WildPotions.SKYSTRIDE, WildPotions.TIDECURRENT, WildPotions.DELVING, WildPotions.QUILLGUARD,
                    WildPotions.RADIATION_WARD, WildPotions.HUSHED)) {
                    p.getInventory().add(PotionContents.createItemStack(Items.POTION, pot));
                }
                p.getInventory().add(PotionContents.createItemStack(Items.SPLASH_POTION, WildPotions.SKYSTRIDE));
                for (Item i : WildItems.SAPLINGS) p.getInventory().add(new ItemStack(i, 2));
                p.getInventory().add(new ItemStack(WildItems.GALLEY));
            });
        });
        then(20, WildlifeShots::inWorld, () -> mc().setScreen(new InventoryScreen(mc().player)));
        then(20, () -> mc().screen instanceof InventoryScreen, () -> shot("foods_potions"));
        // the discovery log
        then(5, () -> true, () -> {
            mc().setScreen(null);
            onServer(p -> {
                for (Species sp : CreatureSpecies.ALL_WORLDS) {
                    String w = sp.planet();
                    if (w.equals("viridia") || w.equals("aurora") || w.equals("europa") || w.equals("noctis") || w.equals("infernum")) {
                        Discoveries.unlock(p, sp.discoveryId());
                    } else if (w.equals("neridia") || w.equals("umbra") || w.equals("pelagia")) {
                        Discoveries.unlock(p, DiscoveryLog.seenId(sp));
                    }
                }
                int n = 0;
                for (Item i : DiscoveryLog.plantItems().keySet()) if (n++ % 2 == 0) Discoveries.unlock(p, DiscoveryLog.foundId(i));
                for (String id : List.of("landform_mars_hoodoos", "landform_moon_lava_tube", "landform_vulkar_basalt_columns", "lunar_regolith",
                    "ilmenite", "hematite", "visited_moon", "visited_mars", "visited_viridia", "visited_aurora", "visited_noctis")) Discoveries.unlock(p, id);
            });
        });
        then(30, WildlifeShots::inWorld, () -> {
            var s = new DiscoveryLogScreen(null);
            mc().setScreen(s);
            s.show(DiscoveryLog.Category.CREATURES, false, "scorchback");
        });
        then(20, () -> mc().screen instanceof DiscoveryLogScreen, () -> shot("log_lifeforms"));
        then(5, () -> true, () -> ((DiscoveryLogScreen) mc().screen).show(DiscoveryLog.Category.CREATURES, true, "thornmaw"));
        then(15, () -> true, () -> shot("log_lifeforms_all"));
        then(5, () -> true, () -> ((DiscoveryLogScreen) mc().screen).show(DiscoveryLog.Category.PLANTS, false, "gloomwood_sapling"));
        then(15, () -> true, () -> shot("log_plants"));
        then(5, () -> true, () -> ((DiscoveryLogScreen) mc().screen).show(DiscoveryLog.Category.GEOLOGY, true, "landform_mars_hoodoos"));
        then(15, () -> true, () -> shot("log_geology"));
        then(5, () -> true, () -> mc().setScreen(null));
        // the hunters and a defending herd, on their own worlds
        creatureScene("scorchback", ObsidianPlanets.INFERNUM_KEY, 40, 40, ObsidianBlocks.INFERNUM_BASALT.defaultBlockState(),
            WildlifeSpecies.SCORCHBACK, 2, true, 6000);
        creatureScene("riftcrawler", Planets.UMBRA_KEY, 40, 40, NyxBlocks.UMBRA_STONE.defaultBlockState(), WildlifeSpecies.RIFTCRAWLER, 1, true, 6000);
        creatureScene("riftcrawler_idle", Planets.UMBRA_KEY, 80, 40, NyxBlocks.UMBRA_STONE.defaultBlockState(), WildlifeSpecies.RIFTCRAWLER, 1, false, 6000);
        creatureScene("gloomstalker_hunting", Planets.NOCTIS_KEY, 40, 40, NyxBlocks.NOCTIS_MOSS.defaultBlockState(), NyxSpecies.GLOOMSTALKER, 1, true, 18000);
        creatureScene("mossback_herd_defends", Planets.VIRIDIA_KEY, 40, 40, HalcyonBlocks.VIRIDIA_SOIL.defaultBlockState(), HalcyonSpecies.MOSSBACK, 3, true, 6000);
        creatureScene("slag_beetle_warning", ObsidianPlanets.INFERNUM_KEY, 80, 80, ObsidianBlocks.INFERNUM_BASALT.defaultBlockState(),
            com.starhaven.obsidian.ObsidianSpecies.SLAG_BEETLE, 2, true, 6000);
        then(20, () -> true, () -> {
            Starhaven.LOG.info("[wildlifeshot] done");
            mc().stop();
        });
    }
}
