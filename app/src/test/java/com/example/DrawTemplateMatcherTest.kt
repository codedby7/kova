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
    fun reversedDirectionDoesNotMatch() {
        val template = DrawTemplateMatcher.normalizeToTemplate(letterV)!!
        val shortcut = DrawShortcut(id = "1", packageName = "com.example.calc", template = template)
        assertNull(DrawTemplateMatcher.match(letterV.reversed(), listOf(shortcut)))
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
