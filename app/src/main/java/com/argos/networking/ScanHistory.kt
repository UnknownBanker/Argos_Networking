package com.argos.networking

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class ScanRecord(
    val timestamp: Long,
    val network: String,
    val devices: List<Device>,
    val durationMs: Long? = null,
    val hostsChecked: Int? = null,
    val scanMode: String? = null
)

fun formatScanDuration(durationMs: Long): String {
    return when {
        durationMs < 1000 -> "$durationMs ms"
        durationMs < 60_000 -> String.format(Locale.getDefault(), "%.1f sec", durationMs / 1000.0)
        else -> {
            val minutes = durationMs / 60_000
            val seconds = (durationMs % 60_000) / 1000
            "${minutes}m ${seconds}s"
        }
    }
}

object ScanHistory {
    private const val PREFS = "argos_scan_history"
    private const val KEY_RECORDS = "records"
    private const val MAX_RECORDS = 30

    private fun readRecords(context: Context): JSONArray {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_RECORDS, "[]") ?: "[]"
        return runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
    }

    fun save(
        context: Context,
        network: LocalNet,
        devices: List<Device>,
        durationMs: Long? = null,
        hostsChecked: Int? = null,
        scanMode: String? = null
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val records = readRecords(context)
        val record = JSONObject().apply {
            put("timestamp", System.currentTimeMillis())
            put("network", "${NetLogic.fmt(network.ip)}/${network.prefix}")
            durationMs?.let { put("durationMs", it) }
            hostsChecked?.let { put("hostsChecked", it) }
            scanMode?.let { put("scanMode", it) }
            put("devices", JSONArray().apply {
                devices.forEach { device ->
                    put(JSONObject().apply {
                        put("ip", device.ip)
                        put("hostname", device.hostname)
                        put("mac", device.mac)
                        put("brand", device.brand)
                        put("model", device.model)
                        put("type", device.type)
                        put("ports", JSONArray(device.openPorts))
                        put("gateway", device.isGateway)
                        put("self", device.isSelf)
                        put("macReason", device.macReason)
                    })
                }
            })
        }
        val updated = JSONArray().apply {
            put(record)
            for (i in 0 until minOf(records.length(), MAX_RECORDS - 1)) {
                records.optJSONObject(i)?.let { put(it) }
            }
        }
        prefs.edit { putString(KEY_RECORDS, updated.toString()) }
    }

    fun load(context: Context): List<ScanRecord> {
        val records = readRecords(context)
        return buildList {
            for (i in 0 until records.length()) {
                val item = records.optJSONObject(i) ?: continue
                val jsonDevices = item.optJSONArray("devices") ?: JSONArray()
                val devices = buildList {
                    for (j in 0 until jsonDevices.length()) {
                        val d = jsonDevices.optJSONObject(j) ?: continue
                        val ports = d.optJSONArray("ports") ?: JSONArray()
                        add(Device(
                            ip = d.optLong("ip"),
                            hostname = d.optString("hostname").takeUnless { it == "null" || it.isBlank() },
                            mac = d.optString("mac").takeUnless { it == "null" || it.isBlank() },
                            brand = d.optString("brand").takeUnless { it == "null" || it.isBlank() },
                            model = d.optString("model").takeUnless { it == "null" || it.isBlank() },
                            type = d.optString("type", "Unknown"),
                            openPorts = (0 until ports.length()).map { ports.optInt(it) },
                            isGateway = d.optBoolean("gateway"),
                            isSelf = d.optBoolean("self"),
                            macReason = d.optString("macReason").takeUnless { it == "null" || it.isBlank() }
                        ))
                    }
                }
                add(ScanRecord(
                    timestamp = item.optLong("timestamp"),
                    network = item.optString("network", "Unknown network"),
                    devices = devices,
                    durationMs = if (item.has("durationMs") && !item.isNull("durationMs")) item.optLong("durationMs").takeIf { it >= 0 } else null,
                    hostsChecked = if (item.has("hostsChecked") && !item.isNull("hostsChecked")) item.optInt("hostsChecked").takeIf { it >= 0 } else null,
                    scanMode = item.optString("scanMode").takeUnless { it == "null" || it.isBlank() }
                ))
            }
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit { remove(KEY_RECORDS) }
    }
}
