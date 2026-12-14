#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>

layout(location = 0) in vec4 vColor;
layout(location = 1) in float vLineWidth;
layout(location = 2) in float vFogSpherical;
layout(location = 3) in float vFogCylindrical;
layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = apply_fog(
        vColor,
        vFogSpherical,
        vFogCylindrical,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd,
        FogColor
    );
}
