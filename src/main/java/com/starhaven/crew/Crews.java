package com.starhaven.crew;

import com.starhaven.Starhaven;
import com.starhaven.discovery.Discoveries;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Crews (Stage 5): a simple, explicit way for friends to play as one expedition. A player creates a crew in the PDA,
 * invites others (who accept in their PDA), and from then on the crew shares research (finish a study once, everyone
 * in the crew knows it), crew-access landing pads and crew-access spacecraft. Leaving keeps everything you learned.
 * One crew per player. No land claims, no ranks beyond the founder (who can rename it and remove members).
 */
public final class Crews extends SavedData {

    private static final String NAME = "starhaven_crews";

    public static final class Crew {
        public final int id;
        public String name;
        public UUID founder;
        public final Set<UUID> members = new LinkedHashSet<>();
        public final Set<UUID> invites = new LinkedHashSet<>();
        /** Display names as last seen (offline members still show by name). */
        public final Map<UUID, String> names = new LinkedHashMap<>();

        Crew(int id, String name, UUID founder) {
            this.id = id;
            this.name = name;
            this.founder = founder;
        }
    }

    private final Map<Integer, Crew> crews = new LinkedHashMap<>();
    private int nextId = 1;

    public static Crews get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Crews::new, Crews::load, null), NAME);
    }

    @Nullable
    public Crew crewOf(UUID player) {
        for (Crew c : crews.values()) if (c.members.contains(player)) return c;
        return null;
    }

    public List<Crew> invitesFor(UUID player) {
        List<Crew> out = new ArrayList<>();
        for (Crew c : crews.values()) if (c.invites.contains(player)) out.add(c);
        return out;
    }

    public Crew crew(int id) {
        return crews.get(id);
    }

    /** Whether two players are in the same crew (a player is always "crew" of themself). */
    public boolean sameCrew(@Nullable UUID a, @Nullable UUID b) {
        if (a == null || b == null) return false;
        if (a.equals(b)) return true;
        Crew c = crewOf(a);
        return c != null && c.members.contains(b);
    }

    // ------------------------------------------------------------------ actions (all server-side, validated here)

    public Component create(ServerPlayer player, String name) {
        if (crewOf(player.getUUID()) != null) return msg("crew.starhaven.already_in", ChatFormatting.GOLD);
        String n = clean(name, player.getGameProfile().getName() + "'s crew");
        Crew c = new Crew(nextId++, n, player.getUUID());
        c.members.add(player.getUUID());
        c.names.put(player.getUUID(), player.getGameProfile().getName());
        crews.put(c.id, c);
        setDirty();
        Starhaven.LOG.info("[crew] {} founded crew {} '{}'", player.getGameProfile().getName(), c.id, n);
        return Component.translatable("crew.starhaven.created", n).withStyle(ChatFormatting.GREEN);
    }

    public Component invite(ServerPlayer player, ServerPlayer target) {
        Crew c = crewOf(player.getUUID());
        if (c == null) return msg("crew.starhaven.no_crew", ChatFormatting.GOLD);
        if (crewOf(target.getUUID()) != null) return Component.translatable("crew.starhaven.target_in_crew", target.getGameProfile().getName()).withStyle(ChatFormatting.GOLD);
        c.invites.add(target.getUUID());
        c.names.put(target.getUUID(), target.getGameProfile().getName());
        setDirty();
        target.displayClientMessage(Component.translatable("crew.starhaven.invited_you", player.getGameProfile().getName(), c.name)
            .withStyle(ChatFormatting.AQUA), false);
        return Component.translatable("crew.starhaven.invite_sent", target.getGameProfile().getName()).withStyle(ChatFormatting.GREEN);
    }

    public Component accept(ServerPlayer player, int crewId) {
        Crew c = crews.get(crewId);
        if (c == null || !c.invites.contains(player.getUUID())) return msg("crew.starhaven.no_invite", ChatFormatting.GOLD);
        if (crewOf(player.getUUID()) != null) return msg("crew.starhaven.already_in", ChatFormatting.GOLD);
        c.invites.remove(player.getUUID());
        c.members.add(player.getUUID());
        c.names.put(player.getUUID(), player.getGameProfile().getName());
        for (Crew other : crews.values()) other.invites.remove(player.getUUID());
        setDirty();
        shareResearch(player.server, c);
        for (ServerPlayer p : online(player.server, c)) {
            p.displayClientMessage(Component.translatable("crew.starhaven.joined", player.getGameProfile().getName(), c.name).withStyle(ChatFormatting.GREEN), false);
        }
        Starhaven.LOG.info("[crew] {} joined crew {} '{}'", player.getGameProfile().getName(), c.id, c.name);
        return Component.translatable("crew.starhaven.welcome", c.name).withStyle(ChatFormatting.GREEN);
    }

    public Component decline(ServerPlayer player, int crewId) {
        Crew c = crews.get(crewId);
        if (c != null && c.invites.remove(player.getUUID())) setDirty();
        return msg("crew.starhaven.declined", ChatFormatting.GRAY);
    }

    public Component leave(ServerPlayer player) {
        Crew c = crewOf(player.getUUID());
        if (c == null) return msg("crew.starhaven.no_crew", ChatFormatting.GOLD);
        c.members.remove(player.getUUID());
        if (c.members.isEmpty()) crews.remove(c.id);
        else if (player.getUUID().equals(c.founder)) c.founder = c.members.iterator().next();
        setDirty();
        return Component.translatable("crew.starhaven.left", c.name).withStyle(ChatFormatting.GRAY);
    }

    public Component remove(ServerPlayer player, UUID member) {
        Crew c = crewOf(player.getUUID());
        if (c == null || !player.getUUID().equals(c.founder) || member.equals(player.getUUID())) return msg("crew.starhaven.founder_only", ChatFormatting.GOLD);
        c.members.remove(member);
        c.invites.remove(member);
        setDirty();
        return Component.translatable("crew.starhaven.removed", c.names.getOrDefault(member, "?")).withStyle(ChatFormatting.GRAY);
    }

    public Component rename(ServerPlayer player, String name) {
        Crew c = crewOf(player.getUUID());
        if (c == null || !player.getUUID().equals(c.founder)) return msg("crew.starhaven.founder_only", ChatFormatting.GOLD);
        c.name = clean(name, c.name);
        setDirty();
        return Component.translatable("crew.starhaven.renamed", c.name).withStyle(ChatFormatting.GREEN);
    }

    // ------------------------------------------------------------------ shared research

    /** Research ids are "research_<topic>" discoveries: a crew pools them (both ways) when someone joins. */
    public static boolean isResearch(String discovery) {
        return discovery.startsWith("research_") || discovery.startsWith("survey_");
    }

    /** Pools every online member's research into every online member (offline members catch up on login). */
    public void shareResearch(MinecraftServer server, Crew c) {
        Set<String> pooled = new LinkedHashSet<>();
        List<ServerPlayer> online = online(server, c);
        for (ServerPlayer p : online) {
            for (String d : Discoveries.all(p)) if (isResearch(d)) pooled.add(d);
        }
        for (ServerPlayer p : online) {
            for (String d : pooled) {
                if (!Discoveries.knows(p, d)) {
                    Discoveries.unlock(p, d);
                    if (d.startsWith("survey_")) continue;   // map markers arrive quietly
                    p.displayClientMessage(Component.translatable("crew.starhaven.research_shared", Component.translatable("research.starhaven." + d))
                        .withStyle(ChatFormatting.AQUA), false);
                }
            }
        }
    }

    /** A member finished a study: everyone online in the crew learns it now. */
    public static void researchCompleted(ServerPlayer player, String research) {
        Crews crews = get(player.server);
        Crew c = crews.crewOf(player.getUUID());
        if (c == null) return;
        for (ServerPlayer p : online(player.server, c)) {
            if (p != player && !Discoveries.knows(p, research)) {
                Discoveries.unlock(p, research);
                p.displayClientMessage(Component.translatable("crew.starhaven.research_from", player.getGameProfile().getName(),
                    Component.translatable("research.starhaven." + research)).withStyle(ChatFormatting.AQUA), false);
            }
        }
    }

    public static List<ServerPlayer> online(MinecraftServer server, Crew c) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID u : c.members) {
            ServerPlayer p = server.getPlayerList().getPlayer(u);
            if (p != null) out.add(p);
        }
        return out;
    }

    private static Component msg(String key, ChatFormatting f) {
        return Component.translatable(key).withStyle(f);
    }

    private static String clean(String name, String fallback) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) n = fallback;
        return n.substring(0, Math.min(32, n.length()));
    }

    // ------------------------------------------------------------------ persistence

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        com.starhaven.data.DataVersions.write(tag);
        tag.putInt("NextId", nextId);
        ListTag list = new ListTag();
        for (Crew c : crews.values()) {
            CompoundTag t = new CompoundTag();
            t.putInt("Id", c.id);
            t.putString("Name", c.name);
            t.putUUID("Founder", c.founder);
            t.put("Members", uuids(c.members));
            t.put("Invites", uuids(c.invites));
            CompoundTag names = new CompoundTag();
            c.names.forEach((u, n) -> names.putString(u.toString(), n));
            t.put("Names", names);
            list.add(t);
        }
        tag.put("Crews", list);
        return tag;
    }

    private static ListTag uuids(Set<UUID> set) {
        ListTag l = new ListTag();
        for (UUID u : set) l.add(NbtUtils.createUUID(u));
        return l;
    }

    private static Crews load(CompoundTag tag, HolderLookup.Provider registries) {
        Crews data = new Crews();
        data.nextId = Math.max(1, tag.getInt("NextId"));
        for (Tag x : tag.getList("Crews", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) x;
            Crew c = new Crew(t.getInt("Id"), t.getString("Name"), t.getUUID("Founder"));
            for (Tag u : t.getList("Members", Tag.TAG_INT_ARRAY)) c.members.add(NbtUtils.loadUUID(u));
            for (Tag u : t.getList("Invites", Tag.TAG_INT_ARRAY)) c.invites.add(NbtUtils.loadUUID(u));
            CompoundTag names = t.getCompound("Names");
            for (String k : names.getAllKeys()) c.names.put(UUID.fromString(k), names.getString(k));
            data.crews.put(c.id, c);
        }
        return data;
    }
}
