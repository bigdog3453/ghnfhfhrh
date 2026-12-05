#version 330

uniform sampler2D InSampler;

layout(std140) uniform BlurConfig {
    float Keep;
};

in vec2 texCoord;

out vec4 fragColor;

void main() {
    // The last shown frame, laid over the new one
    fragColor = vec4(texture(InSampler, texCoord).rgb, Keep);
}
