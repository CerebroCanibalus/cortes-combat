#version 150

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 texProj0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    // **Coordenadas proyectivas, igual que rendertype_end_portal**: las capas se muestrean sobre
    // la proyeccion de pantalla, asi que el bloque se ve con profundidad y hace parallax al mover
    // la camara. (o_o)
    vec4 projection = gl_Position * 0.5;
    projection.xy = vec2(projection.x + gl_Position.w, projection.y + gl_Position.w);
    projection.zw = gl_Position.zw;
    texProj0 = projection;
}
