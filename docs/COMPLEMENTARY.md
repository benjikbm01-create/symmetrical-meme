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

## Recommended Complementary settings
Open *Options → Video Settings → Shader Packs → Shader Pack Settings* (or put the lines in the options file, see below).

| Where in the menu | Option (file key) | Default | Starhaven | Why |
|---|---|---|---|---|
| Atmosphere → Sun/Moon | *Sun/Moon Style* (`SUN_MOON_STYLE_DEFINE`) | Set by Style (Reimagined: Reimagined, Unbound: Unbound) | **Reimagined** (`1`) | Starhaven draws its own sun and moon; Unbound's style adds a second disc to every sky with air. Reimagined's style only restyles vanilla's sun/moon, which Starhaven does not use |
| Atmosphere | *Night Star Amount* (`NIGHT_STAR_AMOUNT`) | Medium | **Off** (`0`) | Starhaven's starfield (the same constellations and galactic band on every world) is the one you should see; the pack's stars doubled it in the Overworld and on worlds with air |
| Lighting | *Light Shaft Quality* (`LIGHTSHAFT_QUALI_DEFINE`) | Medium | **OFF** (`0`) | the pack's volumetric light runs in every dimension it treats as the Overworld and fills vacuum with a grey haze that hides the stars, planets and the black hole below eye level (see below) |
| everything else | | | default | shadows, lighting, AO, reflections, water and Overworld clouds all work as the pack intends |

**Light shafts:** with Complementary's default light shafts every airless place (orbits, the Moon, the transit lane,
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
Complementary treats blocks it does not know as generic: Titan's liquid methane and Starhaven's other liquids render
as tinted translucent liquid with the pack's reflections, lava seas (vanilla lava) glow as usual. RESULT

## Unsupported / known limitations 🛠
- **Below-the-horizon sky** (the planet under you in orbit, Earth low over the Moon's horizon) is cut by the pack.
  For orbits, Starhaven Shaders (or no shaders) shows the full view.
- Packs that map unknown dimensions to the Overworld behave like Complementary; Starhaven applies the same adaptations
  to them. Packs with their own sky code for modded dimensions were not tested.
- Complementary's options are global: turning its stars off also turns them off in the Overworld (Starhaven draws a
  night sky there too).
- Not tested: a real GPU, Windows, macOS, OptiFine, Complementary versions other than r5.10.1, Iris other than
  1.8.14-beta.1.

## How it was tested
RESULT
