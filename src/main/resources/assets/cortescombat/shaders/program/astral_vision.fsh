#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform vec2 OutSize;
uniform float AstralTime;

in vec2 texCoord;

out vec4 fragColor;

// La vision astral al pisar el Residuo: toda la camara se arremolina, se ondula y se
// desfasa en canales con una aberracion cromatica violenta que gira y late. (o_o)
void main() {
    float t = AstralTime;
    float aspect = InSize.x / InSize.y;

    // 1) Espiral viva: el giro depende del radio y respira, mas fuerte lejos del centro. (o_o)
    vec2 p = texCoord * 2.0 - 1.0;
    p.x *= aspect;
    float r = length(p);
    float swirl = (0.55 + 0.35 * sin(t * 1.7 + r * 4.2))
            * sin(t * 0.9 + r * 3.1) * smoothstep(0.05, 1.1, r);
    float cs = cos(swirl);
    float sn = sin(swirl);
    p = mat2(cs, -sn, sn, cs) * p;

    // 2) Ondulacion liquida de toda la pantalla, con dos frecuencias cruzadas. (o_o)
    vec2 wave = vec2(
            sin(p.y * 4.5 + t * 3.1) + 0.45 * sin(p.y * 9.0 - t * 5.3 + p.x * 3.4),
            cos(p.x * 4.2 - t * 2.7) + 0.45 * cos(p.x * 8.5 + t * 4.9 + p.y * 2.8)
    ) * 0.022;

    // 3) Pulso radial: el vacio late hacia afuera. (o_o)
    float rr = max(r, 1e-4);
    vec2 radial = p / rr;
    float pulse = sin(rr * 7.0 - t * 6.0) * 0.018 * smoothstep(0.1, 1.0, rr);
    p += wave + radial * pulse;

    p.x /= aspect;
    vec2 uv = p * 0.5 + 0.5;

    // 4) Aberracion cromatica severa: la direccion gira, la fuerza late y crece hacia los
    // bordes; los canales rojo y azul se separan en direcciones opuestas, con un fantasma
    // extra para que se sienta como un desgarro. (o_o)
    vec2 center = texCoord - 0.5;
    float edge = length(center * vec2(aspect, 1.0));
    float throb = 0.55 + 0.45 * sin(t * 5.3) * sin(t * 2.1 + 1.0);
    float spin = t * 2.3;
    vec2 swing = vec2(cos(spin), sin(spin));
    vec2 radialDir = normalize(center + 1e-5);
    float aberr = (0.010 + 0.022 * throb) * (0.35 + 1.35 * edge);
    vec2 shiftR = (radialDir * 0.85 + swing * 0.55) * aberr;
    vec2 shiftB = -(radialDir * 0.85 - swing * 0.55) * aberr;

    float red = texture(DiffuseSampler, uv + shiftR).r;
    float green = texture(DiffuseSampler, uv).g;
    float blue = texture(DiffuseSampler, uv + shiftB).b;

    red = red * 0.85 + texture(DiffuseSampler, uv + (radialDir * 0.4 + swing) * aberr * 2.1).r * 0.25;
    blue = blue * 0.90 - 0.0;
    blue += texture(DiffuseSampler, uv - swing * aberr * 1.8).b * 0.15;
    vec3 col = vec3(red, green, blue);

    // 5) Tinte astral, vineta que respira y borde carmesi. (o_o)
    float vig = smoothstep(1.25, 0.25, edge * 1.15);
    col *= mix(0.55, 1.0, vig) * (0.94 + 0.06 * sin(t * 3.7));
    col += vec3(0.08, 0.012, 0.03) * (1.0 - vig) * (0.5 + 0.5 * sin(t * 4.1));
    col.r = min(1.0, col.r * (1.0 + 0.18 * (1.0 - vig)));
    col.b = min(1.0, col.b * (1.0 + 0.12 * vig));

    fragColor = vec4(col, 1.0);
}
