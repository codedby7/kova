package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.data.CustomWallpaperStore
import com.example.data.KovaThemeSpec
import com.example.data.ThemeType
import com.example.ui.theme.KovaPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the live Kova theme backdrop (solid two-tone paper, static high-res wallpaper,
 * looping ambient wave ribbons, or breathing aurora mesh). Works identically in both
 * Theme Studio preview cards and full-bleed behind the Home Screen!
 */
@Composable
fun KovaThemeBackdrop(
    theme: KovaThemeSpec,
    darkMode: Boolean,
    modifier: Modifier = Modifier,
    isThumbnail: Boolean = false,
    customWallpaperPath: String = "",
) {
    val palette = theme.palette(darkMode)
    // The stored file keeps the same path when the user picks a new image,
    // so its modification time is part of the reload key.
    val customModified = androidx.compose.runtime.remember(customWallpaperPath) {
        runCatching { java.io.File(customWallpaperPath).lastModified() }.getOrDefault(0L)
    }
    val customBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = customWallpaperPath,
        key2 = customModified,
    ) {
        value = if (customWallpaperPath.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) { CustomWallpaperStore.loadBitmap(customWallpaperPath) }
                ?.asImageBitmap()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas),
    ) {
        val customImage = customBitmap
        if (customImage != null) {
            // User's own photo overrides every theme's built-in background.
            Image(
                bitmap = customImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            WallpaperScrim(palette, darkMode, isThumbnail)
        } else when (theme.type) {
            ThemeType.COLOR -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Calm radial highlight paper glow
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.canvasHighlight, palette.canvas),
                            center = Offset(size.width * 0.5f, size.height * 0.25f),
                            radius = size.maxDimension * 0.85f,
                        )
                    )
                    // Subtle layered sand band at bottom to reflect the two-tone editorial swatch
                    val bandTop = if (isThumbnail) size.height * 0.72f else size.height * 0.84f
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                theme.swatchBand(darkMode).copy(alpha = if (isThumbnail) 0.82f else 0.28f),
                            ),
                            startY = bandTop - size.height * 0.08f,
                            endY = bandTop,
                        ),
                        topLeft = Offset(0f, bandTop - size.height * 0.08f),
                    )
                    drawRect(
                        color = theme.swatchBand(darkMode).copy(alpha = if (isThumbnail) 0.82f else 0.24f),
                        topLeft = Offset(0f, bandTop),
                    )
                }
            }

            ThemeType.WALLPAPER -> {
                val resId = theme.wallpaperRes
                if (resId != null) {
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Calibrated light/dark scrim keeps clock & dock razor-sharp in both modes
                    WallpaperScrim(palette, darkMode, isThumbnail)
                }
            }

            ThemeType.GIF -> {
                LoopingWaveBackdrop(
                    baseColor = palette.canvas,
                    highlightColor = palette.canvasHighlight,
                    waveColors = theme.motionColors(darkMode),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            ThemeType.ANIMATED -> {
                BreathingAuroraBackdrop(
                    baseColor = palette.canvas,
                    highlightColor = palette.canvasHighlight,
                    orbColors = theme.motionColors(darkMode),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun WallpaperScrim(palette: KovaPalette, darkMode: Boolean, isThumbnail: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = if (darkMode) {
                        listOf(
                            palette.canvas.copy(alpha = 0.76f),
                            palette.canvas.copy(alpha = 0.42f),
                            palette.canvas.copy(alpha = 0.65f),
                        )
                    } else {
                        listOf(
                            palette.canvasHighlight.copy(alpha = 0.26f),
                            Color.Transparent,
                            if (isThumbnail) Color.Transparent else palette.canvasHighlight.copy(alpha = 0.58f),
                        )
                    }
                )
            ),
    )
}

@Composable
private fun LoopingWaveBackdrop(
    baseColor: Color,
    highlightColor: Color,
    waveColors: List<Color>,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "gifWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )

    val c1 = waveColors.getOrElse(0) { baseColor }
    val c2 = waveColors.getOrElse(1) { highlightColor }
    val c3 = waveColors.getOrElse(2) { baseColor }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(highlightColor, baseColor),
            )
        )

        fun drawWave(yBase: Float, amp: Float, freq: Float, shift: Float, color: Color) {
            val path = Path().apply {
                moveTo(0f, h)
                lineTo(0f, yBase)
                val steps = 24
                for (i in 0..steps) {
                    val frac = i.toFloat() / steps
                    val x = frac * w
                    val y = yBase + sin((frac * freq * PI * 2f) + phase + shift).toFloat() * amp
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(path = path, color = color)
        }

        drawWave(yBase = h * 0.42f, amp = h * 0.045f, freq = 1.1f, shift = 0f, color = c1.copy(alpha = 0.60f))
        drawWave(yBase = h * 0.56f, amp = h * 0.055f, freq = 0.9f, shift = 2.0f, color = c2.copy(alpha = 0.65f))
        drawWave(yBase = h * 0.72f, amp = h * 0.04f, freq = 1.3f, shift = 4.1f, color = c3.copy(alpha = 0.55f))
    }
}

@Composable
private fun BreathingAuroraBackdrop(
    baseColor: Color,
    highlightColor: Color,
    orbColors: List<Color>,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "auroraAngle",
    )

    val orbA = orbColors.getOrElse(0) { highlightColor }
    val orbB = orbColors.getOrElse(1) { baseColor }
    val orbC = orbColors.getOrElse(2) { highlightColor }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val maxDim = size.maxDimension
        drawRect(color = baseColor)

        val centerA = Offset(
            x = w * (0.28f + 0.16f * cos(angle)),
            y = h * (0.30f + 0.10f * sin(angle)),
        )
        val centerB = Offset(
            x = w * (0.76f + 0.14f * sin(angle * 0.8f + 1.2f)),
            y = h * (0.58f + 0.12f * cos(angle * 0.9f)),
        )
        val centerC = Offset(
            x = w * (0.45f + 0.18f * cos(angle + 3.2f)),
            y = h * (0.80f + 0.08f * sin(angle + 2.1f)),
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbA.copy(alpha = 0.80f), Color.Transparent),
                center = centerA,
                radius = maxDim * 0.62f,
            ),
            radius = maxDim * 0.62f,
            center = centerA,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbB.copy(alpha = 0.72f), Color.Transparent),
                center = centerB,
                radius = maxDim * 0.66f,
            ),
            radius = maxDim * 0.66f,
            center = centerB,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orbC.copy(alpha = 0.65f), Color.Transparent),
                center = centerC,
                radius = maxDim * 0.56f,
            ),
            radius = maxDim * 0.56f,
            center = centerC,
        )
    }
}
