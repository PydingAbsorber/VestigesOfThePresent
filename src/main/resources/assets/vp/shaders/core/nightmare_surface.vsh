#version 330
#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:sample_lightmap.glsl>
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
out vec4 projected;
out vec4 tint;
out vec2 modelUV;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexLight;
out vec4 lightMapColor;
out vec4 overlayColor;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    projected = gl_Position;
    modelUV = UV0;
    tint = Color;
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexLight = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, vec4(1.0));
    lightMapColor = sample_lightmap(Sampler2, UV2);
    overlayColor = texelFetch(Sampler1, UV1, 0);
}
