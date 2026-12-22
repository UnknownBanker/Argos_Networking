package com.argos.networking

import java.net.InetAddress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IpAddressLookupTest {
    @Test
    fun validatesIpv4AndIpv6LiteralsWithoutAcceptingHostnames() {
        assertTrue(isValidIpLiteral("8.8.8.8"))
        assertTrue(isValidIpLiteral("2001:4860:4860::8888"))
        assertTrue(isValidIpLiteral("::1"))
        assertFalse(isValidIpLiteral(""))
        assertFalse(isValidIpLiteral("256.1.1.1"))
        assertFalse(isValidIpLiteral("192.168.1"))
        assertFalse(isValidIpLiteral("example.com"))
        assertFalse(isValidIpLiteral("8.8.8.8 trailing"))
    }

    @Test
    fun classifiesPrivateSharedAndSpecialIpv4RangesAsNonPublic() {
        listOf(
            "10.0.0.1",
            "172.16.0.1",
            "192.168.1.1",
            "100.64.0.1",
            "192.0.2.1",
            "198.18.0.1",
            "198.51.100.1",
            "203.0.113.1",
            "224.0.0.1"
        ).forEach { address ->
            assertTrue("$address should not be treated as public", isNonPublicIp(InetAddress.getByName(address)))
        }
    }

    @Test
    fun classifiesIpv6UniqueLocalDocumentationAndLoopbackAsNonPublic() {
        listOf("fc00::1", "fd12:3456::1", "2001:db8::1", "::1", "fe80::1").forEach { address ->
            assertTrue("$address should not be treated as public", isNonPublicIp(InetAddress.getByName(address)))
        }
    }

    @Test
    fun keepsGloballyRoutableAddressesPublic() {
        listOf("8.8.8.8", "1.1.1.1", "2001:4860:4860::8888").forEach { address ->
            assertFalse("$address should be classified as public", isNonPublicIp(InetAddress.getByName(address)))
        }
    }
}
