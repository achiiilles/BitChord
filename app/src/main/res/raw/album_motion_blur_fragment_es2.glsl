#version 100
precision mediump float;

uniform sampler2D uTexSampler;
uniform vec2 uTexelStep;
uniform float uBlurStartFromTop;
uniform float uBlurFullFromTop;
varying vec2 vTexSamplingCoord;

float kernelWeight(float offset) {
    float distanceFromCenter = abs(offset);
    if (distanceFromCenter < 0.5) return 6.0;
    if (distanceFromCenter < 1.5) return 4.0;
    return 1.0;
}

void main() {
    vec4 sharpColor = texture2D(uTexSampler, vTexSamplingCoord);
    vec4 blurredColor = vec4(0.0);

    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            vec2 offset = vec2(
                float(x) * uTexelStep.x,
                float(y) * uTexelStep.y
            );
            vec2 sampleCoord = clamp(
                vTexSamplingCoord + offset,
                vec2(0.0),
                vec2(1.0)
            );
            float weight = kernelWeight(float(x)) * kernelWeight(float(y));
            blurredColor += texture2D(uTexSampler, sampleCoord) * weight;
        }
    }

    blurredColor *= 1.0 / 256.0;

    // No espaço de textura deste vertex shader, y=1 fica no topo e y=0 na base.
    float distanceFromTop = 1.0 - vTexSamplingCoord.y;
    float blurAmount = smoothstep(
        uBlurStartFromTop,
        uBlurFullFromTop,
        distanceFromTop
    );

    // Mantém o alpha do quadro. O fade já existente no player dissolve a imagem
    // sobre o fundo da página, sem pintar uma cor sólida atrás dela.
    gl_FragColor = mix(sharpColor, blurredColor, blurAmount);
}
