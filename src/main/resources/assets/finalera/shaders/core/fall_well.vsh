#version 150

// La pared del pozo. La malla es siempre la misma: acá se curva y se corre con la caída.
in vec3 Position;

uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform vec3 Camera;
uniform vec2 Tube; // radio y largo

out float along;
out float angle;
out vec3 offset;

// La misma cuenta que Descent.center.
vec2 center(float s) {
    return vec2(3.4 * sin(0.043 * s) + 1.7 * sin(0.101 * s + 1.3), 2.9 * cos(0.037 * s) + 1.5 * sin(0.089 * s));
}

void main() {
    // Adelante hace falta detalle; en el fondo alcanza con menos.
    float far = Position.y * Position.y * Tube.y - 4.0;
    along = Camera.z + far;
    angle = Position.x;
    float turn = angle * 6.2831853;
    offset = vec3(center(along) + vec2(cos(turn), sin(turn)) * Tube.x - Camera.xy, far);
    gl_Position = ProjMat * ViewMat * vec4(offset, 1.0);
}
