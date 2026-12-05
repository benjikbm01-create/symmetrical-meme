package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.HalcyonSpecies;
import com.starhaven.creature.LandCreature;
import com.starhaven.creature.Species;
import com.starhaven.creature.Species.Temperament;
import com.starhaven.creature.Wildlife;
import com.starhaven.discovery.Discoveries;
import com.starhaven.elysian.ElysianBlocks;
import com.starhaven.elysian.ElysianCreatures;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.nyx.NyxSpecies;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.odyssey.OdysseyFitout;
import com.starhaven.odyssey.OdysseyInterior;
import com.starhaven.registry.ModItems;
import com.starhaven.wildlife.AlienFlora;
import com.starhaven.wildlife.AlienSapling;
import com.starhaven.wildlife.CreatureDrops;
import com.starhaven.wildlife.DiscoveryLog;
import com.starhaven.wildlife.Encounters;
import com.starhaven.wildlife.GalleyBlockEntity;
import com.starhaven.wildlife.GalleyRecipes;
import com.starhaven.wildlife.Landforms;
import com.starhaven.wildlife.WildBlocks;
import com.starhaven.wildlife.WildEffects;
import com.starhaven.wildlife.WildItems;
import com.starhaven.wildlife.WildPotions;
import com.starhaven.wildlife.WildlifeSpecies;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Stage 7F: wildlife temperaments (a neutral herd defends itself, a territorial animal warns before it strikes, a
 * hunter attacks on sight, light keeps the Gloomstalker off, Hushed Step and Quillguard work), every species drops
 * what its table says, alien plants spread at home to their liking, alien crops grow on ordinary farmland, every
 * sapling grows its tree, the Galley cooks every recipe, the brewing steps are registered, the Discovery Log lists
 * what a player met, and the Odyssey's galley anchor is the designed cooker.
 */
public final class WildlifeGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void fill(ServerLevel l, BlockPos lo, BlockPos hi, BlockState s) {
        for (BlockPos p : BlockPos.betweenClosed(lo, hi)) l.setBlock(p, s, 2);
    }

    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> AREA =
        net.minecraft.server.level.TicketType.create("starhaven_wildlife_test", java.util.Comparator.comparingLong(
            net.minecraft.world.level.ChunkPos::toLong));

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

    private static <T extends Mob> T spawn(ServerLevel l, EntityType<T> type, double x, double y, double z) {
        T c = type.create(l);
        c.moveTo(x, y, z, 0, 0);
        c.setPersistenceRequired();
        l.addFreshEntity(c);
        return c;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Mob> EntityType<T> type(Species sp) {
        return (EntityType<T>) Creatures.type(sp);
    }

    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "wildlife-test"), false);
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

    private static void leave(ServerPlayer p) {
        p.server.getPlayerList().remove(p);
    }

    /** A flat pad of {@code ground} at {@code o.y - 1} with air above (radius r). */
    private static void pad(ServerLevel l, BlockPos o, int r, BlockState ground) {
        fill(l, o.offset(-r, -2, -r), o.offset(r, -2, r), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(-r, -1, -r), o.offset(r, -1, r), ground);
        fill(l, o.offset(-r, 0, -r), o.offset(r, 4, r), Blocks.AIR.defaultBlockState());
    }

    // ------------------------------------------------------------------ temperaments

    @GameTest(template = EMPTY_STRUCTURE)
    public void temperamentsAreBalanced(GameTestHelper h) {
        Map<Temperament, List<String>> by = new HashMap<>();
        for (Species sp : CreatureSpecies.ALL_WORLDS) {
            by.computeIfAbsent(sp.temperament(), k -> new ArrayList<>()).add(sp.id());
            if (sp.temperament() == Temperament.PASSIVE) check(!sp.fights(), sp.id() + ": a passive animal never fights");
            else check(sp.attack() > 0 && sp.fights(), sp.id() + ": " + sp.temperament() + " needs an attack");
            if (sp.temperament() == Temperament.HOSTILE) {
                check(sp.category() == MobCategory.MONSTER, sp.id() + ": hostile wildlife spawns as a monster (none on Peaceful)");
                check(sp.aggroRange() >= 6 && sp.aggroRange() <= 16, sp.id() + ": a bounded aggro range");
                check(!sp.has(Species.Trait.RARE), sp.id() + ": no rare hunters");
            } else {
                check(sp.category() != MobCategory.MONSTER, sp.id() + ": only hostile species are monsters");
            }
            if (sp.has(Species.Trait.RARE)) check(sp.temperament() == Temperament.PASSIVE && CreatureDrops.of(sp.id()).isEmpty(),
                sp.id() + ": the rare giants are gentle and give nothing to hunt them for");
            check(CreatureDrops.all().containsKey(sp.id()), sp.id() + ": has a drop entry");
        }
        int passive = by.getOrDefault(Temperament.PASSIVE, List.of()).size(), neutral = by.getOrDefault(Temperament.NEUTRAL, List.of()).size();
        int territorial = by.getOrDefault(Temperament.TERRITORIAL, List.of()).size(), hostile = by.getOrDefault(Temperament.HOSTILE, List.of()).size();
        check(CreatureSpecies.ALL_WORLDS.size() == 42, "42 species: " + CreatureSpecies.ALL_WORLDS.size());
        check(neutral >= 8 && territorial >= 3 && hostile >= 3 && passive > neutral, "a balanced mix: " + by);
        check(WildlifeSpecies.SCORCHBACK.planet().equals("infernum") && WildlifeSpecies.RIFTCRAWLER.planet().equals("umbra")
            && NyxSpecies.GLOOMSTALKER.temperament() == Temperament.HOSTILE, "the hunters live on the harshest worlds");
        com.google.gson.JsonObject lang;
        try (var in = Starhaven.class.getResourceAsStream("/assets/starhaven/lang/en_us.json")) {
            lang = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new GameTestAssertException("lang: " + e);
        }
        for (Species sp : CreatureSpecies.ALL_WORLDS) {
            check(lang.has("entity.starhaven." + sp.id()) && lang.has("discovery.starhaven." + sp.discoveryId() + ".text"), sp.id() + ": named and described");
            String text = lang.get("discovery.starhaven." + sp.discoveryId() + ".text").getAsString();
            check(text.split("\n").length == 4 && text.contains("Materials:"), sp.id() + ": four PDA lines ending in its materials");
            if (sp.temperament() == Temperament.HOSTILE) check(lang.has("message.starhaven.creature.hostile_" + sp.id()), sp.id() + ": its warning text");
            if (sp.temperament() == Temperament.TERRITORIAL) check(lang.has("message.starhaven.creature." + sp.id() + "_warning"), sp.id() + ": its warning text");
        }
        Starhaven.LOG.info("[gametest] temperaments: {} passive, {} neutral {}, {} territorial {}, {} hostile {}", passive, neutral,
            by.get(Temperament.NEUTRAL), territorial, by.get(Temperament.TERRITORIAL), hostile, by.get(Temperament.HOSTILE));
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void neutralHerdDefendsItself(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(232);
        pad(l, o, 8, HalcyonBlocks.VIRIDIA_SOIL.defaultBlockState());
        var forced = forceArea(l, o.offset(-10, 0, -10), o.offset(10, 0, 10));
        List<LandCreature> herd = new ArrayList<>();
        for (int i = 0; i < 3; i++) herd.add(spawn(l, type(HalcyonSpecies.MOSSBACK), o.getX() + 0.5 + i * 1.6, o.getY(), o.getZ() + 3.5));
        ServerPlayer p = survivalPlayer(h);
        p.teleportTo(l, o.getX() + 2.0, o.getY(), o.getZ() - 1.5, 0, 0);
        float max = p.getMaxHealth();
        int[] t = {0, -1, -1};
        h.onEachTick(() -> {
            t[0]++;
            if (t[0] < 40) {
                check(p.getHealth() >= max, "a neutral herd leaves you alone until provoked (hurt at tick " + t[0] + ")");
                return;
            }
            if (t[0] == 40) herd.getFirst().hurt(l.damageSources().playerAttack(p), 1f);   // the provocation
            if (t[1] < 0 && herd.stream().filter(m -> m.foe() == p).count() >= 2) t[1] = t[0];
            if (t[2] < 0 && p.getHealth() < max) t[2] = t[0];
        });
        h.succeedWhen(() -> {
            check(t[1] > 0, "the herd took the attacker as its foe (t " + t[0] + ")");
            check(t[2] > 0, "and fought back (t " + t[0] + ", herd at " + herd.stream().map(m -> String.format("%.1f", m.distanceTo(p))).toList() + ")");
            Starhaven.LOG.info("[gametest] mossback herd: {} took the attacker as foe at tick {}, first blow at tick {}, health {}/{}",
                herd.stream().filter(m -> m.foe() == p).count(), t[1], t[2], p.getHealth(), max);
            leave(p);
            herd.forEach(Mob::discard);
            release(l, forced);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void territorialAnimalWarnsBeforeItStrikes(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(238);
        pad(l, o, 7, ElysianBlocks.AURORA_TURF.defaultBlockState());
        var forced = forceArea(l, o.offset(-9, 0, -9), o.offset(9, 0, 9));
        LandCreature thornmaw = spawn(l, type(ElysianCreatures.THORNMAW), o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        ServerPlayer p = survivalPlayer(h);
        p.teleportTo(l, o.getX() + 3.5, o.getY(), o.getZ() + 0.5, 90, 0);
        float max = p.getMaxHealth();
        int[] t = {0, -1, -1};
        h.onEachTick(() -> {
            t[0]++;
            if (t[1] < 0 && thornmaw.display() > 0) t[1] = t[0];
            if (t[2] < 0 && p.getHealth() < max) t[2] = t[0];
        });
        h.succeedWhen(() -> {
            check(t[2] > 0, "waiting for the strike (warned at " + t[1] + ", t " + t[0] + ")");
            check(t[1] > 0 && t[2] - t[1] >= 60, "warned at least 3 s first: warned " + t[1] + ", struck " + t[2]);
            Starhaven.LOG.info("[gametest] thornmaw: warned at tick {}, struck at tick {}, health {}/{}", t[1], t[2], p.getHealth(), max);
            leave(p);
            thornmaw.discard();
            release(l, forced);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void hunterAttacksOnSight(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(244);
        pad(l, o, 9, ObsidianBlocks.INFERNUM_BASALT.defaultBlockState());
        l.setBlock(o.offset(-6, -1, -6), ObsidianBlocks.MAGMA_FISSURE.defaultBlockState(), 2);
        var forced = forceArea(l, o.offset(-11, 0, -11), o.offset(11, 0, 11));
        LandCreature hunter = spawn(l, type(WildlifeSpecies.SCORCHBACK), o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        ServerPlayer p = survivalPlayer(h);
        p.teleportTo(l, o.getX() + 7.5, o.getY(), o.getZ() + 0.5, 90, 0);
        float max = p.getMaxHealth();
        int[] t = {0, -1, -1};
        h.onEachTick(() -> {
            t[0]++;
            if (t[1] < 0 && hunter.foe() == null && hunter.display() > 0) t[1] = t[0];
            if (t[2] < 0 && p.getHealth() < max) t[2] = t[0];
        });
        h.succeedWhen(() -> {
            check(t[2] > 0, "the Scorchback charged and bit (noticed at " + t[1] + ", t " + t[0] + ", "
                + String.format("%.1f", hunter.distanceTo(p)) + " blocks)");
            check(p.getRemainingFireTicks() > 0 || p.getHealth() < max - 3.9f, "its bite burns");
            Starhaven.LOG.info("[gametest] scorchback: noticed the player 7 blocks away at tick {}, bit at tick {}, health {}/{}",
                t[1], t[2], p.getHealth(), max);
            leave(p);
            hunter.discard();
            release(l, forced);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void lightKeepsTheGloomstalkerAway(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(252);
        pad(l, o, 7, NyxBlocks.NOCTIS_MOSS.defaultBlockState());
        var forced = forceArea(l, o.offset(-9, 0, -9), o.offset(9, 0, 9));
        LandCreature stalker = spawn(l, type(NyxSpecies.GLOOMSTALKER), o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        ServerPlayer p = survivalPlayer(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
        p.teleportTo(l, o.getX() + 4.5, o.getY(), o.getZ() + 0.5, 90, 0);
        float max = p.getMaxHealth();
        h.runAfterDelay(160, () -> {
            boolean safe = p.getHealth() >= max && stalker.display() == 0;
            Starhaven.LOG.info("[gametest] gloomstalker with a torch in hand: health {}/{}, display {}", p.getHealth(), max, stalker.display());
            leave(p);
            stalker.discard();
            release(l, forced);
            check(safe, "a light in hand keeps it off (health " + p.getHealth() + ")");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void hushedStepIsNotNoticed(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(258);
        pad(l, o, 7, ElysianBlocks.AURORA_TURF.defaultBlockState());
        var forced = forceArea(l, o.offset(-9, 0, -9), o.offset(9, 0, 9));
        LandCreature thornmaw = spawn(l, type(ElysianCreatures.THORNMAW), o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        ServerPlayer p = survivalPlayer(h);
        p.addEffect(new MobEffectInstance(WildEffects.HUSHED, 400, 0));
        p.teleportTo(l, o.getX() + 3.5, o.getY(), o.getZ() + 0.5, 90, 0);
        float max = p.getMaxHealth();
        int[] warned = {0};
        h.onEachTick(() -> {
            if (thornmaw.display() > 0) warned[0]++;
        });
        h.runAfterDelay(150, () -> {
            Starhaven.LOG.info("[gametest] hushed step: warned {} ticks, health {}/{}", warned[0], p.getHealth(), max);
            leave(p);
            thornmaw.discard();
            release(l, forced);
            check(warned[0] == 0 && p.getHealth() >= max, "a hushed player is not challenged (warned " + warned[0] + " ticks)");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void quillguardPricksTheAttacker(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(1, 2, 1));
        ServerPlayer p = survivalPlayer(h);
        p.teleportTo(l, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
        LandCreature beast = spawn(l, type(HalcyonSpecies.MOSSBACK), o.getX() + 1.5, o.getY(), o.getZ() + 0.5);
        beast.setNoAi(true);
        // a new player cannot be hurt for its first 3 seconds (vanilla's spawn protection)
        h.runAfterDelay(80, () -> quillguard(h, l, p, beast));
    }

    private static void quillguard(GameTestHelper h, ServerLevel l, ServerPlayer p, LandCreature beast) {
        float before = beast.getHealth();
        p.hurt(l.damageSources().mobAttack(beast), 2f);
        float unprotected = beast.getHealth();
        p.invulnerableTime = 0;
        p.addEffect(new MobEffectInstance(WildEffects.QUILLGUARD, 200, 0));
        p.hurt(l.damageSources().mobAttack(beast), 2f);
        float after = beast.getHealth();
        Starhaven.LOG.info("[gametest] quillguard: attacker health {} -> {} (no effect) -> {} (Quillguard)", before, unprotected, after);
        leave(p);
        beast.discard();
        check(unprotected == before, "no effect, no prick");
        check(after <= before - 2f + 0.01f, "Quillguard pricks the attacker for 2: " + before + " -> " + after);
        h.succeed();
    }

    // ------------------------------------------------------------------ drops

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void everySpeciesDropsWhatItsTableSays(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        Map<String, Integer> totals = new java.util.TreeMap<>();
        int withDrops = 0;
        for (Species sp : CreatureSpecies.ALL_WORLDS) {
            EntityType<? extends Mob> type = Creatures.type(sp);
            LootTable table = l.getServer().reloadableRegistries().getLootTable(type.getDefaultLootTable());
            check(table != LootTable.EMPTY || CreatureDrops.of(sp.id()).isEmpty(), sp.id() + ": its loot table loads");
            Mob mob = type.create(l);
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            Set<String> expected = new HashSet<>(), seen = new HashSet<>();
            for (CreatureDrops.Drop d : CreatureDrops.of(sp.id())) expected.add(d.item());
            for (int roll = 0; roll < 200; roll++) {
                LootParams params = new LootParams.Builder(l).withParameter(LootContextParams.THIS_ENTITY, mob)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(at)).withParameter(LootContextParams.DAMAGE_SOURCE,
                        l.damageSources().generic()).create(LootContextParamSets.ENTITY);
                for (ItemStack s : table.getRandomItems(params)) {
                    if (s.isEmpty()) continue;                      // a 0..n count that rolled 0
                    String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
                    seen.add(id);
                    totals.merge(id, s.getCount(), Integer::sum);
                }
            }
            check(expected.containsAll(seen), sp.id() + ": drops only what the table says: " + seen + " vs " + expected);
            check(seen.containsAll(expected), sp.id() + ": every listed drop turns up in 200 kills: " + seen + " vs " + expected);
            if (!expected.isEmpty()) withDrops++;
            mob.discard();
        }
        // the brewing ingredients all come from common species (and the rare giants give nothing)
        for (Item i : List.of(WildItems.BUOYANT_GEL, WildItems.EMBER_GLAND, WildItems.SHIMMER_SCALE, WildItems.DELVER_CLAW, WildItems.PREDATOR_FANG)) {
            String id = BuiltInRegistries.ITEM.getKey(i).toString();
            long sources = CreatureDrops.all().entrySet().stream().filter(e -> e.getValue().stream().anyMatch(d -> d.item().equals(id))).count();
            check(sources >= 1, id + " drops from some species");
        }
        Starhaven.LOG.info("[gametest] drops: {} of {} species drop something; totals over 200 rolls each: {}", withDrops,
            CreatureSpecies.ALL_WORLDS.size(), totals);
        h.succeed();
    }

    // ------------------------------------------------------------------ farming at home

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void alienPlantsSpreadToTheirLiking(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(216);
        RandomSource r = RandomSource.create(7);
        // an open grass bed in the Overworld
        pad(l, o, 4, Blocks.GRASS_BLOCK.defaultBlockState());
        BlockPos sun = o.offset(-2, 0, 0), warm = o.offset(2, 0, 0);
        l.setBlock(sun, ElysianBlocks.SKYBLOSSOM.defaultBlockState(), 2);
        check(AlienFlora.problem(l, sun, AlienFlora.Liking.SUN) == null, "a sun plant under open sky can spread");
        int spread = AlienFlora.spread(l, sun, l.getBlockState(sun), AlienFlora.Liking.SUN, r);
        check(spread >= 1, "bone meal spreads the skyblossom on Overworld grass: " + spread);
        l.setBlock(warm, HalcyonBlocks.EMBERBLOOM.defaultBlockState(), 2);
        check("needs_warm".equals(AlienFlora.problem(l, warm, AlienFlora.Liking.WARM)), "a fire plant needs something hot nearby");
        l.setBlock(warm.offset(2, -1, 2), Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
        check(AlienFlora.problem(l, warm, AlienFlora.Liking.WARM) == null, "beside a magma block it can spread");
        // a shade-lover under a roof in the dark, and the same plant out in the open
        BlockPos shade = o.offset(0, 0, 3);
        l.setBlock(shade, NyxBlocks.SHADEBLOOM.defaultBlockState(), 2);
        fill(l, o.offset(-1, 3, 2), o.offset(1, 3, 4), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(-2, 0, 2), o.offset(-2, 2, 4), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(2, 0, 2), o.offset(2, 2, 4), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(-1, 0, 5), o.offset(1, 2, 5), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(-1, 0, 1), o.offset(1, 2, 1), Blocks.STONE.defaultBlockState());
        BlockPos lamp = shade.offset(1, 1, 0);
        // a hanging plant grows down from a ceiling
        BlockPos hang = o.offset(-3, 3, -3);
        l.setBlock(hang.above(), Blocks.STONE.defaultBlockState(), 2);
        l.setBlock(hang, NyxBlocks.LANTERN_POD.defaultBlockState(), 2);
        check(AlienFlora.spread(l, hang, l.getBlockState(hang), AlienFlora.Liking.HANGING, r) == 1 && l.getBlockState(hang.below()).is(NyxBlocks.LANTERN_POD),
            "bone meal lengthens a hanging pod");
        // every listed plant is placeable on ordinary dirt or grass (or in water / under a ceiling)
        int checked = 0;
        for (var e : AlienFlora.plants().entrySet()) {
            BlockState s = e.getKey().defaultBlockState();
            AlienFlora.Liking lk = e.getValue().liking();
            if (lk == AlienFlora.Liking.UNDERWATER || lk == AlienFlora.Liking.HANGING) continue;
            BlockPos t = o.offset(-3, 0, -1);
            l.setBlock(t.below(), Blocks.DIRT.defaultBlockState(), 2);
            l.setBlock(t, Blocks.AIR.defaultBlockState(), 2);
            check(s.canSurvive(l, t), BuiltInRegistries.BLOCK.getKey(e.getKey()) + " grows on Overworld dirt");
            checked++;
        }
        int placeable = checked;
        // light settles over a few ticks (the light engine runs between ticks)
        h.runAfterDelay(20, () -> {
            check(AlienFlora.problem(l, shade, AlienFlora.Liking.SHADE) == null, "a shade-lover spreads in a dark room (light "
                + l.getMaxLocalRawBrightness(shade) + ")");
            l.setBlock(lamp, Blocks.GLOWSTONE.defaultBlockState(), 2);
            h.runAfterDelay(20, () -> {
                check("needs_shade".equals(AlienFlora.problem(l, shade, AlienFlora.Liking.SHADE)), "but not beside a bright lamp (light "
                    + l.getMaxLocalRawBrightness(shade) + ")");
                Starhaven.LOG.info("[gametest] alien plants: {} spread at home; {} placeable on dirt; skyblossom spread {}",
                    AlienFlora.plants().size(), placeable, spread);
                h.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void alienCropsGrowOnFarmland(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(222);
        pad(l, o, 3, Blocks.FARMLAND.defaultBlockState());
        l.setBlock(o.offset(0, -1, 2), Blocks.WATER.defaultBlockState(), 2);
        for (int x = -3; x <= 3; x += 3) l.setBlock(o.offset(x, 1, -1), Blocks.GLOWSTONE.defaultBlockState(), 2);
        h.runAfterDelay(20, () -> crops(h, l, o));
    }

    private static void crops(GameTestHelper h, ServerLevel l, BlockPos o) {
        RandomSource r = RandomSource.create(3);
        List<BlockState> crops = List.of(HalcyonBlocks.SUNPOD_CROP.defaultBlockState(), HalcyonBlocks.THREADLEAF_CROP.defaultBlockState(),
            ElysianBlocks.VITALIS_CROP.defaultBlockState());
        int i = 0;
        for (BlockState c : crops) {
            BlockPos p = o.offset(-2 + 2 * i++, 0, 0);
            l.setBlock(p, c, 2);
            check(c.canSurvive(l, p), BuiltInRegistries.BLOCK.getKey(c.getBlock()) + " is planted on ordinary farmland");
            CropBlock crop = (CropBlock) c.getBlock();
            int ticks = 0;
            while (!crop.isMaxAge(l.getBlockState(p)) && ticks < 2000) {
                l.getBlockState(p).randomTick(l, p, r);
                ticks++;
            }
            check(crop.isMaxAge(l.getBlockState(p)), BuiltInRegistries.BLOCK.getKey(c.getBlock()) + " ripens with water and light (age "
                + crop.getAge(l.getBlockState(p)) + " after " + ticks + " random ticks, light " + l.getMaxLocalRawBrightness(p) + ")");
            Starhaven.LOG.info("[gametest] {} ripened on Overworld farmland after {} random ticks", BuiltInRegistries.BLOCK.getKey(c.getBlock()), ticks);
            // bone meal works the same way
            l.setBlock(p, c, 2);
            int meals = 0;
            while (!crop.isMaxAge(l.getBlockState(p)) && meals < 20) {
                BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), l, p);
                meals++;
            }
            check(crop.isMaxAge(l.getBlockState(p)), "bone meal ripens it: " + meals);
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void saplingsGrowTheirTrees(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        RandomSource r = RandomSource.create(11);
        List<String> grown = new ArrayList<>();
        int i = 0;
        for (Item item : WildItems.SAPLINGS) {
            AlienSapling sapling = (AlienSapling) ((net.minecraft.world.item.BlockItem) item).getBlock();
            BlockPos o = h.absolutePos(new BlockPos(0, 0, 0)).offset(i * 14 - 40, 336, 30);
            i++;
            fill(l, o.offset(-6, -1, -6), o.offset(6, -1, 6), Blocks.GRASS_BLOCK.defaultBlockState());
            fill(l, o.offset(-6, 0, -6), o.offset(6, 30, 6), Blocks.AIR.defaultBlockState());
            l.setBlock(o, sapling.defaultBlockState(), 2);
            check(sapling.defaultBlockState().canSurvive(l, o), item + " is planted on grass");
            check(sapling.roomFor(l, o), item + " has room");
            boolean ok = sapling.growTree(l, o, l.getBlockState(o), r);
            boolean log = false;
            for (BlockPos p : BlockPos.betweenClosed(o, o.offset(0, 4, 0))) {
                BlockState s = l.getBlockState(p);
                log |= s.is(BlockTags.LOGS) || s.is(HalcyonBlocks.SPOREWOOD) || s.is(ElysianBlocks.CLOUDWOOD) || s.is(ElysianBlocks.GLOWWOOD)
                    || s.is(ElysianBlocks.SPIRALPALM) || s.is(NyxBlocks.GLOOMWOOD_LOG) || s.is(NyxBlocks.LUMICAP_STEM);
            }
            check(ok && log, item + " grew its tree (grew " + ok + ", trunk " + log + ", at the foot: " + l.getBlockState(o) + ")");
            grown.add(BuiltInRegistries.ITEM.getKey(item).getPath());
            // no room: a stone slab overhead keeps it a sapling
            BlockPos o2 = o.offset(0, 0, 9);
            fill(l, o2.offset(-1, -1, -1), o2.offset(1, -1, 1), Blocks.GRASS_BLOCK.defaultBlockState());
            l.setBlock(o2, sapling.defaultBlockState(), 2);
            l.setBlock(o2.above(3), Blocks.STONE.defaultBlockState(), 2);
            check(!sapling.growTree(l, o2, l.getBlockState(o2), r) && l.getBlockState(o2).is(sapling), item + ": no room, no tree");
        }
        // four glowwood saplings in a square grow a giant glowwood
        BlockPos g = h.absolutePos(BlockPos.ZERO).offset(60, 336, 60);
        fill(l, g.offset(-8, -1, -8), g.offset(9, -1, 9), Blocks.GRASS_BLOCK.defaultBlockState());
        fill(l, g.offset(-8, 0, -8), g.offset(9, 34, 9), Blocks.AIR.defaultBlockState());
        for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) l.setBlock(g.offset(dx, 0, dz), WildBlocks.GLOWWOOD_SAPLING.defaultBlockState(), 2);
        AlienSapling glow = (AlienSapling) WildBlocks.GLOWWOOD_SAPLING;
        check(glow.growTree(l, g.offset(1, 0, 1), l.getBlockState(g.offset(1, 0, 1)), r), "the square grows");
        int trunk = 0;
        for (int y = 0; y < 20; y++) if (l.getBlockState(g.offset(0, y, 0)).is(ElysianBlocks.GLOWWOOD) && l.getBlockState(g.offset(1, y, 1)).is(ElysianBlocks.GLOWWOOD)) trunk++;
        check(trunk >= 18, "a 2x2 giant glowwood trunk at least 18 tall: " + trunk);
        // a shade-lover in bright light says so (and stays a sapling)
        AlienSapling gloom = (AlienSapling) WildBlocks.GLOOMWOOD_SAPLING;
        BlockPos s = g.offset(0, 0, 12);
        l.setBlock(s.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        l.setBlock(s, gloom.defaultBlockState(), 2);
        l.setBlock(s.offset(1, 0, 0), Blocks.GLOWSTONE.defaultBlockState(), 2);
        int trunkTall = trunk;
        h.runAfterDelay(20, () -> {
            check("needs_shade".equals(gloom.problem(l, s)), "a gloomwood sapling by a lamp needs shade: " + gloom.problem(l, s));
            Starhaven.LOG.info("[gametest] saplings grew: {}; giant glowwood trunk {} tall", grown, trunkTall);
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ cooking and brewing

    @GameTest(template = EMPTY_STRUCTURE)
    public void galleyCooksEveryRecipe(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        l.setBlock(at, WildBlocks.GALLEY.defaultBlockState(), 3);
        GalleyBlockEntity be = (GalleyBlockEntity) l.getBlockEntity(at);
        check(be != null, "the galley has its block entity");
        List<String> cooked = new ArrayList<>();
        for (GalleyRecipes.Recipe recipe : GalleyRecipes.all()) {
            for (int i = 0; i < GalleyBlockEntity.SIZE; i++) be.items().setItem(i, ItemStack.EMPTY);
            // the parts in reverse order (order does not matter)
            for (int k = 0; k < recipe.parts().size(); k++) {
                GalleyRecipes.Part part = recipe.parts().get(k);
                Item item = part.items().get(part.items().size() - 1);
                be.items().setItem(recipe.parts().size() - 1 - k, new ItemStack(item, part.count()));
            }
            if (recipe.bowl()) be.items().setItem(GalleyBlockEntity.SLOT_BOWL, new ItemStack(Items.BOWL, 2));
            check(be.current() == recipe, recipe.id() + ": recognised from its ingredients (got " + (be.current() == null ? null : be.current().id()) + ")");
            for (int t = 0; t < recipe.ticks(); t++) be.tick();
            ItemStack out = be.items().getItem(GalleyBlockEntity.SLOT_OUT);
            check(out.is(recipe.result().get()) && out.getCount() == recipe.count(), recipe.id() + ": cooked " + out);
            for (int i = 0; i < GalleyBlockEntity.INPUTS; i++) check(be.items().getItem(i).isEmpty(), recipe.id() + ": ingredients used up");
            if (recipe.bowl()) check(be.items().getItem(GalleyBlockEntity.SLOT_BOWL).getCount() == 1, recipe.id() + ": one bowl used");
            cooked.add(recipe.id());
        }
        // a wrong mix cooks nothing; a missing bowl cooks nothing
        for (int i = 0; i < GalleyBlockEntity.SIZE; i++) be.items().setItem(i, ItemStack.EMPTY);
        be.items().setItem(0, new ItemStack(WildItems.RAW_GRAZER_MEAT));
        be.items().setItem(1, new ItemStack(Items.DIRT));
        check(be.current() == null, "an extra item spoils the recipe");
        be.items().setItem(1, new ItemStack(HalcyonItems.SUNPOD));
        be.items().setItem(2, new ItemStack(Items.CARROT));
        check(be.current() == null, "a stew needs its bowl");
        // food values: between raw meat and a golden carrot, none better than vanilla's best
        for (Item food : WildItems.FOODS) {
            var props = food.components().get(DataComponents.FOOD);
            check(props != null && props.nutrition() >= 2 && props.nutrition() <= 10 && props.saturation() <= 16, food + " has sensible food values");
        }
        Starhaven.LOG.info("[gametest] galley cooked {} recipes: {}; {} foods checked", cooked.size(), cooked, WildItems.FOODS.size());
        l.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void alienBrewingWorks(GameTestHelper h) {
        var brewing = h.getLevel().potionBrewing();
        for (WildPotions.Mix m : WildPotions.MIXES) {
            ItemStack in = PotionContents.createItemStack(Items.POTION, m.from());
            check(brewing.isIngredient(new ItemStack(m.ingredient())), m.ingredient() + " is a brewing ingredient");
            ItemStack out = brewing.mix(new ItemStack(m.ingredient()), in);
            var contents = out.get(DataComponents.POTION_CONTENTS);
            check(contents != null && contents.potion().isPresent() && contents.potion().get().equals(m.to()),
                m.ingredient() + " + " + m.from().getRegisteredName() + " -> " + m.to().getRegisteredName() + " (got " + contents + ")");
            // splash versions brew with gunpowder, as in vanilla
            ItemStack splash = brewing.mix(new ItemStack(Items.GUNPOWDER), PotionContents.createItemStack(Items.POTION, m.to()));
            check(splash.is(Items.SPLASH_POTION), m.to().getRegisteredName() + " splashes");
        }
        for (var p : WildPotions.bases()) {
            for (MobEffectInstance e : p.value().getEffects()) {
                check(e.getDuration() >= 60 * 20 && e.getDuration() <= 8 * 60 * 20, p.getRegisteredName() + ": a vanilla-like duration");
                check(!e.getEffect().equals(MobEffects.WATER_BREATHING), "no potion stands in for oxygen");
            }
        }
        Starhaven.LOG.info("[gametest] brewing: {} steps, {} new potion types", WildPotions.MIXES.size(), WildPotions.bases().size());
        h.succeed();
    }

    // ------------------------------------------------------------------ the discovery log

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void discoveryLogListsWhatYouMet(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(226);
        pad(l, o, 6, HalcyonBlocks.VIRIDIA_SOIL.defaultBlockState());
        ServerPlayer p = survivalPlayer(h);
        p.teleportTo(l, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, 0, 0);
        int before = DiscoveryLog.entries(p, DiscoveryLog.Category.CREATURES, false).size();
        int total = DiscoveryLog.entries(p, DiscoveryLog.Category.CREATURES, true).size();
        LandCreature moss = spawn(l, type(HalcyonSpecies.MOSSBACK), o.getX() + 4.5, o.getY(), o.getZ() + 0.5);
        moss.setNoAi(true);
        Encounters.sightings(p);
        var seen = DiscoveryLog.entries(p, DiscoveryLog.Category.CREATURES, false);
        check(seen.size() == before + 1 && seen.stream().anyMatch(e -> e.id().equals("mossback") && e.state() == DiscoveryLog.State.SEEN),
            "meeting a Mossback lists it as seen: " + seen.stream().map(e -> e.id() + "/" + e.state()).toList());
        Discoveries.discover(p, Discoveries.byId("creature_mossback").orElseThrow());
        var known = DiscoveryLog.entries(p, DiscoveryLog.Category.CREATURES, false).stream().filter(e -> e.id().equals("mossback")).findFirst().orElseThrow();
        check(known.state() == DiscoveryLog.State.KNOWN && known.text().getString().contains("neutral")
            && known.text().getString().contains(WildItems.RAW_GRAZER_MEAT.getDescription().getString()),
            "scanned: catalogued with temperament and drops: " + known.text().getString());
        check(total == CreatureSpecies.ALL_WORLDS.size(), "the completionist view lists every species: " + total);
        // a plant carried home is found
        p.getInventory().add(new ItemStack(WildItems.GLOOMWOOD_SAPLING));
        p.getInventory().add(new ItemStack(HalcyonItems.SUNPOD_SEEDS));
        Encounters.finds(p);
        var plants = DiscoveryLog.entries(p, DiscoveryLog.Category.PLANTS, false);
        check(plants.size() == 2, "two plants found: " + plants.stream().map(DiscoveryLog.Entry::id).toList());
        int[] prog = DiscoveryLog.progress(p, DiscoveryLog.Category.PLANTS);
        check(prog[0] == 2 && prog[1] == DiscoveryLog.plantItems().size(), "plants 2 / " + prog[1]);
        // the worlds list the Overworld; geology lists the landforms only in the completionist view
        check(DiscoveryLog.entries(p, DiscoveryLog.Category.WORLDS, false).stream().anyMatch(e -> e.id().equals("earth")), "Earth is visited");
        var geo = DiscoveryLog.entries(p, DiscoveryLog.Category.GEOLOGY, true);
        check(geo.stream().filter(e -> e.id().startsWith("landform_")).count() == Landforms.ALL.size(), "every landform is in the complete geology list");
        check(geo.stream().noneMatch(e -> e.id().startsWith("creature_")), "no animals under geology");
        // nothing of a place the player has not learned of is listed, even in the completionist view
        for (var e : DiscoveryLog.entries(p, DiscoveryLog.Category.WORLDS, true)) {
            com.starhaven.world.Planets.byId(e.id()).ifPresent(pl -> check(com.starhaven.deepspace.DeepSpacePlaces.visibleTo(p, pl),
                e.id() + " is hidden until learned of"));
        }
        Starhaven.LOG.info("[gametest] discovery log: creatures {} / {}, plants {} / {}, geology {} entries ({} landforms), worlds {}",
            DiscoveryLog.progress(p, DiscoveryLog.Category.CREATURES)[0], total, prog[0], prog[1], geo.size(), Landforms.ALL.size(),
            DiscoveryLog.entries(p, DiscoveryLog.Category.WORLDS, true).size());
        moss.discard();
        leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void odysseyGalleyAnchorIsTheCooker(GameTestHelper h) {
        var a = OdysseyFitout.GALLEY;
        BlockState designed = OdysseyInterior.designed(a.x(), a.y(), a.z());
        check(designed.is(Blocks.SMOKER) || designed.isAir() || designed.is(WildBlocks.GALLEY),
            "the galley anchor is the designed cooker on the galley counter: " + designed);
        check(ModItems.PDA != null && BuiltInRegistries.BLOCK.getKey(WildBlocks.GALLEY).equals(ResourceLocation.fromNamespaceAndPath("starhaven", "galley")),
            "the galley id");
        h.succeed();
    }
}
