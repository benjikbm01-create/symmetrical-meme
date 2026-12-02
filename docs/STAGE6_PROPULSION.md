# Stage 6D part 2 — Propulsion, engine page, route plans

Workstream **Propulsion** (checkpoint 6D, brief §41–42, §50–54, §57). ✅ = implemented and tested, 🛠 = planned.
Code: `com.starhaven.propulsion` (common), `com.starhaven.client.propulsion` (client); data/text
`tools/data/generate_stage6_propulsion_data.py`; art `tools/art/generate_textures_stage6_propulsion.py`
(`docs/art/contact_sheet_stage6_propulsion.png`); tests `PropulsionGameTests`, screenshots `PropulsionShots`.

## 1. The model ✅
A journey has a **phase** (climb out and approach) and a **cruise** (deep space). Hops inside a planetary system are
all phase; between planets 40 s of phase plus a cruise of 200 s × Δau^0.55; between stars all cruise
(20 min × (ly/40)^0.45, unchanged from 6A). Each part runs on the **best installed engine that works there**;
engines never multiply (`Propulsion.phaseFactor`, `cruiseFactor`, `cruiseEngine`). `Travel.ticks(from, to, stats)` and
`ShipStats.fuelCost` delegate to `Propulsion`, so shuttles, the Wayfarer and the Odyssey all use the same rules, and
the server's `travel.time_percent` stays a plain factor on top.

Changed standard times (documented in DECISIONS 58): interplanetary time used the log of the distance ratio, so
Mars → Mercury (169 M km) took longer than Mars → Jupiter (550 M km). It now grows with the distance the navigation
computer shows. Mars (3 min) and Jupiter (8 min) are kept; Saturn 10 m 27 s → 11 m 29 s, Earth → Mercury 5 m 8 s →
3 m 12 s, Earth → Venus 2 m 38 s → 2 m 19 s. Fuel is unchanged. GameTest `durationsGrowWithDistance` checks, for every
origin and all 16 engine sets, that no nearer place takes longer than a farther one (65,584 pairs).

## 2. Engines ✅

| engine (id) | time | fuel | cost of running it | ships | research / materials |
|---|---|---|---|---|---|
| Chemical (no module) | standard | standard | nothing, no slot | all | — |
| Efficient Engine (`upgrade_efficient_engine`, Stage 2) | — | ×0.8 every journey | a slot | all | unchanged |
| Deep-Space Drive (`upgrade_deep_space_drive`, Stage 4) | ×0.75 between planets | ×0.75 between planets | needed for Jupiter/Saturn | all | unchanged |
| Ion Drive (`upgrade_ion_drive`, Stage 5) | ×0.55 every part of every journey in a system; ×0.8 between stars | — | nothing | all | unchanged |
| **Fusion Drive** (`upgrade_fusion_drive`, new) | cruise between planets ×0.35 (phase unchanged) | +250 ignition × ship fuel factor per journey between planets | containment **100 E/s** of cruise (Odyssey **400 E/s**) from the battery at departure; the Condor pays it as fuel (1 per 200 E) | Wayfarer, Condor, Odyssey | Halcyon Survey; 4 Rhenium Ingot, 2 Abyssal Nodule, 4 Superconductor, 2 Energy Cell, 1 Rocket Engine, 4 Circuit Board |
| Interstellar Drive (`upgrade_interstellar_drive`, Stage 5) | makes the jump between stars | ×0.4 between stars | — | vessels | unchanged |
| **Fold Drive Mk II** (`upgrade_fold_drive`, new; the advanced interstellar drive) | between stars ×0.65 | ×0.3 between stars | fold charge **600 E/ly** (Odyssey **3,000 E/ly**) from the battery | vessels | Zephyrian Aerology; 1 Interstellar Drive (rebuilt), 6 Windglass Shard, 4 Aether Crystal, 6 Superconductor, 4 Energy Cell, 4 Photonic Crystal |

**No engine is best everywhere.** Inside a planetary system (and among another star's worlds) the fusion torch is never
lit and the fold drive does nothing: the Ion Drive is the quick engine there, the Efficient Engine the frugal one.
Between nearby planets the Ion Drive is almost as quick as fusion (Mars: 1 m 39 s vs 1 m 29 s) and costs nothing to
run; fusion pays off on long hauls (Saturn 6 m 19 s on ion, 4 m 27 s on fusion) for ignition fuel and a battery
charge. The Mk II is the fastest and most frugal between stars but needs a charged battery (a Wayfarer reaches 100 ly
per full battery, 150 ly with a Battery Pack). Every existing module keeps exactly its Stage 2–5 effect on every class
(GameTest `existingEnginesKeepTheirEffects`, 40,480 class × module set × route combinations: fuel identical, time
factor identical) — no existing ship changes.

**Energy is moved, never made.** The charge leaves the battery when the journey starts (`Vessels.launch`,
`Odysseys.launch`; shuttles pay fuel). A vessel without enough charge is refused with the amount it needs and how to
get it (`propulsion.starhaven.needs_energy`): a powered docking port, the Wayfarer's engineering generator (50 fuel →
10,000 E) or the Odyssey's reactor. For the Wayfarer the check includes the journey's life support. The Odyssey's
departure check adds the charge to its life-support energy.

**No circularity.** The Fusion Drive needs Halcyon (reached with the Stage 5 drive). The Mk II rebuilds an
Interstellar Drive with Zephyrian windglass, so Elysian must be charted (observatory) and reached with the standard
drive first. **Hook for Obsidian**: `PropulsionRecipes.registerThermalLining(id, material, count, research)` adds a
second Fusion Drive blueprint in which Infernum's thermal material replaces the rhenium; an improved fusion *variant*
would be a new upgrade id appended to `Upgrade` (never a change to this one).

## 3. Balance table (real numbers) ✅
Times with standard engines and each engine (any class; times do not depend on the hull), from the GameTest log
`[propulsion-table]` at `travel.time_percent` 100:

| leg | chemical | efficient | deep | ion (+Interstellar Drive) | fusion | fusion+ion | interstellar | fold |
|---|---|---|---|---|---|---|---|---|
| earth → earth_orbit | 0:20 | 0:20 | 0:20 | 0:11 | 0:20 | 0:11 | 0:20 | 0:20 |
| earth_orbit → lunar_orbit | 1:00 | 1:00 | 1:00 | 0:33 | 1:00 | 0:33 | 1:00 | 1:00 |
| jupiter_orbit → europa | 0:45 | 0:45 | 0:45 | 0:25 | 0:45 | 0:25 | 0:45 | 0:45 |
| earth_orbit → venus | 2:19 | 2:19 | 1:45 | 1:17 | 1:15 | 0:57 | 2:19 | 2:19 |
| earth_orbit → mars_orbit | 3:00 | 3:00 | 2:15 | 1:39 | 1:29 | 1:11 | 3:00 | 3:00 |
| earth_orbit → asteroid_belt | 5:08 | 5:08 | 3:51 | 2:49 | 2:14 | 1:56 | 5:08 | 5:08 |
| earth_orbit → jupiter_orbit | 8:00 | 8:00 | 6:00 | 4:24 | 3:14 | 2:56 | 8:00 | 8:00 |
| earth_orbit → saturn_orbit | 11:29 | 11:29 | 8:37 | 6:19 | 4:27 | 4:09 | 11:29 | 11:29 |
| mercury → saturn_orbit | 11:54 | 11:54 | 8:56 | 6:33 | 4:36 | 4:18 | 11:54 | 11:54 |
| halcyon_orbit → viridia | 0:45 | 0:45 | 0:45 | 0:25 | 0:45 | 0:25 | 0:45 | 0:45 |
| earth_orbit → halcyon_orbit | 20:00 | 20:00 | 20:00 | 16:00 | 20:00 | 16:00 | 20:00 | 13:00 |
| halcyon_orbit → elysian_orbit | 21:43 | 21:43 | 21:43 | 17:23 | 21:43 | 17:23 | 21:43 | 14:07 |
| earth_orbit → elysian_orbit | 28:04 | 28:04 | 28:04 | 22:27 | 28:04 | 22:27 | 28:04 | 18:14 |

Fuel (and battery charge, "+n E") per class for the same legs (— = the module does not fit that class; the "ion" column carries an Interstellar Drive too where it fits, so its star crossings show the drive's fuel). Times above are the transit itself; a shuttle's ascent and descent add about 12 s, the Odyssey's departure and arrival burns 12 s.

**skylark (capacity 1000, battery 0)**

| leg | chemical | efficient | deep | ion | fusion | fusion+ion | interstellar | fold |
|---|---|---|---|---|---|---|---|---|
| earth → earth_orbit | 400 | 320 | 400 | — | — | — | — | — |
| earth_orbit → lunar_orbit | 250 | 200 | 250 | — | — | — | — | — |
| jupiter_orbit → europa | 250 | 200 | 250 | — | — | — | — | — |
| earth_orbit → venus | 1504 | 1204 | 1128 | — | — | — | — | — |
| earth_orbit → mars_orbit | 2700 | 2160 | 2025 | — | — | — | — | — |
| earth_orbit → asteroid_belt | 2607 | 2086 | 1956 | — | — | — | — | — |
| earth_orbit → jupiter_orbit | 3832 | 3066 | 2874 | — | — | — | — | — |
| earth_orbit → saturn_orbit | 4977 | 3982 | 3733 | — | — | — | — | — |
| mercury → saturn_orbit | 7067 | 5654 | 5301 | — | — | — | — | — |
| halcyon_orbit → viridia | 270 | 216 | 270 | — | — | — | — | — |
| earth_orbit → halcyon_orbit | 2400 | 1920 | 2400 | — | — | — | — | — |
| halcyon_orbit → elysian_orbit | 2631 | 2105 | 2631 | — | — | — | — | — |
| earth_orbit → elysian_orbit | 3497 | 2798 | 3497 | — | — | — | — | — |

**kestrel (capacity 2400, battery 0)**

| leg | chemical | efficient | deep | ion | fusion | fusion+ion | interstellar | fold |
|---|---|---|---|---|---|---|---|---|
| earth → earth_orbit | 320 | 256 | 320 | — | — | — | — | — |
| earth_orbit → lunar_orbit | 200 | 160 | 200 | — | — | — | — | — |
| jupiter_orbit → europa | 200 | 160 | 200 | — | — | — | — | — |
| earth_orbit → venus | 1204 | 963 | 903 | — | — | — | — | — |
| earth_orbit → mars_orbit | 2160 | 1728 | 1620 | — | — | — | — | — |
| earth_orbit → asteroid_belt | 2086 | 1669 | 1565 | — | — | — | — | — |
| earth_orbit → jupiter_orbit | 3066 | 2453 | 2300 | — | — | — | — | — |
| earth_orbit → saturn_orbit | 3982 | 3186 | 2987 | — | — | — | — | — |
| mercury → saturn_orbit | 5654 | 4523 | 4241 | — | — | — | — | — |
| halcyon_orbit → viridia | 216 | 173 | 216 | — | — | — | — | — |
| earth_orbit → halcyon_orbit | 1920 | 1536 | 1920 | — | — | — | — | — |
| halcyon_orbit → elysian_orbit | 2105 | 1684 | 2105 | — | — | — | — | — |
| earth_orbit → elysian_orbit | 2798 | 2239 | 2798 | — | — | — | — | — |

**wayfarer (capacity 6000, battery 60000)**

| leg | chemical | efficient | deep | ion | fusion | fusion+ion | interstellar | fold |
|---|---|---|---|---|---|---|---|---|
| earth → earth_orbit | 640 | 512 | 640 | 640 | 640 | 640 | 640 | 640 |
| earth_orbit → lunar_orbit | 400 | 320 | 400 | 400 | 400 | 400 | 400 | 400 |
| jupiter_orbit → europa | 400 | 320 | 400 | 400 | 400 | 400 | 400 | 400 |
| earth_orbit → venus | 2407 | 1926 | 1805 | 2407 | 2807 +3475 E | 2807 +3475 E | 2407 | 2407 |
| earth_orbit → mars_orbit | 4320 | 3456 | 3240 | 4320 | 4720 +4886 E | 4720 +4886 E | 4320 | 4320 |
| earth_orbit → asteroid_belt | 4172 | 3337 | 3129 | 4172 | 4572 +9373 E | 4572 +9373 E | 4172 | 4172 |
| earth_orbit → jupiter_orbit | 6132 | 4905 | 4599 | 6132 | 6532 +15412 E | 6532 +15412 E | 6132 | 6132 |
| earth_orbit → saturn_orbit | 7964 | 6371 | 5973 | 7964 | 8364 +22713 E | 8364 +22713 E | 7964 | 7964 |
| mercury → saturn_orbit | 11308 | 9046 | 8481 | 11308 | 11708 +23595 E | 11708 +23595 E | 11308 | 11308 |
| halcyon_orbit → viridia | 432 | 346 | 432 | 432 | 432 | 432 | 432 | 432 |
| earth_orbit → halcyon_orbit | 3840 | 3072 | 3840 | 1536 | 3840 | 3840 | 1536 | 1152 +23999 E |
| halcyon_orbit → elysian_orbit | 4210 | 3368 | 4210 | 1684 | 4210 | 4210 | 1684 | 1263 +28836 E |
| earth_orbit → elysian_orbit | 5596 | 4477 | 5596 | 2239 | 5596 | 5596 | 2239 | 1679 +50940 E |

**condor (capacity 3200, battery 0)**

| leg | chemical | efficient | deep | ion | fusion | fusion+ion | interstellar | fold |
|---|---|---|---|---|---|---|---|---|
| earth → earth_orbit | 500 | 400 | 500 | — | 500 | 500 | — | — |
| earth_orbit → lunar_orbit | 313 | 250 | 313 | — | 313 | 313 | — | — |
| jupiter_orbit → europa | 313 | 250 | 313 | — | 313 | 313 | — | — |
| earth_orbit → venus | 1880 | 1504 | 1410 | — | 2211 | 2211 | — | — |
| earth_orbit → mars_orbit | 3375 | 2700 | 2532 | — | 3713 | 3713 | — | — |
| earth_orbit → asteroid_belt | 3259 | 2607 | 2445 | — | 3619 | 3619 | — | — |
| earth_orbit → jupiter_orbit | 4790 | 3832 | 3593 | — | 5181 | 5181 | — | — |
| earth_orbit → saturn_orbit | 6222 | 4977 | 4666 | — | 6649 | 6649 | — | — |
| mercury → saturn_orbit | 8834 | 7067 | 6626 | — | 9265 | 9265 | — | — |
| halcyon_orbit → viridia | 338 | 270 | 338 | — | 338 | 338 | — | — |
| earth_orbit → halcyon_orbit | 3000 | 2400 | 3000 | — | 3000 | 3000 | — | — |
| halcyon_orbit → elysian_orbit | 3289 | 2631 | 3289 | — | 3289 | 3289 | — | — |
| earth_orbit → elysian_orbit | 4372 | 3497 | 4372 | — | 4372 | 4372 | — | — |

**odyssey (capacity 30000, battery 500000)**

| leg | chemical | efficient | deep | ion | fusion | fusion+ion | interstellar | fold |
|---|---|---|---|---|---|---|---|---|
| earth → earth_orbit | 1200 | 960 | 1200 | 1200 | 1200 | 1200 | 1200 | 1200 |
| earth_orbit → lunar_orbit | 750 | 600 | 750 | 750 | 750 | 750 | 750 | 750 |
| jupiter_orbit → europa | 750 | 600 | 750 | 750 | 750 | 750 | 750 | 750 |
| earth_orbit → venus | 4512 | 3610 | 3384 | 4512 | 5262 +13902 E | 5262 +13902 E | 4512 | 4512 |
| earth_orbit → mars_orbit | 8100 | 6480 | 6075 | 8100 | 8850 +19544 E | 8850 +19544 E | 8100 | 8100 |
| earth_orbit → asteroid_belt | 7821 | 6257 | 5866 | 7821 | 8571 +37492 E | 8571 +37492 E | 7821 | 7821 |
| earth_orbit → jupiter_orbit | 11496 | 9197 | 8622 | 11496 | 12246 +61649 E | 12246 +61649 E | 11496 | 11496 |
| earth_orbit → saturn_orbit | 14931 | 11945 | 11199 | 14931 | 15681 +90853 E | 15681 +90853 E | 14931 | 14931 |
| mercury → saturn_orbit | 21201 | 16961 | 15901 | 21201 | 21951 +94381 E | 21951 +94381 E | 21201 | 21201 |
| halcyon_orbit → viridia | 810 | 648 | 810 | 810 | 810 | 810 | 810 | 810 |
| earth_orbit → halcyon_orbit | 7200 | 5760 | 7200 | 2880 | 7200 | 7200 | 2880 | 2160 +119997 E |
| halcyon_orbit → elysian_orbit | 7893 | 6315 | 7893 | 3158 | 7893 | 7893 | 3158 | 2368 +144178 E |
| earth_orbit → elysian_orbit | 10491 | 8393 | 10491 | 4197 | 10491 | 10491 | 4197 | 3148 +254700 E |

## 4. Engine page ✅
- **Shipyard Console → Engines tab** (new third tab): left, "This ship (fitted)" and every engine (green installed,
  cyan carried, grey not carried, orange does not fit); right, the selected sheet: type, speed, fuel, energy (with this
  class's numbers), range on full tanks (farthest place from Earth orbit; light years between stars on fuel and, for
  the Mk II, on a full battery), which ships take it, best for / not for, and example journeys computed with the real
  `Travel.ticks` and fuel rules ("Earth Orbit → Mars Orbit: 1 m 29 s (−50 %) · 4,720 fuel · 4,886 E"). Wrapped and
  scrollable; GUI scales 2 and 3.
- **Odyssey → Engines page** (fifth tab): the same lines for the flagship (shortened lines show in full on hover).

## 5. Route planner (galaxy map planning mode) ✅
- Opened by **Galaxy…** in Navigation (shuttle cockpit, Wayfarer helm) and on the Odyssey's bridge; the PDA's
  galaxy map stays the plain map.
- Route lines from here to each charted star carry **this ship's** crossing time and fuel (orange when it cannot go,
  with the reason in the tooltip and side panel).
- **Places** tab: the selected star's places with this ship's time/fuel (or why not) from here, **+** (add a stop) and
  **Go** (back to Navigation with that place selected; on the Odyssey: plotted on the bridge).
- **Plan** tab: up to 5 stops. Each leg: time, fuel, drive charge and engine, fuel left on arrival, refuelling at the
  stop (pads whose tanks were last seen with fuel, and places that make fuel: Earth refinery/coal, Moon refinery/ice,
  Titan and Neridia methane), dangers (hazards, dust storms, no air, vacuum), problems (route requirements, range,
  battery, no pad in an orbit); if a leg is short of fuel and the previous stop has fuel, it says "refuel there first"
  and assumes full tanks; the way back from the last stop to the start; totals. "Go: leg 1", "Undo", "Clear".
- The plan is **advisory** (per player, kept while the server runs, not saved): nothing launches by itself.
- Server side: `PlanNet` (one request/answer packet, the ship checked like the panels: seated/near a shuttle, aboard
  a vessel), `RoutePlan` (evaluation). The bridge lists the plan with a Plot button per leg.

## 6. Text, art, guidance ✅
Lang (129 keys) and the PDA chapter **Propulsion** (engines compared in a table; inserted after "The galaxy");
the Odyssey's "Engine upgrades" chapter updated. Hints `route_plan`, `fusion_journey`, `fold_journey`. Advancement
**Star in a Bottle** (`first_fusion_journey`): the first journey on a lit fusion torch (any class).

## 7. Tests
See TESTING.md "Stage 6D part 2 — Propulsion". 🛠 Not done: a self-test phase that flies a real fusion journey end to
end on a dedicated server (the GameTest launches a real Wayfarer journey and checks fuel and charge; the journey itself
is the unchanged Stage 5 code).
