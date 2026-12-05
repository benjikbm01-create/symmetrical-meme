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

## Implemented — 7B GUI pilot (2026-12-04)
✅ = done and tested in a real client, 🛠 = planned (not started here).

### The framework (`com.starhaven.client.ui`, client only)
- ✅ **Screens**: `UiScreen` (no slots) and `UiMenuScreen<M>` (machines with slots) fill the window minus a margin of
  4–12 GUI px (`UiScreen.margin`) and lay out every frame from the space the GUI scale leaves. Focus survives rebuilds
  (resize, new server data) through node ids.
- ✅ **Layout**: `Flex.row/col` (gap; children ask for their natural size, `grow` shares what is left, `min`/`max`
  bounds, cross-axis `align`, main-axis `justify`), `FlowRow` (wraps onto more lines: legends, chip groups),
  `Frame` (panel / plate / inset / display / gridded display / title strip; padding; sets the *surface* so text colours
  stay readable), `ScrollBox` (shows whole children only, scroll bar + arrows, wheel and keys), `Spacer`, `Seam`.
  `build()` may branch on the space it has (e.g. the Oxygen Generator puts its gauges beside the inventory on short
  windows) — nothing is placed by hand-tuned pixels.
- ✅ **Text** (`Text`, and `Ui.text` for text on pictures/maps): always drawn into its box with the fit order
  wrap → `<key>.short` → "…" + tooltip of the whole text; never below vanilla size; colour from a *tone*
  (`NORMAL, DIM, ACCENT, GOOD, WARN, BAD, TITLE`) resolved per surface (`UiColors.Tone`), every pair ≥ 4.5:1;
  `reserve("9,999 / 9,999")` keeps changing numbers from shifting the layout.
- ✅ **Widgets**: `UiButton` (primary / light / tab; normal, hover, pressed, disabled, keyboard-focus states; click
  sound; Enter/Space; icon or item; icon-only with the label as tooltip), `Chip` (icon + word status), `Bar` (segmented,
  optional marker), `Dial`, `Icon` (8×8 tinted sprites), `ItemIcon`, `ListView` (row-snapped scrolling, Up/Down/Page/
  Home/End, Enter), `SlotGrid` (menu slots placed by the layout through the `SlotAccessor` mixin; big machine slots
  with an empty-slot icon), `Paint` (custom pictures), `Parts` (title bar, gauge row, checklist line).
- ✅ **Keyboard & narrator**: every node is a vanilla `GuiEventListener`/`NarratableEntry`, so Tab / Shift-Tab / arrow
  keys move focus (vanilla navigation), a yellow focus outline shows when the last input was the keyboard, and every
  node with a meaning has narration (labels, values, button state and why it is unavailable, list position, slots).
- ✅ **Sprites**: `tools/art/generate_gui.py` → `textures/gui/sprites/ui/*` (nine-slice plating with screws, plate,
  inset, display with scanlines, gridded display, title strip, slots, buttons ×7 states, tabs ×3, focus ring, scroll
  thumb, 25 icons); contact sheet `docs/art/contact_sheet_gui.png`.

### How to convert a screen
1. Extend `UiScreen` (or `UiMenuScreen<YourMenu>`); keep the constructor, the data and every packet/action exactly as
   before (server validation does not change).
2. Implement `UiNode build(Ui ui)`: `new Frame(Frame.Style.PANEL, Flex.col(5, Parts.titleBar(title, subtitle, chips,
   buttons…), …))`. Read live values through suppliers (`Text.of(() -> …)`, `new Bar(() -> fill, () -> colour)`), so the
   tree is built once and redrawn every frame; call `rebuildWidgets()` only when the *structure* changes.
3. Text only through `Text`/`Ui.text`; give long translations a `.short` variant in the lang generator
   (`tools/data/generate_stage7_gui_data.py` for this workstream's keys).
4. Menus: place `SlotGrid.inventory(slots(n, n + 36))` and `SlotGrid.single(slot, icon, narration)` nodes; slots no
   node shows are moved out of reach automatically.
5. Give focusable nodes an `id(...)` so focus survives rebuilds; add the screen to `GuiShots.cases()` and run the check.

### Pilot screens
- ✅ **Oxygen Generator** (machine template): title strip with a status chip (✓ RUNNING / NO WATER / NO POWER / FULL /
  OFF) and the on/off switch; a gridded display with *water in → animated electrolysis cell (or the Earth air
  compressor) → O₂-out dial → the tank being filled*; gauge rows for power, buffer, water and network storage (two per
  row on wide windows); the status sentence; the inventory. Same menu, same toggle button id.
- ✅ **Fabricator**: category tabs (item + word; item only with a tooltip on narrow windows), the blueprint list with a
  lock / tick / cross per row, the blueprint card (description, have/need per ingredient with ✓/✗, the reason it is
  locked), Fabricate. Same `Fabricate` packet, checked again on the server.
- ✅ **Navigation** (Sol / Galaxy / Plan tabs in one console): *Sol* — the Earth–Moon–Mars map or the solar system
  (scaled to the space, collision-free labels, ✓/⚠ markers and a visited dot instead of colour alone, a legend of
  chips, keyboard: arrow keys pick places), the destinations of the chosen place, the journey card (time, distance,
  fuel, environment, depot, fuel bar with the "after" mark, a ✓/✗ checklist: route, fuel, seated, landed, the return
  note) and LAUNCH (disabled with the reason as tooltip and narration). *Galaxy* / *Plan* — the galaxy map in planning
  mode for this ship, embedded (the separate planner screen is no longer needed from Navigation; "Go" brings the place
  back to the Sol tab). Same panel data and `launch` action.
- The galaxy map itself (also used standalone from the PDA and the observatory) got collision-free labels, AA text
  colours and side-panel lines that are never cut in half.

### The automated text check (`TextAudit`, `GuiShots`)
- ✅ While on, every text draw is recorded (framework text with its box; other screens through a `GuiGraphics` mixin,
  boxed by the innermost `UiTheme` frame/display they start in), with the clip area and colour. After the frame it
  checks **OVERFLOW** (ink outside the box), **CLIPPED** (glyphs cut by a clip area), **OVERLAP**, **CONTRAST**
  (measured on the rendered pixels: median background behind the glyphs vs the text colour, < 4.5:1 fails), **SMALL**
  (scaled below 1), **CUT_NO_TOOLTIP**, and for framework screens **NARRATION** (an interactive widget that says
  nothing). Off by default (one boolean check per draw).
- ✅ `PseudoLocale`: every translated string +40 % (letters doubled through each word, format arguments kept).
- ✅ `./gradlew runGuiShots` (run dir `build/guishots`, marker `gui-shots`, world `saves/gui`; Xvfb screen 2560×1440):
  builds a stage on the Moon with real blocks/entities, opens every Starhaven screen at 854×480, 1280×720, 1920×1080 and
  2560×1440 at every GUI scale 1–4 vanilla allows there, in English and in the pseudo-locale, writes
  `gui-audit-report.txt` and a screenshot per screen/size/scale (`screenshots/audit/`), plus the review set
  (`screenshots/stage7_gui/` → `docs/screenshots/stage7_gui/`). `-PguiOnly=shots|audit|pilot` runs a part.
  Results (`docs/TESTING.md`, Stage 7B): **pilot screens 0 violations in 130 frames** (5 views × 26 size/scale/locale
  combinations); every screen: 1,065 frames, the remaining screens' findings listed there for their conversion.

### Not done here (🛠)
- 🛠 Converting the other screens (list of their current violations in `docs/TESTING.md`, Stage 7B).
- 🛠 High-contrast option, "larger text" option, colour-blind palette option, reduced motion, HUD editor, the Starhaven
  settings screen (Mod Menu) — the framework's tones and surfaces are where a high-contrast palette plugs in.
