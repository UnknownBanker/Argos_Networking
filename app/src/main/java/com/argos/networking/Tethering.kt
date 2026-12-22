
package com.argos.networking

import android.content.Context
import java.net.Inet4Address
import java.net.NetworkInterface

data class TetherIface(
    val kind: String,
    val name: String,
    val ip: Long,
    val prefix: Int
)

object Tethering {

    private fun kindOf(name: String): String? {
        val s = name.lowercase()

        return when {
            s.startsWith("rndis") ||
                s.startsWith("usb") ||
                s.startsWith("ncm") -> "USB tethering"

            s.startsWith("bt-pan") ||
                s.startsWith("bnep") -> "Bluetooth tethering"

            s.startsWith("ap") ||
                s.startsWith("swlan") ||
                s.startsWith("softap") -> "Wi-Fi hotspot"

            // wlan1 and higher may be a separate hotspot interface.
            // wlan0 is commonly the normal Wi-Fi client interface.
            s.matches(Regex("wlan[1-9][0-9]*")) -> "Wi-Fi hotspot"

            else -> null
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun detect(ctx: Context): List<TetherIface> {
        val result = LinkedHashMap<String, TetherIface>()

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
                ?: return emptyList()

            while (interfaces.hasMoreElements()) {
                val ni = interfaces.nextElement()

                try {
                    if (!ni.isUp || ni.isLoopback) continue

                    val kind = kindOf(ni.name) ?: continue

                    for (address in ni.interfaceAddresses) {
                        val inet = address.address as? Inet4Address
                            ?: continue

                        if (inet.isAnyLocalAddress ||
                            inet.isLoopbackAddress ||
                            inet.isMulticastAddress ||
                            inet.isLinkLocalAddress
                        ) continue

                        val prefix = address.networkPrefixLength.toInt()
                        if (prefix !in 0..32) continue

                        val ip = NetLogic.parseIp(
                            inet.hostAddress ?: continue
                        ) ?: continue

                        val key = "${ni.name}:$ip"

                        result[key] = TetherIface(
                            kind = kind,
                            name = ni.name,
                            ip = ip,
                            prefix = prefix
                        )
                    }
                } catch (_: Exception) {
                    // Ignore interfaces that cannot be inspected.
                }
            }
        } catch (_: Exception) {
            return result.values.toList()
        }

        return result.values.toList()
    }
}
