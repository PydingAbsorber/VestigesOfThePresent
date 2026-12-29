#version 150
#moj_import <light.glsl>
#moj_import <fog.glsl>
in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;
out vec4 projected;
out vec4 tint;
out vec2 modelUV;
out float distanceToCamera;
out vec4 vertexLight;
out vec4 lightMapColor;
out vec4 overlayColor;
void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    projected = gl_Position;
    modelUV = UV0;
    tint = Color;
    distanceToCamera = fog_distance(ModelViewMat, Position, FogShape);
    vertexLight = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, vec4(1.0));
    lightMapColor = texelFetch(Sampler2, UV2 / 16, 0);
    overlayColor = texelFetch(Sampler1, UV1, 0);
}
