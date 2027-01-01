#version 150

// Los años, hechos de cubitos de ámbar. Al pasarles al lado se desarman.
in vec3 Position;
in vec2 UV0;
in vec4 Color; // tres números al azar por cubito
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform float Burst;
uniform float Clock;

out vec2 face;
out vec3 normal;
out vec3 offset;
out float seed;

void main() {
    vec3 dice = Color.rgb * 2.0 - 1.0;
    vec3 at = Position;
    // Flotan apenas, cada uno a su ritmo.
    at += dice * 0.07 * sin(Clock * 2.0 + Color.a * 40.0);
    at += dice * vec3(4.0, 4.0, 3.0) * Burst + vec3(0.0, 0.0, -5.0) * Burst * Color.a;
    vec4 place = ModelViewMat * vec4(at, 1.0);
    offset = place.xyz;
    normal = normalize(mat3(ModelViewMat) * Normal);
    face = UV0;
    seed = Color.a;
    gl_Position = ProjMat * ViewMat * place;
}
