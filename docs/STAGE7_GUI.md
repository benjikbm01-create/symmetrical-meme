# Stage 7 proposal — GUI redesign and accessibility

Approved direction (by the player): the full-screen mockups in `docs/art/gui_mockups/` (Navigation, Oxygen Generator),
drawn by `tools/art/mockup_gui.py`. Bevelled white panels with screws and seams, dark displays with faint scanlines,
icons and gauges instead of lines of text, status as icon + word.

## Layout
- Every Starhaven screen fills the window minus a small margin and lays itself out from the space the GUI scale leaves
  (more room at bigger windows; text and icons stay at the GUI scale). Must work at GUI scales 1–4 and from 854×480 up
  to 2560×1440.
- One layout system shared by all screens (panels, columns, rows, gaps), so nothing is placed by hand-tuned pixels.
- Machine screens: input → picture of the process → output, then bars/status, then the player inventory.
- Consoles: tabs (e.g. Navigation: Sol / Galaxy / Plan) instead of separate screens for the same job.
- Lists scroll; maps pan and zoom.

## Text rule (hard requirement): text is never unreadable and never leaves its box
1. **Every piece of text is drawn into a box** (the layout system gives each label a width and height). No free-floating
   `drawString` calls.
2. **Fit order** when text is too long for its box: (a) wrap onto more lines if the box can grow or has room; (b) use the
   shorter variant of the text if the translation provides one (`...short` lang key); (c) only then shorten with "…" and
   show the full text in a tooltip on hover/focus. Text is never clipped mid-glyph, never overlaps other text, and never
   spills past a panel edge.
3. **Panels grow with their content** where the layout allows (cards, checklists, status lines), instead of cutting it.
4. **Readable contrast**: every text colour against its background meets at least WCAG AA contrast (4.5:1 for normal
   text); muted/secondary text included. A high-contrast option raises it further.
5. **Minimum size**: text is never drawn below the vanilla font size; a "larger text" option draws Starhaven screens
   at a bigger scale than the rest of the GUI.
6. **Translations**: layouts are tested with longer strings (a pseudo-locale that pads every string by ~40 %) so
   other languages fit too.
7. **Automated check**: a client test opens every Starhaven screen at GUI scales 1–4 and several window sizes (plus the
   long pseudo-locale), records every text draw with its box, and fails if any text exceeds its box, overlaps other
   text, or falls below the contrast threshold. Screenshots of every screen at every scale are saved for review.

## Accessibility
- Narrator support on every Starhaven screen (labels, values, button states).
- Never colour alone: every status has an icon and/or a word; colour-blind-safe palette option.
- Keyboard navigation: Tab / arrows / Enter on every panel; visible focus outline.
- Reduced motion and flashes option: tones down lightning flashes, power arcs, screen shake and warp streaks.
- HUD editor: move, scale and toggle each HUD element (oxygen, transit, hints, compass, vehicle panel, banners).
- One in-game Starhaven settings screen (with Mod Menu support): HUD, accessibility, sky quality, audio, travel.
- Click/hover sounds and hover/pressed button states.

## Process
Pilot: Oxygen Generator, Fabricator, Navigation in-game, with screenshots for approval; then every other screen by
family. The automated text/contrast check runs in CI-style GameTest/client runs from the first pilot screen onwards.
