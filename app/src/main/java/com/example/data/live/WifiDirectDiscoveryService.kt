package com.example.data.live

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.net.wifi.p2p.nsd.WifiP2pDnsSdServiceInfo
import android.net.wifi.p2p.nsd.WifiP2pDnsSdServiceRequest
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Runtime permission & hardware helper for Android Wi-Fi Direct (P2P).
 * Uses NEARBY_WIFI_DEVICES (neverForLocation) on Android 13+ and ACCESS_FINE_LOCATION on Android 12 and below.
 */
object WifiDirectPermissionHelper {

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun hasPermissions(context: Context): Boolean {
        return requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isHardwareSupported(context: Context): Boolean {
        val pm = context.packageManager
        val hasFeature = runCatching { pm.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT) }.getOrDefault(false)
        val mgr = runCatching { context.applicationContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager }.getOrNull()
        return hasFeature && mgr != null
    }
}

data class WifiDirectHostStatus(
    val isSupported: Boolean = false,
    val isActive: Boolean = false,
    val permissionMissing: Boolean = false,
    val isP2pEnabled: Boolean = false,
    val groupOwnerIp: String? = null,
    val groupName: String? = null,
    val connectedClients: Int = 0,
    val statusText: String? = null
)

/**
 * Host-side Wi-Fi Direct (P2P) broadcaster.
 * Creates a Wi-Fi Direct Group (so the scorer's phone is Group Owner and supports multiple spectators)
 * and registers a DNS-SD `_turfbox._tcp` service with live score summary in its TXT record.
 */
class WifiDirectHostBroadcaster(
    private val context: Context,
    private val onNetworkUpdated: () -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val started = AtomicBoolean(false)
    private val lastServiceRefreshMs = AtomicLong(0L)

    private var manager: WifiP2pManager? = null
    private var channel: WifiP2pManager.Channel? = null
    private var receiver: BroadcastReceiver? = null
    private var currentServiceInfo: WifiP2pDnsSdServiceInfo? = null
    private var boundPort: Int = LiveNetworkConfig.PREFERRED_WS_PORT
    private var latestSnapshot: LiveSpectatorSnapshot? = null

    private val _status = MutableStateFlow(
        WifiDirectHostStatus(isSupported = WifiDirectPermissionHelper.isHardwareSupported(appContext))
    )
    val status: StateFlow<WifiDirectHostStatus> = _status.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start(initialSnapshot: LiveSpectatorSnapshot, port: Int) {
        latestSnapshot = initialSnapshot
        boundPort = port

        if (!WifiDirectPermissionHelper.isHardwareSupported(appContext)) {
            _status.value = WifiDirectHostStatus(
                isSupported = false,
                isActive = false,
                statusText = "Wi-Fi Direct not supported on this device"
            )
            return
        }

        if (!WifiDirectPermissionHelper.hasPermissions(appContext)) {
            _status.value = WifiDirectHostStatus(
                isSupported = true,
                isActive = false,
                permissionMissing = true,
                statusText = "Grant Nearby Wi-Fi permission for router-free P2P"
            )
            return
        }

        if (!started.compareAndSet(false, true)) {
            refreshLocalService(initialSnapshot, force = true)
            return
        }

        val mgr = appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
        if (mgr == null) {
            started.set(false)
            return
        }
        val ch = mgr.initialize(appContext, Looper.getMainLooper()) {
            _status.value = _status.value.copy(isActive = false, statusText = "Wi-Fi Direct channel disconnected")
        }
        manager = mgr
        channel = ch

        registerHostReceiver(mgr, ch)
        _status.value = WifiDirectHostStatus(
            isSupported = true,
            isActive = true,
            permissionMissing = false,
            isP2pEnabled = true,
            statusText = "Starting Wi-Fi Direct group…"
        )

        try {
            // Establish Group Owner role so multiple nearby spectator devices can join simultaneously
            mgr.createGroup(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    queryGroupAndConnection(mgr, ch)
                    registerDnsSdService(mgr, ch, initialSnapshot)
                }

                override fun onFailure(reason: Int) {
                    // Group may already exist (BUSY) — query existing group and still publish DNS-SD service
                    queryGroupAndConnection(mgr, ch)
                    registerDnsSdService(mgr, ch, initialSnapshot)
                }
            })
        } catch (_: SecurityException) {
            _status.value = WifiDirectHostStatus(
                isSupported = true,
                isActive = false,
                permissionMissing = true,
                statusText = "Grant Nearby Wi-Fi permission for Wi-Fi Direct"
            )
            stop()
        }
    }

    fun updateSnapshot(snapshot: LiveSpectatorSnapshot) {
        latestSnapshot = snapshot
        if (!started.get()) return
        refreshLocalService(snapshot, force = false)
    }

    fun stop() {
        val wasStarted = started.getAndSet(false)
        val mgr = manager
        val ch = channel
        val rx = receiver
        receiver = null
        manager = null
        channel = null
        currentServiceInfo = null

        if (rx != null) {
            runCatching { appContext.unregisterReceiver(rx) }
        }
        if (wasStarted && mgr != null && ch != null) {
            runCatching { mgr.clearLocalServices(ch, null) }
            runCatching { mgr.stopPeerDiscovery(ch, null) }
            runCatching { mgr.removeGroup(ch, null) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                runCatching { ch.close() }
            }
        }
        _status.value = WifiDirectHostStatus(
            isSupported = WifiDirectPermissionHelper.isHardwareSupported(appContext)
        )
    }

    @SuppressLint("MissingPermission")
    private fun registerHostReceiver(mgr: WifiP2pManager, ch: WifiP2pManager.Channel) {
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
        }
        val rx = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                        val p2pState = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                        val enabled = p2pState == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                        _status.value = _status.value.copy(
                            isP2pEnabled = enabled,
                            statusText = if (enabled) _status.value.statusText else "Turn on Wi-Fi to enable Wi-Fi Direct"
                        )
                    }
                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                        if (started.get()) {
                            queryGroupAndConnection(mgr, ch)
                        }
                    }
                }
            }
        }
        receiver = rx
        runCatching {
            ContextCompat.registerReceiver(appContext, rx, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
    }

    @SuppressLint("MissingPermission")
    private fun queryGroupAndConnection(mgr: WifiP2pManager, ch: WifiP2pManager.Channel) {
        if (!WifiDirectPermissionHelper.hasPermissions(appContext)) return
        runCatching {
            mgr.requestConnectionInfo(ch) { info ->
                val goIp = info?.groupOwnerAddress?.hostAddress
                if (!goIp.isNullOrBlank()) {
                    _status.value = _status.value.copy(
                        isActive = true,
                        groupOwnerIp = goIp,
                        statusText = "Wi-Fi Direct ready ($goIp)"
                    )
                    onNetworkUpdated()
                }
            }
        }
        runCatching {
            mgr.requestGroupInfo(ch) { group ->
                if (group != null) {
                    _status.value = _status.value.copy(
                        isActive = true,
                        groupName = group.networkName,
                        connectedClients = group.clientList?.size ?: 0,
                        statusText = "Wi-Fi Direct active · ${group.networkName}"
                    )
                    onNetworkUpdated()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerDnsSdService(
        mgr: WifiP2pManager,
        ch: WifiP2pManager.Channel,
        snapshot: LiveSpectatorSnapshot
    ) {
        if (!started.get() || !WifiDirectPermissionHelper.hasPermissions(appContext)) return
        val record = WifiDirectTxtCodec.encodeTxtRecord(snapshot, boundPort)
        val instanceName = "TurfBox-${snapshot.broadcastId.take(8)}"
        val serviceInfo = WifiP2pDnsSdServiceInfo.newInstance(
            instanceName,
            LiveNetworkConfig.P2P_DNS_SD_SERVICE_TYPE,
            record
        )
        lastServiceRefreshMs.set(System.currentTimeMillis())

        try {
            mgr.clearLocalServices(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    addServiceAndListen(mgr, ch, serviceInfo)
                }

                override fun onFailure(reason: Int) {
                    addServiceAndListen(mgr, ch, serviceInfo)
                }
            })
        } catch (_: SecurityException) {
            _status.value = _status.value.copy(permissionMissing = true, isActive = false)
        }
    }

    @SuppressLint("MissingPermission")
    private fun addServiceAndListen(
        mgr: WifiP2pManager,
        ch: WifiP2pManager.Channel,
        serviceInfo: WifiP2pDnsSdServiceInfo
    ) {
        if (!started.get()) return
        try {
            mgr.addLocalService(ch, serviceInfo, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    currentServiceInfo = serviceInfo
                    _status.value = _status.value.copy(
                        isActive = true,
                        statusText = _status.value.groupName?.let { "Wi-Fi Direct active · $it" }
                            ?: "Wi-Fi Direct discoverable nearby"
                    )
                    // Calling discoverPeers keeps the P2P listen channel responsive to spectator DNS-SD probes
                    runCatching { mgr.discoverPeers(ch, null) }
                }

                override fun onFailure(reason: Int) {
                    _status.value = _status.value.copy(
                        statusText = "Wi-Fi Direct service error ($reason)"
                    )
                }
            })
        } catch (_: SecurityException) {
            _status.value = _status.value.copy(permissionMissing = true, isActive = false)
        }
    }

    private fun refreshLocalService(snapshot: LiveSpectatorSnapshot, force: Boolean) {
        val mgr = manager ?: return
        val ch = channel ?: return
        val now = System.currentTimeMillis()
        if (!force && now - lastServiceRefreshMs.get() < 8_000L) return
        registerDnsSdService(mgr, ch, snapshot)
    }
}

data class P2pConnectedTarget(
    val hostIp: String,
    val port: Int,
    val broadcastId: String
)

data class WifiDirectSpectatorStatus(
    val isSupported: Boolean = false,
    val hasPermission: Boolean = false,
    val isP2pEnabled: Boolean = true,
    val isDiscovering: Boolean = false,
    val connectingDeviceAddress: String? = null,
    val connectingMatchTitle: String? = null,
    val connectedGroupOwnerIp: String? = null,
    val errorMessage: String? = null
)

/**
 * Spectator-side Wi-Fi Direct (P2P) discovery & connection service.
 * Discovers nearby TurfBox hosts advertising `_turfbox._tcp` via P2P DNS-SD without requiring
 * a shared Wi-Fi router, mobile hotspot, or internet connection.
 */
class WifiDirectSpectatorService(
    context: Context
) {
    private val appContext = context.applicationContext
    private val running = AtomicBoolean(false)

    private var scope: CoroutineScope? = null
    private var connectTimeoutJob: Job? = null
    private var manager: WifiP2pManager? = null
    private var channel: WifiP2pManager.Channel? = null
    private var receiver: BroadcastReceiver? = null
    private var serviceRequest: WifiP2pDnsSdServiceRequest? = null

    private val txtRecordsByAddress = ConcurrentHashMap<String, Map<String, String>>()
    private val discoveredByBroadcastId = ConcurrentHashMap<String, DiscoveredLiveMatch>()

    @Volatile
    private var pendingMatch: DiscoveredLiveMatch? = null

    private val _matches = MutableStateFlow<List<DiscoveredLiveMatch>>(emptyList())
    val matches: StateFlow<List<DiscoveredLiveMatch>> = _matches.asStateFlow()

    private val _status = MutableStateFlow(
        WifiDirectSpectatorStatus(
            isSupported = WifiDirectPermissionHelper.isHardwareSupported(appContext),
            hasPermission = WifiDirectPermissionHelper.hasPermissions(appContext)
        )
    )
    val status: StateFlow<WifiDirectSpectatorStatus> = _status.asStateFlow()

    private val _connectedTarget = MutableStateFlow<P2pConnectedTarget?>(null)
    val connectedTarget: StateFlow<P2pConnectedTarget?> = _connectedTarget.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start() {
        val supported = WifiDirectPermissionHelper.isHardwareSupported(appContext)
        val hasPerm = WifiDirectPermissionHelper.hasPermissions(appContext)
        _status.value = _status.value.copy(
            isSupported = supported,
            hasPermission = hasPerm,
            errorMessage = null
        )
        if (!supported || !hasPerm) return
        if (!running.compareAndSet(false, true)) {
            triggerDiscoveryPass()
            return
        }

        val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = serviceScope

        val mgr = appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
        if (mgr == null) {
            running.set(false)
            return
        }
        val ch = mgr.initialize(appContext, Looper.getMainLooper()) {
            _status.value = _status.value.copy(
                isDiscovering = false,
                errorMessage = "Wi-Fi Direct channel disconnected"
            )
        }
        manager = mgr
        channel = ch

        registerSpectatorReceiver(mgr, ch, serviceScope)
        setupDnsSdListeners(mgr, ch)
        probeExistingP2pConnection(mgr, ch, serviceScope)

        serviceScope.launch {
            while (isActive && running.get()) {
                if (pendingMatch == null) {
                    startDnsSdDiscoveryCycle(mgr, ch)
                }
                sweepStaleEntries()
                delay(12_000L)
            }
        }
    }

    fun onPermissionGranted() {
        _status.value = _status.value.copy(
            hasPermission = WifiDirectPermissionHelper.hasPermissions(appContext),
            errorMessage = null
        )
        if (WifiDirectPermissionHelper.hasPermissions(appContext)) {
            start()
        }
    }

    fun triggerDiscoveryPass() {
        val hasPerm = WifiDirectPermissionHelper.hasPermissions(appContext)
        _status.value = _status.value.copy(hasPermission = hasPerm, errorMessage = null)
        if (!hasPerm) return
        if (!running.get()) {
            start()
            return
        }
        val mgr = manager ?: return
        val ch = channel ?: return
        val svcScope = scope ?: return
        probeExistingP2pConnection(mgr, ch, svcScope)
        if (pendingMatch == null) {
            startDnsSdDiscoveryCycle(mgr, ch)
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToMatch(match: DiscoveredLiveMatch) {
        val deviceAddress = match.p2pDeviceAddress
        if (deviceAddress.isNullOrBlank()) {
            if (match.hostIp.isNotBlank() && match.port > 0) {
                _connectedTarget.value = P2pConnectedTarget(match.hostIp, match.port, match.broadcastId)
            }
            return
        }

        if (!WifiDirectPermissionHelper.hasPermissions(appContext)) {
            _status.value = _status.value.copy(
                hasPermission = false,
                errorMessage = "Grant Nearby Wi-Fi permission to connect via Wi-Fi Direct."
            )
            return
        }

        val mgr = manager
        val ch = channel
        if (mgr == null || ch == null) {
            start()
            return
        }

        // If already connected to a P2P Group Owner whose IP matches or serves this broadcast, jump straight in
        val existingIp = _status.value.connectedGroupOwnerIp
        if (!existingIp.isNullOrBlank() && match.hostIp == existingIp) {
            _connectedTarget.value = P2pConnectedTarget(existingIp, match.port, match.broadcastId)
            return
        }

        pendingMatch = match
        _status.value = _status.value.copy(
            connectingDeviceAddress = deviceAddress,
            connectingMatchTitle = "${match.teamAName} vs ${match.teamBName}",
            errorMessage = null
        )

        connectTimeoutJob?.cancel()
        connectTimeoutJob = scope?.launch {
            delay(22_000L)
            if (pendingMatch?.p2pDeviceAddress == deviceAddress) {
                pendingMatch = null
                _status.value = _status.value.copy(
                    connectingDeviceAddress = null,
                    connectingMatchTitle = null,
                    errorMessage = "Wi-Fi Direct connection timed out. Make sure the scorer accepted the prompt and stays nearby."
                )
            }
        }

        try {
            val config = WifiP2pConfig().apply {
                this.deviceAddress = deviceAddress
                wps.setup = WpsInfo.PBC
                groupOwnerIntent = 0 // Spectator prefers Client role so Host stays Group Owner for multiple viewers
            }
            mgr.connect(ch, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    // Wait for WIFI_P2P_CONNECTION_CHANGED_ACTION to deliver groupOwnerAddress
                }

                override fun onFailure(reason: Int) {
                    connectTimeoutJob?.cancel()
                    pendingMatch = null
                    val reasonLabel = when (reason) {
                        WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct not supported"
                        WifiP2pManager.BUSY -> "Wi-Fi Direct is busy — try again in a moment"
                        else -> "Could not initiate Wi-Fi Direct connection (code $reason)"
                    }
                    _status.value = _status.value.copy(
                        connectingDeviceAddress = null,
                        connectingMatchTitle = null,
                        errorMessage = reasonLabel
                    )
                }
            })
        } catch (_: SecurityException) {
            connectTimeoutJob?.cancel()
            pendingMatch = null
            _status.value = _status.value.copy(
                hasPermission = false,
                connectingDeviceAddress = null,
                connectingMatchTitle = null,
                errorMessage = "Nearby Wi-Fi permission is required for Wi-Fi Direct."
            )
        }
    }

    fun cancelConnect() {
        connectTimeoutJob?.cancel()
        pendingMatch = null
        val mgr = manager
        val ch = channel
        if (mgr != null && ch != null) {
            runCatching { mgr.cancelConnect(ch, null) }
        }
        _status.value = _status.value.copy(
            connectingDeviceAddress = null,
            connectingMatchTitle = null,
            errorMessage = null
        )
        triggerDiscoveryPass()
    }

    fun consumeConnectedTarget() {
        _connectedTarget.value = null
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        connectTimeoutJob?.cancel()
        connectTimeoutJob = null
        pendingMatch = null

        val mgr = manager
        val ch = channel
        val rx = receiver
        receiver = null
        manager = null
        channel = null
        serviceRequest = null

        if (rx != null) {
            runCatching { appContext.unregisterReceiver(rx) }
        }
        if (mgr != null && ch != null) {
            runCatching { mgr.clearServiceRequests(ch, null) }
            runCatching { mgr.stopPeerDiscovery(ch, null) }
            runCatching { mgr.removeGroup(ch, null) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                runCatching { ch.close() }
            }
        }
        scope?.cancel()
        scope = null
    }

    @SuppressLint("MissingPermission")
    private fun setupDnsSdListeners(mgr: WifiP2pManager, ch: WifiP2pManager.Channel) {
        val txtListener = WifiP2pManager.DnsSdTxtRecordListener { _, record, device ->
            if (!running.get()) return@DnsSdTxtRecordListener
            if (record["app"] != LiveNetworkConfig.APP_TAG) return@DnsSdTxtRecordListener
            txtRecordsByAddress[device.deviceAddress] = HashMap(record)
            upsertFromTxtRecord(record, device)
        }

        val serviceListener = WifiP2pManager.DnsSdServiceResponseListener { _, registrationType, device ->
            if (!running.get()) return@DnsSdServiceResponseListener
            if (!registrationType.contains(LiveNetworkConfig.P2P_DNS_SD_SERVICE_TYPE, ignoreCase = true)) {
                return@DnsSdServiceResponseListener
            }
            val cachedTxt = txtRecordsByAddress[device.deviceAddress] ?: return@DnsSdServiceResponseListener
            upsertFromTxtRecord(cachedTxt, device)
        }

        runCatching {
            mgr.setDnsSdResponseListeners(ch, serviceListener, txtListener)
        }
    }

    private fun upsertFromTxtRecord(record: Map<String, String>, device: WifiP2pDevice) {
        val match = WifiDirectTxtCodec.decodeTxtRecord(
            record = record,
            deviceAddress = device.deviceAddress.orEmpty(),
            deviceName = device.deviceName.orEmpty(),
            resolvedHostIp = ""
        ) ?: return
        discoveredByBroadcastId[match.broadcastId] = match
        publishMatches()
    }

    @SuppressLint("MissingPermission")
    private fun startDnsSdDiscoveryCycle(mgr: WifiP2pManager, ch: WifiP2pManager.Channel) {
        if (!running.get() || !WifiDirectPermissionHelper.hasPermissions(appContext)) return
        val req = WifiP2pDnsSdServiceRequest.newInstance()
        serviceRequest = req

        try {
            mgr.clearServiceRequests(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    addRequestAndDiscover(mgr, ch, req)
                }

                override fun onFailure(reason: Int) {
                    addRequestAndDiscover(mgr, ch, req)
                }
            })
        } catch (_: SecurityException) {
            _status.value = _status.value.copy(hasPermission = false, isDiscovering = false)
        }
    }

    @SuppressLint("MissingPermission")
    private fun addRequestAndDiscover(
        mgr: WifiP2pManager,
        ch: WifiP2pManager.Channel,
        req: WifiP2pDnsSdServiceRequest
    ) {
        if (!running.get()) return
        try {
            mgr.addServiceRequest(ch, req, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    try {
                        mgr.discoverServices(ch, object : WifiP2pManager.ActionListener {
                            override fun onSuccess() {
                                _status.value = _status.value.copy(isDiscovering = true)
                            }

                            override fun onFailure(reason: Int) {
                                val msg = when (reason) {
                                    WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct not supported on this phone"
                                    else -> null
                                }
                                _status.value = _status.value.copy(
                                    isDiscovering = false,
                                    errorMessage = msg
                                )
                            }
                        })
                    } catch (_: SecurityException) {
                        _status.value = _status.value.copy(hasPermission = false, isDiscovering = false)
                    }
                }

                override fun onFailure(reason: Int) {
                    _status.value = _status.value.copy(isDiscovering = false)
                }
            })
        } catch (_: SecurityException) {
            _status.value = _status.value.copy(hasPermission = false, isDiscovering = false)
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerSpectatorReceiver(
        mgr: WifiP2pManager,
        ch: WifiP2pManager.Channel,
        serviceScope: CoroutineScope
    ) {
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
        }
        val rx = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                        val p2pState = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                        val enabled = p2pState == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                        _status.value = _status.value.copy(
                            isP2pEnabled = enabled,
                            errorMessage = if (enabled) null else "Turn on Wi-Fi to discover nearby Wi-Fi Direct matches"
                        )
                    }
                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                        if (running.get()) {
                            probeExistingP2pConnection(mgr, ch, serviceScope)
                        }
                    }
                }
            }
        }
        receiver = rx
        runCatching {
            ContextCompat.registerReceiver(appContext, rx, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
    }

    @SuppressLint("MissingPermission")
    private fun probeExistingP2pConnection(
        mgr: WifiP2pManager,
        ch: WifiP2pManager.Channel,
        serviceScope: CoroutineScope
    ) {
        if (!WifiDirectPermissionHelper.hasPermissions(appContext)) return
        runCatching {
            mgr.requestConnectionInfo(ch) { info: WifiP2pInfo? ->
                val goIp = info?.groupOwnerAddress?.hostAddress
                if (info != null && info.groupFormed && !goIp.isNullOrBlank()) {
                    _status.value = _status.value.copy(connectedGroupOwnerIp = goIp)
                    val target = pendingMatch
                    if (target != null) {
                        connectTimeoutJob?.cancel()
                        pendingMatch = null
                        _status.value = _status.value.copy(
                            connectingDeviceAddress = null,
                            connectingMatchTitle = null,
                            errorMessage = null
                        )
                        _connectedTarget.value = P2pConnectedTarget(
                            hostIp = goIp,
                            port = target.port,
                            broadcastId = target.broadcastId
                        )
                    } else {
                        // Already in a P2P group: probe the Group Owner's HTTP snapshot endpoint directly
                        serviceScope.launch {
                            val snap = fetchSnapshotHttp(
                                context = appContext,
                                hostIp = goIp,
                                port = LiveNetworkConfig.PREFERRED_WS_PORT,
                                timeoutMs = 1_000
                            ) ?: return@launch
                            if (snap.broadcastId.isBlank()) return@launch
                            val summary = LiveBroadcastCodec.toDiscoveredSummary(
                                snapshot = snap,
                                hostIp = goIp,
                                port = LiveNetworkConfig.PREFERRED_WS_PORT
                            ).copy(transport = LiveDiscoveryTransport.WIFI_DIRECT)
                            discoveredByBroadcastId[summary.broadcastId] = summary
                            publishMatches()
                        }
                    }
                } else {
                    _status.value = _status.value.copy(connectedGroupOwnerIp = null)
                }
            }
        }
    }

    private fun sweepStaleEntries() {
        val now = System.currentTimeMillis()
        var removed = false
        val iter = discoveredByBroadcastId.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            if (now - entry.value.lastSeenMs > 30_000L) {
                iter.remove()
                removed = true
            }
        }
        if (removed) publishMatches()
    }

    private fun publishMatches() {
        _matches.value = discoveredByBroadcastId.values.sortedByDescending { it.lastSeenMs }
    }
}
