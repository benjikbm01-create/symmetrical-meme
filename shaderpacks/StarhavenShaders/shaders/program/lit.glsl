// Starhaven Shaders - lit gbuffers programs (terrain, block entities, entities, hand, particles, textured_lit).
// Original work, part of the Starhaven mod. See LICENSE.
//
// The stub that includes this file defines STAGE_VERTEX or STAGE_FRAGMENT, PROGRAM_KIND and DIM_PROFILE.

#define KIND_TERRAIN  1
#define KIND_BLOCK    2
#define KIND_ENTITY   3
#define KIND_HAND     4
#define KIND_PARTICLE 5
#define KIND_GENERIC  6

// block.properties ids
#define ID_FOLIAGE        10010
#define ID_LAMP           10020
#define ID_LAVA           10022

#include "/lib/common.glsl"

// ====================================================================================================== vertex
#ifdef STAGE_VERTEX

out vec2 texcoord;
out vec2 lmcoord;
out vec4 glcolor;
out vec3 viewPos;
out vec3 viewNormal;
flat out int blockId;
out float emissionLevel;

in vec4 mc_Entity;
in vec4 at_midBlock;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    viewPos = vp.xyz;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);
    blockId = 0;
    emissionLevel = 0.0;
#if PROGRAM_KIND == KIND_TERRAIN
    blockId = int(mc_Entity.x + 0.5);
    emissionLevel = at_midBlock.w / 15.0;
#endif
    gl_Position = gl_ProjectionMatrix * vp;
}

#endif

// ====================================================================================================== fragment
#ifdef STAGE_FRAGMENT

#if SHADOWS == 1 && PROGRAM_KIND != KIND_HAND && PROGRAM_KIND != KIND_PARTICLE
#define USE_SHADOW_SAMPLING 1
#endif
#include "/lib/shadows.glsl"
#include "/lib/lighting.glsl"

uniform sampler2D gtexture;
uniform vec4 entityColor;
uniform float fogStart;
uniform float fogEnd;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewPos;
in vec3 viewNormal;
flat in int blockId;
in float emissionLevel;

/* RENDERTARGETS: 0,1 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outData;

// Only the lit parts of a light-emitting block glow: bright, coloured texels (flames, screens, indicator strips, vents).
// White hull panels around them stay ordinary surfaces. Lamps (ID_LAMP) glow everywhere a little and fully on their
// warm or tinted light face.
float glowMask(vec3 c, bool lamp) {
    float hi = max(c.r, max(c.g, c.b));
    float lo = min(c.r, min(c.g, c.b));
    float saturation = (hi - lo) / max(hi, 0.001);
    float bright = smoothstep(0.45, 0.85, hi);
    if (lamp) return mix(0.12, 1.0, bright * smoothstep(0.04, 0.14, saturation));
    return bright * smoothstep(0.25, 0.55, saturation);
}

void main() {
    vec4 tex = texture(gtexture, texcoord);
    vec4 albedo = vec4(tex.rgb * glcolor.rgb, tex.a);
    float ao = 1.0;
#if PROGRAM_KIND == KIND_TERRAIN
    ao = glcolor.a; // separateAo: vanilla ambient occlusion arrives in the vertex alpha
#else
    albedo.a *= glcolor.a;
#endif
    if (albedo.a < 0.1) discard;

#if PROGRAM_KIND == KIND_ENTITY
    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);
#endif

    Surface s;
    s.albedo = toLinear(albedo.rgb);
    s.normal = normalize(viewNormal);
    s.viewPos = viewPos;
    s.light = lightLevels(lmcoord);
    s.ao = ao;
    s.emission = 0.0;
    s.foliage = 0.0;

#if PROGRAM_KIND == KIND_PARTICLE
    s.normal = vec3(0.0, 0.0, 1.0);
    s.foliage = 1.0;
#endif
#if PROGRAM_KIND == KIND_TERRAIN
    if (blockId == ID_FOLIAGE) s.foliage = 1.0;
    if (emissionLevel > 0.0) {
        float mask = blockId == ID_LAVA ? 1.0 : glowMask(albedo.rgb, blockId == ID_LAMP);
        s.emission = emissionLevel * mask;
    }
#endif
    if (!gl_FrontFacing) s.normal = -s.normal;

    float shadow = -1.0;
#ifdef USE_SHADOW_SAMPLING
    vec3 playerPos = mat3(gbufferModelViewInverse) * viewPos + gbufferModelViewInverse[3].xyz;
    vec3 worldNormal = mat3(gbufferModelViewInverse) * s.normal;
    float NdotL = dot(s.normal, normalize(shadowLightPosition));
    if (NdotL > 0.0 || s.foliage > 0.5) {
        shadow = sampleShadow(playerPos, s.foliage > 0.5 ? vec3(0.0) : worldNormal, max(NdotL, 0.2), hash12(gl_FragCoord.xy));
        if (shadow >= 0.0) {
            float fade = smoothstep(0.75, 0.97, length(playerPos) / shadowDistance);
            shadow = mix(shadow, smoothstep(0.80, 0.97, s.light.y), fade);
        }
    } else {
        shadow = 0.0;
    }
#endif

    vec3 color = shade(s, shadow);
    outColor = vec4(encodeScene(color), albedo.a);
    // the game's own fog at this point (edge of view distance, Mars dust storms, Venus/Titan haze, lava, blindness),
    // measured like vanilla terrain fog (cylinder around the camera); applied in the composite pass
    vec3 fogPos = mat3(gbufferModelViewInverse) * viewPos;
    float fogDist = max(length(fogPos.xz), abs(fogPos.y));
    float gameFog = fogEnd > fogStart ? smoothstep(fogStart, fogEnd, fogDist) : 0.0;
#if PROGRAM_KIND == KIND_HAND
    gameFog = 0.0;
#endif
    outData = vec4(gameFog, s.light.y, sat01(s.emission), albedo.a);
}

#endif
