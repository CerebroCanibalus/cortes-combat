#version 150

uniform sampler2D Sampler0;
uniform float AstralTime;

in vec4 vertexColor;
in vec2 texCoord;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 4; i++) {
        value += amplitude * noise(p);
        p *= 2.03;
        amplitude *= 0.5;
    }
    return value;
}

void main() {
    // El cosmos se estira a lo largo del haz y se derrite hacia abajo. (o_o)
    vec2 p = vec2(texCoord.x * 2.6, texCoord.y * 7.0 - AstralTime * 0.035);
    p.x += sin(p.y * 1.7 + AstralTime * 0.05) * 0.35;
    float n = fbm(p);
    float grain = texture(Sampler0, vec2(texCoord.x, texCoord.y * 3.0)).r;
    n = mix(n, grain, 0.35);
    float veins = smoothstep(0.42, 0.78, n);
    float hot = smoothstep(0.72, 0.95, fbm(p * 1.9 + 13.0));
    vec3 black = vec3(0.015, 0.0, 0.01);
    vec3 crimson = vec3(0.52, 0.03, 0.06);
    vec3 ember = vec3(1.0, 0.32, 0.12);
    vec3 col = mix(black, crimson, veins);
    col = mix(col, ember, hot * 0.75);
    // Borde negro y centro caliente: el haz se lee redondo. (o_o)
    float edge = 1.0 - abs(texCoord.x * 2.0 - 1.0);
    col *= 0.35 + 0.65 * smoothstep(0.0, 0.6, edge);
    float alpha = clamp(vertexColor.a * (0.45 + 0.55 * n), 0.0, 1.0);
    alpha *= smoothstep(0.0, 0.18, edge);
    if (alpha <= 0.01) {
        discard;
    }
    fragColor = vec4(col * vertexColor.rgb, alpha);
}
