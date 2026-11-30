package com.starhaven.survival;

import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Oxygen bookkeeping, in ticks of breathing (20 = one second). The spacesuit has a small built-in supply; Oxygen Tanks
 * anywhere in the inventory add to it. In vacuum the suit is used first, then tanks; breathable air refills both.
 */
public final class Oxygen {

    public static final int SUIT_CAPACITY = 45 * 20;
    public static final int TANK_CAPACITY = 90 * 20;
    public static final int LARGE_TANK_CAPACITY = 180 * 20;
    /** Refill speed in breathable air, per second of real time (ticks of oxygen). */
    public static final int REFILL_PER_SECOND = 10 * 20;

    private Oxygen() {}

    public static boolean wearsFullSuit(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SPACESUIT_HELMET)
            && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SPACESUIT_CHESTPLATE)
            && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SPACESUIT_LEGGINGS)
            && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SPACESUIT_BOOTS);
    }

    public static int capacity(ItemStack stack) {
        if (stack.is(ModItems.OXYGEN_TANK)) return TANK_CAPACITY;
        if (stack.is(ModItems.HIGH_CAPACITY_OXYGEN_TANK)) return LARGE_TANK_CAPACITY;
        return 0;
    }

    public static int stored(ItemStack stack) {
        return capacity(stack) == 0 ? 0 : stack.getOrDefault(ModDataComponents.OXYGEN, 0);
    }

    public static void setStored(ItemStack stack, int value) {
        stack.set(ModDataComponents.OXYGEN, Math.max(0, Math.min(capacity(stack), value)));
    }

    /** The suit's own supply: 45 s, or 105 s with the Oxygen Reserve module. */
    public static int suitCapacity(Player player) {
        return SUIT_CAPACITY + (Suits.has(player, Suits.OXYGEN_RESERVE) ? 60 * 20 : 0);
    }

    public static int suit(Player player) {
        return player.getAttachedOrCreate(ModAttachments.PLAYER).suitOxygen();
    }

    /** Total oxygen (suit + tanks) in ticks; the suit counts only while it is worn. */
    public static int total(Player player) {
        int sum = wearsFullSuit(player) ? Math.min(suit(player), suitCapacity(player)) : 0;
        for (ItemStack stack : player.getInventory().items) sum += stored(stack);
        return sum + stored(player.getOffhandItem());
    }

    /** Total capacity (suit + tanks). */
    public static int totalCapacity(Player player) {
        int sum = wearsFullSuit(player) ? suitCapacity(player) : 0;
        for (ItemStack stack : player.getInventory().items) sum += capacity(stack);
        return sum + capacity(player.getOffhandItem());
    }

    /** Breathes {@code ticks} from the suit first, then from tanks. Returns what could not be supplied. */
    public static int consume(Player player, int ticks) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        int fromSuit = Math.min(ticks, data.suitOxygen());
        if (fromSuit > 0) player.setAttached(ModAttachments.PLAYER, data.withSuitOxygen(data.suitOxygen() - fromSuit));
        int missing = ticks - fromSuit;
        for (ItemStack stack : tanks(player)) {
            if (missing <= 0) break;
            int take = Math.min(missing, stored(stack));
            setStored(stack, stored(stack) - take);
            missing -= take;
        }
        return missing;
    }

    /** Refills the suit first, then tanks. */
    public static void refill(Player player, int ticks) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        int toSuit = Math.min(ticks, suitCapacity(player) - data.suitOxygen());
        if (toSuit > 0) player.setAttached(ModAttachments.PLAYER, data.withSuitOxygen(data.suitOxygen() + toSuit));
        int left = ticks - toSuit;
        for (ItemStack stack : tanks(player)) {
            if (left <= 0) break;
            int add = Math.min(left, capacity(stack) - stored(stack));
            if (add > 0) {
                setStored(stack, stored(stack) + add);
                left -= add;
            }
        }
    }

    private static java.util.List<ItemStack> tanks(Player player) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        if (capacity(player.getOffhandItem()) > 0) out.add(player.getOffhandItem());
        for (ItemStack stack : player.getInventory().items) if (capacity(stack) > 0) out.add(stack);
        return out;
    }

    public static String seconds(int ticks) {
        return Integer.toString((ticks + 19) / 20);
    }
}
