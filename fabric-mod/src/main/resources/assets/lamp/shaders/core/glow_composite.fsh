#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec4 halo = texture(Sampler0, texCoord);
    float silhouette = texture(Sampler1, texCoord).a;
    float outside = 1.0 - smoothstep(0.02, 0.22, silhouette);
    float alpha = halo.a * outside;
    if (alpha <= 0.001) {
        discard;
    }
    fragColor = vec4(halo.rgb, alpha);
}
