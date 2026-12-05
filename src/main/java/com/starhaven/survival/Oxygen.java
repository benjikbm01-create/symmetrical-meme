package com.starhaven.survival;

import com.starhaven.config.StarhavenConfig;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Personal oxygen, in O₂ units (one unit = one second of breathing). The spacesuit holds its own supply (5, 10 or 20
 * minutes depending on its life-support module) and Oxygen Tanks anywhere in the inventory add to it. Oxygen is only
 * ever moved, never created: it comes out of a source (refill station, ship or vehicle reservoir, oxygen candle) and
 * goes into the suit, then the tanks. Breathing in vacuum uses the suit first, then the tanks.
 */
public final class Oxygen {

    /** Pre-Stage-4 tanks counted ticks of breathing; their full capacities, for converting old items. */
    private static final int LEGACY_TANK = 90 * 20, LEGACY_LARGE_TANK = 180 * 20;

    private Oxygen() {}

    /** All four slots sealed: spacesuit pieces, or (Stage 7D) family armour sealed with a spacesuit piece. */
    public static boolean wearsFullSuit(Player player) {
        return Suits.isSuitPiece(player.getItemBySlot(EquipmentSlot.HEAD), EquipmentSlot.HEAD)
            && Suits.isSuitPiece(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST)
            && Suits.isSuitPiece(player.getItemBySlot(EquipmentSlot.LEGS), EquipmentSlot.LEGS)
            && Suits.isSuitPiece(player.getItemBySlot(EquipmentSlot.FEET), EquipmentSlot.FEET);
    }

    // ------------------------------------------------------------------ portable tanks

    public static int capacity(ItemStack stack) {
        if (stack.is(ModItems.OXYGEN_TANK)) return StarhavenConfig.TANK.get();
        if (stack.is(ModItems.HIGH_CAPACITY_OXYGEN_TANK)) return StarhavenConfig.TANK_LARGE.get();
        return 0;
    }

    private static int legacyCapacity(ItemStack stack) {
        return stack.is(ModItems.HIGH_CAPACITY_OXYGEN_TANK) ? LEGACY_LARGE_TANK : LEGACY_TANK;
    }

    /** O₂ in a tank. Tanks from before Stage 4 are read in proportion to their old fill (and converted on next use). */
    public static int stored(ItemStack stack) {
        int cap = capacity(stack);
        if (cap == 0) return 0;
        Integer units = stack.get(ModDataComponents.O2);
        if (units != null) return Math.max(0, units);
        Integer legacy = stack.get(ModDataComponents.OXYGEN);
        if (legacy != null) return (int) Math.round(cap * Math.min(1.0, legacy / (double) legacyCapacity(stack)));
        return 0;
    }

    public static void setStored(ItemStack stack, int value) {
        stack.set(ModDataComponents.O2, Math.max(0, Math.min(capacity(stack), value)));
        stack.remove(ModDataComponents.OXYGEN);
    }

    /** One-time conversion of a pre-Stage-4 tank; returns true if the stack changed. */
    public static boolean migrate(ItemStack stack) {
        if (capacity(stack) == 0 || !stack.has(ModDataComponents.OXYGEN) || stack.has(ModDataComponents.O2)) return false;
        int value = stored(stack);
        setStored(stack, value);
        return true;
    }

    // ------------------------------------------------------------------ suit

    /** The suit's own supply: basic, improved (Oxygen Reserve module) or advanced (Advanced Life Support module). */
    public static int suitCapacity(Player player) {
        if (Suits.has(player, Suits.LIFE_SUPPORT)) return StarhavenConfig.SUIT_ADVANCED.get();
        if (Suits.has(player, Suits.OXYGEN_RESERVE)) return StarhavenConfig.SUIT_IMPROVED.get();
        return StarhavenConfig.SUIT_BASIC.get();
    }

    /** Suit tier for the HUD: 0 basic, 1 improved, 2 advanced. */
    public static int suitTier(Player player) {
        if (Suits.has(player, Suits.LIFE_SUPPORT)) return 2;
        return Suits.has(player, Suits.OXYGEN_RESERVE) ? 1 : 0;
    }

    public static int suit(Player player) {
        return player.getAttachedOrCreate(ModAttachments.PLAYER).suitOxygen();
    }

    private static void setSuit(Player player, int value) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        if (data.suitOxygen() != value) player.setAttached(ModAttachments.PLAYER, data.withSuitOxygen(Math.max(0, value)));
    }

    /** Total O₂ (suit + tanks); the suit counts only while it is worn. */
    public static int total(Player player) {
        int sum = wearsFullSuit(player) ? suit(player) : 0;
        for (ItemStack stack : tanks(player)) sum += stored(stack);
        return sum;
    }

    /** Total capacity (suit + tanks). */
    public static int totalCapacity(Player player) {
        int sum = wearsFullSuit(player) ? suitCapacity(player) : 0;
        for (ItemStack stack : tanks(player)) sum += capacity(stack);
        return sum;
    }

    /** How much more O₂ the suit and tanks could take. */
    public static int room(Player player) {
        int room = wearsFullSuit(player) ? Math.max(0, suitCapacity(player) - suit(player)) : 0;
        for (ItemStack stack : tanks(player)) room += Math.max(0, capacity(stack) - stored(stack));
        return room;
    }

    /** Breathes {@code units} from the suit first, then from tanks. Returns what could not be supplied. */
    public static int consume(Player player, int units) {
        int missing = units;
        if (wearsFullSuit(player)) {
            int fromSuit = Math.min(missing, suit(player));
            if (fromSuit > 0) setSuit(player, suit(player) - fromSuit);
            missing -= fromSuit;
        }
        for (ItemStack stack : tanks(player)) {
            if (missing <= 0) break;
            int take = Math.min(missing, stored(stack));
            if (take > 0) setStored(stack, stored(stack) - take);
            missing -= take;
        }
        return missing;
    }

    /**
     * Puts up to {@code units} into the suit, then the tanks. The caller must already have taken this oxygen out of a
     * real source; whatever this returns as not accepted must go back to that source.
     */
    public static int fill(Player player, int units) {
        int left = units;
        if (wearsFullSuit(player)) {
            int toSuit = Math.min(left, Math.max(0, suitCapacity(player) - suit(player)));
            if (toSuit > 0) setSuit(player, suit(player) + toSuit);
            left -= toSuit;
        }
        for (ItemStack stack : tanks(player)) {
            if (left <= 0) break;
            int add = Math.min(left, capacity(stack) - stored(stack));
            if (add > 0) {
                setStored(stack, stored(stack) + add);
                left -= add;
            }
        }
        return units - left;
    }

    public static List<ItemStack> tanks(Player player) {
        List<ItemStack> out = new ArrayList<>();
        if (capacity(player.getOffhandItem()) > 0) out.add(player.getOffhandItem());
        for (ItemStack stack : player.getInventory().items) if (capacity(stack) > 0) out.add(stack);
        return out;
    }

    /** "4:05" for O₂ units (seconds of breathing). */
    public static String time(int units) {
        int s = Math.max(0, units);
        if (s >= 3600) return String.format("%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
        return String.format("%d:%02d", s / 60, s % 60);
    }

    /** Seconds as a plain number (warnings). */
    public static String seconds(int units) {
        return Integer.toString(Math.max(0, units));
    }
}
