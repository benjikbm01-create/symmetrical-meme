package com.starhaven.guide;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModAttachments;
import com.starhaven.survival.PlayerData;
import com.starhaven.wildlife.DiscoveryLog;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;

import java.util.HashSet;
import java.util.Set;

/**
 * Stage 7I: first-time guidance that depends on what a player carries or has found, checked quietly per player
 * (spread over the ticks, one inventory look every 5 seconds while a hint is still unseen; nothing once all are seen):
 * <ul>
 *   <li>{@code planetary_equipment}: a material an equipment family is made from is in the inventory (the vanilla
 *       recipe-unlock advancement teaches its recipes at the same moment); the hint names no item;</li>
 *   <li>{@code wild_potions}: an alien brewing ingredient (Stage 7F) is in the inventory;</li>
 *   <li>the advancement {@code discovery_log} once the Discovery Log holds {@link #LOG_ENTRIES} entries (every 30 s
 *       until it is done).</li>
 * </ul>
 * No new save data: hints seen and advancements are the player's existing records.
 */
public final class ProgressHints {

    /** Entries (catalogued or seen) in the Discovery Log for the "Field Notes" advancement. */
    public static final int LOG_ENTRIES = 25;

    private static Set<Item> equipmentMaterials;
    private static Set<Item> brewingIngredients;

    private ProgressHints() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(ProgressHints::tick);
    }

    private static void tick(MinecraftServer server) {
        int t = server.getTickCount();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) continue;
            int phase = t + p.getId() * 7;
            if (phase % 100 == 50) inventory(p);
            if (phase % 600 == 300) log(p);
        }
    }

    /** The materials of every equipment family (the repair ingredient of its tools and armour). */
    public static Set<Item> equipmentMaterials() {
        if (equipmentMaterials != null) return equipmentMaterials;
        Set<Item> out = new HashSet<>();
        for (Item i : com.starhaven.equipment.EquipmentItems.all()) {
            if (i instanceof TieredItem ti) for (ItemStack s : ti.getTier().getRepairIngredient().getItems()) out.add(s.getItem());
            if (i instanceof ArmorItem ai) for (ItemStack s : ai.getMaterial().value().repairIngredient().get().getItems()) out.add(s.getItem());
        }
        equipmentMaterials = Set.copyOf(out);
        return equipmentMaterials;
    }

    /** The Starhaven ingredients of the alien potions (the first step from an Awkward Potion). */
    public static Set<Item> brewingIngredients() {
        if (brewingIngredients != null) return brewingIngredients;
        Set<Item> out = new HashSet<>();
        for (var m : com.starhaven.wildlife.WildPotions.MIXES) {
            if (BuiltInRegistries.ITEM.getKey(m.ingredient()).getNamespace().equals(Starhaven.MOD_ID)) out.add(m.ingredient());
        }
        brewingIngredients = Set.copyOf(out);
        return brewingIngredients;
    }

    /** One look through the inventory for the hints still unseen (public for the GameTests). */
    public static void inventory(ServerPlayer p) {
        PlayerData data = p.getAttachedOrCreate(ModAttachments.PLAYER);
        boolean equipment = !data.hasSeenHint("planetary_equipment"), potions = !data.hasSeenHint("wild_potions");
        if (!equipment && !potions) return;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            if (equipment && equipmentMaterials().contains(s.getItem())) {
                Hints.show(p, "planetary_equipment");
                equipment = false;
            }
            if (potions && brewingIngredients().contains(s.getItem())) {
                Hints.show(p, "wild_potions");
                potions = false;
            }
            if (!equipment && !potions) return;
        }
    }

    /** "Field Notes": enough entries in the Discovery Log (public for the GameTests). */
    public static void log(ServerPlayer p) {
        AdvancementHolder h = p.server.getAdvancements().get(Starhaven.id("discovery_log"));
        if (h == null || p.getAdvancements().getOrStartProgress(h).isDone()) return;
        if (logEntries(p) >= LOG_ENTRIES) com.starhaven.advancement.Milestones.award(p, "discovery_log");
    }

    /** Entries the player has in the Discovery Log, every category (catalogued or seen). */
    public static int logEntries(ServerPlayer p) {
        int n = 0;
        for (DiscoveryLog.Category c : DiscoveryLog.Category.values()) n += DiscoveryLog.entries(p, c, false).size();
        return n;
    }
}
