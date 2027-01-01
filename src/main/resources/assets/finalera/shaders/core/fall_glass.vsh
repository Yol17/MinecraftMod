#version 150

// Un vidrio con espesor. Además de ubicarlo, calcula por dónde entra la mirada al paisaje de adentro.
in vec3 Position;
in vec2 UV0; // distancia al borde, y uno si es el canto
in vec4 Color; // uno si es borde de afuera, tono
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform vec2 Rest;
uniform float Scale;

out vec3 offset;
out vec3 inside;
out vec2 edge;
out vec2 rest;
out vec2 mark;
out vec3 normal;
out vec3 flatNormal;
out vec4 screen;

void main() {
    vec4 place = ModelViewMat * vec4(Position, 1.0);
    offset = place.xyz;
    rest = Position.xy + Rest;
    inside = vec3(rest * Scale, 3.5);
    edge = UV0;
    mark = Color.rg;
    normal = mat3(ModelViewMat) * Normal;
    flatNormal = mat3(ModelViewMat) * vec3(0.0, 0.0, 1.0);
    gl_Position = ProjMat * ViewMat * place;
    screen = gl_Position;
}
