#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
uniform sampler2D Sampler0;
uniform sampler2D Sampler3;
in vec4 projected;
in vec4 tint;
in vec2 modelUV;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexLight;
in vec4 lightMapColor;
in vec4 overlayColor;
out vec4 fragColor;
mat2 rotation(float a) { return mat2(cos(a), -sin(a), sin(a), cos(a)); }
void main() {
    vec4 base = texture(Sampler0, modelUV);
    if (base.a < 0.1) discard;
    vec2 uv = projected.xy / projected.w * 0.5 + 0.5;
    uv.x *= ScreenSize.x / max(1.0, ScreenSize.y);
    float noise = 0.0;
    for (int i = 0; i < 6; ++i) {
        float layer = float(i + 1);
        vec2 p = rotation(layer * 2.39996) * (uv * ((2.5 + layer * 0.75) * 0.4));
        p += vec2(GameTime * (7.0 + layer * 3.0), -GameTime * (4.0 + layer * 2.0));
        vec3 sampleColor = texture(Sampler3, fract(p)).rgb;
        noise += max(sampleColor.r, max(sampleColor.g, sampleColor.b)) * (0.55 / sqrt(layer));
    }
    float strength = clamp(noise * 1.8, 0.0, 1.0);
    vec3 rgb = mix(tint.rgb * 0.32, mix(tint.rgb, vec3(1.0), 0.35), strength);
    rgb = mix(overlayColor.rgb, rgb, overlayColor.a);
    rgb *= mix(vec3(1.0), vertexLight.rgb * lightMapColor.rgb, 0.15);
    float opacity = (0.64 + strength * 0.34) * tint.a;
    vec4 combined = vec4(rgb, opacity * base.a) * ColorModulator;
    fragColor = apply_fog(combined, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
