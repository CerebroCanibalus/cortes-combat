#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float TrailTime;

out vec4 vertexColor;
out vec2 texCoord;
out float trailAge;

void main() {
    // UV0.y es la edad del punto: 0 en la cabeza, 1 en la cola.
    float age = UV0.y;
    trailAge = age;
    // TrailTime viene en ticks (20 por segundo). El viento mueve lo que ya paso, no la punta:
    // la amplitud crece con la edad y dos senos de frecuencia distinta evitan la serpentina
    // mecanica. (o_o)
    float t = TrailTime * 0.35;
    float sway = sin(t + age * 9.0 + Position.y * 1.7) * 0.18 * age
               + sin(t * 1.7 + age * 5.0) * 0.10 * age;
    vec3 moved = Position;
    moved.x += sway;
    moved.z += cos(t * 0.81 + age * 7.0 + Position.x * 1.3) * 0.12 * age;
    gl_Position = ProjMat * ModelViewMat * vec4(moved, 1.0);
    vertexColor = Color;
    texCoord = UV0;
}
