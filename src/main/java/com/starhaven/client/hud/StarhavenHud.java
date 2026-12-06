package com.starhaven.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;

/** Everything Starhaven draws over the game (Stage 7: the elements of {@link Hud}, placed by the HUD editor). */
public final class StarhavenHud {

    private StarhavenHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Hud.render(g, delta);
    }
}
