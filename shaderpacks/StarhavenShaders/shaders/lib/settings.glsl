#ifndef SH_SETTINGS_GLSL
#define SH_SETTINGS_GLSL 1

// Starhaven Shaders - user settings.
// Every option here appears on the settings screen (see shaders.properties and lang/en_us.lang).
// Original work, part of the Starhaven mod. See LICENSE.

// ---------------------------------------------------------------- shadows
#define SHADOWS 1                   // [0 1]
const int shadowMapResolution = 2048; // [1024 1536 2048 3072 4096]
const float shadowDistance = 112.0;   // [64.0 80.0 96.0 112.0 128.0 160.0 192.0 256.0]
const float shadowDistanceRenderMul = 1.0;
const bool shadowHardwareFiltering = true;
// Starhaven draws its own sun on the vanilla path, so shadows must not tilt away from it.
const float sunPathRotation = 0.0;
#define SHADOW_FILTER 2             // [0 1 2 3]
#define SHADOW_SOFTNESS 1.0         // [0.0 0.5 1.0 1.5 2.0 3.0]
#define DH_SHADOWS 0                // [0 1]

// ---------------------------------------------------------------- lighting
#define AO_STRENGTH 0.8             // [0.0 0.2 0.4 0.6 0.8 1.0]
#define EMISSIVE_STRENGTH 1.0       // [0.0 0.5 0.75 1.0 1.25 1.5 2.0 3.0]
#define DYNAMIC_LIGHTS 1            // [0 1]
#define DYNAMIC_LIGHT_RANGE 1.0     // [0.5 0.75 1.0 1.25 1.5]
#define MIN_LIGHT 1.0               // [0.5 1.0 1.5 2.0 3.0]
#define BLOCKLIGHT_STRENGTH 1.0     // [0.6 0.8 1.0 1.2 1.4]

// ---------------------------------------------------------------- atmosphere
#define ATMOSPHERE 1                // [0 1]
#define SCATTERING_STRENGTH 1.0     // [0.0 0.5 0.75 1.0 1.25 1.5 2.0]
#define FOG_DENSITY 1.0             // [0.25 0.5 0.75 1.0 1.25 1.5 2.0]
#define VOLUMETRICS 1               // [0 1 2]
#define VOLUMETRIC_STRENGTH 1.0     // [0.25 0.5 0.75 1.0 1.5 2.0]

// ---------------------------------------------------------------- sky
#define CELESTIAL_EFFECTS 1         // [0 1]
#define CELESTIAL_GLOW 1.0          // [0.0 0.5 1.0 1.5 2.0]

// ---------------------------------------------------------------- water and glass
#define REFLECTIONS 1               // [0 1 2]
#define WATER_WAVES 1               // [0 1]
#define WATER_CLARITY 1.0           // [0.5 0.75 1.0 1.25 1.5]

// ---------------------------------------------------------------- camera
#define BLOOM 1                     // [0 1]
#define BLOOM_STRENGTH 1.0          // [0.25 0.5 0.75 1.0 1.25 1.5 2.0]
#define EXPOSURE 1.0                // [0.6 0.7 0.8 0.9 1.0 1.1 1.2 1.35 1.5 1.75 2.0]
#define AUTO_EXPOSURE 1             // [0 1]
#define SATURATION 1.0              // [0.0 0.5 0.75 0.9 1.0 1.1 1.2 1.35 1.5]
#define VIBRANCE 1.0                // [0.0 0.5 1.0 1.5 2.0]
#define CONTRAST 1.0                // [0.8 0.9 1.0 1.1 1.2]
#define VIGNETTE 1                  // [0 1]

#endif
