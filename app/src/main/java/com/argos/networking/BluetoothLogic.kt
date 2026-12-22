package com.argos.networking

/**
 * Pure Bluetooth presentation classification, separated from Android framework APIs
 * so classification remains deterministic and can be regression-tested.
 */
object BluetoothLogic {
    fun kindOf(type: Int): String = when (type) {
        1 -> "Classic"
        2 -> "BLE"
        3 -> "Dual (Classic + BLE)"
        else -> "Unknown"
    }

    fun categoryOf(majorDeviceClass: Int?, name: String?): String {
        val normalizedName = name?.lowercase().orEmpty()
        return when (majorDeviceClass) {
            0x0100 -> "Computer"
            0x0200 -> "Phone"
            0x0300 -> "Network device"
            0x0400 -> "Audio / Video (headset, speaker, TV)"
            0x0500 -> "Input device (keyboard, mouse, gamepad)"
            0x0600 -> "Imaging (printer, camera)"
            0x0700 -> "Wearable (watch, band)"
            0x0800 -> "Toy"
            0x0900 -> "Health device"
            else -> when {
                "watch" in normalizedName || "band" in normalizedName -> "Wearable (watch, band)"
                "buds" in normalizedName || "airpods" in normalizedName ||
                    "headphone" in normalizedName || "speaker" in normalizedName -> "Audio"
                "tv" in normalizedName -> "TV"
                else -> "Unknown"
            }
        }
    }
}
