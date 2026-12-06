package com.starhaven.client.ui;

import com.starhaven.client.settings.ClientSettings;
import net.minecraft.client.Minecraft;

/**
 * "Larger text" (docs/STAGE7_GUI.md, accessibility): Starhaven screens are drawn one or two GUI-scale steps above the
 * rest of the GUI, and lay themselves out from the smaller space that leaves. The factor is always (scale + k) / scale,
 * so every GUI pixel stays a whole number of window pixels (sharp text), and it is only used while the window still
 * has vanilla's minimum of 320x240 GUI pixels at the bigger scale.
 */
public final class UiScale {

    private UiScale() {}

    public static float factor() {
        Minecraft mc = Minecraft.getInstance();
        int steps = ClientSettings.textSteps();
        if (steps <= 0 || mc.getWindow() == null) return 1f;
        int g = Math.max(1, (int) Math.round(mc.getWindow().getGuiScale()));
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        for (int k = steps; k > 0; k--) {
            int t = g + k;
            if (w / t >= 320 && h / t >= 240) return t / (float) g;
        }
        return 1f;
    }
}
