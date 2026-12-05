package com.starhaven.fabricator;

import com.starhaven.guide.Hints;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Server side of crafting at the Fabricator: validated, all-or-nothing, straight from the player's inventory. */
public final class Fabrication {

    private Fabrication() {}

    public static void craft(ServerPlayer player, BlockPos fabricator, String recipeId) {
        if (!player.level().getBlockState(fabricator).is(ModBlocks.FABRICATOR) || player.distanceToSqr(fabricator.getCenter()) > 64) return;
        FabricatorRecipe recipe = FabricatorRecipes.byId(recipeId).orElse(null);
        if (recipe == null) return;
        if (!recipe.unlocked(player.getAttachedOrCreate(ModAttachments.PLAYER).discoveries())) {
            player.displayClientMessage(Component.translatable("fabricator.starhaven.locked").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!recipe.affordable(player)) {
            player.displayClientMessage(Component.translatable("fabricator.starhaven.missing_parts").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!player.getAbilities().instabuild) {
            for (FabricatorRecipe.Part part : recipe.parts()) {
                int left = part.count();
                var inv = player.getInventory();
                for (int i = 0; i < inv.items.size() && left > 0; i++) {
                    ItemStack s = inv.items.get(i);
                    if (part.matches(s)) {
                        int take = Math.min(left, s.getCount());
                        s.shrink(take);
                        left -= take;
                    }
                }
            }
        }
        ItemStack result = new ItemStack(recipe.result(), recipe.count());
        // Stage 4: tanks and shelter packs are made empty; oxygen only comes from generators (via refill stations etc.)
        if (Oxygen.capacity(result) > 0) Oxygen.setStored(result, 0);
        if (result.getItem() instanceof com.starhaven.explore.ShelterPackItem) com.starhaven.explore.ShelterPackItem.setOxygen(result, 0);
        player.getInventory().placeItemBackInInventory(result);
        player.level().playSound(null, fabricator, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 1, 1.2f);
        player.level().playSound(null, fabricator, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.4f, 1.8f);
        com.starhaven.block.FabricatorBlock.startWork(player.serverLevel(), fabricator);   // Stage 7: the gantry runs
        if (recipe.result() == ModItems.SPACESUIT_HELMET || recipe.result() == ModItems.OXYGEN_TANK) Hints.show(player, "spacesuit");
        if (recipe.result() == ModItems.SOLAR_PANEL) Hints.show(player, "electricity");
        if (recipe.result() == ModItems.FUEL_REFINERY) Hints.show(player, "refinery");
    }
}
