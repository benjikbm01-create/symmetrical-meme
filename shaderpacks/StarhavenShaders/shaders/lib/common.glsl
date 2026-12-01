#ifndef SH_COMMON_GLSL
#define SH_COMMON_GLSL 1

// Starhaven Shaders - shared helpers (colour, time of day, exposure, tone curve).
// Original work, part of the Starhaven mod. See LICENSE.

#include "/lib/settings.glsl"
#include "/lib/profiles.glsl"

uniform vec3 sunPosition;
uniform vec3 upPosition;
uniform vec3 shadowLightPosition;
uniform ivec2 eyeBrightnessSmooth;
uniform float rainStrength;
uniform float nightVision;
uniform float screenBrightness;
uniform float frameTimeCounter;
uniform int frameCounter;
uniform int isEyeInWater;
uniform vec3 fogColor;
uniform vec3 skyColor;

const float PI = 3.14159265;

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec3 toLinear(vec3 c) { return pow(max(c, 0.0), vec3(2.2)); }
vec3 toDisplay(vec3 c) { return pow(max(c, 0.0), vec3(1.0 / 2.2)); }
float sat01(float x) { return clamp(x, 0.0, 1.0); }

// Cheap hash for dithering (stable per pixel, changes each frame).
float hash12(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1137, 0.0973));
    q += dot(q, q.yzx + 31.32);
    return fract((q.x + q.y) * q.z);
}
float pixelNoise(vec2 fragCoord) { return hash12(fragCoord + float(frameCounter % 64) * vec2(7.13, 3.71)); }

// --- time of day (view-space vectors, valid in every program) ----------------------------------------------------
float sunHeight() { return dot(normalize(sunPosition), normalize(upPosition)); }
float dayFactor() { return smoothstep(-0.10, 0.12, sunHeight()); }
float twilightFactor() { float h = sunHeight(); return (1.0 - smoothstep(0.02, 0.38, abs(h))) * step(-0.25, h); }

// Colour of the light coming from the shadow-casting body now (sun by day, moon / planet shine by night).
vec3 directLightColor() {
    float h = sunHeight();
    float day = dayFactor();
    vec3 sun = PF.sunColor * PF.sunIntensity * 0.65;
    // low sun: tint towards the scattering colour (warm on Earth, blue on Mars)
    sun *= mix(vec3(1.0), PF.scatterColor * 1.1, twilightFactor() * PF.scatter * 0.65 * SCATTERING_STRENGTH);
    vec3 night = PF.nightColor * PF.nightIntensity * 0.65;
    vec3 c = mix(night, sun, day);
    // fade out while the light swaps from sun to moon at the horizon, and under rain
    c *= smoothstep(0.015, 0.09, abs(h));
    c *= 1.0 - rainStrength * 0.6;
    return c;
}

vec3 ambientSkyColor() {
    vec3 c = mix(PF.ambientNight, PF.ambientDay, dayFactor()) * 0.8;
    return c * (1.0 - rainStrength * 0.25);
}

// --- exposure and tone curve ----------------------------------------------------------------------------------------
// Exposure follows how bright the place around the eye is (sky light by day, lamp light), so caves, habitats and
// nights stay readable without blowing out daylight.
float sceneExposure() {
    float e = EXPOSURE * PF.exposure;
#if AUTO_EXPOSURE == 1
    float eyeSky = eyeBrightnessSmooth.y / 240.0;
    float eyeBlock = eyeBrightnessSmooth.x / 240.0;
    float level = max(0.12 + 0.88 * eyeSky * mix(0.25, 1.0, dayFactor()), eyeBlock * 0.75);
    e *= 1.0 / mix(level, 1.0, 0.42);
#endif
    return e;
}

// Tone curve: identity up to TONE_KNEE (so everything dim or mid-bright keeps its value, and sky colours pass through
// untouched), then a smooth shoulder that approaches 1.
const float TONE_KNEE = 0.6;
vec3 toneCurve(vec3 x) {
    vec3 d = max(x - TONE_KNEE, 0.0);
    return min(x, vec3(TONE_KNEE)) + (1.0 - TONE_KNEE) * d / (d + (1.0 - TONE_KNEE));
}
vec3 inverseToneCurve(vec3 y) {
    y = min(y, vec3(0.985));
    vec3 t = max(y - TONE_KNEE, 0.0) / (1.0 - TONE_KNEE);
    return min(y, vec3(TONE_KNEE)) + t * (1.0 - TONE_KNEE) / (1.0 - t);
}

// colortex0 holds HDR scene light gamma-encoded (pow 1/2.2, values may exceed 1). Blending then happens in the same
// space as in vanilla Minecraft, so Starhaven's layered, additive sky looks exactly as it does without shaders, and
// glass and water blend over the world as players know them.
vec3 encodeScene(vec3 lin) { return pow(max(lin, 0.0), vec3(1.0 / 2.2)); }
vec3 decodeScene(vec3 enc) { return pow(max(enc, 0.0), vec3(2.2)); }

// Finished display colours (Starhaven's celestial renderer, the vanilla sky, outlines and overlays) -> encoded scene
// value that the final pass turns back into the same display colour. Below the knee (display 0.79) this is a plain
// scale, so blending of sky layers stays exact; above it the tone curve is undone per channel but limited, because sky
// layers are drawn with alpha and additive blending and a full inverse would turn pale texels (one channel at 1.0)
// into wildly saturated HDR values. CELESTIAL_GLOW lets the brightest points feed the bloom.
vec3 displayToScene(vec3 display) {
    vec3 lin = toLinear(display);
    return encodeScene(min(inverseToneCurve(lin), vec3(1.3)) / sceneExposure());
}
vec3 skyToScene(vec3 display) {
    vec3 enc = displayToScene(display);
#if CELESTIAL_EFFECTS == 1
    float hot = smoothstep(0.88, 1.0, max(display.r, max(display.g, display.b)));
    enc *= 1.0 + hot * 0.25 * CELESTIAL_GLOW;
#endif
    return enc;
}

// --- the vanilla overworld sky, redrawn as a smooth gradient (display colours) ------------------------------------
// Used by the sky pass and as the colour distant overworld terrain fades into, so far hills melt into the sky.
vec3 overworldSky(vec3 viewDir) {
    float h = dot(viewDir, normalize(upPosition));
    vec3 zenith = skyColor * vec3(0.86, 0.94, 1.1);
    vec3 sky = mix(fogColor, zenith, 1.0 - exp(-max(h, 0.0) * 7.0));
#if CELESTIAL_EFFECTS == 1
    // a soft halo around the sun, warm when it is low
    float toSun = sat01(dot(viewDir, normalize(sunPosition)));
    vec3 halo = mix(vec3(1.0, 0.95, 0.85), PF.scatterColor, twilightFactor());
    sky += halo * pow(toSun, 12.0) * 0.18 * dayFactor() * SCATTERING_STRENGTH;
    sky += PF.scatterColor * twilightFactor() * pow(toSun, 3.0) * 0.12 * (1.0 - smoothstep(0.0, 0.4, h)) * SCATTERING_STRENGTH;
#endif
    return sky;
}

// --- octahedral normal packing (for the water/reflection buffer) ----------------------------------------------------
vec2 encodeNormal(vec3 n) {
    n /= abs(n.x) + abs(n.y) + abs(n.z);
    vec2 e = n.z >= 0.0 ? n.xy : (1.0 - abs(n.yx)) * vec2(n.x >= 0.0 ? 1.0 : -1.0, n.y >= 0.0 ? 1.0 : -1.0);
    return e * 0.5 + 0.5;
}
vec3 decodeNormal(vec2 e) {
    e = e * 2.0 - 1.0;
    vec3 n = vec3(e, 1.0 - abs(e.x) - abs(e.y));
    if (n.z < 0.0) n.xy = (1.0 - abs(n.yx)) * vec2(n.x >= 0.0 ? 1.0 : -1.0, n.y >= 0.0 ? 1.0 : -1.0);
    return normalize(n);
}

#endif
