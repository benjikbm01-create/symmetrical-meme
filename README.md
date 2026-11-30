# Starhaven

A lone-astronaut space-survival mod for Minecraft: build a Fabricator, a spacesuit and a small shuttle, fly to the
Moon, survive on limited oxygen, scan what you find and build a bright, pressurised habitat that feels like home.
Inspired by the atmosphere of Subnautica; all content is original.

**Version** 0.2.0-stage2 (orbital living) · **Minecraft** 1.21.1 · **Fabric Loader** ≥ 0.16 ·
**Requires** Fabric API (0.116.x for 1.21.1) · **Java** 21 · singleplayer first.

## Install
1. Install Minecraft 1.21.1 with the Fabric Loader (fabricmc.net installer).
2. Put `starhaven-0.2.0-stage2.jar` (in `release/`) and Fabric API for 1.21.1 into `.minecraft/mods/`.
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

## Developing
See `CLAUDE.md` for build and test commands and `docs/` for design, architecture, progress and test results.
