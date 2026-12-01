#ifndef SH_DISTANT_GLSL
#define SH_DISTANT_GLSL 1

// Starhaven Shaders - Distant Horizons support shared by all programs.
// Original work, part of the Starhaven mod. See LICENSE.
//
// Iris defines DISTANT_HORIZONS only when the Distant Horizons mod is installed; without it everything here reduces
// to the plain vanilla behaviour.
//
// - gameFogAmount(): the game's own fog at a surface. The normal view-distance fog is moved out to the edge of DH's
//   level-of-detail terrain (otherwise near terrain would fade out in front of visible LODs). Short, special fogs
//   (Mars dust storms, Venus/Titan haze, lava, powder snow, blindness) keep their distances in blocks, so they hide
//   far LOD terrain exactly as they hide near terrain.
// - screenDepth()/screenViewPos(): one depth for composite passes, taken from vanilla terrain where there is any and
//   from DH terrain behind it, so far LOD terrain is never mistaken for sky.

uniform float fogStart;
uniform float fogEnd;
uniform float far;

#ifdef DISTANT_HORIZONS
uniform int dhRenderDistance;
uniform float dhNearPlane;
uniform float dhFarPlane;
#endif

float gameFogAmount(float fogDist) {
    if (fogEnd <= fogStart) return 0.0;
#ifdef DISTANT_HORIZONS
    if (fogEnd > far * 0.75) {
        float edge = max(float(dhRenderDistance), far);
        return smoothstep(edge * 0.82, edge, fogDist);
    }
#endif
    return smoothstep(fogStart, fogEnd, fogDist);
}

#ifdef USE_SCREEN_DEPTH
uniform sampler2D depthtex0;
uniform mat4 gbufferProjectionInverse;
#ifdef DISTANT_HORIZONS
uniform sampler2D dhDepthTex0;
uniform mat4 dhProjectionInverse;
#endif

// 1 = sky (nothing drawn by vanilla or DH)
bool screenIsSky(vec2 uv) {
    if (texture(depthtex0, uv).r < 1.0) return false;
#ifdef DISTANT_HORIZONS
    if (texture(dhDepthTex0, uv).r < 1.0) return false;
#endif
    return true;
}

// View-space position of the nearest surface (vanilla first, DH behind it). isDistant: the surface is DH terrain.
vec3 screenViewPos(vec2 uv, out bool isSky, out bool isDistant) {
    float d = texture(depthtex0, uv).r;
    isDistant = false;
    isSky = d >= 1.0;
    vec4 p = gbufferProjectionInverse * vec4(vec3(uv, d) * 2.0 - 1.0, 1.0);
#ifdef DISTANT_HORIZONS
    if (isSky) {
        float dd = texture(dhDepthTex0, uv).r;
        if (dd < 1.0) {
            isSky = false;
            isDistant = true;
            p = dhProjectionInverse * vec4(vec3(uv, dd) * 2.0 - 1.0, 1.0);
        }
    }
#endif
    return p.xyz / p.w;
}
#endif

#endif
