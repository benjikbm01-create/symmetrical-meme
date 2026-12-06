package com.starhaven.survival;

import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Spacesuit modules: installed into the chestplate, they work while the full suit is worn. */
public final class Suits {

    public static final String OXYGEN_RESERVE = "suit_oxygen_reserve";
    /** Stage 4: the advanced oxygen tier (20 minutes by default). */
    public static final String LIFE_SUPPORT = "suit_life_support";
    /** Stage 4: ceramic pressure plates — Venus' pressure and acid, the deep ocean of Europa. */
    public static final String PRESSURE_LAYER = "suit_pressure_layer";
    public static final String THERMAL_LINING = "suit_thermal_lining";
    /** Retired with radiation (DECISIONS 111): never installed again; one found in a suit is refunded (RadiationRetired). */
    public static final String RETIRED_RADIATION_SHIELDING = "suit_radiation_shielding";
    public static final String MANEUVERING_UNIT = "suit_maneuvering_unit";
    public static final String HELMET_LAMP = "suit_helmet_lamp";
    /** At most this many modules fit in one suit. */
    public static final int SLOTS = 3;

    private Suits() {}

    /**
     * Whether a stack is the spacesuit piece for a slot: the spacesuit item itself, or (Stage 7D) family armour sealed
     * with that spacesuit piece at a Smithing Table ({@link com.starhaven.equipment.SuitSeal}). Ordinary armour never is.
     */
    public static boolean isSuitPiece(ItemStack stack, EquipmentSlot slot) {
        return com.starhaven.equipment.SuitSeal.sealsSlot(stack, slot);
    }

    public static List<String> modules(ItemStack chest) {
        return chest.getOrDefault(ModDataComponents.SUIT_MODULES, List.of());
    }

    public static boolean has(Player player, String module) {
        if (!Oxygen.wearsFullSuit(player)) return false;
        return modules(player.getItemBySlot(EquipmentSlot.CHEST)).contains(module);
    }

    /** Installs a module into the worn chestplate. Returns the translation key of the outcome. */
    public static String install(Player player, String module) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (module.equals(RETIRED_RADIATION_SHIELDING)) return "message.starhaven.module_retired";
        if (!isSuitPiece(chest, EquipmentSlot.CHEST)) return "message.starhaven.module_need_suit";
        List<String> list = modules(chest);
        if (list.contains(module)) return "message.starhaven.module_already";
        if (list.size() >= SLOTS) return "message.starhaven.module_full";
        List<String> next = new ArrayList<>(list);
        next.add(module);
        chest.set(ModDataComponents.SUIT_MODULES, List.copyOf(next));
        return "message.starhaven.module_installed";
    }

    /** Removes a module back into the inventory (sneak-use the module item's slot is not needed: use the PDA). */
    public static boolean remove(Player player, String module) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        List<String> list = new ArrayList<>(modules(chest));
        if (!list.remove(module)) return false;
        chest.set(ModDataComponents.SUIT_MODULES, List.copyOf(list));
        return true;
    }
}
