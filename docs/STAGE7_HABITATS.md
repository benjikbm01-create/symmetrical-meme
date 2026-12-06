# Stage 7H — habitats and orbital stations

Workstream **7H** (Stage 7 §68–73, §75). ✅ = implemented and tested, 🛠 = planned / not done. Ids are a contract
(never renamed). Code: `com.starhaven.construction` (blocks, rooms' purposes, station services, the room screen's
server side), `com.starhaven.environment` (solar flares, meteor showers), `com.starhaven.habitat` (hand-built rooms:
`RoomScan`, `RoomShape`, `Rooms`, `ModuleType.SEALED_ROOM`), `com.starhaven.odyssey.OdysseyLook` (§75),
`com.starhaven.client.habitat` (screen, HUD banner, render layers, the Display Case renderer, the Odyssey tint).
Generators: `tools/data/generate_stage7_habitat_data.py` (every text, loot, tags, three advancements, four handbook
chapters, hints), `tools/art/generate_stage7_habitats.py` (textures, models, `HabitatShapeData.java`,
`docs/art/contact_sheet_habitats.png`). Tests: `HabitatGameTests` (7), `runHabitatCheck` (dedicated server),
`runHabitatShots` (real client: screenshots in `docs/screenshots/stage7_habitats/` and the text check), and the two
room screens in `GuiShots`. Results: `docs/TESTING.md`, "Stage 7H".

## The idea
The Habitat Builder's prefab modules stay as they are (quick, reliable, a fixed look). 7H adds the other way to build
a home: **any room you build from blocks holds air** once an Atmosphere Controller in its wall has checked that it is
closed. Rooms get a **purpose** from what is in them, and purposes give small, visible advantages that a ship never
gets (§73). A few **environmental events** — each announced well before it arrives — make preparation (lining,
batteries, an oxygen reserve, a roof) worth something, without ever damaging a base.

## Construction components (§68) ✅
All in the Fabricator's Habitat category, no research needed (iron, glass, structural panels and a circuit board —
early-game materials, so a first base can be hand-built).

| id | what it is | recipe (makes) |
|---|---|---|
| `hull_panel` | airtight white wall panel; carries power and oxygen | 1 panel, 2 iron (8) |
| `floor_panel` | airtight grey deck plating; carries power and oxygen | 1 panel, 2 iron, 1 grey dye (8) |
| `ceiling_panel` | airtight ceiling light, switched by hand (light 15) | 1 panel, 2 glowstone, 1 iron (4) |
| `structural_frame` | airtight beam/pillar (any axis) for corners, supports, roof edges | 1 panel, 3 iron (4) |
| `pressure_window` | airtight framed glass; neighbours in the same plane join into one pane with the frame round the outside | 4 glass, 2 iron (4) |
| `airlock_hatch` | two-block pressure door, airtight while closed | 2 panels, 4 iron, 1 redstone (1) |
| `atmosphere_controller` | turns a closed room into a habitat, finds leaks, shows the room screen | 2 panels, 1 circuit, 1 glass pane, 2 copper (1) |

Any full block also seals (stone, glass, other mods' blocks); `starhaven:airtight` adds the shaped ones,
`starhaven:airtight_when_closed` the hatch, iron door and iron trapdoor, `starhaven:not_airtight` removes leaves.

### Hand-built rooms ✅
- The controller sits **in the wall**, its screen side facing into the room. Every 2 s (and at once when a block next
  to the room changes) it flood-fills the air in front of it: a room holds 2 to 2,048 blocks of air, at most 40
  across, 10 O₂ per block (the same as prefab modules).
- **Closed** → a `SEALED_ROOM` habitat module with the room's exact air (`RoomShape`), saved with the habitat store.
  It is then a habitat like any other: an Oxygen Distributor on an oxygen network fills it (oxygen is only moved);
  plating (Radiation, Pressure, Insulation) is fitted to it by using the plating on a wall; it joins prefab modules
  whose open ports touch its air; people breathe inside.
- **Open** (a gap, an open hatch, a broken wall): the room is kept but unsealed — status "not sealed", it vents like a
  breach, distributors close their valves, the chat says where the gap is, the controller's screen offers **Show
  leak** (a trail of dust motes from the controller out through the gap and a puff at the gap).
- **Airlocks** need no special block: two hatches with a small chamber between them; opening the outer one empties
  only the chamber.
- Rooms aboard a vessel need no controller (the interior has its own air) and say so.
- Venus/Europa: a room "crushes" (cannot hold air) until Pressure Plating is fitted — nothing to repair afterwards.

## Furniture (§69) ✅
A modest set beside the existing bunk, chair, table, locker, equipment rack, lab bench, telescope, wall lamp, status
display and the Odyssey decor (unchanged):

| id | what it does |
|---|---|
| `storage_cabinet` | 18 slots with a steel worktop; counts as storage for quarters and workshops |
| `science_desk` | console desk: opens the room screen for the room it stands in; makes a laboratory with a Research Station |
| `display_case` | lit glass case showing one item, turning slowly (use with an item / empty-handed) |

## Modular stations (§70) ✅
Stations are built from the same pieces: prefab modules from the Habitat Builder (unchanged), hand-built rooms, or
both joined through ports. In orbit rooms need no ground. A station is whatever a player builds near a Docking Port;
the room screen names the station when it stands near one (`SpaceData` stations).

## Room purposes and station services (§71, §73) ✅
A sealed room (hand-built or prefab) gets purposes from what is in it (`starhaven:room/*` block tags, so other mods'
beds, chests and crops count). The controller's and the desk's screen list each purpose with what is there, what is
missing and what it gives. Purposes are surveyed at most every 10 s per room. **Aboard a vessel no purpose applies** —
bases and stations have the advantage (§73).

| purpose | needs | gives |
|---|---|---|
| Living quarters | a bunk or bed, a seat, a cabinet or locker | resting on the bunk heals fully + 10 s Regeneration |
| Laboratory | a Research Station + a Science Desk, Lab Bench or Telescope | research 1.5× as fast; 2× in orbit |
| Workshop | a Fabricator or Auto-Fabricator + storage | Auto-Fabricator runs 6 s instead of 8; **repair bay** within 12 blocks of a Docking Port |
| Greenhouse | 4 Hydroponic Trays or farmland | one more growth chance per random tick on trays |
| Observation deck | windows in ≥ ¼ of the walls (≥ 12), or a prefab Observation module | a Telescope inside observes through the windows even under a roof |

- **Repair bay**: the Docking Port mends the hull of the Skylark/Kestrel/vessel docked there, 1 % every 5 s for
  2,500 E from the port's grid. It only restores flight wear; nothing ever wears out because of it, and a Shipyard
  overhaul still works. Odyssey hangar bays keep their own service.
- **Refuelling and docking** are the existing Docking Port and fuel tanks (6I/Stage 3); the screen lists ports within
  40 blocks with the fuel in their tanks.
- Considered and dropped: a "storeroom" purpose (it gave nothing real — functional first).

## Environmental events (§72) ✅
`com.starhaven.environment.EnvironmentEvents`, state per world in `starhaven_environment` (versioned).

| event | where | warning | lasts | what it does | protection |
|---|---|---|---|---|---|
| Solar flare | Moon, Mercury, asteroid belt, Earth/lunar/Mars orbit, Mars | 60 s | 90 s | radiation 4/s outdoors (1/s with Radiation Shielding or in an unlined habitat); solar panels make nothing | 3 solid blocks overhead, a habitat with Radiation Lining, a vessel, vehicle or shelter |
| Meteor shower | the same without Mars (its air burns them up) | 90 s | 60 s | small strikes 2–14 blocks from anyone under the open sky, 1 in 3 seconds; 5 damage within 2.5 blocks; 30 % leave 1–3 iron nuggets | any roof |
| Mars dust storm | Mars (Stage 3, unchanged) | its own banner | — | solar output drops, suits use more oxygen | habitat, vehicle, shelter, batteries |

- **Warnings first, always**: a HUD banner (amber countdown, then red while it lasts), a chat line, a warning sound
  and a one-time hint (PDA) at the start of the warning; a reminder every 15 s to anyone exposed to a flare.
- **Never routine damage to bases**: meteors never break or place a block and never land within 4 blocks of a
  habitat module; flares harm only people outside shelter. No repair chores.
- **Only where a player is**: a world's event clock advances one second per second only while someone is in that
  world (`step(level, present)`); unloaded worlds have no events and nothing catches up. The first event comes after
  30–75 min of presence, the next 45–90 min after the last.
- **Server-authoritative**, and a game rule turns them off: `/gamerule starhavenEnvironmentalEvents false` stops
  flares, meteor showers, new Mars dust storms and new Jovian radiation storms (a running event finishes).
- The room screen's **Protection** section lists, for where it stands: the event now or how far off the next one is,
  flare shelter (lining), meteor roof, Mars storms, crushing pressure, radiation belts, backup power (≥ 10,000 E
  stored on the grid) and the oxygen reserve (≥ half the habitat's air on the network).
- Advancements: "Behind the Shield" (a flare), "Shooting Stars" (a meteor shower), plus "Four Walls and Air" (the
  first hand-built room sealed).

## Bases vs spacecraft (§73) ✅
Rooms aboard vessels give no purposes (no faster research, no workshop, no repair bay, no quarters rest); orbit
doubles laboratories. Ships keep their own strengths (mobility, their own life support).

## Odyssey customisation (§75) ✅
The owner or captain chooses the colour of the Odyssey's lights for three zones — decks and bridge, hangar and bays,
crew quarters — from six themes (white as built, warm, cool blue, amber, green, violet): Roles page, "Ship lighting".
Saved as `VesselRecord.look` ("Look", absent = as built), synced with the vessel status; the client tints the ceiling
lights and light strips of the player's own Odyssey (block colour provider) and redraws when the look changes.

## Saved data and compatibility ✅
No saved meaning changed, so `StarhavenDataVersion` stays 4 (decision 84): a `SEALED_ROOM` module carries its shape
under "Room"; an open room writes "Open"; the controller block entity saves its room id; `starhaven_environment` is
a new store written with the data version; an Odyssey's "Look" is written only when not the built look. A store from
before 7H loads with exactly its old meaning (`HabitatGameTests.habitatDataFromBefore7HLoadsUnchanged`); a room module
without its shape (hand-edited data) is dropped and its controller measures the room again. Registry ids are new
only. Common code never touches client classes.

## Not done / limits 🛠
- Room ↔ prefab port joining is covered by code review only: neither an automated test nor a play session ran it.
- Repair-bay mending is tested as the lookup (which port has a bay) and by its constants; a docked craft actually
  being mended was not run in a test.
- The Odyssey lighting was not screenshotted (it needs a built Odyssey in the shot world).
- The observation deck's telescope rule was not run for real in orbit (GameTests have no orbit dimension).
