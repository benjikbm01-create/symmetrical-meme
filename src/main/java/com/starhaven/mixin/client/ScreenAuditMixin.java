package com.starhaven.mixin.client;

import com.starhaven.client.ui.TextAudit;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stage 7 text check: one screen frame = one {@link TextAudit} record (only while the test harness has it on). */
@Mixin(Screen.class)
public abstract class ScreenAuditMixin {

    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void starhaven$auditBegin(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (TextAudit.enabled) TextAudit.beginFrame();
    }

    @Inject(method = "renderWithTooltip", at = @At("RETURN"))
    private void starhaven$auditEnd(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (TextAudit.enabled) TextAudit.endFrame();
    }
}
