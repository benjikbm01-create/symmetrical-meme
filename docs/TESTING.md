# Testing

## Hotfix 0.5.1-stage5 — landing shake, cockpit "sit in the pilot seat", journey sky (backport), salvage recipes — 2026-12-02 (this sandbox: 4 cores, shared with other jobs)
Player report (multiplayer): "when you land at a dock in free flight it lags really bad and the camera violently shakes
back and forth, fixed by relogging" — and after 11db861: "still bugs all the time upon landing with L". 11db861 had
only been checked on an integrated server (no latency) with a take-off and an immediate landing, through a server-side
call instead of the L key; none of the three causes below shows up that way.

**Set-up (real network, real latency).** Dev dedicated server (`runLandreproServer`, flat world, port 25781) and a dev
client (`runLandreproClient`) joining through `tools/check/latency_proxy.py` (TCP proxy, both directions delayed,
order kept so jitter arrives in bunches); `tools/check/run_landrepro.sh <label> <delay> <jitter>` runs it all and stops
everything. The client (`LandReproClient`) plays like a person — G to take off, climb, fly with W, turn with the mouse,
L to land, or Shift down onto the ground — and logs per tick its copy of the ship next to the server's (a probe packet
from `LandRepro` every server tick) plus every position packet it receives for the ship. Scenarios: `hover` (take off,
L at once — the 11db861 case), `open` (80 ticks forward, L at ~1 block/tick), `fast` (150 ticks, top speed), `turn`
(L while turning 5°/tick), `pad` (L within 48 blocks of a Docking Port: assisted landing), `shift` (manual touchdown
with Shift, no L), `moon` (low gravity), `orbit` (Earth orbit, platform at y 100). `tools/check/analyze_landrepro.py`
summarises the logs. The server ran 20–60 % behind real time during the runs (other jobs on the machine), so packets
arrived in bunches — a harsh but real case.

**Root causes, from the logs (`build/landrepro-results/baseline`, 0.5.0 code, 100 ± 40 ms each way).**
1. *Stale position base after manual flight (the L landing).* While the pilot's client steers the ship (FLYING),
   vanilla 1.21.1's `ClientPacketListener.handleMoveEntity` drops the server's relative move packets for it **without
   updating the entity's position codec**. When the server takes over (DESCENDING), every relative move is decoded
   against the stale base — where the flight began, or the last 20-second teleport packet. Log, `hover`: at the hand-over
   the client ship is at y −45.03 (server −45.53), base still `−57.400` (the take-off spot); the first `MoveEntity d 0
   −0.25 0` puts it at **−57.65**, 12.4 blocks lower — under the ground — and it descends from there while the server
   is 12 blocks higher. In `open`/`fast`/`turn` the jump is 59–74 blocks *back towards the take-off point*. Error per
   scenario (client vs server): descending 12.1 / 66.9 / 59.0 / 74.1 / 15.6 / 49.5 / 66.9 (hover/open/fast/turn/pad/
   moon/orbit), still wrong after landing for 46–284 ticks, until vanilla's periodic absolute teleport (every 400
   updates) snaps it back — the camera sits inside the terrain (screenshot: void under the world), the world "lags"
   (chunks around the wrong place), then jumps. Relogging fixed it because a fresh spawn packet resets the base.
2. *Manual touchdown rubber-band (the "dock in free flight" report).* The client moved the ship without collisions
   (`noPhysics`), so pressing Shift took the hull into the ground; the server refuses any vehicle move that takes the
   hull from free space into blocks and sends the ship back (`ClientboundMoveVehiclePacket`). Log, `shift`: **562
   move-backs** in the scenario, the client alternating between y −60.08 and −61.08 every tick while the server held
   −59.58 — 0.42 above the ground, so its touchdown check never passed and the ship never landed (scenario FAIL after
   30 s). Every tick a packet each way: the violent shake and the lag.
3. *L opened Advancements.* Vanilla's Advancements key is also L, and vanilla gives each physical key to one key
   mapping only: with default controls, L in the cockpit opened the Advancements screen and never landed (first
   baseline run, `screen AdvancementsScreen`, no DESCENDING). The baseline above unbinds Advancements first, as the
   reporter evidently had.
Also found: with bunched packets a position-only update in the same tick dropped a pending turn (the hull kept its
approach yaw after parking until the 20-s teleport), and "Landed. %s fuel left." printed an empty string instead of
the fuel (wrong argument).

**Fix (`SkylarkEntity`, `ship/TrackerSync`, `StarhavenClient`, `mixin/client/KeyMapping*`, tracker accessors).** At
every hand-over into or out of manual flight the ship's vanilla tracker is told to send its next update as an absolute
position (its own `ClientboundTeleportEntityPacket`, which sets the position base on the server's side and on every
client), ordered before the state that hands control over, and sent even when the ship is not ticking that moment.
(The first version sent the packet from the ship's next server tick: it passed every dev run, but on the production
server the ship stopped ticking for ~200 ticks after L on the Moon — chunks still loading on an overloaded machine — and
a periodic relative packet in between was decoded from the stale base again, 49 blocks off; see `prod-part2` below.) Pressing L holds the ship still on the
client until the server takes over, so the server's last position from the client is where the descent starts (no jump
back by the network delay; the server's move-vehicle packet at the hand-over is then a no-op). Manual flight collides
with blocks and landed ships exactly like the server's movement check (a hull that is already stuck may still move
freely), so touching down rests on the ground instead of fighting the server. In a spacecraft seat the take-off and
land keys win over a vanilla key on the same physical key. `lerpTargetYRot` keeps a pending turn; the landed message
uses `%2$s`. No saved data changed (data version 4, no migration).

**After the fix (dev server + dev client).**
| run | latency each way | hover | open | fast | turn | pad | shift | moon | orbit |
|---|---|---|---|---|---|---|---|---|---|
| baseline (0.5.0) | 100 ± 40 ms | FAIL 12.4 | FAIL 66.9 | FAIL 59.0 | FAIL 74.1 | FAIL 15.3 | FAIL (562 move-backs, never landed) | FAIL 49.5 | error 66.9 while descending |
| fixed | 100 ± 40 ms | PASS | PASS | PASS | PASS | PASS | harness let go of Shift too late* | PASS | PASS |
| fixed150 | 150 ± 60 ms | PASS | PASS | PASS | PASS | PASS | PASS (3 move-backs) | PASS | PASS |
PASS = landed, client within 0.05 of the server at the end, eye moved < 0.5 blocks in the 15 s after landing, client
never more than 0.5 off the server while both say LANDED, and while descending never more than one network trip of
movement off (max seen 0.25 straight down, 0.6 onto a pad, 1.7 while turning at 150 ms). Baseline numbers are the
largest client–server distance in blocks. With the fix, L went to the land key with Advancements still on L (no
Advancements screen in either run). *In `fixed` the ship did touch down and land on the server with 2 move-backs; the
harness held Shift on the landed ship, which (as designed) steps the pilot out, so it never saw LANDED from the seat;
the harness now lets go of Shift once the hull rests, as a player does.

**"Sit in the pilot seat to launch" after a landing (second report, same hotfix).** Root cause: the cockpit menu
sent the ship's entity id as menu data, and vanilla sends menu data as 16-bit shorts
(`ClientboundContainerSetDataPacket`), so once a server's entity ids pass 32767 — any server that has run for a while;
a journey re-creates the ship with a fresh, higher id — the client's `CockpitScreen` looked up a wrong entity id, found
the player "not seated", disabled Navigation and said "sit in the pilot seat" (also in one-seaters). Singleplayer never
showed it: integrated servers pass packets without encoding them. Reproduced on the dedicated server with the
entity-id counter raised past 40 000 (scenarios `cockpit` = Skylark, `cockpitkestrel` = Kestrel: take off with G,
land with L, open the cockpit as jump does, Navigation → Launch to the Moon, open the cockpit again on arrival):
| run | Skylark after L landing | Skylark after journey arrival | Kestrel after L landing | Kestrel after journey |
|---|---|---|---|---|
| `cockpit-baseline` (0.5.0 menu) | (harness started on a stale seat) | — | **FAIL**: menu id −25502, riding 40034, "sit in the pilot seat" | **FAIL**: menu id 0 (read at once), riding 40036 |
| `cockpit-fixed` | PASS (menu 40003 = riding 40003) | PASS (40017) | PASS (40018) | PASS (40020) |
Fix: the id travels in two menu-data halves (`CockpitMenu`, index 1 low 16 bits, index 7 high bits). The Navigation
screen itself was never affected (its ship id travels as an NBT int). GameTest `cockpitMenuCarriesLargeShipIds` sends
the menu data through a short exactly as the network does, for ids 7 … 1 234 567, Skylark and Kestrel. Not reproduced
separately: "right after logging in while seated" — the same id path; a relog gives the ship a new id like any reload.

**GameTests** — final 0.5.1 code (with the Kestrel-cabin merge): **103/103 passed** (06:30). Runs just before, under
load average 15–30 on this shared machine, each had one timing-sensitive failure — `marsColumnHeights` cost per chunk
(36 ms against a 15 ms limit) or the known-flaky `aliencropsgrowontraysandsoil` — and passed in the next run. Before
the merge: 102/102 (97 earlier + `FlightSyncGameTests` ×3:
`cockpitMenuCarriesLargeShipIds`, `landingHandOverResyncsTrackers` (take-off and L each make the tracker's next update
absolute, sent by the next update; the server steers the descent; the pilot is still seated after landing),
`positionUpdateKeepsPendingTurn`; + the backported `JourneySkyGameTests` ×2); the merge adds the Kestrel-cabin `passengersSitInTheirGeneratedSeats`.

**Journey sky (backport of Stage 6 4b4cafe + e571ae5, without the Odyssey and galaxy parts).** `JourneySkyGameTests`
2/2 (in the 102 above). Real-client screenshots, `runJourneyshots` on a copy of this release's phase-7h world
(dev client, Xvfb, software rendering, 1280×720): 29 shots of four journeys, the drawn sizes logged per shot —
Skylark Earth → Moon at 12/52/92 %: Earth 53.9° → 17.1° → 8.0°, Moon 8.5° → 18.7° → 64.1°; Wayfarer Saturn orbit →
Halcyon orbit (between stars) at 10/50/90/97 %: Saturn 5.0° → 0.2° → gone, Viridia 0 → 0.3° → 6.4° → 19.5° — the same
numbers as on Stage 6. Eight of them in `docs/screenshots/journey_sky_0.5.1/`.

**Regression self-test** — `runSelftest7h` (road to Halcyon, fresh world, `capstone.time_percent=5`,
`travel.time_percent=20`): **16/16 passed** (relay aligned in 600 ticks, route charted in 1,199, Wayfarer jump Saturn
orbit → Viridia with 1,607 fuel and 240 s, walk out on Viridia, home with 5,537 fuel). Two earlier attempts did not
finish: the first had the default capstone length in its fresh config (relay timeout after 12,600 ticks — test
config, not a bug); the second was stopped by another job's `gradlew --stop` on this shared machine; the passing run
started the same JVM without Gradle (`tools/check/capture_run.sh`).

**Production check (final 0.5.1 build, including the merged Kestrel-cabin fix).** `release/starhaven-0.5.1-stage5.jar`
+ Fabric API 0.116.18 + the harness remapped to a separate test mod (`remapLandreproJar`, not part of the release) on
a real Fabric dedicated server (`fabric-server-launch`, loader 0.16.14, `nogui`, offline, flat world, port 25781),
and the production client (`prodClientLandrepro`, loader 0.19.2, Xvfb) joining through the latency proxy at
100 ± 40 ms each way (`tools/check/run_landrepro_prod.sh prod-final`): **10/10 scenarios PASS** — hover, open, fast,
turn, pad, shift, moon, orbit, and the cockpit checks (Skylark and Kestrel, entity ids above 40 000: after the L
landing and after a journey to the Moon the cockpit names the ship the player rides and enables Navigation).
Client–server distance while descending ≤ 1.0 block (one network trip of movement), after landing ≤ 0.01; manual
touchdown: 3 move-backs in the whole scenario (baseline: 562); no "moved wrongly/too quickly" warnings; L never opened
the Advancements screen. Earlier production attempts and what they found: `prod-part2` — the Moon scenario failed with
the first resync version (49 blocks, see above), fixed by the tracker-based resync; three runs lost to the shared
machine (a remap gap in the test harness — it now remaps against Starhaven's classes —, another job stopping servers by
the launcher's name, the kernel's OOM killer); the harness now seats the pilot at once (a pilot left standing in Earth
orbit during set-up had died). The dev runs `fixed`/`fixed150` above used the first resync version.

**Not tested:** two real people at once (one scripted client); Sodium/Iris with these changes; a world from a real
player. No migration needed or run: no saved data changed meaning (data version 4); Wayfarer records gain the optional
`TransitFrom` key only on new journeys.

## 0.5.1 hotfix: Kestrel cabin (passenger in the wall), 2026-12-02 (this sandbox: 4 cores, load average 18–31, no GPU)
Branch `fix/kestrel-cabin` from `3ec46ac` (0.5.0-stage5). Player report: in a Kestrel "in transit to Earth orbit" the
passenger sat inside the cabin wall; make the Kestrel bigger. Details and trade-offs: DECISIONS 52.

**Root cause.** The Kestrel model had a one-seat cockpit (bulkhead at z −16). `SkylarkEntity.getPassengerAttachmentPoint`
put passenger 1 at `KESTREL_FORWARD − 1.1` blocks, z −8.4 texels: behind the bulkhead, inside the fuselage and the aft
fairing. Re-checked with the new whole-body check against the 0.5.0 geometry: eye 0.00 texels from `cabin_fairing`,
head 5.1 texels into it, torso 6.1 texels into `fuselage`, legs into `belly` and the bulkhead, no view out.

**Generator (`python3 tools/art/generate_ship_textures.py`)** — new `check_occupants` (pilot and every passenger: eye
clearance, head, torso, arms, legs vs every hull and glass box but the occupant's own seat, occupants vs each other,
passenger side views, the Kestrel passenger's view ahead past the pilot). Real output:
- Skylark: pilot body clear (legs touch the side console, within the 0.25-texel tolerance), eye 3.1.
- Kestrel: pilot clear (nearest: right arm 0.3 from the side console), eye 3.1, head top y 37.4 under the roof at 43;
  passenger clear (nearest 0.9 from the cabin step), eye 3.1, head top 40.4; side view 91 % / 91 %, ahead past the
  pilot 100 %. `check_cockpit` (pilot view) still passes: 41 % of the upper sphere visible.
- Condor: pilot and all 5 passengers clear (nearest 1.8 texels from the walls); side views 30–100 %. The 0.5.0 layout
  failed: passengers 3 and 5 had arms 1.25 texels in the cabin walls and the row of three overlapped each other; now
  rows 2 + 2 + 1.
- Planetary vehicles (`generate_vehicle_models.py`, run report-only): the rover, exosuit and submersible drivers graze
  their dash screens/side consoles by 0.3–2.3 texels (the submersible's legs also cross its own seat box). Not changed
  in this hotfix (their models stay byte-identical); recorded as follow-up work.
- Re-running both generators reproduces the committed textures, `ShipGeometry`, `CockpitSeats`, `VehicleGeometry` and
  `VehicleSeats` byte for byte.

**GameTests** — `./gradlew build runGametest`: **98/98 passed** on commit `02f91b4` (the 97 earlier + new
`passengersSitInTheirGeneratedSeats`: boards every seat of a Kestrel and a Condor with mock players and checks each
passenger's riding position equals its generated seat and its body faces the nose; also the Kestrel's 4 × 7 footprint).
The first run that day failed `alienCropsGrowOnTraysAndSoil` (60 random ticks, no growth; passed on the rerun). After the
glass render-type change (client-only, not loaded by the GameTest server) two more runs gave 97/98: both times only
`marsRegionsAndTerrain`'s CPU timing assertion (27.4 and 23.9 ms per chunk against a 15 ms budget, load average 24–31 on
4 cores); this branch changes no Mars or world-generation code.

**Real client (Xvfb, dev client, `-Xmx1400m`, own run dir `build/kestrelshots`, marker `kestrel-shots`, a copy of the
GameTest world)** — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runKestrelShots`: 34 screenshots, saved as
`docs/screenshots/kestrel_cabin/*.jpg`. A Kestrel and a Condor on a flat pad with every seat filled: the camera player in
one seat, client-side stand-in players (suited `RemotePlayer`s, positioned by the real client passenger code) in the
others. The log confirms the stand-ins sit on the generated seats (pilot 0.4625 up / 1.375 forward, passenger 0.65 up /
0.0625 forward; seat surface − 0.6 player attachment).
- Kestrel landed: port, starboard, front quarter, aft quarter, above, head-on; pilot first person (ahead, right,
  looking back), passenger first person (ahead, ahead-right, left, right, down), third person from both seats with the
  head turned. Kestrel in the transit lane (Overworld → Moon): third person back/side/front quarter, passenger first
  and third person. Condor: four exterior views, first person from passengers 1, 3, 4, 5, third person from seat 3.
- Inspected: nobody clips in any of them. Heads stay under the roofs, legs inside the cabins, the pilot's suited
  shoulders show either side of the seat back from the passenger seat, Condor passengers sit one per window.
- **Second bug found by these shots and fixed**: from outside, occupants drawn after the ship were invisible behind the
  glass (`entityTranslucentCull` is flushed with depth writes before the next entity draws; whether a player showed
  depended on entity order). Glass now uses `ShipGlassRenderType` (same state, no depth write); the rover, exosuit and
  submersible glass too. Before the fix the stand-ins were missing from every exterior shot; after it they all show.
- The first run labelled sideways looks mirrored (`look(+80)` turns right); labels fixed and files renamed.

**Not tested here**: production JAR on a dedicated server and a production client (the coordinator's 0.5.1 release
step); Sodium/Iris with the new glass render type; a world from 0.5.0 with a Kestrel parked (seat positions are computed
live and the registry ids, entity size and pad footprint are unchanged, so no migration is needed, but it was not run).
Two real players were not available: the passenger seats were filled with client-side stand-ins.

## Stage 5 addition — everyday-resource ores, 2026-12-01 (this sandbox: 4 cores, no GPU)
21 new ore blocks (ids and veins in `STAGE5_CONTENT.md`). Evidence, kept apart:

**GameTests** — `./gradlew build runGametest` → **97/97 passed** (the 83 earlier + 14 new `OreGameTests`; run twice,
before and after the vein-count change below, 97/97 both times). New tests: `worldOresRegisteredWithVanillaTiers` (all 21 registered as block + item in table order;
DropExperienceBlock with vanilla's XP range read from the block; wooden/stone/iron pickaxe and shovel checked with
`isCorrectToolForDrops`; hardness = host + 1.5; host's sound; block and item tags `c:ores`, `c:ores/<mineral>`,
`minecraft:<mineral>_ores`); `worldOresDropTheirVanillaItems` (each loot table evaluated 40× with a plain pickaxe — right
vanilla item, count in vanilla's range — once with silk touch — the ore block — and 40× with fortune III — more than
without; smelting and blasting the ore block give vanilla's result); `oresGenerate<World>` × 12 (the ore feature is listed
in the underground-ores step of every biome of that world and of no other; it is a `minecraft:ore` feature whose only
target is the host; placed for real in the test level in a 8×7×8 cube of host over a stone floor it replaced host only,
e.g. titan_coal_ore 21 blocks, mars_copper_ore 10, enceladus_emerald_ore 2; its height range overlaps the world's solid
terrain sampled from the real noise settings with seed 987654321 — 2 % solid for the belt, 5 % Aetheris, 48–100 %
elsewhere). The feature-order tests (`marsBiomeFeatureOrder`, `halcyonFeatureOrder`, all Starhaven biomes) still pass.

**Real world generation (dev dedicated server)** — `./gradlew runOreCheck` (new `OreWorldCheck`, fresh world in
`build/orecheck`, port 25641, seed 20261201): every world generated for real in a 9×9-chunk area around the origin,
each ore counted → **58/58 checks passed**, 59.8 s. Blocks per chunk (vanilla overworld for comparison: coal ~130,
iron/copper ~70–80, redstone ~25, gold ~15–20, lapis ~8, diamond ~4, emerald a few in mountains):

| ore | blocks / chunk | chunks with it | y | against host |
|---|---|---|---|---|
| moon_iron_ore / moon_copper_ore | 80.6 / 77.1 | 81 / 81 | −51..64 / −35..70 | 6532/6532, 6238/6242 |
| mars_copper_ore / mars_redstone_ore | 81.3 / 32.9 | 81 / 81 | −35..91 / −62..20 | 6581/6582, 2666/2668 |
| mercury_gold_ore / mercury_iron_ore | 20.3 / 71.1 | 81 / 81 | −62..32 / −43..69 | 1641/1642, 5758/5759 |
| venus_gold_ore / venus_redstone_ore | 20.5 / 27.9 | 81 / 81 | −63..39 / −62..24 | 1657/1660, 2258/2258 |
| asteroid_diamond_ore / asteroid_gold_ore | 0.9 / 0.5 | 18 / 8 | 25..223 / 70..223 | 70/70, 39/39 |
| europa_lapis_ore / europa_copper_ore | 9.3 / 57.9 | 78 / 81 | −62..−10 / −63..−8 | 752/752, 4676/4687 |
| titan_coal_ore | 149.5 | 81 | −43..55 | 11665/12111 |
| enceladus_emerald_ore | 2.1 | 69 | −38..71 | 173/173 |
| viridia_coal_ore / viridia_emerald_ore | 134.0 / 2.0 | 81 / 68 | −23..69 / −18..66 | 10440/10851, 159/159 |
| neridia_lapis_ore / neridia_copper_ore | 13.1 / 80.6 | 79 / 81 | −62..31 / −63..59 | 1062/1062, 6521/6527 |
| aetheris_diamond_ore | 2.3 | 31 | 46..151 | 184/184 |
| vulkar_gold_ore / vulkar_redstone_ore | 20.5 / 27.9 | 81 / 81 | −63..39 / −62..24 | 1657/1660, 2257/2257 |

"Against host" = ore blocks with at least one host-stone neighbour (the rest are enclosed by their own vein; no ore was
found in any other rock). A first run had coal at ~270–300 per chunk, gold ~33, lapis 15–22 and belt gold 0.3: the
counts were lowered (coal 20→10, gold 5–6→3, redstone 7–8→5, lapis 5→3) and belt gold raised (14→30) before the run
above. The belt is mostly empty space, so its ores are found in fewer chunks: by design they are a reward for mining
the asteroids.

**Production dedicated server** — the built JAR + Fabric API in `mods/` (`build/prodserver-ores`, `nogui`, port 25643,
fresh world, seed 424242): started in 6.5 s with no new errors; `/execute in starhaven:<world> run place feature
starhaven:<ore>` at a force-loaded origin placed **18 of 21 features on the first try** and the other three
(`enceladus_emerald_ore`, `viridia_emerald_ore`: size-3 veins, which place nothing on many tries, like vanilla's emerald;
`asteroid_diamond_ore`: the first point was not in asteroid rock) on retries (4/12, 2/8, 3/8 tries placed).

**Other**: `python3 tools/check/check_lang.py` → 0 missing keys. Generators re-run (`generate_ore_data.py`,
`generate_mars_data.py`, `generate_stage4_worlds.py`, `generate_stage5_worlds.py`, `generate_stage5_data.py`,
`tools/art/generate_textures_ores.py`): the only changes to existing files are the new feature ids in the biome lists,
the new tag values, lang keys and the handbook lines.

**Not tested (honestly)**: the self-tests `runSelftest1..7` (not run, by instruction); a real client (the textures were
only reviewed on `docs/art/contact_sheet_ores.png`, never rendered in game); an older world (no saved data changed and
the ores only generate in new chunks, so no migration is needed — but this was not run on a copy of a Stage 4/5 world);
mining by a real player (tool tiers and drops were checked through the loot tables and `isCorrectToolForDrops`).

## Stage 5 (0.5.0-stage5) — The Frontier Update, release testing, 2026-12-01 (this sandbox: 4 cores, no GPU, no sound)
Three kinds of evidence, kept apart: **automated** (GameTests; dev dedicated-server self-tests with a joined fake
player), **real production runs** (the release JAR on a plain Fabric server, production clients), **real-client
screenshots** (Xvfb + Mesa llvmpipe software rendering). Workstream checkpoints (5C, 5D, 5E, audio, shaders) have their
own sections below; this section is the integrated release.

### GameTests — `./gradlew runGametest` → **83/83 passed** (after every workstream was merged)
Stage 5's own (`Stage5GameTests`, 19): vent / geothermal / wind generators need their surroundings; arc furnace on a
battery bank; regolith processor makes O₂; collector and condenser only on their worlds; honest habitat pressure states;
retired beacon salvage; journey times follow the distance model (Saturn 8–12 min); local flight burns fuel and lands;
crews share research; private pads stay private; survey finds nearest sites on the 48-block grid; Venus pressure by
altitude; steering deadzone + gradient; Selkie holds depth / floats up with a dead battery (real entities in water);
Condor seats six; the interstellar rules (20 min, 16 with an Ion Drive, Wayfarer only, the drive cuts fuel so a full
tank covers the round trip); Elevator Pads ride up past a blocked pad; a row of Battery Banks is one grid (and the
Stage 3 power blocks conduct). Plus `HalcyonGameTests` (10), `CreatureGameTests` (6), `HalcyonCreatureGameTests` (8)
and all Stage 1–4 tests. The Mars terrain timing test (`< 15 ms per chunk`) failed in 4 runs taken while 3–5 agents
were building in parallel (load average 8–16 on 4 cores: 18.6–24.9 ms); on a quiet machine it measured 7.9–12.1 ms.

### Survival self-tests on a fresh world (dev dedicated server, `travel.time_percent=20`)
- **Phases 1–6** (`runSelftest1…6`, chained through `build/selftest`): **149/149** — phase 1 41, phase 2 8, phase 3 43,
  phase 4 8, phase 5 44, phase 6 5. The new first-habitat guide hints fire in order (`ls_water`, `ls_power`,
  `ls_generator`, `ls_sealed`, `ls_distributor`, `refill_station`, `ls_reserve`); the retired beacon salvages and
  does not teleport. Two harness problems were found on the way and fixed: the beacon's salvage overflowed the test
  pilot's full inventory in phase 3 (items handed over were silently dropped), and a previous phase's server still
  held the port (the runner now waits for a free port).
- **Phase 7, the grand tour** (`runSelftest7`, fresh world in `build/selftest7`): every Stage 4 destination through
  the transit lane (Europa's wildlife spawns naturally around the sub: 26 Frostglints, 3 Ventshells, 5 Lantern Bells,
  5 Ribbonjaws within 128 blocks in an earlier run), then **the road to Halcyon**.
- **Final round on the release code** (fresh worlds, after every merge and fix): phases 1–6 **149/149** (41, 8, 43, 8,
  44, 5) and the grand tour **105/105** — every solar-system destination, then relay → route → Wayfarer jump Saturn
  orbit → Viridia (1,607 fuel of 9,000, 240 s at 20 %), out on `viridia_highlands`, home to Earth with 5,537 fuel left.
- **Phase 7h, the road to Halcyon alone** (`runSelftest7h`, `capstone.time_percent=5`): **all passed** — the relay
  aligned in 600 ticks on four battery banks (389,800 of 480,000 E left), the array charted the route in 1,199 ticks,
  the pilot learned it in 17 ticks, a Wayfarer with the Interstellar Drive jumped Saturn orbit → Viridia (1,607 fuel of
  9,000, 378,429,218,903,200 km, 240 s at 20 %), the pilot walked out on `viridia_highlands` breathing the planet's own
  air, and the Wayfarer flew home to Earth with 5,537 fuel left. Three real bugs were found by this run and fixed:
  Battery Banks / Fuel Cells / Water Extractors / Atmospheric Processors never conducted (since Stage 3); the array's
  visit check; and the test pilot being reeled away by the spacewalk tether (the shuttle parked on the deck now anchors
  it, as in play).

### Migration (copies only; the original Stage 4 world stays in `build/selftest-prev-0917`)
- The world left by the Stage 4 build's phase 1–6 chain (history `0.4.0-stage4 (data 4)` only) was copied twice.
- **Dev server, `runSelftestMigr`** (phase 6 checks on the copy, opened by the Stage 5 code): **5/5 passed**; **0
  `[migrate]` lines** (by design: no saved meaning changed in Stage 5, data version stays 4); history now
  `0.4.0-stage4 (data 4)`, `0.5.0-stage5 (data 4)`. Phase 2 and phase 4 checks on the same copy fail by design: they
  look for the pilot where phases 1 and 3 left them (Earth, the station), and this world is the end of phase 6 (Mars).
- **Production**: `release/starhaven-0.5.0-stage5.jar` + Fabric API 0.116.18 on a plain Fabric 1.21.1 server
  (`fabric-server-launch`, loader 0.16.14, `nogui`, offline) with the second copy: ready in 2.1 s, no Starhaven error,
  0 `[migrate]` lines; stopped (saved) and started again (2.4 s); a **production client** (`prodClientJoin`, Pilot1)
  loaded all 20 sky profiles and **joined** — `docs/screenshots/stage5/production_client_joined_migrated_world.jpg`;
  disconnect and stop saved (`level.dat` rewritten at shutdown).
- **Bug found by the production client and fixed**: the merged Lantern Slug model's part names were renamed by the
  model generator's de-duplication, so every production client failed to load resources and hung on the loading screen.
  The dev screenshot runs had happened before that merge. Fixed in the generator; the release JAR was rebuilt.

### Real-client screenshots (dev client, Xvfb, software rendering)
- Overworld sky (6): day, sunset with the full Moon rising opposite the Sun, full moon, half moon lit from below after
  sunset, Milky Way, rain — `docs/screenshots/stage5/sky_earth_*`.
- Stage 5 screens at GUI scale 2 and 3 (18): Shipyard modules (scrolls, tooltip), scrolled, build tab with the Condor;
  Docking Port with a ship beside its pad; Navigation solar map (Jupiter hover tooltip, Saturn selected, long problem
  clipped with tooltip); Crew; PDA Manual; the capstone machines and the array's screen — `docs/screenshots/stage5/s5_*`.
  The first round found 6 layout problems (hint under the view button, label past the map edge, route problem over the
  Launch button, PDA Audio button on the Crew button, item-less machines showing a slot and cut-off status, dock button
  over its text); all were fixed and re-shot.
- Halcyon (11): Viridia day/sky/night, Neridia day/dusk, Aetheris islands and the cloud sea below, Vulkar day/night,
  Halcyon orbit with Viridia below — `docs/screenshots/stage5_halcyon/`. Found and fixed: the unlit side of a planet
  showed as a black disc in a daylit sky (renderer: the dark side now fades into the sky by day).
- Shaders: Sodium 0.8.13 + Iris 1.8.14 + `StarhavenShaders-0.5.0-stage5.zip` with the **0.5.0 production JAR**
  (`prodClientShaders`): the pack loads ("Using shaderpack"), the Moon world renders Earth with its night lights and
  the galactic band (`docs/screenshots/stage5/production_iris_sodium_shaders_moon.jpg`). The pack's own tests (17 dimensions, 3 presets, 0 compile errors)
  ran on the 0.4.0 JAR — `docs/SHADERS.md`.

- **Bug reported by the user after release, fixed**: you floated alone during a journey — the ship renderer still
  skipped ships in the transit state (left over from Stage 1's loading-overlay transit). Ships are now drawn while
  crossing the lane (gear up, engines lit, lit by the stars); local flight shows gear up too. Real-client screenshots of
  a Skylark en route to the Moon: `docs/screenshots/stage5/s5_transit_first_person.jpg`, `s5_transit_third_person.jpg`.

- **Bug reported by the user, fixed**: landing on a dock in local flight lagged and shook the camera until a relog.
  Cause: control of the ship passes between the pilot's client (flying) and the server (everything else), and at the
  hand-over the two copies were never re-synced — at take-off the client discarded the server's lifted position, so
  the server kept a stale copy, then flew that copy onto the pad while the client was pulled back and forth. Now the
  server sends its exact position at every hand-over and the client takes the server's last position before steering.
  Real-client check (`dock-landing` plan, client vs server logged every tick): take-off, hover, assisted landing onto
  the pad — client and server identical once landed (5000.5, 68.0, 4997.5, yaw 90), camera steady.

### Not tested (honestly)
- Nothing was **heard**: the sandbox has no sound device.
- Shaders on macOS, Windows or a real GPU; the Overworld sky and the Halcyon worlds **with** the shader pack (the
  keyboard-driven teleport in the production client did not reach the window).
- Several real people together (crews, Condor passengers, pad access) — only fake/mock players.
- GUI scale 1 and 4 screenshots; Halcyon wildlife in a real client (Python renders of the models only).
- Performance with many players across 19 dimensions: only single-player/fake-player measurements (server tick
  3.2–3.8 ms with Halcyon wildlife loaded in the creature check).

## Stage 5E (checkpoint, not a release) — Halcyon wildlife, 2026-12-01
- `./gradlew build runGametest` → **82/82 GameTests passed in five consecutive final runs** (the 74 earlier ones and 8
  new `HalcyonCreatureGameTests`; details in `docs/CREATURES.md`, "Halcyon GameTests"). Logged numbers: 57 sound
  slots wired to the creature kit across 17 species; Spore Crawler curled at tick 21–45 and Ash Delver buried at tick
  22 with a survival player 4 blocks away (the delver first ran — fixed: a burrower on its own ground digs in instead
  of fleeing); a Cinder Skink dropped into lava stood on basalt again after 23–71 ticks; a Seep Crab pushed 24.5
  blocks out walked back into its band in 182–216 ticks; a Shardwing blown 25
  blocks out over empty air was flagged lost after 11 ticks, never sank below the island top + 1 and was back over its
  island at tick 240–250. Before the final runs the new AI tests were flaky (about one run in three): the GameTest
  server only entity-ticks the chunks its plots force (another test's cleanup can clear a forced flag) and vanilla
  despawns wildlife far from the nearest player, which is often another test's mock player — the tests now use their
  own chunk tickets and persistent animals. One of the intermediate runs also failed the pre-existing
  `alienCropsGrowOnTraysAndSoil` (random ticks, "the sunpod grew on the tray: age 0"), unrelated to wildlife. The Europa tests still pass (Frostglint fled 2.7 → 8.1 blocks; Ribbonjaw warned at tick 2, bit
  at tick 92, 20 → 18 health).
- Real natural spawning on a dev dedicated server, `./gradlew runCreatureCheck` (new; fresh world in
  `build/creaturecheck`, port 25633, report `creature-report.txt`): a creative test player waits 60 s at each world's
  origin (Viridia by day and by night); **nothing is spawned by the harness**. Counts within 128 blocks:

  | Run | Viridia day | Viridia night | Neridia | Aetheris | Vulkar | Result |
  |---|---|---|---|---|---|---|
  | 1 | Mossback 4, Spore Crawler 5, Glider 15, Glowmoth 0 | 7 / 6 / 15 / **0** | Reefdart 24, Slug 5, Deepwing 1 (y 33), Crab 16 | Cloudbell 9 (y 52..120), Shardwing 18 (y 56..118) | Skink 17 (y 54..59), Delver 5 | 1 check failed (see below) |
  | 2 | 4 / 5 / 6 / 0 | 4 / 7 / 6 / **0** | 20 / 5 / 1 (y 32) / 15 | 11 / 15 | 15 / 5 | passed, moths missing |
  | 3 | 6 / 6 / 6 / 0 | 12 / 5 / 7 / **15** | 22 / 5 / 0 / 17 | 11 / 17 | 10 / 6 | 1 check failed (stone patch) |
  | 4 | 4 / 5 / 5 / 0 | **0** / 5 / 7 / 16 | 26 / 5 / 0 / 15 | 11 / 16 | 13 / 5 (16/18 on own ground: 2 skinks on ember moss) | passed; Mossbacks despawned at night |
  | 5 | 9 / 7 / 5 / 0 | 9 / 5 / 5 / 18 | 20 / 5 / 1 (y 30) / 15 | 10 (y 50..115) / 17 (y 59..87) | 13 (y 53..55) / 5 | 1 skink **in lava** |
  | 6 (final code) | 10 / 7 / 6 / 0 | 11 / 6 / 6 / 15 (y 71..77) | 24 / 6 / 0 / 17 | 10 (y 66..110) / 17 (y 65..103) | 15 (y 54) / 6 | **ALL PASSED** (214 checks) |
  Run 1 found two real problems: **no Glowmoth at night** — the Parasol Gliders (15) had filled the shared ambient cap;
  the gliders moved to their own cap of 5 (the night count was still 0 in run 2 because the harness set the clock on
  the Viridia level, whose own day-time setter does nothing; run 3 sets the shared overworld clock) — and a check that
  read the block under a skink's centre (lava) while its hitbox stood on the basalt edge (the check now reads the
  supporting block; no animal was ever inside lava). Run 3 found a Spore Crawler on a patch of Viridia stone: walkers
  spawn and choose destinations on their own ground, but a path may cross other rock; the check now asks for ≥ 80 %
  on their own ground and lists the rest. Run 4 showed a herd of Mossbacks gone within a minute — vanilla's random
  despawn beyond 32 blocks, while their category only refills every 20 s; creature-category species now keep to
  vanilla animals' rule (no random despawn while loaded; never saved all the same). Run 5 found a Cinder Skink standing
  in lava at the lava's edge (spawning and paths never put it there; most likely shouldered off the edge by its group):
  walkers now scramble out of lava (and water, unless amphibious) at once — the new `skinkClimbsStraightOutOfLava` test.
  Run 6 is the final code. Every run is a fresh world. Server tick 2.1–5.0 ms with
  14–47 animals loaded around the player; every Aetheris flier was in its island band (never lost, all above y 48),
  no Vulkar animal in lava, every walker on its own ground in the final run.
- Not tested: a real client (no in-game screenshots of the Halcyon animals; the contact sheet and preview sheets are
  the Python render of the same geometry and textures), the production JAR on a separate Fabric server (no Fabric
  server launcher in this sandbox), selftests 1–7 (left to the lead as instructed), long-term population behaviour
  (each world was watched for 60 s, once per run).

## Stage 5D (checkpoint, not a release) — the Halcyon system, 2026-12-01
- `./gradlew build runGametest` → **68/68 GameTests passed** (all older tests and the 10 new `HalcyonGameTests`):
  the five dimensions decode against the live registries (own dimension types, noise generators, own biomes; Vulkar
  ultrawarm); environments (Viridia breathable 0.9 g; Neridia 1.1 g; Aetheris 0.3 g cold; Vulkar hot); terrain sampled
  with a seed — Viridia 59..77 with 14/144 columns under its rivers and seas, Neridia 26..70 with 99/144 under the sea
  and 31/1600 trench columns below y 0, Vulkar 50..81 with 18/144 under lava, origins dry; Aetheris islands over 89/256
  columns, nothing below y 8, an island within 64 blocks of 30/30 random landing points (Neridia: land within 64 for
  30/30); density cost 0.06–0.48 ms per sampled chunk (Mars in the same run: 7.93 ms); one global feature order over
  all Starhaven biomes; every Halcyon resource used by a Fabricator blueprint or a crafting/smelting recipe; a Methane
  Harvester beside two methane seeps fills a Fuel Canister from battery power (real block entities, 240 ticks); the
  Tidal Generator refuses dry land and makes power in a glass basin of water on Earth (≤ a third of Neridia's);
  sunpods and spirecane grow on Hydroponic Trays; a Vulkar probe wreck built in the test level has a barrel whose
  loot unpacks with the survey log and ≥ 3 stacks. One earlier run failed only `marsRegionsAndTerrain` (24.9 ms per
  chunk against a 15 ms limit) while the machine's load average was 12–15 from other builds; the reruns gave 12.1 and
  7.9 ms and passed.
- Real dedicated server (dev run, `./gradlew runHalcyonCheck`, fresh world, seed 20261201): all five dimensions load
  and generate 81 chunks each around the origin in 26 s; report `build/halcyoncheck/halcyon-report.txt` — Viridia's
  surface 63 % teal soil, 28 % parasol canopy, glowfronds, sporebells and wild crops; Neridia 60 % sea with 201
  methane seeps within 6 chunks of the origin, abyssal nodules, reefs and a trench vent; Aetheris 53 % empty columns
  between islands and nothing below y 0; Vulkar basalt with 7 % lava surface, obsidian shores and rhenium ore; the
  probe wreck nearest the origin found with its loot table in every dimension. This run found that the origin cell's
  wreck was never generated when it lay at negative x/z (fixed; Stage 4's `DestinationSites` has the same pattern).
- Not tested: the production JAR on a separate Fabric server, a real client (no screenshots of the new skies or
  blocks yet — the sky contact sheet uses the Python mock of the renderer), travel to Halcyon (the interstellar route
  is the lead's work), music (each biome borrows an existing Starhaven track).

## Stage 5 audio (folded-in Stage 4.5) — 2026-12-01, this sandbox
- **Assets** (`python3 tools/audio/generate_audio_stage5.py --verify`): every one of the 157 effect files and 31
  tracks decodes as Vorbis, effects are mono, no peak above −1 dBFS, no effect starts later than 50 ms, every track is
  150–240 s, all 16 Stage 5 loops pass the seam check (`submarine_water` first failed on spectral distance 1.62 —
  an encoder artefact on an empty top octave — and passes at 0.96 with a faint hull hiss), `sounds.json` references
  only existing files and every file is referenced, every Stage 5 event is registered in `ModSounds` and every
  subtitle is in the lang file. Music: 31 tracks, 5,270 s (87.8 min); sounds folder 47 MB. → STAGE 5 VERIFY OK.
- **Build and GameTests**: `./gradlew build` OK; `./gradlew runGametest` → All 39 required tests passed.
- **Real client walk** (`xvfb-run … runClientshots` with an `audio-walk` marker in `build/clientrun`, a copy of the
  stage 4 shots world; `[audio]` log lines). OpenAL could not open a device ("Failed to open OpenAL device"), so the
  sound engine never loaded: the log shows the managers' decisions (what they start, release and switch), **not
  playback**. Nothing was listened to; the OpenAL EFX low-pass path never ran (it falls back to volume-only muffling
  if EFX is missing at run time). Harness shortcuts (in the log): the copied world had no habitat, so the walk built a
  Room with `HabitatBuilder.buildFree` and added 2,000 O₂; it spawned a Skylark on Earth for the seat test. Final run
  (5th), in order, all as intended:
  | Step | Logged result |
  |---|---|
  | kit on Earth | level change → Earth: world sounds stopped; music crossfade (5 s) to an Earth track; `ambient.earth` bed |
  | out on the Moon | level change; music context → Moon (Earthrise fits both, so it kept playing); once the server reports vacuum: vacuum filter rises, breathing starts, `oxygen.suit_pressurise`, bed `ambient.suit` |
  | into the habitat | breathing stops; filter switches from "everything" to "outside only" (0.79/0.06 → 0.00/0.85); bed crossfade suit → `ambient.habitat`; music context → habitat after the 8 s hold (the playing track fits, so no cut) |
  | back out | breathing starts, pressurise cue, filter back to "everything" (0.85), bed → suit; music context back after 8 s; track ended at 136 s, 9 s silence |
  | PDA → Audio | screenshots `a5_pda_audio_button`, `a5_audio_settings`; settings saved on close |
  | Earth, Skylark seat | `ship.engine_start`, idle loop, `ship.fuel_warning` (empty tank), hover/thrust while the spawned shuttle settled; climbing out: `ship.shutdown`, loops released 1–3 s later (no restarts) |
  | to Mars | level change: world sounds stopped; music crossfade to Rust and Stars; `ambient.mars_wind` + suit bed, breathing |
  | death | "death: world sounds stopped"; respawn on Earth: level change, music crossfade, Earth bed |
  | leaving | "left the world: all Starhaven sounds stopped", music stopped |
- Bugs found by the walk and fixed: (1) the debug log read `getVolume()` of a sound the engine had not resolved (no
  device) → client crash with `-Dstarhaven.audiolog=true`; it now logs the event id only. (2) A place's playlist accepted
  the Earth "coming home" track, so Earth music kept playing on the Moon. (3) A ship's thrust loop flapped (released and
  restarted every few ticks) while its speed hovered at the threshold → speed smoothed, engines need a pilot, loops are
  released only after 3 s of silence. (4) Right after a world change the old world's air state was used for up to a
  second (breathing started on Earth) → breathing, oxygen cues, ambience and music wait 1.5 s after a world change.
  (5) Habitat machinery details were placed outside the walls (and muffled) → now heard inside.
- Not tested: audible playback, mixing balance and loudness by ear, OpenAL EFX on real drivers, Sodium/Iris and the
  production client/dedicated-server runs with this branch (the GameTest server ran the common code), rover, exosuit
  and submersible loops in a live session (code paths only compiled), multiplayer.

## Stage 5C — Europa wildlife (details: `docs/CREATURES.md`)
Real runs on 2026-12-01, same sandbox (shared with other agents: load average 8–11).
- **GameTests:** 6 new in `CreatureGameTests` (registration and biome spawners, habitat spawn rules incl. no spawns
  under open sky or in air, density caps and the giant's rarity, scanning an animal, Ribbonjaw warns ≥ 3 s before one
  nip of 2 HP, Frostglint flees). Final run **45/45 passed**. The pre-existing wall-clock `marsRegionsAndTerrain`
  check failed in 2 of 7 runs under load (22.8 / 33.7 ms per chunk vs < 15; 10.2 ms in the final run).
- **`runSelftest7`** (fresh world, dev dedicated server, real joined player): new step waits 30 s in the Selkie under
  Europa's ice with natural spawning only — run 3: 26 Frostglints, 3 Ventshells, 5 Lantern Bells, 5 Ribbonjaws,
  0 Veilwhales (1 in each of the two earlier runs), 39 loaded in all, every one under the ice; 10.9 ms/tick. Phase 7
  passed in full (3 runs).
- **Production dedicated server:** this branch's JAR + Fabric API, `nogui`: starts, all five species summoned in
  Europa's ocean tick for 10 s, clean stop.
- **Real client** (`runClientshots` with a `creature-shots` marker, Xvfb, software GL): 14 screenshots in
  `docs/screenshots/stage5_creatures/` (animals placed by the harness for close-ups, a live-AI scene, glow-only view,
  school under the ice, PDA). Not tested: a person playing among natural spawns; sound (vanilla placeholders).

## Stage 4 (0.4.0-stage4) — finite oxygen and the solar system
All results below are real runs on 2026-12-01 in this sandbox (4 cores, 15 GB RAM, no GPU: clients use software
OpenGL under Xvfb). "Harness" lines in the reports are shortcuts the test takes (moving the pilot, handing over vanilla
materials), each written into the report; everything else is the mod's own code running on a server.

### GameTests — 39/39 passed (`./gradlew runGametest`)
9 Stage 1 + 9 Stage 2 + 7 Stage 3 + 3 habitat looks + **6 Stage 4** (`Stage4GameTests`: suit tiers match the balance
targets, the generator stops for each reason (no water / no power / full / switched off), the distributor fills a
room and respects breaches, the refill station conserves oxygen exactly, a ship's reservoir is finite, legacy data
migrates once and only once) + **5 Stage 4 worlds** (`Stage4WorldGameTests`: surfaces have sane, varied heights,
Europa has an ocean under the ice, the belt has rocks and a home asteroid, every destination has a site near the
origin, routes need the right upgrades).

### Grand tour on a fresh world — `runSelftest7` → 80/80 passed (dedicated server, dev environment)
One pilot, a Kestrel and research, flown Earth → Mercury → Venus → asteroid belt → Jupiter orbit (new station) →
Europa → Saturn orbit (new station) → Titan → Enceladus, landing, checking ground and biome, the hazard of each place
and recovering every abandoned site's research sample. Real numbers from the report:
| Leg | Fuel (of tank) | Transit | Check at the destination |
|---|---|---|---|
| Earth → Mercury | 1,866 of 3,600 | 23 s | sunlight ×4.5; oxygen use doubled without Thermal Lining (10 O₂ in 5 s); Helios bunker 16 blocks from the landing |
| Mercury → Venus | 1,876 of 2,400 | 20 s | pressure hurts without the Pressure Layer, holds with it; crashed lander 192 blocks away |
| Venus → belt | 2,319 of 3,600 | 26 s | gravity 0.003; Asteroid Drill output in 399 ticks; prospector camp |
| belt → Jupiter orbit | 1,179 of 3,600 | 20 s | new station; radiation +10 in 5 s of spacewalk (twice other orbits); derelict station |
| Jupiter orbit → Europa | 200 | 8 s | 1,137 water and 388 sea-floor blocks under the landing; flooded lab at y −13 next to vents; Selkie Submersible: cabin air 1 O₂/s keeps the pilot breathing under water |
| Europa → Saturn orbit | 939 | 20 s | second new station; survey buoy |
| Saturn orbit → Titan | 148 | 8 s | methane lake; Methane Harvester fills a Fuel Canister in 239 ticks; methane rig |
| Titan → Enceladus | 288 | 8 s | plume observatory with a geyser vent beside it |
Upgrades were fitted by the harness per leg (Thermal Shielding, Deep-Space Drive, Pressure Hull, Heat Shield,
Radiation Shielding, Fuel Pod) — the route checks themselves are the real navigation code.

Bugs found by this tour and fixed: orbit dimensions skipped features (sites never generated) → orbits now use a
void noise generator; the Europa site was built on the ice instead of the sea floor; belt camps without an asteroid
under them; Titan lakes too rare; the sub's pilot could drown (air supply now kept full in any sealed craft); the
harness's own chunk waits (async tickets, `getChunkNow`), which had made the server watchdog fire.

### Stage 1–3 loops under finite oxygen — fresh world, in order
| Phase | Result | Time |
|---|---|---|
| `runSelftest1` Stage 1 loop (Earth → Moon, habitat, finite oxygen) | **41/41** | 260 s |
| `runSelftest2` after a restart | **8/8** | 17 s |
| `runSelftest3` Stage 2 loop (station, docks, Kestrel, Wayfarer) | **43/43** | 430 s |
| `runSelftest4` after a restart | **8/8** | 16 s |
| `runSelftest5` Stage 3 loop (Mars, base, rover, exosuit, storm, home) | **44/44** | 503 s |
| `runSelftest6` after a restart | **5/5** | see below |
Phase 1–2 ran on a fresh world; phases 3 and 5 needed harness changes for finite oxygen and were rerun from saved
copies of the world left by the previous phase (`after2`, `after4`), so the chain is one unbroken world lineage.
What the loops now do, as a player would:
- **Phase 1:** an Earth generator fills the first tank from the air; the tank is poured into the Skylark; on the Moon
  the generator splits ice water and the distributor lets the air in; a refill station check confirms that exactly
  what reaches the suit leaves the network.
- **Phase 3:** the orbital station gets three generators (fed with vanilla blue ice by the harness), a distributor
  and a refill station. Measured: the docked Skylark's 3,600 O₂ cabin fills first (one generator alone needed
  ~6,000 ticks before any air was left for suits). The dock then fills the new Wayfarer.
- **Phase 5:** the Mars habitat needs a distributor and water. A tank is poured into the rover and one into the
  exosuit before boarding (new vehicles start with empty cabs). Measured: one battery (30,000 E) ran out at 1,761 of
  2,000 O₂ in the room; the generator then showed "No power!" — the harness now adds two roof solar panels.

Bugs found by these loops:
- **Habitat status:** a habitat counts as pressurised with 1 O₂ of 2,000. Kept: the HUD shows the percentage and the
  distributor explains it, but the word is generous.
- **Dock order:** docks fill craft before suits can draw. Documented in the Creative test guide; a station that
  fills ships needs more than one generator.

### Migration of older worlds (production JAR on a production Fabric dedicated server)
A copy of the finished **Stage 3.5 regression world** (never the only copy; the original stays in the test archive)
was opened by `release/starhaven-0.4.0-stage4.jar` + Fabric API 0.116.18 on a plain Fabric 1.21.1 dedicated server
(`nogui`, offline mode). Ready in 3.2 s. The log:
```
[data] world now records Starhaven 0.4.0-stage4 (data version 4); any older Starhaven data upgrades once as it loads
[migrate] vessel Nautilus v0 -> v4: air reservoir initialised to 5400 O2
[migrate] habitats v0 -> v4: 1 modules, 2000 O2 of air kept; from now on air only comes through Oxygen Distributors
[migrate] habitats v0 -> v4: 1 modules, 0 O2 of air kept; ...      (one line per dimension with habitats)
[migrate] habitats v0 -> v4: 2 modules, 2400 O2 of air kept; ...
[migrate] habitats v0 -> v4: 4 modules, 2400 O2 of air kept; ...
[migrate] vehicle 412b1eb5-… v0 -> v4: cab reservoir initialised to 600 O2      (exosuit: half of 20 min)
[migrate] vehicle 6ebd8b47-… v0 -> v4: cab reservoir initialised to 900 O2      (rover: half of 30 min)
[migrate] player Pilot1 v0 -> v4: suit 880 ticks -> 293 O2, 2 tank(s) converted
```
- A **real production client** (Minecraft 1.21.1 + the same JAR + Fabric API, launched by Loom's production runner,
  `./gradlew prodClientJoin`) joined as `Pilot1`, carrying a copy of the self-test pilot's Stage 3.5 player data. It
  spawned in the Mars habitat with the HUD reading "Habitat: air · 93 %" and "O₂ 24:53" (suit 293 + two converted
  High-Capacity tanks) — `docs/screenshots/stage4/migration_pilot1_mars_habitat.jpg`.
- **Final JAR, repeated** (sha256 `3e79455219c48191…`), on a fresh copy of the same world:
  - first start converts everything once (8 `[migrate]` lines), a real client joins as Pilot1 and the server stops
    cleanly;
  - second start: **0 `[migrate]` lines**, 0 errors, the client rejoins with the same air (O₂ 24:53, habitat 94 %).
- Saved data afterwards (read with nbtlib): the joined player has `data_version 4` and 293 O₂; the original pilot
  file that never joined still holds the old `880` ticks without a version — it converts on its next load, as
  designed; `starhaven_world.dat` lists `0.4.0-stage4 (data 4)`. Nothing converted twice (no second `[migrate]`
  line after the restart of the chain below).
- **Phase 6 checks on a migrated Stage 3 world** (`./gradlew runSelftestMigr`: a copy of the Stage 3 release
  world and its expectation files in `build/selftest-migr`, opened by the 0.4.0 code): **5/5 passed** — the Mars
  station, the rover on its deck with battery and cargo, the habitat, beacon, exosuit and storms all survived the
  upgrade. The log shows each store converting once (player, 4 habitat stores, vessel *Nautilus*, two ships, rover,
  exosuit). Run again on the same world: **0 `[migrate]` lines**.
- **Bug found and fixed:** the vessel *Nautilus* converted again on every start, because the space data was never
  marked as changed after its records converted (it was only saved when something else changed). `SpaceData.load`
  now marks itself dirty when any record had an older version.
- **Open — shutdown hang in the dev self-test after phase 6.** Intermittently (8 of about 30 phase-6 runs today), the
  development server never finishes "Saving worlds" after phase 6: the server thread spins in vanilla's
  `ChunkMap.processUnloads`, rescheduling chunk unloads, and the harness's 120 s watchdog then kills it, so that run
  saves nothing. A first run on a migrated copy then converts again on the next start, which is correct because
  nothing was saved.
  - Not seen on the production server: every `stop` there saved, 8 of 8 (counts in the performance and production
    sections).
  - Not seen after phases 1–5 or 7.
  - Cause not found. Thread dumps show no Starhaven frame. Releasing all forced chunks before the stop did not stop
    it. Recorded in `NEXT_STEPS.md`.

### Multiplayer
On the migrated world above, **two real production clients at the same time** (`Pilot1`, `Pilot2`, separate Xvfb
displays, offline mode) on the production dedicated server. `list` → "2 of a max of 20 players online". Pilot2, a new
player, was moved into Pilot1's Mars habitat; both breathed the same habitat's air (the HUD's habitat percentage fell
from 85 % to 83 % while both were inside) — `docs/screenshots/stage4/multiplayer_pilot2_mars_habitat.jpg`. No errors
on either side; the server stopped cleanly and saved.
- My own console teleport put Pilot1 inside a wall ("Pilot1 suffocated in a wall"); that is an operator mistake, not
  a mod issue, and the death screen could not be clicked away (no input tool on the test display).
- Not tested with real people: latency between distant machines, two players in one vehicle, shared building on a
  station. Multiplayer here means two real clients on one machine.

### Performance (production dedicated server)
Production JAR + Fabric API on a plain Fabric dedicated server (`-Xmx10G`, G1, 4 cores). Each dimension: a 22×22
chunk area (484 chunks) around its origin generated with `/forceload`, which generates synchronously, like a
pregenerator. Watchdog off for the measurement (`max-tick-time=-1`, as for any pregeneration). Times are wall clock.
| World | First build of Stage 4 | After the terrain fix |
|---|---|---|
| Overworld (vanilla baseline, far from spawn) | 48 ms/chunk | 49–51 ms/chunk |
| Mercury | 492 ms/chunk | **13 ms/chunk** |
| Venus | 328 | **30** |
| Enceladus | 115 | **11** |
| Europa | — | **30** |
| Titan | — | **10** |
| Asteroid belt | 54 | **57** |
| Jupiter / Saturn orbit | 3 | 3 |
| **Mars (Stage 3 terrain)** | **823** | **40** |

**Bug found and fixed:** terrain is sampled block by block, and vanilla's `cache_2d` keeps only the last column.
Starhaven's height functions were therefore recomputed for almost every block. In addition, each crater/volcano
cell evaluated a seeded noise just to salt its layout. Fixes:
- a per-thread cache of 1,024 recent columns (the height is a pure function of x and z, so the terrain is
  unchanged — existing Mars worlds get no seams);
- one world salt per density function;
- a cheap distance rejection before crater maths.

Mars terrain on the Stage 1–3 path was 16× slower than vanilla before this fix. That was the cause of the
"30–50 s stall on arrival" noted in Stage 3.5. In the grand tour, the worst arrival lag spike fell from 25 s to
5.6 s, and the whole tour from about 10 to 6 minutes.
- **Memory:**
  - Heap used during generation stayed between 0.6 and 1.8 GB, with every dimension above loaded in turn
    (G1 grew the heap to 2.0 GB of the 10 GB allowed).
  - After a full tour and a `save-all`, 0.75–1.0 GB.
  - A world with every destination's origin area generated is 108 MB on disk.
  - The 10 GB guidance in `SERVER_GUIDE.md` is generous: 4 GB covers a small group. It is not measured with many
    players.
- **Startup:** 2.3–3.2 s to "Done" with 45 mods.
- **Stop:** every production `stop` saved all dimensions.
- **Not measured:** several players in different dimensions at once for a long session (two clients on one
  machine only).

### Real client — screenshots of every destination
`runClientshots` with the `stage4-shots` marker, on a copy of the grand-tour world: 22 views in 162 s, spectator,
GUI hidden. Saved as `docs/screenshots/stage4/s4_*.jpg`:
- Mercury: day, the huge Sun, the Helios bunker, night.
- Venus: day, dusk, night, the crashed lander.
- The belt: the rock field, the prospector camp.
- Jupiter orbit: looking down, at the horizon.
- Europa: Jupiter overhead, the ice plains, the flooded lab on the sea floor with its vents, the open ocean under
  the ice.
- Saturn orbit: the rings, the survey buoy.
- Titan: dunes, the methane rig on the lake shore.
- Enceladus: Saturn overhead, the plume observatory.

Found and fixed in the script: the belt has no ground column (the camera fell to the world bottom), and Europa's
ocean-floor heightmap stops at the top of the ice. The camera now finds the camp's terminal, or scans down through
ice and water.
- The client uses software OpenGL under Xvfb. Colours and layout are right; frame rate means nothing here.
- Not photographed: the Selkie Submersible in the water (its model is in `docs/art/vehicle_preview_submarine.png`
  and it is exercised in the grand tour), the Stage 4 screens, and the HUD's supply line (seen in the migration
  screenshot).

### Compatibility
- **Production client with Iris 1.8.14 + Sodium 0.8.13** (`./gradlew prodClientCompat`, 60 mods, the built JAR):
  the player on Venus renders the amber sky profile, the haze from `FogRendererMixin`, a shield volcano and sulfur
  — `docs/screenshots/stage4/compat_iris_sodium_production_venus.jpg`. No error apart from the sandbox having no
  audio device. Not tested with an Iris shader pack (Stage 4.6).
- **Dedicated server:** common code contains no client class (`net.minecraft.client` / `com.starhaven.client`).
  Every server above ran the production JAR without client code. The geyser particles reach the client through a
  hook set by the client entrypoint.

### Not tested
- Multiplayer with real people on separate machines (latency, shared vehicles, shared station building).
- A long survival playthrough by a person. Balance (generator rate, suit tiers, fuel per leg) is checked by numbers
  and loops, not by play.
- Iris with a shader pack; every GUI scale on the new screens.
- 4G (Uranus, Neptune, Triton, Pluto): not built.

## Stage 3.5 — skies, terrain, HUD, vehicles, compatibility

### Real client — skies (`runClientshots` with `build/clientrun/sky-shots`; `docs/screenshots/stage3_5/`)
Taken on the finished Stage 3 world, in spectator at fixed times and directions:
- **Moon:**
  - daylight with Earth;
  - the horizon by day;
  - night: a full Earth with city lights and the galactic band;
  - a **solar eclipse**: day 4, 09:30, with the Earth back-lit by a red ring and the Sun at its edge.
- **Mars:**
  - sunrise (blue glow), midday (cirrus), sunset;
  - night: stars, galaxy, Phobos;
  - a meteor-shower night (the fifth day);
  - an aurora night (the day picked with the renderer's own draw).
- **Orbits:**
  - Earth orbit: the Earth beside and below the deck, by day and at night;
  - lunar orbit: the Moon below, the Earth above;
  - Mars orbit: Mars below with its dusty limb, Phobos, and the ringed giant.
- **Observation domes:** views out of a dome built in Earth orbit, on the Moon and on Mars.
- **HUD:** in a rover on Mars at night during a storm warning, at GUI scales 1–4. At 720 px height, vanilla caps
  the scale at 3, so 3 and 4 are identical.

Found and fixed during these runs:
- planets "below" a station that left the camera inside their atmosphere shell (flat sheets across the view);
- bodies anchored to the turning sky that drifted out of the planned views;
- a screenshot taken before a dimension change finished;
- a magenta missing texture until the cirrus layer existed;
- planet maps too coarse when filling half the screen (now 2048×1024);
- the hint card under advancement toasts;
- the storm warning in chat covering the vehicle panel at large GUI scales.

### Final screenshot runs on the Stage 3.5 regression world (`docs/screenshots/stage3_5/*.jpg`, 54 images)
- **Skies:** Moon by day, at the horizon, at night and in eclipse. Mars at sunrise, midday, sunset and night, on a
  meteor-shower night and an aurora night. Earth orbit by day, at the horizon and at night. Lunar orbit (Earth above,
  Moon below). Mars orbit (Mars below, ringed giant).
- **Observation domes**, built with the Habitat Builder's own code, seen from inside: in Earth orbit, on the Moon
  (day and night, Earth through the glass) and on Mars at sunset.
- **Mars regions:**
  - The fresh terrain far from the base was still generating when it was photographed. The test client uses software
    OpenGL, which starves the integrated server, so the six region views stopped at the 75 s limit and show the
    near ground with the sky.
  - The terrain shapes are verified by the GameTest region sampling and by the dedicated-server phase-5 loop instead.
- **Stage 3 plan with the new looks:**
  - the dust storm with its HUD; the new habitat interior; machines; the rover and exosuit from outside, in first
    person and in third person; the Mars-orbit station; navigation.
  - Some base-relative camera spots now fall inside the new canyon walls (a script limitation).
- **Cockpits:** Skylark and Kestrel in every direction and through a full flight, with Earth through the windows.
- **Compatibility:** `compat_iris_sodium_production_moon.jpg` shows the Moon sky rendered by Starhaven in a
  production client with **Iris 1.8.14 + Sodium 0.8.13**. The world opened straight in (no experimental-settings
  screen).
- **Before and after:** `compare_before_after.jpg` puts the Stage 3 and Stage 3.5 views side by side.

### Final regression (Stage 3.5 code)
- GameTests **28/28**.
- `runSelftest1` **37/37**, `runSelftest2` **8/8**, `runSelftest3` **41/41** and `runSelftest4` **8/8**, on a fresh
  world.
- `runSelftest5` **43/43** and `runSelftest6` **5/5**, on the Stage 3 post-phase-4 world (an old-style Earth
  habitat, new Mars terrain generated during the run).

Harness fixes needed by the new terrain:
- the terminal search only reads fully loaded chunks (a synchronous load tripped the watchdog);
- ice is chosen away from the habitat (the harness had dug its shaft through the room, and the game correctly
  reported a breach);
- the processor's column is cleared for open sky;
- phase 6 waits for entities after their chunks.

### Performance
- Mars column heights with all new layers (craters, giant basins, mesas, spires, shield volcanoes): **6.62 ms per
  chunk** (GameTest `marsRegionsAndTerrain`, guarded at < 15 ms).
- The sky draws its starfield from a GPU buffer and reuses all scratch objects.
- Measured caveat: in the test client (software OpenGL, 4 cores shared), far teleports into ungenerated Mars stall the
  integrated server for 30–50 s. A dedicated server shows no stall, and normal travel generates a few chunks at a
  time.

### Compatibility
- **Sodium 0.8.13** (dev client): the full sky screenshot plan runs, and the skies render identically.
- **Iris 1.8.14** cannot run in the development environment (its mixin refmap fails there, as for any mod in dev). In a
  **production client** (`./gradlew prodClientCompat`: the remapped Starhaven JAR, Fabric API 0.116.18, Sodium 0.8.13,
  Iris 1.8.14), all 60 mods load and the world renders with Starhaven's Moon sky (screenshot of the X display). Not
  tested with an Iris shader pack.
- Vanilla's "Worlds using Experimental Settings" screen used to appear every time a Starhaven world was opened (its
  dimensions are datapack worldgen). A client mixin now skips it when the only experimental content is Starhaven's.

## Stage 3.5 — habitat looks

### GameTests — 28 tests (25 earlier + 3 `HabitatLookGameTests`), all passed (`./gradlew runGametest`)
- `everyModuleUsesMatchingHullVariants` — builds every module type (rotations 0–3) and checks every position: hull
  cells hold an opaque hull variant, glass cells a glass variant, lights shine at 15, ports hold the 3×3 hatch (part
  0–8, columns in order), floors are floor or floor trim; rounded edges, panels, ribs, collars, hazard frames, base
  plates and ports face out of the module; floor trims face the wall; every collar piece sits on the ring with the
  opening on the right side (corners only diagonally); window axes cross their wall. Dumps the modules for the preview.
- `stageOneHullStillWorks` — rebuilds a room out of the Stage 1 blocks (plain hull/glass/light/port/floor): it is
  sealed, an old port cap reads as the single-block hatch, destroying an old block is a breach, repair restyles the
  room with the variants, destroying a rounded corner is a breach too, and a mixed old/new room deconstructs completely
  with the unchanged refund (10 panels, 4 glass) and no drops.
- `demoBaseForThePreview` — room + airlock + corridor + observation dome + glass corridor + greenhouse + corridor +
  large room snapped together with the real planner: all connected, connected ports open, collars meet face to face at
  a joint, struts appear over a dip in the ground. Dumps the base for `tools/art/render_habitat_preview.py`.
- The earlier habitat tests (`habitatBuildsConnectsAndBreathes`, `newModulesSnapTogether`) pass unchanged except that
  "hull corner placed" now accepts any habitat part (the corner is a base plate now); the self-test's two "hull"
  checks were changed the same way (self-tests not re-run for this change).

### Graphical (offline)
`docs/art/habitat_preview.png` renders the dumped modules through the real blockstate/model JSON and textures (day,
night with a block-light flood fill, interior cut-away, ceiling, close-ups, every module type). Reviewed by eye;
not a substitute for in-game screenshots, which are still to be taken.

## Stage 3 (0.3.0-stage3) — Mars, planetary vehicles, exploration

Three kinds of evidence, kept apart: **automated** (GameTests and the dedicated-server survival loop, which drive the
real game code with a scripted player), **graphical** (a real client under Xvfb taking screenshots) and **static**
(generators that refuse bad geometry or data, and code review). Nothing below was played by a person.

### GameTests — 25 tests (9 Stage 1 + 9 Stage 2 + 7 Stage 3), all passed
`Stage3GameTests`:
- `marsRegionsAndTerrain` — samples the Mars climate noise on a grid: all six regions occur, none rarer than 1 % or
  above 60 %, the height varies by 40+ blocks (canyons, basins, mountains), and a ridge value of zero cuts a canyon.
- `marsBiomeFeatureOrder` — every Mars biome lists its features in one global order (see the crash below).
- `marsSitesAlwaysNearby` — in every 2×2 block of 256-block cells there is a survey station, a mining rig, a cargo
  lander and a shelter or lab; deterministic from the seed.
- `marsTravelRequirements` — Mars needs Deep-Space Navigation, enough tank capacity and (surface only) a Heat Shield;
  the reason is explained.
- `roverChargingPackingPersistence` — a charging pad draws from a battery (no free energy); save/load keeps battery,
  cargo and upgrades; a packed crate carries the whole vehicle and the entity is gone.
- `waterFuelCellProcessor` — the extractor melts nearby ice on power; a fuel cell turns one canister into 6,000 E; the
  atmospheric processor refuses away from Mars and says why.
- `shelterAndTrayWatering` — the shelter inflates only where it fits and gives shelter air; water canisters water
  hydroponic trays.

### Stage 3 survival loop on the Stage 2 world — `runSelftest5` → 43/43 passed
The world left by `runSelftest3/4` (Stage 2 loop) opened with the Stage 3 build. A survival player with no client did,
in order (`report-phase5.txt`):
1. Stage 2 state loads (Deep-Space Navigation known, the Kestrel at dock 2). At the Earth base Fabricator: Heat
   Shield, Orbital Station Kit, Pathfinder Rover Kit, Charging Pad, Garage Console, Resource Detector, Sample
   Canisters, Survey Beacons, Research Station, solar panels, batteries, Oxygen Generator, panels, a fuel tank.
2. Heat Shield fitted at the shipyard (third slot); refuelled at the depot (3,584 / 3,600).
3. Navigation lists Mars, reachable, with a note about the way home; Earth orbit → Mars costs **1,920** (Kestrel,
   Efficient Engine), 20 s; launch burns exactly that.
4. Lands on Mars (1,255 ticks of real flight) on Martian dust in the canyons. Gravity 0.0304 (0.38 g), safe fall
   distance > 7.5, outside air unbreathable, nights cold (region-aware), radiation builds within 17 ticks.
   Regions within ~600 blocks of this landing: plains, highlands, canyons, dust basin.
5. Atmospheric Sample collected outdoors; hematite found with `Detector.find` and mined until two concretions dropped
   (4 ores in the final run, 12 in an earlier one: the drop is 25 %); ice mined for Ice Crystals.
6. Survey station (196 blocks away), mining rig (196) and cargo lander (125) found from the seed; each terminal
   gives its data (Survey Records, Exosuit Actuator Data, Vehicle Bay Schematics).
7. A base: Fabricator, six solar panels, a battery, a Research Station; all five Mars research topics complete
   (199 ticks each).
8. A habitat room built with the Habitat Builder pressurises; inside, habitat air.
9. Water Extractor over subsurface ice + Atmospheric Processor beside it: water flows and the processor makes a fuel
   canister in 318 ticks ("Making fuel (6 water)").
10. Rover: assembled from the kit (half charged), boarded (cab air), driven 60 blocks → **123 E** used. Charging pad
    on a battery grid: in 100 ticks the rover gained 6,119 E and the grid battery lost 6,120 E (13,880 of 20,000 left).
    The Garage Console opens the rover in garage mode; Cargo Rack (27 slots) and Torque Motors installed by clicking
    the slots.
11. Exosuit: assembled, piloted (sealed pod), block break speed 25.0 and reach 7.5 while seated; a hematite block
    mined from the seat: drill power 25 E and the ore lands in the exosuit's storage.
12. Dust storm: warning → storm at full strength (628 ticks): solar ×0.2; inside the habitat you breathe normally;
    storm counted when it clears.
13. Survey Beacon named "Ice field" shows on the waypoint list with the habitat; an Emergency Shelter Pack inflates
    (shelter air) and packs up again.
14. Rover packed at the garage (24,000 E, 9 hematite in slot 20) — the entity is gone; the crate goes into the
    Kestrel's hold through the cockpit screen. Launch to found a station in Mars orbit (station kit in the hold).
15. Docked at the new Mars-orbit station; the crate unpacks on its deck: same cargo, both upgrades, same battery.
16. Mars-made fuel poured into the Kestrel; Mars orbit → Earth orbit dock 2 (659 ticks), docked; the pilot never died.

Harness shortcuts (logged as `harness:` lines): the main inventory is emptied at the start except two oxygen tanks;
Stage 1 items handed over (second Fabricator, Habitat Builder, pickaxe, glass, copper); vanilla/Stage 1 parts for
blueprints handed over; a 13×13 base patch and a 9×9 garage spot levelled; batteries placed pre-charged; the rover is
moved along the ground because the scripted driver has no client; the Drill Arm put straight into the exosuit's slot;
storm phases advanced directly; missing fuel canisters handed over for the trip home (the processor makes one per
10 s, the test does not wait for all of them).

### After a restart — `runSelftest6` → 5/5 passed
All five Mars research topics kept; the Mars-orbit station kept and **exactly one** rover on its deck with the same
UUID, battery (24,000 E), cargo and Cargo Rack; the Mars habitat still pressurised; the exosuit once, with its storage
and Drill Arm; the "Ice field" beacon listed; the water extractor; the weather state (storm count) kept.

### Real client — `runClientshots` on the world left by phase 6 (`docs/screenshots/stage3/m_*.jpg`)
Under Xvfb at 1280×720, GUI scale 2, the camera player (flying, invulnerable) visited: the Mars base morning and from
above; the sky at noon, at sunset and at night; the base at night with its lights; the middle of each of the six
regions (found from the biome source, all six within ~1,900 blocks of the base); a storm warning with HUD, the storm
itself and its HUD; a cargo lander and a survey station; the habitat interior; the Water Extractor and Atmospheric
Processor screens and both machines outside; the PDA Map tab; the Resource Detector readout with the compass and a
beacon; a rover and the exosuit from outside; **first person from both vehicle seats** forward (with and without
HUD), left, right, down at the dashboard, up and behind, plus third person back and front; the rover screen; the
Mars-orbit station with the rover on its deck and Mars below; the navigation screen listing Mars and Mars orbit.

Four runs in all; the published set is from the last run on the fresh-world regression save, except the plains view,
which comes from the run before on the same seed (the last run skipped it while the far chunks were still generating;
polar and volcanic were captured). Polar ground was 1,000+ blocks from the base in this world.

Seen and fixed after the first two runs (graphical review):
- **Stars never rendered — on the Moon and in orbit since Stage 1, and on Mars**: the shared star quad was wound away
  from the camera and back-face culled (the Stage 1 Moon screenshots show no stars either). Winding reversed.
- Atmospheric Processor screen: the water line ran into the input and output labels (and the output said
  "Crystal"); the water line moved under the slots, the output reads "Fuel".
- Vehicle screen: "Upgrades (at a garage)" ran into the upgrade slots — shortened and clipped to fit.
- Vehicle HUD: the controls line ran into the hotbar at GUI scale 2 — moved above the battery panel, wrapped.
- Storm dust particles were oversized and read as confetti — now many small motes.
- PDA map: everything near the base was one dot at a fixed ±256 m scale — the scale now fits the farthest known
  place (±32 m to ±1,024 m) and is printed under the chart.
- Martian sunset: the blue glow was added as light and washed out to white — now blended as colour.
- Script issues (not game bugs): camera spots inside canyon walls, region views shot before the client had the
  chunks, the Kestrel searched for before its chunk loaded.

### The released JAR on a production server
`release/starhaven-0.3.0-stage3.jar` + Fabric API 0.116.18 on a plain Fabric 1.21.1 dedicated server (no dev
environment): 43 mods load, the server is ready in 8 s, Mars chunks generate when force-loaded (no feature-order
error), `/locate biome starhaven:mars_polar` answers (1,790 blocks for seed 42). The only ERROR lines are vanilla's
"No data fixer registered" for modded entity types (harmless, also in Stages 1–2).

### Final regression on the finished Stage 3 code (fresh world, one run, in order)
GameTests **25/25** · `runSelftest1` **37/37** · `runSelftest2` **8/8** · `runSelftest3` **41/41** ·
`runSelftest4` **8/8** · `runSelftest5` **43/43** · `runSelftest6` **5/5**. Stage 1 and Stage 2 behaviour is unchanged
by Stage 3 (phases 1–4 are the Stage 1/2 loops).

### Bugs found and fixed by the Stage 3 tests
- **Mars crashed on its first chunk** ("Feature order cycle"): the canyon biome listed hematite before rich ice, the
  polar biome the other way round. Fixed with one global ore order in `generate_mars_data.py`; the GameTest
  `marsBiomeFeatureOrder` reproduces the crash on the old data and passes on the new.
- **Drill Arm drops never reached the exosuit's storage**: Fabric's break event fires before vanilla spawns drops and
  `server.execute` runs at once on the server thread. Drops are now collected on the exosuit's next tick.
- **Storm counter** counted once per player on Mars (and not at all with nobody there); now once per storm.
- **Cold check** used the cached day/night flag, which lags a tick behind time changes; it now reads the clock.
- Test-harness bugs fixed on the way (not game bugs): `setDayTime` on Mars is a no-op (Mars shares the Overworld
  clock); a synchronous load of three far sites tripped the 60 s watchdog (now async tickets); the scripted pilot
  died of vacuum once its tanks were cleared (correct game behaviour); `takeAll` rebuilt stacks without components.

## Stage 3A — spacecraft cockpit view (and Moon falls)

### The defect, measured before the fix (real client, `runClientshots` with `build/clientrun/cockpit-shots`)
Seated in the Skylark the pilot's eye was at 22.7 texels above the pad and 23 forward — **inside the solid `nose_1`
box** (y 12–29, z −24…−16); the Kestrel's eye was inside its `nose_1` too. The hull renders without back-face culling,
so the inside of that box (0.05 blocks in front of the eye) filled the screen; the "canopy" was an opaque painted slab
8 texels above eye level. Third person put the camera inside the hull; the exit spot collided with the docking port
(`clear=false`). Screenshots: `docs/screenshots/stage3/before_*.jpg`.

### The fix
- A real cockpit for every crewed vehicle (`build_cockpit` in `tools/art/generate_ship_textures.py`): hollow cabin
  (floor, walls to the sill, bulkhead, roof), seat with backrest and headrest, a dashboard with three lit displays
  (navigation map, attitude, fuel/oxygen/hull bars) and keys, a side console, frame posts, and **translucent glass**
  (windshield + side windows) drawn in a new `glass` render pass (`entityTranslucentCull`).
- The seat comes from the same geometry (`CockpitSeats.java`, generated); the eye sits 3.1 texels from the nearest
  surface and 8–10 texels above the dashboard.
- **Guard for future vehicles**: `check_cockpit` ray-casts from the seated eye and refuses to generate a vehicle whose
  eye is within 2.5 texels of an opaque box, whose head pokes through the roof, or whose forward cone (±24° yaw,
  −10°…+20° pitch) or side cones (55°–100°) hit anything but glass. Skylark: 35 % of the upper sphere visible, Kestrel
  41 %. The rover and exosuit use the same check.
- The seat follows the climb-out pitch; the client now interpolates the server-driven flight the way vanilla boats do
  (the old snap made the pilot trail a tick behind the hull, so at lift-off the view sank into the dashboard).
- Third person: seated in a `CockpitVehicle` the camera backs off to 7.5 (Skylark) / 9 (Kestrel) blocks.
- Exit: the dismount spot is searched (both sides, behind, in front; floor and collision checked, not inside the hull).

### Verified in the real client after the fix (`docs/screenshots/stage3/cp_*.jpg`)
First person forward / left / right / down at the dashboard / up / behind for the Skylark and the Kestrel; third
person back and front; lift-off, climb, transit sequence, descent, landed on Earth, docking approach, docked at the
station; exit (`dismounted … clear=true`). The transit sequence is still the full-screen star overlay (a presentation
screen, by design).

### Moon fall damage (user report: "fall damage every time you jump on the Moon")
Cause: a jump peaks at ~6.7 blocks in Moon gravity; damage was `ceil((fall − 3) × 0.165)` and the ceil turned every
landing into half a heart. Fix: the safe fall distance scales with gravity (3 / g: 18.2 blocks on the Moon, 7.9 on
Mars). `runSelftest1` now checks on the real Moon: a jump-apex fall (+1 block) costs nothing, a 30-block fall still
hurts (2.0 health). Regression after both fixes: GameTests 18/18, `runSelftest1` 37/37, `runSelftest2` 8/8,
`runSelftest3` 41/41, `runSelftest4` 8/8.


## Stage 2 (0.2.0-stage2)

### GameTests — 18 tests (9 Stage 1 + 9 Stage 2)
Stage 2 tests (`Stage2GameTests`): ship stats and upgrades (class costs, fuel pod, efficient engine, cargo pod, heat
shield, battery pack only on vessels, a fuel pod cannot be removed while the tanks hold more than the smaller capacity);
refinery fills a touching fuel tank and a docking port sees/drains it; Research Station analyses a Probe Data Core and
unlocks Orbital Construction; Orbital Crystallizer refuses outside orbit and explains why; hydroponic tray accepts
crops and grows them; suit module adds 60 s of oxygen and the suit holds 3 modules; a Four-way junction + Vertical
Connector snap together with the upper port 5 blocks higher, ladders inside, and dismantling refunds the ladders once
(no duplicates); anorthosite drops with a pickaxe; lunar sites are deterministic from the seed and destinations
round-trip (Stage 1 saved destinations still decode).

### Stage 2 survival loop on a real Stage 1 world — `runSelftest3` → 41/41 passed
The world was produced by the **Stage 1 build** (git worktree at `ba3573e`, its own `runSelftest1`, which passed again)
and then opened with the Stage 2 build. A survival player with no client did, in order (`report-phase3.txt`):
1. Stage 1 world loads: discoveries, suit, the Stage 1 Skylark (Stage 1 save format: cargo kept, hull defaults to
   100 %, stats unchanged) and the Moon habitat.
2. Lunar sites: a crashed probe, an abandoned rover and a research outpost are found from the seed; each terminal is
   used with a right-click and gives its data item; the outpost barrel has loot. 10+ anorthosite mined at an outcrop
   and scanned.
3. Research Station on the Stage 1 solar row: Orbital Construction, Rover Systems, Life Support, Lunar Geology
   (≈200 ticks each, samples consumed).
4. Every Stage 2 blueprint needed is fabricated at the Stage 1 Fabricator (parts handed over per blueprint).
5. Skylark: 6 canisters, station kit in the hold, Navigation → "New station in Earth orbit": 400 fuel burned, kit
   taken; it unfolds into a locked foundation deck with a docking port and the Skylark docks on it.
6. Spacewalk: vacuum, suit thrusters (flight, slow), zero gravity, radiation builds up.
7. A room built on the deck and an airlock snapped on (floating in orbit); 8 solar panels on the deck give exactly
   112 E/t (14 each: orbit ×1.4, always lit); the room pressurises; inside: gravity plating, habitat air, no thrusters.
8. Research station + Orbital Crystallizer + telescope on the station: Earth observed (unlocks radiation shielding);
   6 photonic crystals grown; 2 analysed → Deep-Space Navigation.
9. Fuel depot: a tank filled with canisters (stack by stack); the dock refuels the Skylark from it.
10. A second deck with two docking ports (facing registered), two shipyard consoles and two tanks; both pads clear.
11. Shipyard builds a Kestrel named "Osprey" (16 titanium used), fits a Fuel Pod and an Efficient Engine
    (3,600 capacity) and the dock fills it from the depot.
12. Shipyard builds a Wayfarer "Nautilus" in orbit: one vessel record, one shell, full battery; refuelled.
13. Boarding the Wayfarer: helm, engineering, hatch and bridge windows present, vessel air; a locker is filled and a
    flower pot placed. Life support draws power while aboard; the dock charges it.
14. Helm navigation lists 5 destinations; launch to the Moon from inside (Earth orbit → Moon = 560 fuel): during the
    transit the crew walks around, the hatch refuses to open and the shell is gone from the station; arrival on the
    Moon, step out beside the vessel, the shell stands there; board again, fly back to dock 3 and dock.
15. Kestrel: Earth orbit → Moon costs 224 (efficient engine), lands; launch back to dock 2 and docks.
16. Farming: a tray inside the station grows wheat to age 7; a tray outside in vacuum stays at 0.
17. Suit tether: a spacewalker 280 blocks away is pulled back to the station's dock.
18. Radiation fades inside.

### After a restart — `runSelftest4` → 6/6 passed (8/8 with the two checks added later)
Pilot back on the station with research kept; exactly one station, three docks, one vessel (docked at dock 3, fuel
kept); the room still pressurised, wheat and depot fuel kept; the Kestrel at dock 2 with both upgrades and its fuel;
exactly one Wayfarer shell; aboard, the locker still holds 7 diamonds and the flower pot is still there.

### Final regression run on the finished Stage 2 code
| Run | World | Result |
|---|---|---|
| `runGametest` | GameTest structures | 18/18 passed |
| `runSelftest1` | fresh world (Stage 1 loop, Stage 2 code) | 36/36 passed |
| `runSelftest2` | same, after restart | 8/8 passed |
| `runSelftest3` | that fresh world (Stage 2 loop) | 41/41 passed |
| `runSelftest4` | same, after restart | 6/6 passed |
| `runSelftest3` | world made by the **Stage 1 build** (ba3573e) | 41/41 passed |
| `runSelftest4` | same, after restart | 6/6 passed |
| `runSelftest4` (extended) | same world, after the screenshot fixes | 8/8 passed |

Phase 4 was then extended with two checks found through the client screenshots: Navigation opened from the cockpit
leaves no cockpit menu open on the server, and every station panel (three docking ports, two shipyard consoles)
builds its data.

The Stage 1 loop on a fresh world found one regression: the Moon flight sometimes timed out because the shuttle was
added to a freshly generated Moon chunk that nothing held loaded yet; if that chunk unloaded before the pilot's own
chunk tracking caught up with the dimension change, the shuttle was saved to disk and the pilot fell off it. Fixed:
the arrival area is generated and held entity-ticking by a 30 s ticket (`Travel.holdArrival`).

### Real client — `runClientshots` on the Stage 2 world
The client (software OpenGL under Xvfb, 1280×720, GUI scale 2, no sound device) loads a copy of the world left by
`runSelftest3/4` and captures the Stage 2 views: the station from three sides with Earth below, the Wayfarer and
Kestrel docked, a room on the station (wheat in a hydroponic tray), the Skylark cockpit, Navigation, a Docking Port,
the Shipyard Console (both tabs), the Research Station, the Wayfarer's bridge and aft cabin, the Engineering Console,
helm navigation, a spacewalk with the builder, the module picker, a crashed probe and an abandoned outpost on the Moon.
A selection is in `docs/screenshots/stage2/`.

Problems the screenshots found, all fixed and re-shot:
- Navigation: "You are at …" and the ship line were drawn on top of each other; the "Lunar Orbit" label ran off the
  map; the destination kind line ran past its panel.
- Shipyard "Docked ship" tab: the fuel line overlapped "Upgrade slots"; upgrade names ran into their "×N" counts (the
  count is now on the item icon); the overhaul cost row was cut to "…" and hung below its panel.
- Engineering Console: the "Upgrades are fitted at a Shipyard Console" line was hidden behind the buttons.
- Docking Port: with a ship docked, "Pad fits" showed ✖ for every class (the docked ship itself blocks the pad) → it
  now says the pad is in use by the docked ship.
- Shipyard Console never opened in the screenshot run → a real bug: opening Navigation from the cockpit swapped the
  screen but left the cockpit menu open on the server; when the server later closed that stale menu (e.g. on leaving
  the seat) it closed whatever screen was open, and until then inventory clicks were checked against the wrong menu.
  Panels now close any open menu on the server when they open (self-test check added).
- (Harness only) the camera stood inside the Habitat Builder's red "blocked" preview on the Moon, tinting the view.

### Bugs found and fixed by the Stage 2 tests
- Docking pads that share an edge were counted as overlapping (entity collision inflates boxes) → pad footprints are
  inset 0.05 and other ships are checked without extra margin.
- The probe site's terminal floated one block above its impact crater (stale heightmap during world generation) →
  site pieces are placed on the real surface.
- Gravity plating took up to a second to apply when stepping inside → applied the moment spacewalk mode switches.
- Spacewalk tether and radiation timing used the player's own tick counter → server ticks.
- Floating-point rounding made a 384-fuel journey cost 385.
- Dismantling a Vertical Connector could have dropped its ladders *and* refunded them → module ladders are removed
  without drops (GameTest).


## Stage 1 (0.1.0-stage1) — results recorded at the Stage 1 release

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
