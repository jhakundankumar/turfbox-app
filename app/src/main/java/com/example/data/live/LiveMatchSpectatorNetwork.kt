package com.example.data.live

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Hybrid Spectator Discovery Client:
 * 1. Listens for host UDP beacons on LAN/Hotspot (port 48915)
 * 2. Sends active UDP DISCOVER probes to LAN broadcast addresses AND directly to the
 *    Wi-Fi DHCP gateway IP (crucial when the scorer's phone is the Personal Hotspot host)
 * 3. Direct HTTP `/snapshot` fallback probe to the Wi-Fi gateway IP (port 48916)
 * 4. Android NSD (mDNS) discovery for `_turfbox._tcp.`
 */
class LiveMatchDiscoveryClient(
    private val context: Context
) {
    private val running = AtomicBoolean(false)
    private var scope: CoroutineScope? = null
    private var udpSocket: DatagramSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var nsdManager: NsdManager? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null

    private val discoveredMap = ConcurrentHashMap<String, DiscoveredLiveMatch>()

    private val _matches = MutableStateFlow<List<DiscoveredLiveMatch>>(emptyList())
    val matches: StateFlow<List<DiscoveredLiveMatch>> = _matches.asStateFlow()

    private val _isWifiConnected = MutableStateFlow(LiveWifiNetworkHelper.isWifiConnected(context))
    val isWifiConnected: StateFlow<Boolean> = _isWifiConnected.asStateFlow()

    fun start() {
        if (!running.compareAndSet(false, true)) return
        val clientScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = clientScope

        acquireMulticastLock()
        startUdpListener(clientScope)
        startActiveProber(clientScope)
        startStaleSweeper(clientScope)
        startNsdDiscovery(clientScope)
    }

    fun triggerImmediateProbe() {
        if (!running.get()) return
        scope?.launch {
            _isWifiConnected.value = LiveWifiNetworkHelper.isWifiConnected(context)
            sendActiveDiscoveryProbes()
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        stopNsdDiscovery()
        runCatching { udpSocket?.close() }
        udpSocket = null
        releaseMulticastLock()
        scope?.cancel()
        scope = null
    }

    private fun acquireMulticastLock() {
        runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val lock = wm?.createMulticastLock("turfbox_live_discovery")?.apply {
                setReferenceCounted(false)
                acquire()
            }
            multicastLock = lock
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
        multicastLock = null
    }

    private fun startUdpListener(clientScope: CoroutineScope) {
        clientScope.launch {
            runCatching {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(LiveNetworkConfig.UDP_DISCOVERY_PORT))
                    soTimeout = 1_500
                }
                udpSocket = sock
                val wifiNet = LiveWifiNetworkHelper.findActiveWifiNetwork(context)
                if (wifiNet != null) {
                    runCatching { wifiNet.bindSocket(sock) }
                }

                val buf = ByteArray(4096)
                while (isActive && running.get() && !sock.isClosed) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(packet)
                        val senderIp = packet.address?.hostAddress ?: continue
                        val raw = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        handleIncomingUdpPacket(raw, senderIp)
                    } catch (_: java.net.SocketTimeoutException) {
                        // Normal receive timeout
                    }
                }
            }
        }
    }

    private fun startActiveProber(clientScope: CoroutineScope) {
        clientScope.launch {
            while (isActive && running.get()) {
                _isWifiConnected.value = LiveWifiNetworkHelper.isWifiConnected(context)
                sendActiveDiscoveryProbes()
                delay(2_200)
            }
        }
    }

    private fun sendActiveDiscoveryProbes() {
        val probeBytes = LiveBroadcastCodec.encodeDiscoverProbe().toByteArray(Charsets.UTF_8)
        val wifiNet = LiveWifiNetworkHelper.findActiveWifiNetwork(context)
        val gatewayIp = LiveWifiNetworkHelper.getWifiGatewayIp(context)

        // 1. Send UDP DISCOVER probes (broadcast + direct gateway unicast) using a bound ephemeral socket
        runCatching {
            DatagramSocket().use { ds ->
                ds.broadcast = true
                ds.soTimeout = 600
                if (wifiNet != null) {
                    runCatching { wifiNet.bindSocket(ds) }
                }

                // Direct unicast probe to Wi-Fi / Hotspot gateway IP (beats OEM multicast filtering)
                if (!gatewayIp.isNullOrBlank()) {
                    runCatching {
                        val gwAddr = InetAddress.getByName(gatewayIp)
                        ds.send(DatagramPacket(probeBytes, probeBytes.size, gwAddr, LiveNetworkConfig.UDP_DISCOVERY_PORT))
                    }
                }

                // Broadcast probes on active LAN subnets
                LiveWifiNetworkHelper.getBroadcastAddresses().forEach { addr ->
                    runCatching {
                        ds.send(DatagramPacket(probeBytes, probeBytes.size, addr, LiveNetworkConfig.UDP_DISCOVERY_PORT))
                    }
                }

                // Collect immediate unicast replies from any hosts
                val replyBuf = ByteArray(4096)
                val deadline = System.currentTimeMillis() + 550
                while (System.currentTimeMillis() < deadline && running.get()) {
                    val pkt = DatagramPacket(replyBuf, replyBuf.size)
                    try {
                        ds.receive(pkt)
                        val senderIp = pkt.address?.hostAddress ?: continue
                        val raw = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        handleIncomingUdpPacket(raw, senderIp)
                    } catch (_: java.net.SocketTimeoutException) {
                        break
                    }
                }
            }
        }

        // 2. Direct HTTP `/snapshot` fallback probe on Hotspot Gateway IP (works even if UDP is fully blocked)
        if (!gatewayIp.isNullOrBlank()) {
            val alreadyFoundGateway = discoveredMap.values.any { it.hostIp == gatewayIp }
            if (!alreadyFoundGateway) {
                probeHttpSnapshot(gatewayIp, LiveNetworkConfig.PREFERRED_WS_PORT)
            }
        }
    }

    private fun probeHttpSnapshot(hostIp: String, port: Int) {
        val snap = fetchSnapshotHttp(context, hostIp, port, timeoutMs = 900) ?: return
        if (snap.broadcastId.isBlank()) return
        val summary = LiveBroadcastCodec.toDiscoveredSummary(snap, hostIp = hostIp, port = port)
        discoveredMap[summary.broadcastId] = summary
        publishList()
    }

    private fun handleIncomingUdpPacket(raw: String, senderIp: String) {
        val byeId = LiveBroadcastCodec.decodeByeBroadcastId(raw)
        if (byeId != null) {
            if (discoveredMap.remove(byeId) != null) {
                publishList()
            }
            return
        }

        val discovered = LiveBroadcastCodec.decodeBeaconPacket(raw, senderIp) ?: return
        discoveredMap[discovered.broadcastId] = discovered
        publishList()
    }

    private fun startStaleSweeper(clientScope: CoroutineScope) {
        clientScope.launch {
            while (isActive && running.get()) {
                delay(2_000)
                val now = System.currentTimeMillis()
                var removed = false
                val iter = discoveredMap.entries.iterator()
                while (iter.hasNext()) {
                    val entry = iter.next()
                    if (now - entry.value.lastSeenMs > 8_000L) {
                        iter.remove()
                        removed = true
                    }
                }
                if (removed) {
                    publishList()
                }
            }
        }
    }

    private fun startNsdDiscovery(clientScope: CoroutineScope) {
        runCatching {
            val mgr = context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return
            nsdManager = mgr
            val listener = object : NsdManager.DiscoveryListener {
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onDiscoveryStarted(serviceType: String) = Unit
                override fun onDiscoveryStopped(serviceType: String) = Unit

                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    if (!running.get()) return
                    @Suppress("DEPRECATION")
                    runCatching {
                        mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                            override fun onServiceResolved(resolved: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val host = resolved.host
                                val ip = (host as? Inet4Address)?.hostAddress ?: host?.hostAddress ?: return
                                val port = resolved.port
                                if (port > 0) {
                                    clientScope.launch { probeHttpSnapshot(ip, port) }
                                }
                            }
                        })
                    }
                }

                override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                    val name = serviceInfo.serviceName ?: return
                    if (name.startsWith("TurfBox-")) {
                        val bid = name.removePrefix("TurfBox-")
                        if (discoveredMap.remove(bid) != null) {
                            publishList()
                        }
                    }
                }
            }
            nsdDiscoveryListener = listener
            mgr.discoverServices(LiveNetworkConfig.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun stopNsdDiscovery() {
        val mgr = nsdManager
        val listener = nsdDiscoveryListener
        nsdManager = null
        nsdDiscoveryListener = null
        if (mgr != null && listener != null) {
            runCatching { mgr.stopServiceDiscovery(listener) }
        }
    }

    private fun publishList() {
        _matches.value = discoveredMap.values.sortedByDescending { it.lastSeenMs }
    }
}

/**
 * Strictly READ-ONLY auto-reconnecting WebSocket client for Spectators.
 * Binds sockets to the active Wi-Fi Network so no-internet Android hotspots work seamlessly
 * even when cellular mobile data is enabled.
 */
class LiveSpectatorClient(
    private val context: Context?,
    private val hostIp: String,
    private val port: Int
) {
    private val running = AtomicBoolean(false)
    private var scope: CoroutineScope? = null
    private var activeSocket: Socket? = null

    private val _status = MutableStateFlow(SpectatorConnectionStatus.CONNECTING)
    val status: StateFlow<SpectatorConnectionStatus> = _status.asStateFlow()

    private val _snapshot = MutableStateFlow<LiveSpectatorSnapshot?>(null)
    val snapshot: StateFlow<LiveSpectatorSnapshot?> = _snapshot.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun connect() {
        if (!running.compareAndSet(false, true)) return
        _status.value = SpectatorConnectionStatus.CONNECTING
        _errorMessage.value = null
        val clientScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = clientScope
        clientScope.launch { connectionLoop() }
    }

    fun reconnectNow() {
        runCatching { activeSocket?.close() }
        if (!running.get()) {
            connect()
        }
    }

    fun disconnect() {
        if (!running.compareAndSet(true, false)) return
        runCatching { activeSocket?.close() }
        activeSocket = null
        scope?.cancel()
        scope = null
    }

    private suspend fun connectionLoop() {
        var backoffMs = 1_000L
        while (running.get()) {
            var broadcastEnded = false
            try {
                if (_snapshot.value != null) {
                    _status.value = SpectatorConnectionStatus.RECONNECTING
                } else {
                    _status.value = SpectatorConnectionStatus.CONNECTING
                }

                val socket = createWifiBoundSocket(context, hostIp, port, connectTimeoutMs = 4_000)
                activeSocket = socket
                socket.tcpNoDelay = true
                socket.soTimeout = 35_000

                val output = socket.getOutputStream()
                val input = BufferedInputStream(socket.getInputStream())

                val clientKey = WebSocketFraming.generateClientKey()
                val expectedAccept = WebSocketFraming.computeAcceptKey(clientKey)
                val req = buildString {
                    append("GET /live HTTP/1.1\r\n")
                    append("Host: $hostIp:$port\r\n")
                    append("Upgrade: websocket\r\n")
                    append("Connection: Upgrade\r\n")
                    append("Sec-WebSocket-Key: $clientKey\r\n")
                    append("Sec-WebSocket-Version: 13\r\n")
                    append("\r\n")
                }
                output.write(req.toByteArray(Charsets.US_ASCII))
                output.flush()

                val statusAndHeaders = readHttpResponseHeaders(input)
                val firstLine = statusAndHeaders.firstOrNull().orEmpty()
                if (!firstLine.contains("101")) {
                    throw IllegalStateException("WebSocket handshake rejected: $firstLine")
                }
                val acceptHeader = statusAndHeaders.drop(1)
                    .firstOrNull { it.startsWith("sec-websocket-accept:", ignoreCase = true) }
                    ?.substringAfter(":")?.trim()
                if (acceptHeader != expectedAccept) {
                    throw IllegalStateException("Invalid Sec-WebSocket-Accept header")
                }

                _status.value = SpectatorConnectionStatus.CONNECTED
                _errorMessage.value = null
                backoffMs = 1_000L

                while (running.get() && !socket.isClosed) {
                    val frame = WebSocketFraming.readFrame(input) ?: break
                    when (frame.opcode) {
                        WebSocketFraming.OPCODE_PING -> {
                            WebSocketFraming.writeClientFrame(output, WebSocketFraming.OPCODE_PONG, frame.payload)
                        }
                        WebSocketFraming.OPCODE_PONG -> Unit
                        WebSocketFraming.OPCODE_CLOSE -> break
                        WebSocketFraming.OPCODE_TEXT -> {
                            val handledEnded = handleIncomingText(frame.text)
                            if (handledEnded) {
                                broadcastEnded = true
                                break
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                if (running.get() && !broadcastEnded) {
                    _errorMessage.value = e.message ?: "Connection interrupted"
                }
            } finally {
                runCatching { activeSocket?.close() }
                activeSocket = null
            }

            if (broadcastEnded) {
                _status.value = SpectatorConnectionStatus.BROADCAST_ENDED
                running.set(false)
                break
            }

            if (!running.get()) break
            _status.value = SpectatorConnectionStatus.RECONNECTING
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(5_000L)
        }
    }

    private fun handleIncomingText(raw: String): Boolean {
        return runCatching {
            val obj = JSONObject(raw)
            when (obj.optString("type")) {
                "snapshot" -> {
                    val payload = obj.optJSONObject("payload") ?: return false
                    _snapshot.value = LiveBroadcastCodec.decodeSnapshotJsonObject(payload)
                    false
                }
                "ended" -> true
                else -> false
            }
        }.getOrDefault(false)
    }

    private fun readHttpResponseHeaders(input: BufferedInputStream): List<String> {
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
}

internal fun createWifiBoundSocket(
    context: Context?,
    hostIp: String,
    port: Int,
    connectTimeoutMs: Int = 3_000
): Socket {
    // Wi-Fi Direct (P2P) interfaces use 192.168.49.x and are NOT represented by the regular
    // ConnectivityManager TRANSPORT_WIFI Network; route directly over the P2P interface if present.
    if (LiveWifiNetworkHelper.isWifiDirectSubnetIp(hostIp)) {
        val localP2pAddr = LiveWifiNetworkHelper.findLocalP2pInterfaceAddress()
        if (localP2pAddr != null) {
            val boundP2p = runCatching {
                Socket().apply {
                    bind(InetSocketAddress(localP2pAddr, 0))
                    connect(InetSocketAddress(hostIp, port), connectTimeoutMs)
                }
            }.getOrNull()
            if (boundP2p != null) return boundP2p
        }
        return Socket().apply {
            connect(InetSocketAddress(hostIp, port), connectTimeoutMs)
        }
    }

    val wifiNet = context?.let { LiveWifiNetworkHelper.findActiveWifiNetwork(it) }
    if (wifiNet != null) {
        val wifiBound = runCatching {
            wifiNet.socketFactory.createSocket().apply {
                connect(InetSocketAddress(hostIp, port), connectTimeoutMs)
            }
        }.getOrNull()
        if (wifiBound != null) return wifiBound
    }

    return Socket().apply {
        connect(InetSocketAddress(hostIp, port), connectTimeoutMs)
    }
}

internal fun fetchSnapshotHttp(
    context: Context?,
    hostIp: String,
    port: Int,
    timeoutMs: Int = 1_200
): LiveSpectatorSnapshot? {
    return runCatching {
        createWifiBoundSocket(context, hostIp, port, connectTimeoutMs = timeoutMs).use { socket ->
            socket.soTimeout = timeoutMs
            val out = socket.getOutputStream()
            val req = "GET /snapshot HTTP/1.1\r\nHost: $hostIp:$port\r\nConnection: close\r\n\r\n"
            out.write(req.toByteArray(Charsets.US_ASCII))
            out.flush()

            val rawResponse = socket.getInputStream().readBytes().toString(Charsets.UTF_8)
            val bodyIdx = rawResponse.indexOf("\r\n\r\n")
            if (bodyIdx == -1) return@runCatching null
            val headerPart = rawResponse.substring(0, bodyIdx)
            if (!headerPart.startsWith("HTTP/1.1 200")) return@runCatching null
            val body = rawResponse.substring(bodyIdx + 4).trim()
            LiveBroadcastCodec.decodeSnapshotJson(body)
        }
    }.getOrNull()
}
