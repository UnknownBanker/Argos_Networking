package com.argos.networking

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class SsdpInfo(
    val friendly: String?,
    val manufacturer: String?,
    val model: String?,
    val deviceType: String?,
    val server: String?
)

object Ssdp {

    private const val DISCOVERY_TIMEOUT = 2500L
    private const val DESCRIPTION_TIMEOUT = 3500L
    private const val SOCKET_TIMEOUT = 400
    private const val MAX_RESPONSE_SIZE = 60000
    private const val MAX_PARALLEL_FETCHES = 8

    private val MSG = (
        "M-SEARCH * HTTP/1.1\r\n" +
            "HOST: 239.255.255.250:1900\r\n" +
            "MAN: \"ssdp:discover\"\r\n" +
            "MX: 1\r\n" +
            "ST: ssdp:all\r\n\r\n"
        ).toByteArray()

    private suspend fun collect(
        localIp: Long,
        first: Long,
        last: Long
    ): Pair<Map<Long, String>, Map<Long, String>> {

        val locations = ConcurrentHashMap<Long, String>()
        val servers = ConcurrentHashMap<Long, String>()

        if (first > last || first < 0 || last > 0xFFFFFFFFL) {
            return Pair(locations, servers)
        }

        return withContext(Dispatchers.IO) {
            try {
                val localAddress =
                    InetAddress.getByName(NetLogic.fmt(localIp))

                DatagramSocket(
                    InetSocketAddress(localAddress, 0)
                ).use { socket ->

                    socket.soTimeout = SOCKET_TIMEOUT

                    for (a in first..last) {
                        currentCoroutineContext().ensureActive()

                        if (a == localIp) continue

                        try {
                            val target = InetAddress.getByName(
                                NetLogic.fmt(a)
                            )

                            socket.send(
                                DatagramPacket(
                                    MSG,
                                    MSG.size,
                                    target,
                                    1900
                                )
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Continue with the next host.
                        }
                    }

                    currentCoroutineContext().ensureActive()

                    try {
                        socket.send(
                            DatagramPacket(
                                MSG,
                                MSG.size,
                                InetAddress.getByName("239.255.255.250"),
                                1900
                            )
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Multicast may not be available.
                    }

                    val end = System.currentTimeMillis() +
                        DISCOVERY_TIMEOUT

                    val buffer = ByteArray(2048)

                    while (System.currentTimeMillis() < end) {
                        currentCoroutineContext().ensureActive()

                        try {
                            val packet = DatagramPacket(
                                buffer,
                                buffer.size
                            )

                            socket.receive(packet)

                            val from = NetLogic.parseIp(
                                packet.address.hostAddress ?: continue
                            ) ?: continue

                            val response = String(
                                packet.data,
                                0,
                                packet.length,
                                Charsets.UTF_8
                            )

                            for (line in response.split("\r\n")) {
                                val index = line.indexOf(':')
                                if (index <= 0) continue

                                val key = line.substring(
                                    0,
                                    index
                                ).trim().uppercase()

                                val value = line.substring(
                                    index + 1
                                ).trim()

                                if (value.isEmpty()) continue

                                when (key) {
                                    "LOCATION" -> locations.putIfAbsent(
                                        from,
                                        value
                                    )

                                    "SERVER" -> servers[from] = value
                                }
                            }

                        } catch (e: SocketTimeoutException) {
                            // Check timeout and cancellation again.
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Return collected results.
            }

            Pair(locations, servers)
        }
    }

    private fun decodeXml(value: String): String {
        return value
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .trim()
            .ifEmpty { null } ?: ""
    }

    private fun tag(x: String, t: String): String? {
        val regex = Regex(
            "<$t(?:\\s[^>]*)?>(.*?)</$t\\s*>",
            setOf(
                RegexOption.IGNORE_CASE,
                RegexOption.DOT_MATCHES_ALL
            )
        )

        return regex.find(x)
            ?.groupValues
            ?.get(1)
            ?.let { decodeXml(it) }
            ?.ifEmpty { null }
    }

    private suspend fun fetchDesc(loc: String, expectedIp: Long): SsdpInfo? {
        return withTimeoutOrNull(DESCRIPTION_TIMEOUT) {
            withContext(Dispatchers.IO) {
            try {
                val url = URL(loc)

                if (!url.protocol.equals("http", ignoreCase = true)) {
                    return@withContext null
                }

                if (url.host.isBlank() || url.userInfo != null) {
                    return@withContext null
                }

                val port = if (url.port > 0) url.port else 80

                if (port !in 1..65535) {
                    return@withContext null
                }

                // SSDP LOCATION must resolve back to the device that sent it.
                // Connect to the validated address to avoid a second DNS lookup.
                val expectedAddress = InetAddress.getByName(
                    NetLogic.fmt(expectedIp)
                )
                val locationAddresses = InetAddress.getAllByName(url.host)
                val validatedAddress = locationAddresses.firstOrNull {
                    it.address.contentEquals(expectedAddress.address)
                } ?: return@withContext null

                Socket().use { socket ->

                    socket.connect(
                        InetSocketAddress(validatedAddress, port),
                        1200
                    )

                    socket.soTimeout = 1500

                    val path = if (url.file.isNullOrEmpty()) {
                        "/"
                    } else {
                        url.file
                    }

                    val request = (
                        "GET $path HTTP/1.1\r\n" +
                            "Host: ${url.host}:$port\r\n" +
                            "Connection: close\r\n\r\n"
                        )

                    socket.getOutputStream().use { output ->
                        output.write(request.toByteArray(Charsets.UTF_8))
                        output.flush()
                    }

                    val response = StringBuilder()
                    val buffer = ByteArray(4096)
                    val input = socket.getInputStream()

                    var totalBytes = 0

                    while (totalBytes < MAX_RESPONSE_SIZE) {
                        currentCoroutineContext().ensureActive()

                        val remaining = MAX_RESPONSE_SIZE - totalBytes
                        val count = input.read(
                            buffer,
                            0,
                            minOf(buffer.size, remaining)
                        )

                        if (count <= 0) break

                        response.append(
                            String(
                                buffer,
                                0,
                                count,
                                Charsets.UTF_8
                            )
                        )

                        totalBytes += count
                    }

                    val xml = response.toString()

                    val model = tag(xml, "modelName")
                        ?: tag(xml, "modelDescription")
                        ?: tag(xml, "modelNumber")

                    SsdpInfo(
                        friendly = tag(xml, "friendlyName"),
                        manufacturer = tag(xml, "manufacturer"),
                        model = model,
                        deviceType = tag(xml, "deviceType"),
                        server = null
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (_: SocketTimeoutException) {
                null
            } catch (_: Exception) {
                null
            }
            }
        }
    }

    suspend fun discover(
        localIp: Long,
        first: Long,
        last: Long
    ): Map<Long, SsdpInfo> = coroutineScope {

        val (locations, servers) = collect(
            localIp,
            first,
            last
        )

        val out = HashMap<Long, SsdpInfo>()

        val semaphore = Semaphore(MAX_PARALLEL_FETCHES)

        val jobs = locations.entries.map { entry ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    entry.key to fetchDesc(entry.value, entry.key)
                }
            }
        }

        for ((ip, description) in jobs.awaitAll()) {
            out[ip] = (
                description ?: SsdpInfo(
                    null,
                    null,
                    null,
                    null,
                    null
                )
            ).copy(
                server = servers[ip]
            )
        }

        for ((ip, server) in servers) {
            if (!out.containsKey(ip)) {
                out[ip] = SsdpInfo(
                    null,
                    null,
                    null,
                    null,
                    server
                )
            }
        }

        out
    }
}
