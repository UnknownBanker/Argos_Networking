package com.argos.networking

import android.content.Context
import androidx.core.content.edit

data class DeviceProfile(val customName: String = "", val trust: String = "Unknown")

object DeviceInventoryStore {
    private const val PREFS = "argos_device_inventory_profiles"

    fun key(device: Device): String {
        val mac = device.mac?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        return mac?.let { "mac_${it.filter(Char::isLetterOrDigit)}" } ?: "ip_${device.ip}"
    }

    fun load(context: Context, device: Device): DeviceProfile {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = key(device)
        return DeviceProfile(
            customName = prefs.getString("name_$key", "") ?: "",
            trust = prefs.getString("trust_$key", "Unknown") ?: "Unknown"
        )
    }

    fun save(context: Context, device: Device, profile: DeviceProfile) {
        val key = key(device)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString("name_$key", profile.customName.trim().take(60))
            putString("trust_$key", profile.trust.takeIf { it in listOf("Unknown", "Trusted", "Untrusted") } ?: "Unknown")
        }
    }
}
