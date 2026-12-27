package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.WeatherCondition
import kotlin.math.cos
import kotlin.math.sin

/**
 * Outlined minimalist Phone handset matching the Kova dock line-art aesthetic.
 */
@Composable
fun KovaPhoneIcon(
    color: Color,
    modifier: Modifier = Modifier.size(28.dp),
    strokeDp: Dp = 1.9.dp,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = strokeDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.25f, h * 0.16f)
            lineTo(w * 0.36f, h * 0.16f)
            cubicTo(w * 0.40f, h * 0.16f, w * 0.42f, h * 0.20f, w * 0.43f, h * 0.24f)
            lineTo(w * 0.46f, h * 0.35f)
            cubicTo(w * 0.47f, h * 0.38f, w * 0.45f, h * 0.41f, w * 0.42f, h * 0.43f)
            lineTo(w * 0.36f, h * 0.47f)
            cubicTo(w * 0.40f, h * 0.56f, w * 0.47f, h * 0.63f, w * 0.56f, h * 0.67f)
            lineTo(w * 0.60f, h * 0.61f)
            cubicTo(w * 0.62f, h * 0.58f, w * 0.65f, h * 0.56f, w * 0.68f, h * 0.57f)
            lineTo(w * 0.79f, h * 0.60f)
            cubicTo(w * 0.83f, h * 0.61f, w * 0.86f, h * 0.64f, w * 0.86f, h * 0.68f)
            lineTo(w * 0.86f, h * 0.79f)
            cubicTo(w * 0.86f, h * 0.84f, w * 0.81f, h * 0.87f, w * 0.76f, h * 0.86f)
            cubicTo(w * 0.43f, h * 0.82f, w * 0.18f, h * 0.57f, w * 0.15f, h * 0.25f)
            cubicTo(w * 0.15f, h * 0.20f, w * 0.19f, h * 0.16f, w * 0.25f, h * 0.16f)
            close()
        }
        drawPath(path = path, color = color, style = stroke)
    }
}

/**
 * Outlined minimalist Messages speech bubble with two soft text lines inside.
 */
@Composable
fun KovaMessagesIcon(
    color: Color,
    modifier: Modifier = Modifier.size(28.dp),
    strokeDp: Dp = 1.9.dp,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = strokeDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.46f)
            cubicTo(w * 0.18f, h * 0.26f, w * 0.34f, h * 0.16f, w * 0.52f, h * 0.16f)
            cubicTo(w * 0.72f, h * 0.16f, w * 0.86f, h * 0.28f, w * 0.86f, h * 0.47f)
            cubicTo(w * 0.86f, h * 0.65f, w * 0.72f, h * 0.77f, w * 0.52f, h * 0.77f)
            cubicTo(w * 0.45f, h * 0.77f, w * 0.39f, h * 0.76f, w * 0.34f, h * 0.73f)
            lineTo(w * 0.18f, h * 0.83f)
            lineTo(w * 0.22f, h * 0.66f)
            cubicTo(w * 0.19f, h * 0.60f, w * 0.18f, h * 0.53f, w * 0.18f, h * 0.46f)
            close()
        }
        drawPath(path = path, color = color, style = stroke)
        drawLine(
            color = color,
            start = Offset(w * 0.37f, h * 0.41f),
            end = Offset(w * 0.67f, h * 0.41f),
            strokeWidth = strokeDp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.37f, h * 0.54f),
            end = Offset(w * 0.57f, h * 0.54f),
            strokeWidth = strokeDp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Outlined minimalist Journal / Notebook icon with spine and bookmark ribbon matching the mockup.
 */
@Composable
fun KovaNotesIcon(
    color: Color,
    modifier: Modifier = Modifier.size(28.dp),
    strokeDp: Dp = 1.9.dp,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = strokeDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.22f, h * 0.14f),
            size = Size(w * 0.56f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = stroke,
        )
        // Subtle spine line
        drawLine(
            color = color,
            start = Offset(w * 0.35f, h * 0.14f),
            end = Offset(w * 0.35f, h * 0.86f),
            strokeWidth = strokeDp.toPx(),
            cap = StrokeCap.Round,
        )
        // Bookmark ribbon
        val ribbon = Path().apply {
            moveTo(w * 0.56f, h * 0.14f)
            lineTo(w * 0.56f, h * 0.44f)
            lineTo(w * 0.625f, h * 0.38f)
            lineTo(w * 0.69f, h * 0.44f)
            lineTo(w * 0.69f, h * 0.14f)
        }
        drawPath(path = ribbon, color = color, style = stroke)
    }
}

/**
 * Outlined minimalist Camera icon matching the Kova dock line-art aesthetic.
 */
@Composable
fun KovaCameraIcon(
    color: Color,
    modifier: Modifier = Modifier.size(28.dp),
    strokeDp: Dp = 1.9.dp,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = strokeDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(w * 0.22f, h * 0.30f)
            lineTo(w * 0.33f, h * 0.30f)
            lineTo(w * 0.39f, h * 0.20f)
            lineTo(w * 0.61f, h * 0.20f)
            lineTo(w * 0.67f, h * 0.30f)
            lineTo(w * 0.78f, h * 0.30f)
            quadraticTo(w * 0.87f, h * 0.30f, w * 0.87f, h * 0.39f)
            lineTo(w * 0.87f, h * 0.71f)
            quadraticTo(w * 0.87f, h * 0.80f, w * 0.78f, h * 0.80f)
            lineTo(w * 0.22f, h * 0.80f)
            quadraticTo(w * 0.13f, h * 0.80f, w * 0.13f, h * 0.71f)
            lineTo(w * 0.13f, h * 0.39f)
            quadraticTo(w * 0.13f, h * 0.30f, w * 0.22f, h * 0.30f)
            close()
        }
        drawPath(path = body, color = color, style = stroke)
        drawCircle(
            color = color,
            radius = w * 0.155f,
            center = Offset(w * 0.50f, h * 0.55f),
            style = stroke,
        )
    }
}

/**
 * Minimalist line-art weather glyph drawn with delicate rounded strokes.
 */
@Composable
fun KovaWeatherIcon(
    condition: WeatherCondition,
    color: Color,
    modifier: Modifier = Modifier.size(22.dp),
    strokeDp: Dp = 1.5.dp,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = strokeDp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (condition) {
            WeatherCondition.CLEAR_DAY -> {
                val center = Offset(w * 0.5f, h * 0.5f)
                val r = w * 0.20f
                drawCircle(color, radius = r, center = center, style = stroke)
                for (i in 0 until 8) {
                    val angle = Math.toRadians((i * 45).toDouble())
                    val start = Offset(
                        x = center.x + (cos(angle) * w * 0.31f).toFloat(),
                        y = center.y + (sin(angle) * w * 0.31f).toFloat(),
                    )
                    val end = Offset(
                        x = center.x + (cos(angle) * w * 0.42f).toFloat(),
                        y = center.y + (sin(angle) * w * 0.42f).toFloat(),
                    )
                    drawLine(color, start, end, strokeWidth = sw, cap = StrokeCap.Round)
                }
            }

            WeatherCondition.CLEAR_NIGHT -> {
                val moon = Path().apply {
                    addArc(Rect(w * 0.20f, h * 0.18f, w * 0.82f, h * 0.80f), 40f, 250f)
                    cubicTo(w * 0.42f, h * 0.26f, w * 0.42f, h * 0.68f, w * 0.74f, h * 0.68f)
                }
                drawPath(moon, color = color, style = stroke)
            }

            WeatherCondition.PARTLY_CLOUDY -> {
                // Sun peeking behind top-left of cloud (matches mockup!)
                val sunCenter = Offset(w * 0.36f, h * 0.38f)
                drawArc(
                    color = color,
                    startAngle = 155f,
                    sweepAngle = 195f,
                    useCenter = false,
                    topLeft = Offset(sunCenter.x - w * 0.16f, sunCenter.y - w * 0.16f),
                    size = Size(w * 0.32f, w * 0.32f),
                    style = stroke,
                )
                listOf(180f, 225f, 270f, 315f).forEach { deg ->
                    val rad = Math.toRadians(deg.toDouble())
                    drawLine(
                        color = color,
                        start = Offset(
                            sunCenter.x + (cos(rad) * w * 0.24f).toFloat(),
                            sunCenter.y + (sin(rad) * w * 0.24f).toFloat(),
                        ),
                        end = Offset(
                            sunCenter.x + (cos(rad) * w * 0.31f).toFloat(),
                            sunCenter.y + (sin(rad) * w * 0.31f).toFloat(),
                        ),
                        strokeWidth = sw * 0.9f,
                        cap = StrokeCap.Round,
                    )
                }
                drawCloudPath(color, stroke, w, h, offsetY = h * 0.08f)
            }

            WeatherCondition.CLOUDY, WeatherCondition.FOG -> {
                drawCloudPath(color, stroke, w, h, offsetY = 0f)
                if (condition == WeatherCondition.FOG) {
                    drawLine(color, Offset(w * 0.22f, h * 0.84f), Offset(w * 0.78f, h * 0.84f), sw, StrokeCap.Round)
                }
            }

            WeatherCondition.RAIN -> {
                drawCloudPath(color, stroke, w, h, offsetY = -h * 0.08f)
                drawLine(color, Offset(w * 0.36f, h * 0.74f), Offset(w * 0.31f, h * 0.87f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.54f, h * 0.74f), Offset(w * 0.49f, h * 0.87f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.72f, h * 0.74f), Offset(w * 0.67f, h * 0.87f), sw, StrokeCap.Round)
            }

            WeatherCondition.SNOW -> {
                drawCloudPath(color, stroke, w, h, offsetY = -h * 0.08f)
                drawCircle(color, radius = sw * 0.85f, center = Offset(w * 0.36f, h * 0.80f))
                drawCircle(color, radius = sw * 0.85f, center = Offset(w * 0.53f, h * 0.85f))
                drawCircle(color, radius = sw * 0.85f, center = Offset(w * 0.70f, h * 0.80f))
            }

            WeatherCondition.STORM -> {
                drawCloudPath(color, stroke, w, h, offsetY = -h * 0.08f)
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.62f)
                    lineTo(w * 0.44f, h * 0.76f)
                    lineTo(w * 0.55f, h * 0.76f)
                    lineTo(w * 0.47f, h * 0.90f)
                }
                drawPath(bolt, color = color, style = stroke)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloudPath(
    color: Color,
    stroke: Stroke,
    w: Float,
    h: Float,
    offsetY: Float,
) {
    val cloud = Path().apply {
        moveTo(w * 0.32f, h * 0.70f + offsetY)
        lineTo(w * 0.74f, h * 0.70f + offsetY)
        cubicTo(w * 0.86f, h * 0.70f + offsetY, w * 0.88f, h * 0.52f + offsetY, w * 0.75f, h * 0.50f + offsetY)
        cubicTo(w * 0.74f, h * 0.33f + offsetY, w * 0.50f, h * 0.31f + offsetY, w * 0.44f, h * 0.46f + offsetY)
        cubicTo(w * 0.28f, h * 0.44f + offsetY, w * 0.21f, h * 0.68f + offsetY, w * 0.32f, h * 0.70f + offsetY)
        close()
    }
    drawPath(cloud, color = color, style = stroke)
}

/**
 * Minimal outlined crescent moon for double-tap sleep mode feedback.
 */
@Composable
fun KovaMoonIcon(
    color: Color,
    modifier: Modifier = Modifier.size(32.dp),
    strokeDp: Dp = 1.6.dp,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = strokeDp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        rotate(degrees = -12f) {
            val path = Path().apply {
                addArc(
                    oval = Rect(w * 0.16f, h * 0.14f, w * 0.86f, h * 0.84f),
                    startAngleDegrees = 55f,
                    sweepAngleDegrees = 250f,
                )
                cubicTo(
                    x1 = w * 0.38f, y1 = h * 0.28f,
                    x2 = w * 0.38f, y2 = h * 0.70f,
                    x3 = w * 0.72f, y3 = h * 0.73f,
                )
            }
            drawPath(path = path, color = color, style = stroke)
        }
    }
}
