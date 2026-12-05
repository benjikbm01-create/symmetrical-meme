# Starhaven Shaders
(Playing with **Complementary Shaders** instead? See `COMPLEMENTARY.md` for what Starhaven adapts automatically and the
recommended settings.)

An **optional** shader pack for [Iris](https://irisshaders.dev) made for Starhaven: stylized, warm lighting with a
look per world (amber haze on Venus, dusty butterscotch on Mars, crisp black vacuum on the Moon, deep blue under
Europa's ice). Starhaven does not need it: every world looks right without shaders, and nothing in the mod depends on
the pack.

All GLSL, properties and language files were written for Starhaven from scratch; no code from other shader packs was
used (see `shaderpacks/StarhavenShaders/LICENSE`).

Status: ✅ implemented and tested on Linux with software OpenGL, with and without Distant Horizons (see *Testing*). 🛠 Not tested on a real GPU, on
Windows or on macOS.

## Install
1. Install Fabric for Minecraft 1.21.1 with Fabric API, Starhaven, **Sodium** (tested 0.8.13) and **Iris** (tested
   1.8.14-beta.1).
2. Copy `release/StarhavenShaders-<version>.zip` (for this release `StarhavenShaders-0.6.0-stage6.zip`; the 0.5.0 zip stays for older installs) into
   `.minecraft/shaderpacks/`. Do not unzip it.
3. In game: *Options → Video Settings → Shader Packs*, select **StarhavenShaders**, *Apply*.
4. Pick a preset with the **Shader Pack Settings** button (Low / Balanced / Ultra), or tune each setting.

Toggle shaders with **K**, reload the pack with **R** (Iris defaults). Dedicated servers need nothing: the pack is
purely client-side.

Building the zip from source: `python3 tools/shaders/package_shaderpack.py` (writes the per-dimension folders,
lints the pack, writes the zip and re-checks its structure). `--install DIR` also copies it into a `shaderpacks`
folder.

## Presets
| Setting | Low | Balanced (default) | Ultra |
|---|---|---|---|
| Shadow Quality (map resolution) | 1024 | 2048 | 4096 |
| Shadow Distance | 80 | 112 | 160 |
| Shadow Filter | Low (4 samples) | Medium (8) | High (16) |
| Shadow Softness | 1.0 | 1.0 | 1.5 |
| Light Shafts | Off | On (8 steps) | Fine (16 steps) |
| Reflections | Sky | Sky | Sky + Screen |
| Bloom Strength | 0.75 | 1.0 | 1.0 |
| Water waves, atmospheric fog, celestial glow, dynamic lights, AO 0.8 | on | on | on |

## Settings (what each really does)
**Shadows**
- *Shadows* — sun/moon shadow map on or off (off also skips the shadow pass). Without it, direct light follows the
  vanilla sky-light level.
- *Shadow Quality* — shadow map resolution (1024–4096). The map is bent towards the player so near shadows are sharp.
- *Shadow Distance* — how far shadows reach; beyond it shading fades smoothly to the sky-light fallback.
- *Shadow Filter* — 1/4/8/16 depth-compare samples on a rotated spiral for the soft edge.
- *Shadow Softness* — penumbra width (0 = crisp pixel-art shadows, 1 ≈ 0.09 blocks).

**Lighting**
- *Ambient Occlusion* — strength of vanilla's smooth-lighting corners (the pack takes vanilla AO separately and scales it).
- *Emissive Strength* — glow of light-emitting blocks. Every block that gives off light glows, modded or not; only
  its bright, coloured texels glow (screens, flames, vents, indicator strips), so white hull panels do not. Lamps
  (habitat lights, ceiling lights, vessel lights, wall lamps, glowstone, sea lanterns…) glow on their whole light face;
  lava glows everywhere.
- *Dynamic Lights* / *Held Light Range* — a light source held in either hand lights its surroundings (uses Iris'
  `heldBlockLightValue`). Purely visual: the game's light level, mob spawning and Starhaven's habitat checks are
  unaffected.
- *Minimum Light* — a small floor of light everywhere so caves, nights and deep shadows stay readable; it also
  follows the game's Brightness slider and Night Vision.
- *Block Light* — brightness of torch/lamp light. Its colour comes from the world profile (warm on Earth, cooler
  habitat white in space).

**Atmosphere**
- *Atmospheric Fog* — per-world distance haze, thinner with altitude; airless worlds have none. The game's own fog
  is always kept on top (edge of the view distance, Mars dust storms, Venus/Titan haze, lava, blindness).
- *Scattering* — sun glow in the haze and the tint of low sunlight (warm on Earth, blue at a Martian sunset).
- *Fog Density* — multiplies the pack's haze only.
- *Light Shafts* — sunbeams through haze (and under water): ray-marched through the shadow map in the composite
  pass, 8 or 16 steps, dithered. Needs shadows; only in worlds with air.
- *Light Shaft Strength* — brightness of the shafts.

**Water & Glass**
- *Reflections* — Sky: water reflects a stylized sky and a sun glint; Sky + Screen: also screen-space reflections of
  the world. Glass, habitat windows, dome glass, vessel windows and ship cockpit glass keep their own colour and
  transparency (only a faint edge sheen), so they stay clear to look through.
- *Water Waves* — animated ripples on the water surface normal (no geometry changes).
- *Water Clarity* — how far you see under and through water.

**Sky**
- *Celestial Glow* / *Strength* — lets the sun core (and anything else in the sky that ends up brighter than white)
  feed a soft, small bloom. Starhaven draws every sky itself, the Overworld's included since Stage 5; the pack passes
  that geometry through unchanged and shows it as the mod draws it (sky pixels skip the tone curve and saturate per
  channel like the game's own framebuffer).

**Camera**
- *Exposure* — overall brightness multiplier.
- *Eye Adaptation* — brightens the view in caves, habitats and at night from the light level around the eyes.
- *Saturation*, *Vibrance*, *Contrast* — final colour grade on top of each world's own grade.
- *Bloom* / *Bloom Strength* — glow around emissive blocks and very bright points. Sunlit white panels only bloom when
  they are far above white.
- *Vignette* — slightly darker corners.

## Dimension profiles
`shaders/dimension.properties` sends every dimension to a folder; each folder only picks a profile number and
includes the shared programs in `shaders/program/`. The look itself is one entry per world in
`shaders/lib/profiles.glsl`: sun colour/intensity, night light (moon, earthshine, planet shine), ambient day/night,
shadow strength, fog colour/density/height, share of the game's fog colour, scattering colour/strength, light-shaft
density, exposure, underwater colour/density, colour grade, saturation, block-light colour.

| Dimension | Look |
|---|---|
| `minecraft:overworld` (and any unknown dimension) | warm sun, blue sky light, light haze; Starhaven's Overworld sky (Stage 5) passes through, the pack's own gradient only replaces the vanilla sky dome when Starhaven's is turned off (`client.overworld_sky=0`) |
| `minecraft:the_nether`, `minecraft:the_end` | no sun; red / violet ambient and fog |
| `starhaven:moon` | crisp vacuum: hard white sun, deep shadows, earthshine at night, no haze |
| `starhaven:mars` | dusty butterscotch haze, soft shadows, blue-tinted sunsets |
| `starhaven:earth_orbit` / `lunar_orbit` / `mars_orbit` | vacuum with blue / grey / red bounce light from the planet below |
| `starhaven:mercury` | harsh white sun, almost no fill light, lower exposure |
| `starhaven:venus` | amber haze: diffuse light, faint shadows, thick golden fog |
| `starhaven:asteroid_belt` | neutral vacuum |
| `starhaven:jupiter_orbit` / `saturn_orbit` | dimmer sun, tan / golden planet shine |
| `starhaven:europa` | icy surface under Jupiter; deep, readable blue under the ice |
| `starhaven:titan` | dim orange haze |
| `starhaven:enceladus` | bright ice, faint geyser sparkle haze, clear blue water |
| `starhaven:vessel_interiors` | lamp-lit rooms, hard sunlight through windows |
| `starhaven:halcyon_orbit` | vacuum, golden Halcyon sunlight |
| `starhaven:viridia`, `neridia`, `aetheris`, `vulkar` | lush teal, sea blue, pastel violet, ember haze (tuned from their sky profiles, not seen in game with the pack yet) |
| `starhaven:elysian_orbit`, `elysian_derelict` (0.6.0) | vacuum under the blue-white Elysian star |
| `starhaven:zephyria` / `aurora` / `pelagia` (0.6.0) | bright high air with pale cloud haze / teal-green forest air / tropical sea air, clear turquoise water |
| `starhaven:obsidian_orbit` (0.6.0) | vacuum, hot amber light |
| `starhaven:ferrus` / `tempest` / `infernum` (0.6.0) | rust haze under a big orange sun / steel-blue overcast, soft shadows / smoke lit by fissures |
| `starhaven:nyx_orbit`, `erebus_black_hole` (0.6.0) | vacuum, faint violet light, black sky |
| `starhaven:noctis` / `glacius` / `umbra` (0.6.0) | eternal violet dusk / pale lilac light on ice, frost haze / dark, thin-aired, sharp shadows |
| `starhaven:derelict_field`, `abandoned_station`, `ember_nebula` (0.6.0) | vacuum 11 au from the Sun / golden Halcyon light / warm ember haze far out |
The 0.6.0 profiles were added at the 6J release: the ZIP built before the Elysian, Obsidian, Nyx and deep-space merges
mapped none of these 17 dimensions (they fell back to the Overworld profile) and the lint caught it (DECISIONS 71).
Seen in a production client with Sodium + Iris on software rendering (Aurora, Tempest in a storm, Noctis, Ferrus,
Glacius, Elysian orbit, Erebus): `docs/screenshots/stage6_final/prod_shaders_stage6_profiles_*.jpg`; the others are
tuned from their sky profiles only.

**Adding a destination:** add a `#define PROFILE_<NAME> <n>` and a `#elif DIM_PROFILE == PROFILE_<NAME>` entry in
`lib/profiles.glsl`, add one line to `DIMENSIONS` in `tools/shaders/package_shaderpack.py`, run the script. The lint
fails if a Starhaven dimension in `src/main/resources/data/starhaven/dimension/` has no profile.

## How it works (short)
- `gbuffers_*`: lit programs (terrain, block entities, entities, hand, particles) compute sun + shadow, sky light,
  block light, held light, a readability floor and emission in linear light; translucent programs (water, ice, glass)
  add waves and reflections; sky programs pass Starhaven's celestial geometry through; unlit programs handle lines,
  clouds, weather, beams, glint and cracks.
- `colortex0` holds HDR light **gamma-encoded**, so alpha and additive blending (Starhaven's layered skies, glass,
  water) behave as without shaders. Sky geometry is written as a plain scale of its display colour; `final` shows
  sky pixels with a per-channel clamp instead of the tone curve, exactly like an 8-bit framebuffer.
- `composite`: screen-space water reflections, atmospheric fog and scattering, the game's fog, underwater fog,
  light shafts. `composite1/2`: bloom bright pass and a soft mip-level gather. `final`: exposure, tone curve (linear
  up to a knee, then a smooth shoulder), world grade, saturation/vibrance/contrast, vignette, dithering.
- Programs are OpenGL 3.3 (`#version 330 compatibility`), no compute shaders, no SSBOs, no image load/store, no
  geometry shaders, no GLSL extensions (`package_shaderpack.py` refuses them).

## Distant Horizons
✅ The pack supports [Distant Horizons](https://modrinth.com/mod/distanthorizons) (DH) level-of-detail terrain, tested
in a real client in the Overworld, on the Moon and on Mars (see *Testing*). Without DH installed nothing changes: Iris
defines `DISTANT_HORIZONS` only when DH is present, and every DH-specific line is behind that guard (the packager
refuses DH uniforms outside it).

**Requirements:** Fabric 1.21.1, Sodium 0.8.x, Iris 1.8.x (Iris needs DH 2.0.4 / DH API 1.1.0 or newer), Distant
Horizons for 1.21.1 Fabric. Versions used here: **DH 3.3.3-1.21.1** (Modrinth, `DistantHorizons-3.3.3-1.21.1-fabric-neoforge.jar`,
SHA-512 checked), **Iris 1.8.14-beta.1**, **Sodium 0.8.13**, Fabric API 0.116.18, Fabric Loader 0.19.2. DH asks for
at least 4 GB of heap (see *Known issues*).

**What the pack does with DH**
- `dh_terrain`, `dh_water`, `dh_generic` (`program/dh.glsl`): LOD terrain gets the same lighting as near terrain past
  the shadow distance (sun/moon from the sky-light level, profile sky light, block light, the readability floor), DH's
  material ids for leaves (light wraps around them), lava and glowing blocks (emission), and the same game-fog amount
  in `colortex1` as near terrain. LOD water gets the stylized sky reflection (no screen-space reflections: its depth is
  not in the vanilla depth buffer). LOD fragments inside the vanilla view distance are discarded with a dithered band
  so real chunks and LODs do not overlap or z-fight.
- `dh_shadow` (`program/shadow.glsl`, kind 1): LODs can cast into the shadow map. Off by default
  (*Distant Horizons Shadows*, `DH_SHADOWS`, on the Shadows screen; it only switches DH's shadow pass on, which Iris
  enables through `dhShadow.enabled` in `shaders.properties`): LODs lie beyond the shadow distance and it costs a
  full extra LOD pass.
- `lib/distant.glsl`: every pass that tests depth (`composite` fog/haze/light shafts/reflections, `composite1` bloom
  sky mask, `final` sky grading) reads vanilla depth and, where that is empty, `dhDepthTex0` with
  `dhProjectionInverse`, so far LOD terrain is fogged as terrain, never treated as sky.
- Fog: the game's normal view-distance fog is moved out to `dhRenderDistance` (otherwise near terrain fades out in
  front of visible LODs). Short special fogs keep their block distances (Mars dust storms, Venus/Titan haze, lava,
  powder snow, blindness), so they hide far LODs as they hide near terrain. The pack's atmospheric haze is a function
  of distance and height, so Venus/Titan/Mars haze thickens over LOD distances by itself; vacuum profiles (Moon,
  orbits, Mercury, belt) have no haze and stay clear to the LOD edge.
- Uniforms used: `dhRenderDistance`, `dhNearPlane`, `dhFarPlane`, `dhDepthTex0`, `dhProjectionInverse` (Iris also
  provides `dhProjection`, `dhPreviousProjection`, `dhDepthTex1`; the pack does not need them).

**LOD generation on Starhaven's dimensions (DH 3.3.3, dedicated server, `dh pregen start <dim> 0 0 32`):** every
Starhaven dimension that exists in the mod generated LODs without an error or crash: overworld, Moon, Mars, Venus,
Europa, Titan, Mercury, Enceladus, asteroid belt, Earth/lunar/Mars/Jupiter/Saturn orbit, vessel interiors, Halcyon
orbit, Viridia, Neridia, Aetheris, Vulkar (DH's database per dimension: 0.2–4.8 MB; void orbits ~0.2 MB, as expected
for mostly empty space). Stage 6 worlds added after this test (Elysian, Obsidian, Nyx) were not in the test world.

**Starhaven's own Distant Horizons support (0.7.0) ✅** — with or without any shader pack
Player report: *"with distant horizons when travelling between planets you can see ocean in the distance"*.
- **Reproduced** (production client, Sodium + Iris + DH 3.3.3, no shader pack, 3 GB heap): in the transit lane
  (`starhaven:vessel_interiors` at x/z −3,000,000, where every shuttle crosses deep space) a flat blue plane appeared
  below the shuttle and stretched to the horizon after 2–4 minutes; it came back at once from DH's database on every
  later visit (`docs/screenshots/stage7_dh/dh_lane_before*.jpg`, `dh_lane_stale_after_return.jpg`).
- **Root cause:** DH's default generator plan (`SURFACE_THEN_CHUNKS`) first runs its fast *rough surface* generator,
  which fills every column whose surface is below the chunk generator's sea level with **water** (always water, whatever
  the dimension's fluid). Starhaven's superflat void dimensions (vessel interiors and Earth orbit; lunar and Mars orbit too until Stage 7C
  gave them the staging-orbit generator: a
  `minecraft:flat` generator without layers) report vanilla's flat sea level of −63 over a floor of −64, so DH laid one
  block of water under the whole dimension, 160–240 blocks below every journey. DH's later chunk pass replaces it
  slowly (a few chunks a second), far too slowly for a journey at a fresh lane position. The noise-based void
  dimensions (Jupiter/Saturn/Halcyon/Elysian/Nyx/Obsidian orbit, deep space; sea level −64) do not trigger it (checked
  in Jupiter orbit: nothing drawn). No LODs of the *previous* dimension were seen after a dimension change (frames
  0.5–9 s after a teleport from Titan to the lane): the "stale" ocean is data stored for the interiors dimension itself.
- **Fix (mod side, `com.starhaven.compat.dh`, a soft dependency):** compiled against DH's public API only
  (`compileOnly maven.modrinth:distanthorizons:3.3.3-1.21.1`, never bundled), loaded only when the `distanthorizons`
  mod is present, any failure logged and ignored (the mod runs unchanged without DH — every GameTest and self-test runs
  without it).
  - every void dimension (superflat without layers, and the interiors dimension) gets a DH **world generator override
    that returns empty, sunlit air** chunks: no rough water, and DH spends almost nothing there (its F3 panel showed
    18 generated chunks/s in Earth orbit after the fix, 3/s in the lane before); real chunks still become LODs, so a big orbital station stays visible from afar;
  - the **vessel interiors dimension draws no LODs at all** (`DhApiBeforeRenderEvent` / generic objects cancelled
    there): it only holds vessel cells (one every 128 blocks, so other players' Wayfarers and Odysseys would float
    outside your windows as LODs) and the transit lane; the windows show Starhaven's sky. This also hides water that
    an older version already stored in the database.
  - log lines: `[dh] Distant Horizons 3.3.3 (API 7.2) found …` and `[dh] starhaven:earth_orbit: void dimension …`.
- **After** (same client, same world and database): the lane shows the journey sky only
  (`dh_lane_after.jpg`); a fresh Earth-orbit area generated for 3.5 minutes shows no water (`dh_earth_orbit_after.jpg`).
- **Clearing stale LODs** left by an older Starhaven in Earth, lunar or Mars orbit or the interiors: close the game, then delete
  `DistantHorizons.sqlite*` in `saves/<world>/dimensions/starhaven/<earth_orbit|lunar_orbit|mars_orbit|vessel_interiors>/data/`
  (singleplayer; on a server with DH the same files under the server's world folder; a client without DH on the server
  keeps them under `.minecraft/Distant_Horizons_server_data/<server>/`). DH regenerates them (empty) on the next visit.
  Nothing else needs to be deleted.
- **Planet liquids (investigated, not changed):** the same rough generator writes *water* where Titan has liquid
  methane and Venus, Vulkar and Infernum have lava seas, until DH's chunk pass replaces those LODs with the real blocks.
  On Venus and Titan the haze hides LODs that far out; on Vulkar and Infernum a far sea can show water-blue for a while.
  DH offers no per-dimension fluid for its rough generator; setting DH's *Generator Plan* to `CHUNKS_ONLY` (DH's own
  advice for "custom worlds where the surface generator would generate incorrect terrain") avoids it at the cost of
  slower LOD generation.
- Versions: DH **3.3.3-1.21.1** (tested; DH API 7.2). DH **3.4.0-1.21.1** was published the day before this test and
  was not tried. Other DH versions were not tried; if DH's API differs, the integration logs a `[dh]` warning and
  disables itself, DH then runs as before.

**Known issues / not verified**
- DH needs memory: with the 2 GB default heap (and even 1.5 GB) the client was killed or LODs never finished loading
  on the 4-core software-rendered sandbox; with **3 GB** they loaded in about 5–6 minutes (`prodClientDH` defaults to
  3 GB, `-PdhHeap=…` changes it). DH itself recommends 4 GB.
- Right after a shader reload Sodium rebuilds vanilla chunks; until it has, LODs show where real chunks should be
  (they are hidden there once real chunks are back). Seen on llvmpipe only because rebuilding is slow there.
- DH disables vanilla clouds while it is active (DH's own setting), on top of the pack's cloud limitation.
- Not tested: DH in the Nether/End, *Distant Horizons Shadows* on, LOD water up close (no large water body in the
  test views besides the Overworld river), DH on macOS, DH with a real GPU.

## Known limitations
- **Vanilla overworld clouds do not render** with the pack in the tested setup (Iris 1.8.14 + Sodium 0.8.13, also on the
  Stage 5 build with Starhaven's Overworld sky): the
  `gbuffers_clouds` program is created (Iris logs that the cloud shader has no `ModelViewMat`/`ProjMat` uniform) but
  draws nothing, with either a compatibility or a core-style vertex shader. Starhaven's own high clouds on other worlds
  are part of its sky and are unaffected. Not solved in this release.
- **Overworld horizon band:** with Starhaven's Stage 5 Overworld sky the pale haze band near the horizon is part of
  the mod's own sky (it shows the same without shaders), so it is no longer a pack issue. Very distant fully fogged
  hills can still show as faint pale silhouettes against it.
- At dusk the faint night-only galactic band of the Overworld sky can be a little more visible with the pack than
  without (the pack draws sky layers without the vanilla alpha test).
- Translucent surfaces do not get the pack's atmospheric haze separately from what lies behind them.
- Screen-space reflections only reflect what is on screen (edges fade out); the sky reflection is stylized, not the
  real sky texture.
- Light shafts need shadows and only appear in worlds with air (Mars, Venus, Titan, overworld, Enceladus' faint
  haze, under water). In the test screenshots they are subtle.
- Dynamic lights are visual only (no change to real light levels).
- The Venus haze (the game's own fog plus the pack's) hides distant terrain more than without shaders.
- Performance was only measured under software rendering (Mesa llvmpipe), where every pack is slow; frame rates
  there mean nothing for real GPUs.
- Glass keeps vanilla-like transparency; there is no refraction.

## macOS
Apple's OpenGL stops at **4.1 core**. The pack is written for that limit:
- every program is `#version 330 compatibility` (Iris translates it to a core profile), no `#version` above 410;
- no compute shaders, shader storage buffers, image load/store, geometry shaders, `textureGather` or extensions;
- render targets are RGBA8/RGBA16F; mipmapped bloom uses standard `textureLod`;
- no per-buffer blend overrides (which Iris reports as unsupported on some drivers);
- the sky programs turn Iris' alpha test off (`alphaTest.* = off`), a plain properties setting.

**It has not been run on a Mac** (no Mac is available to us). Please treat macOS support as unverified until someone
runs this procedure:

1. macOS 12+ on Apple silicon or Intel; Java 21; Fabric 1.21.1 with Fabric API, Starhaven, Sodium 0.8.x, Iris 1.8.x.
2. Install the zip as above, start Minecraft, select StarhavenShaders. Note the Iris version and the GPU line in
   `logs/latest.log` (`OpenGL Version: 4.1 ...`).
3. Open a world. Check `logs/latest.log` for `Failed to compile`, `Failed to link`, `error:` lines from Iris: there
   must be none.
4. Apply each preset (Low, Balanced, Ultra) and reload with **R** each time; check the log again after each.
5. Visit the overworld by day and night, the Moon (Earth in the sky), Mars, Venus, Europa (surface and under the
   ice) and an orbit station: the sky must show Starhaven's planets and stars (never black), nothing may be too dark
   to play, glass and cockpit windows must stay clear.
6. Report the log, a screenshot per place and the FPS shown by F3 for each preset.

## Testing (this release)
Summary entries are in `docs/TESTING.md`.

### What ran for real (2026-12-01)
Second session (sun fix): the same setup on the **Stage 5 build** (`claude/bold-maxwell-qebtye` merged, JAR
`starhaven-0.5.0-stage5.jar` rebuilt): all scenes below were re-shot, the Overworld now with Starhaven's own sky; no
shader error in Overworld, Moon, Mars, Venus, Europa, Earth orbit and Halcyon orbit in Low/Balanced/Ultra. The release
zip is byte-identical to the zip that was installed for that session. The first session (below) used the
0.4.0-stage4 JAR.

Environment: Linux sandbox, **no GPU**: Xvfb + Mesa **llvmpipe** (LLVM 20.1.2), which reports *OpenGL 4.5 (Core
Profile) Mesa 25.2.8*. Production client (`./gradlew prodClientShaders`, Fabric Loader 0.19.2, Fabric API
0.116.18, Sodium 0.8.13, Iris 1.8.14-beta.1, the built Starhaven 0.4.0-stage4 JAR) on a copy of the `compat` test
world (creative, commands on; the original world was not touched). Places were reached with `/execute in … run tp`,
presets were switched by writing Iris' option file and reloading the pack (R), *shaders off* by setting
`enableShaders=false` in `iris.properties` and reloading.

- **Shader compile/link errors: 0** in every preset (Low, Balanced, Ultra) in every dimension that was opened:
  overworld, the Nether, the End, Moon, Mars, Venus, Europa, Earth orbit, lunar orbit, Mars orbit, Mercury, asteroid
  belt, Jupiter orbit, Saturn orbit, Titan, Enceladus, vessel interiors (Iris compiles a dimension's programs when its
  pipeline is created; 62 pipeline creations in the last session, no error line). Iris recognises the presets
  (`Profile: LOW/BALANCED/ULTRA`).
- The **release ZIP** itself was installed (`shaderPack=StarhavenShaders.zip`) and loaded in the overworld (all three
  presets) and on Mars (Ultra) without errors.
- `package_shaderpack.py` lint: every include resolves, every folder has all 23 programs, all 14 Starhaven
  dimensions are mapped, no GLSL feature above macOS' 4.1 limit.
- Starhaven's celestial renderer is passed through correctly: stars, galactic band, nebulae, Earth and its night
  lights, Phobos, ringed/planet bodies and sun glare are visible in every space shot; no black or missing sky. Two
  bugs found and fixed on the way: sky layers were blown out (per-channel inverse tone mapping of pale texels) and the
  galactic band was cut ragged by Iris' default alpha test on sky programs.

### Distant Horizons (0.6.0, 2026-12-02)
Setup: Stage 6 build (`starhaven-0.6.0-stage6.jar`, merged `claude/bold-maxwell-qebtye`), production client
`./gradlew prodClientDH` (Fabric Loader 0.19.2, Fabric API 0.116.18, Sodium 0.8.13, Iris 1.8.14-beta.1,
**Distant Horizons 3.3.3-1.21.1** from Modrinth in `build/compat-dh/`, 3 GB heap), Mesa llvmpipe (software OpenGL 4.5),
4 shared cores, vanilla render distance 4, DH LOD radius 32 chunks, `StarhavenShaders-0.6.0-stage6.zip` (the release
zip, byte-identical) on the Balanced preset. Test world: a copy of the `compat` world.

- **LOD generation on Starhaven dimensions** (dedicated server with the 0.6.0 JAR + DH, `dh pregen start <dim> 0 0 32`):
  overworld, Moon, Mars, Venus, Europa, Titan, Mercury, Enceladus, asteroid belt, Earth/lunar/Mars/Jupiter/Saturn
  orbit, vessel interiors, Halcyon orbit, Viridia, Neridia, Aetheris, Vulkar: every one completed with no error or
  crash (8–141 s each). The Stage 6 worlds (Elysian, Obsidian, Nyx) did not exist in the test world (DH: *Unknown
  dimension*) and were not tested. No mod-side compatibility problem found.
- **Client, DH + pack:** Overworld, Moon, Mars, Earth orbit: zero shader compile/link errors (5 pipeline creations
  per scene). LOD terrain is lit, coloured and fogged like near terrain: no black or white LODs, no seam or z-fighting
  at the hand-over, no sky showing through LODs, far LODs fade into the sky colour (Overworld haze, Mars dust),
  the Moon stays crisp black vacuum to the LOD edge, Earth orbit (void) is unchanged. Screenshots in
  `docs/screenshots/stage6_shaders_dh/` (`<scene>_compare.jpg`: DH+shaders / DH only / shaders only / neither;
  `overworld_dh_debug_lods_loaded.jpg`: DH's F3 panel with LODs loaded).
- **Without DH** (`prodClientShaders`, same views): the pack loads and renders as before, no errors.
- Not working / caveats: with 1.5–2.5 GB heap the client was killed by the machine's memory limit (other workstreams
  were running) or DH never finished loading LODs; 3 GB worked. Switching DH off through its config file in a running
  client did not take effect, so the "no DH" shots come from a separate launch without the DH JAR.
- Not tested: Venus, Titan and the Halcyon worlds with DH in the client (LODs generated on the server only), DH
  shadows, the Nether/End, a real GPU, macOS.

### Fix: Overworld sun (0.5.0, after the Stage 5 Overworld sky)
Report: with the pack the midday sun showed a large pale disc with a hard edge and long, strong white rays; without it,
a small core with short soft rays. Reproduced on the Stage 5 build (merged `claude/bold-maxwell-qebtye`, JAR rebuilt,
`./gradlew prodClientShaders`, Overworld, `/time set 6000`, looking straight at the sun). On llvmpipe the shot showed
a sun much brighter and wider than the mod draws it (`overworld_sun_before_fix.jpg`): no hard edge was visible there,
but the cause of both symptoms was clear in the code:
- sky texels were expanded through an inverse tone curve (and the near-white sun-glow texels got an extra
  "celestial glow" boost), so the 30° sun-glow quad and the rays came out up to ~1.6× brighter than drawn;
- the game draws into an 8-bit framebuffer that clamps per channel, so the glow quad over a bright blue sky mostly
  vanishes; the pack's 16-bit buffer did not clamp, so the whole quad showed as a pale disc (its edge is where the
  glow texture runs out) and the tone curve turned it grey-white;
- the bloom bright pass took every sky pixel above a low threshold.

Fixed: sky geometry is now a plain scale of its display colour (no expansion, no per-texel boost); `final` shows sky
pixels with a per-channel clamp instead of the tone curve; only the sun core (sky pixels over white) feeds the bloom,
scaled by *Celestial Glow*. After the fix the sun matches the shader-less look in Low, Balanced and Ultra
(`overworld_sun_compare.jpg`), and the other skies were re-shot unchanged or closer to the mod's look
(`*_compare.jpg`, all retaken on the Stage 5 build). The hard edge itself was not seen on llvmpipe, so it is fixed by
cause, not confirmed on the reporter's GPU.

### Screenshots (`docs/screenshots/stage5_shaders/`)
Comparable shots, same position and time, shaders off / Low / Balanced / Ultra, 1280×720:
`<scene>_compare.jpg` (2×2 grid) and `<scene>_off|low|balanced|ultra.jpg` for
- `overworld` (morning, savanna and river), `overworld_sun` (midday, looking at the sun), `overworld_sunset`
  (dusk, Moon rising), `overworld_sun_before_fix.jpg` (the sun before the fix),
- `moon` (Earth in the sky over the regolith),
- `mars` (dusty butterscotch morning, Phobos),
- `venus` (amber haze),
- `europa` (ice surface, galactic band and nebula),
- `europa_underwater` (under the ice shell),
- `orbit` (Earth-orbit station),
- `habitat_night` (Moon at night: habitat light, status display, helm console, hydrothermal vent, glowstone,
  oxygen generator, lantern, torch and habitat glass on hull panels — emissives and bloom),

plus `other_dimensions_ultra.jpg` (one Ultra frame from each other dimension visited for the compile check).

### What was not tested
- **No real GPU, no Windows, no macOS** (see the macOS procedure above). Everything ran on software OpenGL.
- Frame rates (meaningless on llvmpipe).
- The shader settings screen was not opened by hand (no input device in the sandbox); options were changed through
  Iris' option file. The option names come from `lang/en_us.lang` (linted for every option on the screen).
- Dust storms on Mars, rain/snow, thunder, blindness and lava fog were not staged.
- Cockpit glass of the ships (Skylark/Kestrel/Wayfarer) and the Selkie submersible were not looked through with the
  pack; habitat glass was (it stays clear).
- Dedicated servers are unaffected by design (the pack is client-only); not separately tested.
- Stage 5 worlds: Halcyon orbit was opened with the pack (all three presets, no errors,
  `halcyon_orbit_ultra.jpg`); Viridia's pipeline was created without errors (Low) but the software-rendered client fell
  far behind while generating the world and the preset run there was abandoned; **Neridia, Aetheris and Vulkar were not
  opened with the pack** (profiles mapped and lint-checked only).
- Overworld clouds: still not drawn with the pack on the Stage 5 build (see *Known limitations*).
