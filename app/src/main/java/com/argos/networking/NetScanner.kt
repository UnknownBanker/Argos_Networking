package com.argos.networking

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.ConnectException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

data class LocalNet(
    val type: String,
    val ip: Long,
    val prefix: Int,
    val gateway: Long?,
    val dns: List<String>,
    val ifaceName: String,
    val linkSpeedMbps: Int?,
    val frequencyMhz: Int?,
    val rssi: Int?,
    val ssid: String? = null,
    val bssid: String? = null
)

data class Device(
    val ip: Long,
    val hostname: String?,
    val mac: String?,
    val brand: String?,
    val model: String?,
    val type: String,
    val openPorts: List<Int>,
    val isGateway: Boolean,
    val isSelf: Boolean,
    val macReason: String? = null,
    // These describe the scanned Wi-Fi network/AP, not a per-client radio association.
    val wifiChannel: Int? = null,
    val frequencyBand: String? = null
)

object NetScanner {

    // Bound active host probes to avoid creating hundreds of simultaneous sockets.
    private const val MAX_CONCURRENT_HOSTS = 16

    fun hasLocalNetworkPermission(ctx: Context): Boolean {
        return Build.VERSION.SDK_INT < 37 ||
            ctx.checkSelfPermission("android.permission.ACCESS_LOCAL_NETWORK") ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private val PORTS = listOf(
        22, 53, 80, 139, 443, 445, 515, 554, 631,
        3389, 5000, 7000, 8008, 8009, 8060, 8080,
        9100, 62078
    )

    private val LIVE_PORTS = listOf(
        80, 443, 445, 22, 62078, 53
    )

    private val QUICK_PORTS = listOf(22, 80, 443, 445, 554, 8080, 9100)

    @Volatile
    private var ouiMap: Map<String, String>? = null

    private fun cleanWifiValue(value: String?): String? {
        if (value.isNullOrBlank()) return null

        val cleaned = value.removeSurrounding("\"").trim()

        return if (
            cleaned.isBlank() ||
            cleaned.equals("<unknown ssid>", true) ||
            cleaned == "02:00:00:00:00:00"
        ) {
            null
        } else {
            cleaned
        }
    }


    fun getLocalNet(ctx: Context): LocalNet? {

        val cm = ctx.getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

        @Suppress("DEPRECATION")
        val all = cm.allNetworks.toList()

        // Prefer a usable Wi-Fi/Ethernet link for LAN discovery, while retaining
        // the active network as the preferred candidate within each transport.
        val active = cm.activeNetwork

        // Inspect every currently available network. The default route may be
        // a VPN or mobile connection while Wi-Fi/Ethernet is also connected.
        // Keep the active network first within each transport priority, but
        // prefer a usable LAN link over cellular for device discovery.
        val candidates = (listOfNotNull(active) + all).distinct()
        val ordered = candidates.sortedBy { network ->
            val caps = cm.getNetworkCapabilities(network)
            when {
                caps == null -> 3
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> 4
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> if (network == active) 0 else 1
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> if (network == active) 0 else 1
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> if (network == active) 2 else 3
                else -> 5
            }
        }

        for (net in ordered) {

            val caps = cm.getNetworkCapabilities(net) ?: continue

            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                continue
            }

            val isWifi = caps.hasTransport(
                NetworkCapabilities.TRANSPORT_WIFI
            )

            val isEth = caps.hasTransport(
                NetworkCapabilities.TRANSPORT_ETHERNET
            )
            val isCellular = caps.hasTransport(
                NetworkCapabilities.TRANSPORT_CELLULAR
            )

            // Include mobile data as a valid active network for the overview.
            if (!isWifi && !isEth && !isCellular) continue

            val lp = cm.getLinkProperties(net) ?: continue

            val la = lp.linkAddresses.firstOrNull {
                it.address is Inet4Address
            } ?: continue

            val ip = NetLogic.parseIp(
                la.address.hostAddress ?: continue
            ) ?: continue

            val gw = lp.routes
                .firstOrNull {
                    it.isDefaultRoute && it.gateway is Inet4Address
                }
                ?.gateway
                ?.hostAddress
                ?.let { NetLogic.parseIp(it) }

            var speed: Int? = null
            var freq: Int? = null
            var rssi: Int? = null
            var ssid: String? = null
            var bssid: String? = null

            if (isWifi) {
                try {

                    val wm = ctx.applicationContext.getSystemService(
                        Context.WIFI_SERVICE
                    ) as WifiManager

                    @Suppress("DEPRECATION")
                    val legacyInfo: WifiInfo? = try {
                        wm.connectionInfo
                    } catch (_: Exception) {
                        null
                    }

                    val transportInfo: WifiInfo? =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            try {
                                caps.transportInfo as? WifiInfo
                            } catch (_: Exception) {
                                null
                            }
                        } else {
                            null
                        }

                    val info = legacyInfo ?: transportInfo

                    info?.let {

                        if (it.linkSpeed > 0) {
                            speed = it.linkSpeed
                        }

                        if (it.frequency > 0) {
                            freq = it.frequency
                        }

                        if (it.rssi in -127..0) {
                            rssi = it.rssi
                        }
                    }

                    ssid = cleanWifiValue(
                        legacyInfo?.ssid
                    ) ?: cleanWifiValue(
                        transportInfo?.ssid
                    )

                    bssid = cleanWifiValue(
                        legacyInfo?.bssid
                    ) ?: cleanWifiValue(
                        transportInfo?.bssid
                    )

                    if (speed == null && transportInfo != null &&
                        transportInfo.linkSpeed > 0
                    ) {
                        speed = transportInfo.linkSpeed
                    }

                    if (freq == null && transportInfo != null &&
                        transportInfo.frequency > 0
                    ) {
                        freq = transportInfo.frequency
                    }

                    if (rssi == null && transportInfo != null &&
                        transportInfo.rssi in -127..0
                    ) {
                        rssi = transportInfo.rssi
                    }

                } catch (_: Exception) {
                }

            } else {
                try {
                    val v = File(
                        "/sys/class/net/${lp.interfaceName}/speed"
                    ).readText().trim().toIntOrNull()

                    if (v != null && v > 0) {
                        speed = v
                    }
                } catch (_: Exception) {
                }
            }

            return LocalNet(
                when { isWifi -> "Wi-Fi"; isEth -> "Ethernet (wired)"; else -> "Mobile Data" },
                ip,
                la.prefixLength,
                gw,
                lp.dnsServers.mapNotNull { it.hostAddress },
                lp.interfaceName ?: "",
                speed,
                freq,
                rssi,
                ssid,
                bssid
            )
        }

        return null
    }

    fun brandForMac(
        ctx: Context,
        mac: String?
    ): String? = ScannerLogic.brandOf(ScannerLogic.validMac(mac), loadOui(ctx))

    fun describe(n: LocalNet): String {

        val sb = StringBuilder()

        sb.append("Connection: ${n.type}\n")
        sb.append("Interface: ${n.ifaceName}\n")

        if (n.type == "Wi-Fi") {

            sb.append(
                "SSID: ${n.ssid ?: "Unavailable / Hidden by Android"}\n"
            )

            sb.append(
                "BSSID: ${n.bssid ?: "Unavailable / Hidden by Android"}\n"
            )
        }

        sb.append(
            "Gateway: ${n.gateway?.let {
                NetLogic.fmt(it)
            } ?: "Unknown"}\n"
        )

        sb.append(
            "DNS: ${
                if (n.dns.isEmpty()) "Unknown"
                else n.dns.joinToString(", ")
            }\n"
        )

        if (n.linkSpeedMbps != null) {

            val f = n.frequencyMhz ?: 0

            val band = when {
                f >= 5925 -> "6 GHz"
                f >= 4900 -> "5 GHz"
                f > 0 -> "2.4 GHz"
                else -> ""
            }

            val label = if (n.type == "Wi-Fi") {
                "Wi-Fi link speed (this device only)"
            } else {
                "Ethernet link speed"
            }

            sb.append(
                "$label: ${n.linkSpeedMbps} Mbps $band\n"
            )

            n.frequencyMhz?.let {
                sb.append("Frequency: $it MHz\n")
            }

            n.rssi?.let {
                sb.append("Signal: $it dBm\n")
            }

        } else {
            sb.append("Link speed: not available\n")

            n.frequencyMhz?.let {
                sb.append("Frequency: $it MHz\n")
            }

            n.rssi?.let {
                sb.append("Signal: $it dBm\n")
            }
        }

        sb.append("\n")

        sb.append(
            NetLogic.subnetInfo(
                "${NetLogic.fmt(n.ip)}/${n.prefix}"
            )
        )

        return sb.toString()
    }

    private fun loadOui(ctx: Context): Map<String, String> {
        ouiMap?.let { return it }

        val m = HashMap<String, String>(60000)
        // Keep a small fallback in case an asset is missing or unreadable.
        // Bundled IEEE MA-L/MA-M/MA-S prefix data overrides this fallback.
        val commonOui = mapOf(
        "000393" to "Apple", "000A95" to "Apple", "000D93" to "Apple",
        "001B63" to "Apple", "001CB3" to "Apple", "001EC2" to "Apple",
        "001F5B" to "Apple", "0021E9" to "Apple", "002241" to "Apple",
        "002312" to "Apple", "002500" to "Apple", "002608" to "Apple",
        "0012FB" to "Samsung", "001599" to "Samsung", "001632" to "Samsung",
        "0017C9" to "Samsung", "001D25" to "Samsung", "001E7D" to "Samsung",
        "002119" to "Samsung", "002339" to "Samsung", "002637" to "Samsung",
        "001882" to "Huawei", "001E10" to "Huawei", "00259E" to "Huawei",
        "3C5AB4" to "Google", "F4F5D8" to "Google", "546009" to "Google",
        "50C7BF" to "TP-Link", "60E327" to "TP-Link", "14CC20" to "TP-Link",
        "640980" to "Xiaomi", "7811DC" to "Xiaomi", "286C07" to "Xiaomi",
        "001B21" to "Intel", "001F3B" to "Intel", "3C970E" to "Intel",
        "001422" to "Dell", "002170" to "Dell",
        "001A4B" to "HP", "00215A" to "HP",
        "B827EB" to "Raspberry Pi", "DCA632" to "Raspberry Pi",
        "001B54" to "Cisco"
        )
        m.putAll(commonOui)
        
        try {
            listOf("oui-1.tsv", "oui-2.tsv").forEach { assetName ->
                ctx.assets.open(assetName).bufferedReader().useLines { lines ->
                    lines.forEach lineLoop@{ line ->
                        val separator = line.indexOf('\t')
                        if (separator <= 0 || separator >= line.lastIndex) return@lineLoop
                        val prefix = line.substring(0, separator)
                        val vendor = line.substring(separator + 1).trim()
                        if ((prefix.length == 6 || prefix.length == 7 || prefix.length == 9) &&
                            prefix.all { it in '0'..'9' || it in 'A'..'F' } &&
                            vendor.isNotBlank()
                        ) {
                            m[prefix] = vendor
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // The small built-in fallback remains available if bundled data cannot be read.
        }

        ouiMap = m
        return m
    }

    private fun readArp(interfaceName: String): Map<Long, String> {
        val entries = HashMap<Long, String>()

        // Android may expose the neighbour table through iproute2 even when
        // /proc/net/arp is restricted or incomplete for application processes.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && interfaceName.matches(Regex("[A-Za-z0-9_.:-]+"))) {
            try {
                val process = ProcessBuilder(
                    "/system/bin/ip", "neigh", "show", "dev", interfaceName
                ).redirectErrorStream(true).start()
                if (process.waitFor(1, java.util.concurrent.TimeUnit.SECONDS)) {
                    val lines = process.inputStream.bufferedReader().use { it.readLines() }
                    lines.forEach { line ->
                        val parts = line.trim().split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            val ip = NetLogic.parseIp(parts[0])
                            val lladdrIndex = parts.indexOf("lladdr")
                            val mac = if (lladdrIndex >= 0) {
                                ScannerLogic.validMac(parts.getOrNull(lladdrIndex + 1))
                            } else null
                            val failed = parts.any {
                                it.equals("FAILED", true) || it.equals("INCOMPLETE", true)
                            }
                            if (ip != null && mac != null && !failed) entries[ip] = mac
                        }
                    }
                } else {
                    process.destroyForcibly()
                }
            } catch (_: Exception) {
                // Fall back to procfs below.
            }
        }

        if (entries.isNotEmpty()) return entries

        try {
            for (line in File("/proc/net/arp").readLines().drop(1)) {
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size >= 6) {
                    val ip = NetLogic.parseIp(parts[0])
                    val mac = ScannerLogic.validMac(parts[3])
                    val flags = parts[2].removePrefix("0x").toIntOrNull(16) ?: 0
                    if (ip != null && mac != null && (flags and 0x2) != 0) {
                        entries[ip] = mac
                    }
                }
            }
        } catch (_: Exception) {
        }

        return entries
    }


    private suspend fun warmNeighbourCache(net: LocalNet, addresses: List<Long>) = coroutineScope {
        val workerCount = minOf(MAX_CONCURRENT_HOSTS, addresses.size)
        val nextAddress = AtomicInteger(0)
        val workers = List(workerCount) {
            async(Dispatchers.IO) {
                val source = try {
                    InetAddress.getByName(NetLogic.fmt(net.ip))
                } catch (_: Exception) {
                    return@async
                }
                val socket = try {
                    DatagramSocket(null)
                } catch (_: Exception) {
                    return@async
                }
                socket.use {
                    try {
                        it.bind(InetSocketAddress(source, 0))
                    } catch (_: Exception) {
                        return@use
                    }
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val index = nextAddress.getAndIncrement()
                        if (index >= addresses.size) break
                        val target = try {
                            InetAddress.getByName(NetLogic.fmt(addresses[index]))
                        } catch (_: Exception) {
                            continue
                        }
                        try {
                            it.send(DatagramPacket(byteArrayOf(0), 1, target, 9))
                        } catch (_: Exception) {
                            // A failed UDP probe must not prevent the TCP/SSDP scan.
                        }
                    }
                }
            }
        }
        workers.awaitAll()
    }

    // 0 = no response, 1 = refused (host is alive), 2 = open
    private fun probe(
        ip: String,
        port: Int,
        timeoutMs: Int
    ): Int {

        return try {

            Socket().use { s ->
                s.connect(
                    InetSocketAddress(ip, port),
                    timeoutMs
                )
            }

            2

        } catch (e: ConnectException) {

            if (
                e.message?.contains(
                    "refused",
                    ignoreCase = true
                ) == true
            ) {
                1
            } else {
                0
            }

        } catch (_: Exception) {
            0
        }
    }

    private suspend fun resolveName(ip: String): String? {

        return withTimeoutOrNull(700) {

            withContext(Dispatchers.IO) {

                try {
                    val n = InetAddress.getByName(ip).canonicalHostName

                    if (n == ip) null else n

                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    private class Hit(
        val addr: Long,
        val ports: List<Int>,
        val host: String?,
        val nbMac: String?
    )

    private suspend fun probeHost(addr: Long, detailed: Boolean): Hit? =
        kotlinx.coroutines.supervisorScope {
            val ip = NetLogic.fmt(addr)
            val alive = kotlinx.coroutines.CompletableDeferred<Boolean>()
            val remaining = AtomicInteger(LIVE_PORTS.size + 2)
            val discoveryJobs = ArrayList<kotlinx.coroutines.Job>()

            fun report(result: Boolean) {
                if (result) alive.complete(true)
                if (remaining.decrementAndGet() == 0) alive.complete(false)
            }

            discoveryJobs += async(Dispatchers.IO) {
                try {
                    report(runCatching {
                        InetAddress.getByName(ip).isReachable(300)
                    }.getOrDefault(false))
                } catch (e: CancellationException) {
                    throw e
                }
            }

            LIVE_PORTS.forEach { port ->
                discoveryJobs += async(Dispatchers.IO) {
                    try {
                        report(runCatching { probe(ip, port, 300) }.getOrDefault(0) > 0)
                    } catch (e: CancellationException) {
                        throw e
                    }
                }
            }

            val nbJob = async(Dispatchers.IO) {
                try {
                    val result = NetBios.query(ip)
                    report(result != null)
                    result
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    report(false)
                    null
                }
            }
            discoveryJobs += nbJob

            if (!alive.await()) return@supervisorScope null

            // Detailed scans retain all discovery results; quick scans stop
            // waiting on redundant liveness probes as soon as one succeeds.
            val nbRes = if (detailed) {
                discoveryJobs.forEach { it.join() }
                nbJob.await()
            } else {
                discoveryJobs.filter { it !== nbJob }.forEach { it.cancel() }
                if (nbJob.isCompleted) runCatching { nbJob.await() }.getOrNull()
                else {
                    nbJob.cancel()
                    null
                }
            }

            val portsToCheck = if (detailed) PORTS else QUICK_PORTS
            val open = portsToCheck.map { port ->
                async(Dispatchers.IO) {
                    if (probe(ip, port, 400) == 2) port else -1
                }
            }.awaitAll().filter { it > 0 }

            val dns = resolveName(ip)
            Hit(
                addr,
                open,
                dns ?: nbRes?.first,
                ScannerLogic.validMac(nbRes?.second)
            )
        }

    suspend fun scan(
        ctx: Context,
        net: LocalNet,
        detailed: Boolean = false,
        onProgress: (Int, Int) -> Unit
    ): List<Device> = coroutineScope {

        // Defense in depth: this scanner only discovers devices on local LAN links.
        if (!ScannerLogic.supportsLanDiscovery(net.type)) {
            return@coroutineScope emptyList()
        }

        if (net.prefix > 30 || net.prefix < 0) {
            return@coroutineScope emptyList()
        }

        var netAddr = net.ip and NetLogic.maskOf(net.prefix)
        var size = 1L shl (32 - net.prefix)

        if (size > 1024) {
            netAddr = net.ip and NetLogic.maskOf(24)
            size = 256
        }

        val first = netAddr + 1
        val last = netAddr + size - 2

        if (last < first) {
            return@coroutineScope emptyList()
        }

        val addresses = (first..last)
            .filter { it != net.ip }

        val total = addresses.size

        if (total == 0) {
            return@coroutineScope emptyList()
        }

        // Prime the neighbour table, then capture it before active host probes.
        // ARP discovery is an independent signal: hosts with no scanned TCP ports
        // must still be included in the final device list.
        warmNeighbourCache(net, addresses)
        val arpBeforeScan = withContext(Dispatchers.IO) {
            readArp(net.ifaceName)
        }

        val done = AtomicInteger(0)
        val nextAddress = AtomicInteger(0)

        val oui = withContext(Dispatchers.IO) {
            loadOui(ctx)
        }
        val scannedWifiChannel = if (net.type == "Wi-Fi") ScannerLogic.channelForFrequency(net.frequencyMhz) else null
        val scannedFrequencyBand = if (net.type == "Wi-Fi") ScannerLogic.bandForFrequency(net.frequencyMhz) else null

        val ssdpJob = async(Dispatchers.IO) {
            Ssdp.discover(net.ip, first, last)
        }

        // A fixed worker pool keeps both coroutine and socket usage predictable.
        // Cancellation is checked between hosts and still propagates into probeHost.
        val workerCount = minOf(MAX_CONCURRENT_HOSTS, addresses.size)
        val hits = List(workerCount) {
            async(Dispatchers.IO) {
                val workerHits = ArrayList<Hit>()
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val index = nextAddress.getAndIncrement()
                    if (index >= addresses.size) break

                    val result = probeHost(addresses[index], detailed)
                    onProgress(done.incrementAndGet(), total)
                    if (result != null) workerHits.add(result)
                }
                workerHits
            }
        }.awaitAll().flatten()

        val upnp: Map<Long, SsdpInfo> = try {

            ssdpJob.await()

        } catch (e: CancellationException) {
            throw e

        } catch (_: Exception) {
            emptyMap()
        }

        val arpAfterScan = withContext(Dispatchers.IO) {
            readArp(net.ifaceName)
        }
        val arp = HashMap<Long, String>().apply {
            putAll(arpBeforeScan)
            putAll(arpAfterScan)
        }

        val hitAddresses = hits.map { it.addr }.toHashSet()

        val extraAddrs = (arp.keys + upnp.keys)
            .filter {
                it in first..last &&
                it != net.ip &&
                it !in hitAddresses
            }
            .distinct()

        val extraIndex = AtomicInteger(0)
        val extraWorkerCount = minOf(MAX_CONCURRENT_HOSTS, extraAddrs.size)
        val extras = List(extraWorkerCount) {
            async(Dispatchers.IO) {
                val workerExtras = ArrayList<Hit>()
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val index = extraIndex.getAndIncrement()
                    if (index >= extraAddrs.size) break
                    val address = extraAddrs[index]
                    workerExtras.add(
                        Hit(
                            address,
                            emptyList(),
                            resolveName(NetLogic.fmt(address)),
                            null
                        )
                    )
                }
                workerExtras
            }
        }.awaitAll().flatten()

        val list = ArrayList<Device>()

        list.add(
            Device(
                ip = net.ip,
                hostname = null,
                mac = null,
                brand = Build.MANUFACTURER,
                model = Build.MODEL,
                type = "This device",
                openPorts = emptyList(),
                isGateway = false,
                isSelf = true,
                macReason = "This device's LAN MAC is not collected by this scanner.",
                wifiChannel = scannedWifiChannel,
                frequencyBand = scannedFrequencyBand
            )
        )

        for (h in hits + extras) {

            val u = upnp[h.addr]

            // Prefer valid ARP MAC; use NetBIOS only as fallback.
            val arpMac = ScannerLogic.validMac(arp[h.addr])
            val netBiosMac = ScannerLogic.validMac(h.nbMac)

            val mac = arpMac ?: netBiosMac

            val macReason = if (mac == null) {
                "No valid MAC address found in the ARP table or NetBIOS response."
            } else {
                null
            }

            val isGw = net.gateway == h.addr
            val host = h.host ?: u?.friendly

            val fromMac = ScannerLogic.brandOf(mac, oui)
            val um = u?.manufacturer

            val brand = if (
                um != null &&
                (fromMac == null || fromMac.startsWith("Private"))
            ) {
                um
            } else {
                fromMac
            }

            list.add(
                Device(
                    ip = h.addr,
                    hostname = host,
                    mac = mac,
                    brand = brand,
                    model = u?.model,
                    type = ScannerLogic.guessType(
                        h.ports,
                        host,
                        isGw,
                        false,
                        u?.deviceType,
                        um,
                        u?.model
                    ),
                    openPorts = h.ports,
                    isGateway = isGw,
                    isSelf = false,
                    macReason = macReason,
                    wifiChannel = scannedWifiChannel,
                    frequencyBand = scannedFrequencyBand
                )
            )
        }

        list.sortedBy { it.ip }
    }
}
