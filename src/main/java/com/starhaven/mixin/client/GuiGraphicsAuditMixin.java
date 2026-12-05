package com.starhaven.mixin.client;

import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.TextAudit;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stage 7 text check ({@link TextAudit}): records text drawn by screens that do not use the framework yet, the clip
 * areas around it, and skips item count numbers. Does nothing unless the client test harness switched the audit on.
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsAuditMixin {

    @Inject(method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I", at = @At("HEAD"))
    private void starhaven$auditString(Font font, String text, int x, int y, int colour, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (TextAudit.enabled && text != null) {
            TextAudit.legacy(text, font.width(text), x, y, colour, shadow, ((GuiGraphics) (Object) this).pose().last().pose());
        }
    }

    @Inject(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I", at = @At("HEAD"))
    private void starhaven$auditSequence(Font font, FormattedCharSequence text, int x, int y, int colour, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (TextAudit.enabled && text != null) {
            TextAudit.legacy(Text.plain(text), font.width(text), x, y, colour, shadow, ((GuiGraphics) (Object) this).pose().last().pose());
        }
    }

    @Inject(method = "enableScissor", at = @At("HEAD"))
    private void starhaven$auditScissor(int x0, int y0, int x1, int y1, CallbackInfo ci) {
        if (TextAudit.enabled) TextAudit.pushScissor(x0, y0, x1, y1);   // vanilla scissors ignore the pose (Ui.scissor moves them)
    }

    @Inject(method = "disableScissor", at = @At("HEAD"))
    private void starhaven$auditScissorEnd(CallbackInfo ci) {
        if (TextAudit.enabled) TextAudit.popScissor();
    }

    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("HEAD"))
    private void starhaven$auditDecorationsStart(Font font, ItemStack stack, int x, int y, String count, CallbackInfo ci) {
        if (TextAudit.enabled) TextAudit.suppress(true);
    }

    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("RETURN"))
    private void starhaven$auditDecorationsEnd(Font font, ItemStack stack, int x, int y, String count, CallbackInfo ci) {
        if (TextAudit.enabled) TextAudit.suppress(false);
    }
}
