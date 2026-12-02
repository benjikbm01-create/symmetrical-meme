// Starhaven Shaders - Distant Horizons level-of-detail terrain (dh_terrain, dh_water, dh_generic).
// Original work, part of the Starhaven mod. See LICENSE.
//
// Only used when the Distant Horizons mod is installed. LOD terrain gets the same lighting as near terrain past the
// shadow distance (sun/moon by the sky-light level, sky light, block light, emission, the readability floor) and the
// same fog, so the seam between real chunks and LODs is not visible. Distant water gets the stylized sky reflection.
// LOD fragments inside the vanilla view distance are dropped: real chunks draw there.

#define KIND_DH_TERRAIN 1
#define KIND_DH_WATER   2
#define KIND_DH_GENERIC 3

#include "/lib/common.glsl"

// ====================================================================================================== vertex
#ifdef STAGE_VERTEX

out vec4 glcolor;
out vec2 lmcoord;
out vec3 viewPos;
out vec3 viewNormal;
flat out int material;

void main() {
    glcolor = gl_Color;
    lmcoord = gl_MultiTexCoord1.xy;   // DH light: (block, sky), already in the vanilla lightmap range
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    viewPos = vp.xyz;
    viewNormal = normalize(gl_NormalMatrix * gl_Normal);
#if PROGRAM_KIND == KIND_DH_GENERIC
    material = 0;
#else
    material = dhMaterialId;
#endif
    gl_Position = gl_ProjectionMatrix * vp;
}

#endif

// ====================================================================================================== fragment
#ifdef STAGE_FRAGMENT

#include "/lib/lighting.glsl"
#include "/lib/distant.glsl"

uniform vec3 cameraPosition;

in vec4 glcolor;
in vec2 lmcoord;
in vec3 viewPos;
in vec3 viewNormal;
flat in int material;

#if PROGRAM_KIND == KIND_DH_WATER
/* RENDERTARGETS: 0,4,1 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outWater;
layout(location = 2) out vec4 outData;
#else
/* RENDERTARGETS: 0,1 */
layout(location = 0) out vec4 outColor;
layout(location = 1) out vec4 outData;
#endif

void main() {
    vec3 playerPos = mat3(gbufferModelViewInverse) * viewPos;
    float fogDist = max(length(playerPos.xz), abs(playerPos.y));
    // real chunks cover the vanilla view distance; a dithered band hides the hand-over
    if (fogDist < far - 16.0 + hash12(gl_FragCoord.xy) * 12.0) discard;

    vec4 albedo = glcolor;
    if (albedo.a < 0.02) discard;

    Surface s;
    s.albedo = toLinear(albedo.rgb);
    s.normal = normalize(viewNormal);
    if (!gl_FrontFacing) s.normal = -s.normal;
    s.viewPos = viewPos;
    s.light = lightLevels(lmcoord);
    s.ao = 1.0;
    s.emission = 0.0;
    s.foliage = material == DH_BLOCK_LEAVES ? 1.0 : 0.0;
    if (material == DH_BLOCK_ILLUMINATED) s.emission = 0.6;
    if (material == DH_BLOCK_LAVA) s.emission = 1.0;

    // past the shadow distance near terrain is lit from the sky-light level too: the same rule here
    vec3 color = shade(s, -1.0);
    float gameFog = gameFogAmount(fogDist);

#if PROGRAM_KIND == KIND_DH_WATER
    float alpha = albedo.a;
    if (material == DH_BLOCK_WATER) {
        alpha = clamp(albedo.a * 0.85 / WATER_CLARITY, 0.45, 0.92);
#if REFLECTIONS >= 1
        vec3 V = normalize(viewPos);
        vec3 up = normalize(upPosition);
        float cosV = sat01(dot(-V, s.normal));
        float fresnel = min(0.03 + 0.97 * pow(1.0 - cosV, 5.0), 0.6);
        vec3 R = reflect(V, s.normal);
        vec3 zenith = PF.overworldSky > 0.5 ? skyColor : mix(fogColor, skyColor, 0.5) * 0.6;
        vec3 sky = mix(fogColor, zenith, smoothstep(-0.15, 0.3, dot(R, up)));
        vec3 refl = decodeScene(displayToScene(sky)) * s.light.y * s.light.y;
        color = mix(color, refl, fresnel);
        alpha = mix(alpha, 1.0, fresnel * 0.75);
#endif
    }
    outColor = vec4(encodeScene(color), alpha);
    // no screen-space reflections for LOD water (its depth is not in the vanilla depth buffer)
    outWater = vec4(encodeNormal(s.normal), 0.0, 1.0);
    outData = vec4(gameFog, s.light.y, 0.0, 1.0);
#else
    outColor = vec4(encodeScene(color), 1.0);
    outData = vec4(gameFog, s.light.y, sat01(s.emission), 1.0);
#endif
}

#endif
