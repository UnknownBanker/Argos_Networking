package com.argos.networking

import java.math.BigInteger
import java.net.Inet6Address
import java.net.InetAddress

internal data class Ipv6Calc(
    val address: String,
    val expanded: String,
    val prefix: Int,
    val network: String,
    val last: String,
    val total: String,
    val subnets64: String,
    val type: String,
    val reverse: String
)

internal object Ipv6Logic {
    fun calculate(raw: String): Ipv6Calc? {
        return try {
            val parts = raw.trim().split("/", limit = 2)
            if (parts.size > 2) return null
            val addressText = parts[0].trim().removeSurrounding("[", "]")
            if (!addressText.contains(":")) return null
            val prefix = if (parts.size == 2) parts[1].toInt() else 64
            if (prefix !in 0..128) return null
            val parsed = InetAddress.getByName(addressText)
            if (parsed !is Inet6Address || parsed.address.size != 16) return null

            val value = BigInteger(1, parsed.address)
            val max = BigInteger.ONE.shiftLeft(128).subtract(BigInteger.ONE)
            val mask = if (prefix == 0) BigInteger.ZERO
                else max.shiftRight(128 - prefix).shiftLeft(128 - prefix)
            val network = value.and(mask)
            val last = network.or(max.xor(mask))
            val groups = (0..7).map { i ->
                value.shiftRight((7 - i) * 16)
                    .and(BigInteger.valueOf(65535)).toInt()
            }
            val expanded = groups.joinToString(":") { it.toString(16).padStart(4, '0') }
            val reverse = expanded.replace(":", "").reversed().toCharArray()
                .joinToString(".") + ".ip6.arpa"
            val firstByte = parsed.address[0].toInt() and 255
            val type = when {
                value == BigInteger.ZERO -> "Unspecified"
                value == BigInteger.ONE -> "Loopback"
                firstByte == 0xff -> "Multicast"
                firstByte == 0xfe && ((parsed.address[1].toInt() and 0xc0) == 0x80) -> "Link-local"
                (firstByte and 0xfe) == 0xfc -> "Unique local"
                firstByte == 0x20 && (parsed.address[1].toInt() and 255) == 0x01 &&
                    (parsed.address[2].toInt() and 255) == 0x0d &&
                    (parsed.address[3].toInt() and 255) == 0xb8 -> "Reserved / special"
                (firstByte and 0xe0) == 0x20 -> "Global unicast"
                else -> "Reserved / special"
            }
            Ipv6Calc(
                compressIpv6(value), expanded, prefix, compressIpv6(network), compressIpv6(last),
                BigInteger.ONE.shiftLeft(128 - prefix).toString(),
                if (prefix <= 64) BigInteger.ONE.shiftLeft(64 - prefix).toString() else "0",
                type, reverse
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun compressIpv6(value: BigInteger): String {
        val groups = (0..7).map { i ->
            value.shiftRight((7 - i) * 16)
                .and(BigInteger.valueOf(65535)).toInt()
        }
        var bestStart = -1
        var bestLength = 0
        var i = 0
        while (i < 8) {
            if (groups[i] != 0) {
                i++
                continue
            }
            var j = i
            while (j < 8 && groups[j] == 0) j++
            if (j - i > bestLength) {
                bestStart = i
                bestLength = j - i
            }
            i = j
        }
        if (bestLength < 2) return groups.joinToString(":") { it.toString(16) }
        val left = (0 until bestStart).joinToString(":") { groups[it].toString(16) }
        val right = (bestStart + bestLength until 8).joinToString(":") { groups[it].toString(16) }
        return "${left}::${right}"
    }
}
