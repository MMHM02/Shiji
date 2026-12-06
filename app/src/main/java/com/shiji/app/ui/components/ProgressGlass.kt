package com.shiji.app.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Refracts the track's own color and moving fill. The source alpha remains the
 * mask, so the shader cannot swell the track or spill onto labels.
 */
@Composable
internal fun Modifier.progressGlass(ringStroke: Dp = 0.dp, corners: Dp = 0.dp): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    var size by remember { mutableStateOf(IntSize.Zero) }
    val ringWidth = with(LocalDensity.current) { ringStroke.toPx() }
    val cornerRadius = with(LocalDensity.current) { corners.toPx() }
    val effect = remember(size, ringWidth, cornerRadius) {
        if (size != IntSize.Zero) glassTrackEffect(size, ringWidth, cornerRadius) else null
    }
    return onSizeChanged { size = it }.graphicsLayer { renderEffect = effect }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun glassTrackEffect(size: IntSize, ringWidth: Float, cornerRadius: Float): RenderEffect {
    val shader = RuntimeShader("""
        uniform shader track;
        uniform float2 dimensions;
        uniform float ringWidth;
        uniform float cornerRadius;

        half4 main(float2 p) {
            half4 original = track.eval(p);
            if (original.a <= 0.0) return original;

            float2 center = dimensions * 0.5;
            float radius = min(center.x, center.y);
            float depth;
            float2 normal;

            if (ringWidth > 0.0) {
                float2 radial = p - center;
                float signedWidth = length(radial) - (radius - ringWidth * 0.5);
                normal = normalize(radial + float2(0.001, 0.0)) * sign(signedWidth);
                radius = ringWidth * 0.5;
                depth = radius - abs(signedWidth);
            } else {
                if (cornerRadius > 0.0) radius = min(radius, cornerRadius);
                float2 end = float2(radius);
                float2 axis = clamp(p, end, dimensions - end);
                float2 radial = p - axis;
                depth = radius - length(radial);
                normal = radial / max(length(radial), 0.001);
            }

            if (depth < 0.0) return original;
            float rim = 1.0 - smoothstep(0.0, radius * 0.88, depth);
            float bend = rim * rim * min(radius * 0.84, 15.0);
            half4 shifted = track.eval(p - normal * bend);
            float light = dot(normal, float2(-0.68, -0.73));
            half3 pigment = original.rgb / original.a;
            if (shifted.a > 0.0) {
                pigment = mix(pigment, shifted.rgb / shifted.a, half(0.80 * smoothstep(0.0, 0.12, shifted.a)));
            }
            float glint = max(light, 0.0) * rim * rim;
            float shade = max(-light, 0.0) * rim;
            pigment = mix(pigment, half3(1.0), half(glint * 0.42));
            pigment *= half(1.0 - shade * 0.15);
            return half4(pigment * original.a, original.a);
        }
    """.trimIndent()).apply {
        setFloatUniform("dimensions", size.width.toFloat(), size.height.toFloat())
        setFloatUniform("ringWidth", ringWidth)
        setFloatUniform("cornerRadius", cornerRadius)
    }
    return android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "track").asComposeRenderEffect()
}
