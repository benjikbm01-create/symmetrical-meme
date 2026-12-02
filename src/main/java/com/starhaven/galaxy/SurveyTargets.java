package com.starhaven.galaxy;

import com.starhaven.capstone.InterstellarNavArray;
import com.starhaven.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The Deep-Space Observatory's target list. Order is the order shown (and the index the menu sends), so targets are
 * only ever appended.
 *
 * <p>The discovery chain has no circularity and no luck: Halcyon is charted as in Stage 5 (Deep-Space Relay, then the
 * Interstellar Navigation Array). Once a player knows the Halcyon route, Elysian and Obsidian become resolvable; their
 * calibration sample is Aether Crystal (Aetheris, in the Halcyon system). Once Elysian or Obsidian is charted, Nyx
 * becomes resolvable; its sample is made in the Sun's system (Superconductor + Photonic Crystal), so nothing from the
 * new worlds is ever needed to reach them.
 */
public final class SurveyTargets {

    /** 15 minutes at 120 E/t for the two nearer stars, 20 minutes for Nyx (the far side of the map). */
    public static final int NEAR_TICKS = 15 * 60 * 20, FAR_TICKS = 20 * 60 * 20;

    private static final List<SurveyTarget> ALL = new ArrayList<>();

    public static final SurveyTarget ELYSIAN = register(new SurveyTarget("elysian", SurveyTarget.Kind.STAR, "elysian",
        "research_route_elysian", NEAR_TICKS,
        List.of(new SurveyTarget.Part(() -> com.starhaven.halcyon.HalcyonItems.AETHER_CRYSTAL, 2)),
        List.of(InterstellarNavArray.ROUTE), "observatory.starhaven.needs_halcyon"));
    public static final SurveyTarget OBSIDIAN = register(new SurveyTarget("obsidian", SurveyTarget.Kind.STAR, "obsidian",
        "research_route_obsidian", NEAR_TICKS,
        List.of(new SurveyTarget.Part(() -> com.starhaven.halcyon.HalcyonItems.AETHER_CRYSTAL, 2)),
        List.of(InterstellarNavArray.ROUTE), "observatory.starhaven.needs_halcyon"));
    public static final SurveyTarget NYX = register(new SurveyTarget("nyx", SurveyTarget.Kind.STAR, "nyx",
        "research_route_nyx", FAR_TICKS,
        List.of(new SurveyTarget.Part(() -> ModItems.SUPERCONDUCTOR, 2), new SurveyTarget.Part(() -> ModItems.PHOTONIC_CRYSTAL, 2)),
        List.of("research_route_elysian", "research_route_obsidian"), "observatory.starhaven.needs_second_star"));

    private SurveyTargets() {}

    /**
     * Adds a target (Stage 6H: deep-space anomaly scans register here). Ids must be unique and never change; the list
     * holds at most 15 targets (the menu syncs charted/calibrated flags as 15-bit masks).
     */
    public static synchronized SurveyTarget register(SurveyTarget target) {
        if (ALL.stream().anyMatch(t -> t.id().equals(target.id()))) throw new IllegalArgumentException("duplicate survey target " + target.id());
        if (ALL.size() >= 15) throw new IllegalStateException("the observatory menu syncs at most 15 targets");
        ALL.add(target);
        return target;
    }

    public static List<SurveyTarget> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static Optional<SurveyTarget> byId(String id) {
        return ALL.stream().filter(t -> t.id().equals(id)).findFirst();
    }

    @Nullable
    public static SurveyTarget byIndex(int index) {
        return index >= 0 && index < ALL.size() ? ALL.get(index) : null;
    }

    public static int indexOf(@Nullable SurveyTarget t) {
        return t == null ? -1 : ALL.indexOf(t);
    }

    /** The star survey that charts this star, if any (Sol and Halcyon have none). */
    public static Optional<SurveyTarget> forStar(String star) {
        return ALL.stream().filter(t -> t.kind() == SurveyTarget.Kind.STAR && t.star().equals(star)).findFirst();
    }

    /** Whether an item is part of any target's calibration sample (what the sample slots accept). */
    public static boolean isSample(ItemStack stack) {
        for (SurveyTarget t : ALL) for (SurveyTarget.Part p : t.calibration()) if (p.matches(stack)) return true;
        return false;
    }

    static void init() {}
}
