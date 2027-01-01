#version 150

in vec3 Position;
in vec2 UV0; // a lo ancho, y la fuerza

uniform mat4 ViewMat;
uniform mat4 ProjMat;

out float across;
out float force;

void main() {
    across = UV0.x;
    force = UV0.y;
    gl_Position = ProjMat * ViewMat * vec4(Position, 1.0);
}
