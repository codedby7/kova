package com.example

import androidx.compose.ui.geometry.Offset
import com.example.data.GestureStrokeRecognizer
import com.example.data.RecognizedDrawGesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GestureStrokeRecognizerTest {

    @Test
    fun recognizesThumbCircle() {
        val pts = (0..28).map { i ->
            val angle = (i.toFloat() / 28f) * (1.8f * PI.toFloat())
            Offset(400f + 160f * cos(angle), 500f + 190f * sin(angle))
        }
        assertEquals(RecognizedDrawGesture.CIRCLE, GestureStrokeRecognizer.classify(pts, density = 2.75f))
    }

    @Test
    fun recognizesLetterM() {
        val waypoints = listOf(
            Offset(200f, 620f),
            Offset(260f, 340f),
            Offset(360f, 560f),
            Offset(470f, 360f),
            Offset(540f, 630f),
        )
        val pts = interpolate(waypoints, stepsPerSegment = 8)
        assertEquals(RecognizedDrawGesture.LETTER_M, GestureStrokeRecognizer.classify(pts, density = 2.75f))
    }

    @Test
    fun recognizesLetterV() {
        val waypoints = listOf(
            Offset(200f, 340f),
            Offset(370f, 630f),
            Offset(540f, 340f),
        )
        val pts = interpolate(waypoints, stepsPerSegment = 10)
        assertEquals(RecognizedDrawGesture.LETTER_V, GestureStrokeRecognizer.classify(pts, density = 2.75f))
    }

    @Test
    fun rejectsStraightVerticalSwipe() {
        val pts = (0..20).map { i -> Offset(300f, 200f + i * 25f) }
        assertNull(GestureStrokeRecognizer.classify(pts, density = 2.75f))
    }

    @Test
    fun rejectsStraightHorizontalSwipe() {
        val pts = (0..20).map { i -> Offset(600f - i * 25f, 400f) }
        assertNull(GestureStrokeRecognizer.classify(pts, density = 2.75f))
    }

    private fun interpolate(waypoints: List<Offset>, stepsPerSegment: Int): List<Offset> {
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
}
