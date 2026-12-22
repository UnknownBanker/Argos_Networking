package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SpeedTestLogicTest {
    @Test
    fun medianLatencyUsesMiddleSortedSample() {
        assertEquals(20, SpeedTestLogic.medianLatency(listOf(30, 10, 20)))
        assertEquals(15, SpeedTestLogic.medianLatency(listOf(30, 10, 20, 5)))
    }

    @Test
    fun medianLatencyRejectsEmptySamples() {
        assertThrows(IllegalArgumentException::class.java) {
            SpeedTestLogic.medianLatency(emptyList())
        }
    }

    @Test
    fun calculatesDecimalMegabitsPerSecond() {
        assertEquals(8.0, SpeedTestLogic.megabitsPerSecond(1_000_000L, 1_000_000_000L), 0.000001)
        assertEquals(4.0, SpeedTestLogic.megabitsPerSecond(500_000L, 1_000_000_000L), 0.000001)
    }

    @Test
    fun rejectsInvalidTransferMeasurements() {
        assertThrows(IllegalArgumentException::class.java) {
            SpeedTestLogic.megabitsPerSecond(-1L, 1_000_000_000L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            SpeedTestLogic.megabitsPerSecond(1L, 0L)
        }
    }

    @Test
    fun gaugeProgressIsBounded() {
        assertEquals(0.0f, SpeedTestLogic.gaugeProgress(-10.0))
        assertEquals(0.5f, SpeedTestLogic.gaugeProgress(150.0))
        assertEquals(1.0f, SpeedTestLogic.gaugeProgress(900.0))
    }
}
