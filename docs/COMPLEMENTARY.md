# Starhaven with Complementary Shaders

Player report: *"i like complimentary but the skybox gets a little iffy can you test it and find the best settings
where everything looks the best?"* This page is the answer: what went wrong, what Starhaven now does by itself, and the
few Complementary settings that make the rest look right. Starhaven Shaders (`SHADERS.md`) and playing without shaders
are unchanged.

✅ = implemented and seen in a real client; 🛠 = known limitation. Everything here was tested on Linux with software
OpenGL (Mesa llvmpipe), not on a real GPU (see *How it was tested*).

## Supported versions
| | Tested | Notes |
|---|---|---|
| Minecraft / Fabric Loader / Fabric API | 1.21.1 / 0.19.2 / 0.116.18 | |
| Sodium | 0.8.13 | |
| Iris | 1.8.14-beta.1 | Iris 1.8.x is needed (Complementary r5.10 checks `IRIS_VERSION` ≥ 1.8) |
| **Complementary Reimagined** | **r5.10.1** (Modrinth) | the recommended pack |
| Complementary Reimagined | r5.4 | works since the Stage 7A sky fixes (it ignores Iris' cloud height; the per-dimension settings below handle it) |
| Complementary Unbound | r5.10.1 (Modrinth) | works; needs the *Sun/Moon Style* setting below |
| Distant Horizons | 3.3.3 | works with the pack, see `SHADERS.md` → *Distant Horizons* |

Starhaven never bundles or changes Complementary: download it yourself from Modrinth or CurseForge
(Complementary's licence does not allow redistributing it, modified or not, outside those systems).

## What went wrong (and why)
Iris picks a shader program set per dimension from the pack's `dimension.properties`. Complementary maps every
dimension it does not know (`*`) to its **Overworld** programs, so on the Moon, in orbit or in deep space it runs its
Overworld sky, clouds and light shafts. Starhaven draws its own skies (planets, rings, nebulae, starfields, the black
hole), and those reach the pack as custom sky geometry. Before Stage 7 that meant:

| Seen | Cause |
|---|---|
| Overworld volumetric clouds over the Moon, in orbit, on Mars, around Erebus, on Tempest, in the transit lane | the pack draws its clouds at Iris' `cloudHeight`, and falls back to y = 192 when a dimension has none |
| A grey/blue "sky" ring where Earth's atmosphere glows; a grey sheet over the whole planet below in orbit | Starhaven drew atmosphere shells untextured; Iris sends untextured sky geometry to `gbuffers_skybasic`, which Complementary replaces with its own Overworld sky gradient and stars |
| A black noon sky over Viridia, Aurora and other worlds with air; no daylight fill on their land | the pack builds its sky and ambient light from Iris' `skyColor`, i.e. the biome's `sky_color`, which is black on most Starhaven worlds (Starhaven draws the real sky itself) |
| A second sun or moon (Unbound) / double starfield | Complementary draws its own sun, moon and stars in the same Overworld sky gradient |
| Anything in the sky **below the horizon** fades to black (the planet below you in orbit, a low moon) | Complementary multiplies all custom sky textures by a horizon fade (`gbuffers_skytextured`, "Custom Sky" branch). This is the pack's design; Starhaven cannot change it without modifying the pack |
| A grey haze in vacuum, brightest towards the horizon | Complementary's light shafts (*Scene Aware* volumetric light) run in every dimension mapped to the Overworld |

## What Starhaven does automatically (0.7.0) ✅
Only while a shader pack **other than Starhaven Shaders** is active (read through Iris' API, Iris stays optional);
without shaders and with Starhaven Shaders nothing changes.
- **No pack clouds where there are no clouds.** Every Starhaven dimension reports a cloud height of ten million blocks
  (normally "none"), so the pack's cloud layer is out of sight in every direction. Starhaven's own high clouds (Venus,
  Titan, Zephyria, Tempest's storm deck …) are part of its sky and stay. The Overworld keeps Complementary's clouds.
- **Atmosphere glows, lightning and journey star streaks are drawn as textured sky** (a white texel), so the pack keeps
  them instead of painting its Overworld sky over them. Identical without shaders and with Starhaven Shaders.
- **Starhaven's sky colour for the pack.** In a Starhaven world with air, Iris' `skyColor` is the world's own sky
  (zenith and horizon of its sky profile at that time of day): Complementary's sky gradient and daylight ambient take the
  planet's colour (butterscotch on Mars, teal on Viridia …); airless places report black.
- The Overworld sky is left to Complementary (its sky, clouds and fog), with Starhaven's Moon phases, planets and
  nebulae on top.

## Space travel: per-dimension pack settings (Stage 7A sky fixes) ✅
Player report with **r5.4**: on journeys a "massive jagged surface underneath the spacecraft", "excessive atmospheric
fog", a distorted Earth. Those were the pack's Overworld clouds (r5.4 draws them at a fixed y 192, twelve blocks above
the transit lane, whatever cloud height Iris reports), its light shafts and fog, and its custom-sky treatment of the
planets. Starhaven now fixes this by itself, with no settings to change and without turning shaders off:
- When Iris builds the pipeline for a **Starhaven dimension**, Starhaven builds it from the same pack with your own
  settings plus a few dimension-specific ones (`DECISIONS.md` 92). In airless places (orbits, ship interiors and the
  transit lane, deep space, the Moon and other airless worlds): no clouds, light shafts, border or atmospheric fog,
  aurora, pack nebulae, rainbows or pack stars. On worlds with air: no pack clouds. Lighting, shadows, ambient
  occlusion, reflections, water, bloom and anti-aliasing stay exactly as you set them. The Overworld (and any other
  mod's dimension) keeps the pack as you set it.
- Starhaven's planets, moons and suns are drawn in the pack's *moon* stage there (`DECISIONS.md` 93), so the
  destination ahead keeps its colours and brightness instead of turning dark near the horizon.
- Distant Horizons' own clouds are not drawn in Starhaven dimensions; the ship interiors and transit lane show no DH
  terrain or water at all (as in 0.7.0).
- The first visit to each Starhaven dimension after loading a pack builds that pipeline once (Iris does this per
  dimension anyway; it takes about as long as Iris' own). The log says what was set:
  `[shaders] starhaven:vessel_interiors: space pipeline from <pack> with CLOUD_STYLE_DEFINE=0 ...`.

## Recommended Complementary settings
Open *Options → Video Settings → Shader Packs → Shader Pack Settings* (or put the lines in the options file, see below).

| Where in the menu | Option (file key) | Default | Starhaven | Why |
|---|---|---|---|---|
| Atmosphere → Sun/Moon | *Sun/Moon Style* (`SUN_MOON_STYLE_DEFINE`) | Set by Style (Reimagined: Reimagined, Unbound: Unbound) | **Reimagined** (`1`) | Starhaven draws its own sun and moon; Unbound's style adds a second disc to every sky with air. Reimagined's style only restyles vanilla's sun/moon, which Starhaven does not use |
| Atmosphere | *Night Star Amount* (`NIGHT_STAR_AMOUNT`) | Medium | **Off** (`0`) | Starhaven's starfield (the same constellations and galactic band on every world) is the one you should see; the pack's stars doubled it in the Overworld and on worlds with air |
| Lighting | *Light Shaft Quality* (`LIGHTSHAFT_QUALI_DEFINE`) | Medium | default (was **OFF** in 0.7.0) | since the Stage 7A sky fixes Starhaven turns light shafts off by itself in airless places only; keep them for the Overworld's sunbeams (see below) |
| everything else | | | default | shadows, lighting, AO, reflections, water and Overworld clouds all work as the pack intends |

**Light shafts (before the Stage 7A sky fixes; now switched off automatically in airless Starhaven places, so keep
them on for the Overworld):** with Complementary's default light shafts every airless place (orbits, the Moon, the transit lane,
Erebus) shows a grey fog rising from the horizon; it is the pack's *Scene Aware* volumetric light, computed from its
own sky-visibility estimate, so Starhaven cannot switch it off per dimension. *Light Shaft Mode: Regular*
(`LIGHTSHAFT_BEHAVIOUR=2`) still showed it; *Light Shaft Quality: OFF* removes it completely (space is black again,
`orbit_lightshafts_compare.jpg`). The cost is no sunbeams in the Overworld either. If you rarely leave the ground and
love Complementary's sunbeams, keep them on and accept the haze in space; everything else on this page still applies.

### Options file (optional)
Iris keeps a pack's settings in `.minecraft/shaderpacks/<pack file name>.txt`. Starhaven ships the recommended lines in
`release/Starhaven-Complementary-Settings.zip` (our own small text files, no Complementary code):
1. Close the game (or leave the shader pack screen).
2. Copy `ComplementaryReimagined_r5.10.1.zip.txt` (or the Unbound one) from the ZIP into `.minecraft/shaderpacks/`, next
   to the pack's ZIP. If your pack file has another name or version, rename the `.txt` to `<exact pack file name>.txt`;
   if you already changed other settings, add the lines to your existing file instead.
3. Start the game; the pack's settings screen shows the values. *Reset* in that screen undoes them.

## Planet liquids
Complementary gives special looks (waves, reflections, glow) only to blocks listed in its own `block.properties`;
anything else gets its generic lit material. Starhaven's lava seas (Venus, Vulkar, Infernum) are vanilla lava and glow
as usual; Europa's, Pelagia's and the Halcyon worlds' seas are vanilla water with Complementary's water and underwater
fog (seen under Europa's ice: `europa_ice_before_after.jpg`). Titan's liquid methane is a Starhaven block, not a
vanilla fluid, so the pack shades it as a plain lit block: no waves or reflections, but correct colour and lighting.
Making it reflective would need an entry in Complementary's `block.properties`, i.e. modifying the pack, which its
licence does not allow us to distribute; it is left as is. Methane lakes were not inspected up close with the pack
(Titan's haze hid them in the test views).

## Unsupported / known limitations 🛠
- **Below-the-horizon sky** (the planet under you in orbit, Earth low over the Moon's horizon) is faded by the pack.
  Since the Stage 7A sky fixes Starhaven's bodies fade gently (visible to roughly 30° below the horizon) instead of
  being cut at the horizon; the place left on a journey therefore fades as it sinks behind and below the ship.
  For orbits, Starhaven Shaders (or no shaders) shows the full view.
- Packs that map unknown dimensions to the Overworld behave like Complementary; Starhaven applies the same adaptations
  to them. Packs with their own sky code for modded dimensions were not tested.
- Complementary's options are global: turning its stars off also turns them off in the Overworld (Starhaven draws a
  night sky there too).
- Not tested: a real GPU, Windows, macOS, OptiFine, Complementary versions other than r5.10.1, Iris other than
  1.8.14-beta.1.

## How it was tested
2026-12-04/05, Linux sandbox without GPU (Xvfb + Mesa llvmpipe, OpenGL 4.5), production client (`prodClientShaders`,
and `prodClientDH` without the DH JAR for a 1.6 GB heap cap) with Fabric API 0.116.18, Sodium 0.8.13, Iris
1.8.14-beta.1, on a copy of the `compat` world. Complementary Reimagined/Unbound r5.10.1 were downloaded from Modrinth
into `build/compat-complementary/` (not committed). The views were driven by a throw-away world datapack that
teleports the player and sets the time (no typed commands), screenshots taken from the X display.
- **Before** (release 0.6.0 JAR, identical sky code to the 0.7.0 start) and **after** (this build), Reimagined
  defaults, same positions and times: Earth orbit looking down/up, Moon with Earth, Mars morning, Overworld day /
  sunset / night, Viridia sunrise, Aurora night, Erebus, under Europa's ice, Tempest, Titan, the transit lane
  (`docs/screenshots/stage7_complementary/<scene>_before_after.jpg`; the "after" shots have the HUD hidden). Before:
  Overworld clouds in every airless place, grey Overworld-sky patches over Earth's atmosphere, black or wrong-coloured
  skies on worlds with air. After: no pack clouds outside the Overworld, Starhaven's planets, nebulae, black hole,
  storm deck and methane haze visible, sky colour and daylight from the world's own sky.
- **Settings:** light shafts default / Regular / OFF in orbit, on the Moon, in the lane and at Erebus
  (`*_lightshafts_compare.jpg`): only OFF removes the vacuum haze. Unbound default vs recommended at an Overworld
  sunset, on Viridia and on the Moon (`unbound_*_default_vs_recommended.jpg`): the default draws a second sun disc in
  all three, *Sun/Moon Style: Reimagined* removes it. `recommended_settings_overview.jpg`: the final look.
- **Unchanged without shaders and with Starhaven Shaders 0.6.0:** Moon, Earth orbit, Aurora (and Viridia) old JAR vs
  new JAR (`noshaders_*_old_vs_new.jpg`, `starhavenshaders_*_old_vs_new.jpg`): same image apart from star twinkle.
- Shader compile errors: none from Complementary or Starhaven Shaders in any run (Iris logs only Complementary's
  known warnings about biome uniforms that do not exist in 1.21.1).
