#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float AstralTime;

out vec4 vertexColor;
out vec2 texCoord;
out vec4 texProj0;

void main() {
    // Temblor sutil del cosmos. (o_o)
    float wobble = sin(AstralTime * 0.27 + UV0.y * 13.0) * 0.012;
    vec3 moved = Position + vec3(wobble, wobble * 0.6, -wobble);
    gl_Position = ProjMat * ModelViewMat * vec4(moved, 1.0);
    vertexColor = Color;
    texCoord = UV0;
    // **Coordenadas proyectivas, como el portal del End**: las capas se muestrean sobre la
    // proyeccion de pantalla, asi que la textura se ve a profundidad y hace parallax con la
    // camara en vez de quedar pegada a la cara del tubo. (o_o)
    vec4 position = gl_Position;
    vec4 projection = position * 0.5;
    projection.xy = vec2(projection.x + position.w, projection.y + position.w);
    projection.zw = position.zw;
    texProj0 = projection;
}
