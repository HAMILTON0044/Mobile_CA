package com.daywell.app.navigation

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp

/** Only record the signed-in page, never the controls that sample it. */
internal class DockBackdrop(val layer: GraphicsLayer) {
    var origin = Offset.Zero
}

internal fun Modifier.dockSource(source: DockBackdrop, dark: Boolean) = this
    .onGloballyPositioned { source.origin = it.positionInRoot() }
    .drawWithContent {
        // The existing pages reserve a blank safe area. Extend the sky motif only
        // behind the controls so light has visible contours to bend in that area.
        val band = 116.dp.toPx()
        val line = 1.dp.toPx()
        source.layer.record {
            this@drawWithContent.drawContent()
            val w = size.width
            val h = size.height
            val top = h - band
            val intensity = if (dark) .22f else .35f
            val water = Path().apply {
                moveTo(0f, top + band*.08f)
                cubicTo(w*.32f, top + band*.06f, w*.47f, h, w, top + band*.15f)
                lineTo(w,h)
                lineTo(0f,h)
                close()
            }
            drawPath(water, Brush.horizontalGradient(listOf(Color(0xff77bcfa), Color(0xffb6baff),
                Color(0xff58d8cf))), alpha = intensity)
            val swell = Path().apply {
                moveTo(-line, h - band*.21f)
                cubicTo(w*.32f, h - band*.28f, w*.49f, top - band*.14f, w+line, h - band*.42f)
                lineTo(w+line,h)
                lineTo(-line,h)
                close()
            }
            drawPath(swell, Brush.horizontalGradient(listOf(Color(0xff66d3ff), Color(0xff7faaff),
                Color(0xffb0acff))), alpha = intensity*.85f)
            drawPath(swell, Color.White.copy(if (dark) .12f else .58f), style = Stroke(line))
        }
        drawLayer(source.layer)
    }

/** Sample only the rectangle behind the lens. Labels and icons remain sharp. */
@Composable
internal fun GlassSurface(
    source: DockBackdrop, shape: Shape, dark: Boolean, modifier: Modifier = Modifier,
    panel: Boolean = false, focus: Float = .5f, content: @Composable BoxScope.() -> Unit,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    val effect = remember(density, panel, bounds) {
        if (Build.VERSION.SDK_INT >= 31 && bounds != IntSize.Zero) frost(density, panel, bounds) else null
    }
    val base = if (dark) Color(0xff151926) else Color.White
    val opacity = when {
        effect == null -> if (panel) .86f else .23f
        panel -> if (dark) .46f else .32f
        dark -> .15f
        else -> .09f
    }
    val edge = Brush.linearGradient(listOf(Color.White.copy(if (dark) .36f else .76f),
        Color.White.copy(.09f), Color.White.copy(.52f), Color.White.copy(.22f)))
    Box(modifier.onSizeChanged { bounds = it }.shadow(if (panel) 18.dp else 9.dp, shape,
        ambientColor = Color(0xff556080), spotColor = Color(0xff3c4f79))
        .clip(shape).border(1.dp, edge, shape)) {
        if (effect != null) {
            var position by remember { mutableStateOf(Offset.Zero) }
            Box(Modifier.matchParentSize().onGloballyPositioned { position = it.positionInRoot() }
                .graphicsLayer { renderEffect = effect; clip = true }
                .drawBehind {
                    val shift = source.origin - position
                    translate(shift.x, shift.y) { drawLayer(source.layer) }
                })
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            base.copy(opacity + .04f), base.copy(opacity - .035f), base.copy(opacity)))))
        Box(Modifier.matchParentSize().drawBehind {
            val center = Offset(size.width * focus, 0f)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(if (dark) .17f else .48f),
                Color.Transparent), center, size.width * .22f), size.width * .22f, center)
        })
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides androidx.compose.material3.MaterialTheme.colorScheme.onSurface
        ) { content() }
    }
}

@RequiresApi(31)
private fun frost(density: Float, panel: Boolean, size: IntSize): androidx.compose.ui.graphics.RenderEffect {
    val radius = density * (if (panel) 3.3f else .48f)
    val blur = RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
    val result = if (Build.VERSION.SDK_INT >= 33) {
        runCatching { lens(blur, density, panel, size) }.getOrDefault(blur)
    } else blur
    return result.asComposeRenderEffect()
}

// Bend the blurred image along the rounded rim, with opposing specular highlights.
@RequiresApi(33)
private fun lens(blur: RenderEffect, density: Float, panel: Boolean, size: IntSize): RenderEffect {
    val shader = RuntimeShader("""
        uniform shader image;
        uniform float2 extent;
        uniform float radius;
        uniform float bevel;
        half4 main(float2 p) {
            float2 center = extent * 0.5;
            float2 v = p - center;
            float2 side = max(abs(v) - center + radius, 0.0);
            float len = length(side);
            float2 normal = sign(v) * side / max(len, 0.001);
            float depth = clamp((radius - len) / bevel, 0.0, 1.0);
            float rim = 1.0 - depth;
            float slope = 1.0 - sqrt(max(0.0, 1.0 - rim * rim));
            float2 ray = normal * bevel * (1.8 * slope + 0.12 * rim);
            float2 uv = p - ray;
            half4 glass = image.eval(uv);
            glass.r = image.eval(uv - ray * 0.055).r;
            glass.b = image.eval(uv + ray * 0.055).b;
            float light = dot(normal, float2(-0.53, -0.848));
            float reflection = pow(abs(light), 3.0);
            float caustic = exp(-64.0 * (depth - 0.23) * (depth - 0.23));
            float shade = exp(-25.0 * (depth - 0.43) * (depth - 0.43));
            float glint = (0.015 + reflection * 0.14) * caustic
                        + smoothstep(0.92, 1.0, rim) * 0.27
                        - (0.056 + 0.075 * max(0.0, -light)) * shade;
            return half4(clamp(glass.rgb + half3(glint), 0.0, 1.0), glass.a);
        }
    """.trimIndent())
    shader.setFloatUniform("extent", size.width.toFloat(), size.height.toFloat())
    shader.setFloatUniform("radius", if (panel) 30f * density else size.height / 2f)
    shader.setFloatUniform("bevel", (if (panel) 10f else 9f) * density)
    return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(shader, "image"), blur)
}
