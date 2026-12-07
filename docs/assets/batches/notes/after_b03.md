**Where this batch stands.** Batches `b01_pilot_machines`, `b02_power_storage` and `b03_oxygen` (with their r2
revisions) are in the game. Keep these machines in the same family: the same palette ramps, panel language, detail
scale, lamp colours and quality of texture shading. Reuse the materials of those batches.

**The player's bar for every machine**: distinctive silhouettes; less reliance on rectangular outer casings; recesses
and exposed internals; detailed mechanical assemblies; pipes, cables, tanks and supports used well; intentional shading
and material definition; varied shapes, heights and proportions; integrated lit displays; functional animations that
show what the machine is doing. Machines need not fill their cube. Clean futuristic Minecraft look, original design.

**Lessons from batches 1–3 (please follow; each one cost a revision before):**
- Every cube needs at least one textured face; Minecraft rejects the whole model file otherwise.
- Block models rotate a cube only by 0, ±22.5 or ±45 degrees, around one axis. For parts repeated around a centre
  (blades, spokes), model **one** and write in `notes.md` how many copies and at what angles; the game draws them.
- No two cubes may share a face plane where they overlap (it flickers). End a part where the next one starts; give
  crossing parts different heights.
- Nothing may cover an animated part or a window meant to show internals. Delete cubes that can never be seen.
- Lit displays must be brighter than unlit ones: paint a readout (bars, lines) in the lit state.
- Gauges fill left to right as seen from the front, unless the brief says otherwise.
- Blockbench mirrors X in animations; give travel ranges in `notes.md` in **game-space block pixels** (0–16).
- Include `notes.md`: the pivot of every moving group, its travel range, and which machine state drives it.
- Keep under 64 cubes per block (128 hard limit); put collision boxes in a `collision` group.
