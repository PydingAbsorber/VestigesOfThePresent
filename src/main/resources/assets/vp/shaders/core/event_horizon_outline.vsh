#version 330
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:matrix.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
in vec3 Position;
in vec4 Color;
in vec2 UV0;
out vec2 skyUV;
out vec2 portalUV[6];
out float projectionW;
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
    gl_Position.z += 0.00015 * gl_Position.w;
    vec4 projected = projection_from_position(gl_Position);
    skyUV = projected.xy;
    projectionW = projected.w;
    for (int i = 0; i < 6; i++) {
        int index = FAST_LAYERS[i];
        portalUV[i] = (projected * end_portal_layer(float(index + 1))).xy;
    }
    modelUV = UV0;
}
