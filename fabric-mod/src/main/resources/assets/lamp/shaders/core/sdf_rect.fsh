#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec4 vColor;
layout(location = 1) in vec2 vLocal;
layout(location = 2) in vec2 vHalf;
layout(location = 3) in vec4 vRadii;
layout(location = 4) in vec4 vMisc;
layout(location = 5) in float vBorder;
layout(location = 6) in vec2 vGlobalPosition;
layout(location = 7) flat in ivec2 vClipPacked;
layout(location = 8) flat in float vClipRadius;
layout(location = 9) flat in float vClipEnabled;

layout(location = 0) out vec4 fragColor;

// Signed distance to a box with independent per-corner radii.
float sdRoundBox(vec2 p, vec2 b, vec4 r) {
    float radius;
    if (p.x > 0.0) {
        radius = (p.y > 0.0) ? r.z : r.y;
    } else {
        radius = (p.y > 0.0) ? r.w : r.x;
    }
    vec2 q = abs(p) - b + radius;
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - radius;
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
    float distance = sdRoundBox(vGlobalPosition - clipOrigin - halfSize,
                                halfSize, vec4(radius));
    float aa = max(fwidth(distance), 0.0001);
    return 1.0 - smoothstep(-aa, aa, distance);
}

void main() {
    vec2 halfSize = max(vHalf, vec2(0.0));
    vec4 radii = clamp(vRadii, 0.0, 1.0) * 255.0;
    radii = min(radii, vec4(min(halfSize.x, halfSize.y)));

    float d = sdRoundBox(vLocal, halfSize, radii);
    float aa = max(fwidth(d), 0.0001);

    // 0 = solid/gradient fill, 1 = soft shadow
    float mode = floor(vMisc.g * 255.0 + 0.5);

    if (mode < 0.5) {
        float alpha = (1.0 - smoothstep(-aa, aa, d)) * vColor.a * roundedClipAlpha();
        if (alpha <= 0.0) {
            discard;
        }
        fragColor = vec4(vColor.rgb, alpha);
    } else {
        float blur = max(vMisc.r * 255.0, 0.5);
        float falloff = 1.0 - smoothstep(-blur, blur, d);
        float alpha = falloff * falloff * vColor.a * roundedClipAlpha();
        if (alpha <= 0.0) {
            discard;
        }
        fragColor = vec4(vColor.rgb, alpha);
    }
}
