package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Test

class BluetoothLogicTest {
    @Test
    fun classifiesBluetoothTransportTypes() {
        assertEquals("Classic", BluetoothLogic.kindOf(1))
        assertEquals("BLE", BluetoothLogic.kindOf(2))
        assertEquals("Dual (Classic + BLE)", BluetoothLogic.kindOf(3))
        assertEquals("Unknown", BluetoothLogic.kindOf(99))
    }

    @Test
    fun prefersBluetoothMajorClassForCategory() {
        assertEquals("Computer", BluetoothLogic.categoryOf(0x0100, "Unknown name"))
        assertEquals("Phone", BluetoothLogic.categoryOf(0x0200, null))
        assertEquals("Audio / Video (headset, speaker, TV)", BluetoothLogic.categoryOf(0x0400, ""))
        assertEquals("Health device", BluetoothLogic.categoryOf(0x0900, null))
    }

    @Test
    fun fallsBackToDeviceNameWhenMajorClassIsUnknown() {
        assertEquals("Wearable (watch, band)", BluetoothLogic.categoryOf(null, "Galaxy Watch"))
        assertEquals("Audio", BluetoothLogic.categoryOf(0, "AirPods Pro"))
        assertEquals("TV", BluetoothLogic.categoryOf(null, "Living Room TV"))
        assertEquals("Unknown", BluetoothLogic.categoryOf(null, "Random device"))
    }
}
