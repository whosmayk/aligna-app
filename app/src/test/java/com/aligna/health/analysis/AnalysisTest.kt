package com.aligna.health.analysis

import org.junit.Assert.*
import org.junit.Test

class AnalysisTest {

    @Test
    fun angleCalculator_rightAngle() {
        // (0,1)-(0,0)-(1,0) => 90°
        val a = AngleCalculator.angleDeg(0f, 1f, 0f, 0f, 1f, 0f)
        assertEquals(90.0, a, 0.5)
    }

    @Test
    fun fakePose_has33Points() {
        val pose = FakePoseProvider.pose(1000L)
        assertEquals(33, pose.size)
    }

    @Test
    fun fakeProgress_cyclesFullRange() {
        var min = 1f
        var max = 0f
        var t = 0L
        while (t < 8000L) {
            val p = FakePoseProvider.progress(t)
            if (p < min) min = p
            if (p > max) max = p
            t += 100
        }
        assertTrue("min=$min debe bajar de 0.2", min <= 0.2f)
        assertTrue("max=$max debe subir de 0.8", max >= 0.8f)
    }

    @Test
    fun repCounter_countsOneRepPerCycle() {
        val counter = RepCounter()
        var t = 0L
        while (t < 12000L) { // ~3 ciclos de 4 s
            counter.update(FakePoseProvider.progress(t))
            t += 100
        }
        assertEquals(3, counter.count)
    }

    @Test
    fun repCounter_ignoresNull() {
        val counter = RepCounter()
        counter.update(null)
        counter.update(null)
        assertEquals(0, counter.count)
    }

    @Test
    fun evaluate_fakeSquat_returnsEvaluation() {
        val eval = evaluatePose("squat", FakePoseProvider.pose(2000L))
        assertNotNull(eval)
    }

    @Test
    fun evaluate_nullPose_warns() {
        val eval = evaluatePose("squat", null)
        assertEquals(FeedbackStatus.WARN, eval.status)
        assertTrue(eval.issues.any { it.code == "NO_PERSON" })
    }
}
