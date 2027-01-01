#version 150

uniform vec3 Tone;
uniform float Alpha;

in float across;
in float force;

out vec4 fragColor;

void main() {
    float d = abs(across);
    float core = smoothstep(0.16, 0.05, d);
    float halo = pow(max(1.0 - d, 0.0), 3.0);
    fragColor = vec4((vec3(1.0, 0.98, 0.95) * core + Tone * halo * 0.55) * force * Alpha, 1.0);
}
