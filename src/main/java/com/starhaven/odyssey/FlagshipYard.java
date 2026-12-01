package com.starhaven.odyssey;

import com.starhaven.space.Shipyard;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * The Odyssey's construction plan at a Flagship Yard: six stages, each a handful of fabricated flagship components
 * (Fabricator recipes from Sol and Halcyon materials). Anyone may deliver; after the last stage the yard builds for
 * a while, but only while someone is near it (no unattended production).
 */
public final class FlagshipYard {

    /** The research the yard and its components need (the same as the Interstellar Navigation Array). */
    public static final String RESEARCH = "research_deep_space_propulsion";
    /** Players within this many blocks keep the build going. */
    public static final int PRESENCE_RANGE = 64;

    public record Stage(String id, List<Shipyard.Part> parts) {
        public Component title() {
            return Component.translatable("odyssey.starhaven.stage." + id);
        }
    }

    public static final List<Stage> STAGES = List.of(
        new Stage("keel", List.of(new Shipyard.Part(OdysseyItems.STRUCTURAL_TRUSS, 12))),
        new Stage("hull", List.of(new Shipyard.Part(OdysseyItems.FLAGSHIP_HULL_PLATING, 16), new Shipyard.Part(OdysseyItems.STRUCTURAL_TRUSS, 4))),
        new Stage("reactor", List.of(new Shipyard.Part(OdysseyItems.REACTOR_CORE, 2))),
        new Stage("life_support", List.of(new Shipyard.Part(OdysseyItems.LIFE_SUPPORT_MODULE, 3))),
        new Stage("drive", List.of(new Shipyard.Part(OdysseyItems.FLAGSHIP_DRIVE_ASSEMBLY, 2))),
        new Stage("fitout", List.of(new Shipyard.Part(OdysseyItems.HANGAR_SYSTEMS, 2), new Shipyard.Part(OdysseyItems.LIFE_SUPPORT_MODULE, 1))));

    private FlagshipYard() {}

    /** Build period after the last delivery, in ticks (server config, {@code odyssey.build_seconds}). */
    public static int buildTicks() {
        return Math.max(20, com.starhaven.config.StarhavenConfig.ODYSSEY_BUILD_SECONDS.get() * 20);
    }
}
