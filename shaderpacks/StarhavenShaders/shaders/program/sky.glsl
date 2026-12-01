// Starhaven Shaders - sky programs (gbuffers_skybasic, gbuffers_skytextured).
// Original work, part of the Starhaven mod. See LICENSE.
//
// Starhaven draws every destination sky itself (dome gradient, stars, nebulae, the sun, planets, rings, clouds,
// aurora) with textured and coloured quads through Fabric's sky hook. These programs pass that geometry through
// unchanged: colours are mapped back through the tone curve so the final image shows them exactly as drawn, and the
// brightest points (sun cores, lit planet limbs) gain a little glow for the bloom pass. Only the plain vanilla
// overworld sky dome is redrawn, as a smooth horizon-to-zenith gradient.

#define KIND_SKY_BASIC    1
#define KIND_SKY_TEXTURED 2

#include "/lib/common.glsl"

// ====================================================================================================== vertex
#ifdef STAGE_VERTEX

out vec2 texcoord;
out vec4 glcolor;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
    gl_Position = ftransform();
}

#endif

// ====================================================================================================== fragment
#ifdef STAGE_FRAGMENT

uniform sampler2D gtexture;
uniform int renderStage;
uniform vec3 fogColor;
uniform vec3 skyColor;
uniform mat4 gbufferProjectionInverse;
uniform float viewWidth;
uniform float viewHeight;

in vec2 texcoord;
in vec4 glcolor;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
    vec4 c = glcolor;
#if PROGRAM_KIND == KIND_SKY_TEXTURED
    c *= texture(gtexture, texcoord);
#endif

#if PROGRAM_KIND == KIND_SKY_BASIC
    // vanilla overworld only: replace the flat sky disc by a gradient that meets the fog at the horizon
    if (PF.overworldSky > 0.5 && renderStage == MC_RENDER_STAGE_SKY) {
        vec4 ndc = vec4(gl_FragCoord.xy / vec2(viewWidth, viewHeight) * 2.0 - 1.0, 1.0, 1.0);
        vec4 vp = gbufferProjectionInverse * ndc;
        vec3 dir = normalize(vp.xyz / vp.w);
        float h = dot(dir, normalize(upPosition));
        vec3 zenith = skyColor * vec3(0.88, 0.94, 1.08);
        vec3 horizon = fogColor;
        vec3 sky = mix(horizon, zenith, pow(smoothstep(-0.05, 0.5, h), 0.6));
#if CELESTIAL_EFFECTS == 1
        // a soft halo around the sun, warm when it is low
        float toSun = sat01(dot(dir, normalize(sunPosition)));
        vec3 halo = mix(vec3(1.0, 0.95, 0.85), PF.scatterColor, twilightFactor());
        sky += halo * pow(toSun, 12.0) * 0.18 * dayFactor() * SCATTERING_STRENGTH;
        sky += PF.scatterColor * twilightFactor() * pow(toSun, 3.0) * 0.12 * (1.0 - smoothstep(0.0, 0.4, h)) * SCATTERING_STRENGTH;
#endif
        c.rgb = sky;
        c.a = 1.0;
    }
#endif

    outColor = vec4(skyToScene(c.rgb), c.a);
}

#endif
