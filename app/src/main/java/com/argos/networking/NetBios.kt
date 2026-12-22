package com.argos.networking

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlinx.coroutines.CancellationException

object NetBios {

    private const val PORT = 137
    private const val TIMEOUT_MS = 500
    private const val TRANSACTION_ID = 0x1234

    private val REQ: ByteArray = byteArrayOf(
        0x12, 0x34, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0x20
    ) + "CKAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA".toByteArray() +
        byteArrayOf(0, 0, 0x21, 0, 1)

    // Returns computer name and MAC from a NetBIOS node-status reply.
    fun query(ip: String): Pair<String?, String?>? {
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = TIMEOUT_MS

                val address = InetAddress.getByName(ip)
                socket.send(
                    DatagramPacket(REQ, REQ.size, address, PORT)
                )

                val buffer = ByteArray(1024)
                val packet = DatagramPacket(buffer, buffer.size)
                socket.receive(packet)

                parseResponse(packet.data, packet.length)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun parseResponse(
        data: ByteArray,
        length: Int
    ): Pair<String?, String?>? {

        if (length < 12) return null

        // Validate transaction ID, response flag and response code.
        if (readU16(data, 0) != TRANSACTION_ID) return null

        val flags = readU16(data, 2)
        if ((flags and 0x8000) == 0) return null
        if ((flags and 0x000F) != 0) return null

        val answerCount = readU16(data, 6)
        val questionCount = readU16(data, 4)

        var offset = 12

        // Skip DNS questions.
        repeat(questionCount) {
            offset = skipDnsName(data, offset, length)
                ?: return null

            if (offset + 4 > length) return null
            offset += 4
        }

        // Find the NetBIOS node-status answer.
        repeat(answerCount) {
            offset = skipDnsName(data, offset, length)
                ?: return null

            if (offset + 10 > length) return null

            val type = readU16(data, offset)
            val recordClass = readU16(data, offset + 2)
            val dataLength = readU16(data, offset + 8)

            offset += 10

            if (offset + dataLength > length) return null

            if (type == 0x0021 && recordClass == 0x0001) {
                return parseNodeStatus(data, offset, dataLength)
            }

            offset += dataLength
        }

        return null
    }

    private fun parseNodeStatus(
        data: ByteArray,
        offset: Int,
        dataLength: Int
    ): Pair<String?, String?>? {

        if (dataLength < 1) return null

        val nameCount = data[offset].toInt() and 0xFF
        val requiredLength = 1 + nameCount * 18 + 6

        if (requiredLength > dataLength) return null

        var name: String? = null

        for (i in 0 until nameCount) {
            val nameOffset = offset + 1 + i * 18

            val suffix = data[nameOffset + 15].toInt() and 0xFF
            val group = (data[nameOffset + 16].toInt() and 0x80) != 0

            if (name == null && suffix == 0 && !group) {
                val value = String(
                    data,
                    nameOffset,
                    15,
                    Charsets.US_ASCII
                ).trim()

                if (value.isNotEmpty()) {
                    name = value
                }
            }
        }

        val macOffset = offset + 1 + nameCount * 18

        val macBytes = data.copyOfRange(macOffset, macOffset + 6)
        val mac = macBytes.joinToString(":") {
            "%02X".format(it.toInt() and 0xFF)
        }.takeIf { it != "00:00:00:00:00:00" }

        return Pair(name, mac)
    }

    // Returns the offset after a DNS name, including compressed names.
    private fun skipDnsName(
        data: ByteArray,
        start: Int,
        length: Int
    ): Int? {

        var offset = start
        var steps = 0

        while (offset < length && steps++ < 128) {
            val value = data[offset].toInt() and 0xFF

            if (value == 0) {
                return offset + 1
            }

            // DNS compression pointer.
            if ((value and 0xC0) == 0xC0) {
                if (offset + 1 >= length) return null
                return offset + 2
            }

            // Invalid label type.
            if ((value and 0xC0) != 0) return null

            offset += value + 1
        }

        return null
    }

    private fun readU16(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0xFF) shl 8) or
            (data[offset + 1].toInt() and 0xFF)
    }
}
