#version 150

uniform sampler2D Sampler0;
uniform vec3 GlowA;
uniform vec3 MiddleA;
uniform vec3 ShadowA;
uniform vec3 GlowB;
uniform vec3 MiddleB;
uniform vec3 ShadowB;
uniform float Border; // a qué profundidad cambia la época
uniform vec2 Tube;
uniform float Layer; // 0 la pared, 1 las nubes de adelante
uniform float Clock;
uniform float Flash;
uniform float Embers;
uniform float Storm;

in float along;
in float angle;
in vec3 offset;

out vec4 fragColor;

void main() {
    float far = length(offset);
    float next = smoothstep(Border - 3.0, Border + 3.0, along);
    vec3 glow = mix(GlowA, GlowB, next);
    vec3 middle = mix(MiddleA, MiddleB, next);
    vec3 shadow = mix(ShadowA, ShadowB, next);
    vec2 uv = vec2(angle * 2.0, along * 0.021);
    // Todo gira despacio, y se retuerce hacia el fondo.
    uv.x += Clock * 0.012 + along * 0.0035;
    vec2 warp = texture(Sampler0, uv * 0.5 + vec2(0.0, Clock * 0.01)).rg - 0.5;
    float deep = exp(-far / 38.0);
    if (Layer > 0.5) {
        // Jirones de nube entre la pared y los vidrios.
        float puff = texture(Sampler0, vec2(angle * 2.0 - Clock * 0.02, along * 0.03) + warp * 0.35).r;
        float wisps = smoothstep(0.56, 0.86, puff) * smoothstep(3.0, 12.0, far) * deep;
        vec3 lit = mix(middle, glow, 0.35 + 0.4 * puff) * (0.7 + Flash);
        fragColor = vec4(lit, wisps * 0.5);
        return;
    }
    float cloud = texture(Sampler0, uv + warp * 0.28).r;
    float fine = texture(Sampler0, uv * 3.0 + warp * 0.5).g;
    vec3 color = mix(shadow, middle, smoothstep(0.34, 0.86, cloud) * 0.75);
    color += middle * pow(fine, 3.0) * 0.55;
    // Las capas de la tierra, una por cada tiempo.
    float strata = texture(Sampler0, vec2(along * 0.11 + warp.x * 0.25, 0.37)).r;
    color *= 0.62 + 0.75 * strata;
    // La pared también está rajada: una red de hilos ámbar que late.
    vec4 cells = texture(Sampler0, uv * 1.5);
    float line = smoothstep(0.045, 0.0, cells.b);
    float halo = smoothstep(0.24, 0.0, cells.b);
    float alive = smoothstep(0.42, 0.72, texture(Sampler0, uv * 0.5 - vec2(Clock * 0.03, Clock * 0.05)).r);
    alive *= 0.75 + 0.25 * sin(Clock * 3.0 + along * 0.4);
    vec3 amber = mix(vec3(1.0, 0.52, 0.12), vec3(1.0, 0.25, 0.06), Embers);
    color *= 0.82 + 0.36 * cells.a;
    color += amber * (line * 1.05 + halo * halo * 0.2) * alive * (1.0 + Embers * 0.8);
    color *= 0.78 + Flash * mix(1.3, 0.9, Storm);
    color *= mix(1.0, 0.62, Storm);
    // Al fondo todo se pierde en la luz de la época que viene.
    vec3 light = glow * (0.68 + 0.2 * cloud) * mix(1.0, 0.3 + Flash * 0.9, Storm);
    color = mix(light, color, pow(deep, 0.62) * smoothstep(118.0, 50.0, far));
    fragColor = vec4(color, 1.0);
}
