# Starhaven showcase (0.6.0-stage6)

Ten real client renders at 1920×1080, no shaders (Fancy graphics, smooth lighting, render distance 12, HUD hidden),
taken with `ShowcaseShots` (`./gradlew runShowcaseShots -PshowcaseWorld=<save>` under
`xvfb-run -a -s "-screen 0 1920x1080x24"`, run dir `build/showcase`, scenes from `showcase-cmd.txt`). Only cropping to
JPEG; no compositing. Staged elements are listed per image (harness-placed, AI off where noted).
Contact sheet: `contact_sheet.jpg`.

| # | File | What / where | Staged |
|---|------|--------------|--------|
| 1 | `01_odyssey_over_saturn.jpg` | The commissioned Odyssey flagship *Aurora* in Saturn orbit, rings sweeping past (Stage 6 + Stage 4 skies) | Deep-Space Drive fitted and tanks topped by the harness; real bridge departure, crossing fast-forwarded |
| 2 | `02_odyssey_bridge_earth.jpg` | The Odyssey bridge in Earth orbit, Earth filling the forward windows | crossing from Elysian orbit fast-forwarded |
| 3 | `03_skylark_approaching_mars.jpg` | A Skylark at 95 % of its Earth orbit → Mars orbit journey, Mars growing ahead (journey sky) | shuttle loaded mid-crossing in the transit lane, progress set by the harness |
| 4 | `04_moon_base_earthrise.jpg` | A lunar habitat base (observation module, airlock, large room) under a full Earth and the Milky Way, Skylark on its pad | base built by the harness with the real module builder; pad, Skylark, rover; spacesuited "Astronaut" (a server-side fake player); lunar night |
| 5 | `05_zephyria_sunset.jpg` | Zephyria's floating islands and falls at sunset (Elysian system) | three Windrays posed against the sun |
| 6 | `06_aurora_forest_night.jpg` | Aurora's pink-and-teal forest under the aurora curtains and galactic band | time set to night only |
| 7 | `07_infernum_sunset.jpg` | Infernum: a glowing magma fissure leading to the setting giant sun and basalt spires (Obsidian system) | two Ember Rays posed |
| 8 | `08_noctis_veil.jpg` | Noctis' eternal dusk: lantern forest, needle spire, the Veil nebula, aurora and Glacius in the sky (Nyx system) | none |
| 9 | `09_erebus_black_hole.jpg` | Erebus from the observation platform of Erebus Watch, a lone astronaut looking at the accretion disk (deep space) | spacesuited "Astronaut" fake player |
| 10 | `10_earth_sunset_skylark.jpg` | Home: a savanna river on Earth at sunset, a Skylark on its landing pad ready to leave | landing pad + Skylark |

Worlds (copies, originals untouched): 1–4, 9, 10 — the Stage 6 Odyssey world (phase 8/8b + live-shot runs);
5–6 — an `elysiancheck` world; 7 — an `obsidiancheck` world; 8 — a `nyxcheck` world. Day/weather cycles were frozen
and time of day set per scene; toasts, chat and name tags hidden.
