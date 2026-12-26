package com.argos.networking

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class WifiUi {
    var scanning by mutableStateOf(false)
    var detailed by mutableStateOf(false)
    var status by mutableStateOf("")
    var progressCurrent by mutableIntStateOf(0)
    var progressTotal by mutableIntStateOf(0)
    var lastScanDurationMs by mutableStateOf<Long?>(null)
    var lastScanAtMillis by mutableStateOf<Long?>(null)
    var lastScanDeviceCount by mutableStateOf<Int?>(null)
    var lastScanHostsChecked by mutableStateOf<Int?>(null)
    var scanJob: kotlinx.coroutines.Job? = null
}

internal class LatestScanRequest<T : Any> {
    private var latest: T? = null
    fun offer(request: T) { latest = request }
    fun take(): T? {
        val request = latest
        latest = null
        return request
    }
    fun clear() { latest = null }
}

object NetworkScanManager {
    val ui = WifiUi()
    private val scope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main.immediate)
    private var completedNetworkKey: String? = null
    private var activeNetworkKey: String? = null
    private val pendingRestart = LatestScanRequest<ScanRequest>()
    private var restartCoordinator: Job? = null
    private var restartGeneration = 0L

    private data class ScanRequest(
        val context: Context,
        val network: LocalNet,
        val detailed: Boolean,
        val onDevices: (List<Device>) -> Unit
    )

    private fun key(net: LocalNet): String = "${net.ip}/${net.prefix}/${net.gateway}/${net.ifaceName}/${net.type}"

    private fun clearLastScanSummary() {
        ui.lastScanDurationMs = null
        ui.lastScanAtMillis = null
        ui.lastScanDeviceCount = null
        ui.lastScanHostsChecked = null
        ui.progressCurrent = 0
        ui.progressTotal = 0
    }

    private fun rejectUnsupportedNetwork(net: LocalNet): Boolean {
        if (ScannerLogic.supportsLanDiscovery(net.type)) return false

        completedNetworkKey = null
        clearLastScanSummary()
        restartCoordinator?.cancel()
        restartCoordinator = null
        pendingRestart.clear()
        if (ui.scanJob?.isActive == true) {
            ui.scanJob?.cancel()
        }
        activeNetworkKey = null
        ui.status = "LAN scanning is available only on Wi-Fi or Ethernet networks."
        return true
    }

    fun onNetworkChanged(network: LocalNet?) {
        val requestedKey = network?.let(::key)
        if (requestedKey != null && requestedKey == activeNetworkKey) return

        completedNetworkKey = null
        clearLastScanSummary()
        activeNetworkKey = null
        pendingRestart.clear()
        restartGeneration++
        restartCoordinator?.cancel()
        restartCoordinator = null
        ui.scanJob?.cancel()
        ui.status = if (network == null) {
            "No active IPv4 network is available."
        } else {
            "Network changed. A fresh device scan is required."
        }
    }

    fun ensureDeepScan(ctx: Context, net: LocalNet, onDevices: (List<Device>) -> Unit) {
        if (rejectUnsupportedNetwork(net)) return
        val requestedKey = key(net)
        if (ui.scanning) {
            if (activeNetworkKey != requestedKey) restart(ctx, net, true, onDevices)
            return
        }
        if (completedNetworkKey == requestedKey) return
        start(ctx, net, true, onDevices)
    }

    fun restart(ctx: Context, net: LocalNet, detailed: Boolean, onDevices: (List<Device>) -> Unit) {
        if (rejectUnsupportedNetwork(net)) return
        activeNetworkKey = key(net)
        pendingRestart.offer(ScanRequest(ctx.applicationContext, net, detailed, onDevices))
        ui.scanJob?.cancel()

        if (restartCoordinator?.isActive == true) return

        val generation = ++restartGeneration
        restartCoordinator = scope.launch {
            try {
                ui.scanJob?.join()
                val request = pendingRestart.take()
                if (request != null && activeNetworkKey == key(request.network)) {
                    start(request.context, request.network, request.detailed, request.onDevices)
                }
            } finally {
                if (generation == restartGeneration) restartCoordinator = null
            }
        }
    }

    fun start(ctx: Context, net: LocalNet, detailed: Boolean, onDevices: (List<Device>) -> Unit) {
        if (rejectUnsupportedNetwork(net)) return
        if (!NetScanner.hasLocalNetworkPermission(ctx)) {
            ui.status = "Allow Local network access to discover devices on this network."
            return
        }
        if (ui.scanning) return
        ui.scanning = true
        activeNetworkKey = key(net)
        ui.detailed = detailed
        ui.status = "Starting background network scan..."
        ui.progressCurrent = 0
        ui.progressTotal = 0
        val startedAt = android.os.SystemClock.elapsedRealtime()
        ui.scanJob = scope.launch {
            try {
                val result = NetScanner.scan(ctx.applicationContext, net, detailed) { done, total ->
                    ui.progressCurrent = done
                    ui.progressTotal = total
                    val percent = if (total > 0) (done * 100) / total else 0
                    ui.status = "Checking network devices: $done / $total ($percent%)"
                }
                currentCoroutineContext().ensureActive()
                val duration = android.os.SystemClock.elapsedRealtime() - startedAt
                ui.lastScanDurationMs = duration
                ui.lastScanAtMillis = System.currentTimeMillis()
                ui.lastScanDeviceCount = result.size
                ui.lastScanHostsChecked = ui.progressTotal
                ui.progressCurrent = ui.progressTotal
                onDevices(result)
                ScanHistory.save(ctx.applicationContext, net, result, duration, ui.progressTotal, if (detailed) "Deep Scan" else "Quick Scan")
                completedNetworkKey = key(net)
                ui.status = "Scan completed. Found ${result.size} devices."
            } catch (e: CancellationException) {
                if (activeNetworkKey != null) ui.status = "Scan cancelled."
                throw e
            } catch (e: Exception) {
                ui.status = "Scan failed: ${e.message}"
            } finally {
                ui.scanning = false
                ui.scanJob = null
            }
        }
    }
}
