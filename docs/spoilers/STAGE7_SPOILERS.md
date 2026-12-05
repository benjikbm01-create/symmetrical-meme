# ⚠ SPOILERS — Stage 7 secrets (not for players)

This file holds what the Stage 7 spoiler policy (`docs/STAGE7_PLAN.md`) keeps out of the public docs: rare structure
designs and locations, hidden rewards. Each workstream adds its own section.

## 7C — the staging orbits' derelict satellites (`geology.OrbitalWreck`)
- **Where**: lunar, Mars, Halcyon, Elysian, Obsidian and Nyx orbit; one try per chunk at 1 in 48 (`rarity_filter`), never
  within 96 blocks of the line of station slots (x = n × 2048, z = 0); height station level ± 50 (y 50..150). Lunar and
  Mars orbit only in worlds created with 0.7 or later (their old flat generator is stored in an existing world).
  Measured: 7 wrecks per 361 generated chunks in each orbit (`runGeologyCheck`).
- **Design**: a 3×3×3 bus of derelict hull with corner panels in the orbit's accent (lunar/Halcyon weathered panel, Mars and
  Obsidian scorched hull, Elysian livery hull, Nyx derelict hull), one face blown open (2 blocks), a barrel inside facing
  the hatch, an emergency light on top (light 6: how it is spotted), a dead console at the back, one whole solar wing of
  rusted grating (3–5 long, 2 high) and one snapped wing bent down, 2–4 loose debris blocks.
- **Loot** (`loot_table/chests/orbital_wreck_<orbit>`): 2–3 rolls of salvaged components (2–5), circuit boards (1–2), lunar
  ice crystals (1–3), titanium (1–2), a photovoltaic wafer; plus one roll of the orbit's own (1–3): lunar raw ilmenite,
  Mars raw hematite, Halcyon aether crystal, Elysian windglass shard, Obsidian raw ferrite, Nyx cryo crystal — or 1–2
  Helium-3 Cells (weight 1 in 4).
- Screenshots: `docs/screenshots/spoilers/geo_*_wreck.png`.
