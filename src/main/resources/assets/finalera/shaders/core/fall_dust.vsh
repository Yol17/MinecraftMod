#version 150

// Polvo de vidrio, brasas y lluvia: la misma malla de tiritas, que pasa una y otra vez.
in vec3 Position; // ángulo, distancia al centro y altura, de cero a uno
in vec2 UV0; // esquina
in vec4 Color; // azar

uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform vec3 Camera;
uniform float Clock;
uniform float Streak; // largo de la estela
uniform float Width;
uniform float Drift; // cuánto corre contra la caída
uniform float Amount;

out vec2 corner;
out float fade;
out vec4 tint;

vec2 center(float s) {
    return vec2(3.4 * sin(0.043 * s) + 1.7 * sin(0.101 * s + 1.3), 2.9 * cos(0.037 * s) + 1.5 * sin(0.089 * s));
}

void main() {
    float span = 46.0;
    float far = mod(Position.z * span - Camera.z - Clock * Drift * (0.6 + 0.8 * Color.r), span) - 3.0;
    float turn = Position.x * 6.2831853 + Clock * (Color.g - 0.5) * 0.5;
    float reach = 0.7 + 10.5 * sqrt(Position.y);
    vec3 spot = vec3(center(Camera.z + far) - Camera.xy + vec2(cos(turn), sin(turn)) * reach, far);
    vec3 other = spot + vec3(center(Camera.z + far + Streak) - center(Camera.z + far), Streak);
    vec3 at = UV0.y > 0.5 ? other : spot;
    vec3 across = normalize(cross(other - spot, spot + vec3(0.0, 0.0, 0.01)));
    float size = Width * (0.5 + 1.1 * Color.b) * (Color.a < 0.06 ? 2.4 : 1.0);
    at += across * (UV0.x * 2.0 - 1.0) * size;
    corner = UV0 * 2.0 - 1.0;
    fade = smoothstep(43.0, 22.0, far) * smoothstep(0.6, 3.0, length(spot)) * step(fract(Color.g * 7.0 + Color.b * 3.0), Amount);
    tint = Color;
    gl_Position = ProjMat * ViewMat * vec4(at, 1.0);
}
