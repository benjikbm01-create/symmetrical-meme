**What this batch is.** The five machines below are the *pilot*: the player has already seen a first remodel of each
in game (pilot v1, built by our generator) and judged it. Your models replace those. They set the look of every other
machine in Starhaven, so the other technology blocks wait until these five are right. The pilot v1 files are in
`reference/assets/...` (models, texture pages, blockstates) and the in-game screenshots the player looked at are in
`reference/attached/` (`*_day_on_front.jpg`, `*_dark_front.jpg`, `overview_day.jpg`, `contact_sheet.jpg`). Where a
spec row mentions "v2" or "the branch", that is an internal rework of ours you cannot see; read it as a hint of the
direction, not as something to match.

**The player's feedback on pilot v1 (verbatim, 2026-12-06).**

> The five representative machine models are a noticeable improvement, but I think we can push their quality further
> before remodeling the remaining machines.
> The fusion reactor is the strongest example. Its exposed components, structural frame and visible core give it a
> recognizable identity.
> However, some other machines still look like generic cubes with additional mechanical details attached.
> I want you to push the art direction further:
>
> * More distinctive silhouettes.
> * Less reliance on rectangular outer casings.
> * More recessed areas and exposed internal components.
> * More detailed mechanical assemblies.
> * Better use of pipes, cables, tanks and structural supports.
> * More intentional texture shading and material definition.
> * Greater variation in machine shapes, heights and proportions.
> * More recognizable manufacturing chambers.
> * Better integrated illuminated displays.
> * Functional animations that communicate what each machine is doing.
>
> Do not restrict every machine to filling an entire one-block cube. Use negative space, narrower bodies, raised
> platforms, angled components and larger multiblock designs where appropriate.
> Maintain Starhaven's clean futuristic Minecraft aesthetic.
> I want the models to compete with the visual quality of Create and Immersive Engineering, while maintaining an
> original science-fiction identity.
> Improve these five representative machines before proceeding with the remaining technology blocks.

**What that means for each machine** (details in each asset's section below).

| Machine | Verdict on pilot v1 | What your model must do |
|---|---|---|
| `starhaven:fusion_reactor` (2×2×2) | the best one — keep its identity | Keep the exposed magnet torus, the structural crown frame and the visible glowing core column; add depth (inner and outer rings, cryostat ribs, coolant manifolds ending in flanges, cable trays, a walkway grating) and the two counter-rotating confinement rings. It is the style reference for every other machine. |
| `starhaven:wind_turbine` (1×3×1) | a good start, still plain | Tapered or lattice mast with flange joints, a sculpted nacelle with an exposed gearbox/generator section and a cooling grille, a spinner nose, twisted blades (white with orange tips) inside the clearance radius. |
| `starhaven:battery_bank` (1 block) | "a cube with details" | A rack, not a box: four tall cells with visible gaps between them, a graphite frame, copper bus bars, a cable tray, a lit front panel; the charge level readable from 6–8 blocks. Banks stand in rows: make two side by side look intentional. |
| `starhaven:oxygen_generator` (1 block) | "a cube with details" | Apparatus, not cabinet: a tall glass electrolysis cell with visible water and bubbles, a separate gas receiver tank, a compressor fan behind a guard, colour-coded pipework (water-blue, O₂-blue) that visibly runs cell → receiver → outlet. |
| `starhaven:fabricator` (1 block) | needs a "recognisable manufacturing chamber" | A maker bench with an enclosed, lit print chamber (glass sides), the gantry and tool head inside it, a material spool, still readable as a workstation the player stands at. |

**Quality bar.** Mechanical density and readability at the level the player names (Create, Immersive Engineering) —
but **original**: do not copy, trace or imitate any part, texture or recognisable design of another mod. Starhaven's
look: clean white enamel panels, graphite mechanics, teal/orange/copper accents, lit cyan and green displays,
hand-placed 16 px-per-block pixel art (no noise, no photo textures). Use the palette ramps of TECHNICAL_STANDARDS §4.

**Practical points that are easy to miss.**
- Not every machine fills its cube: use negative space, raised platforms, narrower bodies (TECHNICAL_STANDARDS §5).
  The `collision` group then follows the real silhouette (1–8 coarse boxes; per cell for the multi-blocks).
- The multi-blocks are modelled **whole**, in one frame (fusion reactor 0…32 px on every axis, wind turbine 0…48 px
  up); we slice them per cell. `fusion_reactor_part` and `wind_turbine_part` need no files of their own.
- Every lit part has an unlit twin for the "off" state (TECHNICAL_STANDARDS §8); the screenshots of v1 show both.
- Moving parts (rings, fan, rotor, gantry, pulse) are separate top-level groups with their pivots exactly where the
  spec says, and their animations are named as in each "Animation and visual states" table.
- Send `<id>_preview.png` for each machine (3/4 front and 3/4 back, off and running). We take the in-game screenshots
  ourselves, large and one per view, including inside furnished habitats, as the player asked.
