package com.argos.networking

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

data class BtDevice(
    val name: String?,
    val address: String,
    val kind: String,
    val category: String,
    val paired: Boolean,
    val connected: Boolean,
    val rssi: Int?,
    val brand: String?
)

@SuppressLint("MissingPermission")
object BtScanner {

    private const val SCAN_DURATION = 12000L
    private const val PROFILE_TIMEOUT = 1500L

    fun adapterOf(ctx: Context): BluetoothAdapter? =
        try {
            (ctx.getSystemService(Context.BLUETOOTH_SERVICE)
                as? BluetoothManager)?.adapter
        } catch (_: Exception) {
            null
        }

    fun isEnabled(ctx: Context): Boolean? =
        try {
            adapterOf(ctx)?.isEnabled
        } catch (_: SecurityException) {
            false
        }

    fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= 31) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    fun hasPermissions(ctx: Context): Boolean =
        requiredPermissions().all {
            ContextCompat.checkSelfPermission(
                ctx,
                it
            ) == PackageManager.PERMISSION_GRANTED
        }

    private fun kindOf(type: Int): String = BluetoothLogic.kindOf(type)

    private fun safeName(device: BluetoothDevice): String? =
        try {
            device.name
        } catch (_: SecurityException) {
            null
        }

    private fun categoryOf(device: BluetoothDevice, name: String?): String {
        val major = try {
            device.bluetoothClass?.majorDeviceClass
        } catch (_: Exception) {
            null
        }
        return BluetoothLogic.categoryOf(major, name)
    }

    private fun make(
        device: BluetoothDevice,
        name: String?,
        rssi: Int?,
        bonded: Set<String>,
        connected: Set<String>
    ): BtDevice {

        val deviceName = name ?: safeName(device)

        return BtDevice(
            name = deviceName,
            address = device.address,
            kind = kindOf(device.type),
            category = categoryOf(device, deviceName),
            paired = device.address in bonded,
            connected = device.address in connected,
            rssi = rssi,
            brand = null
        )
    }

    private fun connectedAddresses(
        ctx: Context,
        adapter: BluetoothAdapter
    ): Set<String> {

        val out = ConcurrentHashMap.newKeySet<String>()

        val profiles = listOf(
            BluetoothProfile.A2DP,
            BluetoothProfile.HEADSET
        )

        val latch = CountDownLatch(profiles.size)

        for (profile in profiles) {
            try {
                val started = adapter.getProfileProxy(
                    ctx,
                    object : BluetoothProfile.ServiceListener {

                        override fun onServiceConnected(
                            profileId: Int,
                            proxy: BluetoothProfile
                        ) {
                            try {
                                proxy.connectedDevices.forEach {
                                    out.add(it.address)
                                }
                            } catch (_: Exception) {
                            } finally {
                                try {
                                    adapter.closeProfileProxy(
                                        profileId,
                                        proxy
                                    )
                                } catch (_: Exception) {
                                }

                                latch.countDown()
                            }
                        }

                        override fun onServiceDisconnected(profileId: Int) {
                            latch.countDown()
                        }
                    },
                    profile
                )

                if (!started) {
                    latch.countDown()
                }

            } catch (_: Exception) {
                latch.countDown()
            }
        }

        try {
            latch.await(
                PROFILE_TIMEOUT,
                TimeUnit.MILLISECONDS
            )
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }

        try {
            val manager = ctx.getSystemService(
                Context.BLUETOOTH_SERVICE
            ) as BluetoothManager

            manager.getConnectedDevices(
                BluetoothProfile.GATT
            ).forEach {
                out.add(it.address)
            }

        } catch (_: Exception) {
        }

        return out
    }

    fun paired(ctx: Context): List<BtDevice> {
        val adapter = adapterOf(ctx) ?: return emptyList()

        return try {
            if (!adapter.isEnabled) return emptyList()

            val connected = connectedAddresses(ctx, adapter)

            val bonded = adapter.bondedDevices
                ?: emptySet<BluetoothDevice>()

            val addresses = bonded.map { it.address }.toSet()

            bonded.map {
                withBrand(
                    ctx,
                    make(it, null, null, addresses, connected)
                )
            }

        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun scan(
        ctx: Context,
        onUpdate: (List<BtDevice>) -> Unit
    ): List<BtDevice> {

        val adapter = adapterOf(ctx) ?: return emptyList()

        if (!adapter.isEnabled) return emptyList()

        val bonded = try {
            (adapter.bondedDevices
                ?: emptySet<BluetoothDevice>())
                .map { it.address }
                .toSet()
        } catch (_: Exception) {
            emptySet()
        }

        val connected = withContext(Dispatchers.IO) {
            connectedAddresses(ctx, adapter)
        }

        currentCoroutineContext().ensureActive()

        val found = ConcurrentHashMap<String, BtDevice>()

        fun record(
            device: BluetoothDevice,
            name: String?,
            rssi: Int?
        ) {
            try {
                val old = found[device.address]

                found[device.address] = make(
                    device,
                    name ?: old?.name,
                    rssi ?: old?.rssi,
                    bonded,
                    connected
                )

                onUpdate(
                    found.values.sortedByDescending {
                        it.rssi ?: -200
                    }
                )

            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
        }

        val receiver = object : BroadcastReceiver() {

            override fun onReceive(
                context: Context?,
                intent: Intent?
            ) {
                if (intent?.action != BluetoothDevice.ACTION_FOUND) {
                    return
                }

                try {
                    @Suppress("DEPRECATION")
                    val device = intent.getParcelableExtra<BluetoothDevice>(
                        BluetoothDevice.EXTRA_DEVICE
                    ) ?: return

                    val rssi = intent.getShortExtra(
                        BluetoothDevice.EXTRA_RSSI,
                        Short.MIN_VALUE
                    )

                    record(
                        device,
                        null,
                        if (rssi == Short.MIN_VALUE) null
                        else rssi.toInt()
                    )

                } catch (_: Exception) {
                }
            }
        }

        val leScanFailure = AtomicInteger(0)

        val leCallback = object : ScanCallback() {

            override fun onScanResult(
                callbackType: Int,
                result: ScanResult
            ) {
                record(
                    result.device,
                    result.scanRecord?.deviceName,
                    result.rssi
                )
            }

            override fun onBatchScanResults(results: List<ScanResult>) {
                results.forEach {
                    record(
                        it.device,
                        it.scanRecord?.deviceName,
                        it.rssi
                    )
                }
            }

            override fun onScanFailed(errorCode: Int) {
                // Classic discovery can still continue; report failure if it did not start.
                leScanFailure.set(errorCode)
            }
        }

        var receiverRegistered = false
        var discoveryStarted = false
        var leScannerStarted = false

        val leScanner = try {
            adapter.bluetoothLeScanner
        } catch (_: Exception) {
            null
        }

        try {
            ContextCompat.registerReceiver(
                ctx,
                receiver,
                IntentFilter(BluetoothDevice.ACTION_FOUND),
                ContextCompat.RECEIVER_EXPORTED
            )

            receiverRegistered = true

            currentCoroutineContext().ensureActive()

            discoveryStarted = try {
                adapter.startDiscovery()
            } catch (_: Exception) {
                false
            }

            currentCoroutineContext().ensureActive()

            if (leScanner != null) {
                leScannerStarted = try {
                    leScanner.startScan(leCallback)
                    true
                } catch (_: Exception) {
                    false
                }
            }

            if (!discoveryStarted && !leScannerStarted) {
                throw IllegalStateException(
                    "Bluetooth discovery could not be started. Check permissions and Bluetooth state, then retry."
                )
            }

            delay(SCAN_DURATION)
            if (!discoveryStarted && leScanFailure.get() != 0) {
                throw IllegalStateException(
                    "Bluetooth LE scan failed (error ${leScanFailure.get()}) and Classic discovery was unavailable."
                )
            }

        } catch (e: CancellationException) {
            throw e

        } finally {
            if (discoveryStarted) {
                try {
                    adapter.cancelDiscovery()
                } catch (_: Exception) {
                }
            }

            if (leScannerStarted) {
                try {
                    leScanner?.stopScan(leCallback)
                } catch (_: Exception) {
                }
            }

            if (receiverRegistered) {
                try {
                    ctx.unregisterReceiver(receiver)
                } catch (_: Exception) {
                }
            }
        }

        currentCoroutineContext().ensureActive()

        return withContext(Dispatchers.IO) {
            found.values.map {
                withBrand(ctx, it)
            }.sortedByDescending {
                it.rssi ?: -200
            }
        }
    }

    private fun withBrand(
        ctx: Context,
        device: BtDevice
    ): BtDevice =
        try {
            device.copy(
                brand = NetScanner.brandForMac(
                    ctx,
                    device.address
                )
            )
        } catch (_: Exception) {
            device
        }
}
