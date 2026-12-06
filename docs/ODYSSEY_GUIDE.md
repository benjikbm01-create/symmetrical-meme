# The Odyssey — player guide

The Odyssey is Starhaven's late-game expedition flagship: a ship a whole crew lives aboard. It travels from orbit to
orbit (and between stars with an Interstellar Drive); it never lands. Its shuttles carry people down to the worlds
below and back to its hangar. Numbers below are the defaults (a server can change `odyssey.build_seconds` and the
travel time percentage).

The ship is about 135 blocks long outside; inside it is 63 blocks across, 120 long and two decks high (rooms 6 blocks
high, the Bridge 8, the Observation Lounge's dome 10, the Hangar and Engineering open through both decks). Its plans:
`docs/art/odyssey_deck_lower.png`, `docs/art/odyssey_deck_upper.png`; aboard, any deck-map terminal shows them.

## 1. Before you start
- Research **Deep-Space Propulsion** (the same research as the Interstellar Navigation Array).
- You need Sol materials (titanium, iridium, ceramic composite, superconductors, energy cells, advanced polymer,
  conductive alloy, circuit boards) and two **Halcyon** materials for the drive: **Rhenium Ingots** (Vulkar) and
  **Aether Crystals** (Aetheris). Nothing from the new Stage 6 stars is needed.

## 2. Construction materials (Fabricator)
| Item | Makes | Ingredients |
|---|---|---|
| Flagship Yard | 1 | 16 Titanium Ingot, 8 Circuit Board, 8 Structural Panel, 1 Docking Port |
| Structural Truss | 2 | 4 Titanium Ingot, 4 Iron Ingot, 2 Structural Panel |
| Flagship Hull Plating | 2 | 3 Titanium Ingot, 2 Ceramic Composite, 1 Advanced Polymer |
| Reactor Core | 1 | 4 Energy Cell, 2 Superconductor, 4 Iridium Ingot, 4 Circuit Board |
| Life-Support Module | 1 | 1 Oxygen Generator, 1 Oxygen Storage Tank, 2 Advanced Polymer, 2 Circuit Board |
| Flagship Drive Assembly | 1 | 2 Rocket Engine, 4 Superconductor, 4 Rhenium Ingot, 2 Aether Crystal |
| Hangar Systems | 1 | 1 Docking Port, 4 Conductive Alloy, 4 Titanium Ingot, 3 Circuit Board |

Totals for one ship: 16 Structural Truss, 16 Flagship Hull Plating, 2 Reactor Cores, 4 Life-Support Modules,
2 Flagship Drive Assemblies, 2 Hangar Systems.

## 3. The Flagship Yard
1. Place the yard **in an orbit**. The ship is commissioned **40 blocks out from the console's front** and needs about
   46 × 126 blocks free of any structure there (the yard's screen says if the space is not clear).
2. Right-click the yard, type a name and press **Order**. Whoever orders **owns** the ship.
3. Anyone may **Deliver**, stage by stage: Keel (12 Truss) → Hull (16 Plating, 4 Truss) → Reactor (2 Cores) →
   Life support (3 Modules) → Drive (2 Drive Assemblies) → Fit-out (2 Hangar Systems, 1 Module). The yard takes
   only what the current stage still needs; everything else stays in your inventory. Breaking the yard before the
   ship is finished drops every delivered component.
4. After the last stage the yard **builds for 20 minutes**, counting only while someone is within 64 blocks.
5. The Odyssey appears beside the yard with a quarter-charged battery (125,000 E) and empty fuel, air and water.

## 4. Boarding
- From a spacewalk, right-click the hull to go aboard (sneak-click shows its status): anywhere on the main body,
  sponsons or docking ports, from up to 3 blocks away (the normal reach). You arrive in **Embarkation & Airlocks**, at
  the bow of the lower deck, facing the ship.
- A newly commissioned ship's rooms are put together over about six seconds (one slice of the ship a tick); until
  then the hull says the ship is still being fitted out and nobody can board.
- Or fly a shuttle into one of its hangar bays (see 10).
- Only the ship's people may board, unless a captain opens boarding to everyone (visitors then count as guests).
- The two airlock hatches (either side of Embarkation) take you outside while the ship is parked: you float two blocks
  off the forward docking port, facing it, so a right-click straight ahead takes you back in. A tether that reels you
  back from a spacewalk brings you to the same spot.

## 4a. The ship, deck by deck
Upper deck — command and living (bow to stern):
| Room | What is there |
|---|---|
| **Bridge** | the **helm** in the flight pit under stepped panoramic windows and skylights, navigation and status stations, the captain's chair on a dais, two rows of passenger stations |
| **Navigation** | the **Navigation Table** on a round dais (opens the bridge screen as well), chart consoles |
| **Forward Hall** | the stairs down to the Central Hall, a lift, a deck map |
| **Communications** | the **Comms Console** (people, roles, boarding), operator stations |
| **Science Lab** | a **Research Station** (the lab anchor) and more research stations, lab benches, a glass clean room |
| **Main Corridor** | the upper deck's spine, glass walls into the lab and the medical bay |
| **Medical Bay** | the **Medical Station**, a five-bed ward, the upper deck's **power tap** and **oxygen tap** |
| **Observation Lounge** | full-height windows on both sides, a stepped glass dome, sofas and telescopes, a window down into the hangar |
| **Crew Quarters (starboard / port)** | six berths each (berths 1–6 starboard, 7–12 port): bunk, locker, desk, window, plaque |
| **Starboard / Port Gallery** | corridors along the hangar with windows down into it; a lift at each aft end |
| **Common Room & Galley** | kitchen, dining tables, lounge corner; a lift down to the Reactor room |
| **Engineering** (catwalk) | the **engineering console** over the drives (upgrades, fuel, the reactor switch) |

Lower deck — industry:
| Room | What is there |
|---|---|
| **Embarkation & Airlocks** | where you board; two airlock hatches, suit racks, lockers, refill stations |
| **Cargo Bay** | lockers two high, barrels and chests |
| **Central Hall** | the stairs up to the Forward Hall and a lift |
| **Fabrication Workshop** | two Fabricators, benches, battery banks |
| **Hydroponics** | six rows of hydroponic trays under grow lights |
| **Main Corridor** | the lower deck's spine |
| **Life Support** | the **Life-Support Core**, oxygen generators, tanks, a **power tap** and an **oxygen tap** |
| **Vehicle Bay** | three vehicle charging pads (rover, exosuit, submersible) and a Garage Console |
| **Fuel Storage** | rows of Fuel Storage Tanks along the starboard side of the hangar |
| **Hangar Stores & Prep** | suit racks, refill stations, battery banks; a **power tap** and an **oxygen tap** |
| **Hangar** | two decks high, three bays under the hangar field (see 11) |
| **Reactor & Main Power** | the **Reactor** in its glass drum, battery banks, a **power tap** |
| **Engineering** | the drive nacelles; stairs up to the catwalk |

Getting around: the stairs from the Central Hall to the Forward Hall, and four **lifts** (Elevator Pads; jump to go
up, sneak to go down): Central Hall ↔ Forward Hall, Fuel Storage ↔ Starboard Gallery, Hangar Stores ↔ Port Gallery,
Reactor room ↔ Galley. Room signs mark every door; **deck-map terminals** (eleven, in every main space) open a map of
both decks with the room list and a blinking "you are here".

## 5. Inviting people and roles
The **Comms Console** lists the ship's people.
| Role | May |
|---|---|
| Owner | everything; the only one who names captains |
| Captain | manage people (below captain), boarding, upgrades; fly |
| Pilot | fly the ship (start journeys) |
| Crew | build and break inside, switch the reactor, load fuel and water, switch bay service, land in the bays |
| Guest | walk around and use shared rooms |
Invite online players as guest or crew, or press "Make my crew … the ship's crew" to give every member of your Stage 5
crew the crew role in one click.

## 6. Berths and lockers
Right-click a **Berth Plaque** or its bunk to claim the berth (one per person per ship; people with a role only).
Its bunk and locker are then yours alone. Resting on your bunk makes it your respawn point — used only while the
ship's life support is online; otherwise you wake at the world spawn. Sneak-click your plaque to give the berth up.

## 7. Power
- Battery 500,000 E (750,000 with a Battery Pack).
- **Reactor** (Engineering page): burns up to **2 fuel a second into 400 E** (200 E per fuel) while switched on,
  while someone is aboard and while the battery has room for a whole unit.
- **Ship Power Tap**: puts the battery on the interior power grid it touches (up to 400 E a tick each way): machines
  aboard draw the ship's energy; solar panels and generators aboard charge it. The deck floor carries power (and
  oxygen), so anything standing on a deck is on that deck's grid; the two decks are separate grids, each with its own
  taps (three power taps on the lower deck: Life Support, Hangar Stores, Reactor room; one on the upper deck: Medical
  Bay).
- **Medical Station**: heals up to 10 health at 250 E per point.
- Vehicle charging pads in the hangar draw from the ship's battery.

## 8. Oxygen and water
- Everyone aboard breathes the ship's air: **1 O₂ per person per second**, while there is power. Life support uses
  **60 E a second plus 20 per person**. The **Life-Support Core** shows how many hours the air lasts with the people
  aboard now.
- Air capacity 86,400 O₂ (eight people for three hours). The ship starts with none.
- **Load water** at the Life-Support Core (water buckets give 4 units, Water Canisters 1 per fill; tank 1,024). The
  electrolyser splits each unit into 240 O₂, up to 20 O₂ a second at 40 E each; it pauses while the battery is below a tenth (that power is kept for life support).
- **Ship Oxygen Tap**: oxygen generators on its network push their output into the ship's air; refill stations and
  distributors on it draw from the ship's air; sneak-click it to also fill the network's storage tanks. Up to 200 O₂
  a second each way. Oxygen taps: Life Support and Hangar Stores (lower deck), Medical Bay (upper deck).
- The hangar bays' ports never take air from the deck by themselves: a docked craft gets the ship's air only through
  bay service (see 11), while it is switched on.

## 9. Refuelling
Fuel capacity 30,000 (45,000 with a Fuel Pod). Fuel reaches the ship's tanks by:
- **Load fuel** on the Engineering page: Fuel Canisters in your inventory (100 each) and Fuel Storage Tanks within 8
  blocks of where you stand.
- A shuttle **unloading** in a hangar bay: its fuel goes into the ship's tanks (only what they cannot take goes into
  the Fuel Storage Tanks beside the bay).
The bridge lists, for every orbit, its fuel depots (stations' docks with fuel tanks): ferry fuel up with a shuttle.

## 10. The bridge, destinations and journeys
- The helm or the **Navigation Table** opens the bridge. Destinations are **orbits**, each with fuel, travel time and
  fuel depots there. The Odyssey burns three times a shuttle's base fuel on a route (Earth orbit → lunar orbit 750).
- **Plot** a destination to see the **departure check**: who is aboard, which of the ship's people are not aboard (and
  in which world, or offline), shuttles that left a bay and are still away, craft in the hangar, and whether fuel,
  power and air suffice for the trip. If anyone of the ship is away, **Depart** becomes **Depart without them** — an
  explicit confirmation. Nobody is ever moved: people who are away stay where they are.
- Only the owner, a captain or a pilot may depart. Fuel is charged once, when you depart.
- During the journey everyone walks around freely; the top of the screen shows the destination and arrival time.
  The journey advances only while someone aboard is online (it waits otherwise) and resumes after a server restart.
- On arrival the ship parks at a free point in the orbit (another free point if that one is taken; never on a
  structure).

## 11. Docking and launching shuttles
- The Hangar has three bays under the **hangar field**, a translucent membrane open to space: craft pass through it,
  a person on foot (or on a jetpack) meets a solid surface. A shuttle in a bay travels with the ship.
  | Bay | Where | Takes |
  |---|---|---|
  | 1 | starboard, port facing east | up to 7 blocks wide (Skylark, Kestrel, Condor) |
  | 2 | port side, forward | up to 4 blocks wide (Skylark, Kestrel) |
  | 3 | port side, aft | up to 4 blocks wide (Skylark, Kestrel) |
- **Launching**: sit in the shuttle, open Navigation, choose a destination. It lifts off through the open field.
  Nothing lifts off while the Odyssey is under way, and the Odyssey does not depart while a shuttle is moving in its
  hangar.
- **Returning**: from the same orbit or any other place, Navigation lists **"Odyssey *name* · Bay n"** while the ship
  is parked and you may board it. Choose it: the journey ends on the pad (assisted docking). If that bay is taken you
  are sent to the ship's next free bay that takes your craft; if the ship has left, to the orbit's own docks.
- Inside the hangar, **G** lifts a landed shuttle into a low hover to park it more precisely (G again sets it down), and
  Navigation's **Surface** tab lists this ship's bays as short pad trips.
- **Bay service**: on the Docking Port screen, crew switch a bay's **Service** on; the bay then moves up to
  **10 fuel and 60 O₂ a second** from the ship's reserves into the docked craft. Nothing is filled for free.

## 12. A shuttle expedition, step by step
Odyssey to the planet's orbit → load the shuttle aboard → switch bay service on → launch to the surface → explore and
collect → back to "Odyssey · Bay n" → unload the hold → bay service refuels from the ship → continue the journey.

## 13. Engine and ship upgrades
Eight slots, fitted by a captain on the Engineering page (the Odyssey never docks at a Shipyard): Fuel Pod, Efficient
Engine, Battery Pack, Oxygen Tanks, Thermal / Radiation Shielding, Pressure Hull, Heat Shield, Deep-Space Drive, Ion
Drive and the Interstellar Drive (other stars; you also need the route). Removing a Battery Pack, Oxygen Tanks or Fuel
Pod is refused while it would throw away what the bigger tank holds.

**Stage 6D engines** ✅ (details and numbers: `STAGE6_PROPULSION.md`). The Odyssey also takes the **Fusion Drive**
(cruise between planets ×0.35; 750 ignition fuel and **400 E per second of cruise** from the battery each time it is
lit: Earth orbit → Saturn orbit in 4 m 27 s instead of 11 m 29 s for about 91,000 E) and the **Fold Drive Mk II**
(between stars ×0.65 time and ×0.3 fuel for a fold charge of **3,000 E per light year**: Halcyon 120,000 E). The charge
leaves the battery at departure; the departure check adds it to the life-support energy, so keep the reactor running
or the battery charged. The **Engines** tab (fifth page) compares every engine the flagship can take with real
example journeys; each part of a journey runs on the best engine fitted (climb on the Ion Drive, cruise on fusion).

**Route plans** ✅: the bridge's **Galaxy…** button opens the galaxy map in planning mode for the Odyssey: its real
crossing times and fuel to every charted star and place, and a plan of up to 5 stops (surfaces become their orbits:
the flagship never lands). The bridge then lists the plan leg by leg (time, fuel, charge, refuelling at each stop,
dangers, the way back) with a **Plot** button per leg. Nothing departs by itself: the pilot plots and departs each leg.

## 13a. Stations that serve the Odyssey (hubs) and far places
- A **Hub Console** on your orbital station makes it a transportation hub: an arriving Odyssey **moors 40 blocks out**
  from the console's front ("Mooring at …"); from the console a parked Odyssey in the same orbit can hop to the mooring
  (25 fuel). With **Service** switched on by the ship's crew the hub moves up to 50 fuel and 300 O₂ a second from the
  station's own Fuel and Oxygen Storage Tanks within 8 blocks, and 100 E a tick from the station's grid; nothing is made
  from nothing. The bridge lists each orbit's hubs; **Board** on the console takes a permitted player aboard.
  Details: `STAGE6_INFRA.md`.
- **Other stars**: fit the Interstellar Drive (or the Fold Drive Mk II); the captain must know the star's route (a
  Deep-Space Observatory survey, `STAGE6_GALAXY.md`). Crossings take about 20–40 minutes at standard drive (the Fold
  Drive Mk II cuts that by a third) and wait, like
  every journey, while nobody aboard is online. From the Observation Lounge you see the place you left recede, the stars
  streak between the stars, and the new star's world grow ahead.
- **Deep space**: the Outer Belt Graveyard, Threshold Station, the ark Amaranth, the Ember Nebula and Erebus are orbits
  the bridge lists once an observatory survey has revealed them; the Odyssey berths above each site, shuttles take you
  across (`STAGE6_DEEPSPACE.md`).

## 14. Customising
Everything inside except the hull, the deck floors, the windows, the hangar field and the ship's systems is ordinary
blocks: crew may rebuild and decorate (partitions included). The ship's own decor blocks are made at a Fabricator
(Habitat category, no research): wall panels (light, dark, wainscot), floor tiles, grates and carpet, vents, frames,
ceiling lights and light strips, tanks, beams, conduits (they carry power and air like the deck), counters, consoles,
sofas, the captain's chair, railings, room signs (18 pictograms; sneak-right-click changes one), arrow signs and
deck-map terminals. Machines aboard (fabricator, research station, hydroponics, oxygen generators, batteries) run on the
ship's power through the taps. The ship's system blocks (helm, consoles, reactor, life-support core, taps, plaques,
hatches, bay ports) cannot be broken in survival.

## 15. Emergencies
- **No power**: life support stops (the air stays, nobody can breathe it). Switch the reactor on, or bring power aboard.
- **No air**: load water, run oxygen generators into a tap, or pour oxygen tanks into the air.
- **Low fuel**: ferry fuel up with a shuttle and unload it in a bay; the bridge shows depots.
- **Someone stranded**: the departure check lists them; the ship can wait or come back. Shuttles away are listed too.
- **Died aboard**: you wake on your own berth only while life support is online; otherwise at the world spawn.
- **Disconnected aboard**: you reconnect aboard, where you were. A journey waits while nobody aboard is online.
