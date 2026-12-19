#version 330 core

in vec2 texCoord;
out vec4 fragColor;

uniform sampler2D MaskTexture;
uniform vec2 resolution;
uniform int shaderMode;
uniform int lineWidth;
uniform int quality;
uniform int smokeOctaves;
uniform float time;
uniform float gradientFactor;
uniform float gradient;
uniform float gradientAlpha;
uniform float fillAlpha;
uniform bool glow;

uniform vec3 outlineColor;
uniform float outlineOpacity;
uniform vec3 smokeOutline1;
uniform float smokeOutline1Alpha;
uniform vec3 smokeOutline2;
uniform float smokeOutline2Alpha;
uniform vec3 fillColor1;
uniform float fillColor1Alpha;
uniform vec3 fillColor2;
uniform float fillColor2Alpha;
uniform vec3 fillColor3;
uniform float fillColor3Alpha;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise2d(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    mat2 rotate = mat2(0.8, -0.6, 0.6, 0.8);
    for (int i = 0; i < 30; i++) {
        if (i >= clamp(smokeOctaves, 1, 30)) break;
        value += amplitude * noise2d(p);
        p = rotate * p * 2.0 + vec2(17.0, 31.0);
        amplitude *= 0.5;
    }
    return value;
}

float maskAt(vec2 uv) {
    return texture(MaskTexture, clamp(uv, vec2(0.0), vec2(1.0))).a;
}

void main() {
    float center = maskAt(texCoord);
    int q = clamp(quality, 1, 6);
    float radius = clamp(float(lineWidth), 1.0, 64.0);
    vec2 texel = 1.0 / max(resolution, vec2(1.0));
    float surrounding = center;

    for (int x = -6; x <= 6; x++) {
        if (abs(x) > q) continue;
        for (int y = -6; y <= 6; y++) {
            if (abs(y) > q) continue;
            vec2 offset = vec2(x, y) * texel * (radius / float(q));
            surrounding = max(surrounding, maskAt(texCoord + offset));
        }
    }

    float edge = clamp(surrounding - center, 0.0, 1.0);
    if (center <= 0.0 && edge <= 0.0) {
        fragColor = vec4(0.0);
        return;
    }

    vec3 fill = fillColor1;
    vec3 outline = outlineColor;
    float fillOpacity = fillAlpha * fillColor1Alpha;
    float edgeOpacity = outlineOpacity;

    if (shaderMode == 1) {
        vec2 p = texCoord * max(resolution, vec2(1.0)) / 180.0;
        float n = fbm(p + vec2(time * 0.025, -time * 0.018));
        fill = mix(fillColor2, fillColor3, n);
        outline = mix(smokeOutline1, smokeOutline2, n);
        fillOpacity = fillAlpha * mix(fillColor2Alpha, fillColor3Alpha, n);
        edgeOpacity = mix(smokeOutline1Alpha, smokeOutline2Alpha, n);
    } else if (shaderMode == 2) {
        float n = noise2d(texCoord * max(gradientFactor, 0.1) * 8.0 + time * 0.04);
        float t = fract(texCoord.y * max(gradient, 0.0) + n * 0.35 + time * 0.025);
        fill = mix(fillColor1, fillColor2, t);
        outline = mix(outlineColor, fillColor3, t);
        fillOpacity = gradientAlpha * mix(fillColor1Alpha, fillColor2Alpha, t);
    } else if (shaderMode == 3) {
        vec2 cell = floor(texCoord * resolution / 9.0 + vec2(0.0, time * 2.0));
        float flake = smoothstep(0.94, 1.0, hash21(cell));
        fill = mix(fillColor1, vec3(1.0), flake * 0.8);
        fillOpacity = fillAlpha * fillColor1Alpha;
        outline = mix(outlineColor, vec3(1.0), flake * 0.8);
    } else if (shaderMode == 4) {
        float pulse = 0.5 + 0.5 * sin(time * 2.0 + (texCoord.x + texCoord.y) * max(gradientFactor, 0.1));
        fill = mix(fillColor1, fillColor2, pulse);
        outline = mix(outlineColor, fillColor3, pulse);
        fillOpacity = fillAlpha * mix(fillColor1Alpha, fillColor2Alpha, pulse);
    }

    float fillA = center * fillOpacity;
    float edgeA = edge * edgeOpacity;
    if (glow) edgeA = max(edgeA, min(surrounding * 0.35, 0.35));

    float alpha = clamp(max(fillA, edgeA), 0.0, 1.0);
    float colorWeight = max(fillA + edgeA, 0.00001);
    vec3 result = (fill * fillA + outline * edgeA) / colorWeight;
    fragColor = vec4(result, alpha);
}
