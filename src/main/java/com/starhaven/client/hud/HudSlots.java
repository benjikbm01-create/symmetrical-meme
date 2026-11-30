package com.starhaven.client.hud;

/**
 * Where Starhaven's HUD blocks go, so they never cover the hotbar, hearts, food, armour or each other at any GUI
 * scale. Two columns: survival readouts (oxygen, hazards, jetpack) on the right, the vehicle panel on the left.
 * When the screen is wide enough a column sits beside the hotbar; otherwise it stacks above the vanilla bars.
 * Each block asks for its height and gets the top y of its slot; blocks stack upwards in the order they ask.
 */
public final class HudSlots {

    /** Width of a column block (oxygen bar 96 + padding). */
    public static final int RIGHT_W = 100, LEFT_W = 152;
    private static final int HOTBAR_HALF = 91, GAP = 6, VANILLA_BARS = 62;

    private static int w, h, rightX, leftX, rightY, leftY;

    private HudSlots() {}

    /** Start of a frame (called once, before any Starhaven HUD block draws). */
    public static void begin(int guiWidth, int guiHeight) {
        w = guiWidth;
        h = guiHeight;
        int side = w / 2 - HOTBAR_HALF - GAP * 2;            // free width beside the hotbar on each side
        if (side >= RIGHT_W) {
            rightX = w / 2 + HOTBAR_HALF + GAP;
            rightY = h - 3;
        } else {
            rightX = w / 2 + HOTBAR_HALF - RIGHT_W + 4;
            rightY = h - VANILLA_BARS;
        }
        if (side >= LEFT_W) {
            leftX = w / 2 - HOTBAR_HALF - GAP - LEFT_W;
            leftY = h - 3;
        } else {
            leftX = Math.max(3, w / 2 - HOTBAR_HALF);
            leftY = h - VANILLA_BARS;
        }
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

    /** True when the left column had to move above the vanilla bars (narrow screens / large GUI scale). */
    public static boolean leftStacked() {
        return leftY <= h - VANILLA_BARS;
    }
}
