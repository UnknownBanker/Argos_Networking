package com.argos.networking

import android.content.Context
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private data class WifiSecurityAssessment(
    val networkName: String,
    val securityName: String,
    val assessment: String,
    val recommendation: String,
    val isRisky: Boolean
)

private fun inspectConnectedWifi(context: Context): WifiSecurityAssessment {
    val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        ?: return WifiSecurityAssessment(
            "Unavailable", "Unavailable", "Wi-Fi service is unavailable.",
            "Check that this device supports Wi-Fi.", false
        )

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return WifiSecurityAssessment(
            "Connected network", "Not exposed by Android",
            "This Android version does not expose the connected network's security type through the supported API.",
            "Check the security mode in your router's Wi-Fi settings. Prefer WPA2-AES or WPA3.", false
        )
    }

    val info: WifiInfo? = runCatching { wifiManager.connectionInfo }.getOrNull()
    if (info == null || info.networkId == -1) {
        return WifiSecurityAssessment(
            "Not connected", "Unavailable", "No active Wi-Fi connection was reported.",
            "Connect to a Wi-Fi network and run the check again.", false
        )
    }

    val networkName = info.ssid?.takeUnless { it == WifiManager.UNKNOWN_SSID || it == "<unknown ssid>" }
        ?.trim('"')?.takeIf { it.isNotBlank() } ?: "Hidden / unavailable"

    return when (info.getCurrentSecurityType()) {
        WifiInfo.SECURITY_TYPE_OPEN -> WifiSecurityAssessment(
            networkName, "Open (no link encryption)",
            "This network does not encrypt the Wi-Fi link. Nearby observers may be able to monitor unprotected traffic.",
            "Use WPA2-AES or WPA3-Personal. Avoid sending sensitive information on open Wi-Fi unless protected by end-to-end encryption or a trusted VPN.",
            true
        )
        WifiInfo.SECURITY_TYPE_WEP -> WifiSecurityAssessment(
            networkName, "WEP (obsolete)",
            "WEP is broken and does not provide adequate modern Wi-Fi security.",
            "Replace WEP with WPA2-AES or WPA3-Personal.", true
        )
        WifiInfo.SECURITY_TYPE_PSK -> WifiSecurityAssessment(
            networkName, "WPA / WPA2-Personal (PSK)",
            "A pre-shared-key network is reported. Android does not expose enough detail here to confirm the exact WPA generation or cipher.",
            "Use WPA2-AES at minimum, or WPA3-Personal where supported. Use a long, unique Wi-Fi password.", false
        )
        WifiInfo.SECURITY_TYPE_SAE -> WifiSecurityAssessment(
            networkName, "WPA3-Personal (SAE)",
            "WPA3-Personal authentication is reported for the connected network.",
            "Keep router firmware updated and use a strong, unique passphrase.", false
        )
        WifiInfo.SECURITY_TYPE_EAP -> WifiSecurityAssessment(
            networkName, "WPA / WPA2-Enterprise (EAP)",
            "Enterprise authentication is reported. The exact enterprise configuration and certificate validation cannot be audited here.",
            "Verify certificate validation and authentication settings with your network administrator.", false
        )
        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE -> WifiSecurityAssessment(
            networkName, "WPA3-Enterprise",
            "WPA3-Enterprise authentication is reported for the connected network.",
            "Keep enterprise certificates, authentication policy and access-point firmware maintained.", false
        )
        WifiInfo.SECURITY_TYPE_OWE -> WifiSecurityAssessment(
            networkName, "Enhanced Open (OWE)",
            "Enhanced Open provides encryption without a shared password, but it does not authenticate the network like WPA2/WPA3-Personal.",
            "For private networks, prefer WPA2-AES or WPA3-Personal. Verify the network identity before connecting.", false
        )
        WifiInfo.SECURITY_TYPE_WAPI_PSK -> WifiSecurityAssessment(
            networkName, "WAPI-Personal",
            "WAPI-Personal security is reported. Compatibility and assurance depend on the network implementation.",
            "Confirm that the access point and client use supported, updated WAPI implementations.", false
        )
        WifiInfo.SECURITY_TYPE_WAPI_CERT -> WifiSecurityAssessment(
            networkName, "WAPI-Certificate",
            "WAPI certificate-based security is reported. Certificate configuration is not validated by this check.",
            "Verify certificate provisioning and trust with the network administrator.", false
        )
        else -> WifiSecurityAssessment(
            networkName, "Unknown / unsupported",
            "Android returned a security type this checker does not classify.",
            "Check the router's Wi-Fi security settings directly. Prefer WPA2-AES or WPA3.", false
        )
    }
}

@Composable
fun WifiSecurityCheckerScreen() {
    val context = LocalContext.current.applicationContext
    var refreshKey by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<WifiSecurityAssessment?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        result = try {
            inspectConnectedWifi(context)
        } catch (e: SecurityException) {
            error = "Android did not allow access to Wi-Fi connection information."
            null
        } catch (e: Exception) {
            error = e.message ?: "Unable to inspect the current Wi-Fi connection."
            null
        }
        loading = false
    }

    Column(Modifier.fillMaxWidth()) {
        Text("Wi-Fi Security Checker", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            "Inspect the security type reported by Android for your currently connected Wi-Fi network.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArgosButton(onClick = { refreshKey++ }, modifier = Modifier.weight(1f)) {
                Text("Check Security")
            }
            OutlinedButton(onClick = { refreshKey++ }) { Text("Refresh") }
        }
        if (loading) {
            Spacer(Modifier.height(10.dp))
            ToolLoadingState("Checking connected Wi-Fi security...")
        }
        error?.let {
            Spacer(Modifier.height(10.dp))
            ToolErrorState("Wi-Fi security check failed", it)
        }
        result?.takeIf { !loading }?.let { assessment ->
            Spacer(Modifier.height(12.dp))
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (assessment.isRisky) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("CONNECTED NETWORK", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(assessment.networkName, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Text("SECURITY TYPE", style = MaterialTheme.typography.labelMedium)
                    Text(assessment.securityName, style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Text("ASSESSMENT", style = MaterialTheme.typography.labelMedium)
                    Text(assessment.assessment, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("RECOMMENDATION", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Text(assessment.recommendation, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Limitations: Android 12 (API 31) or later is required to read the connected Wi-Fi security type. This check does not scan nearby networks, test the password, inspect router configuration, or verify enterprise certificates. A result is based only on the security type exposed by Android.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
