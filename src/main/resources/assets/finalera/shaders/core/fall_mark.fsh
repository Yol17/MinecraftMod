#version 150

uniform float Alpha;
uniform float Burst;
uniform float Clock;
uniform vec3 Glow;
uniform vec3 Far;

in vec2 face;
in vec3 normal;
in vec3 offset;
in float seed;

out vec4 fragColor;

void main() {
    vec2 to = abs(face * 2.0 - 1.0);
    float edge = smoothstep(0.66, 1.0, max(to.x, to.y));
    vec3 look = normalize(offset);
    float facing = clamp(-dot(normal, look), 0.0, 1.0);
    // Ámbar: más oscuro al medio, con luz propia y el filo encendido.
    vec3 color = mix(vec3(0.5, 0.15, 0.01), vec3(0.98, 0.5, 0.08), facing * 0.75 + 0.25 * seed);
    color *= 0.78 + 0.2 * sin(Clock * 3.0 + seed * 25.0);
    color += vec3(1.0, 0.8, 0.42) * (edge * 0.62 + 0.03);
    color += Glow * pow(1.0 - facing, 3.0) * 0.3;
    color = mix(Far, color, exp(-length(offset) / 110.0));
    fragColor = vec4(color, Alpha * (1.0 - smoothstep(0.55, 1.0, Burst)));
}
