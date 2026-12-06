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

### Superseded by 7B-gui-all
The pilot's "not done" list (the other screens, the accessibility options, the HUD editor, the settings screen) is
done below.

## Implemented — 7B every screen, HUD, accessibility, settings (workstream 7B-gui-all, 2026-12-05)
✅ = done and run in a real client (screenshots + the text check), 🛠 = planned / not done.

### Framework additions (`client/ui`)
- ✅ `UiTextField` (a vanilla EditBox placed by the layout; names of docks, ships, crews, beacons, the handbook search),
  `TextView` (long text that scrolls by whole lines, paragraphs with a tone or a server colour made readable),
  `UiSlider`, `UiPanelScreen` (base of the server-driven consoles: same `PanelAction`s, rebuild on new data),
  `FlowRow.add`, `UiButton.icon(Supplier)`, `SlotGrid` (inactive slots take no room; faded "ghost" item in an empty
  slot), scroll positions kept across rebuilds by node id (`UiNode.state/restore`), `Ui.positioner()` (tooltips kept
  inside the screen's own pixels).
- ✅ `UiColors.readable(colour, surface)` (any colour from elsewhere mixed until it reaches 4.5:1, 7:1 in high contrast)
  and `good()/warn()/bad()` fills that follow the colour-blind setting.

### Screens converted (every Starhaven screen in `client/**` is now framework-built)
- ✅ **Machine template** (`MachineScreen`, used by `ProcessScreen` for all 18 one-input machines — Research Station,
  Orbital Crystallizer, Water Extractor, Atmospheric Processor, Fuel Cell, Asteroid Drill, Methane Harvester, Arc
  Furnace, Regolith Processor, Atmospheric Collector, Cryo Condenser, Survey Scanner, Deep-Space Relay, Interstellar Nav
  Array, Deep Drill, Nebula Gas Collector, Horizon Array, Deep Cryo Plant — and by the Fuel Refinery): IN (its big slot
  with the accepted item drawn faded while empty, or what it draws from: ice, a lode, liquid methane) → an animated
  picture of the process (`MachinePictures`: drill, arc, oven, pump, chemistry, fuel cell, cooler, collector, crystal,
  lab, dish, scanner, course plot; crisp whole-number scaling) → OUT (its slot or what it makes: power, water, map
  sites, a link, a route), the items it takes and makes as icons with counts, a status chip (icon + word), progress,
  power as what the grid gives against what it asks, the machine's own reading, the status sentence, the inventory.
  `MachineSpecs` is the client-side table of what each machine takes and makes (description only; rules unchanged).
- ✅ **Cockpit** (the ship from the side with its tank at the fuel level, fuel slot, gauges, upgrade icons with their
  effect, Navigation with the reason it is unavailable, cargo + inventory), **Vehicle** (rover/exosuit/Selkie drawn
  with battery and headlights, lights/recover/pack each saying why when unavailable, upgrades with their effects),
  **Deep-Space Observatory** (target list with lock + state word, the telescope field with a progress ring, the
  calibration slots with the needed items faded in them).
- ✅ **Docking port** (pad picture with the docked ship, names, access, depot or Odyssey bay reserves, power, which
  craft fit as ✓/✗ + class name, the docked ship's gauges, refuel/return with reasons), **Shipyard** (Build / Docked
  ship / Engines tabs; blueprint list, ship drawn, research/orbit checklist, parts have/need; upgrade slots and modules
  with Install/Remove and reasons; engines list and data sheet), **Engineering** (systems diagram fuel → generator →
  battery / water → life support → air, gauges, upgrades, actions with reasons), **Crew** (members with online/offline
  as icon + word, invites, what a crew shares as three icons with words).
- ✅ **Odyssey bridge, people, engineering, life support, engines, Flagship Yard** and the **6I consoles** (Fusion
  Reactor, Hub, Project): the server-driven page laid out as tabs, wrapping lines in readable colours with their
  gauges and per-line buttons, the name box, the page's buttons. **Deck map** (deck tabs, the plan scaled to the space,
  room list with "you are here", room notes, a legend of icons and words).
- ✅ **PDA**: seven tabs; the **handbook is searchable** (title and text, live) and **organised in sections** (All,
  Basics, Habitats, Power & resources, Ships & travel, Odyssey, Places, Science) with a match count; scrolling text;
  the map tab's chart; the status tab's air gauge (time left at the current breathing rate; the radiation gauge was removed with radiation); Crew,
  Galaxy and **Settings** buttons.
- ✅ **Survey beacon** (preview of the lamp and its compass mark, named colour swatches), **module picker** (list +
  floor plan from above with doorways and glass, parts have/need, "Use this module"), **galaxy map standalone**
  (`GalaxyScreen`: the same map in the framework frame with Places/Plan tabs, Here, Fit, Done).
- Audio settings: absorbed into the settings screen (`AudioSettingsScreen` now opens its Audio tab).

### HUD (`client/hud/Hud`, `HudElement`, `HudDraw`)
- ✅ Every read-out is an element on a dark plate (icon + word, numbers beside gauges, text wrapped to the plate):
  oxygen, hazards, jetpack, vehicle, vessel, hints, local flight, compass, journey panel, storm banner, telescope
  target, habitat builder, scanner, resource detector (the old `StarhavenHud`/`Stage3Hud` drawing is replaced).
- ✅ **Oxygen time left uses the real breathing rate**: the server sends the suit's current rate (the same rate its
  low-oxygen warnings use: heat, cold, dust storms) in the Environment packet (`rate`, hundredths of O₂/s; 0 when the
  suit is not drawn on → the client uses the plain 1 O₂/s); the HUD and the PDA show `O₂ ÷ rate`, and "Breathing ×2"
  when the rate is raised.
- ✅ Placement: "auto" (the old stacking columns, plus top-centre and under-crosshair stacks) or pinned by
  the **HUD editor**; per-element size (50–200 %) and visibility; saved per client (`hud.<element>.place`).
- ✅ **Nothing in the top-left corner on "auto"** (player request: minimap mods draw there). The hint card and the
  vessel panel moved to the top centre, stacked in a fixed order under the compass, the journey panel and the storm and
  event banners, so none of them overlap; the whole top-centre stack starts below vanilla boss bars when any show
  (counted through a client accessor mixin). The hint card is at most 220 px wide (half the screen on small windows) and
  wraps inside its plate; it no longer slides in. Elements a player already pinned in the HUD editor stay where they are.
  Tempest's storm-interference label (drawn by `ObsidianClient`, not an element) takes the next free line of the same
  stack instead of y = 4, so it no longer covers the compass.
- ✅ The 7H environmental-event banner (solar flare / meteor shower) is the HUD's `EVENT` element (movable, scalable,
  hideable) instead of its own drawing.

### Accessibility and the settings screen
- ✅ **Larger text** (`UiScale`): Starhaven screens drawn one or two GUI-scale steps larger (always a whole number of
  window pixels per GUI pixel), laid out again in the smaller space; mouse, tooltips and the text check follow.
- ✅ **High contrast** (near-black on the panels, white on plain black displays, darker HUD plates), **colour-blind-safe
  palette** (blue / orange / vermilion instead of green / red, for fills and text, server colours remapped too; icons
  and words were already there), **reduced motion and flashes** (Tempest lightning flash ×0.25 capped and no bolts,
  journey/warp streaks ×0.15, the Fusion Reactor's plasma steady, the arc furnace's arc steady, the storm-static HUD
  overlay replaced by a steady label, blinking warnings steady (the hint card no longer slides for anyone), the journey overlay's
  stars do not streak, the deck map marker steady). There is no camera shake in Starhaven to gate.
- ✅ **One Starhaven settings screen** (`SettingsScreen`, PDA → Settings, and **Mod Menu** → Configure through the
  optional `modmenu` entrypoint; Mod Menu is compile-only): Accessibility (with a live preview), HUD (editor, per-element
  visibility and size), Display (sky quality, saved), Audio (every volume, vacuum filter, music options), and
  **Server rules** kept apart — every `config/starhaven.properties` value read-only for players; operators (and the
  host of a single-player world) can change `travel.time_percent`, `capstone.time_percent` and `odyssey.build_seconds`
  through the `server_setting` packet, which the server checks (permission, key, range, step), saves to the file and
  broadcasts to every player.
- 🛠 Keyboard: Tab/arrows/Enter work on every framework widget; the galaxy map's own side-panel buttons are still
  mouse-only (as before).

### Text check of every screen (7B-gui-all, real client)
- ✅ `runGuiShots` checks **101 cases × 32 combinations = 3,232 frames** (78 before the 7F/7G/7H merges and the
  top-centre HUD): every Starhaven screen and view (every machine menu — 29 Starhaven menus incl. the 7G automation
  machines and the 7F Galley, + the two vanilla chest menus Starhaven storage blocks open —, the 7H Atmosphere Controller and Science Desk, the 7F
  Discovery Log ×5 categories plain and complete, Oxygen Generator, Fabricator, Navigation ×3 tabs and the vessel's Navigation/Engineering aboard a docked
  Wayfarer, cockpit, rover, observatory, dock, shipyard ×3, crew, 6I ×3, PDA ×7 + a handbook search, module picker,
  settings ×5, HUD editor, galaxy map, beacon, deck maps, the Odyssey's five pages, the HUD on the Moon with and without
  a vanilla boss bar, and each of the 15 HUD elements alone) at 854×480, 1280×720, 1920×1080 and 2560×1440 with every GUI scale vanilla allows, in English
  and the pseudo-locale (+40 %), then larger text (three combinations), high contrast (two) and the colour-blind
  palette (one). Rules: OVERFLOW, CLIPPED, OVERLAP, CONTRAST (measured on the pixels), SMALL, CUT_NO_TOOLTIP,
  NARRATION, LEGACY (not a framework screen), EMPTY (a HUD case with no text).
- ✅ Result: **0 violations in 3,232 frames** (101 cases, one full run on 2026-12-06 after the last change) —
  `docs/TESTING.md` (Stage 7B GUI, every screen) and `docs/screenshots/stage7_gui/gui-audit-report-all.txt`.
- Not covered by the check: item tooltips (vanilla), chat and vanilla screens, the galaxy map's in-map buttons by
  keyboard. `-PguiCases=a,b` re-checks only the cases whose names start with those prefixes.
- Clip areas under "larger text": vanilla's `enableScissor` ignores the pose, so screens that clip (galaxy map,
  Navigation maps) use `Ui.scissor`, which moves the rectangle through the pose first.
