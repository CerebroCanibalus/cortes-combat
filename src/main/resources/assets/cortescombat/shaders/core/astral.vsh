#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float AstralTime;

out vec4 vertexColor;
out vec2 texCoord;

void main() {
    // Temblor sutil del cosmos: crece hacia el centro del haz y se apaga en la punta. (o_o)
    float wobble = sin(AstralTime * 0.27 + UV0.y * 13.0) * 0.012;
    vec3 moved = Position + vec3(wobble, wobble * 0.6, -wobble);
    gl_Position = ProjMat * ModelViewMat * vec4(moved, 1.0);
    vertexColor = Color;
    texCoord = UV0;
}
