package com.starhaven.client.ui;

/** Empty space: a fixed gap, or (with {@link #fill}) whatever is left over. */
public class Spacer extends UiNode {

    private final int size;

    public Spacer(int size) {
        this.size = size;
    }

    public static Spacer fill() {
        Spacer s = new Spacer(0);
        s.grow = 1;
        return s;
    }

    @Override
    protected int prefW(Ui ui) {
        return size;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return size;
    }
}
