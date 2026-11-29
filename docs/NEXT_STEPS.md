# Next steps

Stage 1 is complete when the user has reviewed it. **Stage 2 has not been started.** Suggested order:

## Stage 2 candidates (in priority order)

1. **Playtest feedback pass** on the fuel constants (`TravelCalculator.MB_PER_TONNE_KMS`, body ascent values, hull
   tanks). They are central to the feel and are all data/constants.
2. **Data-driven components** (`data/*/starbound/components/*.json`) and component **condition/wear** with maintenance
   at shipyards using planet materials (gives Mars/Moon/Venus recurring demand).
3. **Refuelling infrastructure II**: refuelling port that connects to a launch pad by pipe (instead of a radius),
   landing pad markers that navigation lists as "known landing sites", emergency fuel caches.
4. **Station modules**: docking bay (multi-block), orbital laboratory, telescope revealing destinations, zero-g crystal
   growth.
5. **Mercury & Venus process machines** (heliostat furnace → electronics; atmospheric collector → gases/acids) so every
   Ad Astra planet has an implemented Stage-2 role.
6. **In-game handbook** (Patchouli-free, own screen using `UiTheme`) for every Stage 1 system.
7. **Walkable interiors** prototype for a single larger hull class (see `SPACECRAFT_DESIGN.md` §4).
8. **Art**: once the Stage 1 direction is approved, block models for future machines, custom rocket hull variants.

## Known issues to address

- Ad Astra's own planet menu is still shown for "generic orbit" courses; choosing a different body there is refused
  with a message rather than greyed out (cosmetic).
- The travel state is shown in the action bar; a dedicated cinematic overlay is not implemented.
- Navigation does not yet offer "intermediate stop" multi-leg planning; players chain courses manually.
- Ad Astra's rocket inventory screen still shows its fuel bar (it reflects our capacity correctly), but
  not the component loadout (shown in the rocket item tooltip and the Shipyard Console instead).
- Only English localisation.
