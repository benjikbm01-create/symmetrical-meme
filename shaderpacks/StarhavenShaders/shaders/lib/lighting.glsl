#ifndef SH_LIGHTING_GLSL
#define SH_LIGHTING_GLSL 1

// Starhaven Shaders - the lighting model used by every lit gbuffers program.
// Original work, part of the Starhaven mod. See LICENSE.
//
// Light = sun/moon (with shadows) + sky light (vanilla sky light level, tinted by the profile) + block light
//       + held light (DYNAMIC_LIGHTS) + a small floor that keeps every place readable + emission.

uniform mat4 gbufferModelViewInverse;
uniform int heldBlockLightValue;
uniform int heldBlockLightValue2;

struct Surface {
    vec3 albedo;      // linear
    vec3 normal;      // view space
    vec3 viewPos;
    vec2 light;       // x block light, y sky light, 0..1
    float ao;         // 1 = open
    float emission;   // 0..1 (how strongly the surface glows)
    float foliage;    // 1 = thin plant: light wraps around it
};

vec3 blockLightColor() { return PF.blockLight; }

float heldLight(vec3 viewPos) {
#if DYNAMIC_LIGHTS == 1
    float level = float(max(heldBlockLightValue, heldBlockLightValue2));
    if (level <= 0.0) return 0.0;
    float reach = level * DYNAMIC_LIGHT_RANGE;
    float d = length(viewPos);
    float f = sat01(1.0 - d / reach);
    return f * f * (level / 15.0);
#else
    return 0.0;
#endif
}

// shadow: 1 lit, 0 shadowed, < 0 unknown (outside the shadow map / shadows off)
vec3 shade(Surface s, float shadow) {
    vec3 L = normalize(shadowLightPosition);
    vec3 up = normalize(upPosition);
    float NdotL = dot(s.normal, L);
    float diffuse = mix(max(NdotL, 0.0), 0.35 + 0.45 * abs(NdotL), s.foliage);

    float sky = s.light.y;
    // where the shadow map does not reach, the sky light level stands in for it
    float fallback = smoothstep(0.80, 0.97, sky);
    float sh = shadow < 0.0 ? fallback : shadow;
    sh = mix(1.0, sh, PF.shadowStrength);
    // deep inside caves no sunlight ever leaks in, whatever the shadow map says
    sh *= smoothstep(0.02, 0.25, sky);

    float aoA = mix(1.0, s.ao, AO_STRENGTH);
    vec3 direct = directLightColor() * diffuse * sh * mix(1.0, aoA, 0.4);

    float upness = dot(s.normal, up) * 0.5 + 0.5;
    vec3 ambient = ambientSkyColor() * (sky * sky) * (0.65 + 0.35 * upness) * aoA;
    // in hazy atmospheres light leaking into shadow is coloured by the fog
    ambient += PF.fogColor * PF.fogDensity * 6.0 * sky * dayFactor() * aoA;

    float bl = max(s.light.x, heldLight(s.viewPos));
    vec3 block = blockLightColor() * (pow(bl, 4.0) * 1.1 + bl * 0.06) * BLOCKLIGHT_STRENGTH * aoA;

    float floorLight = (0.022 + 0.035 * screenBrightness) * MIN_LIGHT + nightVision * 0.35;
    vec3 base = vec3(floorLight) * mix(vec3(0.85, 0.9, 1.0), vec3(1.0), sky) * aoA;

    vec3 color = s.albedo * (direct + ambient + block + base);
    color += s.albedo * s.emission * 2.0 * EMISSIVE_STRENGTH;
    return color;
}

// Light value in 0..1 from the raw lightmap coordinate.
vec2 lightLevels(vec2 lm) { return clamp((lm - 1.0 / 32.0) * (32.0 / 30.0), 0.0, 1.0); }

#endif
