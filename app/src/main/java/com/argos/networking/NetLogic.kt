package com.argos.networking

import java.math.BigInteger

object NetLogic {

    private const val MAX_IP = 0xFFFFFFFFL

    fun parseIp(s: String): Long? {
        val p = s.trim().split(".")
        if (p.size != 4) return null

        var result = 0L
        for (part in p) {
            val n = part.trim().toIntOrNull() ?: return null
            if (n !in 0..255) return null
            result = (result shl 8) or n.toLong()
        }
        return result
    }

    fun fmt(v: Long): String =
        "${(v shr 24) and 255}.${(v shr 16) and 255}.${(v shr 8) and 255}.${v and 255}"

    fun maskOf(c: Int): Long =
        if (c == 0) 0L else (MAX_IP shl (32 - c)) and MAX_IP

    fun bin(v: Long): String =
        (31 downTo 0)
            .map { if ((v shr it) and 1L == 1L) '1' else '0' }
            .chunked(8)
            .joinToString(".") { it.joinToString("") }

    fun ipv4Type(ip: Long): String {
        val first = ((ip shr 24) and 255).toInt()
        val second = ((ip shr 16) and 255).toInt()
        val third = ((ip shr 8) and 255).toInt()
        return when {
            ip == 0L -> "Unspecified"
            ip == MAX_IP -> "Limited broadcast"
            first == 10 -> "Private (10.0.0.0/8)"
            first == 172 && second in 16..31 -> "Private (172.16.0.0/12)"
            first == 192 && second == 168 -> "Private (192.168.0.0/16)"
            first == 100 && second in 64..127 -> "Shared address space (100.64.0.0/10)"
            first == 127 -> "Loopback (127.0.0.0/8)"
            first == 169 && second == 254 -> "Link-local (169.254.0.0/16)"
            first == 192 && second == 0 && third == 2 -> "Documentation (TEST-NET-1)"
            first == 198 && second in 18..19 -> "Benchmarking (198.18.0.0/15)"
            first == 198 && second == 51 && third == 100 -> "Documentation (TEST-NET-2)"
            first == 203 && second == 0 && third == 113 -> "Documentation (TEST-NET-3)"
            first == 192 && second == 0 && third == 0 -> "IETF protocol assignment"
            first == 192 && second == 88 && third == 99 -> "Deprecated 6to4 relay"
            first in 224..239 -> "Multicast"
            first >= 240 -> "Reserved"
            first == 0 -> "Current network"
            else -> "Public"
        }
    }

    fun classOf(ip: Long): String {
        val first = (ip shr 24).toInt()
        return when {
            first < 128 -> "A"
            first < 192 -> "B"
            first < 224 -> "C"
            first < 240 -> "D (Multicast)"
            else -> "E (Reserved)"
        }
    }

    private fun parseCidr(input: String): Pair<Long, Int>? {
        val value = input.trim()

        return if (value.contains("/")) {
            val parts = value.split("/", limit = 2)
            if (parts.size != 2) return null

            val ip = parseIp(parts[0]) ?: return null
            val cidr = parts[1].trim().toIntOrNull() ?: return null

            if (cidr !in 0..32) null else ip to cidr
        } else {
            val parts = value.split(Regex("\\s+"))
            if (parts.size != 2) return null

            val ip = parseIp(parts[0]) ?: return null
            val mask = parseIp(parts[1]) ?: return null
            val cidr = java.lang.Long.bitCount(mask)

            if (maskOf(cidr) == mask) ip to cidr else null
        }
    }

    fun subnetInfo(input: String): String {
        val (ip, cidr) = parseCidr(input)
            ?: return "Invalid input. Example: 192.168.1.10/24 or 192.168.1.10 255.255.255.0"

        val mask = maskOf(cidr)
        val network = ip and mask
        val broadcast = network or (mask.inv() and MAX_IP)
        val total = 1L shl (32 - cidr)

        val hosts = when (cidr) {
            32 -> 1L
            31 -> 2L
            else -> total - 2
        }
        val networkCount = 1L shl cidr
        val classPrefix = when (classOf(ip).substringBefore(" ")) {
            "A" -> 8
            "B" -> 16
            "C" -> 24
            else -> null
        }
        val classfulNetwork = classPrefix?.let { fmt(ip and maskOf(it)) + "/$it" } ?: "Not applicable"
        val borrowedBits = classPrefix?.let { (cidr - it).coerceAtLeast(0) }
        // Count subnets within the address class's default network, unless
        // this CIDR is already a supernet of that classful boundary.
        val parentPrefix = minOf(cidr, classPrefix ?: cidr)
        val parentNetwork = ip and maskOf(parentPrefix)
        val siblingCount = 1L shl (cidr - parentPrefix)
        val siblingSize = 1L shl (32 - cidr)
        val siblingIndex = ((network - parentNetwork) / siblingSize) + 1

        val first = if (cidr >= 31) network else network + 1
        val last = if (cidr >= 31) broadcast else broadcast - 1

        return """
IP: ${fmt(ip)}
CIDR: /$cidr
Subnet Mask: ${fmt(mask)}
Wildcard: ${fmt(mask.inv() and MAX_IP)}
Wildcard (binary):
${bin(mask.inv() and MAX_IP)}
Network: ${fmt(network)}
Network Address: ${fmt(network)}/$cidr
Broadcast: ${fmt(broadcast)}
First Host: ${fmt(first)}
First IP: ${fmt(first)}
Last Host: ${fmt(last)}
Last IP: ${fmt(last)}
Block Size: $total
Total Addresses: $total
Usable Hosts: $hosts
Network Bits: $cidr
Networks: $networkCount
Host Bits: ${32 - cidr}
Address Scope: ${ipv4Type(ip)}
Subnet Notes: ${when (cidr) { 32 -> "Single-host route"; 31 -> "Point-to-point subnet (RFC 3021)"; 0 -> "Default route / entire IPv4 space"; else -> "Conventional subnet" }}
Class: ${classOf(ip)}
Classful Network: $classfulNetwork
Subnetting: ${if (borrowedBits != null && borrowedBits > 0) "$borrowedBits bits borrowed" else "Not subnetted relative to classful default"}
Subnets in parent /$parentPrefix: $siblingCount (current subnet #$siblingIndex)
Mask (binary):
${bin(mask)}
IP (binary):
${bin(ip)}
""".trimIndent()
    }

    fun classInfo(input: String): String {
        val ip = parseIp(input) ?: return "Invalid IP. Example: 192.168.1.10"
        val first = ((ip shr 24) and 255).toInt()
        val second = ((ip shr 16) and 255).toInt()
        val className = classOf(ip)
        val prefix = when (className.substringBefore(" ")) { "A" -> 8; "B" -> 16; "C" -> 24; else -> null }
        val kind = ipv4Type(ip)
        if (prefix == null) {
            val range = if (first < 240) "224.0.0.0 - 239.255.255.255" else "240.0.0.0 - 255.255.255.255"
            return "IP Address: ${fmt(ip)}\nClass: $className\nScope: $kind\nClassful Range: $range\nNetwork ID: Not applicable\nSubnet Mask: N/A\nCIDR Notation: N/A"
        }
        val mask = maskOf(prefix)
        val network = ip and mask
        val broadcast = network or (mask.inv() and MAX_IP)
        val privateRange = when {
            first == 10 -> "10.0.0.0 - 10.255.255.255"
            first == 172 && second in 16..31 -> "172.16.0.0 - 172.31.255.255"
            first == 192 && second == 168 -> "192.168.0.0 - 192.168.255.255"
            else -> "Not applicable"
        }
        val scope = if (kind.startsWith("Private")) "Private" else kind
        return """
IP Address: ${fmt(ip)}
Class: $className
Scope: $scope
Network ID: ${fmt(network)}
Subnet Mask: ${fmt(mask)}
CIDR Notation: /$prefix
First IP: ${fmt(network + 1)}
Last IP: ${fmt(broadcast - 1)}
Broadcast: ${fmt(broadcast)}
Private Range: $privateRange
""".trimIndent()
    }

    fun convert(input: String, base: Int): String {
        if (base !in 2..36) return "Invalid base: $base"

        val value = try {
            BigInteger(input.trim().replace(" ", ""), base)
        } catch (e: Exception) {
            return "Invalid number for base $base"
        }

        return "Binary (2): ${value.toString(2)}\n" +
            "Octal (8): ${value.toString(8)}\n" +
            "Decimal (10): ${value.toString(10)}\n" +
            "Hex (16): ${value.toString(16).uppercase()}"
    }

    private fun splitTokens(s: String): List<String> =
        s.split(Regex("[,;\\s]+")).filter { it.isNotEmpty() }

    private fun hostBitsFor(hosts: Long): Int {
        if (hosts > 4294967294L) return 33

        var bits = 2
        while ((1L shl bits) - 2 < hosts) {
            bits++
        }
        return bits
    }

    fun vlsmAllocatedAddressCount(requirements: List<String>): Long =
        requirements.sumOf { token ->
            val hosts = token.toLongOrNull()?.takeIf { it > 0 } ?: return@sumOf 0L
            val bits = hostBitsFor(hosts)
            if (bits <= 32) 1L shl bits else 0L
        }

    private fun subnetBlock(index: Int, network: Long, cidr: Int): String {
        val size = 1L shl (32 - cidr)
        val broadcast = network + size - 1

        val first = if (cidr >= 31) network else network + 1
        val last = if (cidr >= 31) broadcast else broadcast - 1

        val usable = if (cidr >= 31) size else size - 2
        return "#$index  ${fmt(network)}/$cidr\n" +
            "    Mask: ${fmt(maskOf(cidr))}\n" +
            "    Addresses: $size · Usable hosts: $usable\n" +
            "    Hosts: ${fmt(first)} - ${fmt(last)}\n" +
            "    Broadcast: ${fmt(broadcast)}"
    }

    fun flsm(network: String, byHosts: Boolean, value: String): String {
        val (ip, cidr) = parseCidr(network)
            ?: return "Invalid network. Example: 192.168.1.0/24"

        if (cidr > 30) {
            return "FLSM requires a network prefix of /30 or larger address space."
        }

        val number = value.trim().toLongOrNull()
            ?: return "Enter a valid number (1 or more)."

        if (number < 1) return "Enter a valid number (1 or more)."

        val base = ip and maskOf(cidr)

        val newCidr = if (byHosts) {
            val bits = hostBitsFor(number)
            val prefix = 32 - bits

            if (bits > 32 || prefix < cidr) {
                return "Not enough address space in /$cidr for $number hosts per subnet."
            }
            prefix
        } else {
            var bits = 0
            while (bits <= 32 && (1L shl bits) < number) {
                bits++
            }

            val prefix = cidr + bits
            if (bits > 32 || prefix > 30) {
                return "Cannot create $number subnets from /$cidr (smallest usable subnet is /30)."
            }
            prefix
        }

        val count = 1L shl (newCidr - cidr)
        val size = 1L shl (32 - newCidr)

        val result = StringBuilder()
        result.append("Network: ${fmt(base)}/$cidr\n")
        result.append("New prefix: /$newCidr (${fmt(maskOf(newCidr))})\n")
        if (byHosts) {
            result.append("Requested hosts per subnet: $number\n")
        } else {
            result.append("Requested subnets: $number\n")
            if (count > number) result.append("Additional subnets from power-of-two allocation: ${count - number}\n")
        }
        result.append("Subnets created: $count\n")
        result.append("Addresses per subnet: $size\n")
        result.append("Usable hosts per subnet: ${size - 2}\n\n")

        val show = minOf(count, 64L).toInt()

        for (i in 0 until show) {
            result.append(
                subnetBlock(i + 1, base + i * size, newCidr)
            ).append("\n\n")
        }

        if (count > show) {
            result.append("... showing first $show of $count subnets")
        }

        return result.toString().trim()
    }

    fun vlsm(network: String, hostsText: String): String {
        val (ip, cidr) = parseCidr(network)
            ?: return "Invalid network. Example: 192.168.1.0/24"

        if (cidr > 30) {
            return "VLSM requires a network prefix of /30 or larger address space."
        }

        val requirements = mutableListOf<Long>()

        for (token in splitTokens(hostsText)) {
            val hosts = token.toLongOrNull()
                ?: return "Invalid number: $token"

            requirements.add(hosts)
        }

        if (requirements.isEmpty()) {
            return "Enter host requirements, e.g. 100, 50, 25"
        }

        if (requirements.any { it < 1 }) {
            return "Each host count must be 1 or more."
        }

        val base = ip and maskOf(cidr)
        val end = base + (1L shl (32 - cidr))
        val totalAddresses = end - base
        val requiredAddresses = requirements.sumOf { hosts ->
            val bits = hostBitsFor(hosts)
            if (bits > 32) return "ERROR: A subnet request exceeds the maximum IPv4 address space."
            1L shl bits
        }
        if (requiredAddresses > totalAddresses) {
            val availableHosts = (totalAddresses - 2L).coerceAtLeast(0L)
            return "ERROR: Insufficient network space. Requested subnets need $requiredAddresses addresses, but $totalAddresses addresses ($availableHosts usable hosts) are available in this network."
        }

        var pointer = base
        var used = 0L

        val result = StringBuilder()
        result.append("Network: ${fmt(base)}/$cidr\n\n")
        val unallocated = mutableListOf<Long>()
        var allocationIndex = 0

        for (hosts in requirements.sortedDescending()) {
            val bits = hostBitsFor(hosts)
            if (bits > 32) {
                unallocated += hosts
                continue
            }
            val size = 1L shl bits
            if (pointer + size > end) {
                unallocated += hosts
                continue
            }

            allocationIndex++
            result.append("Need $hosts hosts (usable: ${size - 2}; spare: ${size - 2 - hosts})\n")
            result.append(subnetBlock(allocationIndex, pointer, 32 - bits)).append("\n\n")
            pointer += size
            used += size
        }
        if (unallocated.isNotEmpty()) {
            result.append("Does not fit:\n")
            unallocated.forEach { result.append("  $it hosts required\n") }
            result.append("\n")
        }

        val total = end - base
        result.append("Used: $used of $total addresses\n")
        result.append("Free: ${total - used} addresses\n")
        val remaining = freeBlocks(pointer, end - 1)
        if (remaining.isNotEmpty()) {
            result.append("\nFree blocks:\n")
            remaining.forEach { (start, prefix) ->
                val blockSize = 1L shl (32 - prefix)
                result.append("  ${fmt(start)}/$prefix  ($blockSize addresses)\n")
            }
        }

        return result.toString()
    }

    private fun freeBlocks(startInclusive: Long, endInclusive: Long): List<Pair<Long, Int>> {
        if (startInclusive > endInclusive) return emptyList()
        val blocks = mutableListOf<Pair<Long, Int>>()
        var cursor = startInclusive
        while (cursor <= endInclusive) {
            val alignment = if (cursor == 0L) 1L shl 32 else cursor and -cursor
            val remaining = endInclusive - cursor + 1
            val size = minOf(alignment, java.lang.Long.highestOneBit(remaining))
            val prefix = 32 - java.lang.Long.numberOfTrailingZeros(size)
            blocks += cursor to prefix
            cursor += size
        }
        return blocks
    }

    fun summarize(text: String): String {
        val tokens = splitTokens(text).map { token -> if (token.contains("/") || token.contains(" ")) token else token + "/32" }

        if (tokens.isEmpty()) {
            return "Enter networks, one per line. Example: 192.168.0.0/24"
        }

        val networks = mutableListOf<Pair<Long, Int>>()

        for (token in tokens) {
            val (ip, cidr) = parseCidr(token)
                ?: return "Invalid network: $token (use IP/CIDR format)"

            networks.add((ip and maskOf(cidr)) to cidr)
        }

        val low = networks.minOf { it.first }
        val high = networks.maxOf {
            it.first + (1L shl (32 - it.second)) - 1
        }

        var prefix = 32
        while (
            prefix > 0 &&
            (low shr (32 - prefix)) != (high shr (32 - prefix))
        ) {
            prefix--
        }

        val summary = low and maskOf(prefix)
        val covered = 1L shl (32 - prefix)
        val last = summary + covered - 1

        val inputTotal = networks.sumOf { 1L shl (32 - it.second) }
        val intervals = networks.map { (network, cidr) ->
            network to (network + (1L shl (32 - cidr)) - 1L)
        }.sortedBy { it.first }
        var unionStart = intervals.first().first
        var unionEnd = intervals.first().second
        var uniqueAddresses = 0L
        for ((startAddress, endAddress) in intervals.drop(1)) {
            if (startAddress <= unionEnd + 1L) {
                unionEnd = maxOf(unionEnd, endAddress)
            } else {
                uniqueAddresses += unionEnd - unionStart + 1L
                unionStart = startAddress
                unionEnd = endAddress
            }
        }
        uniqueAddresses += unionEnd - unionStart + 1L

        val result = StringBuilder()
        result.append("Summary route: ${fmt(summary)}/$prefix\n")
        result.append("Mask: ${fmt(maskOf(prefix))}\n")
        result.append("Range: ${fmt(summary)} - ${fmt(last)}\n")
        result.append("Summary route capacity: $covered addresses\n")
        result.append("Input networks: ${networks.size}\n")
        result.append("Listed address total (including overlap): $inputTotal\n")
        result.append("Unique addresses in listed networks: $uniqueAddresses\n")
        if (inputTotal > uniqueAddresses) {
            result.append("Overlapping / duplicate addresses: ${inputTotal - uniqueAddresses}\n")
        }
        if (uniqueAddresses < covered) {
            result.append("Note: summary also includes ${covered - uniqueAddresses} addresses outside the listed networks.\n")
        } else {
            result.append("Summary exactly covers the listed address ranges.\n")
        }

        result.append("\nBinary:\n")

        for ((network, cidr) in networks) {
            result.append("${bin(network)}  /$cidr\n")
        }

        result.append("${bin(summary)}  /$prefix  (summary)")

        return result.toString()
    }
}
