package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannerLogicBoundaryTest {
    @Test
    fun rejectsMalformedAndReservedMacAddresses() {
        listOf(
            null,
            "",
            "AA:BB:CC:DD:EE",
            "AA:BB:CC:DD:EE:GG",
            "AA-BB-CC-DD-EE",
            "00:00:00:00:00:00",
            "02:00:00:00:00:00",
            "FF:FF:FF:FF:FF:FF",
            "01:00:5E:00:00:01"
        ).forEach { assertNull("Unexpected valid MAC: $it", ScannerLogic.validMac(it)) }
    }

    @Test
    fun recognizesLocallyAdministeredMacRegardlessOfCaseAndSeparator() {
        assertEquals(
            "Private (randomized) MAC",
            ScannerLogic.brandOf("06-aa-bb-cc-dd-ee", mapOf("06AABB" to "Vendor"))
        )
    }

    @Test
    fun ouiLookupUsesLongestAvailablePrefixAndReturnsNullWhenUnknown() {
        assertEquals(
            "Specific assignment",
            ScannerLogic.brandOf(
                "A8:BB:CC:DD:EE:FF",
                mapOf("A8BBCC" to "Broad assignment", "A8BBCCD" to "Specific assignment")
            )
        )
        assertNull(ScannerLogic.brandOf("A8:BB:CC:DD:EE:FF", emptyMap()))
        assertNull(ScannerLogic.brandOf("invalid", mapOf("A8BBCC" to "Vendor")))
    }

    @Test
    fun classifiesDeviceFromUpnpBeforeHostnameAndPorts() {
        assertEquals(
            "Printer",
            ScannerLogic.guessType(listOf(22), "pixel-device", false, false, "urn:printer")
        )
        assertEquals(
            "Router / Gateway",
            ScannerLogic.guessType(listOf(9100), "printer", false, false, "urn:internetgateway")
        )
    }

    @Test
    fun selfAndGatewayFlagsTakePriorityOverOtherEvidence() {
        assertEquals(
            "This device",
            ScannerLogic.guessType(listOf(9100), "printer", true, true, "printer")
        )
        assertEquals(
            "Router / Gateway",
            ScannerLogic.guessType(listOf(9100), "printer", true, false, "printer")
        )
    }

    @Test
    fun identifiesCommonNetworkServicesFromPorts() {
        val cases = listOf(
            listOf(62078) to "Apple iPhone / iPad",
            listOf(515) to "Printer",
            listOf(554) to "IP Camera / DVR",
            listOf(8009) to "Chromecast / Google TV",
            listOf(8060) to "Roku",
            listOf(7000) to "Apple TV / AirPlay",
            listOf(3389) to "Windows PC",
            listOf(445) to "Windows PC / NAS",
            listOf(22) to "Linux / Server",
            listOf(443) to "Web device (IoT / server)"
        )
        cases.forEach { (ports, expected) ->
            assertEquals(expected, ScannerLogic.guessType(ports, null, false, false, null))
        }
    }

    @Test
    fun mapsWifiFrequencyBandBoundaries() {
        assertEquals(1, ScannerLogic.channelForFrequency(2412))
        assertEquals(13, ScannerLogic.channelForFrequency(2472))
        assertEquals(14, ScannerLogic.channelForFrequency(2484))
        assertEquals(0, ScannerLogic.channelForFrequency(5000))
        assertEquals(179, ScannerLogic.channelForFrequency(5895))
        assertEquals(1, ScannerLogic.channelForFrequency(5955))
        assertEquals(233, ScannerLogic.channelForFrequency(7115))
        assertNull(ScannerLogic.channelForFrequency(2411))
        assertNull(ScannerLogic.channelForFrequency(7116))
    }

    @Test
    fun distinguishesWifiBandsAndUnsupportedFrequencies() {
        assertEquals("2.4 GHz", ScannerLogic.bandForFrequency(2400))
        assertEquals("5 GHz", ScannerLogic.bandForFrequency(4900))
        assertEquals("6 GHz", ScannerLogic.bandForFrequency(5925))
        assertNull(ScannerLogic.bandForFrequency(2399))
        assertNull(ScannerLogic.bandForFrequency(7126))
        assertNull(ScannerLogic.bandForFrequency(null))
    }

    @Test
    fun onlyWifiAndEthernetSupportLanDiscovery() {
        listOf("Wi-Fi", "Ethernet (wired)").forEach {
            assertTrue(ScannerLogic.supportsLanDiscovery(it))
        }
        listOf("Mobile Data", "Tethering", "Bluetooth", "Unknown", "").forEach {
            assertTrue(!ScannerLogic.supportsLanDiscovery(it))
        }
    }
}
