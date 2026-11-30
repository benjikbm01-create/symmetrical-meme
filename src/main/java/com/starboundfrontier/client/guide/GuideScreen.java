package com.starboundfrontier.client.guide;

import com.starboundfrontier.client.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The Frontier Field Guide: a contents column of chapters (with item icons) on the left and the selected chapter's
 * wrapped text on the right, scrolled with the mouse wheel, the scrollbar, the arrow keys or Page Up/Down. Left/Right
 * switch chapters. Not a pause screen. The last chapter and scroll position are remembered for the session.
 * <p>
 * Sized for GUI scale 2 at 1280x720 (at most 400x236 scaled pixels) and shrinks to fit smaller windows.
 */
public class GuideScreen extends Screen {

    private static final int MAX_W = 400;
    private static final int MAX_H = 236;
    /** Contents row height: 14 rows fit the 236 px panel; a 16 px icon may overlap the next row by its transparent edge. */
    private static final int ROW = 15;
    private static final int LINE = 10;
    private static final int BULLET_INDENT = 9;
    private static final int WHEEL_LINES = 3;

    /** Session memory: reopening the guide returns to where the player left off. */
    @Nullable private static ResourceLocation lastChapter;
    private static int lastScroll;

    private final List<GuideChapter> chapters;
    private final List<Line> lines = new ArrayList<>();
    /** First line index of each page (section) of the current chapter. */
    private final List<Integer> pageStarts = new ArrayList<>();

    private int chapter;
    private int scroll;
    private int listScroll;
    private boolean draggingBar;

    // Layout (computed in init)
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    private int textX;
    private int textY;
    private int textW;
    private int textH;
    private int barX;

    private Button prevPage;
    private Button nextPage;

    /** One rendered line of chapter text. Spacers have empty text. */
    private record Line(FormattedCharSequence text, int indent, int color, boolean bullet) {
        static final Line SPACER = new Line(FormattedCharSequence.EMPTY, 0, 0, false);
    }

    public GuideScreen() {
        super(Component.translatable("item.starbound_frontier.field_guide"));
        this.chapters = GuideBook.chapters();
        int remembered = -1;
        for (int i = 0; i < chapters.size(); i++) {
            if (chapters.get(i).id().equals(lastChapter)) remembered = i;
        }
        this.chapter = Math.max(0, remembered);
        this.scroll = remembered >= 0 ? lastScroll : 0;
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected void init() {
        panelW = Math.min(MAX_W, width - 8);
        panelH = Math.min(MAX_H, height - 8);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;

        listX = left + 6;
        listY = top + 18;
        listW = Math.min(130, panelW / 3);
        listH = panelH - 18 - 6;

        textX = listX + listW + 6;
        textW = left + panelW - 6 - textX;
        textY = listY + 16;
        textH = panelH - (textY - top) - 28;
        barX = textX + textW - 6;

        int by = top + panelH - 22;
        prevPage = addRenderableWidget(Button.builder(Component.literal("<"), b -> jumpPage(-1))
            .bounds(textX, by, 20, 18)
            .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.translatableWithFallback("screen.starbound_frontier.guide.previous", "Previous page")))
            .build());
        nextPage = addRenderableWidget(Button.builder(Component.literal(">"), b -> jumpPage(1))
            .bounds(textX + 22, by, 20, 18)
            .tooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.translatableWithFallback("screen.starbound_frontier.guide.next", "Next page")))
            .build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
            .bounds(textX + textW - 60, by, 60, 18).build());

        rebuildLines();
        scroll = Mth.clamp(scroll, 0, maxScroll());
        revealChapterInList();
        refreshButtons();
    }

    private int visibleRows() {
        return Math.max(1, (listH - 2) / ROW);
    }

    private int visibleLines() {
        return Math.max(1, (textH - 8) / LINE);
    }

    private int maxScroll() {
        return Math.max(0, lines.size() - visibleLines());
    }

    private int maxListScroll() {
        return Math.max(0, chapters.size() - visibleRows());
    }

    private int textInnerWidth() {
        return textW - 12 - 6;
    }

    @Nullable
    private GuideChapter current() {
        return chapter >= 0 && chapter < chapters.size() ? chapters.get(chapter) : null;
    }

    // ------------------------------------------------------------------ text layout

    private void rebuildLines() {
        lines.clear();
        pageStarts.clear();
        int width = textInnerWidth();
        GuideChapter c = current();
        if (c == null) {
            pageStarts.add(0);
            Component empty = Component.translatableWithFallback("screen.starbound_frontier.guide.empty",
                "No field guide chapters were found. A resource pack may be replacing the guide.");
            for (FormattedCharSequence seq : font.split(empty, width)) lines.add(new Line(seq, 0, UiTheme.TEXT_DIM, false));
            return;
        }
        for (int p = 0; p < c.pages().size(); p++) {
            if (p > 0) lines.add(Line.SPACER);
            pageStarts.add(lines.size());
            int sectionStart = lines.size();
            for (String raw : c.pages().get(p).split("\n", -1)) {
                String text = raw.stripTrailing();
                if (text.isBlank()) {
                    lines.add(Line.SPACER);
                } else if (text.startsWith("# ")) {
                    if (lines.size() > sectionStart && lines.getLast() != Line.SPACER) lines.add(Line.SPACER);
                    wrap(text.substring(2).strip(), width, 0, UiTheme.ACCENT, false);
                } else if (text.startsWith("- ")) {
                    wrap(text.substring(2).strip(), width - BULLET_INDENT, BULLET_INDENT, UiTheme.TEXT, true);
                } else if (text.startsWith("! ")) {
                    wrap(text.substring(2).strip(), width, 0, UiTheme.AMBER, false);
                } else {
                    wrap(text, width, 0, UiTheme.TEXT, false);
                }
            }
        }
        if (pageStarts.isEmpty()) pageStarts.add(0);
    }

    private void wrap(String text, int width, int indent, int color, boolean bullet) {
        List<FormattedCharSequence> split = font.split(FormattedText.of(text), Math.max(20, width));
        for (int i = 0; i < split.size(); i++) lines.add(new Line(split.get(i), indent, color, bullet && i == 0));
    }

    /** 1-based page shown at the top of the text view (the last page once scrolled to the end). */
    private int currentPage() {
        if (scroll >= maxScroll() && maxScroll() > 0) return pageStarts.size();
        int page = 1;
        for (int i = 0; i < pageStarts.size(); i++) if (pageStarts.get(i) <= scroll) page = i + 1;
        return page;
    }

    /** Scrolls to the start of the next page, or back to the start of the current/previous one. */
    private void jumpPage(int delta) {
        int target = delta > 0 ? maxScroll() : 0;
        if (delta > 0) {
            for (int start : pageStarts) {
                if (start > scroll) {
                    target = start;
                    break;
                }
            }
        } else {
            for (int start : pageStarts) if (start < scroll) target = start;
        }
        setScroll(target);
    }

    private void setScroll(int value) {
        scroll = Mth.clamp(value, 0, maxScroll());
        refreshButtons();
    }

    private void selectChapter(int index) {
        if (index < 0 || index >= chapters.size() || index == chapter) return;
        chapter = index;
        scroll = 0;
        rebuildLines();
        revealChapterInList();
        refreshButtons();
    }

    private void revealChapterInList() {
        if (chapter < listScroll) listScroll = chapter;
        else if (chapter >= listScroll + visibleRows()) listScroll = chapter - visibleRows() + 1;
        listScroll = Mth.clamp(listScroll, 0, maxListScroll());
    }

    private void refreshButtons() {
        if (prevPage == null) return;
        prevPage.active = scroll > 0;
        nextPage.active = scroll < maxScroll();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        GuideChapter c = current();
        lastChapter = c == null ? null : c.id();
        lastScroll = scroll;
        super.removed();
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int row = rowAt(mouseX, mouseY);
        if (row >= 0) {
            GuideChapter c = chapters.get(row);
            if (font.width(c.title()) > listTitleWidth()) g.renderTooltip(font, Component.literal(c.title()), mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.panel(g, left, top, panelW, panelH);
        UiTheme.header(g, font, left + 1, top + 1, panelW - 2, title);
        if (!chapters.isEmpty()) {
            String count = Component.translatableWithFallback("screen.starbound_frontier.guide.chapter", "Chapter %s of %s",
                chapter + 1, chapters.size()).getString();
            g.drawString(font, count, left + panelW - 5 - font.width(count), top + 3, UiTheme.TEXT_DIM, false);
        }
        renderList(g, mouseX, mouseY);
        renderText(g, mouseX, mouseY);
        renderFooter(g);
    }

    private int listTitleWidth() {
        return listW - 22 - (maxListScroll() > 0 ? 6 : 3);
    }

    private void renderList(GuiGraphics g, int mouseX, int mouseY) {
        UiTheme.inset(g, listX, listY, listW, listH);
        int hovered = rowAt(mouseX, mouseY);
        int rows = Math.min(visibleRows(), chapters.size() - listScroll);
        for (int r = 0; r < rows; r++) {
            int index = listScroll + r;
            GuideChapter c = chapters.get(index);
            int y = listY + 1 + r * ROW;
            if (index == chapter) {
                g.fill(listX + 1, y, listX + listW - 1, y + ROW, UiTheme.SELECTION);
                g.fill(listX + 1, y, listX + 3, y + ROW, UiTheme.ACCENT);
            } else if (index == hovered) {
                g.fill(listX + 1, y, listX + listW - 1, y + ROW, 0x22FFFFFF);
            }
            g.renderItem(c.icon(), listX + 4, y);
            String name = font.plainSubstrByWidth(c.title(), listTitleWidth());
            if (!name.equals(c.title()) && name.length() > 1) name = name.substring(0, name.length() - 1) + "…";
            g.drawString(font, name, listX + 22, y + 4, index == chapter ? UiTheme.ACCENT : UiTheme.TEXT, false);
        }
        if (maxListScroll() > 0) {
            scrollbar(g, listX + listW - 5, listY + 2, listH - 4, listScroll, maxListScroll(), visibleRows(), chapters.size(), false);
        }
    }

    private void renderText(GuiGraphics g, int mouseX, int mouseY) {
        GuideChapter c = current();
        UiTheme.header(g, font, textX, listY, textW, c == null ? title : Component.literal(font.plainSubstrByWidth(c.title(), textW - 8)));
        UiTheme.inset(g, textX, textY, textW, textH);
        int x = textX + 6;
        int y = textY + 5;
        int end = Math.min(lines.size(), scroll + visibleLines());
        for (int i = scroll; i < end; i++) {
            Line line = lines.get(i);
            int ly = y + (i - scroll) * LINE;
            if (line.bullet()) g.drawString(font, "•", x + 1, ly, UiTheme.ACCENT_DIM, false);
            g.drawString(font, line.text(), x + line.indent(), ly, line.color(), false);
        }
        if (maxScroll() > 0) {
            boolean hot = draggingBar || overBar(mouseX, mouseY);
            scrollbar(g, barX, textY + 3, textH - 6, scroll, maxScroll(), visibleLines(), lines.size(), hot);
        }
    }

    private void renderFooter(GuiGraphics g) {
        if (current() == null) return;
        int by = top + panelH - 22;
        String page = Component.translatableWithFallback("screen.starbound_frontier.guide.page", "Page %s of %s",
            currentPage(), pageStarts.size()).getString();
        int x = textX + 48;
        g.drawString(font, page, x, by + 5, UiTheme.TEXT_DIM, false);
        // Reading progress pips: one per page, lit up to the current one.
        int pipsX = x + font.width(page) + 6;
        int room = textX + textW - 66 - pipsX;
        int pages = pageStarts.size();
        if (pages > 1 && room >= pages * 4) {
            for (int i = 0; i < pages; i++) {
                int px = pipsX + i * 4;
                g.fill(px, by + 8, px + 3, by + 11, i < currentPage() ? UiTheme.ACCENT : UiTheme.BEZEL_DARK);
            }
        }
    }

    private static void scrollbar(GuiGraphics g, int x, int y, int h, int value, int max, int visible, int total, boolean hot) {
        g.fill(x, y, x + 3, y + h, UiTheme.BEZEL_DARK);
        int thumb = Math.max(8, h * visible / Math.max(1, total));
        int ty = y + (int) Math.round((h - thumb) * (value / (double) Math.max(1, max)));
        g.fill(x, ty, x + 3, ty + thumb, hot ? UiTheme.ACCENT : UiTheme.ACCENT_DIM);
    }

    // ------------------------------------------------------------------ input

    private int rowAt(double mouseX, double mouseY) {
        if (mouseX < listX + 1 || mouseX >= listX + listW - 1 || mouseY < listY + 1) return -1;
        int r = (int) ((mouseY - listY - 1) / ROW);
        if (r >= visibleRows()) return -1;
        int index = listScroll + r;
        return index < chapters.size() ? index : -1;
    }

    private boolean overText(double mouseX, double mouseY) {
        return mouseX >= textX && mouseX < textX + textW && mouseY >= listY && mouseY < textY + textH;
    }

    private boolean overBar(double mouseX, double mouseY) {
        return maxScroll() > 0 && mouseX >= barX - 2 && mouseX < barX + 5 && mouseY >= textY + 3 && mouseY < textY + textH - 3;
    }

    private void dragBarTo(double mouseY) {
        int h = textH - 6;
        int thumb = Math.max(8, h * visibleLines() / Math.max(1, lines.size()));
        double t = (mouseY - (textY + 3) - thumb / 2.0) / Math.max(1, h - thumb);
        setScroll((int) Math.round(Mth.clamp(t, 0, 1) * maxScroll()));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int row = rowAt(mouseX, mouseY);
            if (row >= 0) {
                selectChapter(row);
                return true;
            }
            if (overBar(mouseX, mouseY)) {
                draggingBar = true;
                dragBarTo(mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingBar && button == 0) {
            dragBarTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) draggingBar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0) return false;
        if (mouseX >= listX && mouseX < listX + listW && mouseY >= listY && mouseY < listY + listH) {
            listScroll = Mth.clamp(listScroll - (int) Math.signum(scrollY), 0, maxListScroll());
        } else {
            setScroll(scroll - (int) Math.signum(scrollY) * WHEEL_LINES);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> setScroll(scroll - 1);
            case GLFW.GLFW_KEY_DOWN -> setScroll(scroll + 1);
            case GLFW.GLFW_KEY_PAGE_UP -> jumpPage(-1);
            case GLFW.GLFW_KEY_PAGE_DOWN -> jumpPage(1);
            case GLFW.GLFW_KEY_HOME -> setScroll(0);
            case GLFW.GLFW_KEY_END -> setScroll(maxScroll());
            case GLFW.GLFW_KEY_LEFT -> selectChapter(chapter - 1);
            case GLFW.GLFW_KEY_RIGHT -> selectChapter(chapter + 1);
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return true;
    }
}
