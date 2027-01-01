#version 150

in vec3 Position;
uniform mat4 RayMatrix;
out vec3 eyeRay;

void main() {
    gl_Position = vec4(Position.xy, 0.99999, 1.0);
    // Cancel camera translation (including view bob) before interpolating across the triangle.
    vec4 nearPoint = RayMatrix * vec4(Position.xy, -1.0, 1.0);
    vec4 farPoint = RayMatrix * vec4(Position.xy, 1.0, 1.0);
    eyeRay = farPoint.xyz * nearPoint.w - nearPoint.xyz * farPoint.w;
}
