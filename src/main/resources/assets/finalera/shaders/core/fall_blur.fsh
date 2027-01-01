#version 150

// El resplandor: se queda con lo más brillante y lo desparrama en dos pasadas.
uniform sampler2D Sampler0;
uniform vec2 Direction;
uniform float Threshold;

in vec2 uv;

out vec4 fragColor;

vec3 bright(vec2 at) {
    vec3 color = texture(Sampler0, at).rgb;
    if (Threshold <= 0.0) {
        return color;
    }
    float top = max(color.r, max(color.g, color.b));
    return color * smoothstep(Threshold, 1.1, top);
}

void main() {
    vec3 sum = bright(uv) * 0.1964;
    sum += (bright(uv + Direction * 1.411) + bright(uv - Direction * 1.411)) * 0.2969;
    sum += (bright(uv + Direction * 3.294) + bright(uv - Direction * 3.294)) * 0.0945;
    sum += (bright(uv + Direction * 5.176) + bright(uv - Direction * 5.176)) * 0.0104;
    fragColor = vec4(sum, 1.0);
}
