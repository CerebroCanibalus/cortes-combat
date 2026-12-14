#version 150

uniform sampler2D Sampler0;
uniform float AstralTime;

in vec4 vertexColor;
in vec2 texCoord;
in vec4 texProj0;

out vec4 fragColor;

// Mismo esquema que el portal del End: una pila de capas de la misma textura de estrellas,
// cada una rotada, escalada y deslizandose a su velocidad, muestreadas sobre la proyeccion de
// la pantalla. La suma da profundidad y parallax real al mover la camara. (o_o)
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

void main() {
    float gameTime = mod(AstralTime, 24000.0) / 24000.0;
    // El vacio carmesi oscuro de fondo; las capas de estrellas van encima. (o_o)
    vec3 color = vec3(0.040, 0.010, 0.018);
    for (int i = 0; i < LAYERS; i++) {
        float layer = float(i + 1);
        color += textureProj(Sampler0, texProj0 * layerMatrix(layer, gameTime)).rgb * COLORS[i];
    }

    float edge = 1.0 - abs(texCoord.x * 2.0 - 1.0);
    float alpha = vertexColor.a * smoothstep(0.0, 0.16, edge);
    if (alpha <= 0.01) {
        discard;
    }
    fragColor = vec4(color * vertexColor.rgb, alpha);
}
