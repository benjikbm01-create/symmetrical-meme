package com.starhaven.wildlife;

import com.starhaven.elysian.ElysianItems;
import com.starhaven.halcyon.HalcyonItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * Stage 7F: what the Galley cooks. A recipe is a handful of ingredients in any order (each "part" accepts one of a few
 * interchangeable items: raw or cooked meat, any vegetable), optionally a bowl, a result and a time. Intuitive on purpose:
 * a stew is meat + vegetables + a bowl. The list is code (so the GameTests, the progression audit and the screen's recipe
 * list read the same thing); nothing needs power or fuel.
 */
public final class GalleyRecipes {

    /** One ingredient position: {@code count} of any one of these items, in one slot. */
    public record Part(List<Supplier<Item>> anyOf, int count) {
        public boolean test(ItemStack stack) {
            if (stack.isEmpty() || stack.getCount() < count) return false;
            for (Supplier<Item> s : anyOf) if (stack.is(s.get())) return true;
            return false;
        }

        public Item first() {
            return anyOf.get(0).get();
        }

        public List<Item> items() {
            return anyOf.stream().map(Supplier::get).toList();
        }
    }

    public record Recipe(String id, List<Part> parts, boolean bowl, Supplier<Item> result, int count, int ticks) {
        public ItemStack resultStack() {
            return new ItemStack(result.get(), count);
        }

        /**
         * Whether the four ingredient stacks hold exactly these parts (one item each, any order, no extras) and the
         * bowl slot holds a bowl when one is needed. Returns the slot used for each part, or null.
         */
        @Nullable
        public int[] match(List<ItemStack> inputs, ItemStack bowlSlot) {
            if (bowl && !bowlSlot.is(Items.BOWL)) return null;
            int used = 0;
            int[] slots = new int[parts.size()];
            for (int k = 0; k < parts.size(); k++) {
                int found = -1;
                for (int i = 0; i < inputs.size(); i++) {
                    if ((used & (1 << i)) == 0 && parts.get(k).test(inputs.get(i))) {
                        found = i;
                        break;
                    }
                }
                if (found < 0) return null;
                used |= 1 << found;
                slots[k] = found;
            }
            for (int i = 0; i < inputs.size(); i++) if ((used & (1 << i)) == 0 && !inputs.get(i).isEmpty()) return null;
            return slots;
        }
    }

    private static final List<Recipe> ALL = new ArrayList<>();

    private GalleyRecipes() {}

    @SafeVarargs
    private static Part part(Supplier<Item>... items) {
        return new Part(Arrays.asList(items), 1);
    }

    private static Part two(Supplier<Item> item) {
        return new Part(List.of(item), 2);
    }

    private static void add(String id, int ticks, boolean bowl, Supplier<Item> result, int count, Part... parts) {
        ALL.add(new Recipe(id, List.of(parts), bowl, result, count, ticks));
    }

    public static List<Recipe> all() {
        if (ALL.isEmpty()) build();
        return ALL;
    }

    @Nullable
    public static Recipe byId(String id) {
        for (Recipe r : all()) if (r.id().equals(id)) return r;
        return null;
    }

    private static void build() {
        Part grazer = part(() -> WildItems.RAW_GRAZER_MEAT, () -> WildItems.GRAZER_STEAK);
        Part fillet = part(() -> WildItems.RAW_ALIEN_FILLET, () -> WildItems.SEARED_FILLET);
        Part shell = part(() -> WildItems.RAW_SHELLMEAT, () -> WildItems.STEAMED_SHELLMEAT);
        Part sunpod = part(() -> HalcyonItems.SUNPOD);
        Part veg = part(() -> Items.CARROT, () -> Items.POTATO, () -> Items.BAKED_POTATO, () -> Items.BEETROOT);
        // searing: the galley also cooks the raw catch (a furnace, smoker or campfire does too)
        add("grazer_steak", 60, false, () -> WildItems.GRAZER_STEAK, 1, part(() -> WildItems.RAW_GRAZER_MEAT));
        add("seared_fillet", 60, false, () -> WildItems.SEARED_FILLET, 1, part(() -> WildItems.RAW_ALIEN_FILLET));
        add("steamed_shellmeat", 60, false, () -> WildItems.STEAMED_SHELLMEAT, 1, part(() -> WildItems.RAW_SHELLMEAT));
        // meals
        add("grazer_stew", 100, true, () -> WildItems.GRAZER_STEW, 1, grazer, sunpod, veg);
        add("reef_chowder", 100, true, () -> WildItems.REEF_CHOWDER, 1, fillet, shell,
            part(() -> ElysianItems.SEAGRAPE, () -> Items.KELP, () -> Items.DRIED_KELP));
        add("frontier_chili", 100, true, () -> WildItems.FRONTIER_CHILI, 1, grazer, part(() -> WildItems.EMBER_GLAND), sunpod);
        add("vitalis_broth", 100, true, () -> WildItems.VITALIS_BROTH, 1, part(() -> ElysianItems.VITALIS_ROOT), shell);
        add("sweetglow_tart", 100, false, () -> WildItems.SWEETGLOW_TART, 2, two(() -> ElysianItems.SWEETGLOW_BERRY),
            part(() -> Items.WHEAT), part(() -> Items.EGG));
        add("stuffed_sunpod", 100, false, () -> WildItems.STUFFED_SUNPOD, 1, sunpod, shell, part(() -> Items.WHEAT, () -> Items.BREAD));
        // expedition food: small, light, stacks
        add("trail_ration", 100, false, () -> WildItems.TRAIL_RATION, 3, part(() -> WildItems.GRAZER_STEAK), sunpod,
            part(() -> ElysianItems.SEAGRAPE, () -> ElysianItems.SWEETGLOW_BERRY, () -> Items.SWEET_BERRIES));
        add("diver_jerky", 80, false, () -> WildItems.DIVER_JERKY, 2, fillet, part(() -> Items.DRIED_KELP, () -> Items.KELP));
    }

    /** The recipe the inputs make, or null. */
    @Nullable
    public static Recipe find(List<ItemStack> inputs, ItemStack bowl) {
        for (Recipe r : all()) if (r.match(inputs, bowl) != null) return r;
        return null;
    }
}
