package com.example.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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

    /**
     * True when the stroke travelled much farther than its start->end
     * displacement (letters/shapes vs straight swipes). Used to stop the
     * directional-swipe fallback from misfiring (e.g. a Z whose net
     * movement is rightward opening Google Search) on unmatched shapes.
     */
    fun isBentStroke(rawPoints: List<Offset>): Boolean {
        if (rawPoints.size < 6) return false
        var pathLen = 0f
        for (i in 1 until rawPoints.size) {
            val p = rawPoints[i]
            val prev = rawPoints[i - 1]
            pathLen += hypot(p.x - prev.x, p.y - prev.y)
        }
        val first = rawPoints.first()
        val last = rawPoints.last()
        val displacement = hypot(last.x - first.x, last.y - first.y)
        if (displacement < 1f) return pathLen > 0f
        return pathLen > displacement * 1.5f
    }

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
 * templates. Both sides are resampled to [POINT_COUNT] points, scaled
 * into a unit box (aspect-independent), and compared with DTW
 * (dynamic time warping) in unit-box space — so redraw wobble, corner
 * rounding, speed hooks at the ends, and starting at either end of the
 * shape do not break the match, while genuinely different shapes stay
 * far apart. Templates recorded by older versions (fewer points) still
 * compare correctly: DTW handles unequal lengths.
 */
object DrawTemplateMatcher {

    const val POINT_COUNT = 32

    // Calibrated: very sloppy same-shape redraws score ~0.10, genuinely
    // different shapes score 0.40+ (see DrawTemplateMatcherTest).
    const val MATCH_THRESHOLD = 0.20f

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
        android.util.Log.d(
            "KovaDraw",
            "match: best=${best?.packageName} score=$bestScore threshold=$MATCH_THRESHOLD points=${points.size}",
        )
        return best
    }

    /**
     * Creation-time guard: a new template that is very close to an existing
     * one would be ambiguous at match time (same drawing, two apps), so it
     * is rejected. Stricter than [MATCH_THRESHOLD] on purpose.
     */
    const val DUPLICATE_THRESHOLD = 0.12f

    fun isTooSimilarToExisting(template: String, shortcuts: List<DrawShortcut>): Boolean {
        val candidate = parse(template)
        if (candidate.isEmpty()) return false
        return shortcuts.any { existing ->
            val score = bestDistance(candidate, parse(existing.template))
            score != null && score < DUPLICATE_THRESHOLD
        }
    }

    /**
     * Meaning-aware distance allowing the candidate to be drawn in either
     * direction: DTW over corner-simplified shapes plus a penalty for
     * different direction-run sequences (what the drawing *means*), with a
     * discount when both strokes read as the same letter archetype.
     */
    internal fun bestDistance(a: List<Offset>, b: List<Offset>): Float? {
        val fwd = combinedDistance(a, b) ?: return null
        val rev = combinedDistance(a.reversed(), b) ?: return fwd
        return minOf(fwd, rev)
    }

    internal fun combinedDistance(a: List<Offset>, b: List<Offset>): Float? {
        if (a.size < 4 || b.size < 4) return null
        val aSimp = simplify(a)
        val bSimp = simplify(b)
        val dtw = dtwDistance(
            GestureStrokeRecognizer.resample(aSimp, 16),
            GestureStrokeRecognizer.resample(bSimp, 16),
        ) ?: return null
        val seqA = directionSequence(aSimp)
        val seqB = directionSequence(bSimp)
        val seqDist = sequenceDistance(seqA, seqB)
        var score = dtw + 0.30f * seqDist
        val archA = archetypeOf(seqA)
        if (archA != null && archA == archetypeOf(seqB)) {
            score *= 0.8f
        }
        return score
    }

    /** Ramer–Douglas–Peucker simplification in unit-box space (drops wobble/hooks). */
    internal fun simplify(points: List<Offset>, epsilon: Float = 0.05f): List<Offset> {
        if (points.size <= 2) return points
        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.lastIndex] = true
        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.addLast(0 to points.lastIndex)
        while (stack.isNotEmpty()) {
            val (first, last) = stack.removeLast()
            val a = points[first]
            val b = points[last]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = hypot(dx, dy)
            var maxDist = 0f
            var maxIdx = -1
            for (i in first + 1 until last) {
                val p = points[i]
                val dist = if (len < 1e-6f) {
                    hypot(p.x - a.x, p.y - a.y)
                } else {
                    abs(dy * p.x - dx * p.y + b.x * a.y - b.y * a.x) / len
                }
                if (dist > maxDist) {
                    maxDist = dist
                    maxIdx = i
                }
            }
            if (maxIdx >= 0 && maxDist > epsilon) {
                keep[maxIdx] = true
                stack.addLast(first to maxIdx)
                stack.addLast(maxIdx to last)
            }
        }
        return points.filterIndexed { idx, _ -> keep[idx] }
    }

    /**
     * Compass direction runs of the simplified stroke (0=E, 1=SE, 2=S, 3=SW,
     * 4=W, 5=NW, 6=N, 7=NE in screen coords), consecutive duplicates merged
     * and segments shorter than 0.10 unit dropped (hooks/jitter).
     */
    internal fun directionSequence(points: List<Offset>): List<Int> {
        val out = mutableListOf<Int>()
        for (i in 1 until points.size) {
            val dx = points[i].x - points[i - 1].x
            val dy = points[i].y - points[i - 1].y
            if (hypot(dx, dy) < 0.10f) continue
            var deg = Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()).toFloat()
            if (deg < 0f) deg += 360f
            val sector = ((deg / 45f).roundToInt() % 8 + 8) % 8
            if (out.lastOrNull() != sector) out.add(sector)
        }
        return out
    }

    /** Fuzzy edit distance between direction sequences, normalised to 0..1. */
    internal fun sequenceDistance(a: List<Int>, b: List<Int>): Float {
        if (a.isEmpty() && b.isEmpty()) return 0f
        if (a.isEmpty() || b.isEmpty()) return 1f
        val dp = Array(a.size + 1) { FloatArray(b.size + 1) }
        for (i in 1..a.size) dp[i][0] = i.toFloat()
        for (j in 1..b.size) dp[0][j] = j.toFloat()
        for (i in 1..a.size) {
            for (j in 1..b.size) {
                val subCost = when {
                    a[i - 1] == b[j - 1] -> 0f
                    circularDistance(a[i - 1], b[j - 1]) == 1 -> 0.5f
                    else -> 1f
                }
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1f,
                    dp[i][j - 1] + 1f,
                    dp[i - 1][j - 1] + subCost,
                )
            }
        }
        return (dp[a.size][b.size] / maxOf(a.size, b.size)).coerceIn(0f, 1f)
    }

    private fun circularDistance(x: Int, y: Int): Int {
        val d = abs(x - y) % 8
        return minOf(d, 8 - d)
    }

    internal enum class DrawArchetype { Z, V, L, N }

    /** Letter meaning read from a direction sequence (tolerant ranges). */
    internal fun archetypeOf(seq: List<Int>): DrawArchetype? {
        val horizontal = setOf(7, 0, 1) // NE, E, SE
        return when (seq.size) {
            2 -> when {
                seq[0] in 1..2 && seq[1] in 6..7 -> DrawArchetype.V
                seq[0] == 2 && seq[1] == 0 -> DrawArchetype.L
                else -> null
            }
            3 -> when {
                seq[0] in horizontal && seq[1] in 2..4 && seq[2] in horizontal ->
                    DrawArchetype.Z
                seq[0] in 1..2 && seq[1] in setOf(0, 7) && seq[2] in 1..2 ->
                    DrawArchetype.N
                else -> null
            }
            else -> null
        }
    }

    /**
     * DTW over the two normalised sequences; returns the mean per-step
     * cost along the optimal warping path (comparable to a lockstep mean
     * point distance, but tolerant to phase/timing differences).
     */
    internal fun dtwDistance(a: List<Offset>, b: List<Offset>): Float? {
        if (a.isEmpty() || b.isEmpty()) return null
        if (minOf(a.size, b.size) < 8) return null
        val n = a.size
        val m = b.size
        val inf = Float.POSITIVE_INFINITY
        val cost = Array(n) { FloatArray(m) }
        val steps = Array(n) { IntArray(m) }
        for (i in 0 until n) {
            for (j in 0 until m) {
                val c = hypot(a[i].x - b[j].x, a[i].y - b[j].y)
                if (i == 0 && j == 0) {
                    cost[i][j] = c
                    steps[i][j] = 1
                    continue
                }
                var bestCost = inf
                var bestSteps = 1
                if (i > 0 && cost[i - 1][j] < bestCost) {
                    bestCost = cost[i - 1][j]; bestSteps = steps[i - 1][j]
                }
                if (j > 0 && cost[i][j - 1] < bestCost) {
                    bestCost = cost[i][j - 1]; bestSteps = steps[i][j - 1]
                }
                if (i > 0 && j > 0 && cost[i - 1][j - 1] < bestCost) {
                    bestCost = cost[i - 1][j - 1]; bestSteps = steps[i - 1][j - 1]
                }
                if (bestCost.isInfinite()) {
                    cost[i][j] = c
                    steps[i][j] = 1
                } else {
                    cost[i][j] = c + bestCost
                    steps[i][j] = bestSteps + 1
                }
            }
        }
        val totalSteps = steps[n - 1][m - 1].coerceAtLeast(1)
        return cost[n - 1][m - 1] / totalSteps
    }

    private fun distance(a: List<Offset>, b: List<Offset>): Float? = bestDistance(a, b)
}

enum class DrawGestureCreateResult {
    SAVED,
    TOO_SIMILAR,
    INVALID,
}
