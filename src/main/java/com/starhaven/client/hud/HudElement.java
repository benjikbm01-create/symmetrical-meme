package com.starhaven.client.hud;

import java.util.Locale;

/**
 * Every Starhaven HUD element the HUD editor can move, scale and hide (saved per client in
 * {@code starhaven-client.properties}). The zone is where it goes on "auto"; the order is the order elements stack in
 * their zone.
 */
public enum HudElement {
    OXYGEN(Zone.RIGHT),
    HAZARDS(Zone.RIGHT),
    JETPACK(Zone.RIGHT),
    VEHICLE(Zone.LEFT),
    VESSEL(Zone.TOP_LEFT),
    HINTS(Zone.TOP_LEFT),
    FLIGHT(Zone.MID_LEFT),
    COMPASS(Zone.TOP),
    TRANSIT(Zone.TOP),
    STORM(Zone.TOP),
    EVENT(Zone.TOP),   // Stage 7H: solar flare / meteor shower countdown
    WAYPOINT(Zone.TOP),
    BUILDER(Zone.TOP),
    SCANNER(Zone.CENTER),
    DETECTOR(Zone.CENTER);

    public enum Zone { RIGHT, LEFT, TOP_LEFT, MID_LEFT, TOP, CENTER }

    public final Zone zone;

    HudElement(Zone zone) {
        this.zone = zone;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Its name in the settings and the HUD editor. */
    public String key() {
        return "screen.starhaven.ui.hud.element." + id();
    }
}
