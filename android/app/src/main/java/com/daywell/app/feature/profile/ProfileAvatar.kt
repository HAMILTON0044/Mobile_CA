package com.daywell.app.feature.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import com.daywell.app.R

/** @author A */
internal val avatarNames = mapOf(
    "dawn" to R.string.profile_dawn, "moon" to R.string.profile_moon,
    "peak" to R.string.profile_peak, "leaf" to R.string.profile_leaf,
)

/** Original landscape icons, drawn in a 100 x 100 viewport. @author A */
@Composable
internal fun ProfileAvatar(avatar: String, modifier: Modifier) {
    Canvas(modifier.clip(CircleShape)) {
        scale(size.minDimension / 100f, pivot = Offset.Zero) {
            when (avatar) {
                "moon" -> {
                    val sky = Color(0xFF303465)
                    drawRect(sky, size = Size(100f, 100f))
                    drawCircle(Color(0xFFFFDE96), 24f, Offset(47f, 44f))
                    drawCircle(sky, 22f, Offset(58f, 35f))
                    drawCircle(Color.White, 2f, Offset(70f, 29f))
                    drawCircle(Color.White, 1.5f, Offset(57f, 41f))
                    drawCircle(Color.White, 1.5f, Offset(19f, 23f))
                    drawPath(Path().apply {
                        moveTo(0f, 67f); quadraticTo(75f, 95f, 100f, 50f)
                        lineTo(100f, 100f); lineTo(0f, 100f); close()
                    }, Color(0xFF757FCD))
                }
                "peak" -> {
                    drawRect(Color(0xFFFBE0D6), size = Size(100f, 100f))
                    drawCircle(Color(0xFFF9976F), 14f, Offset(69f, 28f))
                    drawPath(Path().apply {
                        moveTo(-8f, 94f); lineTo(39f, 25f); lineTo(97f, 100f)
                        lineTo(0f, 100f); close()
                    }, Color(0xFF924E5C))
                    drawPath(Path().apply {
                        moveTo(23f, 49f); lineTo(39f, 25f); lineTo(56f, 47f)
                        lineTo(42f, 42f); lineTo(36f, 48f); lineTo(33f, 42f); close()
                    }, Color.White)
                    drawPath(Path().apply {
                        moveTo(27f, 105f); lineTo(76f, 48f); lineTo(120f, 100f); close()
                    }, Color(0xFF563C59))
                }
                "leaf" -> {
                    drawRect(Color(0xFFD4EBD5), size = Size(100f, 100f))
                    drawPath(Path().apply {
                        moveTo(29f, 75f); quadraticTo(10f, 33f, 76f, 20f)
                        quadraticTo(86f, 83f, 29f, 75f); close()
                    }, Color(0xFF237457))
                    drawPath(Path().apply {
                        moveTo(20f, 86f); quadraticTo(36f, 59f, 61f, 39f)
                        moveTo(42f, 57f); lineTo(57f, 57f)
                    }, Color(0xFFB8DE99), style = Stroke(4f, cap = StrokeCap.Round))
                }
                else -> {
                    drawRect(Color(0xFFE0E7FF), size = Size(100f, 100f))
                    drawCircle(Color(0xFFFFAF48), 21f, Offset(61f, 43f))
                    drawPath(Path().apply {
                        moveTo(0f, 74f); quadraticTo(47f, 39f, 100f, 47f)
                        lineTo(100f, 100f); lineTo(0f, 100f); close()
                    }, Color(0xFF97ABE4))
                    drawPath(Path().apply {
                        moveTo(0f, 53f); cubicTo(42f, 48f, 55f, 86f, 100f, 63f)
                        lineTo(100f, 100f); lineTo(0f, 100f); close()
                    }, Color(0xFF4D5D92))
                    drawPath(Path().apply {
                        moveTo(31f, 55f); cubicTo(85f, 74f, 13f, 75f, 64f, 100f)
                    }, Color.White, style = Stroke(3f))
                }
            }
        }
    }
}
