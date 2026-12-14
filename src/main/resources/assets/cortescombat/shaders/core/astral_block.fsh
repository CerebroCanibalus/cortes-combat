#version 150

uniform sampler2D Sampler0;
uniform float GameTime;

in vec4 texProj0;

out vec4 fragColor;

// **El shader del Residuo Astral: la misma pila que rendertype_end_portal.** Doce capas del mapa
// de estrellas proyectadas sobre la pantalla, cada una rotada, escalada y deslizandose a su
// velocidad, tenidas con la paleta astral. Eso es lo que le da profundidad y parallax al bloque
// (la textura no queda pegada a las caras del cubo). (o_o)
const int LAYERS = 12;

// Cada capa tine sus estrellas distinto: carmesi oscuro, brasa, blanco calido y algun
// violeta/azul para el guino del portal del End. (o_o)
const vec3[] COLORS = vec3[](
    vec3(0.180, 0.028, 0.022),
    vec3(0.240, 0.048, 0.024),
    vec3(0.300, 0.070, 0.030),
    vec3(0.400, 0.110, 0.040),
    vec3(0.280, 0.055, 0.050),
    vec3(0.520, 0.170, 0.060),
    vec3(0.420, 0.300, 0.190),
    vec3(0.150, 0.120, 0.230),
    vec3(0.220, 0.170, 0.320),
    vec3(0.110, 0.170, 0.320),
    vec3(0.560, 0.400, 0.240),
    vec3(0.330, 0.260, 0.260)
);

const mat4 SCALE_TRANSLATE = mat4(
    0.5, 0.0, 0.0, 0.25,
    0.0, 0.5, 0.0, 0.25,
    0.0, 0.0, 1.0, 0.0,
    0.0, 0.0, 0.0, 1.0
);

// La matriz de una capa, calcada de end_portal_layer: escala y rotacion propias por capa, y
// deriva en Y proporcional a la capa. (o_o)
mat4 layerMatrix(float layer, float gameTime) {
    mat4 translate = mat4(
        1.0, 0.0, 0.0, 17.0 / layer,
        0.0, 1.0, 0.0, (2.0 + layer / 1.5) * (gameTime * 1.5),
        0.0, 0.0, 1.0, 0.0,
        0.0, 0.0, 0.0, 1.0
    );
    float angle = radians((layer * layer * 4321.0 + layer * 9.0) * 2.0);
    mat2 rotate = mat2(cos(angle), -sin(angle), sin(angle), cos(angle));
    mat2 scale = mat2((4.5 - layer / 4.0) * 2.0);
    return mat4(scale * rotate) * translate * SCALE_TRANSLATE;
}

// **Distorsion en espiral sutil**: el uv proyectivo gira alrededor del centro de la pantalla en
// funcion del radio (espiral) y el angulo respira con el tiempo. Se aplica antes de las capas
// para que todo el cosmos se arremoline junto, como si mirara por un remolino. (o_o)
vec4 spiralProjection(vec4 proj, float ticks) {
    vec2 uv = proj.xy / proj.w;
    vec2 p = uv * 2.0 - 1.0;
    float r = length(p);
    float ramp = smoothstep(0.02, 1.05, r);
    float angle = (0.38 * r + 0.15 * sin(ticks * 0.06 + r * 4.5) + ticks * 0.018) * ramp;
    float c = cos(angle);
    float s = sin(angle);
    p = mat2(c, -s, s, c) * p;
    // Latido radial muy leve para que no sea solo una rotacion. (o_o)
    p *= 1.0 + 0.02 * sin(ticks * 0.09 + r * 3.0) * ramp;
    vec2 warped = p * 0.5 + 0.5;
    return vec4(warped * proj.w, proj.zw);
}

void main() {
    // GameTime ya viene normalizado por ShaderInstance como en el portal del End; en ticks
    // vuelve a ser el reloj de juego para la espiral. (o_o)
    float ticks = GameTime * 24000.0;
    vec4 base = spiralProjection(texProj0, ticks);
    vec3 color = vec3(0.040, 0.010, 0.018);
    for (int i = 0; i < LAYERS; i++) {
        float layer = float(i + 1);
        color += textureProj(Sampler0, base * layerMatrix(layer, GameTime)).rgb * COLORS[i];
    }
    fragColor = vec4(color, 1.0);
}
