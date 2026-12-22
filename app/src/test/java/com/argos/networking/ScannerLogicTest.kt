package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScannerLogicTest {
    @Test
    fun allowsLanDiscoveryOnlyOnWifiAndEthernet() {
        assertTrue(ScannerLogic.supportsLanDiscovery("Wi-Fi"))
        assertTrue(ScannerLogic.supportsLanDiscovery("Ethernet (wired)"))
        assertTrue(!ScannerLogic.supportsLanDiscovery("Mobile Data"))
        assertTrue(!ScannerLogic.supportsLanDiscovery("Tethering"))
        assertTrue(!ScannerLogic.supportsLanDiscovery("Unknown"))
    }

    @Test
    fun normalizesValidMacAddresses() {
        assertEquals("AA:BB:CC:DD:EE:10", ScannerLogic.validMac("aa-bb-cc-dd-ee-10"))
        assertEquals("AA:BB:CC:DD:EE:10", ScannerLogic.validMac(" aa:bb:cc:dd:ee:10 "))
    }

    @Test
    fun rejectsInvalidAndNonUnicastMacAddresses() {
        assertNull(ScannerLogic.validMac(null))
        assertNull(ScannerLogic.validMac("not-a-mac"))
        assertNull(ScannerLogic.validMac("00:00:00:00:00:00"))
        assertNull(ScannerLogic.validMac("FF:FF:FF:FF:FF:FF"))
        assertNull(ScannerLogic.validMac("01:00:5E:00:00:01"))
    }

    @Test
    fun identifiesLocallyAdministeredMacAsPrivate() {
        val mac = ScannerLogic.validMac("02:11:22:33:44:55")
        assertEquals("02:11:22:33:44:55", mac)
        assertEquals("Private (randomized) MAC", ScannerLogic.brandOf(mac, emptyMap()))
    }

    @Test
    fun prefersMostSpecificOuiAssignment() {
        assertEquals("MA-S Vendor", ScannerLogic.brandOf("A8:BB:CC:DD:EE:FF", mapOf(
            "A8BBCC" to "MA-L Vendor",
            "A8BBCCD" to "MA-M Vendor",
            "A8BBCCDDE" to "MA-S Vendor"
        )))
        assertEquals("MA-M Vendor", ScannerLogic.brandOf("A8:BB:CD:11:22:33", mapOf(
            "A8BBCD" to "MA-L Vendor",
            "A8BBCD1" to "MA-M Vendor"
        )))
        assertEquals("MA-L Vendor", ScannerLogic.brandOf("A8:BB:CE:11:22:33", mapOf(
            "A8BBCE" to "MA-L Vendor"
        )))
    }

    @Test
    fun prioritizesSelfAndGatewayClassification() {
        assertEquals("This device", ScannerLogic.guessType(emptyList(), "printer", true, true, null))
        assertEquals("Router / Gateway", ScannerLogic.guessType(emptyList(), null, true, false, null))
    }

    @Test
    fun identifiesAndroidOnlyWhenThereIsExplicitAndroidEvidence() {
        assertEquals("Android", ScannerLogic.guessType(emptyList(), "android-1234", false, false, null))
        assertEquals("Android", ScannerLogic.guessType(emptyList(), null, false, false, null, "Android", "Generic device"))
        assertEquals("Unknown", ScannerLogic.guessType(emptyList(), null, false, false, null))
    }

    @Test
    fun mapsWifiFrequenciesToChannelsAndBands() {
        assertEquals(1, ScannerLogic.channelForFrequency(2412))
        assertEquals(6, ScannerLogic.channelForFrequency(2437))
        assertEquals(11, ScannerLogic.channelForFrequency(2462))
        assertEquals(14, ScannerLogic.channelForFrequency(2484))
        assertEquals(36, ScannerLogic.channelForFrequency(5180))
        assertEquals("2.4 GHz", ScannerLogic.bandForFrequency(2437))
        assertEquals("5 GHz", ScannerLogic.bandForFrequency(5180))
        assertEquals("6 GHz", ScannerLogic.bandForFrequency(5975))
        assertNull(ScannerLogic.channelForFrequency(null))
        assertNull(ScannerLogic.bandForFrequency(null))
    }

    @Test
    fun classifiesDevicesFromUpnpHostnameAndPorts() {
        assertEquals("Printer", ScannerLogic.guessType(emptyList(), null, false, false, "urn:schemas-upnp-org:device:Printer:1"))
        assertEquals("Apple iPhone / iPad", ScannerLogic.guessType(emptyList(), "iphone-lan", false, false, null))
        assertEquals("Printer", ScannerLogic.guessType(listOf(9100), null, false, false, null))
        assertEquals("Unknown", ScannerLogic.guessType(emptyList(), null, false, false, null))
    }
}
