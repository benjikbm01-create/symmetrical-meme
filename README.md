# Starhaven

A lone-astronaut space-survival mod for Minecraft: build a Fabricator, a spacesuit and a small shuttle, fly to the
Moon, then orbit and Mars; survive on limited oxygen, scan what you find, drive a rover across red plains and build
bright, pressurised habitats that feel like home.
Inspired by the atmosphere of Subnautica; all content is original.

**Version** 0.3.5-stage3.5 (Mars, planetary vehicles, exploration; sky overhaul) · **Minecraft** 1.21.1 · **Fabric Loader** ≥ 0.16 ·
**Requires** Fabric API (0.116.x for 1.21.1) · **Java** 21 · singleplayer first.

## Install
1. Install Minecraft 1.21.1 with the Fabric Loader (fabricmc.net installer).
2. Put `starhaven-0.3.5-stage3.5.jar` (in `release/`) and Fabric API for 1.21.1 into `.minecraft/mods/`.
3. Start the Fabric 1.21.1 profile and create a new **Survival** world (any settings).

## Your first session
1. **Welcome.** You start with a PDA. Right-click it any time: the Guide tab explains everything, hints you have seen
   are kept there.
2. **Gather.** Iron, copper, redstone, a little gold, sand (glass), wool, plus coal. A furnace and a bucket help.
3. **Fabricator.** At a crafting table: iron – copper – iron / glass – crafting table – glass / iron – redstone – iron.
   Place it and right-click. Categories on the left, blueprints in the middle, ingredients (have / need) on the right.
4. **Equipment.** Fabricate the four Spacesuit pieces and wear them, an Oxygen Tank (keep it in your inventory), the
   Scanner and the Habitat Builder. The suit holds 45 s of air; every tank adds 90 s.
5. **Power and fuel.** Fabricate 2–3 Solar Panels, a Battery and a Fuel Refinery and place them touching each other
   in daylight. Put coal or charcoal in the refinery: 2 coal = 1 Fuel Canister. You need **6 canisters** for the
   Moon (600 fuel). Right-click any power block to see power made / used.
6. **Shuttle.** Fabricate Circuit Boards, Structural Panels, a Rocket Engine, Fuel Tank, Cockpit Module and 2 Landing
   Gear, then the **Skylark Kit**. Right-click flat ground with 5×5 free space to assemble the Skylark.
7. **Pack.** Right-click the Skylark to sit in the cockpit. Put the canisters in the fuel slot (top right). Put
   habitat supplies in the cargo hold: 16 Structural Panels, 6 glass, 4 copper, 2–3 solar panels, a battery, an
   Oxygen Generator, a Fuel Refinery. Bring spare oxygen tanks.
8. **Launch.** The cockpit shows the Moon, the fuel it costs and what you will have left. Press **Launch**. Jump
   reopens the console while seated; sneak climbs out when landed.
9. **The Moon.** You land automatically. Outside is vacuum: watch the O₂ bar next to your hotbar. Gravity is 1/6 —
   jump high, fall softly. Climb back into the shuttle at any time: the cabin has air and refills your suit.
10. **Scan.** Hold right-click with the Scanner on regolith, ilmenite (dark ore in the rock) and lunar ice (bluish,
    in crater floors). Discoveries go to the PDA and unlock titanium blueprints and fuel from ice.
11. **Build a home.** Hold the Habitat Builder, right-click the air and choose **Habitat Room**. Aim at flat ground: a
    green box shows where it will go (red explains what is wrong). Right-click to build. Then choose **Airlock** and
    aim at one of the room's round ports to snap it on.
12. **Air.** Place solar panels on the ground touching the outside wall (the hull carries power), then a Battery and an
    Oxygen Generator inside the room. The room fills with air in seconds. Enter through the airlock: close the outer
    door behind you, wait for the 3 s cycle, then open the inner door. Inside, your suit and tanks refill.
13. **Fuel for home.** The trip back costs 300. Mine lunar ice with a pickaxe, feed the crystals to a Fuel Refinery
    inside your base, and pour 3 canisters into the shuttle. Launch to Earth: you land back on your launch pad.
14. **Stranded?** An Emergency Recovery Beacon (Fabricator → Survival) channels for 5 s and brings you home; your
    shuttle stays where it is.

Saving and quitting is safe at any point, even mid-flight (you finish the landing when you return).

## Stage 2: from the Moon to an orbital home
Stage 1 worlds keep working: your shuttle, habitats and discoveries carry over.

1. **Explore the Moon.** Abandoned sites are scattered across it (one every few hundred blocks): a **crashed probe**, an
   **abandoned rover**, a small **research outpost**, and pale **anorthosite outcrops**. At each of the first three,
   right-click the glowing **Abandoned Terminal** to recover its data (Probe Data Core, Rover Drive Unit, Outpost Research
   Log). The outpost's barrel has supplies. Mine at least 10 anorthosite with a pickaxe.
2. **Research.** Fabricate a **Research Station** (Fabricator → Electronics), place it touching your power (battery or
   solar panels) and right-click it. Put a sample in the slot: the analysis takes 10 s and unlocks new blueprints.
   - Probe Data Core → *Orbital Construction*: Orbital Station Kit, Telescope, Maneuvering Unit.
   - Rover Drive Unit → *Rover Systems*: Shipyard Console, Kestrel, spacecraft upgrades, Repair Kit.
   - Outpost Research Log → *Life Support*: Greenhouse, Large Room, Hydroponic Tray, Oxygen Reserve, Helmet Lamp.
   - 4 Anorthosite → *Lunar Geology*: Orbital Crystallizer, Advanced Solar Panel, Thermal Lining.
3. **Found a station.** Fabricate an **Orbital Station Kit** (Spacecraft). Sit in your Skylark, put the kit in its
   cargo hold and fuel it (Earth → Earth orbit costs 400). Press **Navigation…**, click the ring around Earth, choose
   **New station in Earth Orbit** and **Launch**. The kit unfolds into a deck with a docking port and you dock on it.
4. **Spacewalk.** Outside the modules there is no gravity: you float, **jump** rises, **sneak** sinks, WASD moves. Watch
   oxygen and the radiation % on the HUD. Drift too far and your suit tether pulls you back.
5. **Build the station.** Hold the Habitat Builder, right-click the air to pick a module, aim at the deck (or a port)
   and right-click. **R** rotates. Put solar panels on the deck (orbit: always sunlit, ×1.4), a battery and an oxygen
   generator inside. Inside a module, gravity plating lets you walk normally.
6. **Fuel depot.** Place **Fuel Storage Tanks** within 8 blocks of a docking port and right-click them with fuel
   canisters. Right-click the **Docking Port** to see the depot and press **Refuel ship from tanks** for a docked ship.
7. **Orbital science.** An **Orbital Crystallizer** (only works in orbit) turns anorthosite into **Photonic Crystals**.
   A **Telescope** on the deck (open sky) studies Earth (unlocks Radiation Shielding) — in lunar orbit it points you to
   the nearest unexplored lunar site. Two Photonic Crystals at the Research Station → *Deep-Space Navigation*.
8. **More docks, a shipyard.** Build a **Foundation Deck** module beside the core, place more **Docking Ports** on its
   edges (the pad in front must be clear: 4×7 for a Kestrel, 7×15 for a Wayfarer) and a **Shipyard Console** next to a
   port. Right-click the console: **Build** a Kestrel (exploration shuttle) or, in orbit, a **Wayfarer**. The
   **Docked ship** tab fits upgrade modules and overhauls the hull.
9. **The Wayfarer.** Right-click it to step aboard through its hatch. Walk to the **Helm** at the bow for navigation; the
   **Engineering Console** at the stern shows fuel, battery and hull (and burns fuel for power in an emergency). Bunks,
   lockers, a fabricator and windows are aboard — decorate it with any blocks. You can walk around during journeys.
   The **Airlock Hatch** (port side) takes you outside wherever the vessel is.
10. **Hull and repairs.** Every launch wears the hull a little. Below 15% you cannot launch: right-click a ship with a
    **Repair Kit** (+30%) or overhaul it at a Shipyard Console.
11. **Grow food.** Place **Hydroponic Trays** inside a pressurised module and plant wheat, carrots, potatoes or
    beetroot. Crops on other worlds only grow in breathable air.

## Stage 3: Mars
Stage 1 and 2 worlds keep working. You need *Deep-Space Navigation* (Stage 2) and a ship that holds the fuel.

1. **Prepare.** Fit a **Heat Shield** at a Shipyard Console (landing on Mars needs it). Fill up: Earth orbit → Mars
   costs 3,000 fuel before ship bonuses (a Kestrel with an Efficient Engine: 1,920). Navigation also shows what the way
   home costs. Bring a Fabricator, power, an Oxygen Generator, Structural Panels and a **Sample Canister**.
2. **Mars.** Gravity 0.38: long jumps, softer falls. The air is unbreathable; nights are cold (suit heaters double
   oxygen use — a Thermal Lining fixes that), the polar cap is always cold, volcanic fields stay warm. Radiation builds
   slowly outside (the HUD shows it). The sky is butterscotch by day and blue at sunset.
3. **Find things.** Fabricate a **Resource Detector**: right-click pulses for the nearest target within 24 blocks
   (arrow, distance and height on screen), sneak-right-click changes the target (hematite, ice, clay…). Hematite ore
   gives iron and sometimes a **Hematite Concretion**. Fill a Sample Canister outdoors for an **Atmospheric Sample**.
4. **Abandoned sites** lie a few hundred blocks apart: survey stations, mining rigs, cargo landers, unfinished habitats
   and buried labs. Their terminals hold data for research.
5. **Research** (Research Station): 2 Concretions → *Martian Geology*; Survey Records → *Water Prospecting*;
   Atmospheric Sample → *Atmospheric Chemistry*; Vehicle Bay Schematics → *Vehicle Logistics*; Exosuit Actuator Data →
   *Exosuit Engineering*.
6. **Water and fuel.** A **Water Extractor** on ground with ice nearby (4 blocks sideways, 8 down) fills with water. An
   **Atmospheric Processor** under open sky turns water and power into Fuel Canisters (or fills a Fuel Storage Tank
   next to it). Water Canisters also water Hydroponic Trays.
7. **Rover.** Fabricate a **Pathfinder Rover Kit** and right-click the ground. Right-click the rover to get in: **W/S**
   drive, **A/D** steer, **Space** brakes, **E** opens its screen (battery, lights, cargo), **Shift** gets out. The
   cab has air. Park it on a **Vehicle Charging Pad** touching your power grid to charge it.
8. **Garage.** A **Garage Console** within 10 blocks of a parked vehicle opens its screen in garage mode: fit upgrades
   (Cargo Rack, Torque Motors, Floodlights, Scanner Mast, Rover Battery Cell) and, with Vehicle Logistics, **pack** it
   into a crate that fits a ship's cargo hold. Right-click the ground with the crate to unpack it anywhere.
9. **Exosuit.** The **Strider Exosuit** walks where you look (WASD), steps up whole blocks and mines much faster with
   longer reach. With a **Drill Arm**, ore goes straight into its storage; **Jump Jets** lift you while Space is held.
10. **Dust storms.** A banner warns you 90 s ahead. For 4–6 minutes the dust closes in, solar panels give a fifth of
    their power and outdoor oxygen use rises by half. Wait it out in a habitat, a vehicle or your ship.
11. **Beacons and map.** Place **Survey Beacons** (right-click to name and colour them). On other worlds a compass strip
    at the top of the screen shows beacons, your habitat, vehicles and ships; the PDA's **Map** tab shows them from
    above.
12. **Emergencies.** An **Emergency Shelter Pack** inflates a 5×5 refuge with 5 minutes of air (sneak-right-click its core
    to pack it up again). The **Jetpack** suit module (hold Space in the air) refuels from Fuel Canisters.
13. **Mars orbit and home.** Found a station in Mars orbit like in Earth orbit (Mars → Mars orbit is cheap), refuel with
    Martian fuel and fly home.

## Skies and performance
Every world has its own sky: look up on the Moon, at Mars sunsets and out of a station window. No shader pack is
needed. On slower machines set `sky_quality=medium` or `low` in `config/starhaven-client.properties` (created on
first start). Sodium works alongside Starhaven. Shader packs are optional: Starhaven Shaders (`docs/SHADERS.md`) is made
for these skies; for Complementary see `docs/COMPLEMENTARY.md` (recommended settings in
`release/Starhaven-Complementary-Settings.zip`). Distant Horizons is supported (`docs/SHADERS.md`).

## Developing
See `CLAUDE.md` for build and test commands and `docs/` for design, architecture, progress and test results.
