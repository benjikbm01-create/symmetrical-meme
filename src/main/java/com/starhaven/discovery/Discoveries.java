package com.starhaven.discovery;

import com.starhaven.guide.Hints;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Optional;

/** Everything scannable in Stage 1. Scanning is never required; a few discoveries unlock better recipes. */
public final class Discoveries {

    public static final Discovery IRON = new Discovery("iron_deposit", "earth", Items.RAW_IRON, s -> s.is(BlockTags.IRON_ORES));
    public static final Discovery COPPER = new Discovery("copper_deposit", "earth", Items.RAW_COPPER, s -> s.is(BlockTags.COPPER_ORES));
    public static final Discovery COAL = new Discovery("coal_seam", "earth", Items.COAL, s -> s.is(BlockTags.COAL_ORES));
    public static final Discovery REGOLITH = new Discovery("lunar_regolith", "moon", ModItems.LUNAR_REGOLITH,
        s -> s.is(ModBlocks.LUNAR_REGOLITH) || s.is(ModBlocks.LUNAR_BASALT));
    public static final Discovery ROCK = new Discovery("lunar_rock", "moon", ModItems.LUNAR_ROCK, s -> s.is(ModBlocks.LUNAR_ROCK));
    public static final Discovery ILMENITE = new Discovery("ilmenite", "moon", ModItems.RAW_ILMENITE, s -> s.is(ModBlocks.ILMENITE_ORE));
    public static final Discovery LUNAR_ICE = new Discovery("lunar_ice", "moon", ModItems.LUNAR_ICE_CRYSTAL, s -> s.is(ModBlocks.LUNAR_ICE));

    public static final Discovery ANORTHOSITE = new Discovery("anorthosite", "moon", ModItems.ANORTHOSITE, s -> s.is(ModBlocks.ANORTHOSITE));
    public static final Discovery WRECKAGE = new Discovery("wreckage", "moon", ModItems.SALVAGED_COMPONENTS,
        s -> s.is(ModBlocks.SALVAGE_DEBRIS) || s.is(ModBlocks.WEATHERED_HULL));
    public static final Discovery TERMINAL = new Discovery("abandoned_terminal", "moon", ModItems.PROBE_DATA_CORE,
        s -> s.is(ModBlocks.DATA_TERMINAL));

    // Stage 3: Mars
    public static final Discovery MARS_REGOLITH = new Discovery("mars_regolith", "mars", ModItems.MARS_REGOLITH,
        s -> s.is(ModBlocks.MARS_REGOLITH) || s.is(ModBlocks.MARS_DUST) || s.is(ModBlocks.MARS_ROCK));
    public static final Discovery SEDIMENT = new Discovery("layered_sediment", "mars", ModItems.LAYERED_SEDIMENT, s -> s.is(ModBlocks.LAYERED_SEDIMENT));
    public static final Discovery VOLCANIC = new Discovery("volcanic_rock", "mars", ModItems.MARS_BASALT,
        s -> s.is(ModBlocks.MARS_BASALT) || s.is(ModBlocks.VOLCANIC_CINDER));
    public static final Discovery HEMATITE = new Discovery("hematite", "mars", ModItems.RAW_HEMATITE, s -> s.is(ModBlocks.HEMATITE_ORE));
    public static final Discovery MARS_ICE = new Discovery("mars_ice", "mars", ModItems.LUNAR_ICE_CRYSTAL,
        s -> s.is(ModBlocks.SUBSURFACE_ICE) || s.is(ModBlocks.POLAR_ICE));
    public static final Discovery FERRIC_CLAY = new Discovery("ferric_clay", "mars", ModItems.FERRIC_CLAY, s -> s.is(ModBlocks.FERRIC_CLAY));

    /** Stage 5: one discovery per creature species ({@code creature_<species>}), filed under its planet. */
    public static final List<Discovery> CREATURES = com.starhaven.creature.CreatureSpecies.ALL_WORLDS.stream()
        .map(sp -> new Discovery(sp.discoveryId(), sp.planet(), creatureIcon(sp), s -> false, sp.id())).toList();

    /** The PDA icon of a species: an ocean sample for swimmers, its world's signature plant or crystal otherwise. */
    private static net.minecraft.world.item.Item creatureIcon(com.starhaven.creature.Species sp) {
        if (sp.medium() == com.starhaven.creature.Species.Medium.WATER) return ModItems.OCEAN_SAMPLES;
        return switch (sp.planet()) {
            case "viridia" -> com.starhaven.halcyon.HalcyonItems.GLOWFROND;
            case "neridia" -> com.starhaven.halcyon.HalcyonItems.BRINEBLOOM;
            case "aetheris" -> com.starhaven.halcyon.HalcyonItems.AETHER_CRYSTAL;
            case "vulkar" -> com.starhaven.halcyon.HalcyonItems.EMBERBLOOM;
            case "zephyria" -> com.starhaven.elysian.ElysianItems.GOSSAMER_PUFF;
            case "aurora" -> com.starhaven.elysian.ElysianItems.LUMEN_FERN;
            case "pelagia" -> com.starhaven.elysian.ElysianItems.SUNFROND;
            // Stage 6F: Obsidian
            case "ferrus", "tempest", "infernum" -> com.starhaven.obsidian.ObsidianScience.creatureIcon(sp.planet());
            // Stage 6G: Nyx
            case "noctis" -> com.starhaven.nyx.NyxItems.DUSKFERN;
            case "glacius" -> com.starhaven.nyx.NyxItems.CRYO_CRYSTAL;
            case "umbra" -> com.starhaven.nyx.NyxItems.GRAVITON_SHARD;
            default -> ModItems.OCEAN_SAMPLES;
        };
    }

    public static final List<Discovery> ALL = java.util.stream.Stream.concat(java.util.stream.Stream.of(IRON, COPPER, COAL,
        REGOLITH, ROCK, ILMENITE, LUNAR_ICE, ANORTHOSITE, WRECKAGE, TERMINAL, MARS_REGOLITH, SEDIMENT, VOLCANIC, HEMATITE,
        MARS_ICE, FERRIC_CLAY), java.util.stream.Stream.of(com.starhaven.elysian.ElysianDiscoveries.ALL.stream(),
        CREATURES.stream(),
        // Stage 6F: Obsidian scan targets
        com.starhaven.obsidian.ObsidianScience.DISCOVERIES.stream(),
        // Stage 6G: Nyx scan targets
        com.starhaven.nyx.NyxContent.DISCOVERIES.stream(),
        // Stage 6H: the deep-space anomalies
        com.starhaven.deepspace.Anomalies.DISCOVERIES.stream(),
        // Stage 7F: the 7C landforms (recognised by their shape where they stand)
        com.starhaven.wildlife.Landforms.DISCOVERIES.stream()).flatMap(x -> x)).toList();

    /** Stage 7I: landforms catalogued for the advancement "Reading the Land". */
    public static final int LANDFORM_SURVEY = 5;

    /** Every discovery and research id the player has. */
    public static List<String> all(net.minecraft.world.entity.player.Player player) {
        return player.getAttachedOrCreate(ModAttachments.PLAYER).discoveries();
    }

    private Discoveries() {}

    public static Optional<Discovery> of(BlockState state) {
        return ALL.stream().filter(d -> d.matches().test(state)).findFirst();
    }

    /** The creature discovery for a scannable animal (any {@link com.starhaven.creature.Wildlife}). */
    public static Optional<Discovery> of(net.minecraft.world.entity.Entity entity) {
        if (!(entity instanceof com.starhaven.creature.Wildlife w)) return Optional.empty();
        return byId(w.species().discoveryId());
    }

    public static Optional<Discovery> byId(String id) {
        return ALL.stream().filter(d -> d.id().equals(id)).findFirst();
    }

    /** Records a discovery; returns false if it was already known. */
    public static boolean discover(ServerPlayer player, Discovery discovery) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        if (data.hasDiscovered(discovery.id())) return false;
        player.setAttached(ModAttachments.PLAYER, data.withDiscovery(discovery.id()));
        player.level().playSound(null, player.blockPosition(), com.starhaven.registry.ModSounds.DISCOVERY, SoundSource.PLAYERS, 1, 1f);
        player.displayClientMessage(Component.translatable("message.starhaven.discovered", discovery.title())
            .withStyle(ChatFormatting.AQUA), false);
        Hints.show(player, "first_scan");
        if (discovery == ILMENITE) Hints.show(player, "unlocked_titanium");
        if (discovery == LUNAR_ICE) Hints.show(player, "unlocked_ice");
        if (discovery == ANORTHOSITE) Hints.show(player, "anorthosite");
        if (discovery == WRECKAGE || discovery == TERMINAL) Hints.show(player, "abandoned_site");
        if (discovery == HEMATITE) Hints.show(player, "hematite");
        if (discovery == MARS_ICE) Hints.show(player, "mars_ice");
        // Stage 7I: the 7C landforms (recognised by the scanner where they stand)
        if (discovery.id().startsWith("landform_")) {
            Hints.show(player, "landforms");
            if (player.getAttachedOrCreate(ModAttachments.PLAYER).discoveries().stream().filter(id -> id.startsWith("landform_")).count()
                >= LANDFORM_SURVEY) {
                com.starhaven.advancement.Milestones.award(player, "landform_survey");
            }
        }
        if (discovery.where().equals("mars") && player.getAttachedOrCreate(ModAttachments.PLAYER).discoveries().stream()
            .filter(id -> ALL.stream().anyMatch(d -> d.id().equals(id) && d.where().equals("mars"))).count() >= 5) {
            com.starhaven.advancement.Milestones.award(player, "mars_geologist");
        }
        return true;
    }

    /** Whether the player has a discovery or completed research with this id (works on both sides). */
    public static boolean knows(net.minecraft.world.entity.player.Player player, String id) {
        return player.getAttachedOrCreate(ModAttachments.PLAYER).hasDiscovered(id);
    }

    /** Records a research result or observation (no scan message). Returns false if already known. */
    public static boolean unlock(ServerPlayer player, String id) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        if (data.hasDiscovered(id)) return false;
        player.setAttached(ModAttachments.PLAYER, data.withDiscovery(id));
        return true;
    }

    public static boolean known(PlayerData data, Discovery discovery) {
        return data.hasDiscovered(discovery.id());
    }

    /** Blocks we never claim (keeps scanning ordinary blocks from spamming). */
    public static boolean isBoring(BlockState state) {
        return state.isAir() || state.is(Blocks.GRASS_BLOCK) || state.is(BlockTags.LEAVES);
    }
}
