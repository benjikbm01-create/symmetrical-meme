// Starhaven Shaders - final: bloom mix, exposure, tone curve, dimension colour grade, saturation, vibrance, contrast,
// vignette and dithering.
// Original work, part of the Starhaven mod. See LICENSE.

#include "/lib/common.glsl"

#ifdef STAGE_VERTEX
out vec2 texcoord;
void main() {
    texcoord = gl_MultiTexCoord0.xy;
    gl_Position = ftransform();
}
#endif

#ifdef STAGE_FRAGMENT
uniform sampler2D colortex0;
uniform sampler2D colortex3;
#define USE_SCREEN_DEPTH 1
#include "/lib/distant.glsl"

in vec2 texcoord;

layout(location = 0) out vec4 fragColor;

void main() {
    vec3 c = decodeScene(texture(colortex0, texcoord).rgb);
#if BLOOM == 1
    c += texture(colortex3, texcoord).rgb * 0.55 * BLOOM_STRENGTH;
#endif
    c *= sceneExposure();
    // Sky pixels skip the tone curve and saturate per channel exactly like the game's own 8-bit framebuffer, so
    // Starhaven's sky (dome, additive sun glow and rays, stars) looks as it does without shaders: a wide glow quad over
    // a bright blue sky does not turn into a pale halo.
    bool sky = screenIsSky(texcoord);
    c = sky ? min(c, vec3(1.0)) : toneCurve(c);
    // the world's colour grade; Starhaven's skies keep (almost) the colours the mod draws
    float gradeAmount = sky ? 0.25 : 1.0;
    c *= mix(vec3(1.0), PF.grade, gradeAmount);

    vec3 d = toDisplay(c);
    // saturation (profile x setting), then vibrance: lifts dull colours more than vivid ones
    float l = luma(d);
    d = mix(vec3(l), d, mix(1.0, PF.saturation, gradeAmount) * SATURATION);
    float hi = max(d.r, max(d.g, d.b));
    float lo = min(d.r, min(d.g, d.b));
    float sat = hi - lo;
    d = mix(vec3(luma(d)), d, 1.0 + (VIBRANCE - 1.0) * 0.35 * (1.0 - sat));
    d = clamp(d, 0.0, 1.0);
    // gentle S-curve around mid grey
    d = mix(d, d * d * (3.0 - 2.0 * d), (CONTRAST - 1.0) * 2.0 + 0.12);
#if VIGNETTE == 1
    vec2 v = texcoord - 0.5;
    d *= 1.0 - dot(v, v) * 0.32;
#endif
    d += (hash12(gl_FragCoord.xy) - 0.5) / 255.0;
    fragColor = vec4(d, 1.0);
}
#endif
