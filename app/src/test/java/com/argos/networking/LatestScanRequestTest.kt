package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LatestScanRequestTest {
    @Test
    fun newestNetworkRequestReplacesEarlierPendingRequest() {
        val pending = LatestScanRequest<String>()

        pending.offer("wifi-a")
        pending.offer("wifi-b")
        pending.offer("ethernet-c")

        assertEquals("ethernet-c", pending.take())
        assertNull(pending.take())
    }

    @Test
    fun takingRequestClearsPendingValue() {
        val pending = LatestScanRequest<Int>()

        pending.offer(42)

        assertEquals(42, pending.take())
        assertNull(pending.take())
    }
}
