# Starbound Frontier (provisional name)

A space-survival and engineering expansion for **Ad Astra** on Minecraft Java **1.21.1** (Fabric, Java 21):
delta-v based fuel and range, a Navigation Computer, refuelling infrastructure, modular spacecraft components and
orbital shipyards. Stage 1 prototype; see `docs/PROGRESS.md`.

## Install (singleplayer)

1. Fabric Loader **0.16+** (built and tested with 0.19.2) for Minecraft **1.21.1**.
2. Put these in `mods/` (all Fabric, 1.21.1):
   - Fabric API (tested 0.116.18+1.21.1)
   - Ad Astra **1.16.26**
   - Resourceful Lib 3.0.12, Resourceful Config 3.0.11, Common Storage Lib 0.0.10 (Ad Astra's requirements)
   - `starbound-frontier-0.1.0-stage1.jar` (from `build/libs/`)
3. Create a new world (Minecraft will warn about experimental settings because of Ad Astra's dimensions; that is
   expected).

## First steps in game

1. Build Ad Astra's launch pad and a Tier 1 rocket. Craft a **Fuel Depot**, fill it with fuel (buckets or Ad Astra
   pipes from a Fuel Refinery) and place it within 4 blocks of the pad: it refuels the rocket automatically.
2. Board the rocket, press **N** (or the *Navigation* button on the rocket screen), pick a destination, *Set Course*,
   then hold SPACE.
3. Use a **Shipyard Console** next to the pad to fit components; orbital-class parts need a console in orbit.

## Build

```bash
./gradlew build
```
Testing: see `docs/TESTING.md`. Design: `docs/MASTER_DESIGN.md`.
