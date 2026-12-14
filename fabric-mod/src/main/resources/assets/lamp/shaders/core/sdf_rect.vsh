#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:projection.glsl>
#include <minecraft:dynamictransforms.glsl>

// Attribute names are the BufferBuilder semantics. Each setter has a fixed
// write size, so the format must use matching GpuFormats. Locations follow the
// VertexFormat declaration order in LampPipelines.SDF_RECT_FORMAT.
layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;      // local position (px, origin at centre)
layout(location = 3) in vec2 UV3;      // half extents (px)
layout(location = 4) in vec4 UV1;      // per-corner radii (unorm8: TL, TR, BR, BL)
layout(location = 5) in vec4 UV2;      // blur (r), mode (g)
layout(location = 6) in float LineWidth; // rounded clip Y

layout(location = 0) out vec4 vColor;
layout(location = 1) out vec2 vLocal;
layout(location = 2) out vec2 vHalf;
layout(location = 3) out vec4 vRadii;
layout(location = 4) out vec4 vMisc;
layout(location = 5) out float vBorder;
layout(location = 6) out vec2 vGlobalPosition;
layout(location = 7) flat out ivec2 vClipPacked;
layout(location = 8) flat out float vClipRadius;
layout(location = 9) flat out float vClipEnabled;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);

    vColor = Color;
    vLocal = UV0;
    vHalf = UV3;
    vRadii = UV1;
    vMisc = UV2;
    vBorder = LineWidth;

    vGlobalPosition = Position.xy;
    vClipPacked = ivec2(floatBitsToInt(Position.z), floatBitsToInt(LineWidth));
    vClipRadius = UV2.b * 255.0;
    vClipEnabled = UV2.a > 0.5 ? 1.0 : 0.0;
}
