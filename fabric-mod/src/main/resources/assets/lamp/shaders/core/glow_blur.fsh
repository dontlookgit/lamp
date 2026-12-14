#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 texel = 1.0 / ScreenSize;
#ifdef HORIZONTAL
    vec2 direction = vec2(texel.x, 0.0);
#else
    vec2 direction = vec2(0.0, texel.y);
#endif
    vec4 blurred = texture(InSampler, texCoord) * 0.227027;
    blurred += texture(InSampler, texCoord + direction * 1.384615) * 0.316216;
    blurred += texture(InSampler, texCoord - direction * 1.384615) * 0.316216;
    blurred += texture(InSampler, texCoord + direction * 3.230769) * 0.070270;
    blurred += texture(InSampler, texCoord - direction * 3.230769) * 0.070270;
    fragColor = blurred;
}
