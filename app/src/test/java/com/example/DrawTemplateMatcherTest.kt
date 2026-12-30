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
    fun noShortcutsOrTooFewPointsNeverMatch() {
        assertNull(DrawTemplateMatcher.match(letterV, emptyList()))
        assertNull(DrawTemplateMatcher.match(letterV.take(3), listOf(DrawShortcut("1", "com.example.calc", "0.000,0.000"))))
    }
}
