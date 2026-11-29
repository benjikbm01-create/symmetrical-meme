# Starbound Frontier — master design

*Provisional name.* A singleplayer-first space-survival and engineering expansion for Minecraft Java 1.21.1 (Fabric),
built as an addon to **Ad Astra**.

## Vision

Start in an ordinary Overworld, industrialise, refine fuel, build a first spacecraft and leave Earth. Over time build
planetary bases, orbital stations, fuel infrastructure, factories and laboratories, and personally carry resources
between them. An endless sandbox: no story, boss or ending.

The core problem being solved: in most space mods you visit a planet once, mine its ore, build the next rocket and never
return. Here **every body stays useful** because of unique materials, environmental process advantages and recurring
demand (fuel, maintenance, consumables), and because **gravity wells make logistics matter**.

## Three pillars

| Pillar | Role | Must not |
|---|---|---|
| **Spacecraft** | transport, exploration, temporary shelter, storage, survival | replace bases or stations (no industry aboard) |
| **Planetary bases** | production, mining, refining, agriculture, research, manufacturing | be identical on every planet |
| **Space stations** | refuelling, assembly, docking, orbital research/manufacturing, repairs | be decorative |

## Hard exclusions (by design)

No NPC crew or companions; no automated interplanetary cargo; no remote base management; no production while a base is
unloaded (progress and inventories pause and persist); no universe-wide chunk loading; no free piloting; no seamless
landings; no orbital-mechanics simulation; no spherical planets; no mandatory story/quests; no large-scale space combat;
no complex alien civilisations; nothing that requires multiplayer.

## Core loops

1. **Plan a journey** → Navigation Computer shows Δv legs, fuel, remaining fuel, return feasibility, known depots.
2. **Fuel it** → produce fuel (oil refinery, cryo freezer) and stock depots where you will need them.
3. **Fly** → destination-based travel with a short travel state; land or dock.
4. **Exploit the destination** → its unique materials and process advantage.
5. **Invest** → depots, stations, shipyards, base machinery; refit spacecraft for the next goal.

## Systems overview

| System | Stage 1 | Later |
|---|---|---|
| Planets, dimensions, oxygen, temperature, gravity, energy, pipes, machines | Ad Astra (reused) | extended via Ad Astra APIs/events |
| Δv fuel & range model | ✅ | heat shields / radiation shielding as environmental ratings |
| Navigation Computer | ✅ list + system map + detail readout | richer system map, telescope-revealed destinations |
| Flight plans, travel state, arrival | ✅ | cinematic transitions, walking around interiors during travel |
| Spacecraft components | ✅ 5 components, engine + 4 bays | data-driven, wear/maintenance, more categories |
| Refuelling infrastructure | ✅ Fuel Depot + known-supply registry | refuelling ports, landing facilities, emergency reserves |
| Orbital facility | ✅ Shipyard Console (orbital assembly) | docking bays, labs, telescopes, zero-g manufacturing |
| Recovery | ✅ Emergency Recovery Beacon | distress salvage missions |
| Walkable interiors | — | persistent interior dimension (see SPACECRAFT_DESIGN) |
| Handbook | lang tooltips + docs | in-game handbook covering every system |
| New systems/planets | — | small number of hand-crafted, colourful destinations |

## Art direction

- **Readable silhouettes first.** Each component has a unique outline (bell nozzle, three-nozzle booster, capsule tank,
  spherical cryotank, open lattice, beacon with dome and antenna). No palette swaps.
- **Material language.** Steel = cool blue-grey; hazard orange = fuel; cryo blue + frost = cryogenics; desh = warm
  copper-orange (Moon); ostrum = muted mauve (Mars); calorite = red (Venus). Players can read a part's origin planet from
  its colours.
- **Lighting.** Top-left key light, 5-step ramps (outline/dark/mid/light/highlight), darker bottom-right outlines.
- **Emissives sparingly.** Cyan = information, amber = warning/cost, green/red = go/no-go, in both textures and UI.
- **Interfaces.** One theme (`UiTheme`): dark instrument panels, steel bezels, inset displays.
- **Process.** All textures are produced by `tools/art/generate_textures.py` and reviewed on a contact sheet
  (`docs/art/contact_sheet.png`) before more assets are made. Stage 1 deliberately has only 14 textures.

## Balance principles

- Fuel is always significant; better engines improve range but never make fuel irrelevant.
- Most interplanetary round trips need at least one refuelling stop or a station departure.
- Light old hulls stay optimal for short hops; heavy hulls for long or heavy hauls.
- Emergency recovery always exists but costs the spacecraft's presence (you must go back for it).
