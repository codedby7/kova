package com.example.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Configurable Home screen gesture slots matching Kova Minimal's Gesture & Shortcut Manager.
 */
enum class KovaGestureSlot(
    val id: String,
    val defaultAction: KovaGestureAction,
) {
    DOUBLE_TAP_EMPTY("double_tap_empty", KovaGestureAction.SLEEP_SCREEN),
    SWIPE_DOWN_ANYWHERE("swipe_down_anywhere", KovaGestureAction.GOOGLE_SEARCH),
    SWIPE_DOWN_TOP_RIGHT("swipe_down_top_right", KovaGestureAction.CONTROL_CENTER),
    SWIPE_UP_DOCK("swipe_up_dock", KovaGestureAction.APP_DRAWER),
    DRAW_CIRCLE_M("draw_circle_m", KovaGestureAction.QUICK_SHORTCUT),
    TWO_FINGER_SWIPE_UP("two_finger_swipe_up", KovaGestureAction.HIDDEN_VAULT),
    SWIPE_LEFT_HOME("swipe_left_home", KovaGestureAction.DIGITAL_WELLBEING),
    SWIPE_RIGHT_HOME("swipe_right_home", KovaGestureAction.GOOGLE_SEARCH),
    LONG_PRESS_EMPTY("long_press_empty", KovaGestureAction.LAUNCHER_SETTINGS);

    companion object {
        fun fromId(id: String): KovaGestureSlot? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Assignable action pool that can be bound to any Home screen gesture slot.
 */
enum class KovaGestureAction(
    val id: String,
) {
    SLEEP_SCREEN("sleep_screen"),
    GOOGLE_SEARCH("google_search"),
    NOTIFICATION_WINDOW("notification_window"),
    CONTROL_CENTER("control_center"),
    APP_DRAWER("app_drawer"),
    QUICK_SHORTCUT("quick_shortcut"),
    HIDDEN_VAULT("hidden_vault"),
    DIGITAL_WELLBEING("digital_wellbeing"),
    LAUNCHER_SETTINGS("launcher_settings"),
    FOCUS_MODE("focus_mode"),
    NONE("none");

    val requiresAccessibility: Boolean
        get() = this == NOTIFICATION_WINDOW || this == CONTROL_CENTER

    companion object {
        fun fromId(id: String?): KovaGestureAction? = entries.firstOrNull { it.id == id }
    }
}

object KovaGestureCatalog {
    val defaultAssignments: Map<String, String> =
        KovaGestureSlot.entries.associate { it.id to it.defaultAction.id }

    fun resolveAction(
        assignments: Map<String, String>,
        slot: KovaGestureSlot,
    ): KovaGestureAction {
        val raw = assignments[slot.id]
        return KovaGestureAction.fromId(raw) ?: slot.defaultAction
    }
}

enum class RecognizedDrawGesture {
    CIRCLE,
    LETTER_M,
    LETTER_V,
}

/**
 * A user-recorded drawn shape (any letter/shape) bound to an app.
 * [template] is the stroke normalised to a unit box, encoded as
 * "x1,y1;x2,y2;..." with three decimals (see [DrawTemplateMatcher]).
 */
@Immutable
data class DrawShortcut(
    val id: String,
    val packageName: String,
    val template: String,
)

@Immutable
data class GestureStrokeResult(
    val gesture: RecognizedDrawGesture?,
    val totalLengthPx: Float,
    val widthPx: Float,
    val heightPx: Float,
)

/**
 * Pure Kotlin geometric stroke classifier for Circle and 'M' gestures drawn on the Home canvas
 * or inside the Gestures & Shortcuts practice pad.
 */
object GestureStrokeRecognizer {

    fun classify(rawPoints: List<Offset>, density: Float = 2.5f): RecognizedDrawGesture? {
        if (rawPoints.size < 8) return null

        val safeDensity = density.coerceIn(1f, 4.5f)
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var pathLen = 0f

        for (i in rawPoints.indices) {
            val p = rawPoints[i]
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
            if (i > 0) {
                val prev = rawPoints[i - 1]
                pathLen += hypot(p.x - prev.x, p.y - prev.y)
            }
        }

        val width = maxX - minX
        val height = maxY - minY
        val maxDim = max(width, height)
        val minDim = min(width, height)

        // Too small to be an intentional drawn shape (~36dp size, ~90dp stroke length)
        if (maxDim < 36f * safeDensity || pathLen < 90f * safeDensity) return null

        val points = resample(rawPoints, 36)
        if (isCircle(points, minX, maxX, minY, maxY, width, height, minDim, maxDim, pathLen, safeDensity)) {
            return RecognizedDrawGesture.CIRCLE
        }
        if (isLetterM(points, minY, height, width, maxDim, safeDensity)) {
            return RecognizedDrawGesture.LETTER_M
        }
        if (isLetterV(points, minY, height, width, safeDensity)) {
            return RecognizedDrawGesture.LETTER_V
        }
        return null
    }

    private fun isCircle(
        points: List<Offset>,
        minX: Float,
        maxX: Float,
        minY: Float,
        maxY: Float,
        width: Float,
        height: Float,
        minDim: Float,
        maxDim: Float,
        pathLen: Float,
        density: Float,
    ): Boolean {
        if (minDim < 22f * density) return false
        val aspect = width / height.coerceAtLeast(1f)
        if (aspect !in 0.38f..2.65f) return false

        // Start and end points should come reasonably close together (allow natural thumb gaps)
        val start = points.first()
        val end = points.last()
        val gap = hypot(end.x - start.x, end.y - start.y)
        if (gap > maxDim * 0.72f) return false

        // Must loop around the centroid by most of a full turn
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val avgRadius = points.map { hypot(it.x - cx, it.y - cy) }.average().toFloat()
        if (avgRadius < 12f * density) return false

        // Check radial consistency so a thin zig-zag isn't misread as a circle
        val variance = points.map {
            val r = hypot(it.x - cx, it.y - cy)
            abs(r - avgRadius) / avgRadius
        }.average().toFloat()
        if (variance > 0.56f) return false

        var totalAngle = 0f
        for (i in 1 until points.size) {
            val a1 = atan2(points[i - 1].y - cy, points[i - 1].x - cx)
            val a2 = atan2(points[i].y - cy, points[i].x - cx)
            var delta = a2 - a1
            while (delta > PI.toFloat()) delta -= (2f * PI.toFloat())
            while (delta < -PI.toFloat()) delta += (2f * PI.toFloat())
            totalAngle += delta
        }

        val expectedPerimeter = (2f * PI.toFloat() * avgRadius)
        val lengthOk = pathLen > expectedPerimeter * 0.58f && pathLen < expectedPerimeter * 2.2f
        return abs(totalAngle) >= (PI.toFloat() * 1.20f) && lengthOk
    }

    private fun isLetterM(
        points: List<Offset>,
        minY: Float,
        height: Float,
        width: Float,
        maxDim: Float,
        density: Float,
    ): Boolean {
        if (width < 28f * density || height < 24f * density) return false
        val aspect = width / height.coerceAtLeast(1f)
        if (aspect !in 0.4f..2.8f) return false

        // Overall progression should go left-to-right (or right-to-left mirrored)
        val forward = points.last().x - points.first().x
        if (abs(forward) < width * 0.40f) return false

        val ordered = if (forward >= 0f) points else points.reversed()

        // Light smoothing to remove tiny finger jitter
        val ys = smooth(ordered.map { it.y })
        val minTurnAmp = height * 0.18f

        // Detect vertical direction segments in screen Y (smaller Y = peak, larger Y = valley)
        val dirs = mutableListOf<Int>() // -1 = up, +1 = down
        val extremes = mutableListOf<Float>()
        extremes.add(ys.first())

        var anchorY = ys.first()
        var currentDir = 0
        var extremeY = anchorY

        for (i in 1 until ys.size) {
            val y = ys[i]
            val deltaFromAnchor = y - anchorY
            if (currentDir == 0) {
                if (abs(deltaFromAnchor) >= minTurnAmp) {
                    currentDir = if (deltaFromAnchor > 0f) 1 else -1
                    extremeY = y
                }
            } else if (currentDir == 1) {
                if (y > extremeY) {
                    extremeY = y
                } else if (extremeY - y >= minTurnAmp) {
                    dirs.add(1)
                    extremes.add(extremeY)
                    anchorY = extremeY
                    currentDir = -1
                    extremeY = y
                }
            } else {
                if (y < extremeY) {
                    extremeY = y
                } else if (y - extremeY >= minTurnAmp) {
                    dirs.add(-1)
                    extremes.add(extremeY)
                    anchorY = extremeY
                    currentDir = 1
                    extremeY = y
                }
            }
        }
        if (currentDir != 0) {
            dirs.add(currentDir)
            extremes.add(extremeY)
        }

        // Look for any contiguous UP -> DOWN -> UP -> DOWN pattern (tolerates slight start/end pen hooks)
        if (dirs.size >= 4) {
            val peakClearance = maxDim * 0.11f
            for (i in 0..dirs.size - 4) {
                if (dirs[i] == -1 && dirs[i + 1] == 1 && dirs[i + 2] == -1 && dirs[i + 3] == 1) {
                    val startBottom = extremes[i]
                    val peak1 = extremes[i + 1]
                    val valley = extremes[i + 2]
                    val peak2 = extremes[i + 3]
                    val endBottom = extremes[i + 4]
                    val valid = valley - peak1 >= peakClearance &&
                        valley - peak2 >= peakClearance &&
                        startBottom - peak1 >= peakClearance &&
                        endBottom - peak2 >= peakClearance &&
                        peak1 <= minY + height * 0.62f &&
                        peak2 <= minY + height * 0.62f
                    if (valid) return true
                }
            }
        }
        return false
    }

    private fun isLetterV(
        points: List<Offset>,
        minY: Float,
        height: Float,
        width: Float,
        density: Float,
    ): Boolean {
        if (width < 28f * density || height < 24f * density) return false
        val aspect = width / height.coerceAtLeast(1f)
        if (aspect !in 0.35f..2.8f) return false

        val forward = points.last().x - points.first().x
        if (abs(forward) < width * 0.45f) return false
        val ordered = if (forward >= 0f) points else points.reversed()

        val ys = smooth(ordered.map { it.y })
        // Valley = lowest point (largest screen Y), away from both ends.
        var valleyIdx = 0
        for (i in ys.indices) if (ys[i] > ys[valleyIdx]) valleyIdx = i
        if (valleyIdx < (ys.size * 0.15f).toInt() || valleyIdx > (ys.size * 0.85f).toInt()) return false

        val startY = ys.take(3).average().toFloat()
        val endY = ys.takeLast(3).average().toFloat()
        val valleyY = ys[valleyIdx]
        val depth = height * 0.45f
        return valleyY - startY >= depth &&
            valleyY - endY >= depth &&
            startY <= minY + height * 0.45f &&
            endY <= minY + height * 0.45f
    }

    private fun smooth(values: List<Float>): List<Float> {
        if (values.size < 3) return values
        return values.mapIndexed { idx, v ->
            when (idx) {
                0 -> (v * 2f + values[1]) / 3f
                values.lastIndex -> (values[idx - 1] + v * 2f) / 3f
                else -> (values[idx - 1] + v * 2f + values[idx + 1]) / 4f
            }
        }
    }

    internal fun resample(points: List<Offset>, targetCount: Int): List<Offset> {
        if (points.size <= 2) return points
        var total = 0f
        for (i in 1 until points.size) {
            total += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        }
        if (total <= 0f) return points
        val interval = total / (targetCount - 1).coerceAtLeast(1)
        val out = mutableListOf(points.first())
        var distSoFar = 0f
        var prev = points.first()
        var i = 1
        while (i < points.size && out.size < targetCount - 1) {
            val curr = points[i]
            val seg = hypot(curr.x - prev.x, curr.y - prev.y)
            if (seg > 0f && distSoFar + seg >= interval) {
                val t = (interval - distSoFar) / seg
                val nx = prev.x + t * (curr.x - prev.x)
                val ny = prev.y + t * (curr.y - prev.y)
                val np = Offset(nx, ny)
                out.add(np)
                prev = np
                distSoFar = 0f
            } else {
                distSoFar += seg
                prev = curr
                i += 1
            }
        }
        out.add(points.last())
        return out
    }
}

/**
 * Matches free-form drawn strokes against user-recorded [DrawShortcut]
 * templates. Both sides are resampled to [POINT_COUNT] points and scaled
 * into a unit box (aspect-independent), so size and drawing position do
 * not matter; stroke direction does. The score is the mean point-to-point
 * distance in unit-box space — same-shape redraws land well under
 * [MATCH_THRESHOLD], different letters land far above it.
 */
object DrawTemplateMatcher {

    const val POINT_COUNT = 24
    const val MATCH_THRESHOLD = 0.14f

    /** Normalises a raw stroke to an encoded template string, or null if unusable. */
    fun normalizeToTemplate(points: List<Offset>): String? {
        val normalized = normalize(points) ?: return null
        return normalized.joinToString(";") { p ->
            String.format(java.util.Locale.US, "%.3f,%.3f", p.x, p.y)
        }
    }

    fun parse(template: String): List<Offset> = template.split(";").mapNotNull { part ->
        val bits = part.split(",")
        if (bits.size != 2) return@mapNotNull null
        val x = bits[0].toFloatOrNull() ?: return@mapNotNull null
        val y = bits[1].toFloatOrNull() ?: return@mapNotNull null
        Offset(x, y)
    }

    fun normalize(points: List<Offset>): List<Offset>? {
        if (points.size < 8) return null
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
        val w = maxX - minX
        val h = maxY - minY
        if (w < 1f || h < 1f) return null
        return GestureStrokeRecognizer.resample(points, POINT_COUNT).map { p ->
            Offset((p.x - minX) / w, (p.y - minY) / h)
        }
    }

    /** Best-matching assigned shortcut for [points], or null when nothing is close enough. */
    fun match(points: List<Offset>, shortcuts: List<DrawShortcut>): DrawShortcut? {
        if (shortcuts.isEmpty()) return null
        val candidate = normalize(points) ?: return null
        var best: DrawShortcut? = null
        var bestScore = MATCH_THRESHOLD
        for (shortcut in shortcuts) {
            // Unassigned gestures (created but no app chosen yet) never fire.
            if (shortcut.packageName.isBlank()) continue
            val score = distance(candidate, parse(shortcut.template)) ?: continue
            if (score < bestScore) {
                bestScore = score
                best = shortcut
            }
        }
        return best
    }

    /**
     * Creation-time guard: a new template that is very close to an existing
     * one would be ambiguous at match time (same drawing, two apps), so it
     * is rejected. Stricter than [MATCH_THRESHOLD] on purpose.
     */
    const val DUPLICATE_THRESHOLD = 0.09f

    fun isTooSimilarToExisting(template: String, shortcuts: List<DrawShortcut>): Boolean {
        val candidate = parse(template)
        if (candidate.isEmpty()) return false
        return shortcuts.any { existing ->
            val score = distance(candidate, parse(existing.template))
            score != null && score < DUPLICATE_THRESHOLD
        }
    }

    private fun distance(a: List<Offset>, b: List<Offset>): Float? {
        if (a.isEmpty() || b.isEmpty()) return null
        val n = minOf(a.size, b.size)
        if (n < POINT_COUNT / 2) return null
        var sum = 0f
        for (i in 0 until n) {
            sum += hypot(a[i].x - b[i].x, a[i].y - b[i].y)
        }
        return sum / n
    }
}

enum class DrawGestureCreateResult {
    SAVED,
    TOO_SIMILAR,
    INVALID,
}
