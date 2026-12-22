package com.argos.networking

data class SpeedTestResult(
    val pingMs: Int,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val testedAt: Long
)

object SpeedTestLogic {
    /** Returns the middle sample after sorting; rejects an empty sample set. */
    fun medianLatency(samples: List<Int>): Int {
        require(samples.isNotEmpty()) { "At least one latency sample is required" }
        val sorted = samples.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle]
        else ((sorted[middle - 1].toLong() + sorted[middle].toLong()) / 2L).toInt()
    }

    /** Converts transferred bytes and elapsed nanoseconds into decimal Mbps. */
    fun megabitsPerSecond(bytes: Long, elapsedNanos: Long): Double {
        require(bytes >= 0L) { "Transferred bytes cannot be negative" }
        require(elapsedNanos > 0L) { "Elapsed time must be positive" }
        return bytes.toDouble() * 8.0 / (elapsedNanos / 1_000_000_000.0) / 1_000_000.0
    }

    /** Maps a non-negative speed to the bounded 0..1 gauge range. */
    fun gaugeProgress(mbps: Double, maxMbps: Double = 300.0): Float {
        require(maxMbps > 0.0) { "Gauge maximum must be positive" }
        return (mbps.coerceAtLeast(0.0) / maxMbps).coerceIn(0.0, 1.0).toFloat()
    }
}
