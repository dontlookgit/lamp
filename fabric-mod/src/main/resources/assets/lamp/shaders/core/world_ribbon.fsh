#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vRibbon;
layout(location = 2) in float vWidth;
layout(location = 3) in float vFogSpherical;
layout(location = 4) in float vFogCylindrical;
layout(location = 0) out vec4 fragColor;

void main() {
    float edge = smoothstep(1.0, 0.62, abs(vRibbon.y));
    fragColor = apply_fog(
        vec4(vColor.rgb, vColor.a * edge),
        vFogSpherical,
        vFogCylindrical,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd,
        FogColor
    );
}
