package com.argos.networking

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class SecurityFinding(val port: Int, val service: String, val level: String, val reason: String, val action: String)

internal fun securityFindings(ports: List<Int>): List<SecurityFinding> {
    val rules = mapOf(
        22 to SecurityFinding(22, "SSH", "Review", "Remote command-line access is available.", "Disable if unused; otherwise use key-based authentication and restrict trusted devices."),
        53 to SecurityFinding(53, "DNS", "Info", "A DNS service is listening.", "Confirm this is an expected router or DNS service."),
        80 to SecurityFinding(80, "HTTP", "Info", "A web service is listening; encryption is not confirmed by the port alone.", "Use HTTPS for sign-in or sensitive administration."),
        139 to SecurityFinding(139, "NetBIOS", "Review", "Legacy Windows file and name-sharing is available.", "Disable if unused and restrict file sharing to trusted networks."),
        443 to SecurityFinding(443, "HTTPS", "Info", "An HTTPS service is listening.", "Confirm the service and certificate are expected."),
        445 to SecurityFinding(445, "SMB", "Review", "Windows file sharing is reachable on the local network.", "Disable SMB if unused; use strong credentials and restrict access."),
        515 to SecurityFinding(515, "LPD printing", "Caution", "A legacy print service is listening.", "Disable legacy printing if not required."),
        554 to SecurityFinding(554, "RTSP", "Caution", "A streaming service is listening; it may expose camera or media streams.", "Require authentication and disable streaming when unused."),
        631 to SecurityFinding(631, "IPP printing", "Caution", "A network printing service is listening.", "Restrict printer administration to trusted devices."),
        3389 to SecurityFinding(3389, "RDP", "Review", "Remote Desktop access is reachable.", "Disable if unused; otherwise require strong authentication and restrict source devices."),
        5000 to SecurityFinding(5000, "Web / app service", "Caution", "An application or management web service is listening.", "Verify the app, require authentication and restrict LAN access."),
        7000 to SecurityFinding(7000, "Media / app service", "Caution", "A media or application service is listening.", "Verify the service and disable it if unneeded."),
        8008 to SecurityFinding(8008, "Web / media service", "Caution", "A web or media control service is listening.", "Confirm the service is expected and restrict access."),
        8009 to SecurityFinding(8009, "Device control", "Caution", "A device-control service is listening.", "Keep firmware updated and limit access to trusted devices."),
        8060 to SecurityFinding(8060, "Media service", "Caution", "A media service is listening.", "Disable if unused and check authentication settings."),
        8080 to SecurityFinding(8080, "HTTP alternate", "Caution", "An alternate web or administration service is listening.", "Check for an admin interface and require authentication."),
        9100 to SecurityFinding(9100, "Raw printing", "Caution", "A raw printer service is reachable.", "Restrict printer access; disable raw printing if unused."),
        62078 to SecurityFinding(62078, "Device service", "Info", "A device-specific service is listening.", "Confirm it belongs to a trusted device.")
    )
    return ports.distinct().sorted().mapNotNull { rules[it] }
}

internal fun securityLevelRank(level: String): Int = when (level) {
    "Review" -> 3
    "Caution" -> 2
    else -> 1
}




