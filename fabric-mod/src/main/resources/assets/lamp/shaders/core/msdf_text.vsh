#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:projection.glsl>
#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in vec2 UV3;      // pixel range (x), clip radius (y)
layout(location = 4) in float LineWidth; // rounded clip Y

layout(location = 0) out vec4 vColor;
layout(location = 1) out vec2 vUv;
layout(location = 2) out float vPxRange;
layout(location = 3) out vec2 vGlobalPosition;
layout(location = 4) flat out ivec2 vClipPacked;
layout(location = 5) flat out float vClipRadius;
layout(location = 6) flat out float vClipEnabled;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);

    vColor = Color * ColorModulator;
    vUv = UV0;
    vPxRange = UV3.x;

    vGlobalPosition = Position.xy;
    vClipPacked = ivec2(floatBitsToInt(Position.z), floatBitsToInt(LineWidth));
    vClipRadius = max(UV3.y, 0.0);
    vClipEnabled = UV3.y >= 0.0 ? 1.0 : 0.0;
}
