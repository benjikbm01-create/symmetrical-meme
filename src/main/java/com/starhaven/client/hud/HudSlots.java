package com.starhaven.client.hud;

/**
 * Where Starhaven's HUD elements go when they are on "auto" (the HUD editor can also pin each one to a spot), so they
 * never cover the hotbar, hearts, food, armour or each other at any GUI scale. Columns: survival readouts (oxygen,
 * hazards, jetpack) on the right, the vehicle panel on the left — beside the hotbar when the screen is wide enough,
 * otherwise stacked above the vanilla bars; down the top centre (below any vanilla boss bars) the compass, journey
 * panel, storm and event banners, the hint card, the vessel panel, waypoint and builder; scanner and detector read-outs
 * under the crosshair. Nothing sits in the top-left corner on "auto" any more: that is where minimap mods draw.
 * Each element asks for its height and gets the top y of its slot; elements stack in the order they ask.
 */
public final class HudSlots {

    /** Width of a column element. */
    public static final int RIGHT_W = 116, LEFT_W = 152;
    private static final int HOTBAR_HALF = 91, GAP = 6, VANILLA_BARS = 62;

    private static int w, h, rightX, leftX, rightY, leftY, topY, topLeftY, centerY;

    private HudSlots() {}

    /** Start of a frame (called once, before any Starhaven HUD element draws). */
    public static void begin(int guiWidth, int guiHeight) {
        begin(guiWidth, guiHeight, 0);
    }

    /** As {@link #begin(int, int)}, with the top-centre stack starting at {@code topStart} (below the boss bars). */
    public static void begin(int guiWidth, int guiHeight, int topStart) {
        w = guiWidth;
        h = guiHeight;
        int side = w / 2 - HOTBAR_HALF - GAP * 2;            // free width beside the hotbar on each side
        if (side >= RIGHT_W) {
            rightX = w / 2 + HOTBAR_HALF + GAP;
            rightY = h - 3;
        } else {
            rightX = Math.max(3, Math.min(w - RIGHT_W - 3, w / 2 + HOTBAR_HALF - RIGHT_W + 4));
            rightY = h - VANILLA_BARS;
        }
        if (side >= LEFT_W) {
            leftX = w / 2 - HOTBAR_HALF - GAP - LEFT_W;
            leftY = h - 3;
        } else {
            leftX = Math.max(3, w / 2 - HOTBAR_HALF);
            leftY = h - VANILLA_BARS;
        }
        topY = Math.max(4, topStart);
        topLeftY = 6;
        centerY = h / 2 + 12;
    }

    public static int width() {
        return w;
    }

    public static int height() {
        return h;
    }

    /** x of the right column. */
    public static int rightX() {
        return rightX;
    }

    public static int leftX() {
        return leftX;
    }

    /** Reserves {@code height} pixels in the right column; returns the top y. */
    public static int takeRight(int height) {
        rightY -= height;
        return rightY;
    }

    public static int takeLeft(int height) {
        leftY -= height;
        return leftY;
    }

    /** The top centre: compass, storm banner, waypoint, builder card, journey panel (downwards). */
    public static int takeTop(int height) {
        int y = topY;
        topY += height;
        return y;
    }

    /** The top left (no element uses it on "auto" since Stage 7: minimaps live there). */
    public static int takeTopLeft(int height) {
        int y = topLeftY;
        topLeftY += height;
        return y;
    }

    /** Under the crosshair: scanner, detector (downwards). */
    public static int takeCenter(int height) {
        int y = centerY;
        centerY += height;
        return y;
    }

    /** True when the left column had to move above the vanilla bars (narrow screens / large GUI scale). */
    public static boolean leftStacked() {
        return leftY <= h - VANILLA_BARS;
    }
}
