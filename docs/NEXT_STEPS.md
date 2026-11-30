# Next steps

Stage 2 is complete when the user has reviewed it. **Stage 3 has not been started** and will not be started without
the user's go-ahead.

## Suggestions for Stage 3 (to be decided by the user)

1. **Playtest pass** on Stage 2 numbers: crewed fuel costs (shuttle Earth→Moon 3,413 mB cryo, freighter 6,914 mB),
   transit durations (15–50 s), clamp charge rates, life-support draw, wear rates.
2. **Executable multi-stop routes**: today navigation suggests a refuelling stop through known depots; a route plan
   could chain legs with a confirmation at each stop.
3. **Data-driven components** (`data/*/starbound/components/*.json`) so packs can add parts.
4. **Station modules** (docking ring multiblock, laboratory, telescope) and **base machinery** for Mercury/Venus roles.
5. **Long-range hulls** (explorer, interstellar) once Glacio-tier content exists.

## Known issues / limitations

- Crewed ships cannot target generic orbit or Ad Astra station decks directly: place a Docking Clamp on the station.
- Ad Astra pipes cannot connect to a ship (entities); pipe fuel into a Fuel Depot beside it (a Docking Clamp takes power and oxygen by cable/pipe).
- The freighter has no shielding bay, so it cannot land on Venus or Mercury (by design).
- The NASA Workbench GUI hull recipes were verified as data (GameTest), not by clicking in a real client.
- Multiplayer (several crew aboard, other players' clamps) is untested.
- Only English localisation.
- Stage 1 known issues still apply: Ad Astra's planet menu for generic orbit courses; travel state is shown in the
  action bar only.
