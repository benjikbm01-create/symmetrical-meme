# Batch 1 pilot machines

Five Generic Model projects with embedded texture pages, separate PNGs and 16 × 16 inventory sprites. The dimensions below use north-facing block pixels. The Generic Model source subtracts 8 on X and Z.

| Machine | Integration details |
| --- | --- |
| Battery Bank | Strap centers X 3.25, 6.5, 9.75, 13. Pulse Y 13.75. Charging goes from Z 9.75 to 7. Reverse for discharge. Cull pulses at flow 0. |
| Oxygen Generator | Fan pivot (12.5, 5.5, 2.5). Sight tube X 6–8.5 at Y 13.75 and Z 12.75. Switch water and buffer groups using their existing states. |
| Fusion Reactor | Rings pivot at (16, 16.5, 16) and (16, 23, 16). Core is the additive pulse sheath. Switch column with lit state. Gate the ring markers on lit. Slice the full reactor for part cells. |
| Wind Turbine | Rotor pivot (8, 41, 1). Rotate the rotor group on Z. Slice the tower for part cells. |
| Fabricator | Bed X 3.5–12.5 and Z 4–12, top Y 8. Rails Y 12.5–13.5. Gantry Z travel 5–11.5. Head X travel 4.5–9.5. Stack the 0.25 px layer once per 20 ticks, max three, based on working. Parked tool geometry is in idle. |

Inventory sprites use the standalone files with the _icon suffix. Moving groups are authored in place for pivot extraction. Review previews are omitted at the player’s request.
