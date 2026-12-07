#version 330

uniform sampler2D InSampler;
uniform sampler2D InDepthSampler;

in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform RkeLookConfig {
    float Strength;   // color grading (0..1)
    float Outline;    // dark outlines at depth edges (0..1)
    float Vignette;   // purple vignette (0..1)
    float Saturation; // 1 = unchanged
};

out vec4 fragColor;

float linearDepth(float d) {
    float n = 0.05, f = 1000.0;
    float z = d * 2.0 - 1.0;
    return (2.0 * n * f) / (f + n - z * (f - n));
}

void main() {
    vec2 px = 1.0 / InSize;
    vec3 c = texture(InSampler, texCoord).rgb;

    // RKE grading: shadows pulled towards deep violet, highlights a little warmer and magenta
    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    vec3 shadowTint = vec3(0.10, 0.02, 0.18);
    vec3 highTint = vec3(1.04, 0.96, 1.06);
    vec3 graded = mix(c + shadowTint * (1.0 - luma) * 0.6, c * highTint, smoothstep(0.25, 0.85, luma));
    graded = mix(vec3(dot(graded, vec3(0.299, 0.587, 0.114))), graded, Saturation);
    graded = (graded - 0.5) * 1.06 + 0.5;
    c = mix(c, graded, Strength);

    // outlines where the depth jumps (block and mob edges)
    if (Outline > 0.0) {
        float d0 = linearDepth(texture(InDepthSampler, texCoord).r);
        float dx = abs(linearDepth(texture(InDepthSampler, texCoord + vec2(px.x, 0.0)).r) - d0);
        float dy = abs(linearDepth(texture(InDepthSampler, texCoord + vec2(0.0, px.y)).r) - d0);
        float dl = abs(linearDepth(texture(InDepthSampler, texCoord - vec2(px.x, 0.0)).r) - d0);
        float du = abs(linearDepth(texture(InDepthSampler, texCoord - vec2(0.0, px.y)).r) - d0);
        float edge = max(max(dx, dy), max(dl, du)) / max(d0, 0.5);
        float e = smoothstep(0.04, 0.12, edge) * (1.0 - smoothstep(120.0, 400.0, d0));
        c = mix(c, vec3(0.07, 0.02, 0.12), e * Outline * 0.85);
    }

    // purple vignette
    vec2 v = texCoord - 0.5;
    float dist = length(v * vec2(1.0, 0.85));
    float vig = smoothstep(0.35, 0.85, dist) * Vignette;
    c = mix(c, c * vec3(0.55, 0.35, 0.75) + vec3(0.03, 0.0, 0.06), vig);

    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
