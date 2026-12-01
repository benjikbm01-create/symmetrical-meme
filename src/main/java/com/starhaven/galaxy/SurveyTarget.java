package com.starhaven.galaxy;

import com.starhaven.discovery.Discoveries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/**
 * Something a Deep-Space Observatory can survey. A {@link Kind#STAR} survey charts the route to a star (its
 * {@code result} is the star's route research); {@link Kind#ANOMALY} is reserved for later deep-space anomaly scans
 * (Stage 6H) and has no entries yet.
 *
 * @param id          stable id, saved in the observatory (never rename)
 * @param kind        what the survey looks at
 * @param star        the star id for a star survey (also where an anomaly lies), from {@code Planets.STARS}
 * @param result      the research id the survey teaches (crew-shared because it starts with {@code research_})
 * @param ticks       survey length at {@code capstone.time_percent} = 100
 * @param calibration the sample consumed once when the survey starts
 * @param needsAny    research ids of which the surveying player must know at least one (empty: none needed)
 * @param needsKey    translation key that says what {@code needsAny} means in words, without naming unknown stars
 */
public record SurveyTarget(String id, Kind kind, String star, String result, int ticks, List<Part> calibration,
                           List<String> needsAny, String needsKey) {

    public enum Kind { STAR, ANOMALY }

    /** One calibration ingredient. */
    public record Part(Supplier<Item> item, int count) {
        public Item get() {
            return item.get();
        }

        public boolean matches(ItemStack stack) {
            return !stack.isEmpty() && stack.is(item.get());
        }
    }

    /** Whether the player can resolve (pick) this target: knows one of the prerequisites, or it needs none. */
    public boolean resolvable(Player player) {
        if (needsAny.isEmpty()) return true;
        for (String id : needsAny) if (Discoveries.knows(player, id)) return true;
        return false;
    }

    /** Whether the result is already known to the player (the star is charted for them). */
    public boolean known(Player player) {
        return Discoveries.knows(player, result);
    }

    /** The survey length with the server's {@code capstone.time_percent}. */
    public int scaledTicks() {
        return Math.max(20, (int) ((long) ticks * com.starhaven.config.StarhavenConfig.CAPSTONE_TIME_PERCENT.get() / 100));
    }

    /** The target's name: the star's name (only shown once it is resolvable; see the screens). */
    public Component title() {
        return kind == Kind.STAR ? Component.translatable("star.starhaven." + star) : Component.translatable("survey.starhaven." + id);
    }
}
