package com.starhaven.client.hud;

import com.starhaven.client.ClientState;
import com.starhaven.client.UiTheme;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.ModuleType;
import com.starhaven.item.HabitatBuilderItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/** While the Habitat Builder is held: the selected module, its cost (have/need), whether it fits here, and the controls. */
public final class BuilderHud {

    private static HabitatBuilder.Plan cached;
    private static long cachedAt = -1;
    private static int turnSeen;

    private BuilderHud() {}

    /** The plan for what the player is aiming at (recomputed at most every 2 ticks). */
    @Nullable
    public static HabitatBuilder.Plan plan(Minecraft mc, LocalPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof HabitatBuilderItem)) return null;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        long now = mc.level.getGameTime();
        if (cached == null || now - cachedAt >= 2 || cached.type() != HabitatBuilderItem.selected(stack) || turnSeen != HabitatBuilderItem.turn(stack)) {
            turnSeen = HabitatBuilderItem.turn(stack);
            cached = HabitatBuilder.plan(mc.level, player, hit, HabitatBuilderItem.selected(stack), HabitatBuilderItem.turn(stack), ClientState.habitats);
            cachedAt = now;
        }
        return cached;
    }
}
