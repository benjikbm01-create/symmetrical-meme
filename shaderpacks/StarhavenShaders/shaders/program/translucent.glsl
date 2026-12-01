// Starhaven Shaders - translucent terrain (water, ice, glass, habitat and vessel windows) and translucent held items.
// Original work, part of the Starhaven mod. See LICENSE.
//
// Water gets gentle animated waves, a stylized sky reflection, a sun glint and (REFLECTIONS 2) screen-space
// reflections in the composite pass. Glass keeps its own colour and transparency: only a faint edge sheen is added so
// habitat windows and cockpit glass stay clear to look through.

#define KIND_WATER_PASS 1
#define KIND_HAND_WATER 2

#define ID_WATER    10001
#define ID_ICE      10002
#define ID_GLASS    10003
#define ID_METHANE  10004

#include "/lib/common.glsl"

// ====================================================================================================== vertex
#ifdef STAGE_VERTEX

out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out vec3 viewPos;
out vec3 viewNormal;
flat out int blockId;

in vec4 mc_Entity;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    viewPos = vp.xyz;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);
#if PROGRAM_KIND == KIND_WATER_PASS
    blockId = int(mc_Entity.x + 0.5);
#else
    blockId = 0;
#endif
    gl_Position = gl_ProjectionMatrix * vp;
}

#endif

// ====================================================================================================== fragment
#ifdef STAGE_FRAGMENT

#if SHADOWS == 1 && PROGRAM_KIND == KIND_WATER_PASS
#define USE_SHADOW_SAMPLING 1
#endif
#include "/lib/shadows.glsl"
#include "/lib/lighting.glsl"

uniform sampler2D gtexture;
uniform vec3 cameraPosition;
uniform float fogStart;
uniform float fogEnd;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewPos;
in vec3 viewNormal;
flat in int blockId;

/* RENDERTARGETS: 0,4,1 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outWater;
layout(location = 2) out vec4 outData;

// Height-field slope of a few crossing swells (world xz, blocks). Returns d(height)/dx, d(height)/dz.
vec2 waveSlope(vec2 p, float t) {
    vec2 g = vec2(0.0);
    // direction, wavelength (blocks), amplitude, speed
    vec4 w0 = vec4(normalize(vec2( 1.0,  0.35)), 7.0, 0.050);
    vec4 w1 = vec4(normalize(vec2(-0.45, 1.0)),  4.3, 0.035);
    vec4 w2 = vec4(normalize(vec2( 0.8, -0.9)),  2.6, 0.020);
    vec4 w3 = vec4(normalize(vec2(-1.0, -0.2)),  1.5, 0.012);
    vec4 ws[4] = vec4[4](w0, w1, w2, w3);
    float speeds[4] = float[4](0.9, 1.2, 1.6, 2.1);
    for (int i = 0; i < 4; i++) {
        float k = 6.2831853 / ws[i].z;
        float ph = dot(ws[i].xy, p) * k + t * speeds[i] * 1.3;
        g += ws[i].xy * (ws[i].w * k * cos(ph));
    }
    return g;
}

// The sky as seen in a reflection: Starhaven's horizon colour near the horizon, the zenith colour above.
vec3 reflectedSky(vec3 R, float skyAccess) {
    vec3 up = normalize(upPosition);
    float h = dot(R, up);
    vec3 zenith = PF.overworldSky > 0.5 ? skyColor : mix(fogColor, skyColor, 0.5) * 0.6;
    // stylized: even grazing reflections lean towards the zenith colour, so far water stays blue, not white
    vec3 sky = mix(fogColor, zenith, smoothstep(-0.15, 0.3, h));
    vec3 scene = decodeScene(displayToScene(sky));
    return scene * skyAccess;
}

void main() {
    vec4 tex = texture(gtexture, texcoord);
    vec4 albedo = vec4(tex.rgb * glcolor.rgb, tex.a);
#if PROGRAM_KIND == KIND_WATER_PASS
    float ao = glcolor.a;
#else
    float ao = 1.0;
    albedo.a *= glcolor.a;
#endif
    if (albedo.a < 0.02) discard;

    bool isWater = blockId == ID_WATER || blockId == ID_METHANE;
    bool isIce = blockId == ID_ICE;

    vec3 n = normalize(viewNormal);
    if (!gl_FrontFacing) n = -n;
    vec3 V = normalize(viewPos);
    vec3 up = normalize(upPosition);
    vec3 playerPos = mat3(gbufferModelViewInverse) * viewPos + gbufferModelViewInverse[3].xyz;
    vec2 light = lightLevels(lmcoord);

    float reflectivity = 0.0;
    if (isWater) {
        // calmer, clearer, slightly deeper-coloured water
        albedo.rgb = mix(albedo.rgb, albedo.rgb * vec3(0.75, 0.9, 1.0), 0.35);
        albedo.a = clamp(albedo.a * 0.85 / WATER_CLARITY, 0.30, 0.92);
#if WATER_WAVES == 1
        if (dot(n, up) > 0.5) {
            vec2 g = waveSlope(playerPos.xz + cameraPosition.xz, frameTimeCounter);
            vec3 worldN = normalize(vec3(-g.x, 1.0, -g.y));
            n = normalize(mat3(gl_ModelViewMatrix) * worldN);
        }
#endif
        reflectivity = 1.0;
    } else if (isIce) {
        reflectivity = 0.45;
    } else {
        reflectivity = 0.12; // glass and other translucent blocks: a faint sheen only
    }

    Surface s;
    s.albedo = toLinear(albedo.rgb);
    s.normal = n;
    s.viewPos = viewPos;
    s.light = light;
    s.ao = ao;
    s.emission = 0.0;
    s.foliage = 0.0;

    float shadow = -1.0;
#ifdef USE_SHADOW_SAMPLING
    float NdotL = dot(normalize(viewNormal), normalize(shadowLightPosition));
    if (NdotL > 0.0) {
        vec3 worldNormal = mat3(gbufferModelViewInverse) * normalize(viewNormal);
        shadow = sampleShadow(playerPos, worldNormal, NdotL, hash12(gl_FragCoord.xy));
    } else {
        shadow = 0.0;
    }
#endif
    vec3 color = shade(s, shadow);
    float alpha = albedo.a;

#if REFLECTIONS >= 1
    if (reflectivity > 0.0 && isEyeInWater != 1) {
        vec3 R = reflect(V, n);
        float cosV = sat01(dot(-V, n));
        float fresnel = 0.03 + 0.97 * pow(1.0 - cosV, 5.0);
        fresnel = min(fresnel, 0.6) * reflectivity;
        vec3 refl = reflectedSky(R, light.y * light.y);
        // a sharp, stylized glint of the sun / moon on the surface
        float glint = pow(sat01(dot(R, normalize(shadowLightPosition))), isWater ? 320.0 : 90.0);
        vec3 spec = directLightColor() * glint * (isWater ? 6.0 : 1.5) * max(shadow < 0.0 ? light.y : shadow, 0.0) * reflectivity;
        color = mix(color, refl, fresnel) + spec;
        alpha = mix(alpha, 1.0, fresnel * (isWater ? 0.75 : 0.35)) ;
        alpha = max(alpha, sat01(luma(spec)));
    }
#endif

    outColor = vec4(encodeScene(color), alpha);
    // reflection buffer: normal, "water" mask for screen-space reflections, opaque so it replaces what was behind
    outWater = vec4(encodeNormal(n), isWater ? 1.0 : 0.0, 1.0);
    // surface data for the composite pass (the game's fog at this point), replacing what lies behind
    vec3 fogPos = mat3(gbufferModelViewInverse) * viewPos;
    float fogDist = max(length(fogPos.xz), abs(fogPos.y));
    float gameFog = fogEnd > fogStart ? smoothstep(fogStart, fogEnd, fogDist) : 0.0;
#if PROGRAM_KIND == KIND_HAND_WATER
    gameFog = 0.0;
#endif
    outData = vec4(gameFog, light.y, 0.0, 1.0);
}

#endif
