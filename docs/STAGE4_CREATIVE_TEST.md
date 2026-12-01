# Stage 4 — Creative-mode test guide

A route through everything Stage 4 adds, for a tester in a **Creative** world. Creative skips item costs (kits and
upgrades are in the Starhaven tab, the Fabricator builds for free) and switches off oxygen, cold, heat, pressure and
radiation — parts marked **(Survival)** switch to Survival to feel them. Research is still needed for blueprints and
routes; the samples are in the creative tab too (or come from each destination's abandoned site).

Vanilla commands used only to save time: `/gamemode`, `/time`, optionally `/give`. None is needed in play.

## A. Setup
1. Install Minecraft 1.21.1, Fabric Loader, Fabric API 0.116.x and `release/starhaven-0.4.0-stage4.jar`.
2. New world → Creative, Allow Commands on. Starhaven tab: wear the Spacesuit (4 pieces); take two High-Capacity
   Oxygen Tanks (the tab has an empty and a full one of each), a Kestrel-capable setup (Orbital Station Kit, Docking
   Port, Shipyard Console) and the Stage 4 items listed in each part below.

## B. Finite oxygen (Survival for the checks)
1. `/gamemode survival`. The HUD shows your suit: **O₂ 5:00** (basic suit). Fit the **Oxygen Reserve** module (right-
   click it while wearing the chestplate) → 10:00; **Advanced Life Support** → 20:00.
2. A crafted tank is empty (tooltip: 0 / 300 O₂). Place an **Oxygen Generator**, a **Battery** (or solar panels)
   touching it, put the tank in its lower slot: on Earth it compresses the air (screen: "Earth air intake"); the tank
   fills at about 30 O₂/s. Switch it off with the **Running/Stopped** button; take the battery away → "No power".
3. Build a habitat room (Habitat Builder). Inside: generator, **Oxygen Storage Tank**, **Oxygen Distributor**, all
   touching each other or the hull, plus power. The room is a vacuum until the distributor runs (HUD: habitat air
   with a %). Right-click the distributor: air, people inside, network O₂ and how long it lasts.
4. Place a **Suit Refill Station** on the same network; right-click it: the message shows exactly what moved, and the
   storage tank's gauge drops by the same amount.
5. On the Moon (or any airless place) the generator needs water: put **Ice Crystals**, a **Water Canister** or a water
   bucket in its water slot, or place it touching a **Water Extractor**.
6. Spacecraft: a new Skylark's cabin air is empty. Right-click the ship with a full tank to pour it in (message shows
   cabin air). Seated, the HUD shows **Ship air · m:ss** above your suit bar; your suit tops up from the ship. A
   Docking Port on a station's hull fills a docked ship from the station's oxygen network. Docks take what the
   network has before suits do: a new ship's 3,600 O₂ cabin keeps one generator (20 O₂/s) busy for three minutes,
   so a station that fills ships wants two or three generators or a storage tank.
7. Rover/exosuit: same — pour a tank in, or park on a **Vehicle Charging Pad** connected to an oxygen network.
8. Emergencies: **Oxygen Candle** (+90 O₂, one use), an **Emergency Shelter Pack** (charge it at a refill station first).

## C. Routes and upgrades
1. In a Kestrel at a station, open **Navigation…** → **Solar system** (top right of the map). Every place has a coloured
   dot: green = a route is open now, orange = something is missing (the right panel says what), cyan = visited.
2. Fit upgrades at a Shipyard Console and watch the reasons change: **Thermal Shielding** (Mercury, Venus), **Pressure
   Hull** + **Heat Shield** (Venus surface), **Deep-Space Drive** (Jupiter, Saturn; −25 % fuel between planets),
   **Radiation Shielding** (the Jupiter system), **Fuel Pod** for range. Three slots: choose per journey.
3. Fuel: Mars orbit → asteroid belt is within a Kestrel's tanks; Jupiter and Saturn are reached by staging through the
   belt or Jupiter orbit. Moons are short hops from their giant's orbit.

## D. The destinations
For each: land (new station for the two orbits — carry an Orbital Station Kit), look around, check the sky at day and
night (`/time set 1000`, `6000`, `13000`, `18000`), open the PDA Planets tab, find the abandoned site (100–160 blocks
from the dimension's origin; the arrival hint names it) and right-click its terminal for the research sample.
1. **Mercury** — charcoal crater fields, bright blue-white hollows, long cliffs, shadowed valleys with ice; a huge Sun.
   (Survival) oxygen use doubles without Thermal Lining; solar panels show 450 %. Site: Helios survey bunker.
2. **Venus** — amber overcast, thick haze, folded tessera highlands, glowing lava fissures, sulfur. (Survival) without
   the **Pressure Layer** suit module the pressure hurts and the acid wears the suit. A habitat module crushes unless
   fitted with **Habitat Pressure Plating** (right-click its hull). Site: a crashed lander.
3. **Asteroid belt** — floating rocks of carbon, nickel-iron and ice; near-zero gravity. Place an **Asteroid Drill** on
   nickel-iron with power: raw iridium (or iron) every 10–20 s. Site: a prospector's camp.
4. **Jupiter orbit** — Jupiter enormous below, Io and Europa crossing. (Survival) radiation builds twice as fast on a
   spacewalk; line station modules with **Habitat Radiation Lining**. Site: a derelict research station.
5. **Europa** — cream ice plains, red-brown ridges, chaos terrain, Jupiter overhead. Find a crack or an ice cave and go
   down: the ocean lies ~40 blocks under the surface, the sea floor ~30 below that, with glowing vents. Site: a flooded
   lab on the sea floor (next to vents).
6. **Saturn orbit** — the rings below, ring-ice debris further down. Site: a survey buoy.
7. **Titan** — orange haze, dark dunes, methane lakes (you wade slowly). A **Methane Harvester** on a lake shore makes
   Fuel Canisters. Site: a methane rig.
8. **Enceladus** — blinding white, blue tiger stripes; geysers erupt every 20 s. Site: a plume observatory.

## E. Europa's ocean and the Selkie Submersible
1. Research **Pressure Engineering** (Venus sample) → **Selkie Submersible Kit**. Place it in water deep enough to
   float; right-click to board.
2. W/S go where you look (up and down too), A/D slide, Space rises. E opens its screen (lights, battery, air, cargo).
   Headlights give night vision; **Sub Floodlights** clear underwater sight. The plain hull stops at y 16 on Europa
   ("rated depth"); the **Sub Pressure Hull** removes the limit. **Sub Sonar** pings vents, sites and ore.
3. Underwater habitat: build modules on the sea floor (the builder clears the water), fit **Habitat Pressure Plating**
   to each, add a distributor and generator. The airlock pumps out flood water when it cycles. A Charging Pad on the
   habitat's oxygen network charges the sub and fills its air.
4. Pack the sub at a Garage Console like the rover (its battery, air, cargo and upgrades go in the crate).

## F. Habitat specialisation
On hot or frozen worlds (Mercury, Venus, Europa, Titan, Enceladus) an uninsulated habitat uses twice the air: fit
**Habitat Insulation**. The distributor's status line shows the effect on how long the air lasts.

## G. Save, quit and reload
Everything keeps: ship and vehicle air, storage tank contents (also in broken-tank items), generator buffers and water,
habitat plating, stations in the new orbits, the sub's state.
