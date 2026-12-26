package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetLogicTest {
    @Test
    fun parsesAndFormatsIpv4Addresses() {
        assertEquals("192.168.1.10", NetLogic.parseIp("192.168.1.10")?.let { NetLogic.fmt(it) })
        assertNull(NetLogic.parseIp("192.168.1.256"))
        assertNull(NetLogic.parseIp("192.168.1"))
        assertNull(NetLogic.parseIp("192.168.-1.10"))
    }

    @Test
    fun identifiesTheEntireBenchmarkingRange() {
        val address = NetLogic.parseIp("198.19.255.255")!!
        assertEquals("Benchmarking (198.18.0.0/15)", NetLogic.ipv4Type(address))
    }

    @Test
    fun calculatesConventionalAndPointToPointSubnets() {
        val conventional = NetLogic.subnetInfo("192.168.1.10/24")
        assertTrue(conventional.contains("Network: 192.168.1.0"))
        assertTrue(conventional.contains("Broadcast: 192.168.1.255"))
        assertTrue(conventional.contains("First Host: 192.168.1.1"))
        assertTrue(conventional.contains("Last Host: 192.168.1.254"))

        val pointToPoint = NetLogic.subnetInfo("192.0.2.10/31")
        assertTrue(pointToPoint.contains("Point-to-point subnet (RFC 3021)"))
        assertTrue(pointToPoint.contains("Usable Hosts: 2"))
    }

    @Test
    fun reportsClassfulParentSubnetCorrectly() {
        val result = NetLogic.subnetInfo("192.168.1.128/25")
        assertTrue(result.contains("Subnets in parent /24: 2 (current subnet #2)"))
    }

    @Test
    fun flsmRoundsRequestedSubnetCountToPowerOfTwo() {
        val result = NetLogic.flsm("192.168.1.0/24", byHosts = false, value = "3")
        assertTrue(result.contains("New prefix: /26"))
        assertTrue(result.contains("Subnets created: 4"))
        assertTrue(result.contains("#4  192.168.1.192/26"))
    }

    @Test
    fun vlsmSummaryCountsAllocatedSubnetBlocksInsteadOfRequestedHosts() {
        assertEquals(224L, NetLogic.vlsmAllocatedAddressCount(listOf("25", "100", "50")))
        assertEquals(256L, 1L shl (32 - 24))
    }

    @Test
    fun vlsmAllocatesLargestRequirementsFirst() {
        val result = NetLogic.vlsm("192.168.1.0/24", "25, 100, 50")
        assertTrue(result.contains("#1  192.168.1.0/25"))
        assertTrue(result.contains("#2  192.168.1.128/26"))
        assertTrue(result.contains("#3  192.168.1.192/27"))
        assertTrue(result.contains("Free: 32 addresses"))
    }

    @Test
    fun routeSummaryCountsOverlappingNetworksOnlyOnce() {
        val result = NetLogic.summarize("192.168.0.0/25\n192.168.0.0/25")
        assertTrue(result.contains("Summary route: 192.168.0.0/25"))
        assertTrue(result.contains("Listed address total (including overlap): 256"))
        assertTrue(result.contains("Unique addresses in listed networks: 128"))
        assertTrue(result.contains("Overlapping / duplicate addresses: 128"))
        assertFalse(result.contains("outside the listed networks"))
    }

    @Test
    fun routeSummaryReportsExtraAddressesInCoveringRoute() {
        val result = NetLogic.summarize("192.168.0.0/24\n192.168.2.0/24")
        assertTrue(result.contains("Summary route: 192.168.0.0/22"))
        assertTrue(result.contains("Unique addresses in listed networks: 512"))
        assertTrue(result.contains("includes 512 addresses outside the listed networks"))
    }

    @Test
    fun handlesSingleHostAndEntireIpv4SpaceBoundaries() {
        val singleHost = NetLogic.subnetInfo("203.0.113.7/32")
        assertTrue(singleHost.contains("Network: 203.0.113.7"))
        assertTrue(singleHost.contains("Broadcast: 203.0.113.7"))
        assertTrue(singleHost.contains("First Host: 203.0.113.7"))
        assertTrue(singleHost.contains("Last Host: 203.0.113.7"))
        assertTrue(singleHost.contains("Usable Hosts: 1"))

        val entireSpace = NetLogic.subnetInfo("203.0.113.7/0")
        assertTrue(entireSpace.contains("Network: 0.0.0.0"))
        assertTrue(entireSpace.contains("Broadcast: 255.255.255.255"))
        assertTrue(entireSpace.contains("Total Addresses: 4294967296"))
    }

    @Test
    fun rejectsInvalidCidrAndNonContiguousSubnetMasks() {
        assertTrue(NetLogic.subnetInfo("192.168.1.1/33").startsWith("Invalid input"))
        assertTrue(NetLogic.subnetInfo("192.168.1.1/24/8").startsWith("Invalid input"))
        assertTrue(NetLogic.subnetInfo("192.168.1.1 255.0.255.0").startsWith("Invalid input"))
    }

    @Test
    fun identifiesClassBoundariesAndSpecialIpv4Ranges() {
        assertEquals("A", NetLogic.classOf(NetLogic.parseIp("127.255.255.255")!!))
        assertEquals("B", NetLogic.classOf(NetLogic.parseIp("128.0.0.0")!!))
        assertEquals("C", NetLogic.classOf(NetLogic.parseIp("192.0.0.0")!!))
        assertEquals("D (Multicast)", NetLogic.classOf(NetLogic.parseIp("224.0.0.1")!!))
        assertEquals("E (Reserved)", NetLogic.classOf(NetLogic.parseIp("240.0.0.1")!!))
        assertEquals("Loopback (127.0.0.0/8)", NetLogic.ipv4Type(NetLogic.parseIp("127.0.0.1")!!))
        assertEquals("Multicast", NetLogic.ipv4Type(NetLogic.parseIp("239.255.255.255")!!))
    }

    @Test
    fun convertsBetweenNumericBasesAndRejectsInvalidBases() {
        assertTrue(NetLogic.convert("255", 10).contains("Hex (16): FF"))
        assertTrue(NetLogic.convert("FF", 16).contains("Decimal (10): 255"))
        assertTrue(NetLogic.convert("1010", 2).contains("Decimal (10): 10"))
        assertEquals("Invalid base: 1", NetLogic.convert("10", 1))
        assertEquals("Invalid number for base 16", NetLogic.convert("not-hex", 16))
    }


    @Test
    fun convertsNumbersAfterTrimmingSurroundingWhitespace() {
        assertTrue(NetLogic.convert("  FF  ", 16).contains("Decimal (10): 255"))
        assertTrue(NetLogic.convert("  1010  ", 2).contains("Hex (16): A"))
    }


    @Test
    fun exposesReferenceSubnetSummaryMetrics() {
        val result = NetLogic.subnetInfo("10.10.10.10/29")
        assertTrue(result.contains("Block Size: 8"))
        assertTrue(result.contains("Network Bits: 29"))
        assertTrue(result.contains("Networks: 536870912"))
        assertTrue(result.contains("Hosts: 6") || result.contains("Usable Hosts: 6"))
        assertTrue(result.contains("Wildcard (binary):"))
    }

    @Test
    fun routeSummaryAcceptsIndividualHostAddresses() {
        val result = NetLogic.summarize("192.168.10.10\n192.168.10.11")
        assertTrue(result.contains("Summary route: 192.168.10.10/31"))
        assertTrue(result.contains("Input networks: 2"))
    }

    @Test
    fun classDetectorIncludesNetworkScopeAndHostRange() {
        val result = NetLogic.classInfo("10.40.10.10")
        assertTrue(result.contains("Class: A"))
        assertTrue(result.contains("Scope: Private"))
        assertTrue(result.contains("Network ID: 10.0.0.0"))
        assertTrue(result.contains("CIDR Notation: /8"))
        assertTrue(result.contains("Private Range: 10.0.0.0 - 10.255.255.255"))
    }
}
