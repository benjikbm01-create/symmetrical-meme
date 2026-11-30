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

    public static void render(GuiGraphics g, Minecraft mc, LocalPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof HabitatBuilderItem)) return;
        ModuleType type = HabitatBuilderItem.selected(stack);
        Font font = mc.font;
        int w = 248;
        int x = g.guiWidth() / 2 - w / 2;
        int y = 8;
        int lines = 3 + type.costs.size();
        g.fill(x - 1, y - 1, x + w + 1, y + lines * 10 + 9, 0xFFFFFFFF);
        g.fill(x, y, x + w, y + lines * 10 + 8, 0xE6102030);
        g.drawString(font, Component.translatable("hud.starhaven.builder.module", type.displayName()), x + 6, y + 4, UiTheme.CYAN, false);
        int ty = y + 15;
        for (ModuleType.Cost cost : type.costs) {
            int have = player.getInventory().countItem(cost.item());
            boolean ok = player.getAbilities().instabuild || have >= cost.count();
            g.drawString(font, Component.translatable("hud.starhaven.builder.cost", cost.item().getDescription(), Math.min(have, 999), cost.count()),
                x + 10, ty, ok ? UiTheme.GO : UiTheme.NO_GO, false);
            ty += 10;
        }
        HabitatBuilder.Plan plan = plan(mc, player);
        Component status;
        int color;
        if (plan == null) {
            status = Component.translatable("hud.starhaven.builder.aim");
            color = UiTheme.TEXT_DIM;
        } else if (plan.valid()) {
            status = Component.translatable(plan.snapModule() >= 0 ? "hud.starhaven.builder.ok_connect" : "hud.starhaven.builder.ok");
            color = UiTheme.GO;
        } else {
            status = plan.problem();
            color = UiTheme.NO_GO;
        }
        g.drawString(font, UiTheme.fit(font, status.getString(), w - 12), x + 6, ty + 2, color, false);
        g.drawString(font, UiTheme.fit(font, Component.translatable("hud.starhaven.builder.controls").getString(), w - 12),
            x + 6, ty + 13, UiTheme.TEXT_DIM, false);
    }
}
