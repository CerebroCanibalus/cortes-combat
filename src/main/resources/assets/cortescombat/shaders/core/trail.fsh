#version 150

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord;
in float trailAge;

out vec4 fragColor;

// Bayer 4x4: el dissolve del final es un damero ordenado y no ruido, que es lo que hace que se
// lea como pixel art en vez de como una nube sucia.
const float BAYER[16] = float[16](
     0.0,  8.0,  2.0, 10.0,
    12.0,  4.0, 14.0,  6.0,
     3.0, 11.0,  1.0,  9.0,
    15.0,  7.0, 13.0,  5.0);

float bayer(vec2 p) {
    ivec2 cell = ivec2(mod(p, 4.0));
    return (BAYER[cell.x + cell.y * 4] + 0.5) / 16.0;
}

void main() {
    vec4 tex = texture(Sampler0, texCoord);
    float coverage = tex.a * vertexColor.a;
    if (coverage <= 0.01) {
        discard;
    }
    float threshold = bayer(gl_FragCoord.xy);
    // **El final se deshace en damero.** A partir de la mitad de la cinta cada pixel sobrevive
    // si su edad no paso su umbral: el patron queda fijo en pantalla, como el arte de referencia.
    if (trailAge > 0.5 + 0.5 * threshold) {
        discard;
    }
    // Y el borde del humo tambien se dither: donde el perfil de la textura baja, el pixel se va.
    if (coverage < threshold * 0.65) {
        discard;
    }
    fragColor = vec4(vertexColor.rgb * tex.rgb, coverage);
}
