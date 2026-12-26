package com.argos.networking

import android.util.Base64
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketException
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val LAN_MESSENGER_PORT = 45454
private const val LAN_DISCOVERY_INTERVAL_MS = 5000L
private const val LAN_PEER_TIMEOUT_MS = 20000L
private const val LAN_KEY_MIN_LENGTH = 12
private const val LAN_PACKET_PREFIX = "ARGOS1:"
private const val LAN_PACKET_MAX_BYTES = 8192
private const val LAN_PACKET_MAX_AGE_MS = 60000L
private const val LAN_PACKET_FUTURE_TOLERANCE_MS = 15000L
private const val LAN_PBKDF2_ITERATIONS = 310000

private data class LanPeer(val id: String, val name: String, val address: String, val lastSeen: Long)
private data class LanChatMessage(val id: String, val sender: String, val text: String)
private data class LanPacket(
    val type: String,
    val deviceId: String,
    val deviceName: String,
    val text: String,
    val timestamp: Long,
    val packetId: String
)

@Composable
fun LanMessengerScreen() {
    val scope = rememberCoroutineScope()
    val deviceId = remember { UUID.randomUUID().toString() }
    var deviceName by remember { mutableStateOf("Argos device") }
    var roomPassword by remember { mutableStateOf("") }
    var encryptionKey by remember { mutableStateOf<SecretKey?>(null) }
    var draft by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(emptyList<LanChatMessage>()) }
    var peers by remember { mutableStateOf(emptyList<LanPeer>()) }
    var status by remember { mutableStateOf("Enter the same LAN password on each device to enable secure messaging.") }
    var listenerSocket by remember { mutableStateOf<DatagramSocket?>(null) }
    var socketReady by remember { mutableStateOf(false) }

    LaunchedEffect(roomPassword) {
        // Stop using the previous key immediately, then debounce the new derivation.
        encryptionKey = null
        delay(500)
        encryptionKey = if (roomPassword.length >= LAN_KEY_MIN_LENGTH) {
            withContext(Dispatchers.IO) { deriveLanEncryptionKey(roomPassword) }
        } else null
    }

    DisposableEffect(encryptionKey) {
        val key = encryptionKey
        if (key == null) {
            listenerSocket = null
            socketReady = false
            status = "Enter a shared LAN password with at least 12 characters."
            onDispose { }
        } else {
            val socket = DatagramSocket(null)
            val bound = runCatching {
                socket.reuseAddress = true
                socket.broadcast = true
                socket.soTimeout = 1000
                socket.bind(InetSocketAddress(LAN_MESSENGER_PORT))
            }.isSuccess
            if (!bound) socket.close()
            listenerSocket = if (bound) socket else null
            socketReady = bound
            status = if (bound) "Secure listener ready. Use the same LAN password on each device."
                else "Could not open the LAN Messenger port."

            val receiver = if (bound) Thread {
                val buffer = ByteArray(LAN_PACKET_MAX_BYTES)
                while (!socket.isClosed) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        socket.receive(packet)
                        val raw = packet.data.copyOfRange(packet.offset, packet.offset + packet.length)
                        val decoded = decryptLanPacket(raw, key) ?: continue
                        if (decoded.deviceId == deviceId) continue
                        val senderAddress = packet.address.hostAddress ?: continue
                        val now = System.currentTimeMillis()

                        if (lanPeerRegistry.size >= 100) {
                            lanPeerRegistry.entries.removeIf { now - it.value.lastSeen > LAN_PEER_TIMEOUT_MS }
                        }
                        if (lanPeerRegistry.size < 100 || lanPeerRegistry.containsKey(decoded.deviceId)) {
                            lanPeerRegistry[decoded.deviceId] = LanPeer(
                                decoded.deviceId, decoded.deviceName.take(40).ifBlank { "Argos device" },
                                senderAddress, now
                            )
                        }

                        when (decoded.type) {
                            "HELLO" -> sendLanPacket(socket, packet.address, key, "HERE", deviceId, "Argos device", "")
                            "HERE" -> Unit
                            "MSG" -> if (decoded.text.isNotBlank()) {
                                synchronized(lanMessageLock) {
                                    if (lanIncomingMessages.size >= 200) lanIncomingMessages.removeAt(0)
                                    lanIncomingMessages.add(
                                        LanChatMessage(
                                            UUID.randomUUID().toString(),
                                            decoded.deviceName.take(40).ifBlank { "Argos device" },
                                            decoded.text.take(2000)
                                        )
                                    )
                                }
                            }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        // Return to the loop periodically so disposal can close the listener.
                    } catch (_: SocketException) {
                        break
                    } catch (_: Exception) {
                        // Reject malformed, unauthenticated, or unrelated LAN datagrams.
                    }
                }
            }.apply { name = "Argos-LAN-Messenger"; isDaemon = true; start() } else null

            onDispose {
                socket.close()
                receiver?.interrupt()
                lanPeerRegistry.entries.removeIf { System.currentTimeMillis() - it.value.lastSeen > LAN_PEER_TIMEOUT_MS }
                listenerSocket = null
                socketReady = false
            }
        }
    }

    LaunchedEffect(socketReady, deviceName, encryptionKey) {
        val socket = listenerSocket ?: return@LaunchedEffect
        val key = encryptionKey ?: return@LaunchedEffect
        if (!socketReady) return@LaunchedEffect
        while (isActive && !socket.isClosed) {
            withContext(Dispatchers.IO) {
                runCatching {
                    sendLanPacket(
                        socket, InetAddress.getByName("255.255.255.255"),
                        key, "HELLO", deviceId, deviceName, ""
                    )
                }
            }
            delay(LAN_DISCOVERY_INTERVAL_MS)
            val incoming = synchronized(lanMessageLock) {
                lanIncomingMessages.toList().also { lanIncomingMessages.clear() }
            }
            if (incoming.isNotEmpty()) messages = (messages + incoming).takeLast(200)
            peers = lanPeerSnapshot(deviceId, System.currentTimeMillis())
        }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("LAN Messenger", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            "Discover Argos devices on the same local network and exchange encrypted group messages.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = roomPassword,
            onValueChange = { roomPassword = it.take(128) },
            label = { Text("Shared LAN password") },
            placeholder = { Text("Use the same password on every device") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "Use a unique password of at least 12 characters. It derives the encryption key locally and is not sent over the network.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = deviceName,
            onValueChange = { deviceName = it.take(40) },
            label = { Text("Your device name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            status,
            style = MaterialTheme.typography.bodySmall,
            color = if (socketReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Text("Nearby Argos devices", style = MaterialTheme.typography.titleMedium)
        if (peers.isEmpty()) {
            Text(
                "No authenticated peers discovered yet. Other devices must open LAN Messenger and use the same password.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else peers.forEach { peer ->
            ListItem(headlineContent = { Text(peer.name) }, supportingContent = { Text(peer.address) })
        }
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        Text("LAN group chat", style = MaterialTheme.typography.titleMedium)
        if (messages.isEmpty()) {
            Text(
                "Authenticated messages from matching Argos devices will appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        messages.forEach { message ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text(message.sender, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(message.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.take(2000) },
            label = { Text("Message everyone on this LAN") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val text = draft.trim()
                val socket = listenerSocket
                val key = encryptionKey
                if (text.isNotEmpty() && socket != null && !socket.isClosed && key != null) {
                    draft = ""
                    scope.launch {
                        val sent = withContext(Dispatchers.IO) {
                            runCatching {
                                sendLanPacket(
                                    socket, InetAddress.getByName("255.255.255.255"),
                                    key, "MSG", deviceId, deviceName, text
                                )
                            }.isSuccess
                        }
                        if (sent) {
                            messages = (messages + LanChatMessage(UUID.randomUUID().toString(), "You", text)).takeLast(200)
                        } else status = "Message could not be sent. Check local network permission and Wi-Fi."
                    }
                }
            },
            enabled = draft.isNotBlank() && socketReady && encryptionKey != null,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Send encrypted message") }
        Spacer(Modifier.height(8.dp))
        Text(
            "LAN packets use AES-GCM encryption and authentication. Devices with a different password, or older unencrypted app versions, cannot exchange messages.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private val lanMessageLock = Any()
private val lanIncomingMessages = mutableListOf<LanChatMessage>()
private val lanPeerRegistry = ConcurrentHashMap<String, LanPeer>()
private val lanSeenPackets = ConcurrentHashMap<String, Long>()

private fun deriveLanEncryptionKey(passphrase: String): SecretKey {
    // PBKDF2-HMAC-SHA256 using platform Mac APIs, including on minSdk 24.
    val salt = "ArgosNetworking-LAN-Messenger-v1".toByteArray(Charsets.UTF_8)
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(passphrase.toByteArray(Charsets.UTF_8), "HmacSHA256"))
    var u = mac.doFinal(salt + byteArrayOf(0, 0, 0, 1))
    val derived = u.copyOf()
    repeat(LAN_PBKDF2_ITERATIONS - 1) {
        u = mac.doFinal(u)
        for (i in derived.indices) derived[i] = (derived[i].toInt() xor u[i].toInt()).toByte()
    }
    return SecretKeySpec(derived, "AES")
}

private fun encryptLanPacket(
    type: String, deviceId: String, deviceName: String, text: String, key: SecretKey
): ByteArray {
    val payload = JSONObject()
        .put("type", type)
        .put("deviceId", deviceId)
        .put("deviceName", deviceName.take(40))
        .put("text", text.take(2000))
        .put("timestamp", System.currentTimeMillis())
        .put("packetId", UUID.randomUUID().toString())
        .toString().toByteArray(Charsets.UTF_8)

    val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, nonce))
    val bytes = nonce + cipher.doFinal(payload)
    return (LAN_PACKET_PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP)).toByteArray(Charsets.UTF_8)
}

private fun decryptLanPacket(bytes: ByteArray, key: SecretKey): LanPacket? {
    if (bytes.isEmpty() || bytes.size > LAN_PACKET_MAX_BYTES) return null
    val encoded = bytes.toString(Charsets.UTF_8)
    if (!encoded.startsWith(LAN_PACKET_PREFIX)) return null
    val combined = runCatching {
        Base64.decode(encoded.removePrefix(LAN_PACKET_PREFIX), Base64.NO_WRAP)
    }.getOrNull() ?: return null
    if (combined.size !in 29..LAN_PACKET_MAX_BYTES) return null

    val plaintext = runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, combined.copyOfRange(0, 12)))
        cipher.doFinal(combined.copyOfRange(12, combined.size))
    }.getOrNull() ?: return null
    val json = runCatching { JSONObject(plaintext.toString(Charsets.UTF_8)) }.getOrNull() ?: return null

    val now = System.currentTimeMillis()
    val timestamp = json.optLong("timestamp", 0L)
    if (timestamp <= 0L || now - timestamp > LAN_PACKET_MAX_AGE_MS ||
        timestamp - now > LAN_PACKET_FUTURE_TOLERANCE_MS
    ) return null

    val deviceId = json.optString("deviceId").takeIf { it.isNotBlank() && it.length <= 64 } ?: return null
    val packetId = json.optString("packetId").takeIf { it.isNotBlank() && it.length <= 64 } ?: return null
    val replayKey = "$deviceId:$packetId"
    if (lanSeenPackets.putIfAbsent(replayKey, timestamp) != null) return null
    lanSeenPackets.entries.removeIf { now - it.value > LAN_PACKET_MAX_AGE_MS }

    val type = json.optString("type")
    if (type !in setOf("HELLO", "HERE", "MSG")) return null
    return LanPacket(
        type, deviceId, json.optString("deviceName").take(40).ifBlank { "Argos device" },
        json.optString("text").take(2000), timestamp, packetId
    )
}

private fun lanPeerSnapshot(ownId: String, now: Long): List<LanPeer> =
    lanPeerRegistry.values
        .filter { it.id != ownId && now - it.lastSeen <= LAN_PEER_TIMEOUT_MS }
        .sortedBy { it.name.lowercase() }

private fun sendLanPacket(
    socket: DatagramSocket, address: InetAddress, key: SecretKey,
    type: String, deviceId: String, deviceName: String, text: String
) {
    val bytes = encryptLanPacket(type, deviceId, deviceName, text, key)
    socket.send(DatagramPacket(bytes, bytes.size, address, LAN_MESSENGER_PORT))
}
