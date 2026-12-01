package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.creature.AquaticCreature;
import com.starhaven.creature.CreatureSpawning;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.Species;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stage 5C wildlife: every species is registered with attributes, a water placement rule and Europa spawners; the
 * spawn predicate follows each habitat (and refuses the open surface and air); density caps hold; the scanner
 * catalogues an animal; a Ribbonjaw warns before it nips (once, lightly); a Frostglint flees a swimmer; wildlife is not
 * saved unless made persistent. The GameTest server has no Europa dimension, so habitats are built from blocks here.
 */
public final class CreatureGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /** A box of {@code shell} (all six faces) filled with {@code inside}; bounds inclusive of the shell. */
    private static void box(ServerLevel l, BlockPos lo, BlockPos hi, BlockState shell, BlockState inside) {
        for (BlockPos p : BlockPos.betweenClosed(lo, hi)) {
            boolean edge = p.getX() == lo.getX() || p.getX() == hi.getX() || p.getY() == lo.getY() || p.getY() == hi.getY()
                || p.getZ() == lo.getZ() || p.getZ() == hi.getZ();
            l.setBlock(p, edge ? shell : inside, 2);
        }
    }

    /** A water tank with a stone shell and a Europa-ice ceiling; interior from {@code lo} to {@code hi} inclusive. */
    private static void tank(ServerLevel l, BlockPos lo, BlockPos hi) {
        box(l, lo.offset(-1, -1, -1), hi.offset(1, 1, 1), Blocks.STONE.defaultBlockState(), Blocks.WATER.defaultBlockState());
        for (BlockPos p : BlockPos.betweenClosed(lo.atY(hi.getY() + 1), hi.above())) l.setBlock(p, ModBlocks.EUROPA_ICE.defaultBlockState(), 2);
    }

    private static void clear(ServerLevel l, BlockPos lo, BlockPos hi) {
        for (BlockPos p : BlockPos.betweenClosed(lo, hi)) l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
    }

    private static AquaticCreature spawn(ServerLevel l, EntityType<AquaticCreature> type, double x, double y, double z, boolean ai) {
        AquaticCreature c = type.create(l);
        c.moveTo(x, y, z, 0, 0);
        c.setNoAi(!ai);
        l.addFreshEntity(c);
        return c;
    }

    /** A survival-mode player in the level (the mock helper's player is creative, which wildlife ignores). */
    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "creature-test"), false);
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
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);     // the GameTest server's default is creative
        return p;
    }

    private static void leave(ServerPlayer p) {
        p.server.getPlayerList().remove(p);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creatureSpeciesAreRegistered(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        StringBuilder report = new StringBuilder();
        for (Species sp : CreatureSpecies.ALL) {
            EntityType<?> type = Creatures.type(sp);
            check(BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(Starhaven.id(sp.id())), sp.id() + " registered under its id");
            check(DefaultAttributes.hasSupplier(type), sp.id() + " has attributes");
            check(SpawnPlacements.getPlacementType(type) == SpawnPlacementTypes.IN_WATER, sp.id() + " spawns in water");
            check(type.getCategory() == sp.category() && type.getCategory() != MobCategory.MISC, sp.id() + " category " + type.getCategory());
            check(Discoveries.byId(sp.discoveryId()).map(Discovery::isCreature).orElse(false), sp.id() + " has a creature discovery");
            boolean listed = false;
            for (var key : sp.biomes()) {
                var biome = biomes.getOrThrow(key);
                listed |= biome.getMobSettings().getMobs(sp.category()).unwrap().stream().anyMatch(d -> d.type == type);
            }
            check(listed, sp.id() + " is in its Europa biomes' spawner lists");
            AquaticCreature c = (AquaticCreature) type.create(h.getLevel());
            check(c != null && c.species() == sp, sp.id() + " creates its entity");
            check(!c.shouldBeSaved(), sp.id() + ": wildlife is not written to disk unless persistent");
            c.setPersistenceRequired();
            check(c.shouldBeSaved(), sp.id() + ": a persistent (name-tagged) animal is saved");
            report.append(sp.id()).append(' ').append(type.getCategory().getName()).append(" w").append(sp.weight())
                .append(" cap ").append(sp.densityCap()).append('/').append((int) sp.densityRadius()).append("; ");
        }
        // vanilla mob caps per player area still bound everything: 20 water ambient, 5 water creatures, 5 cave water
        check(MobCategory.WATER_AMBIENT.getMaxInstancesPerChunk() == 20 && MobCategory.WATER_CREATURE.getMaxInstancesPerChunk() == 5
            && MobCategory.UNDERGROUND_WATER_CREATURE.getMaxInstancesPerChunk() == 5, "vanilla category caps");
        Starhaven.LOG.info("[gametest] wildlife: {}", report);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void creatureSpawnRulesFollowHabitats(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(40);
        BlockPos lo = o.offset(1, 1, 1), hi = o.offset(3, 16, 3);
        tank(l, lo, hi);                                   // 3x16x3 water, ice ceiling at y 17, stone floor at y 0
        BlockPos top = o.offset(2, 15, 2), bottom = o.offset(2, 1, 2), mid = o.offset(2, 5, 2), nearTop = o.offset(2, 14, 2);
        check(CreatureSpawning.habitatAllows(CreatureSpecies.FROSTGLINT, l, top), "frostglint: just under the ice");
        check(!CreatureSpawning.habitatAllows(CreatureSpecies.FROSTGLINT, l, bottom), "frostglint: not on the floor 15 blocks down");
        check(CreatureSpawning.habitatAllows(CreatureSpecies.RIBBONJAW, l, mid), "ribbonjaw: mid-water near the floor");
        check(!CreatureSpawning.habitatAllows(CreatureSpecies.RIBBONJAW, l, nearTop), "ribbonjaw: not just under the ice");
        check(CreatureSpawning.habitatAllows(CreatureSpecies.LANTERN_BELL, l, nearTop), "lantern bell: enclosed water under ice");
        check(!CreatureSpawning.habitatAllows(CreatureSpecies.VEILWHALE, l, mid), "veilwhale: never in a narrow shaft");
        check(!CreatureSpawning.habitatAllows(CreatureSpecies.VENTSHELL, l, bottom), "ventshell: needs a vent");
        l.setBlock(o.offset(1, 0, 1), ModBlocks.HYDROTHERMAL_VENT.defaultBlockState(), 2);
        check(CreatureSpawning.habitatAllows(CreatureSpecies.VENTSHELL, l, bottom), "ventshell: on the floor beside a vent");
        check(CreatureSpawning.habitatAllows(CreatureSpecies.VENTSHELL, l, mid), "ventshell: a few blocks over a vent field (snapped to the floor on spawn)");
        check(!CreatureSpawning.habitatAllows(CreatureSpecies.VENTSHELL, l, nearTop), "ventshell: not high above the floor");
        // the natural-spawn predicate also requires the species' own world (this is the overworld)
        check(!CreatureSpawning.canSpawn(CreatureSpecies.FROSTGLINT, l, MobSpawnType.NATURAL, top, l.getRandom()), "only on Europa");
        // open the ceiling: the same water is now "surface" and nothing may spawn there
        clear(l, o.offset(1, 17, 1), o.offset(3, 17, 3));
        for (Species sp : CreatureSpecies.ALL) {
            for (BlockPos p : List.of(top, nearTop, mid, bottom)) {
                check(!CreatureSpawning.habitatAllows(sp, l, p), sp.id() + ": nothing spawns under open sky at " + p);
            }
            check(!CreatureSpawning.habitatAllows(sp, l, o.offset(2, 20, 2)), sp.id() + ": nothing spawns in air");
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void creaturePopulationCapsHold(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(60);
        tank(l, o.offset(1, 1, 1), o.offset(5, 8, 5));
        BlockPos at = o.offset(3, 6, 3);
        List<AquaticCreature> made = new ArrayList<>();
        Species fg = CreatureSpecies.FROSTGLINT;
        check(CreatureSpawning.densityAllows(fg, l, at), "empty water allows a school");
        for (int i = 0; i < fg.densityCap(); i++) made.add(spawn(l, ModEntities.FROSTGLINT, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, false));
        check(!CreatureSpawning.densityAllows(fg, l, at), "cap reached: " + CreatureSpawning.count(fg, l, at, fg.densityRadius()) + " frostglints");
        made.removeLast().discard();
        check(CreatureSpawning.densityAllows(fg, l, at), "one below the cap allows one more");
        Species vw = CreatureSpecies.VEILWHALE;
        made.add(spawn(l, ModEntities.VEILWHALE, at.getX() + 0.5, o.getY() + 2, at.getZ() + 0.5, false));
        check(!CreatureSpawning.densityAllows(vw, l, at.offset(40, 0, 0)), "one Veilwhale keeps others out of a wide area");
        check(vw.densityCap() == 1 && vw.densityRadius() >= 160 && vw.rarity() >= 4, "the giant is rare and alone");
        int rare = 0;
        for (int rx = 0; rx < 30; rx++) for (int rz = 0; rz < 30; rz++) {
            if (CreatureSpawning.rareRegion(l.getSeed(), new BlockPos(rx * 512 + 100, 0, rz * 512 + 100))) rare++;
        }
        check(rare > 900 / 4 && rare < 900 * 42 / 100, "about a third of the 512-block regions hold the giant: " + rare + "/900");
        CreatureSpawning.noteRareSpawn(vw, l);
        check(CreatureSpawning.rareCoolingDown(vw, l), "after a natural spawn the next waits 10 minutes");
        made.forEach(AquaticCreature::discard);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void scannerCataloguesACreature(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(80);
        box(l, o.offset(-1, -1, -1), o.offset(3, 3, 9), Blocks.STONE.defaultBlockState(), Blocks.WATER.defaultBlockState());
        AquaticCreature fish = spawn(l, ModEntities.FROSTGLINT, o.getX() + 1.5, o.getY() + 0.3, o.getZ() + 6.5, false);
        @SuppressWarnings("removal") ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.teleportTo(l, o.getX() + 1.5, o.getY(), o.getZ() + 0.5, 0, 0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, fish.position().add(0, 0.2, 0));
        Discovery d = ScannerItem.target(p).orElse(null);
        check(d != null && d.id().equals("creature_frostglint"), "the scanner aims at the frostglint: " + d);
        check(d.scanTitle(false).getString().equals(net.minecraft.network.chat.Component.translatable("discovery.starhaven.unknown_lifeform").getString()),
            "unscanned animals read as an unknown lifeform");
        check(!Discoveries.knows(p, d.id()), "not known before the scan");
        ItemStack scanner = new ItemStack(ModItems.SCANNER);
        p.setItemInHand(InteractionHand.MAIN_HAND, scanner);
        ScannerItem item = (ScannerItem) ModItems.SCANNER;
        int duration = item.getUseDuration(scanner, p);
        for (int used = 1; used <= ScannerItem.SCAN_TICKS; used++) item.onUseTick(l, p, scanner, duration - used);
        check(Discoveries.knows(p, "creature_frostglint"), "scanning for 1.5 s catalogues it in the PDA");
        check(!Discoveries.knows(p, "creature_ribbonjaw"), "other species stay unknown");
        // a wall between the scanner and the animal hides it
        l.setBlock(o.offset(1, 0, 3), Blocks.STONE.defaultBlockState(), 2);
        l.setBlock(o.offset(1, 1, 3), Blocks.STONE.defaultBlockState(), 2);
        check(ScannerItem.target(p).map(Discovery::isCreature).orElse(false) == false, "no scanning through rock");
        fish.discard();
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
    public void ribbonjawWarnsBeforeItBites(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(100);
        tank(l, o.offset(-6, 0, -6), o.offset(6, 6, 6));
        AquaticCreature eel = spawn(l, ModEntities.RIBBONJAW, o.getX() + 0.5, o.getY() + 2, o.getZ() + 0.5, true);
        ServerPlayer p = survivalPlayer(h);
        p.teleportTo(l, o.getX() + 3.5, o.getY() + 1, o.getZ() + 0.5, 90, 0);
        float max = p.getMaxHealth();
        int[] t = {0, -1, -1};                             // ticks, first warning, first bite
        h.onEachTick(() -> {
            t[0]++;
            if (t[1] < 0 && eel.display() > 0) t[1] = t[0];
            if (t[2] < 0 && p.getHealth() < max) t[2] = t[0];
        });
        h.succeedWhen(() -> {
            check(t[2] > 0, "waiting for the nip (warned at " + t[1] + ", display " + eel.display() + ", t " + t[0] + ")");
            check(t[1] > 0 && t[2] - t[1] >= 60, "warned for at least 3 s before biting: warned " + t[1] + ", bit " + t[2]);
            check(p.getHealth() >= max - 2.01f, "one light nip: health " + p.getHealth());
            Starhaven.LOG.info("[gametest] ribbonjaw: warned at tick {}, bit at tick {}, health {}/{}", t[1], t[2], p.getHealth(), max);
            leave(p);
            eel.discard();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void frostglintFleesASwimmer(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(120);
        tank(l, o.offset(-8, 0, -8), o.offset(8, 6, 8));
        AquaticCreature fish = spawn(l, ModEntities.FROSTGLINT, o.getX() + 0.5, o.getY() + 3, o.getZ() + 0.5, true);
        ServerPlayer p = survivalPlayer(h);
        p.teleportTo(l, o.getX() - 2, o.getY() + 2, o.getZ() + 0.5, -90, 0);
        double start = fish.distanceTo(p);
        h.runAfterDelay(60, () -> {
            double now = fish.distanceTo(p);
            leave(p);
            fish.discard();
            check(now > start + 1.5, "the frostglint darted away: " + String.format("%.1f -> %.1f", start, now));
            Starhaven.LOG.info("[gametest] frostglint fled from {} to {} blocks", String.format("%.1f", start), String.format("%.1f", now));
            h.succeed();
        });
    }
}
