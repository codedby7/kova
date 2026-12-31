package com.example

import androidx.compose.ui.geometry.Offset
import com.example.data.DrawShortcut
import com.example.data.DrawTemplateMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DrawTemplateMatcherTest {

    private fun interpolate(waypoints: List<Offset>, stepsPerSegment: Int = 10): List<Offset> {
        val out = mutableListOf<Offset>()
        for (i in 0 until waypoints.lastIndex) {
            val a = waypoints[i]
            val b = waypoints[i + 1]
            for (s in 0 until stepsPerSegment) {
                val t = s.toFloat() / stepsPerSegment
                out.add(Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
            }
        }
        out.add(waypoints.last())
        return out
    }

    private val letterV = interpolate(
        listOf(Offset(200f, 300f), Offset(350f, 600f), Offset(500f, 300f))
    )
    private val letterZ = interpolate(
        listOf(Offset(200f, 300f), Offset(500f, 300f), Offset(200f, 600f), Offset(500f, 600f))
    )

    @Test
    fun redrawnSameShapeMatchesRegardlessOfPositionAndSize() {
        val template = DrawTemplateMatcher.normalizeToTemplate(letterV)
        assertNotNull(template)
        val shortcut = DrawShortcut(id = "1", packageName = "com.example.calc", template = template!!)

        // Same V drawn elsewhere, smaller, with slight jitter.
        val redrawn = interpolate(
            listOf(Offset(40f, 900f), Offset(115f, 1050f), Offset(190f, 900f))
        ).mapIndexed { i, p -> Offset(p.x + (i % 3 - 1) * 3f, p.y + (i % 2) * 4f) }

        assertEquals("com.example.calc", DrawTemplateMatcher.match(redrawn, listOf(shortcut))?.packageName)
    }

    @Test
    fun differentShapeDoesNotMatch() {
        val template = DrawTemplateMatcher.normalizeToTemplate(letterV)!!
        val shortcut = DrawShortcut(id = "1", packageName = "com.example.calc", template = template)
        assertNull(DrawTemplateMatcher.match(letterZ, listOf(shortcut)))
    }

    @Test
    fun reversedDirectionStillMatchesSameShape() {
        // Same geometric shape drawn starting from the other end is still
        // that shape (DTW tries both directions).
        val template = DrawTemplateMatcher.normalizeToTemplate(letterV)!!
        val shortcut = DrawShortcut(id = "1", packageName = "com.example.calc", template = template)
        assertNotNull(DrawTemplateMatcher.match(letterV.reversed(), listOf(shortcut)))
    }

    @Test
    fun humanLikeRedrawVariantsMatchZTemplate() {
        val template = DrawTemplateMatcher.normalizeToTemplate(letterZ)!!
        val shortcut = DrawShortcut(id = "z", packageName = "com.example.calc", template = template)

        // Rounded corners (Chaikin smoothing), as a thumb does.
        fun chaikin(pts: List<Offset>, rounds: Int): List<Offset> {
            var out = pts
            repeat(rounds) {
                val next = mutableListOf(out.first())
                for (i in 0 until out.lastIndex) {
                    val a = out[i]
                    val b = out[i + 1]
                    next.add(Offset(a.x * 0.75f + b.x * 0.25f, a.y * 0.75f + b.y * 0.25f))
                    next.add(Offset(a.x * 0.25f + b.x * 0.75f, a.y * 0.25f + b.y * 0.75f))
                }
                next.add(out.last())
                out = next
            }
            return out
        }

        val rounded = chaikin(letterZ, 3)
        assertEquals("com.example.calc", DrawTemplateMatcher.match(rounded, listOf(shortcut))?.packageName)

        // Start hook + corner overshoot, drawn smaller and elsewhere.
        val hooked = listOf(Offset(185f, 345f), Offset(205f, 305f)) + interpolate(
            listOf(Offset(205f, 305f), Offset(520f, 285f), Offset(180f, 615f), Offset(515f, 605f))
        )
        assertEquals("com.example.calc", DrawTemplateMatcher.match(hooked, listOf(shortcut))?.packageName)

        // Tilted ~12 degrees.
        val cx = 350f
        val cy = 450f
        val rad = Math.toRadians(12.0).toFloat()
        val cos = kotlin.math.cos(rad)
        val sin = kotlin.math.sin(rad)
        val tilted = letterZ.map { p ->
            val dx = p.x - cx
            val dy = p.y - cy
            Offset(cx + dx * cos - dy * sin, cy + dx * sin + dy * cos)
        }
        assertEquals("com.example.calc", DrawTemplateMatcher.match(tilted, listOf(shortcut))?.packageName)
    }

    @Test
    fun verySloppyZStillMatchesOnlyZ() {
        // Meaning over pixel identity: short slanted top bar, bowed
        // diagonal, slanted short bottom bar - still clearly a Z.
        val sloppyZ = mutableListOf<Offset>()
        fun seg(a: Offset, b: Offset, bow: Float = 0f, steps: Int = 12) {
            for (i in 0 until steps) {
                val t = i / steps.toFloat()
                val bowOff = kotlin.math.sin(t * 3.14159f).toFloat() * bow
                sloppyZ.add(Offset(a.x + (b.x - a.x) * t + bowOff * 0.4f, a.y + (b.y - a.y) * t - bowOff * 0.3f))
            }
        }
        seg(Offset(235f, 335f), Offset(405f, 292f))
        seg(Offset(405f, 292f), Offset(238f, 558f), bow = 30f)
        seg(Offset(238f, 558f), Offset(465f, 518f))
        sloppyZ.add(Offset(465f, 518f))

        val zShortcut = DrawShortcut(
            "z", "com.example.calc",
            DrawTemplateMatcher.normalizeToTemplate(letterZ)!!,
        )
        val vShortcut = DrawShortcut(
            "v", "com.example.clock",
            DrawTemplateMatcher.normalizeToTemplate(letterV)!!,
        )
        assertEquals(
            "com.example.calc",
            DrawTemplateMatcher.match(sloppyZ, listOf(zShortcut, vShortcut))?.packageName,
        )
    }

    @Test
    fun bentStrokeGateSeparatesShapesFromSwipes() {
        // Z travels ~3.4x its displacement; a straight flick ~1.0x; a gentle
        // arc stays well under the gate so normal swipes still fire.
        assertEquals(true, com.example.data.GestureStrokeRecognizer.isBentStroke(letterZ))
        val straightRight = (0..20).map { Offset(it * 20f, 100f) }
        assertEquals(false, com.example.data.GestureStrokeRecognizer.isBentStroke(straightRight))
        val gentleArc = (0..20).map { i ->
            val t = i / 20f
            Offset(t * 400f, 100f + kotlin.math.sin(t * 3.14159f).toFloat() * 18f)
        }
        assertEquals(false, com.example.data.GestureStrokeRecognizer.isBentStroke(gentleArc))
    }

    @Test
    fun eachShapeMatchesOnlyItsOwnApp() {
        val letterM = interpolate(
            listOf(
                Offset(200f, 620f), Offset(260f, 340f), Offset(360f, 560f),
                Offset(470f, 360f), Offset(540f, 630f),
            )
        )
        val shortcuts = listOf(
            DrawShortcut("v", "com.example.vapp", DrawTemplateMatcher.normalizeToTemplate(letterV)!!),
            DrawShortcut("z", "com.example.zapp", DrawTemplateMatcher.normalizeToTemplate(letterZ)!!),
            DrawShortcut("m", "com.example.mapp", DrawTemplateMatcher.normalizeToTemplate(letterM)!!),
        )

        fun redraw(pts: List<Offset>): List<Offset> =
            pts.map { Offset(it.x * 0.5f + 500f, it.y * 0.5f + 900f) }

        assertEquals("com.example.vapp", DrawTemplateMatcher.match(redraw(letterV), shortcuts)?.packageName)
        assertEquals("com.example.zapp", DrawTemplateMatcher.match(redraw(letterZ), shortcuts)?.packageName)
        assertEquals("com.example.mapp", DrawTemplateMatcher.match(redraw(letterM), shortcuts)?.packageName)
    }

    @Test
    fun nearDuplicateTemplateIsRejectedAtCreation() {
        val existing = listOf(
            DrawShortcut("v", "com.example.vapp", DrawTemplateMatcher.normalizeToTemplate(letterV)!!)
        )
        // Same V again (translated/scaled) is too similar to save twice.
        val sameV = DrawTemplateMatcher.normalizeToTemplate(
            letterV.map { Offset(it.x * 0.6f + 100f, it.y * 0.6f + 50f) }
        )!!
        assertEquals(true, DrawTemplateMatcher.isTooSimilarToExisting(sameV, existing))
        // A clearly different shape is fine.
        val zed = DrawTemplateMatcher.normalizeToTemplate(letterZ)!!
        assertEquals(false, DrawTemplateMatcher.isTooSimilarToExisting(zed, existing))
    }

    @Test
    fun unassignedGestureNeverFires() {
        val unassigned = DrawShortcut(
            "v", "", DrawTemplateMatcher.normalizeToTemplate(letterV)!!
        )
        assertNull(DrawTemplateMatcher.match(letterV, listOf(unassigned)))
    }

    @Test
    fun noShortcutsOrTooFewPointsNeverMatch() {
        assertNull(DrawTemplateMatcher.match(letterV, emptyList()))
        assertNull(DrawTemplateMatcher.match(letterV.take(3), listOf(DrawShortcut("1", "com.example.calc", "0.000,0.000"))))
    }
}
