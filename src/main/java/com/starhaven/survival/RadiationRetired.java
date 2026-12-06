package com.starhaven.survival;

import com.starhaven.Starhaven;
import com.starhaven.data.DataVersions;
import com.starhaven.registry.ModItems;
import com.starhaven.wildlife.WildEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayList;
import java.util.List;

/**
 * Radiation was removed from Starhaven (DECISIONS 110 – 114): no dose, no sickness, no shielding needed anywhere. The ids
 * of the gear that existed only for it stay registered (old saves, chests and ships keep loading), but the gear is
 * retired the way the Recovery Beacon was (DECISIONS 49): no recipe, not in the creative tab, a tooltip that says so,
 * and using one salvages it into the materials it was made of, so nobody loses what they paid for it.
 * <ul>
 *   <li>Suit Module: Radiation Shielding → 4 titanium, 2 gold, 1 circuit board. One already installed in a suit is
 *       taken out the first time that suit is worn (or at the player's one-time migration) and refunded the same way,
 *       which frees the module slot.</li>
 *   <li>Ship Upgrade: Radiation Shielding → 3 iridium, 6 titanium, 2 (empty) water canisters. One installed in a ship
 *       does nothing; the Shipyard Console (or the Odyssey's engineering console) takes it out as usual.</li>
 *   <li>Habitat Radiation Lining (made two at a time) → per piece a Structural Panel, per pair an iridium ingot and an
 *       (empty) water canister, rounded up. Lining already fitted to a module stays fitted and does nothing.</li>
 *   <li>Potions of Radiation Ward (potion, splash, lingering) → the same bottle as an Awkward Potion plus the Vitalis
 *       Root it was brewed with; Arrows of Radiation Ward → plain arrows. Converted in the inventory automatically,
 *       since a potion has no "use to salvage". The inert Radiation Ward effect is cleared.</li>
 * </ul>
 */
public final class RadiationRetired {

    private RadiationRetired() {}

    /** Whether an item is retired radiation gear (no recipe, salvage on use). */
    public static boolean retired(Item item) {
        return item == ModItems.SUIT_RADIATION_SHIELDING || item == ModItems.UPGRADE_RADIATION_SHIELDING
            || item == ModItems.HABITAT_RADIATION_LINING;
    }

    /** What a stack of retired gear salvages into (empty for anything else). */
    public static List<ItemStack> salvage(ItemStack stack) {
        List<ItemStack> out = new ArrayList<>();
        int n = stack.getCount();
        if (stack.is(ModItems.SUIT_RADIATION_SHIELDING)) {
            add(out, ModItems.TITANIUM_INGOT, 4 * n);
            add(out, Items.GOLD_INGOT, 2 * n);
            add(out, ModItems.CIRCUIT_BOARD, n);
        } else if (stack.is(ModItems.UPGRADE_RADIATION_SHIELDING)) {
            add(out, ModItems.IRIDIUM_INGOT, 3 * n);
            add(out, ModItems.TITANIUM_INGOT, 6 * n);
            add(out, ModItems.WATER_CANISTER, 2 * n);
        } else if (stack.is(ModItems.HABITAT_RADIATION_LINING)) {
            add(out, ModItems.STRUCTURAL_PANEL, n);
            add(out, ModItems.IRIDIUM_INGOT, (n + 1) / 2);
            add(out, ModItems.WATER_CANISTER, (n + 1) / 2);
        }
        return out;
    }

    private static void add(List<ItemStack> out, Item item, int count) {
        // split by the item's own stack size (water canisters stack to 1)
        int max = new ItemStack(item).getMaxStackSize();
        while (count > 0) {
            int c = Math.min(count, max);
            out.add(new ItemStack(item, c));
            count -= c;
        }
    }

    private static void give(Player player, List<ItemStack> stacks) {
        for (ItemStack s : stacks) player.getInventory().placeItemBackInInventory(s);
    }

    /** Using a retired item: salvages the whole stack into its materials. Server side only. */
    public static void salvageInHand(Player player, ItemStack stack) {
        if (player.level().isClientSide() || !retired(stack.getItem())) return;
        List<ItemStack> parts = salvage(stack);
        Component name = stack.getHoverName();
        stack.setCount(0);
        give(player, parts);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8f, 1.2f);
        player.displayClientMessage(Component.translatable("message.starhaven.radiation_retired_salvaged", name).withStyle(ChatFormatting.YELLOW), false);
    }

    /** The tooltip of every retired radiation item. */
    public static void tooltip(List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.starhaven.radiation_retired").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.starhaven.radiation_retired_use").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ------------------------------------------------------------------ conversion of what players carry

    /** Takes a Radiation Shielding module out of a suit chest piece; true if there was one (materials go to the player). */
    public static boolean stripModule(Player player, ItemStack chest) {
        if (chest.isEmpty()) return false;
        List<String> modules = Suits.modules(chest);
        if (!modules.contains(Suits.RETIRED_RADIATION_SHIELDING)) return false;
        List<String> next = new ArrayList<>(modules);
        next.remove(Suits.RETIRED_RADIATION_SHIELDING);
        chest.set(com.starhaven.registry.ModDataComponents.SUIT_MODULES, List.copyOf(next));
        give(player, salvage(new ItemStack(ModItems.SUIT_RADIATION_SHIELDING)));
        player.displayClientMessage(Component.translatable("message.starhaven.radiation_module_removed").withStyle(ChatFormatting.YELLOW), false);
        return true;
    }

    private static boolean ward(Holder<Potion> potion) {
        return potion.is(Starhaven.id("radiation_ward")) || potion.is(Starhaven.id("long_radiation_ward"));
    }

    /** Whether a stack holds a retired Radiation Ward potion (any bottle or a tipped arrow). */
    public static boolean wardPotion(ItemStack stack) {
        PotionContents c = stack.get(DataComponents.POTION_CONTENTS);
        return c != null && c.potion().isPresent() && ward(c.potion().get());
    }

    /**
     * Converts the Radiation Ward potions in one inventory slot: bottles become Awkward Potions of the same kind plus a
     * Vitalis Root each, tipped arrows plain arrows. Returns how many items were converted (0 if nothing).
     */
    private static int convertPotions(Player player, List<ItemStack> list, int slot) {
        ItemStack stack = list.get(slot);
        if (!wardPotion(stack)) return 0;
        int n = stack.getCount();
        if (stack.is(Items.TIPPED_ARROW)) {
            list.set(slot, new ItemStack(Items.ARROW, n));
        } else {
            ItemStack awkward = new ItemStack(stack.getItem(), n);
            awkward.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.AWKWARD));
            list.set(slot, awkward);
            player.getInventory().placeItemBackInInventory(new ItemStack(com.starhaven.elysian.ElysianItems.VITALIS_ROOT, n));
        }
        return n;
    }

    /**
     * Once a second for every player: a suit put on with an old Radiation Shielding module gives it back as materials,
     * Radiation Ward potions picked up from an old chest are converted, the inert effect is cleared.
     */
    public static void tick(ServerPlayer player) {
        stripModule(player, player.getItemBySlot(EquipmentSlot.CHEST));
        if (WildEffects.RADIATION_WARD != null && player.hasEffect(WildEffects.RADIATION_WARD)) player.removeEffect(WildEffects.RADIATION_WARD);
        int potions = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) potions += convertPotions(player, inv.items, i);
        for (int i = 0; i < inv.offhand.size(); i++) potions += convertPotions(player, inv.offhand, i);
        if (potions > 0) {
            player.displayClientMessage(Component.translatable("message.starhaven.radiation_ward_converted", potions).withStyle(ChatFormatting.YELLOW), false);
        }
    }

    /** The one-time player migration to data version 8 (called from {@code Migrations.player}). */
    public static void migrate(ServerPlayer player, int from) {
        int modules = 0;
        var inv = player.getInventory();
        for (ItemStack s : inv.armor) if (stripModule(player, s)) modules++;
        for (ItemStack s : inv.items) if (stripModule(player, s)) modules++;
        for (ItemStack s : inv.offhand) if (stripModule(player, s)) modules++;
        int potions = 0;
        for (int i = 0; i < inv.items.size(); i++) potions += convertPotions(player, inv.items, i);
        for (int i = 0; i < inv.offhand.size(); i++) potions += convertPotions(player, inv.offhand, i);
        boolean effect = WildEffects.RADIATION_WARD != null && player.removeEffect(WildEffects.RADIATION_WARD);
        int gear = 0;
        for (ItemStack s : inv.items) if (retired(s.getItem())) gear += s.getCount();
        DataVersions.log("player " + player.getGameProfile().getName(), from, "radiation removed: dose cleared, "
            + modules + " suit module(s) refunded, " + potions + " Radiation Ward potion(s) converted"
            + (effect ? ", Radiation Ward effect cleared" : "") + ", " + gear + " retired item(s) left to salvage");
        player.displayClientMessage(Component.translatable("message.starhaven.radiation_removed").withStyle(ChatFormatting.AQUA), false);
    }
}
