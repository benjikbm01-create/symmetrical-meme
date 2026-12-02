# Stage 6 — Creative-mode test guide

A route through everything Stage 6 (The Deep Space Update, 0.6.0-stage6) adds, for a tester in a **Creative** world.
Creative skips item costs and switches off oxygen, cold, heat, pressure and radiation; parts marked **(Survival)** need
Survival to feel them. Research is still needed for blueprints, routes and capstones; samples, components and the
new blocks are in the Starhaven creative tabs (`Starhaven`, `Odyssey`, `Nyx`, `Deep space`, and the world tabs).

Vanilla commands used only to save time: `/gamemode`, `/time`, `/give`, `/execute in starhaven:<place> run tp …`. None
is needed in play. Lower `travel.time_percent` and `capstone.time_percent` in `config/starhaven.properties` (and
`odyssey.build_seconds`) to shorten journeys, surveys and the Odyssey's build while testing.

## A. Setup
1. Minecraft 1.21.1, Fabric Loader 0.16.x or newer, Fabric API 0.116.x, `release/starhaven-0.6.0-stage6.jar`.
   Optional (client only): Sodium + Iris + `release/StarhavenShaders-0.6.0-stage6.zip` (`docs/SHADERS.md`), Distant
   Horizons 3.3.x.
2. Open a **copy** of a Stage 5 world **and** a new world. In the old world nothing is lost or converted: ships, the
   Wayfarer and its interior, docks, habitats and research are where they were; the new places simply exist.

## B. Galaxy map and the Deep-Space Observatory
1. Research **Deep-Space Propulsion** (2 raw iridium), then fabricate a **Deep-Space Observatory** (Spacecraft).
2. Place it in an orbit (or on an airless surface: Moon, Mercury, belt, Europa, Enceladus) with open sky and 120 E/t of
   power. Its screen lists the stars it can resolve: Halcyon's route must be known first (Deep-Space Relay → Interstellar
   Navigation Array, as in Stage 5).
3. Load 2 **Aether Crystals** (Aetheris) and survey **Elysian** or **Obsidian** (15 min); **Nyx** needs the Elysian or
   Obsidian route and 2 Superconductors + 2 Photonic Crystals (20 min). Everyone within 32 blocks (and their crew) learns
   the route. Expect: the status line explains every pause (no power, wrong place, no sky, needs a sample).
4. Open the **galaxy map** from Navigation (or the PDA): charted stars glow, resolvable ones are named, unknown ones are
   "?". Dashed route lines show standard-drive time and fuel. **Plan** mode (from a ship's Navigation or the Odyssey's
   bridge **Galaxy…**) builds a route of up to five stops with real times, fuel and drive charges.

## C. Propulsion
Shipyard / Engineering page → **Engines** tab: every engine the craft can take with real example journeys.
- **Fusion Drive** (research Halcyon Survey): interplanetary cruise ×0.35 for ignition fuel and battery energy.
- **Fold Drive Mk II** (research Zephyrian Aerology): between stars ×0.65 time, ×0.3 fuel, 3,000 E per light year.
- The charge leaves the battery **at departure**; Navigation refuses with the exact energy missing.

## D. The Odyssey (`ODYSSEY_GUIDE.md` has every number)
1. Fabricate a **Flagship Yard** and the components (Structural Truss, Flagship Hull Plating, Reactor Core,
   Life-Support Module, Flagship Drive Assembly, Hangar Systems). Place the yard at an orbital station, name the ship,
   **Order**, then **Deliver** stage by stage (Keel → Hull → Reactor → Life support → Drive → Fit-out). The build
   counts only while someone is within 64 blocks.
2. The ship appears 40 blocks out. Right-click the hull from a spacewalk to board. For about six seconds after
   commissioning the hull says it is still being fitted out.
3. Walk both decks: Bridge, Navigation, Comms, Lab, Medical, Observation Lounge, Crew Quarters (12 berths), Galley,
   Engineering catwalk; Embarkation, Cargo, Workshop, Hydroponics, Life Support, Vehicle Bay, Fuel Storage, Hangar
   (3 bays), Reactor. Use a **deck-map terminal**; ride the four lifts (jump up, sneak down).
4. **(Survival)** Load water at the Life-Support Core, switch the **Reactor** on (Engineering page), watch the hours of
   air at the current occupancy. Claim a berth at its plaque. Give a friend a role on the Comms Console.
5. Bridge: **Plot** an orbit, read the departure check (who is away, shuttles away, fuel/power/air), **Depart** (or
   **Depart without them**). Walk around during the journey; look out of the Observation Lounge (the journey sky:
   the place left recedes, the destination grows; between stars the stars streak).
6. Fly a Kestrel into the hangar (Navigation lists "Odyssey *name* · Bay n"), switch **Service** on at the bay's port,
   unload the hold. Launch it again to the surface below and come back.
7. Disconnect aboard and reconnect: you are where you were; with nobody aboard online the journey waits.

## E. The three new stars
Each world has a **site near where ships arrive** (Pathfinder sites on Elysian worlds, salvage sites on Obsidian worlds,
Deep Survey stations on Nyx worlds) with its research sample in a container.
| Star | World | Look for |
|---|---|---|
| Elysian | Zephyria | floating landmasses over cloud vales, waterfalls, windglass; Updraft Turbine, Gossamer Glider |
| | Aurora (breathable) | glowwood forest, misty vales, Thornmaw (territorial); Vitalis Salve, biolume trays |
| | Pelagia | reefs and islands, stinging tideblooms; Wave Generator, Reef Tonic |
| Obsidian | Ferrus | rust plains, lodes: the **Deep Drill** over a lode |
| | Tempest | a storm every 12 minutes (warning 45 s before); **Lightning Harvester** under a rod; shelter in valleys |
| | Infernum | magma fissures and radiant heat (**(Survival)** the Radiant Heat Shield suit module); **Fissure Tap** |
| Nyx | Noctis | eternal dusk, glowing forest, light-shy animals (carry a light) |
| | Glacius | ice world; the **Deep Cryo Plant** below y 56 packed in ice; **(Survival)** the deep cold |
| | Umbra | dark stone, **gravity wells** (jump into the column), **Gravimetric Generator**, the Gravimeter |
Scan the 23 new species (Elysian 10, Obsidian 6, Nyx 7) and the plants with the Scanner; every world has one or two
vanilla ores in its own rock.

## F. Deep space
Observatory anomaly surveys reveal the places one after another, each calibrated by what the previous site held:
Outer Belt Graveyard (from the observatory alone; freighter Brightwater, survey ship Lantern, a gravity eddy) → Threshold
Station (a Flight Recorder; reactor leak, arcing conduits, a hull breach, the signal) → the ark Amaranth (a Station
Archive; the seed vault) and the Ember Nebula (Nebula Gas Collector) → Erebus (2 Nebular Gas; the Horizon Array, the
tidal zone). Every hazard warns before it hurts (**(Survival)**). An Odyssey berths at each place; a shuttle with a
Station Kit founds an outpost.

## G. Infrastructure
- **Fusion Reactor** (Thermal Engineering): needs 2 faces of water/ice and pellets; follows the load up to 800 E/t.
- **Hub Console** on a station: an Odyssey moors 40 blocks out and is serviced from the station's tanks and grid.
- **Project Console**: four long science projects (comms array, gravity observatory, genome archive on Europa,
  propulsion lab); deliveries are atomic, the run counts only while loaded, the reward is crew-shared knowledge.

## H. Look and sound
Every new place has its own sky (planets, nebulae, the Veil, the black hole Erebus), its music and ambience; with the
shader pack each has its own light and fog profile. Nothing needs the shaders.

## I. Report
Anything confusing, unobtainable or unfair; journeys that feel too long; oxygen, fuel or energy that seems to appear
from nothing or vanish; any error in the log. Real test results are in `TESTING.md`.
