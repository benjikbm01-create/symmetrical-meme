// Starhaven Shaders - composite: screen-space water reflections, atmospheric fog and scattering, underwater fog,
// the game's own fog (render-distance edge, Mars dust storms, lava, blindness) and volumetric light shafts.
// Original work, part of the Starhaven mod. See LICENSE.

#include "/lib/common.glsl"
#include "/lib/shadows.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA8;
const int colortex2Format = RGBA16F;
const int colortex3Format = RGBA16F;
const int colortex4Format = RGBA8;
*/
const vec4 colortex1ClearColor = vec4(0.0, 0.0, 0.0, 0.0);
const vec4 colortex4ClearColor = vec4(0.5, 0.5, 0.0, 0.0);
const bool colortex2Clear = false;
const bool colortex3Clear = false;

#ifdef STAGE_VERTEX
out vec2 texcoord;
void main() {
    texcoord = gl_MultiTexCoord0.xy;
    gl_Position = ftransform();
}
#endif

#ifdef STAGE_FRAGMENT

uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex4;
uniform sampler2D depthtex1;
uniform sampler2DShadow shadowtex1;
uniform mat4 gbufferProjection;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform vec3 cameraPosition;
uniform float blindness;
uniform float darknessFactor;
uniform float viewWidth;
uniform float viewHeight;

#define USE_SCREEN_DEPTH 1
#include "/lib/distant.glsl"

in vec2 texcoord;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 outColor;

vec3 viewFromDepth(vec2 uv, float depth) {
    vec4 p = gbufferProjectionInverse * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}


// ------------------------------------------------------------------------------------------- reflections
#if REFLECTIONS == 2
vec4 traceReflection(vec3 viewPos, vec3 R, float jitter) {
    // march in screen space towards the reflected point, then refine the hit
    vec3 start = viewPos;
    float rayLen = clamp(-viewPos.z * 1.5 + 12.0, 12.0, far * 0.6);
    vec3 end = start + R * rayLen;
    if (end.z > -0.1) { // keep the end in front of the camera
        float t = (-0.1 - start.z) / (R.z);
        end = start + R * max(t, 0.1);
    }
    vec4 s0 = gbufferProjection * vec4(start, 1.0);
    vec4 s1 = gbufferProjection * vec4(end, 1.0);
    vec3 a = s0.xyz / s0.w * 0.5 + 0.5;
    vec3 b = s1.xyz / s1.w * 0.5 + 0.5;
    const int STEPS = 28;
    vec3 prev = a;
    for (int i = 1; i <= STEPS; i++) {
        float f = (float(i) - jitter) / float(STEPS);
        f = f * f; // denser near the surface
        vec3 p = mix(a, b, f);
        if (any(lessThan(p.xy, vec2(0.0))) || any(greaterThan(p.xy, vec2(1.0)))) break;
        float sceneDepth = texture(depthtex1, p.xy).r;
        if (p.z > sceneDepth && sceneDepth < 1.0) {
            // binary refinement between the last miss and this hit
            vec3 lo = prev, hi = p;
            for (int j = 0; j < 5; j++) {
                vec3 mid = (lo + hi) * 0.5;
                if (mid.z > texture(depthtex1, mid.xy).r) hi = mid; else lo = mid;
            }
            // reject hits behind thin geometry (large depth gaps)
            float gap = abs(viewFromDepth(hi.xy, texture(depthtex1, hi.xy).r).z - viewFromDepth(hi.xy, hi.z).z);
            if (gap > 2.0 + rayLen * f * 0.15) return vec4(0.0);
            vec2 edge = smoothstep(vec2(0.0), vec2(0.08), hi.xy) * smoothstep(vec2(0.0), vec2(0.08), 1.0 - hi.xy);
            return vec4(decodeScene(texture(colortex0, hi.xy).rgb), edge.x * edge.y);
        }
        prev = p;
    }
    return vec4(0.0);
}
#endif

// ------------------------------------------------------------------------------------------- volumetric light
#if VOLUMETRICS > 0 && SHADOWS == 1
float shadowAt(vec3 playerPos) {
    vec4 sp = shadowProjection * (shadowModelView * vec4(playerPos, 1.0));
    sp.xy = bendShadow(sp.xy);
    vec3 uvz = sp.xyz * 0.5 + 0.5;
    if (any(lessThan(uvz.xy, vec2(0.0))) || any(greaterThan(uvz.xy, vec2(1.0)))) return 1.0;
    return texture(shadowtex1, vec3(uvz.xy, uvz.z - 0.0004));
}

vec3 lightShafts(vec3 playerDir, float dist, float jitter, float density, vec3 tint) {
#if VOLUMETRICS == 1
    const int STEPS = 8;
#else
    const int STEPS = 16;
#endif
    float range = min(dist, min(shadowDistance, 96.0));
    float stepLen = range / float(STEPS);
    float lit = 0.0;
    for (int i = 0; i < STEPS; i++) {
        float t = (float(i) + jitter) * stepLen;
        lit += shadowAt(playerDir * t);
    }
    lit /= float(STEPS);
    float amount = 1.0 - exp(-density * range);
    float cosT = dot(playerDir, normalize(mat3(gbufferModelViewInverse) * shadowLightPosition));
    float phase = 0.25 + 0.75 * pow(sat01(cosT), 5.0) + 0.15 * pow(sat01(cosT), 40.0) * 4.0;
    return directLightColor() * tint * lit * amount * phase;
}
#endif

void main() {
    vec3 color = decodeScene(texture(colortex0, texcoord).rgb);
    // nearest surface: vanilla terrain, else Distant Horizons LOD terrain behind it, else sky
    bool isSky, isDistant;
    vec3 viewPos = screenViewPos(texcoord, isSky, isDistant);
    // lit surfaces write colortex1 (alpha > 0); vanilla clouds and other unlit overlays do not, and keep their own look
    vec4 surfaceData = texture(colortex1, texcoord);
    bool isSurface = !isSky && surfaceData.a > 0.05;
    if (isSky) viewPos = normalize(viewPos) * far * 2.0;
    float dist = length(viewPos);
    vec3 viewDir = viewPos / dist;
    vec3 playerDir = mat3(gbufferModelViewInverse) * viewDir;
    float jitter = pixelNoise(gl_FragCoord.xy);

    // ---------------------------------------------------------- water reflections (screen space)
#if REFLECTIONS == 2
    vec4 water = texture(colortex4, texcoord);
    if (water.b > 0.5 && !isSky && !isDistant && isEyeInWater == 0) {
        vec3 n = decodeNormal(water.rg);
        vec3 R = reflect(viewDir, n);
        if (R.z < 0.6) {
            vec4 hit = traceReflection(viewPos, R, jitter);
            float cosV = sat01(dot(-viewDir, n));
            float fresnel = 0.03 + 0.97 * pow(1.0 - cosV, 5.0);
            color = mix(color, hit.rgb, hit.a * fresnel * 0.9);
        }
    }
#endif

    float day = dayFactor();
    float eyeSky = eyeBrightnessSmooth.y / 240.0;

    if (isEyeInWater == 1) {
        // ------------------------------------------------------ under water: deep, tinted, but readable
        // the game's water fog colour (biome water, already dimmed with depth and time) blended with the profile's
        vec3 gameWater = decodeScene(displayToScene(fogColor));
        vec3 waterFog = mix(PF.waterColor * (0.3 + 0.7 * day), gameWater * 0.75, 0.5);
        waterFog = max(waterFog, PF.waterColor * 0.25 + 0.003 * MIN_LIGHT);
        float density = PF.waterDensity / WATER_CLARITY;
        float d = isSky ? 400.0 : dist;
        color *= exp(-d * density * vec3(1.6, 0.55, 0.3) * 0.35); // red fades first
        color = mix(color, waterFog, 1.0 - exp(-d * density));
#if VOLUMETRICS > 0 && SHADOWS == 1
        color += lightShafts(playerDir, min(d, 40.0), jitter, density * 0.6, PF.waterColor * 2.5) * VOLUMETRIC_STRENGTH * day;
#endif
    } else {
        vec3 gameFog = decodeScene(displayToScene(PF.overworldSky > 0.5 ? overworldSky(viewDir) : fogColor));
        // ------------------------------------------------------ atmospheric fog and scattering
#if ATMOSPHERE == 1
        if (PF.fogDensity > 0.0 && isSurface) {
            vec3 playerPos = playerDir * dist;
            float y0 = cameraPosition.y - 63.0;
            float y1 = y0 + playerPos.y;
            // average density along the ray through an exponential height falloff
            float k = 1.0 / PF.fogHeight;
            float dy = y1 - y0;
            float avg = abs(dy) < 0.01 ? exp(-max(y0, 0.0) * k)
                      : (exp(-max(y0, 0.0) * k) - exp(-max(y1, 0.0) * k)) / max(abs(max(y1, 0.0) - max(y0, 0.0)) * k, 1e-4);
            avg = clamp(avg, 0.0, 1.0);
            float density = PF.fogDensity * FOG_DENSITY * (1.0 + rainStrength * 1.5);
            float amount = 1.0 - exp(-dist * density * avg);
            // indoors (no sky light at the surface) atmospheric fog stays out of the way
            float surfaceSky = surfaceData.g;
            amount *= mix(0.35, 1.0, max(surfaceSky, eyeSky));

            vec3 fogCol = mix(toLinear(PF.fogColor) * 1.6, gameFog, PF.gameFog);
            fogCol *= mix(0.08, 1.0, day);
            float cosS = sat01(dot(playerDir, normalize(mat3(gbufferModelViewInverse) * sunPosition)));
            vec3 glow = PF.scatterColor * (pow(cosS, 8.0) * 0.9 + pow(cosS, 2.0) * 0.25) * PF.scatter * SCATTERING_STRENGTH;
            fogCol += fogCol * glow * (day * 0.7 + twilightFactor() * 1.2);
            color = mix(color, fogCol, amount);
        }
#endif
        // ------------------------------------------------------ the game's fog (edge of the world, storms, blindness)
        // (the fog distances are only valid while terrain is drawn, so the lit programs store the amount in colortex1.r)
        if (isSurface) color = mix(color, gameFog, surfaceData.r);
        // ------------------------------------------------------ light shafts
#if VOLUMETRICS > 0 && SHADOWS == 1
        if (PF.volumetric > 0.0 && PF.fogDensity > 0.0) {
            float density = (PF.fogDensity * 0.6 + 0.0015) * PF.volumetric * (1.0 + rainStrength);
            vec3 tint = mix(vec3(1.0), toLinear(PF.fogColor) * 1.5, 0.5) * 0.35;
            color += lightShafts(playerDir, isSky ? 96.0 : dist, jitter, density, tint) * VOLUMETRIC_STRENGTH * mix(eyeSky, 1.0, 0.3);
        }
#endif
    }

    // blindness / darkness effects: fade to black like the game does
    color *= 1.0 - max(blindness, darknessFactor) * smoothstep(2.0, 6.0, dist) * 0.95;

    outColor = vec4(encodeScene(color), 1.0);
}

#endif
