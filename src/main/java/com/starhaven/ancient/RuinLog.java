package com.starhaven.ancient;

import com.starhaven.Starhaven;
import com.starhaven.discovery.Discoveries;
import com.starhaven.survival.PlayerData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Stage 7I: which kinds of ancient ruin a player has walked into, and on which worlds. The record is a plain discovery
 * id per ruin structure ({@code ruin_<tier>_<world>}, the structure's own id path) in the player's discovery list, set
 * the first time the player stands inside one of its pieces (the 7E hint check, every two seconds). Nothing else is
 * stored and nothing is located: the Discovery Log lists only the tiers and the worlds the player has found themselves.
 *
 * <p>Five different worlds with a ruin found grant the advancement {@code ancient/surveyor}.
 */
public final class RuinLog {

    /** The public tiers (docs/STAGE7_EXPLORATION.md) in the order the log lists them. */
    public enum Tier {
        SMALL, COMPLEX, SUNKEN, VAULT, GREAT, ORBITAL;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Item icon() {
            return switch (this) {
                case SMALL -> AncientItems.ANCIENT_STONE;
                case COMPLEX -> AncientItems.ANCIENT_BRICKS;
                case SUNKEN -> AncientItems.ANCIENT_TILES;
                case VAULT -> AncientItems.ANCIENT_COFFER;
                case GREAT -> AncientItems.ANCIENT_PILLAR;
                case ORBITAL -> AncientItems.ANCIENT_ALLOY_GRATE;
            };
        }
    }

    /** How many different worlds with a ruin found earn {@code ancient/surveyor}. */
    public static final int SURVEYOR_WORLDS = 5;

    private RuinLog() {}

    /** The tier of a ruin structure id path ({@code ruin_<tier>_<world>}), or null for anything else. */
    @Nullable
    public static Tier tier(String path) {
        if (!path.startsWith("ruin_")) return null;
        for (Tier t : Tier.values()) if (path.startsWith("ruin_" + t.key() + "_")) return t;
        return null;
    }

    /** The world of a ruin structure id path. */
    public static String world(String path) {
        Tier t = tier(path);
        return t == null ? "" : path.substring(("ruin_" + t.key() + "_").length());
    }

    /**
     * The player stands inside a piece of this structure: record it once (returns true the first time). Called by the
     * ruin check in {@link AncientContent}; also the entry point for the GameTests.
     */
    public static boolean entered(ServerPlayer player, ResourceLocation structure) {
        if (!structure.getNamespace().equals(Starhaven.MOD_ID) || tier(structure.getPath()) == null) return false;
        if (!Discoveries.unlock(player, structure.getPath())) return false;
        if (worlds(player.getAttachedOrCreate(com.starhaven.registry.ModAttachments.PLAYER)).size() >= SURVEYOR_WORLDS) {
            com.starhaven.advancement.Milestones.award(player, "ancient/surveyor");
        }
        return true;
    }

    /** The worlds (and orbits) on which the player has found at least one ruin, in the order found. */
    public static Set<String> worlds(PlayerData data) {
        Set<String> out = new LinkedHashSet<>();
        for (String id : data.discoveries()) if (tier(id) != null) out.add(world(id));
        return out;
    }

    /** Per tier, the worlds on which the player has found one (tiers not found: absent). */
    public static Map<Tier, List<String>> found(PlayerData data) {
        Map<Tier, List<String>> out = new EnumMap<>(Tier.class);
        for (String id : data.discoveries()) {
            Tier t = tier(id);
            if (t != null) out.computeIfAbsent(t, k -> new ArrayList<>()).add(world(id));
        }
        return out;
    }
}
