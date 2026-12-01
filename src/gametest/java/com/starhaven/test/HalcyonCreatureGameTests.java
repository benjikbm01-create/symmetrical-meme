package com.starhaven.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.creature.AquaticCreature;
import com.starhaven.creature.CreatureSounds;
import com.starhaven.creature.CreatureSpawning;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.FlyingCreature;
import com.starhaven.creature.HalcyonSpecies;
import com.starhaven.creature.LandCreature;
import com.starhaven.creature.Species;
import com.starhaven.creature.Wildlife;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.item.ScannerItem;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stage 5E: the Halcyon system's wildlife. Registration (per medium: water, ground, air placement; spawner lists;
 * discoveries; PDA text; every species wired to the creature sound kit), spawn rules per world built from blocks (the
 * GameTest server has only the overworld), density caps, the scanner on a land animal, hiding and burrowing, a land
 * animal walking back into its band, and an Aetheris flier that is pushed out over the void and never sinks into it.
 */
public final class HalcyonCreatureGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void fill(ServerLevel l, BlockPos lo, BlockPos hi, BlockState s) {
        for (BlockPos p : BlockPos.betweenClosed(lo, hi)) l.setBlock(p, s, 2);
    }

    /** A chunk ticket of our own: other tests' forced-chunk flags (set and cleared per test plot) cannot drop it. */
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> AREA =
        net.minecraft.server.level.TicketType.create("starhaven_creature_test", java.util.Comparator.comparingLong(
            net.minecraft.world.level.ChunkPos::toLong));

    /**
     * The GameTest server only entity-ticks the chunks its test plots force; a test whose animal travels into the next
     * chunks keeps that area ticking with its own tickets (and removes them at the end).
     */
    private static List<net.minecraft.world.level.ChunkPos> forceArea(ServerLevel l, BlockPos lo, BlockPos hi) {
        List<net.minecraft.world.level.ChunkPos> out = new ArrayList<>();
        for (int cx = lo.getX() >> 4; cx <= hi.getX() >> 4; cx++) {
            for (int cz = lo.getZ() >> 4; cz <= hi.getZ() >> 4; cz++) {
                var c = new net.minecraft.world.level.ChunkPos(cx, cz);
                l.getChunkSource().addRegionTicket(AREA, c, 2, c);
                out.add(c);
            }
        }
        return out;
    }

    private static void release(ServerLevel l, List<net.minecraft.world.level.ChunkPos> chunks) {
        for (var c : chunks) l.getChunkSource().removeRegionTicket(AREA, c, 2, c);
    }

    private static <T extends Mob> T spawn(ServerLevel l, EntityType<T> type, double x, double y, double z, boolean ai) {
        T c = type.create(l);
        c.moveTo(x, y, z, 0, 0);
        c.setNoAi(!ai);
        // vanilla despawns wildlife far from the nearest player (another test's mock player may be the nearest one);
        // persistence only stops that and the save rule — the AI is the same
        if (ai) c.setPersistenceRequired();
        l.addFreshEntity(c);
        return c;
    }

    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "halcyon-test"), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), ClientInformation.createDefault()) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        return p;
    }

    private static boolean allows(Species sp, ServerLevel l, BlockPos p) {
        return CreatureSpawning.habitatAllows(sp, l, p);
    }

    /** The registered creature kit event a species sound resolves to, or null if it fell back to vanilla. */
    private static String kitEvent(Species.Sound s) {
        SoundEvent e = CreatureSounds.resolve(s);
        if (e == null) return null;
        var key = BuiltInRegistries.SOUND_EVENT.getKey(e);
        return key != null && key.getNamespace().equals(Starhaven.MOD_ID) ? key.getPath() : null;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void halcyonSpeciesAreRegistered(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        JsonObject lang;
        try (var in = HalcyonCreatureGameTests.class.getResourceAsStream("/assets/starhaven/lang/en_us.json")) {
            lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new GameTestAssertException("en_us.json: " + e);
        }
        check(HalcyonSpecies.ALL.size() == 12, "twelve Halcyon species");
        StringBuilder report = new StringBuilder();
        int wired = 0;
        for (Species sp : HalcyonSpecies.ALL) {
            EntityType<?> type = Creatures.type(sp);
            check(BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(Starhaven.id(sp.id())), sp.id() + " registered under its id");
            check(DefaultAttributes.hasSupplier(type), sp.id() + " has attributes");
            SpawnPlacementType want = switch (sp.medium()) {
                case WATER -> SpawnPlacementTypes.IN_WATER;
                case LAND -> SpawnPlacementTypes.ON_GROUND;
                case AIR -> SpawnPlacementTypes.NO_RESTRICTIONS;
            };
            check(SpawnPlacements.getPlacementType(type) == want, sp.id() + " placement " + want);
            check(type.getCategory() == sp.category() && type.getCategory() != MobCategory.MISC
                && type.getCategory() != MobCategory.MONSTER, sp.id() + " category " + type.getCategory());
            check(!sp.planet().equals("europa") && List.of("viridia", "neridia", "aetheris", "vulkar").contains(sp.planet()),
                sp.id() + " files under a Halcyon world");
            Discovery d = Discoveries.byId(sp.discoveryId()).orElse(null);
            check(d != null && d.isCreature() && d.where().equals(sp.planet()), sp.id() + " has a creature discovery on " + sp.planet());
            for (String key : List.of("entity.starhaven." + sp.id(), "discovery.starhaven." + sp.discoveryId(),
                "discovery.starhaven." + sp.discoveryId() + ".text")) {
                check(lang.has(key), "lang key " + key);
            }
            check(lang.get("discovery.starhaven." + sp.discoveryId() + ".text").getAsString().split("\n").length == 4,
                sp.id() + ": four PDA lines");
            boolean listed = false;
            for (var key : sp.biomes()) {
                listed |= biomes.getOrThrow(key).getMobSettings().getMobs(sp.category()).unwrap().stream().anyMatch(s -> s.type == type);
            }
            check(listed, sp.id() + " is in its biomes' spawner lists");
            Mob c = (Mob) type.create(h.getLevel());
            Class<?> base = switch (sp.medium()) {
                case WATER -> AquaticCreature.class;
                case LAND -> LandCreature.class;
                case AIR -> FlyingCreature.class;
            };
            check(base.isInstance(c) && ((Wildlife) c).species() == sp, sp.id() + " creates a " + base.getSimpleName());
            check(!c.shouldBeSaved(), sp.id() + ": not written to disk unless persistent");
            c.setPersistenceRequired();
            check(c.shouldBeSaved(), sp.id() + ": a name-tagged animal is saved");
            check(sp.densityCap() >= 1 && sp.densityRadius() >= 16, sp.id() + " has a density cap");
            if (sp.medium() != Species.Medium.WATER) check(sp.roam() > 0, sp.id() + " has a home leash");
            check(kitEvent(sp.hurt()) != null && kitEvent(sp.death()) != null, sp.id() + " hurt/death from the creature kit");
            wired += 2;
            if (sp.ambient() != Species.Sound.NONE) {
                check(kitEvent(sp.ambient()) != null, sp.id() + " ambient from the kit: " + sp.ambient().id());
                wired++;
            }
            if (kitEvent(sp.signal()) != null) wired++;
            report.append(sp.id()).append(' ').append(type.getCategory().getName()).append(" w").append(sp.weight())
                .append(" cap ").append(sp.densityCap()).append('/').append((int) sp.densityRadius()).append("; ");
        }
        // the Europa species are wired to the kit too
        check("creature.small_fish.chirp".equals(kitEvent(CreatureSpecies.FROSTGLINT.signal())), "frostglint scatter chirp");
        check("creature.vent_grazer.click".equals(kitEvent(CreatureSpecies.VENTSHELL.ambient())), "ventshell click");
        check("creature.leviathan.call".equals(kitEvent(CreatureSpecies.VEILWHALE.signal())), "veilwhale call");
        check("creature.predator.hiss".equals(kitEvent(CreatureSpecies.RIBBONJAW.signal())), "ribbonjaw warning hiss");
        check("creature.large.hurt".equals(kitEvent(CreatureSpecies.RIBBONJAW.hurt())), "ribbonjaw large hurt");
        for (Species sp : CreatureSpecies.ALL) {
            check(kitEvent(sp.hurt()) != null && kitEvent(sp.death()) != null, sp.id() + " hurt/death from the kit");
            wired += 2 + (kitEvent(sp.ambient()) != null ? 1 : 0) + (kitEvent(sp.signal()) != null ? 1 : 0);
        }
        // an unregistered species event still falls back to vanilla
        check(CreatureSounds.resolve(HalcyonSpecies.SPORE_CRAWLER.signal()) != null, "spore crawler puff falls back to vanilla");
        Starhaven.LOG.info("[gametest] halcyon wildlife: {} | {} sounds wired to the kit across {} species", report, wired,
            Creatures.all().size());
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void halcyonSpawnRulesPerWorld(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockState air = Blocks.AIR.defaultBlockState();
        // ---------------- Viridia: soil, a parasol cap, glowfronds, sporebells
        BlockPos v = h.absolutePos(BlockPos.ZERO).above(130);
        fill(l, v.offset(-1, 0, -1), v.offset(12, 12, 12), air);
        fill(l, v, v.offset(11, 0, 5), HalcyonBlocks.VIRIDIA_SOIL.defaultBlockState());
        fill(l, v.offset(0, 0, 6), v.offset(11, 0, 11), Blocks.STONE.defaultBlockState());
        BlockPos onSoil = v.offset(2, 1, 2), onStone = v.offset(2, 1, 9);
        check(allows(HalcyonSpecies.MOSSBACK, l, onSoil), "mossback stands on Viridia soil");
        check(!allows(HalcyonSpecies.MOSSBACK, l, onStone), "mossback: not on other ground");
        check(!allows(HalcyonSpecies.MOSSBACK, l, onSoil.above(3)), "mossback: not in mid-air");
        check(!allows(HalcyonSpecies.SPORE_CRAWLER, l, onSoil), "spore crawler needs sporebells near");
        l.setBlock(v.offset(5, 1, 2), HalcyonBlocks.SPOREBELL.defaultBlockState(), 2);
        check(allows(HalcyonSpecies.SPORE_CRAWLER, l, onSoil), "spore crawler beside sporebells");
        check(!allows(HalcyonSpecies.PARASOL_GLIDER, l, onSoil.above(2)), "glider needs a parasol cap near");
        l.setBlock(v.offset(2, 6, 2), HalcyonBlocks.PARASOL_CAP.defaultBlockState(), 2);
        check(allows(HalcyonSpecies.PARASOL_GLIDER, l, v.offset(2, 5, 2)), "glider hangs right under a cap");
        check(allows(HalcyonSpecies.PARASOL_GLIDER, l, onSoil.above(2)), "glider 3 blocks over the ground near a cap");
        check(!allows(HalcyonSpecies.GLOWMOTH, l, onSoil.above(1)), "glowmoth needs glowfronds near");
        l.setBlock(v.offset(8, 1, 3), HalcyonBlocks.GLOWFROND.defaultBlockState(), 2);
        check(allows(HalcyonSpecies.GLOWMOTH, l, v.offset(7, 2, 3)), "glowmoth over the glowfronds");
        check(!allows(HalcyonSpecies.GLOWMOTH, l, v.offset(7, 11, 3)), "glowmoth: not 10 blocks up");
        check(CreatureSpawning.timeAllows(HalcyonSpecies.GLOWMOTH, l) == !l.isDay(), "glowmoths only at night");
        check(CreatureSpawning.timeAllows(HalcyonSpecies.MOSSBACK, l), "mossbacks day and night");
        check(!CreatureSpawning.canSpawn(HalcyonSpecies.MOSSBACK, l, MobSpawnType.NATURAL, onSoil, l.getRandom()), "only on Viridia");

        // ---------------- Neridia: an open sea pool with a reef and a beach with a seep
        BlockPos n = h.absolutePos(BlockPos.ZERO).above(145);
        fill(l, n.offset(-1, 0, -1), n.offset(9, 9, 9), Blocks.STONE.defaultBlockState());
        fill(l, n.offset(0, 1, 0), n.offset(8, 9, 8), air);
        fill(l, n.offset(0, 1, 0), n.offset(8, 7, 8), Blocks.WATER.defaultBlockState());     // 7 deep, open sky
        BlockPos mid = n.offset(4, 4, 4), floor = n.offset(4, 1, 4);
        check(!allows(HalcyonSpecies.REEFDART, l, mid), "reefdart needs a reef");
        l.setBlock(n.offset(2, 1, 2), HalcyonBlocks.GLOWCORAL.defaultBlockState(), 2);
        check(allows(HalcyonSpecies.REEFDART, l, mid), "reefdart over the reef, under the open surface");
        check(!allows(HalcyonSpecies.REEFDART, l, mid.above(5)), "reefdart: not in the air");
        check(!allows(HalcyonSpecies.LANTERN_SLUG, l, floor), "lantern slug needs lantern kelp");
        l.setBlock(n.offset(6, 1, 6), HalcyonBlocks.LANTERN_KELP.defaultBlockState(), 2);
        check(allows(HalcyonSpecies.LANTERN_SLUG, l, floor), "lantern slug on the floor of the kelp bed");
        check(!allows(HalcyonSpecies.DEEPWING, l, mid), "deepwing: never in shallow water");
        BlockPos beach = n.offset(12, 0, 0);
        fill(l, beach.offset(0, -1, 0), beach.offset(6, -1, 4), Blocks.STONE.defaultBlockState());
        fill(l, beach, beach.offset(6, 0, 4), HalcyonBlocks.NERIDIA_SAND.defaultBlockState());
        fill(l, beach.offset(0, 1, 0), beach.offset(6, 3, 4), air);
        check(!allows(HalcyonSpecies.SEEP_CRAB, l, beach.offset(2, 1, 2)), "seep crab needs a seep");
        l.setBlock(beach.offset(5, 0, 2), HalcyonBlocks.METHANE_SEEP.defaultBlockState(), 2);
        check(allows(HalcyonSpecies.SEEP_CRAB, l, beach.offset(2, 1, 2)), "seep crab on the sand beside a seep");
        check(!allows(HalcyonSpecies.SEEP_CRAB, l, floor), "seep crab: not under water");

        // ---------------- Neridia trench: 31+ blocks deep, open all round
        BlockPos t = h.absolutePos(BlockPos.ZERO).above(158).offset(20, 0, 0);
        fill(l, t.offset(-8, 0, -8), t.offset(8, 36, 8), Blocks.STONE.defaultBlockState());
        fill(l, t.offset(-7, 1, -7), t.offset(7, 36, 7), air);
        fill(l, t.offset(-7, 1, -7), t.offset(7, 34, 7), Blocks.WATER.defaultBlockState());
        check(allows(HalcyonSpecies.DEEPWING, l, t.offset(0, 3, 0)), "deepwing in deep water near the trench floor");
        check(!allows(HalcyonSpecies.DEEPWING, l, t.offset(0, 25, 0)), "deepwing: not 10 blocks under the surface");
        check(!allows(HalcyonSpecies.DEEPWING, l, t.offset(6, 3, 0)), "deepwing: not against a wall");

        // ---------------- Aetheris: a floating island with a crystal under it, over nothing
        BlockPos a = h.absolutePos(BlockPos.ZERO).above(210);
        fill(l, a.offset(-4, -12, -4), a.offset(4, 20, 4), air);
        fill(l, a.offset(-3, 0, -3), a.offset(3, 0, 3), HalcyonBlocks.SKYSTONE.defaultBlockState());
        l.setBlock(a.offset(0, -1, 0), HalcyonBlocks.AETHER_CRYSTAL_ORE.defaultBlockState(), 2);
        check(allows(HalcyonSpecies.SHARDWING, l, a.offset(1, 3, 1)), "shardwing over its island near a crystal");
        check(allows(HalcyonSpecies.SHARDWING, l, a.offset(2, -4, 2)), "shardwing under its island");
        check(!allows(HalcyonSpecies.SHARDWING, l, a.offset(1, 15, 1)), "shardwing: not 14 blocks over the island");
        check(allows(HalcyonSpecies.CLOUDBELL, l, a.offset(0, -6, 0)), "cloudbell drifting under the island");
        check(allows(HalcyonSpecies.CLOUDBELL, l, a.offset(0, 6, 0)), "cloudbell over the island");
        BlockPos voidAir = a.offset(30, 0, 30);
        for (int dy = -10; dy <= 10; dy += 5) {
            check(!allows(HalcyonSpecies.CLOUDBELL, l, voidAir.above(dy)) && !allows(HalcyonSpecies.SHARDWING, l, voidAir.above(dy)),
                "nothing spawns out over the void at " + voidAir.above(dy));
        }
        check(!allows(HalcyonSpecies.CLOUDBELL, l, a.offset(1, 0, 1)), "nothing inside the island");

        // ---------------- Vulkar: basalt beside a lava pool, an ash field
        BlockPos k = h.absolutePos(BlockPos.ZERO).above(236);
        fill(l, k.offset(-1, -1, -1), k.offset(14, 3, 6), air);
        fill(l, k.offset(-1, -1, -1), k.offset(14, -1, 6), Blocks.STONE.defaultBlockState());
        fill(l, k, k.offset(6, 0, 5), HalcyonBlocks.VULKAR_BASALT.defaultBlockState());
        fill(l, k.offset(7, 0, 0), k.offset(13, 0, 5), HalcyonBlocks.VULKAR_ASH.defaultBlockState());
        check(!allows(HalcyonSpecies.CINDER_SKINK, l, k.offset(2, 1, 2)), "skink basks only near lava");
        l.setBlock(k.offset(0, 0, 0), Blocks.LAVA.defaultBlockState(), 2);
        check(allows(HalcyonSpecies.CINDER_SKINK, l, k.offset(2, 1, 2)), "skink on basalt beside lava");
        l.setBlock(k.offset(2, 1, 2), Blocks.LAVA.defaultBlockState(), 2);
        check(!allows(HalcyonSpecies.CINDER_SKINK, l, k.offset(2, 1, 2)), "skink: never inside lava");
        check(!allows(HalcyonSpecies.CINDER_SKINK, l, k.offset(0, 1, 0)), "skink: never standing on lava");
        check(allows(HalcyonSpecies.ASH_DELVER, l, k.offset(10, 1, 2)), "ash delver on ash");
        check(!allows(HalcyonSpecies.ASH_DELVER, l, k.offset(4, 1, 4)), "ash delver: not on basalt");
        for (Species sp : HalcyonSpecies.ALL) {
            check(!CreatureSpawning.canSpawn(sp, l, MobSpawnType.NATURAL, k.offset(10, 1, 2), l.getRandom()), sp.id() + ": only on its own world");
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void halcyonPopulationCapsHold(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(250);
        List<Mob> made = new ArrayList<>();
        Species sw = HalcyonSpecies.SHARDWING;
        check(CreatureSpawning.densityAllows(sw, l, o), "empty air allows a flock");
        for (int i = 0; i < sw.densityCap(); i++) made.add(spawn(l, ModEntities.SHARDWING, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, false));
        check(!CreatureSpawning.densityAllows(sw, l, o), "flock cap: " + CreatureSpawning.count(sw, l, o, sw.densityRadius()) + " shardwings");
        made.removeLast().discard();
        check(CreatureSpawning.densityAllows(sw, l, o), "one below the cap allows one more");
        Species dw = HalcyonSpecies.DEEPWING;
        made.add(spawn(l, ModEntities.DEEPWING, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, false));
        check(!CreatureSpawning.densityAllows(dw, l, o.offset(90, 0, 0)), "one Deepwing keeps others out 90 blocks away");
        check(dw.has(Species.Trait.RARE) && dw.densityCap() == 1 && dw.rarity() >= 4, "the great ray is rare and alone");
        Species md = HalcyonSpecies.MOSSBACK;
        for (int i = 0; i < md.densityCap(); i++) made.add(spawn(l, ModEntities.MOSSBACK, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, false));
        check(!CreatureSpawning.densityAllows(md, l, o.offset(10, 0, 0)), "a herd area holds " + md.densityCap() + " mossbacks");
        // every Halcyon species' own cap stays within its category's per-player cap (+ one group overshoot)
        for (Species sp : HalcyonSpecies.ALL) {
            check(sp.groupMax() <= sp.category().getMaxInstancesPerChunk(), sp.id() + " group fits its category cap");
        }
        made.forEach(Mob::discard);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void scannerCataloguesALandAnimal(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(255);
        fill(l, o.offset(-1, -1, -1), o.offset(3, -1, 9), HalcyonBlocks.VIRIDIA_SOIL.defaultBlockState());
        fill(l, o.offset(-1, 0, -1), o.offset(3, 3, 9), Blocks.AIR.defaultBlockState());
        LandCreature beast = spawn(l, ModEntities.MOSSBACK, o.getX() + 1.5, o.getY(), o.getZ() + 6.5, false);
        @SuppressWarnings("removal") ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.teleportTo(l, o.getX() + 1.5, o.getY(), o.getZ() + 0.5, 0, 0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, beast.position().add(0, 0.8, 0));
        Discovery d = ScannerItem.target(p).orElse(null);
        check(d != null && d.id().equals("creature_mossback"), "the scanner aims at the mossback: " + d);
        check(!Discoveries.knows(p, d.id()), "not known before the scan");
        ItemStack scanner = new ItemStack(ModItems.SCANNER);
        p.setItemInHand(InteractionHand.MAIN_HAND, scanner);
        ScannerItem item = (ScannerItem) ModItems.SCANNER;
        int duration = item.getUseDuration(scanner, p);
        for (int used = 1; used <= ScannerItem.SCAN_TICKS; used++) item.onUseTick(l, p, scanner, duration - used);
        check(Discoveries.knows(p, "creature_mossback"), "scanning catalogues the mossback in the PDA (Viridia)");
        check(!Discoveries.knows(p, "creature_spore_crawler"), "other species stay unknown");
        beast.discard();
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void hidersCurlUpAndBurrowersSink(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(262);
        fill(l, o.offset(-6, -2, -6), o.offset(6, -2, 6), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(-6, -1, -6), o.offset(-1, -1, 6), HalcyonBlocks.VIRIDIA_SOIL.defaultBlockState());
        fill(l, o.offset(1, -1, -6), o.offset(6, -1, 6), HalcyonBlocks.VULKAR_ASH.defaultBlockState());
        fill(l, o.offset(-6, 0, -6), o.offset(6, 3, 6), Blocks.AIR.defaultBlockState());
        List<net.minecraft.world.level.ChunkPos> forced = forceArea(l, o.offset(-8, 0, -8), o.offset(8, 0, 8));
        LandCreature crawler = spawn(l, ModEntities.SPORE_CRAWLER, o.getX() - 3.5, o.getY(), o.getZ() + 0.5, true);
        LandCreature delver = spawn(l, ModEntities.ASH_DELVER, o.getX() + 4.5, o.getY(), o.getZ() + 0.5, true);
        check(crawler.restState() == 0 && delver.restState() == 0, "both start active");
        ServerPlayer p = survivalPlayer(h);
        p.teleportTo(l, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);    // 4 blocks from each
        int[] t = {0, -1, -1};
        h.onEachTick(() -> {
            t[0]++;
            if (t[1] < 0 && crawler.restState() == 1) t[1] = t[0];
            if (t[2] < 0 && delver.restState() == 2) t[2] = t[0];
        });
        h.succeedWhen(() -> {
            check(t[1] > 0, "the spore crawler curls up (t " + t[0] + ", " + String.format("%.1f", crawler.distanceTo(p))
                + " blocks from the player, on ground " + crawler.onGround() + ")");
            check(t[2] > 0, "the ash delver sinks into the ash (t " + t[0] + ")");
            check(!delver.isPushable(), "a buried delver is not pushed around");
            Starhaven.LOG.info("[gametest] spore crawler curled at tick {}, ash delver buried at tick {}", t[1], t[2]);
            p.server.getPlayerList().remove(p);
            crawler.discard();
            delver.discard();
            release(l, forced);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
    public void landAnimalWalksBackIntoItsBand(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(270);
        int len = 26;
        fill(l, o.offset(-2, -2, -2), o.offset(len + 2, -2, 2), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(-2, -1, -2), o.offset(len + 2, -1, 2), HalcyonBlocks.NERIDIA_SAND.defaultBlockState());
        fill(l, o.offset(-2, 0, -2), o.offset(len + 2, 3, 2), Blocks.AIR.defaultBlockState());
        List<net.minecraft.world.level.ChunkPos> forced = forceArea(l, o.offset(-4, 0, -4), o.offset(len + 4, 0, 4));
        LandCreature crab = spawn(l, ModEntities.SEEP_CRAB, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, true);
        Species sp = crab.species();
        int[] t = {0};
        double[] worst = {0};
        h.onEachTick(() -> {
            t[0]++;
            if (t[0] >= 5 && worst[0] == 0 && l.isPositionEntityTicking(o.offset(len - 2, 0, 0))) {
                crab.teleportTo(o.getX() + len - 1.5, o.getY(), o.getZ() + 0.5);   // pushed far out of its range
                worst[0] = len - 2;
            }
            if (worst[0] > 0) worst[0] = Math.max(worst[0], crab.position().x - o.getX());
        });
        h.succeedWhen(() -> {
            double d = crab.position().x - (crab.home().getX() + 0.5);
            check(worst[0] > 0 && crab.home().equals(o), "pushed out (home set where it spawned: " + crab.home() + ")");
            check(d < sp.roam() + 2, "walking home: " + String.format("%.1f", d) + " blocks from home (roam " + sp.roam() + ")");
            check(crab.inBand(), "back in its band");
            Starhaven.LOG.info("[gametest] seep crab pushed {} blocks out walked back to {} blocks from home in {} ticks",
                String.format("%.1f", worst[0]), String.format("%.1f", d), t[0]);
            crab.discard();
            release(l, forced);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void aetherisFlierNeverLeavesItsIsland(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(300);
        fill(l, o.offset(-30, -20, -6), o.offset(6, 22, 6), Blocks.AIR.defaultBlockState());
        fill(l, o.offset(-4, 0, -4), o.offset(4, 0, 4), HalcyonBlocks.SKYSTONE.defaultBlockState());
        fill(l, o.offset(-4, 1, -4), o.offset(4, 1, 4), HalcyonBlocks.AETHER_TURF.defaultBlockState());
        l.setBlock(o.offset(0, -1, 0), HalcyonBlocks.AETHER_CRYSTAL_ORE.defaultBlockState(), 2);
        List<net.minecraft.world.level.ChunkPos> forced = forceArea(l, o.offset(-32, 0, -8), o.offset(8, 0, 8));
        FlyingCreature flier = spawn(l, ModEntities.SHARDWING, o.getX() + 0.5, o.getY() + 5, o.getZ() + 0.5, true);
        Species sp = flier.species();
        double floorY = o.getY() + 5 - sp.floorMax() - FlyingCreature.SINK_LIMIT - 1;
        int[] t = {0, -1, -1};
        double[] minY = {1e9}, far = {0};
        h.onEachTick(() -> {
            t[0]++;
            // blown out over the void, once the far chunks really tick (the forced area needs a few ticks to load)
            if (t[2] < 0 && t[0] >= 5 && l.isPositionEntityTicking(BlockPos.containing(o.getX() - 24.5, o.getY() + 2, o.getZ()))) {
                flier.teleportTo(o.getX() - 24.5, o.getY() + 2, o.getZ() + 0.5);
                t[2] = t[0];
            }
            if (t[2] > 0 && t[0] > t[2]) {
                minY[0] = Math.min(minY[0], flier.getY());
                far[0] = Math.max(far[0], o.getX() + 0.5 - flier.getX());
                if (t[1] < 0 && flier.lost()) t[1] = t[0];
            }
        });
        h.succeedWhen(() -> {
            check(t[2] > 0 && t[0] > t[2] + 40, "blown out, then given time");
            check(minY[0] >= floorY, "never sank into the void: lowest y " + String.format("%.1f", minY[0]) + " (limit " + floorY + ")");
            double dx = flier.getX() - (o.getX() + 0.5), dz = flier.getZ() - (o.getZ() + 0.5);
            double d = Math.sqrt(dx * dx + dz * dz);
            check(d < 6, "back over its island: " + String.format("%.1f", d) + " blocks out (t " + t[0] + ", lost flagged at " + t[1] + ")");
            check(flier.inBand(), "in its island band");
            Starhaven.LOG.info("[gametest] shardwing blown {} blocks out over the void: lost at tick {}, home over its island at "
                + "tick {}, lowest y {} (island top {}, limit {})", String.format("%.1f", far[0]), t[1], t[0],
                String.format("%.1f", minY[0]), o.getY() + 1, floorY);
            flier.discard();
            release(l, forced);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void skinkClimbsStraightOutOfLava(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(330);
        fill(l, o.offset(-5, -2, -5), o.offset(5, -2, 5), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(-5, -1, -5), o.offset(5, -1, 5), HalcyonBlocks.VULKAR_BASALT.defaultBlockState());
        fill(l, o.offset(-5, 0, -5), o.offset(5, 3, 5), Blocks.AIR.defaultBlockState());
        fill(l, o.offset(-1, -1, -1), o.offset(1, -1, 1), Blocks.LAVA.defaultBlockState());     // a 3x3 lava pool
        List<net.minecraft.world.level.ChunkPos> forced = forceArea(l, o.offset(-6, 0, -6), o.offset(6, 0, 6));
        LandCreature skink = spawn(l, ModEntities.CINDER_SKINK, o.getX() + 0.5, o.getY() - 0.8, o.getZ() + 0.5, true);
        int[] t = {0, -1};
        h.onEachTick(() -> {
            t[0]++;
            if (t[1] < 0 && t[0] > 2 && !skink.isInLava() && skink.onGround()) t[1] = t[0];
        });
        h.succeedWhen(() -> {
            check(t[1] > 0, "the skink climbed out of the lava (t " + t[0] + ", in lava " + skink.isInLava() + ")");
            check(skink.isAlive() && skink.fireImmune(), "heat-proof: unhurt by the lava");
            check(HalcyonSpecies.CINDER_SKINK.ground().test(l.getBlockState(skink.getOnPos())), "back on basalt");
            Starhaven.LOG.info("[gametest] cinder skink dropped into lava stood on basalt again at tick {}", t[1]);
            skink.discard();
            release(l, forced);
        });
    }
}
