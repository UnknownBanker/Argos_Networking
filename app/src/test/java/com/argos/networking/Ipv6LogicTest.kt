package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Ipv6LogicTest {
    @Test
    fun calculatesDocumentationPrefixAndReverseDns() {
        val result = Ipv6Logic.calculate("2001:db8::1/64")!!

        assertEquals("2001:db8::1", result.address)
        assertEquals("2001:0db8:0000:0000:0000:0000:0000:0001", result.expanded)
        assertEquals(64, result.prefix)
        assertEquals("2001:db8::", result.network)
        assertEquals("2001:db8::ffff:ffff:ffff:ffff", result.last)
        assertEquals("18446744073709551616", result.total)
        assertEquals("1", result.subnets64)
        assertEquals("Reserved / special", result.type)
        assertTrue(result.reverse.endsWith(".ip6.arpa"))
        assertEquals(34, result.reverse.split(".").size)
    }

    @Test
    fun calculatesGlobalUnicastAndLargeSubnetCounts() {
        val result = Ipv6Logic.calculate("2001:4860:4860::8888/32")!!

        assertEquals("Global unicast", result.type)
        assertEquals("2001:4860::", result.network)
        assertEquals("2001:4860:ffff:ffff:ffff:ffff:ffff:ffff", result.last)
        assertEquals("4294967296", result.subnets64)
    }

    @Test
    fun handlesZeroAndFullLengthPrefixes() {
        val defaultRoute = Ipv6Logic.calculate("2001:db8::1/0")!!
        assertEquals("::", defaultRoute.network)
        assertEquals("ffff:ffff:ffff:ffff:ffff:ffff:ffff:ffff", defaultRoute.last)
        assertEquals("340282366920938463463374607431768211456", defaultRoute.total)
        assertEquals("18446744073709551616", defaultRoute.subnets64)

        val hostRoute = Ipv6Logic.calculate("2001:db8::1/128")!!
        assertEquals("2001:db8::1", hostRoute.network)
        assertEquals("2001:db8::1", hostRoute.last)
        assertEquals("1", hostRoute.total)
        assertEquals("0", hostRoute.subnets64)
    }

    @Test
    fun classifiesSpecialIpv6AddressTypes() {
        assertEquals("Loopback", Ipv6Logic.calculate("::1/128")!!.type)
        assertEquals("Unspecified", Ipv6Logic.calculate("::/128")!!.type)
        assertEquals("Multicast", Ipv6Logic.calculate("ff02::1/16")!!.type)
        assertEquals("Link-local", Ipv6Logic.calculate("fe80::1/10")!!.type)
        assertEquals("Unique local", Ipv6Logic.calculate("fd12:3456::1/48")!!.type)
    }

    @Test
    fun rejectsInvalidAddressesAndPrefixes() {
        assertNull(Ipv6Logic.calculate("192.0.2.1/24"))
        assertNull(Ipv6Logic.calculate("2001:db8::1/129"))
        assertNull(Ipv6Logic.calculate("2001:db8::1/-1"))
        assertNull(Ipv6Logic.calculate("2001:db8:::1/64"))
        assertNull(Ipv6Logic.calculate("not-an-ipv6-address"))
        assertNull(Ipv6Logic.calculate("2001:db8::1/64/extra"))
    }

    @Test
    fun compressesLongestZeroRunAndKeepsTiedRunFirst() {
        val result = Ipv6Logic.calculate("2001:0:0:1:0:0:0:1/128")!!
        assertEquals("2001:0:0:1::1", result.address)
    }
}
