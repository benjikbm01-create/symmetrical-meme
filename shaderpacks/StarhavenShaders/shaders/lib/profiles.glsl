#ifndef SH_PROFILES_GLSL
#define SH_PROFILES_GLSL 1

// Starhaven Shaders - dimension profiles.
//
// Every dimension folder (see dimension.properties) defines DIM_PROFILE before including a program, and this table
// turns that number into one constant `PF` with the look of that world. Adding a destination = one entry here plus
// one line in tools/shaders/package_shaderpack.py (DIMENSIONS), which writes the folder and dimension.properties.
//
// Colours are linear RGB. Intensities are relative to the overworld sun (3.0). Beauty over realism: values are tuned
// by eye against Starhaven's own skies, not measured.

struct Profile {
    vec3  sunColor;      float sunIntensity;    // direct light while the sun is up
    vec3  nightColor;    float nightIntensity;  // direct light at night (moon, earthshine, planet shine)
    vec3  ambientDay;    vec3  ambientNight;    // sky / bounce light, intensity included
    float shadowStrength;                       // 1 = shadows block all direct light, lower = hazy diffuse light
    vec3  fogColor;      float fogDensity;      // atmospheric fog (density per block, 0 = vacuum)
    float fogHeight;     float gameFog;         // fog thins above this many blocks over sea level; share of the game's fog colour
    vec3  scatterColor;  float scatter;         // sun glow in fog and the tint of low sunlight
    float volumetric;                           // light-shaft density (0 = none, vacuum)
    float exposure;
    vec3  waterColor;    float waterDensity;    // underwater fog colour and density
    vec3  grade;         float saturation;      // colour grade (multiplier) and saturation
    vec3  blockLight;                           // colour of torch / lamp light
    float overworldSky;                         // 1 = the vanilla sky dome is redrawn as a smooth gradient
};

#define PROFILE_OVERWORLD      0
#define PROFILE_NETHER         1
#define PROFILE_END            2
#define PROFILE_MOON           3
#define PROFILE_MARS           4
#define PROFILE_EARTH_ORBIT    5
#define PROFILE_LUNAR_ORBIT    6
#define PROFILE_MARS_ORBIT     7
#define PROFILE_MERCURY        8
#define PROFILE_VENUS          9
#define PROFILE_ASTEROID_BELT  10
#define PROFILE_JUPITER_ORBIT  11
#define PROFILE_EUROPA         12
#define PROFILE_SATURN_ORBIT   13
#define PROFILE_TITAN          14
#define PROFILE_ENCELADUS      15
#define PROFILE_VESSEL         16
#define PROFILE_VIRIDIA        17
#define PROFILE_NERIDIA        18
#define PROFILE_AETHERIS       19
#define PROFILE_VULKAR         20
#define PROFILE_HALCYON_ORBIT  21
// Stage 6 (0.6.0): the Elysian, Obsidian and Nyx systems and the deep-space places
#define PROFILE_ELYSIAN_ORBIT  22
#define PROFILE_ZEPHYRIA       23
#define PROFILE_AURORA         24
#define PROFILE_PELAGIA        25
#define PROFILE_OBSIDIAN_ORBIT 26
#define PROFILE_FERRUS         27
#define PROFILE_TEMPEST        28
#define PROFILE_INFERNUM       29
#define PROFILE_NYX_ORBIT      30
#define PROFILE_NOCTIS         31
#define PROFILE_GLACIUS        32
#define PROFILE_UMBRA          33
#define PROFILE_DEEP_SOL       34
#define PROFILE_DEEP_HALCYON   35
#define PROFILE_DEEP_ELYSIAN   36
#define PROFILE_EMBER_NEBULA   37
#define PROFILE_EREBUS         38

#ifndef DIM_PROFILE
#define DIM_PROFILE PROFILE_OVERWORLD
#endif

#define WARM_LAMP  vec3(1.00, 0.72, 0.45)
#define HAB_LAMP   vec3(1.00, 0.90, 0.78)
#define NO_WATER   vec3(0.04, 0.20, 0.32), 0.060

#if DIM_PROFILE == PROFILE_NETHER
const Profile PF = Profile(
    vec3(1.0), 0.0,   vec3(1.0), 0.0,
    vec3(1.00, 0.50, 0.32) * 0.42, vec3(1.00, 0.50, 0.32) * 0.42,
    0.0,
    vec3(0.40, 0.10, 0.05), 0.010, 400.0, 0.9,
    vec3(1.0, 0.5, 0.2), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(1.04, 0.98, 0.94), 1.05,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_END
const Profile PF = Profile(
    vec3(1.0), 0.0,   vec3(1.0), 0.0,
    vec3(0.62, 0.52, 0.95) * 0.38, vec3(0.62, 0.52, 0.95) * 0.38,
    0.0,
    vec3(0.10, 0.07, 0.16), 0.004, 400.0, 0.5,
    vec3(0.8, 0.6, 1.0), 0.0,
    0.0, 1.05,
    NO_WATER,
    vec3(1.0, 0.97, 1.05), 1.0,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_MOON
// Crisp black vacuum: hard white sun, deep shadows, earthshine at night, no fog.
const Profile PF = Profile(
    vec3(1.00, 0.98, 0.95), 3.4,   vec3(0.55, 0.70, 1.00), 0.32,
    vec3(0.62, 0.66, 0.75) * 0.17, vec3(0.45, 0.55, 0.85) * 0.09,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(0.98, 0.99, 1.03), 0.95,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_MARS
// Dusty butterscotch: warm haze, soft-edged shadows, blue sunsets.
const Profile PF = Profile(
    vec3(1.00, 0.93, 0.84), 2.5,   vec3(0.62, 0.62, 0.80), 0.10,
    vec3(0.88, 0.70, 0.58) * 0.40, vec3(0.42, 0.36, 0.48) * 0.08,
    0.85,
    vec3(0.86, 0.62, 0.46), 0.0045, 70.0, 0.75,
    vec3(0.55, 0.68, 1.00), 0.8,
    0.7, 1.0,
    vec3(0.18, 0.16, 0.12), 0.08,
    vec3(1.02, 1.00, 0.97), 0.97,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_EARTH_ORBIT
// Vacuum with blue earthshine bouncing into the shadows.
const Profile PF = Profile(
    vec3(1.00, 0.98, 0.95), 3.3,   vec3(0.50, 0.66, 1.00), 0.30,
    vec3(0.50, 0.66, 1.00) * 0.22, vec3(0.42, 0.52, 0.85) * 0.10,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(0.97, 0.99, 1.04), 0.98,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_LUNAR_ORBIT
const Profile PF = Profile(
    vec3(1.00, 0.98, 0.95), 3.3,   vec3(0.75, 0.78, 0.85), 0.22,
    vec3(0.68, 0.70, 0.76) * 0.18, vec3(0.45, 0.52, 0.80) * 0.09,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(0.98, 0.99, 1.03), 0.96,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_MARS_ORBIT
const Profile PF = Profile(
    vec3(1.00, 0.97, 0.93), 3.0,   vec3(0.95, 0.60, 0.45), 0.20,
    vec3(0.95, 0.62, 0.46) * 0.20, vec3(0.50, 0.42, 0.55) * 0.09,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(1.02, 0.99, 0.97), 0.98,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_MERCURY
// Harsh white sun, almost no fill light, slightly lower exposure so the glare stays readable.
const Profile PF = Profile(
    vec3(1.00, 1.00, 0.98), 4.4,   vec3(0.60, 0.62, 0.70), 0.12,
    vec3(0.62, 0.62, 0.66) * 0.16, vec3(0.40, 0.44, 0.60) * 0.08,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 0.82,
    NO_WATER,
    vec3(1.00, 0.99, 1.01), 0.92,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_VENUS
// Amber haze: diffuse light, faint shadows, thick golden fog.
const Profile PF = Profile(
    vec3(1.00, 0.76, 0.44), 1.5,   vec3(1.00, 0.45, 0.20), 0.10,
    vec3(1.00, 0.70, 0.36) * 0.85, vec3(0.70, 0.34, 0.16) * 0.14,
    0.35,
    vec3(0.95, 0.66, 0.32), 0.016, 120.0, 0.55,
    vec3(1.00, 0.62, 0.25), 0.6,
    1.0, 0.95,
    vec3(0.20, 0.12, 0.05), 0.10,
    vec3(1.05, 0.98, 0.88), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_ASTEROID_BELT
const Profile PF = Profile(
    vec3(1.00, 0.97, 0.92), 3.0,   vec3(0.70, 0.72, 0.85), 0.18,
    vec3(0.62, 0.62, 0.68) * 0.15, vec3(0.40, 0.45, 0.70) * 0.08,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.05,
    NO_WATER,
    vec3(1.00, 0.99, 1.02), 0.96,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_JUPITER_ORBIT
// Distant sun (5 AU) and a tan glow from the giant planet.
const Profile PF = Profile(
    vec3(1.00, 0.96, 0.90), 1.7,   vec3(1.00, 0.84, 0.62), 0.28,
    vec3(1.00, 0.84, 0.64) * 0.22, vec3(0.70, 0.58, 0.48) * 0.11,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.2,
    NO_WATER,
    vec3(1.02, 1.00, 0.97), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_EUROPA
// Ice under Jupiter; below the shell the ocean is a deep, readable blue.
const Profile PF = Profile(
    vec3(0.95, 0.97, 1.00), 1.5,   vec3(1.00, 0.78, 0.55), 0.26,
    vec3(0.60, 0.76, 1.00) * 0.22, vec3(0.45, 0.55, 0.85) * 0.10,
    0.95,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    vec3(0.02, 0.13, 0.32), 0.040,
    vec3(0.96, 1.00, 1.05), 1.02,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_SATURN_ORBIT
const Profile PF = Profile(
    vec3(1.00, 0.96, 0.90), 1.3,   vec3(1.00, 0.90, 0.70), 0.24,
    vec3(1.00, 0.90, 0.70) * 0.20, vec3(0.70, 0.62, 0.50) * 0.10,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.3,
    NO_WATER,
    vec3(1.02, 1.00, 0.96), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_TITAN
// Orange haze: dim, diffuse light through a thick smoggy atmosphere.
const Profile PF = Profile(
    vec3(1.00, 0.72, 0.42), 1.0,   vec3(0.90, 0.62, 0.38), 0.12,
    vec3(0.95, 0.60, 0.30) * 0.62, vec3(0.55, 0.38, 0.22) * 0.12,
    0.30,
    vec3(0.80, 0.50, 0.22), 0.014, 110.0, 0.55,
    vec3(1.00, 0.62, 0.30), 0.5,
    0.9, 1.35,
    vec3(0.12, 0.08, 0.04), 0.09,
    vec3(1.05, 0.97, 0.86), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_ENCELADUS
// Bright ice far from the sun, a faint sparkle haze from the geysers.
const Profile PF = Profile(
    vec3(0.95, 0.97, 1.00), 1.3,   vec3(1.00, 0.92, 0.75), 0.22,
    vec3(0.70, 0.82, 1.00) * 0.24, vec3(0.50, 0.58, 0.85) * 0.10,
    0.9,
    vec3(0.78, 0.88, 1.00), 0.0012, 60.0, 0.4,
    vec3(0.85, 0.92, 1.00), 0.3,
    0.2, 1.25,
    vec3(0.03, 0.16, 0.34), 0.045,
    vec3(0.97, 1.00, 1.05), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_VESSEL
// Inside a travelling vessel: lamp-lit rooms, hard sunlight through the windows.
const Profile PF = Profile(
    vec3(1.00, 0.98, 0.95), 3.0,   vec3(0.60, 0.70, 1.00), 0.20,
    vec3(0.60, 0.66, 0.80) * 0.16, vec3(0.45, 0.52, 0.80) * 0.09,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.1,
    NO_WATER,
    vec3(1.0, 1.0, 1.02), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_HALCYON_ORBIT
// Orbit of the warm star Halcyon: vacuum, golden sunlight, soft warm fill.
const Profile PF = Profile(
    vec3(1.00, 0.88, 0.70), 3.0,   vec3(0.70, 0.66, 0.85), 0.20,
    vec3(0.80, 0.70, 0.62) * 0.18, vec3(0.42, 0.42, 0.70) * 0.09,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(1.02, 1.00, 0.97), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_VIRIDIA
// Viridia: lush, green-teal air (matches its sky profile).
const Profile PF = Profile(
    vec3(1.00, 0.95, 0.80), 2.8,   vec3(0.60, 0.85, 0.80), 0.16,
    vec3(0.58, 0.90, 0.72) * 0.55, vec3(0.30, 0.48, 0.46) * 0.09,
    0.85,
    vec3(0.58, 0.84, 0.70), 0.0035, 80.0, 0.6,
    vec3(1.00, 0.80, 0.45), 0.9,
    0.8, 1.0,
    vec3(0.04, 0.26, 0.22), 0.05,
    vec3(0.98, 1.03, 0.98), 1.12,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_NERIDIA
// Neridia: ocean world, sea-blue air, clear tropical water.
const Profile PF = Profile(
    vec3(1.00, 0.96, 0.86), 2.9,   vec3(0.60, 0.72, 1.00), 0.18,
    vec3(0.55, 0.78, 1.00) * 0.55, vec3(0.32, 0.44, 0.72) * 0.09,
    0.88,
    vec3(0.62, 0.80, 0.96), 0.0025, 70.0, 0.6,
    vec3(1.00, 0.70, 0.45), 0.9,
    0.7, 1.0,
    vec3(0.03, 0.30, 0.42), 0.035,
    vec3(0.97, 1.01, 1.04), 1.1,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_AETHERIS
// Aetheris: pastel violet light.
const Profile PF = Profile(
    vec3(1.00, 0.92, 0.95), 2.6,   vec3(0.80, 0.72, 1.00), 0.22,
    vec3(0.80, 0.72, 1.00) * 0.60, vec3(0.42, 0.38, 0.70) * 0.10,
    0.75,
    vec3(0.86, 0.78, 1.00), 0.0025, 140.0, 0.6,
    vec3(1.00, 0.62, 0.80), 1.0,
    0.9, 1.0,
    vec3(0.10, 0.18, 0.40), 0.05,
    vec3(1.02, 0.99, 1.04), 1.08,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_VULKAR
// Vulkar: volcanic, ember light, ash haze.
const Profile PF = Profile(
    vec3(1.00, 0.70, 0.48), 1.8,   vec3(1.00, 0.40, 0.18), 0.16,
    vec3(1.00, 0.48, 0.26) * 0.34, vec3(0.70, 0.26, 0.12) * 0.12,
    0.75,
    vec3(0.42, 0.18, 0.10), 0.010, 90.0, 0.6,
    vec3(1.00, 0.45, 0.15), 0.8,
    0.9, 1.05,
    vec3(0.20, 0.08, 0.04), 0.12,
    vec3(1.06, 0.97, 0.90), 1.05,
    WARM_LAMP, 0.0);

// ---- Stage 6 (0.6.0). Colours follow each place's sky profile (assets/starhaven/skies/<id>.json) and its in-game fog.

#elif DIM_PROFILE == PROFILE_ELYSIAN_ORBIT || DIM_PROFILE == PROFILE_DEEP_ELYSIAN
// Vacuum under the blue-white Elysian star (its orbit, and the ark Amaranth's place): crisp light, cool fill.
const Profile PF = Profile(
    vec3(0.92, 0.97, 1.00), 3.2,   vec3(0.62, 0.78, 1.00), 0.24,
    vec3(0.62, 0.80, 1.00) * 0.18, vec3(0.42, 0.52, 0.85) * 0.09,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(0.97, 1.00, 1.04), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_ZEPHYRIA
// Zephyria: layered sky world, high bright air, pale cloud haze between the levels.
const Profile PF = Profile(
    vec3(1.00, 0.97, 0.94), 2.9,   vec3(0.66, 0.76, 1.00), 0.16,
    vec3(0.80, 0.86, 1.00) * 0.55, vec3(0.40, 0.44, 0.66) * 0.09,
    0.85,
    vec3(0.92, 0.86, 0.94), 0.0022, 150.0, 0.6,
    vec3(1.00, 0.78, 0.86), 0.9,
    0.8, 1.0,
    vec3(0.06, 0.22, 0.34), 0.05,
    vec3(1.01, 1.00, 1.02), 1.08,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_AURORA
// Aurora: breathable glowing forest, teal-green air; the glow plants carry the night.
const Profile PF = Profile(
    vec3(0.96, 0.99, 1.00), 2.7,   vec3(0.58, 0.95, 0.85), 0.20,
    vec3(0.56, 0.90, 0.80) * 0.52, vec3(0.30, 0.52, 0.55) * 0.11,
    0.85,
    vec3(0.62, 0.86, 0.82), 0.0030, 90.0, 0.6,
    vec3(0.80, 1.00, 0.90), 0.8,
    0.8, 1.0,
    vec3(0.04, 0.24, 0.24), 0.05,
    vec3(0.98, 1.02, 1.00), 1.10,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_PELAGIA
// Pelagia: tropical ocean world under a big sun, clear turquoise water.
const Profile PF = Profile(
    vec3(1.00, 0.98, 0.94), 3.0,   vec3(0.60, 0.80, 1.00), 0.16,
    vec3(0.62, 0.86, 1.00) * 0.55, vec3(0.30, 0.45, 0.60) * 0.09,
    0.9,
    vec3(0.70, 0.90, 0.98), 0.0020, 80.0, 0.6,
    vec3(1.00, 0.86, 0.62), 0.9,
    0.8, 1.0,
    vec3(0.02, 0.30, 0.34), 0.035,
    vec3(0.99, 1.01, 1.02), 1.10,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_OBSIDIAN_ORBIT
// Vacuum under the orange Obsidian star: hot amber light, dark fill.
const Profile PF = Profile(
    vec3(1.00, 0.72, 0.48), 3.1,   vec3(0.72, 0.56, 0.48), 0.18,
    vec3(0.80, 0.56, 0.40) * 0.16, vec3(0.40, 0.30, 0.30) * 0.08,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(1.03, 0.99, 0.95), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_FERRUS
// Ferrus: metallic world, rust haze, a big orange sun low in the sky.
const Profile PF = Profile(
    vec3(1.00, 0.74, 0.52), 2.4,   vec3(0.70, 0.60, 0.62), 0.12,
    vec3(0.86, 0.62, 0.48) * 0.42, vec3(0.44, 0.34, 0.34) * 0.09,
    0.85,
    vec3(0.66, 0.42, 0.30), 0.0040, 80.0, 0.7,
    vec3(1.00, 0.58, 0.34), 0.8,
    0.7, 1.0,
    vec3(0.14, 0.10, 0.08), 0.08,
    vec3(1.04, 0.99, 0.94), 0.95,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_TEMPEST
// Tempest: storm world, steel-blue overcast, soft shadows; the storm darkens the game's own fog further.
const Profile PF = Profile(
    vec3(0.90, 0.92, 1.00), 1.6,   vec3(0.55, 0.62, 0.85), 0.14,
    vec3(0.52, 0.60, 0.72) * 0.50, vec3(0.30, 0.34, 0.48) * 0.10,
    0.55,
    vec3(0.30, 0.36, 0.44), 0.0050, 90.0, 0.8,
    vec3(0.70, 0.78, 1.00), 0.5,
    0.6, 1.05,
    vec3(0.06, 0.14, 0.20), 0.07,
    vec3(0.97, 1.00, 1.04), 0.92,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_INFERNUM
// Infernum: furnace world, smoke haze lit from below by fissures, a huge orange sun.
const Profile PF = Profile(
    vec3(1.00, 0.66, 0.40), 2.0,   vec3(1.00, 0.42, 0.20), 0.18,
    vec3(1.00, 0.50, 0.28) * 0.34, vec3(0.70, 0.28, 0.14) * 0.13,
    0.75,
    vec3(0.40, 0.20, 0.12), 0.0100, 90.0, 0.65,
    vec3(1.00, 0.45, 0.15), 0.8,
    0.9, 1.05,
    vec3(0.20, 0.08, 0.04), 0.12,
    vec3(1.06, 0.97, 0.90), 1.05,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_NYX_ORBIT || DIM_PROFILE == PROFILE_EREBUS
// Vacuum by the dim violet Nyx (its orbit, and Erebus beside it): faint violet light, deep shadows, black sky.
const Profile PF = Profile(
    vec3(0.80, 0.74, 1.00), 1.8,   vec3(0.62, 0.56, 0.95), 0.22,
    vec3(0.60, 0.54, 0.95) * 0.14, vec3(0.38, 0.34, 0.70) * 0.09,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.05,
    NO_WATER,
    vec3(0.99, 0.98, 1.04), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_NOCTIS
// Noctis: eternal dusk under a violet sun; the bioluminescent forest is the light.
const Profile PF = Profile(
    vec3(0.80, 0.72, 1.00), 1.2,   vec3(0.55, 0.50, 0.95), 0.22,
    vec3(0.50, 0.44, 0.85) * 0.36, vec3(0.32, 0.30, 0.66) * 0.14,
    0.6,
    vec3(0.24, 0.20, 0.40), 0.0040, 90.0, 0.7,
    vec3(0.80, 0.60, 1.00), 0.6,
    0.6, 1.10,
    vec3(0.04, 0.10, 0.24), 0.06,
    vec3(0.99, 0.98, 1.04), 1.10,
    WARM_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_GLACIUS
// Glacius: ice world, pale lilac light on snow, cold blue shadows, thin frost haze.
const Profile PF = Profile(
    vec3(0.92, 0.88, 1.00), 2.2,   vec3(0.62, 0.66, 1.00), 0.18,
    vec3(0.70, 0.78, 1.00) * 0.40, vec3(0.40, 0.46, 0.80) * 0.11,
    0.9,
    vec3(0.74, 0.78, 0.92), 0.0025, 90.0, 0.6,
    vec3(0.86, 0.80, 1.00), 0.6,
    0.6, 0.95,
    vec3(0.06, 0.16, 0.30), 0.05,
    vec3(0.98, 1.00, 1.04), 0.95,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_UMBRA
// Umbra: dark world under a faint violet sun, almost no air: sharp shadows, little fill.
const Profile PF = Profile(
    vec3(0.80, 0.74, 1.00), 1.6,   vec3(0.52, 0.48, 0.85), 0.16,
    vec3(0.46, 0.42, 0.70) * 0.16, vec3(0.28, 0.26, 0.50) * 0.08,
    1.0,
    vec3(0.10, 0.09, 0.16), 0.0008, 60.0, 0.8,
    vec3(0.70, 0.60, 1.00), 0.3,
    0.0, 1.10,
    NO_WATER,
    vec3(0.99, 0.98, 1.03), 0.95,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_DEEP_SOL
// The Outer Belt Graveyard: vacuum 11 au from the Sun, small hard sunlight, dark shadows.
const Profile PF = Profile(
    vec3(1.00, 0.98, 0.95), 2.4,   vec3(0.50, 0.56, 0.70), 0.12,
    vec3(0.50, 0.56, 0.70) * 0.10, vec3(0.30, 0.34, 0.50) * 0.06,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.05,
    NO_WATER,
    vec3(0.98, 0.99, 1.02), 0.95,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_DEEP_HALCYON
// Threshold Station in the Halcyon system: vacuum, golden light (as Halcyon orbit, a little dimmer).
const Profile PF = Profile(
    vec3(1.00, 0.88, 0.70), 2.7,   vec3(0.70, 0.66, 0.85), 0.18,
    vec3(0.80, 0.70, 0.62) * 0.15, vec3(0.42, 0.42, 0.70) * 0.08,
    1.0,
    vec3(0.0), 0.0, 100.0, 1.0,
    vec3(1.0), 0.0,
    0.0, 1.0,
    NO_WATER,
    vec3(1.02, 1.00, 0.97), 1.0,
    HAB_LAMP, 0.0);

#elif DIM_PROFILE == PROFILE_EMBER_NEBULA
// The Ember Nebula: glowing ember gas all around: warm diffuse light, an ember haze far out.
const Profile PF = Profile(
    vec3(1.00, 0.70, 0.48), 2.2,   vec3(1.00, 0.52, 0.32), 0.24,
    vec3(1.00, 0.56, 0.36) * 0.28, vec3(0.70, 0.34, 0.22) * 0.14,
    0.8,
    vec3(0.52, 0.22, 0.12), 0.0018, 400.0, 0.8,
    vec3(1.00, 0.52, 0.28), 0.6,
    0.0, 1.0,
    NO_WATER,
    vec3(1.04, 0.98, 0.94), 1.05,
    HAB_LAMP, 0.0);

#else
// Overworld (and any dimension without its own entry): warm sun, blue sky light, gentle haze.
const Profile PF = Profile(
    vec3(1.00, 0.92, 0.80), 3.0,   vec3(0.55, 0.66, 1.00), 0.20,
    vec3(0.56, 0.70, 1.00) * 0.52, vec3(0.34, 0.44, 0.80) * 0.10,
    0.9,
    vec3(0.72, 0.84, 1.00), 0.0004, 90.0, 1.0,
    vec3(1.00, 0.58, 0.32), 1.0,
    0.5, 1.0,
    vec3(0.04, 0.22, 0.32), 0.055,
    vec3(1.0, 1.0, 1.0), 1.15,
    WARM_LAMP, 1.0);
#endif

#endif
