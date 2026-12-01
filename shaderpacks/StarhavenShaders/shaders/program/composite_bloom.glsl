// Starhaven Shaders - bloom: a bright pass (composite1) and a wide, soft gather over mip levels (composite2).
// Original work, part of the Starhaven mod. See LICENSE.
//
// Bloom is driven by what really glows: emissive blocks (lamps, screens, vents, lava), glowing eyes and beams, and the
// brightest sky points (the sun, lit planet limbs). Sunlit white panels only bloom when they are far over white, so
// habitats do not turn into a haze.

#define PASS_BRIGHT 1
#define PASS_GATHER 2

#include "/lib/common.glsl"

#ifdef STAGE_VERTEX
out vec2 texcoord;
void main() {
    texcoord = gl_MultiTexCoord0.xy;
    gl_Position = ftransform();
}
#endif

#ifdef STAGE_FRAGMENT
in vec2 texcoord;

#if PROGRAM_KIND == PASS_BRIGHT
#define USE_SCREEN_DEPTH 1
#include "/lib/distant.glsl"
uniform sampler2D colortex0;
uniform sampler2D colortex1;

/* RENDERTARGETS: 2 */
layout(location = 0) out vec4 outBright;

void main() {
#if BLOOM == 1
    vec3 c = decodeScene(texture(colortex0, texcoord).rgb);
    float emission = texture(colortex1, texcoord).b;
    float l = luma(c) * sceneExposure();
    float isSky = screenIsSky(texcoord) ? 1.0 : 0.0;
#if CELESTIAL_EFFECTS == 1
    float celestial = CELESTIAL_GLOW;
#else
    float celestial = 0.0;
#endif
    float w = smoothstep(2.2, 6.0, l) * 0.35          // anything far over white
            + emission * smoothstep(0.15, 0.8, l) * 0.9 // glowing blocks
            + isSky * celestial * smoothstep(0.95, 2.0, l) * 0.3; // only the sun core (sky + core over white)
    outBright = vec4(c * min(w, 1.0), 1.0);
#else
    outBright = vec4(0.0, 0.0, 0.0, 1.0);
#endif
}
#endif

#if PROGRAM_KIND == PASS_GATHER
const bool colortex2MipmapEnabled = true;
uniform sampler2D colortex2;
uniform float viewWidth;
uniform float viewHeight;

/* RENDERTARGETS: 3 */
layout(location = 0) out vec4 outBloom;

void main() {
#if BLOOM == 1
    vec2 px = 1.0 / vec2(viewWidth, viewHeight);
    vec3 sum = vec3(0.0);
    float total = 0.0;
    // each mip level is read with a 3x3 tent of bilinear taps, which hides the texel grid of the small levels
    for (int lod = 1; lod <= 5; lod++) {
        float scale = exp2(float(lod));
        float w = 1.0 / (1.0 + float(lod - 1) * 0.6);
        vec2 o = px * scale * 1.5;
        vec3 s = vec3(0.0);
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                float k = (x == 0 ? 2.0 : 1.0) * (y == 0 ? 2.0 : 1.0);
                s += textureLod(colortex2, texcoord + vec2(x, y) * o, float(lod)).rgb * k;
            }
        }
        sum += s / 16.0 * w;
        total += w;
    }
    outBloom = vec4(sum / total, 1.0);
#else
    outBloom = vec4(0.0, 0.0, 0.0, 1.0);
#endif
}
#endif

#endif
