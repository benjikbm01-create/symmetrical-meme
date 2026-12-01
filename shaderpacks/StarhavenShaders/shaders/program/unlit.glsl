// Starhaven Shaders - unlit gbuffers programs: lines and overlays (basic, textured), clouds, weather, beacon beams,
// glowing eyes, enchantment glint and block-breaking cracks.
// Original work, part of the Starhaven mod. See LICENSE.
//
// These draw finished colours (Starhaven's builder preview, outlines, vanilla clouds), so they are mapped back through
// the tone curve and come out of the final pass as drawn. Glowing things get an extra push into the bloom.

#define KIND_BASIC    1
#define KIND_TEXTURED 2
#define KIND_GLOW     3   // beacon beam, spider eyes: textured, glowing
#define KIND_GLINT    4   // additive enchantment glint
#define KIND_DAMAGE   5   // multiplicative crack overlay: raw texture colour
#define KIND_CLOUDS   6
#define KIND_WEATHER  7

#include "/lib/common.glsl"

// ====================================================================================================== vertex
#ifdef STAGE_VERTEX

out vec2 texcoord;
out vec4 glcolor;
out vec2 lmcoord;

#if PROGRAM_KIND == KIND_CLOUDS
// Clouds arrive in Iris' own cloud vertex format (position, colour, normal), read through the core-profile names.
in vec3 vaPosition;
in vec4 vaColor;
uniform mat4 modelViewMatrix;
uniform mat4 projectionMatrix;
void main() {
    texcoord = vec2(0.0);
    lmcoord = vec2(0.0);
    glcolor = vaColor;
    gl_Position = projectionMatrix * (modelViewMatrix * vec4(vaPosition, 1.0));
}
#else
void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    gl_Position = ftransform();
}
#endif

#endif

// ====================================================================================================== fragment
#ifdef STAGE_FRAGMENT

uniform sampler2D gtexture;

in vec2 texcoord;
in vec4 glcolor;
in vec2 lmcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

void main() {
    vec4 c = glcolor;
// Sodium builds clouds as untextured, vertex-coloured boxes
#if PROGRAM_KIND != KIND_BASIC && PROGRAM_KIND != KIND_CLOUDS
    c *= texture(gtexture, texcoord);
#endif
    if (c.a < 0.004) discard;

#if PROGRAM_KIND == KIND_DAMAGE
    outColor = c;
#elif PROGRAM_KIND == KIND_GLOW
    outColor = vec4(displayToScene(c.rgb) * (1.0 + 0.35 * EMISSIVE_STRENGTH), c.a);
#elif PROGRAM_KIND == KIND_GLINT
    outColor = vec4(c.rgb * 0.9, c.a);
#elif PROGRAM_KIND == KIND_CLOUDS
    // vanilla clouds arrive lit by the game; warm them a little at sunrise and sunset
    vec3 tint = mix(vec3(1.0), mix(vec3(1.0), PF.scatterColor * 1.2, 0.35), twilightFactor() * SCATTERING_STRENGTH);
    outColor = vec4(displayToScene(c.rgb * tint), c.a);
#elif PROGRAM_KIND == KIND_WEATHER
    outColor = vec4(displayToScene(c.rgb) * 0.9, c.a * 0.55);
#else
    outColor = vec4(displayToScene(c.rgb), c.a);
#endif
}

#endif
