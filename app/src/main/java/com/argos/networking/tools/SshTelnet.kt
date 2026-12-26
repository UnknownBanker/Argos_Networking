package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.net.Socket
import java.nio.charset.StandardCharsets

@Composable
fun SshTelnetScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var protocol by remember { mutableStateOf("SSH") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var knownHosts by remember { mutableStateOf("") }
    var command by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("Connect to an authorized SSH or Telnet host to start a terminal session.") }
    var busy by remember { mutableStateOf(false) }
    var sshSession by remember { mutableStateOf<Session?>(null) }
    var telnetSocket by remember { mutableStateOf<Socket?>(null) }
    val connected = sshSession?.isConnected == true || telnetSocket?.isConnected == true && telnetSocket?.isClosed == false

    DisposableEffect(Unit) {
        onDispose {
            runCatching { sshSession?.disconnect() }
            runCatching { telnetSocket?.close() }
        }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("SSH / Telnet", style = MaterialTheme.typography.titleLarge)
        Text(
            "Open an interactive remote terminal on systems you own or are authorized to access. SSH verifies the server against the supplied known_hosts entry.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = protocol == "SSH", onClick = { if (!connected) { protocol = "SSH"; port = "" } }, label = { Text("SSH") }, enabled = !connected)
            FilterChip(selected = protocol == "Telnet", onClick = { if (!connected) { protocol = "Telnet"; port = "" } }, label = { Text("Telnet") }, enabled = !connected)
        }
        OutlinedTextField(host, { host = it }, label = { Text("Host / IP address") }, singleLine = true, enabled = !connected, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text("Port") }, singleLine = true, enabled = !connected, modifier = Modifier.fillMaxWidth())
        if (protocol == "SSH") {
            OutlinedTextField(username, { username = it }, label = { Text("Username") }, singleLine = true, enabled = !connected, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("Password") }, singleLine = true, enabled = !connected, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                knownHosts, { knownHosts = it },
                label = { Text("Trusted known_hosts entry") },
                placeholder = { Text("Paste the verified OpenSSH known_hosts line for this host") },
                minLines = 2, enabled = !connected, modifier = Modifier.fillMaxWidth()
            )
            Text(
                "SSH host-key verification is mandatory. Obtain and verify the host key fingerprint through a trusted channel before adding its known_hosts entry. Passwords are not saved.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                "Telnet sends data without encryption. Use only on trusted networks and only when the remote service requires it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(10.dp))
        if (!connected) {
            Button(
                onClick = {
                    val targetHost = host.trim()
                    val targetPort = port.toIntOrNull()
                    if (targetHost.isBlank() || targetPort == null || targetPort !in 1..65535) {
                        output = "Enter a valid host and port."
                        return@Button
                    }
                    if (protocol == "SSH" && (username.isBlank() || password.isBlank() || knownHosts.isBlank())) {
                        output = "SSH requires a username, password and a verified known_hosts entry."
                        return@Button
                    }
                    busy = true
                    output = "Connecting..."
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            try {
                                if (protocol == "SSH") {
                                    val knownHostsFile = java.io.File(context.filesDir, "ssh_known_hosts")
                                    knownHostsFile.writeText(knownHosts.trim() + "\n", Charsets.UTF_8)
                                    val jsch = JSch()
                                    jsch.setKnownHosts(knownHostsFile.absolutePath)
                                    val session = jsch.getSession(username.trim(), targetHost, targetPort!!)
                                    session.setPassword(password)
                                    session.setConfig("StrictHostKeyChecking", "yes")
                                    session.connect(10000)
                                    session
                                } else {
                                    Socket().apply { connect(InetSocketAddress(targetHost, targetPort!!), 10000); soTimeout = 1500 }
                                }
                            } catch (e: Exception) {
                                "Connection failed: ${e.message ?: e.javaClass.simpleName}"
                            }
                        }
                        when (result) {
                            is Session -> { sshSession = result; output = "SSH connected to $targetHost:$targetPort" }
                            is Socket -> {
                                telnetSocket = result
                                output = withContext(Dispatchers.IO) {
                                    runCatching { readTelnetOutput(result, 1200) }.getOrDefault("Telnet connected to $targetHost:$targetPort")
                                }.ifBlank { "Telnet connected to $targetHost:$targetPort" }
                            }
                            is String -> output = result
                        }
                        busy = false
                    }
                },
                enabled = !busy, modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Connecting..." else "Connect") }
        } else {
            Text("Connected to ${host.trim()}:${port}", color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                command, { command = it },
                label = { Text(if (protocol == "SSH") "Remote command" else "Terminal input") },
                placeholder = { Text(if (protocol == "SSH") "Enter a command, e.g. uname -a" else "Enter terminal text or a command") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val text = command
                    if (text.isBlank() || busy) return@Button
                    busy = true
                    command = ""
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            try {
                                val session = sshSession
                                if (session?.isConnected == true) {
                                    executeSshCommand(session, text)
                                } else {
                                    val socket = telnetSocket ?: error("Telnet connection is closed.")
                                    socket.getOutputStream().write((text + "\r\n").toByteArray(StandardCharsets.UTF_8))
                                    socket.getOutputStream().flush()
                                    readTelnetOutput(socket, 1000).ifBlank { "Input sent. No response received yet." }
                                }
                            } catch (e: Exception) {
                                "Terminal error: ${e.message ?: e.javaClass.simpleName}"
                            }
                        }
                        output = (output + "\n\n> " + text + "\n" + result).takeLast(12000)
                        busy = false
                    }
                },
                enabled = !busy && command.isNotBlank(), modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Waiting..." else if (protocol == "SSH") "Run Command" else "Send") }
            OutlinedButton(
                onClick = {
                    runCatching { sshSession?.disconnect() }
                    runCatching { telnetSocket?.close() }
                    sshSession = null
                    telnetSocket = null
                    output += "\n\nDisconnected."
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Disconnect") }
        }
        Spacer(Modifier.height(12.dp))
        Text("Terminal output", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Text(
                output,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}


private fun executeSshCommand(session: Session, command: String): String {
    val channel = session.openChannel("exec") as ChannelExec
    val errors = ByteArrayOutputStream()
    val stdout = ByteArrayOutputStream()
    channel.setCommand(command)
    channel.setErrStream(errors)

    return try {
        val stream = channel.inputStream
        channel.connect(10_000)
        val buffer = ByteArray(4096)
        val deadline = System.nanoTime() + 30_000_000_000L

        while (true) {
            val available = stream.available()
            if (available > 0) {
                val count = stream.read(buffer, 0, minOf(buffer.size, available))
                if (count > 0) stdout.write(buffer, 0, count)
            }

            if (channel.isClosed) {
                while (stream.available() > 0) {
                    val remaining = stream.available()
                    val count = stream.read(buffer, 0, minOf(buffer.size, remaining))
                    if (count > 0) stdout.write(buffer, 0, count)
                }
                break
            }

            if (System.nanoTime() >= deadline) {
                throw SocketTimeoutException("SSH command timed out after 30 seconds.")
            }
            Thread.sleep(50)
        }

        val result = stdout.toByteArray().toString(StandardCharsets.UTF_8) +
            errors.toByteArray().toString(StandardCharsets.UTF_8)
        result.ifBlank { "Command completed with no output." }
    } finally {
        channel.disconnect()
    }
}

private fun readTelnetOutput(socket: Socket, waitMillis: Long): String {
    val input = socket.getInputStream()
    val output = socket.getOutputStream()
    val text = StringBuilder()
    val deadline = System.currentTimeMillis() + waitMillis
    while (System.currentTimeMillis() < deadline && !socket.isClosed) {
        val available = input.available()
        if (available <= 0) {
            Thread.sleep(60)
            continue
        }
        val bytes = ByteArray(minOf(available, 4096))
        val count = input.read(bytes)
        if (count <= 0) break
        var index = 0
        while (index < count) {
            val value = bytes[index].toInt() and 0xff
            if (value == 255 && index + 1 < count) {
                val negotiation = bytes[index + 1].toInt() and 0xff
                if ((negotiation == 251 || negotiation == 253) && index + 2 < count) {
                    val option = bytes[index + 2]
                    output.write(byteArrayOf(255.toByte(), (if (negotiation == 251) 254 else 252).toByte(), option))
                    output.flush()
                    index += 3
                    continue
                }
                index += if (negotiation == 250) {
                    while (index + 1 < count && !(bytes[index] == 255.toByte() && bytes[index + 1] == 240.toByte())) index++
                    minOf(count, index + 2) - index
                } else 2
                continue
            }
            if (value == 10 || value == 13 || value in 32..126 || value >= 160) text.append(value.toChar())
            index++
        }
    }
    return text.toString().trim()
}
