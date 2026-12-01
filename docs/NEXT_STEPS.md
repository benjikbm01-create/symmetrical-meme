# Next steps

Stage 3.5 (visual overhaul of Stage 3) is a playable development build. Stage 4 has not been started; nothing below
is in the game (🛠).

## Polish of what exists (recommended first)
- A person playing Stage 3 end to end: how long the trip to Mars takes to prepare, fuel costs, storm frequency,
  rover/exosuit battery life, whether the compass and the PDA map are enough to find the way back to base.
- Driving feel on a real client with latency (vehicles are client-driven like boats; tested on one machine only).
- Every screen at GUI scales 1–4 (automated screenshots use one scale).
- Vacuum audio muffling; Mars sounds are not thinner than Earth's.
- Martian days are as long as Earth days (one shared clock).
- The Vehicle Bay habitat module was dropped (DECISIONS 31); revisit only if players want an enclosed garage.

- Iris with a shader pack: our sky is drawn by Fabric's sky-renderer hook; shader packs that replace the sky may hide
  it. Tested only without a shader pack.
- The Overworld still has the vanilla sky (a profile could restyle it, e.g. a visible Moon sphere).
- Mars terrain of a Stage 3 world: chunks generated before 3.5 keep the old shape (seams at the border).

## Stage 4 candidates (🛠, only when asked)
- A further destination (asteroid belt or Jovian moons) with its own resource and fuel source.
- Deeper Martian science (buried lab chains, sample analysis that unlocks planet-specific equipment).
- Food for long expeditions, greenhouse yields tied to life support.
- Larger station rings, transfer tubes between modules.
