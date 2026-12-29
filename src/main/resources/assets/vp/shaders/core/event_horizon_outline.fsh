#version 150


uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;


in vec2 skyUV;
in vec2 portalUV[15];
in float projectionW;
flat in int layers;
flat in int fastMode;
in vec2 modelUV;

const vec3[] COLORS = vec3[](
    vec3(0.022087, 0.098399, 0.110818),
    vec3(0.011892, 0.095924, 0.089485),
    vec3(0.027636, 0.101689, 0.100326),
    vec3(0.046564, 0.109883, 0.114838),
    vec3(0.064901, 0.117696, 0.097189),
    vec3(0.063761, 0.086895, 0.123646),
    vec3(0.084817, 0.111994, 0.166380),
    vec3(0.097489, 0.154120, 0.091064),
    vec3(0.106152, 0.131144, 0.195191),
    vec3(0.097721, 0.110188, 0.187229),
    vec3(0.133516, 0.138278, 0.148582),
    vec3(0.070006, 0.243332, 0.235792),
    vec3(0.196766, 0.142899, 0.214696),
    vec3(0.047281, 0.315338, 0.321970),
    vec3(0.204675, 0.390010, 0.302066),
    vec3(0.080955, 0.314821, 0.661491)
);

const int[] FAST_LAYERS = int[](1, 4, 7, 10, 12, 14);
const float[] FAST_WEIGHTS = float[](3.0, 3.0, 3.0, 2.0, 2.0, 2.0);
out vec4 fragColor;
void main() {
    if (texture(Sampler0, modelUV).a < 0.1) discard;
    float invW = 1.0 / projectionW;
    vec3 color = texture(Sampler1, skyUV * invW).rgb * COLORS[0];
    for (int i = 0; i < layers; i++) {
        int index = fastMode == 0 ? i : FAST_LAYERS[i];
        float weight = fastMode == 0 ? 1.0 : FAST_WEIGHTS[i];
        color += texture(Sampler2, portalUV[i] * invW).rgb * COLORS[index] * weight;
    }
    fragColor = vec4(color, 1.0);
}
