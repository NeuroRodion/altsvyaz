package ru.neurorodion.altsvyaz.net

import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.IOException
import java.net.Socket
import java.net.URLEncoder
import javax.net.ssl.SSLSocket

/**
 * Живое WebSocket-соединение с сервером АльтСвязь (wss://.../ws?user_key=...&token=...).
 *
 *  • Автопереподключение каждые 2 секунды.
 *  • Мгновенно доставляет события сервера: new_message / message, typing,
 *    call_invite, call_declined.
 *  • Реализован на стандартных SSLSocket/Socket без внешних зависимостей (RFC 6455).
 */
object RealtimeClient {
    data class Event(val type: String, val json: JSONObject)

    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 128)
    val events: SharedFlow<Event> = _events

    // Чат-события доставляем на главный поток сразу, без ожидания кадра,
    // чтобы «печатает...» и новые сообщения перерисовывались менее чем за 50 мс.
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    var connected: Boolean = false
        private set

    @Volatile
    private var running = false
    private var worker: Thread? = null

    @Volatile
    private var socket: Socket? = null

    @Volatile
    private var currentOut: java.io.OutputStream? = null
    private val writeLock = Any()

    /** Мгновенная отправка JSON-события в открытый WebSocket (например, {"type":"typing","to":...}). */
    fun sendJson(json: JSONObject): Boolean {
        if (!connected) return false
        val out = currentOut ?: return false
        return try {
            synchronized(writeLock) {
                writeFrame(out, 0x1, json.toString().toByteArray(Charsets.UTF_8))
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Запускает соединение (идемпотентно). */
    @Synchronized
    fun start(userKey: String, token: String) {
        if (userKey.isBlank()) return
        if (running) return
        running = true
        worker = Thread({ loop(userKey, token) }, "AltSvyaz-WS").apply {
            isDaemon = true
            start()
        }
    }

    /** Останавливает соединение (при выходе из аккаунта). */
    @Synchronized
    fun stop() {
        running = false
        try { socket?.close() } catch (_: Exception) { }
        socket = null
        currentOut = null
        connected = false
        worker = null
    }

    private fun loop(userKey: String, token: String) {
        while (running) {
            try {
                connectOnce(userKey, token)
            } catch (e: Exception) {
                if (running) Log.d("AltSvyaz.WS", "reconnect: ${e.message}")
            }
            connected = false
            currentOut = null
            try { socket?.close() } catch (_: Exception) { }
            socket = null
            if (!running) break
            try { Thread.sleep(2000) } catch (_: InterruptedException) { break }
        }
        connected = false
    }

    private fun connectOnce(userKey: String, token: String) {
        val base = Config.API_BASE
        val secure = base.startsWith("https", ignoreCase = true)
        val hostPort = base.substringAfter("://").substringBefore("/")
        val host = hostPort.substringBefore(":")
        val port = hostPort.substringAfter(":", "").toIntOrNull() ?: if (secure) 443 else 80
        val raw: Socket = if (secure) {
            javax.net.ssl.SSLSocketFactory.getDefault().createSocket(host, port) as SSLSocket
        } else {
            Socket(host, port)
        }
        raw.tcpNoDelay = true
        raw.soTimeout = 0
        socket = raw
        val keyBytes = ByteArray(16)
        java.security.SecureRandom().nextBytes(keyBytes)
        val wsKey = android.util.Base64.encodeToString(keyBytes, android.util.Base64.NO_WRAP)
        val path = "/ws?user_key=" + URLEncoder.encode(userKey, "UTF-8") +
            "&token=" + URLEncoder.encode(token, "UTF-8")
        val out = raw.getOutputStream()
        val request = buildString {
            append("GET ").append(path).append(" HTTP/1.1\r\n")
            append("Host: ").append(host).append("\r\n")
            append("Upgrade: websocket\r\n")
            append("Connection: Upgrade\r\n")
            append("Sec-WebSocket-Key: ").append(wsKey).append("\r\n")
            append("Sec-WebSocket-Version: 13\r\n")
            append("User-Agent: AltSvyaz/2.0.6\r\n")
            append("\r\n")
        }
        out.write(request.toByteArray(Charsets.UTF_8))
        out.flush()

        val input = BufferedInputStream(raw.getInputStream())
        // Читаем HTTP-заголовки ответа до пустой строки.
        val header = StringBuilder()
        while (true) {
            val c = input.read()
            if (c < 0) throw IOException("ws eof")
            header.append(c.toChar())
            if (header.endsWith("\r\n\r\n")) break
            if (header.length > 8192) throw IOException("ws header too long")
        }
        if (!header.contains(" 101 ")) throw IOException("ws handshake failed")
        currentOut = out
        connected = true

        // Цикл чтения фреймов.
        while (running) {
            val b0 = input.read()
            if (b0 < 0) break
            val b1 = input.read()
            if (b1 < 0) break
            val opcode = b0 and 0x0F
            val masked = (b1 and 0x80) != 0
            var len = (b1 and 0x7F).toLong()
            if (len == 126L) {
                val hi = input.read(); val lo = input.read()
                if (hi < 0 || lo < 0) break
                len = ((hi shl 8) or lo).toLong()
            } else if (len == 127L) {
                var l = 0L
                for (i in 0 until 8) { val b = input.read(); if (b < 0) return; l = (l shl 8) or b.toLong() }
                len = l
            }
            val mask = if (masked) ByteArray(4).also { m -> for (i in 0 until 4) { m[i] = input.read().toByte() } } else null
            if (len > 8 * 1024 * 1024) throw IOException("ws frame too big")
            val payload = ByteArray(len.toInt())
            var off = 0
            while (off < payload.size) {
                val r = input.read(payload, off, payload.size - off)
                if (r < 0) throw IOException("ws eof")
                off += r
            }
            if (mask != null) {
                for (i in payload.indices) payload[i] = (payload[i].toInt() xor mask[i % 4].toInt()).toByte()
            }
            when (opcode) {
                0x1 -> {
                    try {
                        val json = JSONObject(String(payload, Charsets.UTF_8))
                        val type = json.optString("type", "")
                        if (type.isNotEmpty()) {
                            val ev = Event(type, json)
                            if (type == "typing" || type == "typing_stop" ||
                                type == "new_message" || type == "message"
                            ) {
                                mainHandler.post { _events.tryEmit(ev) }
                            } else {
                                _events.tryEmit(ev)
                            }
                        }
                    } catch (_: Exception) { }
                }
                0x9 -> { // ping → pong
                    synchronized(writeLock) {
                        try { writeFrame(out, 0xA, payload) } catch (_: Exception) { }
                    }
                }
                0x8 -> return // close
                else -> { /* pong / continuation / binary */ }
            }
        }
    }

    private fun writeFrame(out: java.io.OutputStream, opcode: Int, payload: ByteArray) {
        out.write(0x80 or opcode)
        val len = payload.size
        when {
            len < 126 -> out.write(0x80 or len)
            len < 65536 -> {
                out.write(0x80 or 126)
                out.write((len shr 8) and 0xFF)
                out.write(len and 0xFF)
            }
            else -> {
                out.write(0x80 or 127)
                for (i in 7 downTo 0) out.write(((len.toLong() shr (i * 8)) and 0xFF).toInt())
            }
        }
        out.write(byteArrayOf(0, 0, 0, 0))
        out.write(payload)
        out.flush()
    }
}
