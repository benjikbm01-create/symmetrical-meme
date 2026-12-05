package com.starhaven.client.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Children side by side at their natural size, wrapping onto another line when the row is full (legends, chip
 * groups, button bars). Its height grows with the number of lines, so nothing is pushed out of the panel.
 */
public class FlowRow extends UiNode {

    private final int gap;
    private final List<UiNode> kids;

    public FlowRow(int gap, UiNode... kids) {
        this.gap = gap;
        this.kids = new ArrayList<>(Arrays.stream(kids).filter(k -> k != null).toList());
    }

    public FlowRow add(UiNode k) {
        if (k != null) kids.add(k);
        return this;
    }

    @Override
    public List<UiNode> kids() {
        return kids;
    }

    @Override
    protected int prefW(Ui ui) {
        int sum = Math.max(0, kids.size() - 1) * gap;
        for (UiNode k : kids) sum += k.measureW(ui);
        return sum;
    }

    @Override
    protected int prefH(Ui ui, int width) {
        return place(ui, width, false);
    }

    @Override
    protected void arrange(Ui ui) {
        place(ui, w, true);
    }

    /** Lays the children out in lines (when {@code apply}); returns the total height. */
    private int place(Ui ui, int width, boolean apply) {
        int cx = 0, cy = 0, lineH = 0, lineStart = 0;
        List<int[]> pos = new ArrayList<>();
        for (int i = 0; i < kids.size(); i++) {
            UiNode k = kids.get(i);
            int kw = Math.min(width, k.measureW(ui)), kh = k.measureH(ui, kw);
            if (cx > 0 && cx + kw > width) {
                cy += lineH + gap;
                cx = 0;
                lineH = 0;
                lineStart = i;
            }
            pos.add(new int[]{cx, cy, kw, kh});
            cx += kw + gap;
            lineH = Math.max(lineH, kh);
        }
        if (apply) {
            for (int i = 0; i < kids.size(); i++) {
                int[] p = pos.get(i);
                kids.get(i).layout(ui, x + p[0], y + p[1], p[2], p[3], surface);
            }
        }
        return kids.isEmpty() ? 0 : cy + lineH;
    }
}
