#version 150

uniform vec3 Tone;
uniform vec3 Glow;
uniform float Alpha;

in vec2 corner;
in float fade;
in vec4 tint;

out vec4 fragColor;

void main() {
    float body = (1.0 - corner.x * corner.x) * (1.0 - corner.y * corner.y);
    fragColor = vec4(mix(Tone, Glow, tint.r * 0.6) * body * fade * Alpha * (0.35 + 0.65 * tint.g), 1.0);
}
