package com.example.data.live

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom

internal object WebSocketFraming {
    const val OPCODE_CONTINUATION = 0x0
    const val OPCODE_TEXT = 0x1
    const val OPCODE_BINARY = 0x2
    const val OPCODE_CLOSE = 0x8
    const val OPCODE_PING = 0x9
    const val OPCODE_PONG = 0xA

    private const val WS_MAGIC_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
    private val secureRandom = SecureRandom()

    data class Frame(
        val opcode: Int,
        val payload: ByteArray
    ) {
        val text: String get() = payload.toString(Charsets.UTF_8)
    }

    fun generateClientKey(): String {
        val nonce = ByteArray(16)
        secureRandom.nextBytes(nonce)
        return encodeBase64(nonce)
    }

    fun computeAcceptKey(clientKey: String): String {
        val sha1 = MessageDigest.getInstance("SHA-1")
            .digest((clientKey.trim() + WS_MAGIC_GUID).toByteArray(Charsets.US_ASCII))
        return encodeBase64(sha1)
    }

    fun writeServerFrame(out: OutputStream, opcode: Int, payload: ByteArray) {
        val header = ByteArrayOutputStream(10)
        header.write(0x80 or (opcode and 0x0F))
        val len = payload.size
        when {
            len <= 125 -> header.write(len)
            len <= 65535 -> {
                header.write(126)
                header.write((len ushr 8) and 0xFF)
                header.write(len and 0xFF)
            }
            else -> {
                header.write(127)
                val len64 = len.toLong()
                for (shift in 56 downTo 0 step 8) {
                    header.write(((len64 ushr shift) and 0xFF).toInt())
                }
            }
        }
        synchronized(out) {
            out.write(header.toByteArray())
            if (payload.isNotEmpty()) {
                out.write(payload)
            }
            out.flush()
        }
    }

    fun writeClientFrame(out: OutputStream, opcode: Int, payload: ByteArray) {
        val mask = ByteArray(4)
        secureRandom.nextBytes(mask)
        val header = ByteArrayOutputStream(14)
        header.write(0x80 or (opcode and 0x0F))
        val len = payload.size
        when {
            len <= 125 -> header.write(0x80 or len)
            len <= 65535 -> {
                header.write(0x80 or 126)
                header.write((len ushr 8) and 0xFF)
                header.write(len and 0xFF)
            }
            else -> {
                header.write(0x80 or 127)
                val len64 = len.toLong()
                for (shift in 56 downTo 0 step 8) {
                    header.write(((len64 ushr shift) and 0xFF).toInt())
                }
            }
        }
        header.write(mask)
        val masked = ByteArray(len)
        for (i in 0 until len) {
            masked[i] = (payload[i].toInt() xor mask[i and 3].toInt()).toByte()
        }
        synchronized(out) {
            out.write(header.toByteArray())
            if (masked.isNotEmpty()) {
                out.write(masked)
            }
            out.flush()
        }
    }

    fun readFrame(input: InputStream, maxPayloadBytes: Int = 2 * 1024 * 1024): Frame? {
        val b0 = input.read()
        if (b0 == -1) return null
        val b1 = input.read()
        if (b1 == -1) return null

        val opcode = b0 and 0x0F
        val masked = (b1 and 0x80) != 0
        var length = (b1 and 0x7F).toLong()

        if (length == 126L) {
            val lenBytes = readExact(input, 2)
            length = (((lenBytes[0].toInt() and 0xFF) shl 8) or (lenBytes[1].toInt() and 0xFF)).toLong()
        } else if (length == 127L) {
            val lenBytes = readExact(input, 8)
            var v = 0L
            for (i in 0 until 8) {
                v = (v shl 8) or (lenBytes[i].toInt() and 0xFF).toLong()
            }
            length = v
        }

        if (length < 0 || length > maxPayloadBytes) {
            throw IllegalStateException("Frame payload exceeds limit: $length")
        }

        val maskKey = if (masked) readExact(input, 4) else null
        val payload = if (length > 0) readExact(input, length.toInt()) else ByteArray(0)
        if (maskKey != null) {
            for (i in payload.indices) {
                payload[i] = (payload[i].toInt() xor maskKey[i and 3].toInt()).toByte()
            }
        }
        return Frame(opcode = opcode, payload = payload)
    }

    private fun readExact(input: InputStream, count: Int): ByteArray {
        val buf = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = input.read(buf, offset, count - offset)
            if (read == -1) throw EOFException("Unexpected EOF while reading WebSocket frame")
            offset += read
        }
        return buf
    }

    private const val BASE64_TABLE = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun encodeBase64(data: ByteArray): String {
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val has1 = i + 1 < data.size
            val has2 = i + 2 < data.size
            val b1 = if (has1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (has2) data[i + 2].toInt() and 0xFF else 0

            out.append(BASE64_TABLE[(b0 ushr 2) and 0x3F])
            out.append(BASE64_TABLE[((b0 and 0x03) shl 4) or ((b1 ushr 4) and 0x0F)])
            out.append(if (has1) BASE64_TABLE[((b1 and 0x0F) shl 2) or ((b2 ushr 6) and 0x03)] else '=')
            out.append(if (has2) BASE64_TABLE[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }
}
