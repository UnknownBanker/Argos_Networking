package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceMonitorLogicTest {
    @Test
    fun firstScanCreatesNoDeviceChangeEvents() {
        assertTrue(DeviceMonitorLogic.detectChanges(emptyMap(), mapOf(1L to "Router")).isEmpty())
    }

    @Test
    fun detectsAddedAndMissingDevices() {
        val changes = DeviceMonitorLogic.detectChanges(
            previous = mapOf(1L to "Router", 2L to "Laptop"),
            current = mapOf(1L to "Router", 3L to "Phone")
        )
        assertEquals(
            listOf(
                DeviceMonitorChange(3L, "Phone", "New device detected", "device_added"),
                DeviceMonitorChange(2L, "Laptop", "Missing from latest scan", "device_missing")
            ),
            changes
        )
    }

    @Test
    fun unchangedSnapshotProducesNoEvents() {
        assertTrue(
            DeviceMonitorLogic.detectChanges(
                previous = mapOf(1L to "Router"),
                current = mapOf(1L to "Router")
            ).isEmpty()
        )
    }
}
