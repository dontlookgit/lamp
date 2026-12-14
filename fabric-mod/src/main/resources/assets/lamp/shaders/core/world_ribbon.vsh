#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:projection.glsl>
#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in float LineWidth;

layout(location = 0) out vec4 vColor;
layout(location = 1) out vec2 vRibbon;
layout(location = 2) out float vWidth;
layout(location = 3) out float vFogSpherical;
layout(location = 4) out float vFogCylindrical;

void main() {
    vec4 viewPosition = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * viewPosition;
    vColor = Color;
    vRibbon = UV0;
    vWidth = LineWidth;
    vFogSpherical = length(viewPosition.xyz);
    vFogCylindrical = max(length(viewPosition.xz), abs(viewPosition.y));
}
