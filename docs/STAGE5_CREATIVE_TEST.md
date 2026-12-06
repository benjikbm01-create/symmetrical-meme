# Stage 5 — Creative-mode test guide

A route through everything Stage 5 (The Frontier Update) adds, for a tester in a **Creative** world. Creative skips
item costs and switches off oxygen, cold, heat, pressure and radiation; parts marked **(Survival)** need Survival to
feel them. Research is still needed for blueprints, routes and capstones; samples are in the Starhaven creative tab.

Vanilla commands used only to save time: `/gamemode`, `/time`, `/weather`, optionally `/give`. None is needed in play.

## A. Setup
1. Install Minecraft 1.21.1, Fabric Loader, Fabric API 0.116.x and `release/starhaven-0.5.0-stage5.jar`. Optional:
   Iris + the **Starhaven Shaders** ZIP (see `release/` and `docs/SHADERS.md`).
2. Open an existing Stage 4 world (make a copy first) **and** a new one. In the old world nothing should be lost:
   Recovery Beacons are still in your inventory (now a salvage item), ships, docks and habitats are where you left them.

## B. Onboarding and honest habitat air (Survival)
1. New world, Survival. Build your first room with the Habitat Builder. The hint cards walk you through the life-support
   chain one step at a time (sealed → power → water → generator → storage → distributor → refill → reserve); each step
   is also an advancement.
2. Watch the HUD's **Habitat:** line. A freshly sealed room says *No oxygen*, then *Pressurising 12 %…* while the
   distributor fills it. It is only breathable from **30 %** (config `oxygen.habitat.breathable_percent`); below that it
   says *Thin air*. Open the airlock's outer door: *Airlock open*; break a wall: *Breach*.
3. Use a Recovery Beacon: it no longer teleports. It breaks down into 4 iron, 2 redstone and an ender pearl.

## C. Planetary power and industry
| Where | Build | Expect |
|---|---|---|
| Europa sea floor | Hydrothermal Vent Generator in water within 3 blocks of a vent | +35 E/t per vent (max 2) |
| Venus / lava | Geothermal Generator 1–4 blocks above lava | +25 E/t per lava block (max 3), ×1.4 on hot worlds |
| Mars, Titan, Earth | Wind Turbine with open sky, high up | output follows the air, height and storms |
| Enceladus | Geyser Tap on/beside a geyser vent | bursts buffered into a steady ~30 E/t |
| anywhere | Arc Furnace (160 E/t) | iridium ingot → 3 Conductive Alloy; 2 impact glass → Photovoltaic Wafer |
| Moon | Regolith Processor | regolith → 60 O₂ into the oxygen network |
| Venus / Titan | Atmospheric Collector, open sky | Advanced Polymer (+ sulfur on Venus) |
| Europa, Titan, Enceladus | Cryo Condenser | 2 alloy → Superconductor, twice as fast near a geyser |
Each machine's screen and right-click status line says what it needs when it is not working.

## D. Journeys, ground maneuvering, passengers
1. Board a Skylark on Earth, open Navigation, go to Earth orbit: the ship climbs, then crosses a **transit lane**
   (HUD transit panel with progress and ETA: 20 s to orbit, 1 min to the Moon, about 3 min to Mars, 8–12 min to Saturn,
   20 min to Halcyon). The journey pauses while nobody aboard is online.
2. Landed: press **G** to ground maneuver (Stage 7K; manual local flight is retired): a low hover, W/S move, A/D
   turn, Sprint + A/D slide, within 24 blocks of the landing spot, a little fuel. **G** again sets it down (onto a pad
   within 2 blocks). Further on the same world: Navigation's **Surface** tab (pad trips to pads you established,
   orbital repositioning by region). Every launch counts down from 5 (G aborts it, fuel back).
3. Build a **Condor** (Shipyard Console, needs Vehicle Logistics research). Five friends can take seats; only the pilot
   plots journeys. A Kestrel takes one passenger.
4. Fit an **Ion Drive** (Shipyard, after Cryogenics): journeys take 45 % less time.

## E. Landing pads, crews, surveys
1. Place a Docking Port: you own it. Its screen's **Pad:** button cycles Public / Crew / Private. Private pads do not
   appear in other players' Navigation lists.
2. Land a ship *beside* a pad: the port says so and offers **Bring it onto the pad** (5 fuel; the ship hops on).
3. PDA → **Crew…**: found a crew, invite an online friend (they accept in their PDA). Research one of you finishes is
   shared with the other; so are survey finds and crew pads.
4. Build an **Orbital Survey Scanner** in Mars orbit (or lunar, Jupiter, Saturn orbit) with 60 E/t: one abandoned site
   per minute appears on your PDA map as an approximate marker.

## F. Dynamic hazards (Survival)
1. Jupiter orbit / Europa surface: every 40 min a **radiation storm** (60 s warning, 3 min long); outside shelter the
   dose climbs four times as fast. Europa's ice and water, lined habitats and ships protect you.
2. Venus: pressure depends on height — safe bare above y 96, with the Pressure Layer down to y 52, below that even the
   layer strains (HUD says which).
3. Enceladus: stand on a geyser vent and wait — a rumble 3 s before it throws you up and the cold bites.

## G. Habitat living
1. **Elevator Pads**: place two pads above each other (≤ 32 blocks, room to stand). Jump on the lower one → you ride up;
   sneak on the upper one → down.
2. **Space Rations** from wheat, potatoes and carrots (grow them in Hydroponic Trays): very filling, stack of 16.

## H. The road to Halcyon (capstones)
1. In **Saturn orbit**, build a **Deep-Space Relay** and power it (150 E/t) for 10 minutes: *Relay online* (server-wide).
2. In any orbit, an **Interstellar Navigation Array** (200 E/t, 20 minutes) charts the route; everyone near it (and their
   crew) learns it.
3. Fit an **Interstellar Drive** to a Wayfarer, fill the tanks and pick a Halcyon destination in the helm's Navigation.
   The jump takes 20 minutes (16 with an Ion Drive); walk around inside while it flies.

## I. Sound, sky, shaders, handbook
1. Put on the suit on the Moon: you hear your breathing; the world sounds muffled in vacuum. PDA → **Audio** to set
   every channel's volume and the muffling strength.
2. On Earth at night: a lit Moon with the same phase the game uses, a faint Milky Way, Mars and Jupiter. Rain greys it
   out. (`client.overworld_sky=0` in `config/starhaven.properties` restores the vanilla sky.)
3. PDA → **Manual**: 45 chapters, one per system and one per place; scroll with the mouse wheel.
4. With Iris: load *Starhaven Shaders* and switch between Low / Balanced / Ultra.

## J. What to report
Anything that confuses you, any text cut off without a tooltip, any list that runs out of its panel, any sound that is
too loud or wrong for the place, and the GUI scale you play at.
