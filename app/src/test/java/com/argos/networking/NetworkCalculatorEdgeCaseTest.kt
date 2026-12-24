package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkCalculatorEdgeCaseTest {
    @Test
    fun vlsmNormalizesInputAddressAndAllocatesExactFit() {
        val result = NetLogic.vlsm("192.0.2.3/30", "2")

        assertTrue(result.contains("Network: 192.0.2.0/30"))
        assertTrue(result.contains("#1  192.0.2.0/30"))
        assertTrue(result.contains("Used: 4 of 4 addresses"))
        assertTrue(result.contains("Free: 0 addresses"))
        assertFalse(result.contains("Free blocks:"))
    }

    @Test
    fun vlsmRejectsEmptyInvalidZeroAndOversizedRequirements() {
        assertTrue(NetLogic.vlsm("192.168.1.0/24", "").contains("Enter host requirements"))
        assertTrue(NetLogic.vlsm("192.168.1.0/24", "ten").contains("Invalid number: ten"))
        assertTrue(NetLogic.vlsm("192.168.1.0/24", "0").contains("Each host count must be 1 or more"))
        assertTrue(NetLogic.vlsm("192.168.1.0/24", "255").contains("Insufficient network space"))
    }

    @Test
    fun vlsmAcceptsCommaSemicolonAndWhitespaceSeparatedRequirements() {
        val comma = NetLogic.vlsm("10.0.0.0/24", "50, 20")
        val semicolon = NetLogic.vlsm("10.0.0.0/24", "50;20")
        val whitespace = NetLogic.vlsm("10.0.0.0/24", "50 20")

        listOf(comma, semicolon, whitespace).forEach { result ->
            assertTrue(result.contains("#1  10.0.0.0/26"))
            assertTrue(result.contains("#2  10.0.0.64/27"))
        }
    }

    @Test
    fun vlsmRejectsNetworksTooSmallForSubnetting() {
        assertTrue(NetLogic.vlsm("192.0.2.1/31", "1").contains("requires a network prefix"))
        assertTrue(NetLogic.vlsm("invalid", "1").contains("Invalid network"))
    }

    @Test
    fun flsmAllocatesByRequestedHostsAndRoundsToPowerOfTwo() {
        val result = NetLogic.flsm("192.168.10.77/24", byHosts = true, value = "62")

        assertTrue(result.contains("Network: 192.168.10.0/24"))
        assertTrue(result.contains("New prefix: /26"))
        assertTrue(result.contains("Requested hosts per subnet: 62"))
        assertTrue(result.contains("Subnets created: 4"))
    }

    @Test
    fun flsmRejectsInvalidAndImpossibleRequests() {
        assertTrue(NetLogic.flsm("192.168.1.0/24", false, "0").contains("Enter a valid number"))
        assertTrue(NetLogic.flsm("192.168.1.0/24", false, "abc").contains("Enter a valid number"))
        assertTrue(NetLogic.flsm("192.168.1.0/24", true, "300").contains("Not enough address space"))
        assertTrue(NetLogic.flsm("192.168.1.0/30", false, "2").contains("Cannot create"))
        assertTrue(NetLogic.flsm("192.168.1.0/31", false, "1").contains("requires a network prefix"))
    }

    @Test
    fun flsmReportsExtraSubnetsWhenRequestIsNotPowerOfTwo() {
        val result = NetLogic.flsm("10.0.0.0/24", byHosts = false, value = "3")

        assertTrue(result.contains("Requested subnets: 3"))
        assertTrue(result.contains("Subnets created: 4"))
        assertTrue(result.contains("Additional subnets from power-of-two allocation: 1"))
    }

    @Test
    fun summarizesAdjacentNetworksIntoExactCover() {
        val result = NetLogic.summarize("10.20.0.0/24\n10.20.1.0/24")

        assertTrue(result.contains("Summary route: 10.20.0.0/23"))
        assertTrue(result.contains("Unique addresses in listed networks: 512"))
        assertTrue(result.contains("Summary exactly covers the listed address ranges"))
        assertFalse(result.contains("outside the listed networks"))
    }

    @Test
    fun routeSummaryRejectsEmptyAndMalformedInput() {
        assertTrue(NetLogic.summarize("  ").contains("Enter networks"))
        assertTrue(NetLogic.summarize("10.0.0.0/33").contains("Invalid network"))
        assertTrue(NetLogic.summarize("not-an-ip").contains("Invalid network"))
    }

    @Test
    fun validatesIpv4MaskAndBinaryBoundaryValues() {
        assertEquals(0L, NetLogic.maskOf(0))
        assertEquals(0xFFFFFFFFL, NetLogic.maskOf(32))
        assertEquals("0.0.0.0", NetLogic.fmt(NetLogic.parseIp("0.0.0.0")!!))
        assertEquals("255.255.255.255", NetLogic.fmt(NetLogic.parseIp("255.255.255.255")!!))
        assertEquals("00000000.00000000.00000000.00000000", NetLogic.bin(0L))
        assertEquals("11111111.11111111.11111111.11111111", NetLogic.bin(0xFFFFFFFFL))
    }
}
