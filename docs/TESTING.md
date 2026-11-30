# Testing

Real results from this environment (Linux container, Java 21, no GPU, no sound device). Nothing here is assumed from
compilation alone.

## 1. GameTests — `./gradlew runGametest` → 9/9 passed
Report: `build/gametest/junit.xml`.

| Test | Checks |
|---|---|
| oxygenSuitThenTanksThenRefill | suit drains before tanks; refill order; capacities |
| fabricatorCraftsFromInventory | all-or-nothing craft, exact ingredient removal, filled tank |
| refineryRunsOnBatteryPower | 4 coal → 2 canisters; battery paid exactly 80 t × 20 E per item |
| refineryWithoutPowerExplainsWhy | NO_POWER status, nothing consumed |
| moduleTransformsAreConsistent | local ↔ world inverse for all module types × 4 rotations |
| habitatBuildsConnectsAndBreathes | build room, snap airlock, port opens, no air → generator fills → breathable; outer open = airlock vacuum, both open = venting; breach + repair; deconstruct + refund, port re-capped |
| shuttleStatePersists | fuel, cargo slot positions, landing sites survive save/load |
| moonTerrainHasCraters | Moon density function produces crater depressions |
| recipesExist | every crafting/smelting recipe and Fabricator blueprint resolves |

## 2. Survival loop on a dedicated server — `runSelftest1` → 36/36 passed
`WorldSelfTest` phase 1: a fresh world on a real dedicated server, played by a survival-mode player that has no
client (`build/selftest/report-phase1.txt`). What the harness does for the player: hands over the vanilla materials
after demonstrating real mining (iron ore → raw iron, coal ore → coal), moves the player, and presses the buttons the
screens press (Fabricator recipe, cockpit slots, Launch). Everything else is the mod's real server code.

Steps, all PASS:
1. Moon dimension present; new player joins in survival, gets the PDA and the welcome hint; Earth air breathable.
2. Fabricator crafted through the vanilla crafting recipe and placed as a block.
3. Every Stage 1 item crafted at the Fabricator from an exact bill of materials (111 iron, 51 copper, 33 glass,
   27 redstone, 2 panes, 10 wool, 7 gold nuggets, 3 furnaces, 3 buckets, 2 pistons) — nothing left over except the
   habitat's glass and copper; the high-capacity tank correctly stays locked before ilmenite is scanned.
4. Scanner discovers iron ore; spacesuit equipped by right-click; 45 s + 90 s oxygen.
5. Three solar panels + battery + refinery placed in a row: 12 coal → 6 canisters in 970 ticks on solar power.
6. Skylark kit assembled on the pad; boarding; 6 canisters poured (fuel 600); habitat kit stowed in the hold.
7. Launch from the cockpit: 600 fuel burned, cockpit closed; ascent → transit → descent → landed on lunar regolith
   in 485 ticks; exactly one shuttle exists (none left on Earth); Moon landing hint; gravity attribute 0.0132.
8. Out of the cockpit: vacuum; suit oxygen drains ~1 s per second; no damage with a suit. A second player without a
   suit takes vacuum damage once vanilla's 3 s join protection ends.
9. Cargo unloaded intact. Natural resources within 40 blocks of the landing: 643 ilmenite ore, 70 lunar ice.
10. Scans: regolith, ilmenite, lunar ice (unlock hints shown). Mining 3 natural lunar ice blocks → 6 ice crystals.
11. Room built with the Habitat Builder (cost 10 panels taken), airlock snapped to its south port (port opens);
    no oxygen yet.
12. Solar panels outside against the hull, battery + oxygen generator + refinery inside: habitat pressurised in
    4 ticks, generator "Producing oxygen".
13. Airlock: outer door open → airlock vacuum, room still pressurised; close behind → **cycling** (no air) →
    pressurised after the 3 s cycle → inner door → room: habitat air; suit and tank refilled; never hurt.
14. Refinery turns ice into 3 canisters on the Moon in 474 ticks; battery charging.
15. Building a corridor without panels is refused with "Missing 4× Structural Panel."
16. Board on the Moon, pour 3 canisters, stow regolith samples, launch home: lands back on the **same Earth pad** in
    399 ticks; no copy left on the Moon; Earth gravity restored.

## 3. Save and reload — `runSelftest2` → 8/8 passed
Same world after a full server stop/start (`build/selftest/report-phase2.txt`): the player rejoins with discoveries,
suit, oxygen and tools and is not welcomed twice; the shuttle is on the pad with its fuel and the regolith in hold
slot 0; the Moon habitat (room + airlock, still linked, pressurised), its oxygen and its battery charge match the
values at save time; the returning player breathes in the habitat again; standing in the habitat with an Emergency
Recovery Beacon, the 5 s channel brings them to the Earth spawn (weakened), and the shuttle stays on its pad.

## 4. Real client — `runClientshots` under Xvfb → 26 screenshots
`ClientShots` starts the real game client (software OpenGL under Xvfb, 1280×720, no sound device), loads a copy of the
self-test world and drives it: Earth base, Fabricator, PDA, refinery, cockpit, **a real launch → transit → descent →
landing on the Moon**, the Moon sky in four directions, terrain, the habitat outside and inside, the oxygen generator,
builder previews, the module picker, the vacuum HUD and the inventory. The camera player hovers and is invulnerable
(it is a camera, not a test subject). A selection is in `docs/screenshots/`.

Verified visually: shuttle model and lights, launch flames/smoke, transit overlay, Moon craters and maria, black sky
with Earth and the sun, habitat hull/glass/lights/ports, machines, all screens and HUD elements readable at GUI
scale 2.

The screenshots found five problems, all fixed and re-shot:
- Habitat Builder centred a free-standing module on the aimed block, so the player was always "in the way" → the
  module now starts at the aimed block and extends away from the player.
- Cockpit: fuel/return lines collided with the Launch button → button moved to the top of the display.
- Refinery and Oxygen Generator text ran past the panel edge → shortened and fitted (ellipsis helper).
- The seated pilot stuck out through the shuttle roof → seat lowered.
- Builder HUD instruction line was cut mid-word → wider panel, ellipsis.

## Bug found and fixed by these tests
- Shuttle cargo lost slot positions on save (GameTest) → saved with slot indices.
- Opening and closing the airlock's outer door within one second skipped the pressure cycle (self-test) → opening the
  outer door now vents the airlock immediately.
- Cockpit screen: "Sit in the pilot seat" text overlapped the cargo label (code review) → moved into the display.
- Fixes from the screenshots are listed in section 4.

## Not tested / limitations of testing
- No human has played this build. Feel (jump height, timings, difficulty), readability at other GUI scales and
  client-side input (keybinds, mouse) are untested.
- Sound is untested (no audio device in the container).
- Rendering is checked only by screenshots from a software-rendered client; frame rate on real hardware is unknown.
- Client input was not exercised: the screenshot driver opens screens and sends the same packets the buttons send.
- Multiplayer was not tested (singleplayer-first design; the server logic is multiplayer-safe by construction).
