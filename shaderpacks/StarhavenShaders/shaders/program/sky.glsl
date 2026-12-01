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
        vec3 sky = overworldSky(dir);
        c.rgb = sky;
        c.a = 1.0;
    }
#endif

    // plain scale (no tone-curve expansion): the final pass shows sky pixels without the tone curve
    outColor = vec4(displayToScene(c.rgb, 1.0), c.a);
}

#endif
