package com.argos.networking

object ScannerLogic {
    fun supportsLanDiscovery(networkType: String): Boolean =
        networkType == "Wi-Fi" || networkType == "Ethernet (wired)"

    fun channelForFrequency(frequencyMhz: Int?): Int? {
        val frequency = frequencyMhz ?: return null
        return when (frequency) {
            2484 -> 14
            in 2412..2472 -> (frequency - 2407) / 5
            in 5000..5895 -> (frequency - 5000) / 5
            in 5955..7115 -> (frequency - 5950) / 5
            else -> null
        }
    }

    fun bandForFrequency(frequencyMhz: Int?): String? {
        val frequency = frequencyMhz ?: return null
        return when (frequency) {
            in 2400..2500 -> "2.4 GHz"
            in 4900..5924 -> "5 GHz"
            in 5925..7125 -> "6 GHz"
            else -> null
        }
    }

    fun brandOf(
        mac: String?,
        oui: Map<String, String>
    ): String? {
        val normalized = validMac(mac) ?: return null
        val hex = normalized.replace(":", "").uppercase()
        val first = hex.substring(0, 2).toIntOrNull(16) ?: return null
        if ((first and 2) != 0) return "Private (randomized) MAC"
        return sequenceOf(9, 7, 6)
            .mapNotNull { length -> oui[hex.substring(0, length)] }
            .firstOrNull()
    }

    fun validMac(value: String?): String? {

        if (value.isNullOrBlank()) return null

        val mac = value.trim()
            .uppercase()
            .replace('-', ':')

        if (!mac.matches(
                Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}")
            )
        ) {
            return null
        }

        if (mac == "00:00:00:00:00:00" ||
            mac == "FF:FF:FF:FF:FF:FF" ||
            mac == "02:00:00:00:00:00"
        ) {
            return null
        }

        val firstByte = mac.substring(0, 2).toIntOrNull(16)
            ?: return null

        if ((firstByte and 1) != 0) {
            return null
        }

        return mac
    }

    fun guessType(
        ports: List<Int>,
        host: String?,
        isGw: Boolean,
        isSelf: Boolean,
        upnpType: String?,
        manufacturer: String? = null,
        model: String? = null
    ): String {

        if (isSelf) return "This device"
        if (isGw) return "Router / Gateway"

        val h = host?.lowercase() ?: ""
        val u = upnpType?.lowercase() ?: ""
        val androidEvidence = listOfNotNull(host, upnpType, manufacturer, model)
            .joinToString(" ")
            .lowercase()

        return when {

            u.contains("internetgateway") ->
                "Router / Gateway"

            u.contains("printer") ->
                "Printer"

            u.contains("mediarenderer") ->
                "Media player / TV / speaker"

            u.contains("mediaserver") ->
                "Media server / NAS"

            h.contains("iphone") || h.contains("ipad") ->
                "Apple iPhone / iPad"

            h.contains("macbook") || h.contains("imac") || h.contains("mac-mini") ->
                "Apple Mac"

            h.contains("pixel") ->
                "Google Pixel phone"

            h.contains("galaxy") ->
                "Samsung Galaxy device"

            h.contains("redmi") || h.contains("poco") || h.contains("xiaomi") ->
                "Xiaomi phone"

            h.contains("oneplus") ->
                "OnePlus phone"

            h.contains("oppo") ->
                "OPPO phone"

            h.contains("vivo") ->
                "vivo phone"

            h.contains("realme") ->
                "realme phone"

            androidEvidence.contains("android") ->
                "Android"

            h.contains("printer") || h.contains("print-") ->
                "Printer"

            h.contains("camera") || h.contains("cam-") || h.contains("ipc") ->
                "IP Camera"

            h.contains("nas") || h.contains("synology") || h.contains("qnap") ->
                "NAS / Storage"

            h.contains("desktop-") || h.contains("laptop-") || h.contains("pc-") ->
                "Windows PC"

            62078 in ports ->
                "Apple iPhone / iPad"

            9100 in ports || 515 in ports || 631 in ports ->
                "Printer"

            554 in ports ->
                "IP Camera / DVR"

            8008 in ports || 8009 in ports ->
                "Chromecast / Google TV"

            8060 in ports ->
                "Roku"

            7000 in ports ->
                "Apple TV / AirPlay"

            3389 in ports ->
                "Windows PC"

            445 in ports || 139 in ports ->
                "Windows PC / NAS"

            22 in ports ->
                "Linux / Server"

            80 in ports || 443 in ports || 8080 in ports ->
                "Web device (IoT / server)"

            else ->
                "Unknown"
        }
    }

}
