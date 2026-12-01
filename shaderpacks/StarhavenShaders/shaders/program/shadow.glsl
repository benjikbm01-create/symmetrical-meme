// Starhaven Shaders - shadow map pass.
// Original work, part of the Starhaven mod. See LICENSE.
//
// Everything opaque (terrain, entities, block entities, Starhaven's ships and vehicles) is drawn from the light into
// the shadow map, bent so that texels gather around the player. Lit programs read shadowtex1, which holds opaque
// casters only: water, glass and habitat windows never darken what lies behind them.

#include "/lib/common.glsl"
#include "/lib/shadows.glsl"

#ifdef STAGE_VERTEX

out vec2 texcoord;
out vec4 glcolor;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
    gl_Position = ftransform();
    gl_Position.xy = bendShadow(gl_Position.xy);
}

#endif

#ifdef STAGE_FRAGMENT

uniform sampler2D gtexture;

in vec2 texcoord;
in vec4 glcolor;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
#if PROGRAM_KIND == 1
    vec4 c = glcolor;  // dh_shadow: Distant Horizons LODs carry no texture
#else
    vec4 c = texture(gtexture, texcoord) * glcolor;
#endif
    if (c.a < 0.1) discard;
    outColor = c;
}

#endif
