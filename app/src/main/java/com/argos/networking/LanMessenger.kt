package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketException
import android.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val LAN_MESSENGER_PORT = 45454
private const val LAN_DISCOVERY_INTERVAL_MS = 5000L
private const val LAN_PEER_TIMEOUT_MS = 20000L

private data class LanPeer(
    val id: String,
    val name: String,
    val address: String,
    val lastSeen: Long
)

private data class LanChatMessage(
    val id: String,
    val sender: String,
    val text: String,
    val receivedAt: Long
)

@Composable
fun LanMessengerScreen() {
    val scope = rememberCoroutineScope()
    val deviceId = remember { UUID.randomUUID().toString() }
    var deviceName by remember { mutableStateOf("Argos device") }
    var draft by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(emptyList<LanChatMessage>()) }
    var peers by remember { mutableStateOf(emptyList<LanPeer>()) }
    var status by remember { mutableStateOf("Starting local network listener…") }
    var listenerSocket by remember { mutableStateOf<DatagramSocket?>(null) }
    var socketReady by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val socket = DatagramSocket(null)
        val bound = runCatching {
            socket.reuseAddress = true
            socket.broadcast = true
            socket.soTimeout = 1000
            socket.bind(InetSocketAddress(LAN_MESSENGER_PORT))
        }.isSuccess
        if (!bound) socket.close()
        listenerSocket = socket
        socketReady = bound
        status = if (bound) "Listening for Argos devices on the local network"
            else "Could not open the LAN Messenger port."
        val receiveThread = Thread {
            val buffer = ByteArray(8192)
            while (!socket.isClosed) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val fields = packet.data.copyOfRange(packet.offset, packet.offset + packet.length)
                        .toString(Charsets.UTF_8).split("|", limit = 5)
                    if (fields.size < 3 || fields[1] == deviceId) continue
                    val senderId = fields[1]
                    val senderName = decodeLanField(fields[2]).take(40).ifBlank { "Argos device" }
                    val senderAddress = packet.address.hostAddress ?: continue
                    val seenAt = System.currentTimeMillis()
                    if (lanPeerRegistry.size >= 100) {
                        lanPeerRegistry.entries.removeIf { seenAt - it.value.lastSeen > LAN_PEER_TIMEOUT_MS }
                    }
                    if (lanPeerRegistry.size < 100 || lanPeerRegistry.containsKey(senderId)) {
                        lanPeerRegistry[senderId] = LanPeer(senderId, senderName, senderAddress, seenAt)
                    }
                    when (fields[0]) {
                        "HELLO" -> sendLanPacket(socket, packet.address, "HERE|$deviceId|QXJnb3MgZGV2aWNl")
                        "HERE" -> Unit
                        "MSG" -> {
                            val text = decodeLanField(fields.getOrElse(3) { "" }).take(2000)
                            if (text.isNotBlank()) {
                                val message = LanChatMessage(UUID.randomUUID().toString(), senderName, text, seenAt)
                                synchronized(lanMessageLock) {
                                    if (lanIncomingMessages.size >= 200) lanIncomingMessages.removeAt(0)
                                    lanIncomingMessages.add(message)
                                }
                            }
                        }
                    }
                } catch (_: java.net.SocketTimeoutException) {
                    // Keep the listener responsive to disposal.
                } catch (_: SocketException) {
                    break
                } catch (_: Exception) {
                    // Ignore malformed or unrelated LAN datagrams.
                }
            }
        }.apply { name = "Argos-LAN-Messenger"; isDaemon = true; start() }

        onDispose {
            socket.close()
            receiveThread.interrupt()
            lanPeerRegistry.entries.removeIf { System.currentTimeMillis() - it.value.lastSeen > LAN_PEER_TIMEOUT_MS }
            listenerSocket = null
            socketReady = false
        }
    }

    LaunchedEffect(socketReady, deviceName) {
        val socket = listenerSocket ?: return@LaunchedEffect
        if (!socketReady) return@LaunchedEffect
        while (isActive && !socket.isClosed) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val broadcast = InetAddress.getByName("255.255.255.255")
                    sendLanPacket(socket, broadcast, "HELLO|$deviceId|${encodeLanField(deviceName)}")
                }
            }
            delay(LAN_DISCOVERY_INTERVAL_MS)
            val now = System.currentTimeMillis()
            val incoming = synchronized(lanMessageLock) {
                lanIncomingMessages.toList().also { lanIncomingMessages.clear() }
            }
            if (incoming.isNotEmpty()) messages = (messages + incoming).takeLast(200)
            peers = lanPeerSnapshot(deviceId, now)
        }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("LAN Messenger", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            "Discover other Argos devices on the same local network and exchange group messages. No internet service is used.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = deviceName,
            onValueChange = { deviceName = it.take(40) },
            label = { Text("Your device name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Text("Nearby Argos devices", style = MaterialTheme.typography.titleMedium)
        if (peers.isEmpty()) {
            Text("No peers discovered yet. Other devices must open LAN Messenger on the same Wi-Fi or Ethernet network.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            peers.forEach { peer ->
                ListItem(
                    headlineContent = { Text(peer.name) },
                    supportingContent = { Text(peer.address) }
                )
            }
        }
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        Text("LAN group chat", style = MaterialTheme.typography.titleMedium)
        if (messages.isEmpty()) {
            Text("Messages from discovered Argos devices will appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                if (text.isNotEmpty() && socket != null && !socket.isClosed) {
                    draft = ""
                    scope.launch {
                        val sent = withContext(Dispatchers.IO) {
                            runCatching {
                                sendLanPacket(
                                    socket,
                                    InetAddress.getByName("255.255.255.255"),
                                    "MSG|$deviceId|${encodeLanField(deviceName)}|${encodeLanField(text)}"
                                )
                            }.isSuccess
                        }
                        if (sent) {
                            messages = (messages + LanChatMessage(UUID.randomUUID().toString(), "You", text, System.currentTimeMillis())).takeLast(200)
                        } else {
                            status = "Message could not be sent. Check local network permission and Wi-Fi."
                        }
                    }
                }
            },
            enabled = draft.isNotBlank() && socketReady,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Send to LAN") }
        Spacer(Modifier.height(8.dp))
        Text(
            "Messages are broadcast to the local subnet and are not encrypted. Use only on a trusted network. Devices must have LAN Messenger open; router client isolation may block discovery.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

private val lanMessageLock = Any()
private val lanIncomingMessages = mutableListOf<LanChatMessage>()
private val lanPeerRegistry = ConcurrentHashMap<String, LanPeer>()

private fun lanPeerSnapshot(ownId: String, now: Long): List<LanPeer> {
    return lanPeerRegistry.values.filter { it.id != ownId && now - it.lastSeen <= LAN_PEER_TIMEOUT_MS }
        .sortedBy { it.name.lowercase() }
}

private fun sendLanPacket(socket: DatagramSocket, address: InetAddress, message: String) {
    val bytes = message.toByteArray(Charsets.UTF_8)
    socket.send(DatagramPacket(bytes, bytes.size, address, LAN_MESSENGER_PORT))
}

private fun encodeLanField(value: String): String =
    Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

private fun decodeLanField(value: String): String =
    runCatching { String(Base64.decode(value, Base64.DEFAULT), Charsets.UTF_8) }.getOrDefault("")
