package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Test

class WifiChannelLogicTest {
    @Test
    fun mapsThe2Point4GhzBandIncludingChannel14() {
        assertEquals(1 to "2.4 GHz", wifiChannel(2412))
        assertEquals(13 to "2.4 GHz", wifiChannel(2472))
        assertEquals(14 to "2.4 GHz", wifiChannel(2484))
    }

    @Test
    fun mapsThe5GhzBand() {
        assertEquals(36 to "5 GHz", wifiChannel(5180))
        assertEquals(149 to "5 GHz", wifiChannel(5745))
    }

    @Test
    fun mapsThe6GhzBandIncludingItsSpecialChannel2Frequency() {
        assertEquals(2 to "6 GHz", wifiChannel(5935))
        assertEquals(1 to "6 GHz", wifiChannel(5955))
        assertEquals(233 to "6 GHz", wifiChannel(7115))
    }

    @Test
    fun marksUnsupportedFrequenciesAsUnknown() {
        assertEquals(0 to "Unknown band", wifiChannel(4900))
        assertEquals(0 to "Unknown band", wifiChannel(7200))
    }
}
