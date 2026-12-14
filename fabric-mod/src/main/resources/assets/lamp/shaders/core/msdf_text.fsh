#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vUv;
layout(location = 2) in float vPxRange;
layout(location = 3) in vec2 vGlobalPosition;
layout(location = 4) flat in ivec2 vClipPacked;
layout(location = 5) flat in float vClipRadius;
layout(location = 6) flat in float vClipEnabled;

layout(location = 0) out vec4 fragColor;

float median3(float r, float g, float b) {
    return max(min(r, g), min(max(r, g), b));
}

float sdRoundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - r;
}

float roundedClipAlpha() {
    if (vClipEnabled < 0.5) {
        return 1.0;
    }
    uint xyBits = uint(vClipPacked.x);
    uint whBits = uint(vClipPacked.y);
    vec2 clipOrigin = vec2(float(xyBits >> 16), float(xyBits & 0xFFFFu)) * 0.5;
    vec2 clipSize = vec2(float((whBits >> 14) & 0x3FFFu),
                         float(whBits & 0x3FFFu)) * 0.5;
    vec2 halfSize = max(clipSize * 0.5, vec2(0.0));
    float radius = min(vClipRadius, min(halfSize.x, halfSize.y));
    float distance = sdRoundBox(vGlobalPosition - clipOrigin - halfSize, halfSize, radius);
    float aa = max(fwidth(distance), 0.0001);
    return 1.0 - smoothstep(-aa, aa, distance);
}

void main() {
    vec4 msdf = texture(Sampler0, vUv);
    float distance = median3(msdf.r, msdf.g, msdf.b);

    // Convert the field distance into screen pixels, then anti-alias it.
    float screenPxDistance = vPxRange * (distance - 0.5);
    float alpha = clamp(screenPxDistance + 0.5, 0.0, 1.0) * vColor.a * roundedClipAlpha();

    if (alpha < 0.003) {
        discard;
    }

    fragColor = vec4(vColor.rgb, alpha);
}
