package app.keepwell.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One world pixel. Big enough to read as pixel art on a phone, small enough to keep the plants legible. */
val WorldPixel: Dp = 3.dp

// Every block takes the colour at its centre, so the scene reads as if Filament had drawn it at
// 1/k resolution with no anti-aliasing. A solid block next to an empty one darkens its own colour,
// which outlines every silhouette. The grade pushes saturation and contrast so the flat blocks
// still separate.
private const val PIXEL_AGSL = """
uniform shader content;
uniform float k;
uniform float rim;
uniform float sat;
uniform float contrast;

half4 at(float2 b) { return content.eval((b + 0.5) * k); }

half4 main(float2 p) {
    float2 b = floor(p / k);
    half4 c = at(b);
    if (c.a < 0.004) return half4(0);
    half3 rgb = c.rgb / c.a;
    if (rim > 0.5) {
        half m = min(min(at(b + float2(1, 0)).a, at(b - float2(1, 0)).a),
                     min(at(b + float2(0, 1)).a, at(b - float2(0, 1)).a));
        if (c.a > 0.6 && c.a - m > 0.35) rgb *= 0.7;
    }
    half l = dot(rgb, half3(0.299, 0.587, 0.114));
    rgb = mix(half3(l), rgb, half(sat));
    rgb = clamp((rgb - 0.5) * half(contrast) + 0.5, 0.0, 1.0);
    return half4(rgb * c.a, c.a);
}
"""

/**
 * Draws the content as pixel art with blocks of [block]. [rim] outlines solid shapes against empty
 * space: on for models, off for the fog, which has no edge of its own.
 */
@Composable
fun Modifier.pixelated(block: Dp = WorldPixel, rim: Boolean = true): Modifier {
    // Whole device pixels, so every block is the same size.
    val k = with(LocalDensity.current) { block.roundToPx() }.coerceAtLeast(1).toFloat()
    val effect = remember(k, rim) {
        val shader = RuntimeShader(PIXEL_AGSL).apply {
            setFloatUniform("k", k)
            setFloatUniform("rim", if (rim) 1f else 0f)
            setFloatUniform("sat", if (rim) 1.25f else 1f)
            setFloatUniform("contrast", if (rim) 1.08f else 1f)
        }
        RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
    return graphicsLayer { renderEffect = effect }
}
