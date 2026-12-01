#ifndef SH_SHADOWS_GLSL
#define SH_SHADOWS_GLSL 1

// Starhaven Shaders - shadow map distortion and filtering.
// Original work, part of the Starhaven mod. See LICENSE.

// Spend shadow-map texels near the player: positions are pulled towards the centre by a factor that grows with
// distance (1 at the centre, ~1/SHADOW_BEND at the edge).
const float SHADOW_BEND = 0.86;

vec2 bendShadow(vec2 p) {
    float d = length(p);
    return p / (d * SHADOW_BEND + (1.0 - SHADOW_BEND));
}
float shadowBendScale(vec2 p) { // texel magnification at p (for the filter radius and the bias)
    float d = length(p);
    return d * SHADOW_BEND + (1.0 - SHADOW_BEND);
}

#ifdef USE_SHADOW_SAMPLING
uniform sampler2DShadow shadowtex1;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;

#if SHADOW_FILTER == 0
const int SHADOW_TAPS = 1;
#elif SHADOW_FILTER == 1
const int SHADOW_TAPS = 4;
#elif SHADOW_FILTER == 2
const int SHADOW_TAPS = 8;
#else
const int SHADOW_TAPS = 16;
#endif

// playerPos: position relative to the camera in world orientation; worldNormal: surface normal in world orientation.
// Returns 1 for fully lit, 0 for fully shadowed. Outside the shadow map it returns -1 (the caller falls back to sky
// light, and fades towards that fallback near the end of the shadow distance so the edge never shows).
float sampleShadow(vec3 playerPos, vec3 worldNormal, float NdotL, float noise) {
    float dist = length(playerPos);
    if (dist > shadowDistance * 0.98) return -1.0;
    // normal offset bias: larger texels far away and on grazing faces
    vec4 sp = shadowProjection * (shadowModelView * vec4(playerPos, 1.0));
    float bend = shadowBendScale(sp.xy);
    float texel = 2.0 * shadowDistance / float(shadowMapResolution) * bend;
    vec3 offsetPos = playerPos + worldNormal * texel * (1.2 + 2.0 * (1.0 - abs(NdotL)));
    sp = shadowProjection * (shadowModelView * vec4(offsetPos, 1.0));
    sp.xy = bendShadow(sp.xy);
    vec3 uvz = sp.xyz * 0.5 + 0.5;
    uvz.z -= 0.00025 * bend;
    if (any(lessThan(uvz.xy, vec2(0.0))) || any(greaterThan(uvz.xy, vec2(1.0)))) return -1.0;

    // penumbra of SHADOW_SOFTNESS * 0.09 blocks, converted to shadow-map space (never below one texel)
    float radius = max(SHADOW_SOFTNESS * 0.09 * 0.5 / shadowDistance / bend, 1.0 / float(shadowMapResolution));
    if (SHADOW_TAPS == 1) return texture(shadowtex1, uvz);

    float lit = 0.0;
    float angle = noise * 6.2831853;
    for (int i = 0; i < SHADOW_TAPS; i++) {
        // golden-angle spiral, rotated per pixel; the noise is hidden by the soft edge
        float r = sqrt((float(i) + 0.5) / float(SHADOW_TAPS));
        float a = angle + float(i) * 2.3999632;
        vec2 o = vec2(cos(a), sin(a)) * r * radius;
        lit += texture(shadowtex1, vec3(uvz.xy + o, uvz.z));
    }
    return lit / float(SHADOW_TAPS);
}
#endif

#endif
