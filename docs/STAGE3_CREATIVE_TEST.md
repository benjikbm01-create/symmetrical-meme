# Stage 3 — Creative-mode test guide

A step-by-step route through everything Stage 3 adds, for a tester in a **Creative** world. Creative skips item costs
(the Fabricator and Shipyard build for free, kits are in the Starhaven creative tab), but **not research**: Mars travel,
vehicle packing and the Stage 3 blueprints still need their research, exactly as in Survival. Creative also hides the
oxygen HUD and switches off oxygen, cold and radiation; part E switches to Survival to see them.

Two vanilla commands are used only to save time while testing (`/time`, `/gamemode`, optionally `/execute … tp`).
None is needed in Survival play.

## A. Setup (2 minutes)
1. Install: Minecraft 1.21.1, Fabric Loader, Fabric API 0.116.x for 1.21.1, `release/starhaven-0.3.0-stage3.jar`.
2. New world → Game Mode **Creative**, Allow Commands **On**. Open the inventory → the **Starhaven** tab.
3. Take: Spacesuit (4 pieces, wear them), 2 High-Capacity Oxygen Tanks, PDA, Habitat Builder, Research Station,
   Fuel Cell Generator, 2 stacks of Fuel Canisters, Skylark Kit, 2 Orbital Station Kits, Docking Port, Shipyard Console,
   Heat Shield, Efficient Engine.

## B. Research (about 2 minutes)
1. Place the **Research Station** and a **Fuel Cell Generator** touching it; right-click the generator and put in one
   Fuel Canister (6,000 E of power, burned only while something needs it).
2. Right-click the Research Station and insert, one at a time (each analysis takes 10 s; the screen names what it
   unlocks): **Probe Data Core** → Orbital Construction; **Rover Drive Unit** → Rover Systems; **2 Photonic Crystals** →
   Deep-Space Navigation; **2 Hematite Concretions** → Martian Geology; **Survey Records** → Water Prospecting;
   **Atmospheric Sample** → Atmospheric Chemistry; **Vehicle Bay Schematics** → Vehicle Logistics; **Exosuit Actuator
   Data** → Exosuit Engineering. Check: the Fabricator's Vehicles category now lists the rover, exosuit and their
   upgrades as available, and the Research Station says "Already researched" for a sample you insert twice.

## C. A ship that can reach Mars (about 5 minutes)
1. Right-click flat ground (5×5 free) with the **Skylark Kit**. Right-click the Skylark to sit in it. Put 4 Fuel
   Canisters in the fuel slot (top right) and one **Orbital Station Kit** in the cargo hold.
2. **Navigation…** → click the ring around Earth → **New station in Earth Orbit** → **Launch**. You dock at the new
   station's port.
3. Habitat Builder (right-click the air) → **Foundation Deck** → place it beside the core deck. Put a **Docking Port**
   on its outer edge (the pad in front must be clear, 4×7) and a **Shipyard Console** next to that port.
4. Shipyard Console → **Build** → **Kestrel**. The Kestrel appears docked at the port.
5. Shipyard → **Docked ship** tab → fit **Heat Shield** and **Efficient Engine** (the Heat Shield is required to land
   on Mars; it says so in navigation if it is missing).
6. Right-click the Kestrel to board. Pour Fuel Canisters into the fuel slot until it reads 2,400 / 2,400. Fill the hold
   with: Orbital Station Kit, Pathfinder Rover Kit, Strider Exosuit Kit, Vehicle Charging Pad, Garage Console, Battery
   Bank, 4 Solar Panels, Fabricator, Water Extractor, Atmospheric Processor, Oxygen Generator, Structural Panels (32),
   Survey Beacon, Resource Detector, Emergency Shelter Pack, Jetpack, Sample Canister, rover and exosuit upgrades.

## D. Mars travel and landing
1. **Navigation…** → click **Mars**. Check: the Mars entry shows distance, time (20 s), fuel cost (1,920 with the
   Efficient Engine), fuel after, and a note with the cost of the way home. Remove the Heat Shield first if you want
   to see the refusal ("needs a Heat Shield"), then refit it.
2. **Launch.** Check the ascent, the transit screen and the automatic descent onto Martian ground. Look out of the
   cockpit in first person (forward, left, right, down at the dashboard): nothing blocks the view.
3. Sneak to climb out. Look at the sky: butterscotch by day. `/time set 12000` for the blue sunset around the small Sun,
   `/time set 18000` for night: stars, Phobos crossing fast, Deimos, Earth as a blue star. `/time set 1000` for morning.

## E. Martian conditions (Survival for this part)
1. `/gamemode survival`. The HUD shows **Thin CO₂ — unbreathable** and your suit's oxygen.
2. Jump: about 2.6× higher than on Earth; falls from those heights do not hurt (falls from much higher still do).
3. `/time set 18000`: the HUD warns of cold and oxygen use doubles; on volcanic ground it stays warm. Radiation % rises
   slowly while outside.
4. Right-click the **Sample Canister** outdoors → Atmospheric Sample.
5. Walk around: you are in one of six regions (plains, canyons with layered walls, highlands, polar cap, volcanic
   fields, dust basins). The PDA Planets tab describes Mars.
6. `/gamemode creative` again for the building parts (switch back whenever you want to feel the survival rules).

## F. Exploration equipment
1. **Resource Detector**: right-click → the HUD shows the nearest target with an arrow, distance and height for a few
   seconds and a ping (higher = closer). Sneak-right-click cycles the target (hematite, ice, clay…). The Advanced
   Resource Detector reaches 48 blocks instead of 24.
2. Mine **Hematite Ore** (raw hematite; sometimes a Hematite Concretion) and **Subsurface/Polar Ice** (Ice Crystals).
3. **Survey Beacon**: place it, right-click → name it and pick a colour → Done. A compass strip appears at the top of
   the screen (on other worlds, or while holding a beacon/detector/PDA); the beacon, your habitat, ships and vehicles
   show as coloured ticks, with the name and distance when you face one.
4. PDA → **Map** tab: the known places around you from above, north up, with the scale under the chart.
5. **Abandoned sites**: one every ~256 blocks (survey station, mining rig, cargo lander, unfinished habitat, buried
   lab). Right-click the glowing terminal for its data item.
6. **Emergency Shelter Pack**: right-click on open ground → a 5×5 refuge with air (HUD: shelter air). Sneak-right-click
   its core to pack it up again (the remaining air goes with it).
7. **Jetpack**: wear the spacesuit chestplate, right-click the Jetpack to install it; right-click a Fuel Canister to
   refuel it. In the air, hold **Space** to thrust (a gauge shows fuel).

## G. Martian habitat and life support
1. Habitat Builder → **Habitat Room** on flat ground; Oxygen Generator and a Battery Bank inside, Solar Panels outside
   touching the hull. The room pressurises (HUD: habitat air inside).
2. Use the Resource Detector on **ice**. Place a **Water Extractor** on the ground above it (ice within 4 blocks
   sideways or 8 below) touching your power. Right-click: water rises.
3. Place an **Atmospheric Processor** next to the extractor, under open sky, touching power. It takes the water and
   makes Fuel Canisters (or fills a Fuel Storage Tank placed next to it). Its screen explains anything missing (no sky,
   no water, no power, not on Mars).
4. **Fuel Cell Generator** with canisters keeps the grid alive at night or in storms.
5. **Hydroponic Tray** + right-click with a Water Canister (filled at the extractor); **Lab Bench**, **Equipment Rack**
   as furniture.

## H. Rover, charging and upgrades
1. Right-click the ground with the **Pathfinder Rover Kit**. Right-click the rover to get in.
2. Drive: **W/S** forward/back, **A/D** steer, **Space** brake, **E** vehicle screen (battery, headlights, recover,
   cargo), **Shift** to get out. Check first person forward/left/right/down/up and third person (F5): the cab does not
   block the view. The HUD panel shows battery %; it drains while you drive.
3. Place a **Vehicle Charging Pad** touching your powered grid (battery or solar) and park over it: the HUD says
   charging, and the grid's battery goes down by the same amount.
4. Place a **Garage Console** on a wall within 10 blocks of the parked rover. Right-click it → the rover's screen in
   garage mode: put **Cargo Rack** (27 slots), **Torque Motors** (climbs 1.5 blocks), **Floodlights**, **Scanner Mast**
   (pings ore while driving) or **Rover Battery Cell** in the upgrade slots.
5. **Recover**: if the rover is stuck, the Recover button moves it to the nearest free spot for 10 % battery.

## I. Exosuit
1. Right-click the ground with the **Strider Exosuit Kit**; right-click it to climb in.
2. **WASD** walks where you look, it steps up whole blocks, **Space** jumps. Mine anything: much faster, longer reach.
3. At the Garage Console fit the **Drill Arm** (mined blocks go straight into the exosuit's storage — open it with E)
   and **Jump Jets** (hold Space in the air to climb a cliff). Thermal Plating stops the heaters doubling power use at
   night; Storage Pods and the Exosuit Battery add storage and charge.

## J. Dust storm
Storms come on their own: the first about 10 minutes after your first landing, then every 25–45 minutes. Stay on
Mars (weather pauses with nobody there).
1. A banner **Dust storm in 90 s — find shelter** and a chime. 2. The storm: dust closes in, the sky dims, the wind
   howls, solar panels drop to a fifth (check a panel's status line), outdoor oxygen use rises by half, the rover is
   slower. 3. In the habitat, the rover, the exosuit, the shelter or the ship nothing changes. 4. When it clears you
   get the advancement **Weathered**.

## K. Packing a vehicle, Mars orbit station, refuelling and the way home
1. Park the rover near the Garage Console, get out, open the console → **Pack**. The rover becomes a **Packed
   Pathfinder Rover** crate (its battery, cargo and upgrades are inside; the rover is gone from the world).
2. Board the Kestrel, put the crate and an **Orbital Station Kit** in the hold. Navigation → the ring around Mars →
   **New station in Mars Orbit** → Launch (cheap: 288 fuel with the Efficient Engine). You dock at the new station
   above Mars (Mars fills the sky below).
3. Take the crate, right-click the deck: the same rover, same battery and cargo.
4. Refuel with canisters made on Mars (or from the inventory), Navigation → Earth Orbit → your Earth station's dock →
   Launch (1,472 with the Efficient Engine). Docked back home.

## L. Save and reload
Quit to title and reopen the world: the rover/exosuit (once each, same contents), beacons, the Mars habitat (still
pressurised), stations, research and the weather state are all as you left them.
