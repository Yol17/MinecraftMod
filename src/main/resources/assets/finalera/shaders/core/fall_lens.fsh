#version 150

// El último paso: velocidad, colores que se separan hacia los bordes, resplandor, destellos y grano.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform vec2 Focus;
uniform float Rush;
uniform float Aberration;
uniform float Flash;
uniform vec3 FlashTone;
uniform float White;
uniform float Clock;
uniform float Ratio;

in vec2 uv;

out vec4 fragColor;

float grain(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233)) + Clock * 43.7) * 43758.5453);
}

void main() {
    vec2 away = uv - Focus;
    float far = dot(away * vec2(Ratio, 1.0), away * vec2(Ratio, 1.0));
    vec2 smear = away * Rush * 0.085 * smoothstep(0.02, 0.5, far);
    vec2 split = away * Aberration * 0.011 * smoothstep(0.0, 0.6, far);
    vec3 color = vec3(0.0);
    float shift = grain(gl_FragCoord.xy) * 0.9;
    for (int i = 0; i < 7; i++) {
        vec2 at = uv - smear * (float(i) + shift) / 7.0;
        color.r += texture(Sampler0, at + split).r;
        color.g += texture(Sampler0, at).g;
        color.b += texture(Sampler0, at - split).b;
    }
    color /= 7.0;
    vec3 soft = texture(Sampler1, uv).rgb;
    vec3 wide = texture(Sampler2, uv).rgb;
    color += soft * 0.34 + wide * 0.38;
    color = mix(color, color * color * (3.0 - 2.0 * clamp(color, 0.0, 1.0)), 0.32);
    color *= 1.0 - 0.62 * smoothstep(0.22, 1.05, far);
    color += FlashTone * Flash * (0.45 + 0.55 * smoothstep(0.9, 0.0, far));
    // Lo que se pasa de blanco se dobla en vez de cortarse.
    color = mix(color, 1.0 - exp(-color * 1.55), smoothstep(0.55, 1.25, max(color.r, max(color.g, color.b))) * 0.75);
    color += (grain(gl_FragCoord.xy + 7.0) - 0.5) * 0.022;
    color = mix(color, vec3(1.0, 0.97, 0.9), smoothstep(0.0, 1.0, clamp(White * 2.6 - far * 1.6 * (1.0 - White), 0.0, 1.0)));
    fragColor = vec4(color, 1.0);
}
