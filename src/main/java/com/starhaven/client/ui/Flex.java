package com.starhaven.client.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A row or a column of nodes with a gap between them. Along the axis each child gets what it asks for; the space left
 * over is shared by the children that {@link UiNode#grow grow}, in proportion to their weights. Across the axis
 * children stretch to the full size unless they ask to be aligned.
 */
public class Flex extends UiNode {

    public enum Align { STRETCH, START, CENTER, END }

    private final boolean row;
    private final int gap;
    private final List<UiNode> kids;
    /** Main-axis justification of the whole group when nothing grows. */
    private Align justify = Align.START;

    public Flex(boolean row, int gap, UiNode... kids) {
        this.row = row;
        this.gap = gap;
        this.kids = new ArrayList<>(Arrays.stream(kids).filter(k -> k != null).toList());
    }

    public static Flex row(int gap, UiNode... kids) {
        return new Flex(true, gap, kids);
    }

    public static Flex col(int gap, UiNode... kids) {
        return new Flex(false, gap, kids);
    }

    public Flex add(UiNode k) {
        if (k != null) kids.add(k);
        return this;
    }

    public Flex justify(Align a) {
        this.justify = a;
        return this;
    }

    @Override
    public List<UiNode> kids() {
        return kids;
    }

    private int gaps() {
        return Math.max(0, kids.size() - 1) * gap;
    }

    @Override
    protected int prefW(Ui ui) {
        if (row) {
            int sum = gaps();
            for (UiNode k : kids) sum += k.measureW(ui);
            return sum;
        }
        int max = 0;
        for (UiNode k : kids) max = Math.max(max, k.measureW(ui));
        return max;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        if (row) {
            int[] widths = mainSizes(ui, width);
            int max = 0;
            for (int i = 0; i < kids.size(); i++) max = Math.max(max, kids.get(i).measureH(ui, widths[i]));
            return max;
        }
        int sum = gaps();
        for (UiNode k : kids) sum += k.measureH(ui, crossWidth(ui, k, width));
        return sum;
    }

    private int crossWidth(Ui ui, UiNode k, int width) {
        return k.align == Align.STRETCH ? width : Math.min(width, k.measureW(ui));
    }

    /** Main-axis sizes for a row of the given width (children that grow share what is left). */
    private int[] mainSizes(Ui ui, int total) {
        int n = kids.size();
        int[] s = new int[n];
        int used = gaps();
        float weights = 0;
        for (int i = 0; i < n; i++) {
            UiNode k = kids.get(i);
            s[i] = k.grow > 0 && k.fixedW < 0 ? k.minW : k.measureW(ui);
            used += s[i];
            if (k.grow > 0 && k.fixedW < 0) weights += k.grow;
        }
        distribute(s, total - used, weights, true);
        return s;
    }

    private void distribute(int[] s, int left, float weights, boolean horizontal) {
        if (left <= 0 || weights <= 0) return;
        int given = 0, last = -1;
        for (int i = 0; i < s.length; i++) {
            UiNode k = kids.get(i);
            boolean grows = k.grow > 0 && (horizontal ? k.fixedW < 0 : k.fixedH < 0);
            if (!grows) continue;
            int add = (int) Math.floor(left * (k.grow / weights));
            int cap = horizontal ? k.maxW : k.maxH;
            add = Math.max(0, Math.min(add, cap - s[i]));
            s[i] += add;
            given += add;
            if (s[i] < cap) last = i;
        }
        if (last >= 0) {
            UiNode k = kids.get(last);
            s[last] = Math.min(s[last] + left - given, horizontal ? k.maxW : k.maxH);
        }
    }

    @Override
    protected void arrange(Ui ui) {
        int n = kids.size();
        if (n == 0) return;
        if (row) {
            int[] widths = mainSizes(ui, w);
            int total = gaps();
            for (int v : widths) total += v;
            int cx = x + offset(w - total);
            for (int i = 0; i < n; i++) {
                UiNode k = kids.get(i);
                int kh = k.align == Align.STRETCH ? h : Math.min(h, k.measureH(ui, widths[i]));
                int ky = y + switch (k.align) { case CENTER -> (h - kh) / 2; case END -> h - kh; default -> 0; };
                k.layout(ui, cx, ky, widths[i], kh, surface);
                cx += widths[i] + gap;
            }
        } else {
            int[] heights = new int[n];
            int used = gaps();
            float weights = 0;
            for (int i = 0; i < n; i++) {
                UiNode k = kids.get(i);
                boolean grows = k.grow > 0 && k.fixedH < 0;
                heights[i] = grows ? k.minH : k.measureH(ui, crossWidth(ui, k, w));
                used += heights[i];
                if (grows) weights += k.grow;
            }
            distribute(heights, h - used, weights, false);
            int total = gaps();
            for (int v : heights) total += v;
            int cy = y + offset(h - total);
            for (int i = 0; i < n; i++) {
                UiNode k = kids.get(i);
                int kw = crossWidth(ui, k, w);
                int kx = x + switch (k.align) { case CENTER -> (w - kw) / 2; case END -> w - kw; default -> 0; };
                k.layout(ui, kx, cy, kw, heights[i], surface);
                cy += heights[i] + gap;
            }
        }
    }

    private int offset(int free) {
        if (free <= 0) return 0;
        return switch (justify) { case CENTER -> free / 2; case END -> free; default -> 0; };
    }
}
