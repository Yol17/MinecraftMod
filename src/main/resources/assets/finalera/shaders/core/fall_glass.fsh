#version 150

uniform sampler2D Sampler0; // el paisaje: color, y en el alfa qué tan cerca está cada punto
uniform sampler2D Sampler1; // el animal
uniform sampler2D Sampler2; // lo que hay detrás del vidrio
uniform sampler2D Sampler3; // ruido
uniform mat4 ViewMat;
uniform vec3 Eye;
uniform vec3 Glow;
uniform vec3 Far;
uniform vec2 Photo; // cuánto abarca la foto
uniform vec4 Beast; // dónde está parado: x, y, distancia y alto
uniform vec4 BeastLook; // uno si hay, y la proporción de su imagen
uniform float Kind; // uno si es ventana, cero si es una astilla transparente
uniform float Crack;
uniform float Rim;
uniform float Alpha;
uniform float Clock;
uniform float Flash;

in vec3 offset;
in vec3 inside;
in vec2 edge;
in vec2 rest;
in vec2 mark;
in vec3 normal;
in vec3 flatNormal;
in vec4 screen;

out vec4 fragColor;

const int STEPS = 22;

float near(vec2 uv) {
    float a = textureLod(Sampler0, uv, 0.0).a;
    return a * a * 0.5;
}

// Sigue la mirada adentro del paisaje hasta chocar con algo. Va de cerca a lejos en pasos iguales de "uno sobre la distancia",
// que es como se corren las cosas al mirarlas de costado.
vec3 landscape(vec3 from, vec3 way) {
    vec2 slope = way.xy / way.z;
    vec2 end = slope / Photo;
    vec2 span = (from.xy - slope * from.z) / Photo;
    float w = 0.34;
    float stride = w / float(STEPS);
    vec2 lodUv = (end + span * 0.06) * 0.5;
    float lod = log2(max(length(vec2(dFdx(lodUv.x), dFdy(lodUv.y))) * 1280.0, 0.001)) - 0.25;
    float last = w;
    float hit = 0.0;
    for (int i = 0; i < STEPS; i++) {
        vec2 uv = (end + span * w) * vec2(0.5, -0.5) + 0.5;
        float d = near(uv);
        // Lo que está mucho más cerca que la mirada queda adelante: se pasa por detrás.
        if (d >= w && d - w < stride + w * 0.5) {
            float a = w;
            float b = last;
            for (int k = 0; k < 4; k++) {
                float m = (a + b) * 0.5;
                if (near((end + span * m) * vec2(0.5, -0.5) + 0.5) >= m) {
                    a = m;
                } else {
                    b = m;
                }
            }
            hit = a;
            break;
        }
        last = w;
        w -= stride;
    }
    vec2 uv = end + span * hit;
    vec2 over = max(abs(uv) - 0.97, 0.0);
    vec2 at = clamp(uv, -0.995, 0.995) * vec2(0.5, -0.5) + 0.5;
    vec3 color = textureLod(Sampler0, at, max(lod, 0.0)).rgb;
    color = mix(color, Far * 1.1, clamp(length(over) * 2.2, 0.0, 0.85));
    if (BeastLook.x > 0.5) {
        float plane = 1.0 / Beast.z;
        vec2 spot = (end + span * plane) * Photo * Beast.z;
        vec2 beast = vec2((spot.x - Beast.x) / (Beast.w * BeastLook.y), (spot.y - Beast.y) / Beast.w);
        if (hit < plane * 1.02 && beast.x > 0.0 && beast.x < 1.0 && beast.y > 0.0 && beast.y < 1.0) {
            vec4 body = texture(Sampler1, beast);
            // Una silueta a contraluz: casi negra, con un filo de la luz de la época.
            vec2 pixel = vec2(0.008);
            float lit = clamp(body.a * 2.0 - texture(Sampler1, beast + vec2(pixel.x, pixel.y)).a - texture(Sampler1, beast + vec2(-pixel.x, pixel.y)).a, 0.0, 1.0);
            vec3 dark = body.rgb * 0.34 + Far * 0.05;
            color = mix(color, dark + Glow * lit * 0.55, smoothstep(0.35, 0.65, body.a));
        }
    }
    return color;
}

vec3 reflected(vec3 way) {
    // Lo que el vidrio espeja: la luz del fondo, la sombra de arriba y unas vetas que corren.
    float ahead = way.z * 0.5 + 0.5;
    float veins = texture(Sampler3, way.xy * 0.6 + vec2(0.0, Clock * 0.07)).r;
    return mix(Far * 0.35, Glow, ahead * ahead) * (0.45 + 1.1 * smoothstep(0.45, 0.8, veins));
}

void main() {
    float away = length(offset);
    vec3 look = offset / away;
    float cracked = mix(smoothstep(Crack + 0.2, Crack - 1.4, length(rest * vec2(1.0, 1.25))), 1.0, mark.x);
    bool side = edge.y > 0.5;
    float in_ = mix(1.0, clamp(edge.x, 0.0, 1.0), cracked);
    vec3 plain = normalize(flatNormal);
    vec3 bent = normalize(mix(plain * sign(dot(normal, plain) + 1.0e-4), normal, cracked));
    if (dot(bent, look) > 0.0) {
        bent = -bent;
    }
    vec3 eyeNormal = mat3(ViewMat) * bent;
    vec2 at = screen.xy / screen.w * 0.5 + 0.5;
    float bevel = 1.0 - in_;
    float facing = clamp(-dot(bent, look), 0.0, 1.0);

    // La luz se desvía en los bordes, y los colores no se desvían todos igual.
    vec2 push = -eyeNormal.xy * (0.016 + 0.07 * bevel) / max(1.0, away * 0.08);
    vec3 behind = vec3(texture(Sampler2, at + push * 0.82).r, texture(Sampler2, at + push).g, texture(Sampler2, at + push * 1.22).b);
    vec3 color;
    if (Kind > 0.5 && !side) {
        vec3 way = inside - Eye;
        way.xy += (bent.xy - plain.xy * sign(dot(bent, plain))) * bevel * 0.5 * way.z * vec2(-1.0, 1.0);
        vec3 scene = landscape(inside, way);
        scene = pow(scene, vec3(1.06));
        scene = mix(vec3(dot(scene, vec3(0.299, 0.587, 0.114))), scene, 1.14);
        color = mix(scene, behind, bevel * 0.45);
    } else {
        color = behind * (side ? 0.8 : 0.96) + Glow * 0.035;
    }
    float mirror = 0.045 + 0.85 * pow(1.0 - facing, 4.0);
    color += reflected(reflect(look, bent)) * mirror * (Kind > 0.5 ? 0.55 : 0.9);
    // Un destello que cruza la cara cuando el vidrio se da vuelta.
    vec3 bounce = reflect(look, normalize(plain * -sign(dot(plain, look)) + 0.05 * (texture(Sampler3, rest * 0.05).rgb - 0.5)));
    float glint = pow(clamp(dot(bounce, normalize(vec3(0.35, 0.55, -0.65))), 0.0, 1.0), 42.0);
    color += Glow * glint * 0.4;

    // El filo: casi blanco justo en el borde, ámbar alrededor.
    vec3 amber = vec3(1.0, 0.56, 0.14);
    float core = side ? 0.55 : exp(-in_ * 9.0) * cracked;
    float halo = side ? 0.8 : pow(1.0 - in_, 1.6) * cracked;
    float breath = 0.82 + 0.18 * sin(Clock * 4.0 + mark.y * 30.0);
    color += (vec3(1.0, 0.86, 0.6) * core * 0.95 + amber * halo * 0.5) * Rim * breath;
    color *= 1.0 + Flash * 0.35;
    color = mix(Far, color, exp(-away / 95.0) * 0.55 + 0.45 * smoothstep(80.0, 30.0, away));
    fragColor = vec4(color, Alpha);
}
