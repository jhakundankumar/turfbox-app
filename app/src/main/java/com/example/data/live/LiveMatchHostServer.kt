package com.example.data.live

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Strictly READ-ONLY local live match server for Android Wi-Fi / Personal Hotspot.
 *
 * Security / Access model:
 * - Only supports read-only `GET /live` (WebSocket stream) and `GET /snapshot` (HTTP JSON).
 * - Rejects all POST/PUT/PATCH/DELETE methods with HTTP 405 (`READ_ONLY_SERVER`).
 * - Rejects all incoming WebSocket text/binary client messages with a `READ_ONLY` error frame
 *   and never mutates match state.
 */
class LiveMatchHostServer(
    private val context: Context? = null,
    private val preferredPort: Int = LiveNetworkConfig.PREFERRED_WS_PORT,
    private val enableUdpDiscovery: Boolean = true,
    private val enableNsd: Boolean = true,
    val broadcastId: String = UUID.randomUUID().toString().replace("-", "").take(8).uppercase(),
    private val onViewerCountChanged: (Int) -> Unit = {}
) {
    private val running = AtomicBoolean(false)
    private val latestSnapshot = AtomicReference<LiveSpectatorSnapshot?>(null)
    private val viewers = ConcurrentHashMap<String, ViewerSession>()

    private var scope: CoroutineScope? = null
    private var serverSocket: ServerSocket? = null
    private var udpSocket: DatagramSocket? = null
    private var nsdManager: NsdManager? = null
    private var nsdRegListener: NsdManager.RegistrationListener? = null

    @Volatile
    var boundPort: Int = 0
        private set

    val viewerCount: Int
        get() = viewers.size

    private class ViewerSession(
        val id: String,
        val socket: Socket,
        val output: OutputStream
    ) {
        fun sendText(text: String): Boolean = runCatching {
            WebSocketFraming.writeServerFrame(
                output,
                WebSocketFraming.OPCODE_TEXT,
                text.toByteArray(Charsets.UTF_8)
            )
            true
        }.getOrDefault(false)

        fun sendPing(): Boolean = runCatching {
            WebSocketFraming.writeServerFrame(output, WebSocketFraming.OPCODE_PING, ByteArray(0))
            true
        }.getOrDefault(false)

        fun sendPong(payload: ByteArray): Boolean = runCatching {
            WebSocketFraming.writeServerFrame(output, WebSocketFraming.OPCODE_PONG, payload)
            true
        }.getOrDefault(false)

        fun closeQuietly() {
            runCatching {
                WebSocketFraming.writeServerFrame(output, WebSocketFraming.OPCODE_CLOSE, ByteArray(0))
            }
            runCatching { socket.close() }
        }
    }

    fun start(initialSnapshot: LiveSpectatorSnapshot): Result<Int> {
        if (!running.compareAndSet(false, true)) {
            return Result.success(boundPort)
        }
        latestSnapshot.set(initialSnapshot.copy(broadcastId = broadcastId, viewerCount = 0))

        return runCatching {
            val srv = bindServerSocket(preferredPort)
            serverSocket = srv
            boundPort = srv.localPort

            val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            scope = serverScope

            // 1. Accept incoming TCP/WebSocket viewer connections
            serverScope.launch { acceptLoop(srv) }

            // 2. Keepalive ping loop to detect dropped spectators quickly
            serverScope.launch { pingLoop() }

            // 3. Hybrid UDP discovery broadcaster + probe responder
            if (enableUdpDiscovery) {
                startUdpDiscovery(serverScope)
            }

            // 4. Android NSD (mDNS) registration for standard Wi-Fi LANs
            if (enableNsd && context != null) {
                registerNsdService(context, boundPort)
            }

            boundPort
        }.onFailure {
            stop()
        }
    }

    fun updateSnapshot(snapshot: LiveSpectatorSnapshot) {
        if (!running.get()) return
        val stamped = snapshot.copy(
            broadcastId = broadcastId,
            viewerCount = viewers.size
        )
        latestSnapshot.set(stamped)
        val frameJson = LiveBroadcastCodec.encodeSnapshotMessage(stamped)
        scope?.launch {
            broadcastTextToViewers(frameJson)
            if (enableUdpDiscovery) {
                sendUdpBeaconOnce()
            }
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return

        // Notify spectators cleanly that broadcast ended
        val endedMsg = LiveBroadcastCodec.encodeEndedMessage(broadcastId)
        viewers.values.forEach { session ->
            session.sendText(endedMsg)
            session.closeQuietly()
        }
        viewers.clear()
        onViewerCountChanged(0)

        // Send immediate UDP BYE so Live Matches lists clear instantly
        if (enableUdpDiscovery) {
            runCatching {
                val byeBytes = LiveBroadcastCodec.encodeByePacket(broadcastId).toByteArray(Charsets.UTF_8)
                DatagramSocket().use { ds ->
                    ds.broadcast = true
                    LiveWifiNetworkHelper.getBroadcastAddresses().forEach { addr ->
                        runCatching {
                            ds.send(DatagramPacket(byeBytes, byeBytes.size, addr, LiveNetworkConfig.UDP_DISCOVERY_PORT))
                        }
                    }
                }
            }
        }

        unregisterNsdService()
        runCatching { udpSocket?.close() }
        udpSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        scope?.cancel()
        scope = null
        boundPort = 0
    }

    private fun bindServerSocket(preferred: Int): ServerSocket {
        if (preferred > 0) {
            runCatching {
                return ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(preferred))
                }
            }
        }
        return ServerSocket().apply {
            reuseAddress = true
            bind(InetSocketAddress(0))
        }
    }

    private suspend fun acceptLoop(srv: ServerSocket) {
        while (running.get() && !srv.isClosed) {
            val client = runCatching { srv.accept() }.getOrNull() ?: continue
            scope?.launch { handleClientSocket(client) }
        }
    }

    private fun handleClientSocket(socket: Socket) {
        runCatching {
            socket.tcpNoDelay = true
            socket.soTimeout = 15_000
            val input = BufferedInputStream(socket.getInputStream())
            val output = socket.getOutputStream()

            val headerLines = readHttpHeaders(input)
            if (headerLines.isEmpty()) {
                socket.close()
                return
            }

            val requestLineParts = headerLines.first().split(" ")
            val method = requestLineParts.getOrNull(0)?.uppercase() ?: ""
            val rawPath = requestLineParts.getOrNull(1) ?: "/"
            val path = rawPath.substringBefore("?")

            // STRICT READ-ONLY ENFORCEMENT AT SERVER/API LEVEL
            if (method != "GET") {
                writeHttpResponse(
                    output = output,
                    status = "405 Method Not Allowed",
                    contentType = "application/json; charset=utf-8",
                    body = """{"error":"READ_ONLY_SERVER","message":"Live match broadcast is strictly read-only."}"""
                )
                socket.close()
                return
            }

            val headers = mutableMapOf<String, String>()
            headerLines.drop(1).forEach { line ->
                val idx = line.indexOf(':')
                if (idx > 0) {
                    headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                }
            }

            val isWsUpgrade = headers["upgrade"]?.equals("websocket", ignoreCase = true) == true &&
                !headers["sec-websocket-key"].isNullOrBlank()

            when {
                isWsUpgrade && (path == "/live" || path == "/ws" || path == "/") -> {
                    val wsKey = headers["sec-websocket-key"]!!
                    val acceptKey = WebSocketFraming.computeAcceptKey(wsKey)
                    val handshake = buildString {
                        append("HTTP/1.1 101 Switching Protocols\r\n")
                        append("Upgrade: websocket\r\n")
                        append("Connection: Upgrade\r\n")
                        append("Sec-WebSocket-Accept: $acceptKey\r\n")
                        append("X-TurfBox-Access: read-only\r\n")
                        append("\r\n")
                    }
                    output.write(handshake.toByteArray(Charsets.US_ASCII))
                    output.flush()
                    socket.soTimeout = 35_000
                    serveViewerWebSocket(socket, input, output)
                }
                path == "/" || path == "/index.html" -> {
                    writeHttpResponse(
                        output = output,
                        status = "200 OK",
                        contentType = "text/html; charset=utf-8",
                        body = LiveWebScoreboardHtml.HTML
                    )
                    socket.close()
                }
                path == "/snapshot" || path == "/status" -> {
                    val snap = latestSnapshot.get()
                    if (snap == null) {
                        writeHttpResponse(output, "503 Service Unavailable", "application/json", """{"error":"NO_SNAPSHOT"}""")
                    } else {
                        val json = LiveBroadcastCodec.encodeSnapshotJson(snap.copy(viewerCount = viewers.size))
                        writeHttpResponse(output, "200 OK", "application/json; charset=utf-8", json)
                    }
                    socket.close()
                }
                else -> {
                    writeHttpResponse(output, "404 Not Found", "application/json", """{"error":"NOT_FOUND"}""")
                    socket.close()
                }
            }
        }.onFailure {
            runCatching { socket.close() }
        }
    }

    private fun serveViewerWebSocket(socket: Socket, input: BufferedInputStream, output: OutputStream) {
        val sessionId = UUID.randomUUID().toString()
        val session = ViewerSession(sessionId, socket, output)
        viewers[sessionId] = session
        notifyViewerCount()

        try {
            // Immediately push latest snapshot on connect
            latestSnapshot.get()?.let { snap ->
                val msg = LiveBroadcastCodec.encodeSnapshotMessage(snap.copy(viewerCount = viewers.size))
                session.sendText(msg)
            }

            // Read loop: ONLY handle Ping/Pong/Close. Strictly reject any client mutation frames!
            while (running.get() && !socket.isClosed) {
                val frame = WebSocketFraming.readFrame(input) ?: break
                when (frame.opcode) {
                    WebSocketFraming.OPCODE_PING -> session.sendPong(frame.payload)
                    WebSocketFraming.OPCODE_PONG -> Unit
                    WebSocketFraming.OPCODE_CLOSE -> break
                    WebSocketFraming.OPCODE_TEXT,
                    WebSocketFraming.OPCODE_BINARY -> {
                        // Enforce strict read-only protocol at server level: never process mutations
                        session.sendText(LiveBroadcastCodec.encodeReadOnlyRejectionMessage())
                    }
                }
            }
        } catch (_: Exception) {
            // Viewer disconnected or timed out
        } finally {
            viewers.remove(sessionId)
            runCatching { socket.close() }
            notifyViewerCount()
        }
    }

    private fun notifyViewerCount() {
        val count = viewers.size
        onViewerCountChanged(count)
        latestSnapshot.get()?.let { current ->
            latestSnapshot.set(current.copy(viewerCount = count))
        }
    }

    private fun broadcastTextToViewers(text: String) {
        val deadIds = mutableListOf<String>()
        viewers.forEach { (id, session) ->
            if (!session.sendText(text)) {
                deadIds.add(id)
            }
        }
        if (deadIds.isNotEmpty()) {
            deadIds.forEach { id ->
                viewers.remove(id)?.closeQuietly()
            }
            notifyViewerCount()
        }
    }

    private suspend fun pingLoop() {
        while (running.get()) {
            delay(10_000)
            val deadIds = mutableListOf<String>()
            viewers.forEach { (id, session) ->
                if (!session.sendPing()) {
                    deadIds.add(id)
                }
            }
            if (deadIds.isNotEmpty()) {
                deadIds.forEach { id ->
                    viewers.remove(id)?.closeQuietly()
                }
                notifyViewerCount()
            }
        }
    }

    private fun startUdpDiscovery(serverScope: CoroutineScope) {
        // Periodic beacon broadcaster
        serverScope.launch {
            while (isActive && running.get()) {
                sendUdpBeaconOnce()
                delay(1_500)
            }
        }

        // Listener for direct UDP DISCOVER probes from spectators (including Hotspot Gateway probes)
        serverScope.launch {
            runCatching {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(LiveNetworkConfig.UDP_DISCOVERY_PORT))
                    soTimeout = 2_000
                }
                udpSocket = sock
                val buf = ByteArray(2048)
                while (isActive && running.get() && !sock.isClosed) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(packet)
                        val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        if (LiveBroadcastCodec.isDiscoverProbe(raw)) {
                            val snap = latestSnapshot.get() ?: continue
                            val replyBytes = LiveBroadcastCodec.encodeBeaconPacket(
                                snap.copy(viewerCount = viewers.size),
                                boundPort
                            ).toByteArray(Charsets.UTF_8)
                            val reply = DatagramPacket(replyBytes, replyBytes.size, packet.address, packet.port)
                            runCatching { sock.send(reply) }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        // Normal polling timeout
                    }
                }
            }
        }
    }

    private fun sendUdpBeaconOnce() {
        val snap = latestSnapshot.get() ?: return
        val port = boundPort
        if (port <= 0) return
        val payload = LiveBroadcastCodec.encodeBeaconPacket(
            snap.copy(viewerCount = viewers.size),
            port
        ).toByteArray(Charsets.UTF_8)

        runCatching {
            DatagramSocket().use { ds ->
                ds.broadcast = true
                LiveWifiNetworkHelper.getBroadcastAddresses().forEach { addr ->
                    runCatching {
                        ds.send(DatagramPacket(payload, payload.size, addr, LiveNetworkConfig.UDP_DISCOVERY_PORT))
                    }
                }
            }
        }
    }

    private fun registerNsdService(appContext: Context, port: Int) {
        runCatching {
            val mgr = appContext.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            val serviceInfo = NsdServiceInfo().apply {
                serviceName = "TurfBox-$broadcastId"
                serviceType = LiveNetworkConfig.NSD_SERVICE_TYPE
                this.port = port
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) = Unit
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
            }
            nsdRegListener = listener
            mgr.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val listener = nsdRegListener
        val mgr = nsdManager
        nsdRegListener = null
        nsdManager = null
        if (listener != null && mgr != null) {
            runCatching { mgr.unregisterService(listener) }
        }
    }

    private fun readHttpHeaders(input: BufferedInputStream): List<String> {
        val lines = mutableListOf<String>()
        val sb = StringBuilder()
        var prev = -1
        while (lines.size < 64) {
            val b = input.read()
            if (b == -1) break
            if (prev == '\r'.code && b == '\n'.code) {
                if (sb.isNotEmpty() && sb[sb.length - 1] == '\r') {
                    sb.deleteCharAt(sb.length - 1)
                }
                val line = sb.toString()
                sb.clear()
                if (line.isEmpty()) break
                lines.add(line)
            } else {
                sb.append(b.toChar())
            }
            prev = b
        }
        return lines
    }

    private fun writeHttpResponse(
        output: OutputStream,
        status: String,
        contentType: String,
        body: String
    ) {
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val resp = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n")
            append("X-TurfBox-Access: read-only\r\n")
            append("\r\n")
        }
        output.write(resp.toByteArray(Charsets.US_ASCII))
        output.write(bodyBytes)
        output.flush()
    }
}
