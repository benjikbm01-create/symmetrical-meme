package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientItems;
import com.starhaven.ancient.block.GuardianCoreBlockEntity;
import com.starhaven.ancient.block.ReliquaryBlock;
import com.starhaven.ancient.entity.AncientGuardian;
import com.starhaven.ancient.entity.BastionEngine;
import com.starhaven.ancient.entity.GyreWarden;
import com.starhaven.ancient.entity.Hollowmaw;
import com.starhaven.ancient.ruin.RuinPlan;
import com.starhaven.survival.Oxygen;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Suits;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Stage 7E encounter check ({@code ./gradlew runEncounterCheck}, a fresh world in build/encountercheck): each great
 * guardian is fought on a dedicated server by two scripted players ("bots": server-side players on an embedded
 * connection — no real client; their movement is simulated by ticking them as a client's movement packets would). The
 * harness places each great site's real plan (the same code the world generator uses) at a far spot of its own world.
 *
 * <p>Per guardian: the bots wear spacesuits (life support and radiation shielding), carry a diamond sword (Sharpness
 * III), a shield and a bow. They read the guardian's announced attack exactly as a player reads the wind-up on screen:
 * step out of a marked area, jump a ring, raise the shield against a blockable blow or projectile, get out of reach of
 * a blast, and attack when it lies open. Every guardian is first fought by bots that do not dodge (a lost fight: its
 * attacks must land, both die, the fight must reset), then by dodging bots; at the first guardian one of them
 * disconnects mid-fight and comes back. After each
 * win both bots claim the reliquary twice (the second claim must give nothing) and a third, absent player must get
 * nothing. Writes encounter-report.txt, then stops; exit code 0 only if every check passed.
 */
public final class EncounterCheck implements ModInitializer {

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;

    // the fight under way
    private record Site(String boss, String world, String design, int[] at) {}

    private static final List<Site> SITES = List.of(
        new Site("bastion_engine", "mars", "bastion", new int[]{30000, 30000}),
        new Site("hollowmaw", "viridia", "hollow_temple", new int[]{30000, 30000}),
        new Site("gyre_warden", "jupiter_orbit", "citadel", new int[]{30000, 30000}));

    private int site = -1, attempt, tick, phaseTick;
    private boolean dodge;
    private ServerLevel level;
    private GuardianCoreBlockEntity core;
    private BlockPos spawn;
    private final List<ServerPlayer> bots = new ArrayList<>();
    private final List<GameProfile> profiles = new ArrayList<>();
    private final Map<UUID, Float> lastHealth = new LinkedHashMap<>();
    private final Map<UUID, Float> taken = new LinkedHashMap<>();
    private final Map<String, Integer> sources = new java.util.TreeMap<>();
    // the moves each guardian used across all its attempts (idle excluded)
    private final java.util.Set<Integer> moves = new java.util.TreeSet<>();
    private int jumpUntilA, jumpUntilB;
    private boolean bDisconnected, bBack;
    private int disconnectTick, lostFights;
    private float startMax;
    private Map<String, Integer> hitsBefore;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.encountercheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            report.add("Stage 7E guardian encounter check: two scripted players per guardian (server-side bots on an embedded connection)");
            nextSite();
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            try {
                if (server != null && site >= 0 && site < SITES.size()) step();
            } catch (Throwable t) {
                Starhaven.LOG.error("[encounter] crashed", t);
                check(false, "no exception: " + t);
                finish();
            }
        });
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        Starhaven.LOG.info("[encounter] {}{}", c ? "PASS " : "FAIL ", what);
        if (!c) ok = false;
    }

    // ------------------------------------------------------------------ set-up

    private void nextSite() {
        for (ServerPlayer p : bots) server.getPlayerList().remove(p);
        bots.clear();
        profiles.clear();
        site++;
        if (site >= SITES.size()) {
            finish();
            return;
        }
        Site s = SITES.get(site);
        String only = System.getProperty("starhaven.encountersites", "");
        if (!only.isEmpty() && !List.of(only.split(",")).contains(s.boss())) {
            report.add("(skipped " + s.boss() + ": -Dstarhaven.encountersites=" + only + ")");
            nextSite();
            return;
        }
        level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Starhaven.id(s.world())));
        int x = s.at()[0], z = s.at()[1];
        level.getChunk(x >> 4, z >> 4);
        int y = s.world().endsWith("_orbit") ? 100 : level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos origin = new BlockPos(x, y, z);
        RuinPlan plan = AncientGameTests.placeRuin(level, s.design(), s.world(), origin, 4242L);
        RuinPlan.Room arena = plan.rooms().stream().filter(r -> r.kind() == RuinPlan.Kind.ARENA).findFirst().orElseThrow();
        core = (GuardianCoreBlockEntity) level.getBlockEntity(arena.controller());
        check(core != null && core.arena() != null, s.boss() + ": the great site is placed and its core configured (" + origin.toShortString() + ")");
        spawn = BlockPos.containing(core.arena().getCenter().getX(), core.arena().minY(), core.arena().getCenter().getZ());
        report.add(String.format("== %s in %s (the %s plan at %s)", s.boss(), s.world(), s.design(), origin.toShortString()));
        attempt = 0;
        lostFights = 0;
        moves.clear();
        startAttempt(false);     // every guardian is first fought by bots that never dodge: it must win and reset
    }

    private void startAttempt(boolean dodging) {
        attempt++;
        dodge = dodging;
        tick = 0;
        phaseTick = 0;
        bDisconnected = bBack = false;
        hitsBefore = new LinkedHashMap<>(AncientGuardian.HITS);
        taken.clear();
        sources.clear();
        if (bots.isEmpty()) {
            for (String n : List.of("bot-a", "bot-b")) {
                GameProfile gp = new GameProfile(UUID.randomUUID(), n + "-" + site);
                profiles.add(gp);
                bots.add(connect(gp));
            }
        } else {
            for (int i = 0; i < bots.size(); i++) {
                ServerPlayer p = bots.get(i);
                if (!p.isAlive() || p.isRemoved()) bots.set(i, respawn(p));
            }
        }
        for (int i = 0; i < bots.size(); i++) kit(bots.get(i), i);
        report.add(String.format("  attempt %d: bots %s", attempt, dodging ? "read the wind-ups and dodge" : "stand and fight (no dodging)"));
    }

    /** Respawns a dead bot as the client's respawn request does (which also hands the connection to the new body). */
    private ServerPlayer respawn(ServerPlayer dead) {
        ServerPlayer p = server.getPlayerList().respawn(dead, false, Entity.RemovalReason.KILLED);
        p.connection.player = p;
        return p;
    }

    private ServerPlayer connect(GameProfile gp) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(gp, false);
        ServerPlayer p = new ServerPlayer(server, server.overworld(), gp, cookie.clientInformation());
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        server.getPlayerList().placeNewPlayer(c, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private void kit(ServerPlayer p, int i) {
        p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        ItemStack chest = new ItemStack(ModItems.SPACESUIT_CHESTPLATE);
        p.setItemSlot(EquipmentSlot.CHEST, chest);
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        Suits.install(p, Suits.LIFE_SUPPORT);
        Suits.install(p, Suits.RADIATION_SHIELDING);
        ItemStack tank = new ItemStack(ModItems.OXYGEN_TANK);
        if (Oxygen.capacity(tank) > 0) Oxygen.setStored(tank, Oxygen.capacity(tank));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(server.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SHARPNESS), 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        p.getInventory().add(tank);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        double dx = i == 0 ? 4.5 : -4.5;
        p.teleportTo(level, spawn.getX() + dx + 0.5, spawn.getY() + 0.1, spawn.getZ() - 6.5, 0, 0);
        // a real client acknowledges the dimension change; until then the server treats the player as changing
        // dimension and every hit on it fails. The bots have no client, so they acknowledge here.
        p.hasChangedDimension();
        lastHealth.put(p.getUUID(), p.getHealth());
        taken.put(p.getUUID(), 0f);
    }

    // ------------------------------------------------------------------ the fight, tick by tick

    private void step() {
        tick++;
        Site s = SITES.get(site);
        // the bots' bodies move as a client's would (their movement is simulated here)
        for (ServerPlayer p : bots) {
            if (p.isRemoved() || !server.getPlayerList().getPlayers().contains(p)) continue;
            if (tick % 20 == 0) AncientGameTests.keepAlive(p);
            if (!p.isAlive()) continue;
            p.doTick();
            float h = p.getHealth(), before = lastHealth.getOrDefault(p.getUUID(), h);
            if (h < before) {
                taken.merge(p.getUUID(), before - h, Float::sum);
                var src = p.getLastDamageSource();
                sources.merge(src == null ? "?" : src.getMsgId(), 1, Integer::sum);
            }
            lastHealth.put(p.getUUID(), h);
        }
        AncientGuardian g = core.guardian(level);
        if (g == null && tick % 400 == 0) {
            StringBuilder sb = new StringBuilder();
            for (ServerPlayer p : bots)
                sb.append(String.format(" [%s alive=%s removed=%s listed=%s in=%s at %s mode=%s]", p.getGameProfile().getName(), p.isAlive(), p.isRemoved(),
                    server.getPlayerList().getPlayers().contains(p), p.level().dimension().location(), p.blockPosition().toShortString(), p.gameMode.getGameModeForPlayer()));
            Starhaven.LOG.info("[encounter] tick {} no guardian; core state {} arena {}{}", tick, core.state(), core.arena(), sb);
        }
        if (g != null && startMax == 0) {
            startMax = g.getMaxHealth();
            report.add(String.format("    the guardian rose after %d ticks with %.0f health (scaled for %d players)", tick, startMax, g.scaledFor()));
        }
        if (g != null) {
            if (g.attack() != 0) moves.add(g.attack());
            for (int i = 0; i < bots.size(); i++) drive(bots.get(i), i, g, s);
            // the disconnect: bot b drops out once the guardian is down to 60 %, and comes back 15 s later
            if (dodge && attempt >= 1 && site == 0 && !bDisconnected && g.getHealth() < g.getMaxHealth() * 0.6f && bots.size() > 1) {
                ServerPlayer b = bots.get(1);
                server.getPlayerList().remove(b);
                bDisconnected = true;
                disconnectTick = tick;
                report.add(String.format("    tick %d: bot b disconnects mid-fight (guardian at %.0f%%)", tick, 100 * g.getHealth() / g.getMaxHealth()));
            }
        }
        if (bDisconnected && !bBack && tick - disconnectTick >= 300) {
            ServerPlayer b2 = connect(profiles.get(1));
            bots.set(1, b2);
            kit(b2, 1);
            bBack = true;
            check(core.state() == GuardianCoreBlockEntity.ACTIVE, s.boss() + ": the fight went on while bot b was away");
            report.add(String.format("    tick %d: bot b reconnects and rejoins", tick));
        }
        // outcomes
        boolean allDown = bots.stream().allMatch(p -> !p.isAlive() || p.isRemoved());
        if (core.state() == GuardianCoreBlockEntity.DEFEATED) {
            won(s);
        } else if (!dodge && allDown) {
            if (phaseTick == 0) {
                phaseTick = tick;
                report.add(String.format("    tick %d: both bots are dead", tick));
            }
            if (core.state() == GuardianCoreBlockEntity.DORMANT) {
                int waited = tick - phaseTick;
                check(waited >= GuardianCoreBlockEntity.RESET_TICKS - 20, s.boss() + ": the lost fight resets once the arena is empty ("
                    + waited + " ticks after the last death)");
                check(core.guardian(level) == null, s.boss() + ": the guardian is gone after the reset");
                check(core.eligible().isEmpty(), s.boss() + ": nobody is eligible after a lost fight");
                hits("lost fight");
                check(landed() > 0, s.boss() + ": the guardian's attacks land on players who do not dodge (" + landed() + " hits)");
                lostFights++;
                startMax = 0;
                startAttempt(true);
            }
        } else if (tick > 9000) {
            check(false, s.boss() + ": the fight ended within 7.5 minutes (guardian at " + (g == null ? "?" : String.format("%.0f", g.getHealth())) + ")");
            nextSite();
        }
    }

    private int landed() {
        int n = 0;
        for (var e : AncientGuardian.HITS.entrySet()) n += Math.max(0, e.getValue() - hitsBefore.getOrDefault(e.getKey(), 0));
        return n;
    }

    private void hits(String what) {
        Map<String, Integer> d = new LinkedHashMap<>();
        AncientGuardian.HITS.forEach((k, v) -> {
            int b = hitsBefore.getOrDefault(k, 0);
            if (v > b) d.put(k, v - b);
        });
        StringBuilder sb = new StringBuilder("    " + what + ": landed hits by attack " + d + "; damage taken");
        for (var e : taken.entrySet()) sb.append(String.format(" %.0f", e.getValue()));
        sb.append("; damage by source ").append(sources);
        report.add(sb.toString());
    }

    private void won(Site s) {
        report.add(String.format("    tick %d: the guardian falls (%.1f s)", tick, tick / 20.0));
        hits("won fight");
        check(dodge, s.boss() + ": the win came from bots that read the wind-ups (attempt " + attempt + ")");
        check(lostFights > 0, s.boss() + ": the lost fight came first and reset");
        int[] main = switch (s.boss()) {
            case "bastion_engine" -> new int[]{BastionEngine.SLAM, BastionEngine.WAVE, BastionEngine.SPIN, BastionEngine.CALL};
            case "hollowmaw" -> new int[]{Hollowmaw.BURROW, Hollowmaw.SPIT, Hollowmaw.LUNGE};
            default -> new int[]{GyreWarden.VOLLEY, GyreWarden.PULSE, GyreWarden.DESCEND, GyreWarden.SWEEP};
        };
        boolean all = true;
        for (int m : main) all &= moves.contains(m);
        check(all, s.boss() + ": every one of its moves came up during the attempts (" + moves + ")");
        if (site == 0) check(bDisconnected && bBack, s.boss() + ": bot b disconnected mid-fight and came back");
        int fromGuardian = sources.entrySet().stream().filter(e -> !e.getKey().equals("player")).mapToInt(Map.Entry::getValue).sum();
        report.add(String.format("    the dodging bots were still hit %d times by the guardian and its allies (%d of them by the guardian's own attacks)",
            fromGuardian, landed()));
        // claims: both bots (b reconnected keeps its right), twice each; a player who never fought gets nothing
        ReliquaryBlock.Entity rel = (ReliquaryBlock.Entity) level.getBlockEntity(core.reliquary());
        check(rel != null, s.boss() + ": the reliquary is there");
        int unique = 0;
        for (ServerPlayer p : bots) {
            if (p.isRemoved() || !p.isAlive()) p = respawn(p);
            check(core.isEligible(p.getUUID()), s.boss() + ": " + p.getGameProfile().getName() + " is eligible");
            boolean first = rel.claim(level, p), second = rel.claim(level, p);
            check(first && !second, s.boss() + ": " + p.getGameProfile().getName() + " claims once and only once");
            for (ItemStack st : p.getInventory().items) if (st.is(AncientItems.ENGINE_HAMMER) || st.is(AncientItems.HOLLOWMAW_CARAPACE) || st.is(AncientItems.GYRE_BOW)) unique++;
        }
        check(unique == bots.size(), s.boss() + ": each bot got exactly one unique reward (" + unique + ")");
        ServerPlayer stranger = connect(new GameProfile(UUID.randomUUID(), "stranger-" + site));
        stranger.teleportTo(level, spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5, 0, 0);
        check(!rel.claim(level, stranger), s.boss() + ": a player who did not fight gets nothing");
        server.getPlayerList().remove(stranger);
        check(com.starhaven.ancient.ruin.RuinState.get(level).isComplete(core.roomKey()), s.boss() + ": the arena's ward is lifted for good");
        startMax = 0;
        nextSite();
    }

    /** One bot's choice this tick: dodge what is coming, else close in and strike (or shoot at a floating guardian). */
    private void drive(ServerPlayer p, int i, AncientGuardian g, Site s) {
        if (p.isRemoved() || !p.isAlive()) return;
        Vec3 me = p.position(), him = g.position();
        int a = g.attack(), t = g.attackTicks();
        Vec3 away = me.subtract(him).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-4) away = new Vec3(1, 0, 0);
        away = away.normalize();
        boolean shield = false, hold = false;
        Vec3 move = null;
        if (dodge) {
            if (g instanceof BastionEngine be) {
                if (a == BastionEngine.SLAM && be.slamTarget() != null && t > 4 && flat(me, be.slamTarget()) < BastionEngine.SLAM_RADIUS + 1.2) {
                    Vec3 off = me.subtract(be.slamTarget()).multiply(1, 0, 1);
                    move = (off.lengthSqr() < 0.04 ? new Vec3(-away.z, 0, away.x) : off).normalize();
                }
                if (a == BastionEngine.WAVE && t >= BastionEngine.WAVE_WINDUP) {
                    double r = 1.5 + (t - BastionEngine.WAVE_WINDUP) * BastionEngine.WAVE_SPEED;
                    if (Math.abs(flat(me, him) - r) < 1.6) jump(p);
                }
                if (a == BastionEngine.SPIN) shield = true;
            } else if (g instanceof Hollowmaw m) {
                if (a == Hollowmaw.BURROW && m.mark() != null) {
                    // off the marked ring and stay off it until it bursts (never walk back in to chase it)
                    // (standing on the very centre: any way out will do — sideways from the guardian)
                    Vec3 off = me.subtract(m.mark()).multiply(1, 0, 1);
                    if (off.lengthSqr() < 0.04) off = new Vec3(-away.z, 0, away.x);
                    if (flat(me, m.mark()) < Hollowmaw.ERUPT_RADIUS + 1.5) move = off.normalize();
                    else hold = true;
                }
                if (a == Hollowmaw.SPIT || a == Hollowmaw.LUNGE) shield = true;
            } else if (g instanceof GyreWarden) {
                if (a == GyreWarden.VOLLEY) shield = true;
                if (a == GyreWarden.PULSE && flat(me, him) < GyreWarden.PULSE_RADIUS + 3) move = away;
                if (a == GyreWarden.SWEEP && t >= GyreWarden.SWEEP_WINDUP) {
                    double r = 1.6 + (t - GyreWarden.SWEEP_WINDUP) * GyreWarden.SWEEP_SPEED;
                    if (Math.abs(flat(me, new Vec3(g.getX(), me.y, g.getZ())) - r) < 1.6) jump(p);
                }
            }
        }
        if (shield) {
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, g.position().add(0, 1, 0));
            if (!p.isUsingItem()) p.startUsingItem(InteractionHand.OFF_HAND);
        } else if (p.isUsingItem()) {
            p.stopUsingItem();
        }
        double dist = flat(me, him) - g.getBbWidth() / 2;
        if (move == null && !shield && !hold) {
            // keep to striking distance; stay out of the spin's reach when it is coming
            double want = 2.2;
            if (dist > want) move = away.scale(-1);
        }
        if (move != null) {
            Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(move.x * 0.3, v.y, move.z * 0.3);
            p.hurtMarked = false;
        }
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, g.position().add(0, g.getBbHeight() / 2, 0));
        // strike when in reach and the arm is ready; shoot when it floats out of reach
        boolean high = g.getY() - p.getY() > 2.5;
        if (!shield && !high && dist < 3.0 && p.getAttackStrengthScale(0.5f) >= 0.95f) {
            p.attack(g);
            p.swing(InteractionHand.MAIN_HAND);
        } else if (!shield && high && tick % 20 == i * 10) {
            Arrow arrow = new Arrow(level, p, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
            Vec3 to = g.position().add(0, g.getBbHeight() / 2, 0).subtract(p.getEyePosition());
            arrow.shoot(to.x, to.y + to.horizontalDistance() * 0.05, to.z, 3.0f, 1.0f);
            arrow.setCritArrow(true);
            level.addFreshEntity(arrow);
        }
    }

    private void jump(ServerPlayer p) {
        if (p.onGround()) p.jumpFromGround();
    }

    private static double flat(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void finish() {
        site = SITES.size();
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("encounter-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[encounter] could not write the report", e);
        }
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "encounter-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.halt(false);
    }
}
