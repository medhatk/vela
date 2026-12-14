package org.medhatk.vela.core.backdrop

/**
 * AGSL RuntimeShader source (Android 13+ / API 33+) implementing all 6 Vela backdrop styles
 * in a single GPU pass with zero per-frame object allocations.
 *
 * uMode mapping:
 *   0 = CALM_WAVES
 *   1 = SPOTLIGHT
 *   2 = MATTE_FLAT
 *   3 = MONOLITH_ORBS
 *   4 = SILK_RIBBONS
 *   5 = STARLIGHT_PARTICLES
 */
internal object VelaBackdropShaders {

    const val UNIFIED_AGSL = """
        uniform float2 uResolution;
        uniform float uTime;
        uniform float uMode;
        uniform float uNoGlow;
        uniform float4 uTop;
        uniform float4 uBottom;
        uniform float4 uGlow;
        uniform float4 uHaze;
        uniform float4 uSheen;
        uniform float4 uAccent;

        float softSpot(float2 uv, float2 center, float2 radius) {
            float2 d = (uv - center) / radius;
            float dist2 = dot(d, d);
            return exp(-dist2 * 1.8);
        }

        float3 addCalmWaves(float2 uv, float t, float3 col) {
            float edge = sin(3.14159265 * clamp(uv.x, 0.0, 1.0));
            for (int row = 0; row < 2; row++) {
                float fr = float(row);
                float waveY = 0.75 + fr * 0.055 + uv.x * 0.065
                    + sin(uv.x * 4.2 + t * 0.14 + fr * 0.9) * 0.052;
                float dist = abs(uv.y - waveY);
                float band = exp(-dist * dist * (340.0 + fr * 80.0)) * edge;
                col += uAccent.rgb * band * (0.16 - fr * 0.04);
            }
            for (int line = 0; line < 2; line++) {
                float fl = float(line);
                float ridgeY = 0.78 + fl * 0.04 + uv.x * 0.05
                    + sin(uv.x * 4.6 + t * 0.18 + fl * 1.4) * (0.044 - fl * 0.008);
                float dist = abs(uv.y - ridgeY);
                float ridge = exp(-dist * dist * 16000.0) * edge;
                col += mix(uAccent.rgb, float3(1.0), 0.35) * ridge * (0.28 - fl * 0.08);
            }
            return col;
        }

        float3 addMonolithOrbs(float2 uv, float t, float3 col) {
            for (int i = 0; i < 5; i++) {
                float fi = float(i);
                float ox = 0.45 + 0.46 * (0.5 + 0.5 * sin(fi * 2.1 + t * 0.07 * (1.0 + fi * 0.3)));
                float oy = 0.22 + 0.55 * (0.5 + 0.5 * sin(fi * 1.3 + 1.0 + t * 0.05 * (1.0 + fi * 0.2)));
                float r = 0.08 + fi * 0.022;
                float d = length((uv - float2(ox, oy)) * float2(1.4, 1.0));
                col += uAccent.rgb * exp(-(d * d) / (r * r)) * 0.16;
                col += float3(0.55, 0.72, 1.0) * exp(-(d * d) / (r * r * 0.06)) * 0.18;
            }
            for (int p = 0; p < 11; p++) {
                float fp = float(p);
                float px = 0.48 + fp * 0.046;
                float pw = 0.011 + mod(fp, 3.0) * 0.003;
                float ph = 0.12 + 0.30 * (0.5 + 0.5 * sin(fp * 1.7 + t * (0.25 + mod(fp, 4.0) * 0.06)));
                float inX = smoothstep(pw, pw * 0.3, abs(uv.x - px));
                float topY = 1.0 - ph;
                float inY = step(topY, uv.y) * smoothstep(topY, 1.0, uv.y);
                col += uAccent.rgb * inX * inY * 0.24;
                float cap = inX * exp(-pow((uv.y - topY) * 180.0, 2.0));
                col += float3(0.65, 0.80, 1.0) * cap * 0.28;
            }
            return col;
        }

        float3 addSilkRibbons(float2 uv, float t, float3 col) {
            float edge = sin(3.14159265 * clamp(uv.x, 0.0, 1.0));
            for (int w = 0; w < 3; w++) {
                float fw = float(w);
                float base = 0.55 + fw * 0.034;
                float amp = 0.072 - fw * 0.018;
                float speed = 0.32 + fw * 0.07;
                float phase = fw * 1.7;
                float wy = base
                    + amp * sin(uv.x * 5.3 + t * speed + phase)
                    + amp * 0.45 * sin(uv.x * 12.5 - t * speed * 1.4 + phase * 2.0);
                float d = abs(uv.y - wy);
                float band = exp(-d * d * (240.0 + fw * 120.0)) * edge;
                float core = exp(-d * d * 24000.0) * edge;
                col += float3(1.0) * (band * 0.07 + core * (0.42 - fw * 0.10));
            }
            return col;
        }

        float3 addStarlight(float2 uv, float t, float3 col) {
            float edge = sin(3.14159265 * clamp(uv.x, 0.0, 1.0));
            float w1 = 0.65 + 0.095 * sin(uv.x * 5.2 + t * 0.22 + 0.4)
                + 0.04 * sin(uv.x * 12.0 - t * 0.31 + 0.8);
            float w2 = 0.73 + 0.066 * sin(uv.x * 5.2 + t * 0.28 + 2.2)
                + 0.03 * sin(uv.x * 12.0 - t * 0.39 + 4.4);
            float d1 = abs(uv.y - w1);
            float d2 = abs(uv.y - w2);
            col += float3(0.55, 0.78, 1.0) * (exp(-d1 * d1 * 90.0) * 0.09 + exp(-d1 * d1 * 18000.0) * 0.25) * edge;
            col += float3(0.55, 0.78, 1.0) * (exp(-d2 * d2 * 160.0) * 0.07 + exp(-d2 * d2 * 18000.0) * 0.18) * edge;

            for (int i = 0; i < 14; i++) {
                float fi = float(i);
                float spd = 0.033 + mod(fi, 5.0) * 0.014;
                float py = 1.04 - mod(t * spd + fi * 0.137, 1.12);
                float px = fract(fi * 0.1285 + 0.07) + sin(t * 0.6 + fi) * 0.017;
                float fade = clamp((1.04 - py) * 4.5, 0.0, 1.0) * clamp(py * 4.5, 0.0, 1.0);
                float d = length((uv - float2(px, py)) * float2(uResolution.x / uResolution.y, 1.0));
                float r = 0.005 + mod(fi, 3.0) * 0.0022;
                col += float3(0.72, 0.86, 1.0) * smoothstep(r, 0.0, d) * 0.55 * fade;
            }
            return col;
        }

        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / max(uResolution, float2(1.0));
            float3 col = mix(uTop.rgb, uBottom.rgb, clamp(uv.y, 0.0, 1.0));

            if (uNoGlow < 0.5) {
                float spot = softSpot(uv, float2(0.24, -0.05), float2(0.45, 0.55));
                col += uGlow.rgb * uGlow.a * spot;
                float haze = softSpot(uv, float2(0.32, 1.02), float2(0.68, 0.28));
                col += uHaze.rgb * uHaze.a * haze;
                if (uSheen.a > 0.001) {
                    float sheen = softSpot(uv, float2(0.86, 0.78), float2(0.42, 0.40));
                    col += uSheen.rgb * uSheen.a * sheen;
                }
            }

            if (uMode < 0.5) {
                col = addCalmWaves(uv, uTime, col);
            } else if (uMode > 2.5 && uMode < 3.5) {
                col = addMonolithOrbs(uv, uTime, col);
            } else if (uMode > 3.5 && uMode < 4.5) {
                col = addSilkRibbons(uv, uTime, col);
            } else if (uMode > 4.5) {
                col = addStarlight(uv, uTime, col);
            }

            return half4(clamp(col, 0.0, 1.0), 1.0);
        }
    """
}
