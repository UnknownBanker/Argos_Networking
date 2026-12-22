package com.argos.networking

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.net.Inet4Address
import java.net.Inet6Address
import java.util.concurrent.Executor

object MobileInfo {

    @Volatile
    private var displayInfo: TelephonyDisplayInfo? = null

    @Volatile
    private var callbackRegistered = false

    private var displayCallback: TelephonyCallback? = null

    fun hasPhonePerm(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

    private fun registerDisplayCallback(
        ctx: Context,
        tm: TelephonyManager
    ) {
        if (Build.VERSION.SDK_INT < 31 || !hasPhonePerm(ctx)) return

        synchronized(this) {
            if (callbackRegistered) return

            try {
                val callback = object : TelephonyCallback(),
                    TelephonyCallback.DisplayInfoListener {

                    override fun onDisplayInfoChanged(
                        info: TelephonyDisplayInfo
                    ) {
                        displayInfo = info
                    }
                }

                val executor: Executor = ContextCompat.getMainExecutor(ctx)

                tm.registerTelephonyCallback(executor, callback)

                displayCallback = callback
                callbackRegistered = true

            } catch (_: Exception) {
                callbackRegistered = false
            }
        }
    }

    fun unregisterDisplayCallback(ctx: Context) {
        if (Build.VERSION.SDK_INT < 31) return

        synchronized(this) {
            val callback = displayCallback ?: return
            try {
                val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                tm?.unregisterTelephonyCallback(callback)
            } catch (_: Exception) {
                // Activity teardown must not fail if telephony is unavailable.
            } finally {
                displayCallback = null
                displayInfo = null
                callbackRegistered = false
            }
        }
    }

    private fun typeName(
        type: Int,
        info: TelephonyDisplayInfo?
    ): String {

        if (Build.VERSION.SDK_INT >= 31 && info != null) {
            when (info.overrideNetworkType) {
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA ->
                    return "5G (NR NSA)"

                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED ->
                    return "5G Advanced"

                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO ->
                    return "4G Advanced Pro"

                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA ->
                    return "4G (LTE Carrier Aggregation)"

                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE -> Unit

            }
        }

        return when (type) {
            TelephonyManager.NETWORK_TYPE_LTE ->
                "4G (LTE)"

            TelephonyManager.NETWORK_TYPE_NR ->
                "5G (NR)"

            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSPAP,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_EHRPD,
            TelephonyManager.NETWORK_TYPE_TD_SCDMA ->
                "3G"

            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_EDGE,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_IDEN,
            TelephonyManager.NETWORK_TYPE_GSM ->
                "2G"

            TelephonyManager.NETWORK_TYPE_IWLAN ->
                "Wi-Fi calling (IWLAN)"

            TelephonyManager.NETWORK_TYPE_UNKNOWN ->
                "Unknown / not connected"

            else -> "Other ($type)"
        }
    }

    fun describe(ctx: Context): String {

        if (!ctx.packageManager.hasSystemFeature(
                PackageManager.FEATURE_TELEPHONY
            )
        ) {
            return "This device has no mobile network hardware."
        }

        val sb = StringBuilder()

        try {
            val tm = ctx.getSystemService(
                Context.TELEPHONY_SERVICE
            ) as? TelephonyManager

            if (tm == null) {
                sb.append("Mobile network information unavailable.\n")
            } else {

                if (hasPhonePerm(ctx)) {
                    registerDisplayCallback(ctx, tm)
                }

                try {
                    val operator = tm.networkOperatorName
                    sb.append(
                        "Operator: ${operator.ifBlank { "Unknown" }}\n"
                    )
                } catch (_: SecurityException) {
                    sb.append("Operator: Permission needed\n")
                }

                try {
                    val sim = tm.simOperatorName
                    sb.append(
                        "SIM: ${sim.ifBlank { "Unknown" }}\n"
                    )
                } catch (_: SecurityException) {
                    sb.append("SIM: Permission needed\n")
                }

                try {
                    val country = tm.networkCountryIso
                    if (!country.isNullOrBlank()) {
                        sb.append("Country: ${country.uppercase()}\n")
                    }
                } catch (_: SecurityException) {
                }

                try {
                    sb.append(
                        "Roaming: ${if (tm.isNetworkRoaming) "Yes" else "No"}\n"
                    )
                } catch (_: SecurityException) {
                    sb.append("Roaming: Unknown\n")
                }

                if (hasPhonePerm(ctx)) {
                    try {
                        val networkType = tm.dataNetworkType

                        sb.append(
                            "Network type: ${
                                typeName(networkType, displayInfo)
                            }\n"
                        )

                        if (Build.VERSION.SDK_INT >= 28) {
                            tm.signalStrength?.let {
                                sb.append(
                                    "Signal level: ${it.level} / 4\n"
                                )
                            }
                        }

                    } catch (_: SecurityException) {
                        sb.append("Network type: permission needed\n")
                    } catch (_: Exception) {
                        sb.append("Network type: unavailable\n")
                    }
                } else {
                    sb.append("Network type: permission needed\n")
                }
            }

        } catch (_: Exception) {
            sb.append("Mobile information unavailable.\n")
        }

        val cm = ctx.getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as? ConnectivityManager

        if (cm == null) {
            sb.append("Mobile data: Information unavailable")
            return sb.toString().trim()
        }

        try {
            val network = cm.activeNetwork

            if (network == null) {
                sb.append("Mobile data: No active network")
                return sb.toString().trim()
            }

            val caps = cm.getNetworkCapabilities(network)

            if (caps == null) {
                sb.append("Mobile data: Network information unavailable")
                return sb.toString().trim()
            }

            if (!caps.hasTransport(
                    NetworkCapabilities.TRANSPORT_CELLULAR
                )
            ) {
                val activeType = when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                        "Wi-Fi"

                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ->
                        "Ethernet"

                    else -> "Another network"
                }

                sb.append(
                    "Mobile data: Not the active network ($activeType is active)"
                )

                return sb.toString().trim()
            }

            sb.append("Mobile data: Connected (Active)\n")

            val lp = cm.getLinkProperties(network)

            if (lp != null) {

                sb.append(
                    "Interface: ${lp.interfaceName ?: "Unknown"}\n"
                )

                val ipv4 = lp.linkAddresses
                    .filter { it.address is Inet4Address }
                    .map {
                        "${it.address.hostAddress}/${it.prefixLength}"
                    }

                val ipv6 = lp.linkAddresses
                    .filter { it.address is Inet6Address }
                    .mapNotNull {
                        it.address.hostAddress
                    }

                sb.append(
                    "IPv4: ${ipv4.ifEmpty { listOf("None") }.joinToString(", ")}\n"
                )

                sb.append(
                    "IPv6: ${ipv6.firstOrNull() ?: "None"}\n"
                )

                val dns = lp.dnsServers.mapNotNull {
                    it.hostAddress
                }

                sb.append(
                    "DNS: ${dns.ifEmpty { listOf("Unknown") }.joinToString(", ")}\n"
                )
            }

            val down = caps.linkDownstreamBandwidthKbps / 1000
            val up = caps.linkUpstreamBandwidthKbps / 1000

            sb.append(
                "Est. bandwidth: down $down Mbps, up $up Mbps\n"
            )

            sb.append(
                "Metered: ${
                    if (caps.hasCapability(
                            NetworkCapabilities.NET_CAPABILITY_NOT_METERED
                        )
                    ) "No" else "Yes"
                }\n"
            )

            sb.append(
                "Internet verified: ${
                    if (caps.hasCapability(
                            NetworkCapabilities.NET_CAPABILITY_VALIDATED
                        )
                    ) "Yes" else "No"
                }"
            )

        } catch (_: SecurityException) {
            sb.append("Mobile data: Permission denied")
        } catch (_: Exception) {
            sb.append("Mobile data: Information unavailable")
        }

        return sb.toString().trim()
    }
}
