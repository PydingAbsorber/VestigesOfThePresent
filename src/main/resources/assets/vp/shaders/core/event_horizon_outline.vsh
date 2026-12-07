#version 150
#moj_import <projection.glsl>
#moj_import <matrix.glsl>
in vec3 Position;
in vec4 Color;
in vec2 UV0;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec2 ScreenSize;
uniform float GameTime;
uniform int EndPortalLayers;
out vec2 skyUV;
out vec2 portalUV[15];
out float projectionW;
flat out int layers;
flat out int fastMode;
out vec2 modelUV;
const float OUTLINE_PIXELS = 16.0;
const float GUI_OUTLINE_PIXELS = 2.5;
const int[] FAST_LAYERS = int[](1, 4, 7, 10, 12, 14);
const mat4 SCALE_TRANSLATE = mat4(
    0.5, 0.0, 0.0, 0.25,
    0.0, 0.5, 0.0, 0.25,
    0.0, 0.0, 1.0, 0.0,
    0.0, 0.0, 0.0, 1.0
);

mat4 end_portal_layer(float layer) {
    mat4 translate = mat4(
        1.0, 0.0, 0.0, 17.0 / layer,
        0.0, 1.0, 0.0, (2.0 + layer / 1.5) * (GameTime * 1.5),
        0.0, 0.0, 1.0, 0.0,
        0.0, 0.0, 0.0, 1.0
    );

    mat2 rotate = mat2_rotate_z(radians((layer * layer * 4321.0 + layer * 9.0) * 2.0));

    mat2 scale = mat2((4.5 - layer / 4.0) * 2.0);

    return mat4(scale * rotate) * translate * SCALE_TRANSLATE;
}


void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vec2 direction = (Color.rg * 255.0 - 128.0) / 127.0;
    float outlinePixels = Color.b > 0.5 ? GUI_OUTLINE_PIXELS : OUTLINE_PIXELS;
    gl_Position.xy += direction * (2.0 * outlinePixels / max(ScreenSize, vec2(1.0))) * gl_Position.w;
    vec4 projected = projection_from_position(gl_Position);
    skyUV = projected.xy;
    projectionW = projected.w;
    fastMode = Color.b > 0.5 ? 0 : 1;
    layers = fastMode == 0 ? clamp(EndPortalLayers, 1, 15) : 6;
    for (int i = 0; i < layers; i++) {
        int index = fastMode == 0 ? i : FAST_LAYERS[i];
        portalUV[i] = (projected * end_portal_layer(float(index + 1))).xy;
    }
    modelUV = UV0;
}
