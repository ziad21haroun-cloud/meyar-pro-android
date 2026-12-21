package com.meyarpro.app

import android.content.Context
import android.net.wifi.WifiManager
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

object LocalWebServer {
    private var socket: ServerSocket? = null
    private val running = AtomicBoolean(false)
    private var worker: Thread? = null

    fun isRunning(): Boolean = running.get() && socket?.isClosed == false

    fun start(context: Context, port: Int, requireAuth: Boolean, username: String, password: String) {
        if (isRunning()) return
        val server = ServerSocket()
        server.reuseAddress = true
        server.bind(InetSocketAddress("0.0.0.0", port.coerceIn(1024, 65535)))
        socket = server
        running.set(true)
        worker = thread(name = "meyar-local-web", start = true, isDaemon = true) {
            try {
                while (running.get()) {
                    val client = try {
                        server.accept()
                    } catch (_: Exception) {
                        break
                    }
                    thread(name = "meyar-local-request", start = true, isDaemon = true) {
                        handleClient(client, context, requireAuth, username, password)
                    }
                }
            } finally {
                running.set(false)
            }
        }
    }

    fun stop() {
        running.set(false)
        socket?.close()
        socket = null
        worker = null
    }

    fun portOrNull(): Int? = socket?.takeIf { it.isBound }?.localPort

    fun localAddress(context: Context): String {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val ip = wifi?.connectionInfo?.ipAddress ?: 0
        if (ip == 0) return "127.0.0.1"
        return "${ip and 0xff}.${ip shr 8 and 0xff}.${ip shr 16 and 0xff}.${ip shr 24 and 0xff}"
    }

    private fun handleClient(
        client: Socket,
        context: Context,
        requireAuth: Boolean,
        username: String,
        password: String
    ) {
        client.use { socket ->
            socket.soTimeout = 5000
            val input = socket.getInputStream().bufferedReader(StandardCharsets.UTF_8)
            val requestLine = input.readLine() ?: return
            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = input.readLine() ?: break
                if (line.isBlank()) break
                val separator = line.indexOf(':')
                if (separator > 0) {
                    headers[line.substring(0, separator).trim().lowercase()] =
                        line.substring(separator + 1).trim()
                }
            }
            val path = requestLine.split(" ").getOrNull(1)?.substringBefore('?') ?: "/"

            if (requireAuth) {
                val authorization = headers["authorization"]
                val expected = "Basic " + android.util.Base64.encodeToString(
                    "$username:$password".toByteArray(StandardCharsets.UTF_8),
                    android.util.Base64.NO_WRAP
                )
                if (authorization != expected) {
                    writeResponse(
                        socket,
                        "401 Unauthorized",
                        "text/plain; charset=utf-8",
                        "المصادقة مطلوبة",
                        "WWW-Authenticate: Basic realm=\"معيار برو\"\r\n"
                    )
                    return
                }
            }

            if (path == "/api/status") {
                val json = """{"app":"MEYAR PRO","status":"running","mode":"read-only"}"""
                writeResponse(socket, "200 OK", "application/json; charset=utf-8", json)
            } else {
                val html = """
                    <!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8">
                    <title>معيار برو</title><style>
                    body{font-family:sans-serif;background:#f5f7f6;color:#202a27;padding:24px}
                    .card{background:white;border:1px solid #dfe5e2;border-radius:14px;padding:20px;max-width:520px}
                    h1{color:#176b57}.badge{color:#176b57;font-weight:bold}
                    </style><body><div class="card"><h1>معيار برو</h1>
                    <p class="badge">الخادم المحلي - وضع القراءة والطباعة الآمنة</p>
                    <p>واجهة عرض من جانب الجهاز فقط. لا تتوفر أوامر تعديل من هذا الخادم.</p>
                    <a href="/api/status">حالة الخادم</a></div></body></html>
                """.trimIndent()
                writeResponse(socket, "200 OK", "text/html; charset=utf-8", html)
            }
        }
    }

    private fun writeResponse(
        socket: Socket,
        status: String,
        contentType: String,
        body: String,
        extraHeaders: String = ""
    ) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val response = "HTTP/1.1 $status\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n" +
            "Cache-Control: no-store\r\n" +
            extraHeaders +
            "\r\n"
        socket.getOutputStream().write(response.toByteArray(StandardCharsets.UTF_8))
        socket.getOutputStream().write(bytes)
        socket.getOutputStream().flush()
    }
}
