package com.aligna.health.analysis

import org.junit.Assert.*
import org.junit.Test

class QualityTest {
    @Test fun lighter_chain() {
        assertEquals(PoseQuality.BALANCED, PoseQuality.MAX.lighter())
        assertEquals(PoseQuality.FAST, PoseQuality.BALANCED.lighter())
        assertNull(PoseQuality.FAST.lighter())
    }

    @Test fun effective_respectsCap() {
        assertEquals(PoseQuality.BALANCED, PoseQuality.effective(PoseQuality.MAX, PoseQuality.BALANCED))
        assertEquals(PoseQuality.FAST, PoseQuality.effective(PoseQuality.FAST, PoseQuality.BALANCED))
        assertEquals(PoseQuality.MAX, PoseQuality.effective(PoseQuality.MAX, null))
        assertEquals(PoseQuality.MAX, PoseQuality.fromId("???"))
    }

    @Test fun adaptive_downgradesAfterSustainedLowFps() {
        val c = AdaptiveQualityController(PoseQuality.MAX, minFps = 12, lowSamplesNeeded = 3, warmupSamples = 2)
        val results = listOf(5, 5, 5, 5, 5).map { c.onFpsSample(it) }
        assertEquals(listOf(null, null, null, null, PoseQuality.BALANCED), results)
        assertEquals(PoseQuality.BALANCED, c.current)
    }

    @Test fun adaptive_goodFpsOrZeroNeverDowngrades() {
        val c = AdaptiveQualityController(PoseQuality.MAX, lowSamplesNeeded = 2, warmupSamples = 0)
        repeat(10) { assertNull(c.onFpsSample(0)) }
        assertNull(c.onFpsSample(5)); assertNull(c.onFpsSample(30)); assertNull(c.onFpsSample(5))
    }

    @Test fun adaptive_stopsAtLightest() {
        val c = AdaptiveQualityController(PoseQuality.FAST, lowSamplesNeeded = 1, warmupSamples = 0)
        repeat(5) { assertNull(c.onFpsSample(1)) }
    }

    @Test fun benchmark_percentiles() {
        val b = BenchmarkRecorder()
        assertNull(b.summary())
        (1L..100L).forEach { b.add(it) }
        val s = b.summary()!!
        assertEquals(100, s.n); assertEquals(50L, s.p50Ms); assertEquals(95L, s.p95Ms); assertEquals(100L, s.maxMs)
    }
}
