package com.aligna.health.analysis

/** Acumula latencias de inferencia (ms) y resume p50/p95/media para comparar modelos en un teléfono real. */
class BenchmarkRecorder {
    private val samples = ArrayList<Long>()

    @Synchronized fun add(latencyMs: Long) { samples.add(latencyMs) }
    @Synchronized fun clear() = samples.clear()

    data class Summary(val n: Int, val meanMs: Double, val p50Ms: Long, val p95Ms: Long, val maxMs: Long)

    @Synchronized fun summary(): Summary? {
        if (samples.isEmpty()) return null
        val s = samples.sorted()
        fun pct(p: Double) = s[((s.size - 1) * p).toInt()]
        return Summary(s.size, s.average(), pct(0.5), pct(0.95), s.last())
    }
}
