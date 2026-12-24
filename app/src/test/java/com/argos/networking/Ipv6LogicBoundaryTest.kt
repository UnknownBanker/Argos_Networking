package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class Ipv6LogicBoundaryTest {
    @Test
    fun defaultsMissingPrefixTo64AndAcceptsBracketedLiteral() {
        val plain = Ipv6Logic.calculate("2001:db8::1")
        val bracketed = Ipv6Logic.calculate(" [2001:db8::1]/64 ")

        assertNotNull(plain)
        assertNotNull(bracketed)
        assertEquals(64, plain!!.prefix)
        assertEquals(plain.address, bracketed!!.address)
        assertEquals(plain.network, bracketed.network)
    }

    @Test
    fun calculatesPrefixesImmediatelyAround64BitBoundary() {
        val prefix63 = Ipv6Logic.calculate("2001:db8::1/63")!!
        val prefix65 = Ipv6Logic.calculate("2001:db8::1/65")!!

        assertEquals("2", prefix63.subnets64)
        assertEquals("2001:db8::", prefix63.network)
        assertEquals("0", prefix65.subnets64)
        assertEquals("2001:db8::", prefix65.network)
        assertEquals("2001:db8::7fff:ffff:ffff:ffff", prefix65.last)
    }

    @Test
    fun handles127And128BitHostRoutes() {
        val pointToPoint = Ipv6Logic.calculate("2001:db8::1/127")!!
        val host = Ipv6Logic.calculate("2001:db8::1/128")!!

        assertEquals("2", pointToPoint.total)
        assertEquals("2001:db8::", pointToPoint.network)
        assertEquals("2001:db8::1", pointToPoint.last)
        assertEquals("1", host.total)
        assertEquals(host.address, host.network)
        assertEquals(host.address, host.last)
    }

    @Test
    fun compressesLeadingTrailingAndEntireZeroRuns() {
        assertEquals("::1", Ipv6Logic.calculate("0:0:0:0:0:0:0:1/128")!!.address)
        assertEquals("2001:db8::", Ipv6Logic.calculate("2001:db8:0:0:0:0:0:0/128")!!.address)
        assertEquals("::", Ipv6Logic.calculate("::/128")!!.address)
    }

    @Test
    fun doesNotCompressAnIsolatedZeroGroup() {
        val result = Ipv6Logic.calculate("2001:db8:1:2:3:4:5:6/128")!!
        assertEquals("2001:db8:1:2:3:4:5:6", result.address)
    }

    @Test
    fun reverseDnsContainsExactly32NibblesAndTheIp6ArpaSuffix() {
        val result = Ipv6Logic.calculate("2001:db8::abcd/64")!!
        val labels = result.reverse.removeSuffix(".ip6.arpa").split(".")

        assertEquals(32, labels.size)
        labels.forEach { assertEquals(1, it.length) }
        assertEquals("ip6.arpa", result.reverse.takeLast("ip6.arpa".length))
    }

    @Test
    fun rejectsEmptyMalformedAndOutOfRangePrefixes() {
        listOf("", "/", "2001:db8::1/", "2001:db8::1/129", "2001:db8::1/-128", "2001:db8::1/64/").forEach {
            assertNull("Expected invalid IPv6 input: '$it'", Ipv6Logic.calculate(it))
        }
    }
}
