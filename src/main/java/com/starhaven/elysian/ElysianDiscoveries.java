package com.starhaven.elysian;

import com.starhaven.discovery.Discovery;

import java.util.List;

/**
 * What the scanner can learn on the Elysian worlds besides the wildlife (Stage 6E): each world's signature geology and
 * life, filed under the world in the PDA. Scanning is never required; the entries explain what each thing is and what
 * it is good for. Text: {@code discovery.starhaven.<id>} and {@code .text} (tools/data/generate_stage6_elysian_data.py).
 */
public final class ElysianDiscoveries {

    // Zephyria
    public static final Discovery AEROLITH = new Discovery("zephyria_aerolith", "zephyria", ElysianItems.AEROLITH,
        s -> s.is(ElysianBlocks.AEROLITH));
    public static final Discovery WINDGLASS = new Discovery("zephyria_windglass", "zephyria", ElysianItems.WINDGLASS_SHARD,
        s -> s.is(ElysianBlocks.WINDGLASS));
    public static final Discovery GOSSAMER = new Discovery("zephyria_gossamer", "zephyria", ElysianItems.GOSSAMER_SILK,
        s -> s.is(ElysianBlocks.GOSSAMER_PUFF) || s.is(ElysianBlocks.GOSSAMER_CROP));
    // Aurora
    public static final Discovery GLOWWOOD = new Discovery("aurora_glowwood", "aurora", ElysianItems.GLOWWOOD,
        s -> s.is(ElysianBlocks.GLOWWOOD) || s.is(ElysianBlocks.GLOWWOOD_LEAVES));
    public static final Discovery GLOWCAP = new Discovery("aurora_glowcap", "aurora", ElysianItems.BIOLUME,
        s -> s.is(ElysianBlocks.GLOWCAP));
    public static final Discovery VITALIS = new Discovery("aurora_vitalis", "aurora", ElysianItems.VITALIS_ROOT,
        s -> s.is(ElysianBlocks.VITALIS_CROP));
    // Pelagia
    public static final Discovery SUNREEF = new Discovery("pelagia_sunreef", "pelagia", ElysianItems.SUNREEF_CORAL,
        s -> s.is(ElysianBlocks.SUNREEF_CORAL) || s.is(ElysianBlocks.CORALSTONE));
    public static final Discovery TIDEBLOOM = new Discovery("pelagia_tidebloom", "pelagia", ElysianItems.TIDEBLOOM,
        s -> s.is(ElysianBlocks.TIDEBLOOM));
    public static final Discovery SEAGRAPE = new Discovery("pelagia_seagrape", "pelagia", ElysianItems.SEAGRAPE,
        s -> s.is(ElysianBlocks.SEAGRAPE_CROP));

    public static final List<Discovery> ALL = List.of(AEROLITH, WINDGLASS, GOSSAMER, GLOWWOOD, GLOWCAP, VITALIS, SUNREEF, TIDEBLOOM, SEAGRAPE);

    private ElysianDiscoveries() {}
}
