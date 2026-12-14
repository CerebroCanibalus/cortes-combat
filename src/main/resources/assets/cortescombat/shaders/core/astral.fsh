#version 150

uniform sampler2D Sampler0;
uniform float AstralTime;

in vec4 vertexColor;
in vec2 texCoord;

out vec4 fragColor;

// Hash sin dependencias: un valor 0..1 por celda. (o_o)
float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

// Paleta de estrellas: blanco calido, brasa, carmesi y unos pocos azules/violetas. (o_o)
vec3 starTint(float pick) {
    if (pick < 0.36) {
        return vec3(1.00, 0.93, 0.80);
    }
    if (pick < 0.62) {
        return vec3(1.00, 0.45, 0.16);
    }
    if (pick < 0.82) {
        return vec3(0.78, 0.10, 0.12);
    }
    if (pick < 0.93) {
        return vec3(0.58, 0.78, 1.00);
    }
    return vec3(0.68, 0.46, 0.98);
}

// Una capa de estrellas-pixel nitidas: la mayoria de las celdas estan vacias. (o_o)
vec3 starLayer(vec2 uv, float time, float seed, float empty) {
    vec2 cell = floor(uv);
    vec2 f = fract(uv);
    float rnd = hash(cell + seed);
    if (rnd < empty) {
        return vec3(0.0);
    }
    float px = hash(cell + seed + 7.3);
    float py = hash(cell + seed + 19.1);
    vec2 pos = 0.22 + 0.56 * vec2(px, py);
    float size = mix(0.07, 0.19, hash(cell + seed + 3.7));
    vec2 d = abs(f - pos);
    float shape = step(max(d.x, d.y), size);
    float twinkle = 0.55 + 0.45 * sin(time * (1.1 + 2.6 * px) + rnd * 57.0);
    float bright = mix(0.35, 1.0, hash(cell + seed + 29.3)) * twinkle;
    return starTint(hash(cell + seed + 13.7)) * shape * bright;
}

void main() {
    // **Como el portal del End**: un vacio casi negro con estrellas-pixel dispersas en capas
    // que se deslizan a distinta velocidad y parpadean; nada de niebla ni ruido. (o_o)
    float t = AstralTime;
    vec2 uv = texCoord;

    vec3 stars = vec3(0.0);
    stars += starLayer(uv * vec2(2.0, 7.0) + vec2(t * 0.008, -t * 0.022), t, 9.0, 0.86) * 1.25;
    stars += starLayer(uv * vec2(3.0, 11.0) + vec2(t * 0.012, -t * 0.040), t, 1.0, 0.76);
    stars += starLayer(uv * vec2(5.0, 18.0) + vec2(-t * 0.016, -t * 0.065), t, 5.0, 0.84);
    stars += starLayer(uv * vec2(8.0, 28.0) + vec2(t * 0.020, -t * 0.090), t, 14.0, 0.80) * 0.55;

    // Polvo fino del mapa de estrellas generado, muy tenue. (o_o)
    float dust = texture(Sampler0, uv * vec2(2.0, 6.0) + vec2(t * 0.004, -t * 0.010)).r;
    stars += vec3(dust) * smoothstep(0.55, 0.95, dust) * 0.35;

    float edge = 1.0 - abs(texCoord.x * 2.0 - 1.0);
    // Fondo: casi negro, con un tinte carmesi tenue en el centro del haz. (o_o)
    vec3 col = vec3(0.012, 0.004, 0.014);
    col += vec3(0.050, 0.008, 0.016) * smoothstep(0.05, 0.95, edge);
    col += stars;

    float alpha = vertexColor.a * smoothstep(0.0, 0.16, edge);
    if (alpha <= 0.01) {
        discard;
    }
    fragColor = vec4(col * vertexColor.rgb, alpha);
}
