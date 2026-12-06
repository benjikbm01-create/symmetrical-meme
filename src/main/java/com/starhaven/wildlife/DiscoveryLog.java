package com.starhaven.wildlife;

import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Species;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.elysian.ElysianItems;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.registry.ModAttachments;
import com.starhaven.science.Research;
import com.starhaven.survival.PlayerData;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Stage 7F — the Discovery Log: everything a player has met, grouped (lifeforms, plants, geology, worlds, science), read
 * from what Starhaven already records per player ({@code PlayerData.discoveries}: scans, research, visited worlds) plus
 * two quiet records this workstream adds ({@link Encounters}: {@code seen_<species>} when an animal was close, and
 * {@code found_<item>} when an alien plant was in the inventory). Common code (no client classes), so the GameTests read
 * the same entries the PDA screen shows.
 *
 * <p>Nothing undiscovered is described. The completionist view adds a "???" line per missing entry (with its world, so
 * there is somewhere to look) — except for places the player has not learned of yet (a deep-space place before its
 * survey), which stay hidden entirely, as everywhere in the PDA.
 *
 * <p>Stage 7I adds {@link Category#RUINS}: the ancient ruin tiers the player has walked into and the worlds they found
 * them on ({@link com.starhaven.ancient.RuinLog}). Missing tiers show no world at all (ruins are found by looking).
 */
public final class DiscoveryLog {

    public enum Category { CREATURES, PLANTS, GEOLOGY, WORLDS, SCIENCE, RUINS }

    /** UNKNOWN: not met (only in the completionist view); SEEN: met, not studied; KNOWN: scanned, found or done. */
    public enum State { UNKNOWN, SEEN, KNOWN }

    public record Entry(Category category, String id, ItemStack icon, Component title, Component text, State state, String world) {}

    /** Plant discoveries the scanner already had (they are life: listed under plants, not geology). */
    static final Set<String> PLANT_SCANS = Set.of("zephyria_gossamer", "aurora_glowwood", "aurora_glowcap", "aurora_vitalis",
        "pelagia_sunreef", "pelagia_tidebloom", "pelagia_seagrape", "noctis_lumicap", "noctis_starwort", "noctis_gloomwood",
        "static_bloom", "pyre_cap");

    private DiscoveryLog() {}

    /** The plant items the log lists (alien flora, crops, saplings) with their world, in world order. */
    private static Map<Item, String> plantItems;

    public static Map<Item, String> plantItems() {
        if (plantItems != null) return plantItems;
        Map<Item, String> out = new LinkedHashMap<>();
        for (var e : AlienFlora.plants().entrySet()) {
            Item item = e.getKey().asItem();
            if (item != Items.AIR) out.put(item, e.getValue().world());
        }
        out.put(HalcyonItems.SUNPOD_SEEDS, "viridia");
        out.put(HalcyonItems.THREADLEAF_SEEDS, "viridia");
        out.put(HalcyonItems.SPIRECANE, "viridia");
        out.put(ElysianItems.GOSSAMER_SEEDS, "zephyria");
        out.put(ElysianItems.VITALIS_SEEDS, "aurora");
        out.put(ElysianItems.SWEETGLOW_SEEDS, "aurora");
        out.put(ElysianItems.SEAGRAPE_CUTTING, "pelagia");
        out.put(WildItems.PARASOL_SPROUT, "viridia");
        out.put(WildItems.CLOUDWOOD_SAPLING, "zephyria");
        out.put(WildItems.GLOWWOOD_SAPLING, "aurora");
        out.put(WildItems.SPIRALPALM_SPROUT, "pelagia");
        out.put(WildItems.GLOOMWOOD_SAPLING, "noctis");
        out.put(WildItems.LUMICAP_SPORE, "noctis");
        plantItems = java.util.Collections.unmodifiableMap(out);
        return plantItems;
    }

    public static String foundId(Item item) {
        return "found_" + BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    public static String seenId(Species sp) {
        return "seen_" + sp.id();
    }

    private static boolean visible(Player player, String world) {
        return Planets.byId(world).map(p -> com.starhaven.deepspace.DeepSpacePlaces.visibleTo(player, p)).orElse(true);
    }

    private static Component worldName(String world) {
        return Component.translatable("planet.starhaven." + world);
    }

    /** The entries of one category; {@code all} = the completionist view (missing entries as "???"). */
    public static List<Entry> entries(Player player, Category category, boolean all) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        List<Entry> out = new ArrayList<>();
        switch (category) {
            case CREATURES -> {
                for (Species sp : CreatureSpecies.ALL_WORLDS) {
                    if (!visible(player, sp.planet())) continue;
                    boolean scanned = data.hasDiscovered(sp.discoveryId()), seen = data.hasDiscovered(seenId(sp));
                    State st = scanned ? State.KNOWN : seen ? State.SEEN : State.UNKNOWN;
                    if (st == State.UNKNOWN && !all) continue;
                    Item icon = Discoveries.byId(sp.discoveryId()).map(Discovery::icon).orElse(Items.BARRIER);
                    Component title = st == State.UNKNOWN ? Component.translatable("log.starhaven.unknown")
                        : Component.translatable("entity.starhaven." + sp.id());
                    Component text;
                    if (st == State.KNOWN) {
                        text = Component.empty().append(Component.translatable("discovery.starhaven." + sp.discoveryId() + ".text"))
                            .append("\n\n").append(Component.translatable("log.starhaven.temperament",
                                Component.translatable("log.starhaven.temperament." + sp.temperament().name().toLowerCase())))
                            .append("\n").append(Component.translatable("log.starhaven.drops", drops(sp)));
                    } else if (st == State.SEEN) {
                        text = Component.translatable("log.starhaven.seen", worldName(sp.planet()));
                    } else {
                        text = Component.translatable("log.starhaven.unknown_creature", worldName(sp.planet()));
                    }
                    out.add(new Entry(category, sp.id(), st == State.UNKNOWN ? ItemStack.EMPTY : new ItemStack(icon), title, text, st, sp.planet()));
                }
            }
            case PLANTS -> {
                for (var e : plantItems().entrySet()) {
                    Item item = e.getKey();
                    if (!visible(player, e.getValue())) continue;
                    boolean found = data.hasDiscovered(foundId(item)) || scannedPlant(data, item);
                    if (!found && !all) continue;
                    String path = BuiltInRegistries.ITEM.getKey(item).getPath();
                    Component title = found ? item.getDescription() : Component.translatable("log.starhaven.unknown");
                    Component text = found ? Component.translatable("log.starhaven.plant", worldName(e.getValue()), growing(item))
                        : Component.translatable("log.starhaven.unknown_plant", worldName(e.getValue()));
                    out.add(new Entry(category, path, found ? new ItemStack(item) : ItemStack.EMPTY, title, text,
                        found ? State.KNOWN : State.UNKNOWN, e.getValue()));
                }
            }
            case GEOLOGY -> {
                for (Discovery d : Discoveries.ALL) {
                    if (d.isCreature() || PLANT_SCANS.contains(d.id()) || d.id().startsWith("anomaly_")) continue;
                    if (!visible(player, d.where())) continue;
                    boolean known = data.hasDiscovered(d.id());
                    if (!known && !all) continue;
                    out.add(new Entry(category, d.id(), known ? new ItemStack(d.icon()) : ItemStack.EMPTY,
                        known ? d.title() : Component.translatable("log.starhaven.unknown"),
                        known ? d.text() : Component.translatable(d.id().startsWith("landform_") ? "log.starhaven.unknown_landform"
                            : "log.starhaven.unknown_rock", worldName(d.where())),
                        known ? State.KNOWN : State.UNKNOWN, d.where()));
                }
            }
            case WORLDS -> {
                for (Planet p : Planets.ALL) {
                    if (!com.starhaven.deepspace.DeepSpacePlaces.visibleTo(player, p)) continue;
                    boolean been = com.starhaven.galaxy.Galaxy.visited(player, p);
                    if (!been && !all) continue;
                    out.add(new Entry(category, p.id(), been ? new ItemStack(p.orbit() ? com.starhaven.registry.ModItems.STATION_KIT : Items.GRASS_BLOCK)
                        : ItemStack.EMPTY, p.displayName(), been ? p.description() : Component.translatable("log.starhaven.not_visited"),
                        been ? State.KNOWN : State.UNKNOWN, p.id()));
                }
            }
            case SCIENCE -> {
                for (Research r : Research.values()) {
                    boolean done = data.hasDiscovered(r.id());
                    if (!done && !all) continue;
                    out.add(new Entry(category, r.id(), new ItemStack(r.sample()), r.title(),
                        done ? r.unlocks() : Component.translatable("pda.starhaven.research_needs", r.samples, r.sample().getDescription()),
                        done ? State.KNOWN : State.UNKNOWN, ""));
                }
            }
            case RUINS -> {
                // Stage 7I: the ruin tiers the player has walked into, with the worlds they found them on. A tier not
                // found yet is a bare "???" in the completionist view: never a world, a count or a hint where it is.
                var found = com.starhaven.ancient.RuinLog.found(data);
                for (com.starhaven.ancient.RuinLog.Tier t : com.starhaven.ancient.RuinLog.Tier.values()) {
                    List<String> worlds = found.get(t);
                    boolean known = worlds != null;
                    if (!known && !all) continue;
                    Component title = known ? Component.translatable("log.starhaven.ruin." + t.key()) : Component.translatable("log.starhaven.unknown");
                    Component text;
                    if (known) {
                        Component list = Component.empty();
                        for (int i = 0; i < worlds.size(); i++) {
                            if (i > 0) list = list.copy().append(Component.translatable("log.starhaven.ruin.separator"));
                            list = list.copy().append(worldName(worlds.get(i)));
                        }
                        text = Component.empty().append(Component.translatable("log.starhaven.ruin." + t.key() + ".text")).append("\n\n")
                            .append(Component.translatable("log.starhaven.ruin.found_on", list));
                    } else {
                        text = Component.translatable("log.starhaven.unknown_ruin");
                    }
                    out.add(new Entry(category, "ruin_" + t.key(), known ? new ItemStack(t.icon()) : ItemStack.EMPTY, title, text,
                        known ? State.KNOWN : State.UNKNOWN, ""));
                }
            }
        }
        return out;
    }

    /** Known / total for a category (the totals count only what the player may know exists). */
    public static int[] progress(Player player, Category category) {
        List<Entry> all = entries(player, category, true);
        int known = 0;
        for (Entry e : all) if (e.state() != State.UNKNOWN) known++;
        return new int[]{known, all.size()};
    }

    private static boolean scannedPlant(PlayerData data, Item item) {
        if (!(item instanceof net.minecraft.world.item.BlockItem bi)) return false;
        Block b = bi.getBlock();
        for (Discovery d : Discoveries.ALL) {
            if (!d.isCreature() && data.hasDiscovered(d.id()) && d.matches().test(b.defaultBlockState())) return true;
        }
        return false;
    }

    /** How the plant is kept at home (its liking, or the crop/sapling rule). */
    private static Component growing(Item item) {
        if (item instanceof net.minecraft.world.item.BlockItem bi) {
            Block b = bi.getBlock();
            if (b instanceof AlienSapling s) return Component.translatable("log.starhaven.grow.sapling." + s.liking().key());
            AlienFlora.Liking l = AlienFlora.liking(b);
            if (l != null) return Component.translatable("log.starhaven.grow." + l.key());
            if (b instanceof net.minecraft.world.level.block.CropBlock || b instanceof com.starhaven.elysian.ElysianFlora.WaterCrop) {
                return Component.translatable("log.starhaven.grow.crop");
            }
        }
        return Component.translatable("log.starhaven.grow.cane");
    }

    /** The species' drops in words ("Raw Grazer Meat, Leather" or "nothing"). */
    public static Component drops(Species sp) {
        List<CreatureDrops.Drop> list = CreatureDrops.of(sp.id());
        if (list.isEmpty()) return Component.translatable("log.starhaven.drops_none");
        var c = Component.empty();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) c.append(", ");
            Item item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(list.get(i).item()));
            c.append(item.getDescription());
        }
        return c;
    }
}
