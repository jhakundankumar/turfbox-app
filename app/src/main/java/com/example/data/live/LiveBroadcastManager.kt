package com.example.data.live

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

/**
 * Persists a single static broadcast ID and matching secret key for this device so the
 * TurfBox Live URL (`https://turfbox-live.vercel.app/m/<ID>`) stays the same across
 * reconnects, toggles, app restarts, and rematches.
 */
data class StaticLiveChannelIdentity(
    val broadcastId: String,
    val secretKey: String
)

object StaticLiveChannelStore {
    private const val PREFS_NAME = "turfbox_live_channel"
    private const val KEY_BROADCAST_ID = "static_broadcast_id"
    private const val KEY_SECRET_KEY = "static_broadcast_key"
    private const val KEY_ACTIVE_MATCH_ID = "active_live_match_id"

    @Synchronized
    fun getOrCreateIdentity(context: Context): StaticLiveChannelIdentity {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingId = prefs.getString(KEY_BROADCAST_ID, null)?.takeIf { it.isNotBlank() }
        val existingKey = prefs.getString(KEY_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
        if (existingId != null && existingKey != null) {
            return StaticLiveChannelIdentity(broadcastId = existingId, secretKey = existingKey)
        }
        val freshId = existingId ?: UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
        val freshKey = existingKey ?: UUID.randomUUID().toString()
        prefs.edit()
            .putString(KEY_BROADCAST_ID, freshId)
            .putString(KEY_SECRET_KEY, freshKey)
            .apply()
        return StaticLiveChannelIdentity(broadcastId = freshId, secretKey = freshKey)
    }

    fun getActiveLiveMatchId(context: Context): Long? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val id = prefs.getLong(KEY_ACTIVE_MATCH_ID, -1L)
        return if (id > 0L) id else null
    }

    fun setActiveLiveMatchId(context: Context, matchId: Long?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (matchId != null && matchId > 0L) {
                putLong(KEY_ACTIVE_MATCH_ID, matchId)
            } else {
                remove(KEY_ACTIVE_MATCH_ID)
            }
        }.apply()
    }
}

/**
 * Process-scoped coordinator that manages the host scorer's live broadcast over:
 * 1. TurfBox Live internet cloud relay (using a permanent static channel URL + key with auto-retry)
 * 2. Wi-Fi / Hotspot LAN (UDP beacon + NSD + HTTP/WebSocket on port 48916)
 * 3. Wi-Fi Direct (P2P) Group Owner + DNS-SD service discovery (no router, hotspot, or internet needed)
 *
 * Holding a single process-wide instance prevents Activity recreation (rotation, theme switch,
 * brief backgrounding) from dropping the broadcast or minting a new URL.
 */
class LiveBroadcastManager(
    context: Context,
    private val repository: MatchRepository
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var server: LiveMatchHostServer? = null
    private var p2pBroadcaster: WifiDirectHostBroadcaster? = null
    private var observerJob: Job? = null
    private var p2pStatusJob: Job? = null
    private var lastSnapshotDto: LiveSpectatorSnapshot? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    // Internet live (TurfBox Live on Vercel). Monotonic sequence ensures reconnects and
    // identical-snapshot keepalives immediately wake up the uploader via collectLatest.
    private var cloud: CloudLivePublisher? = null
    private var cloudJob: Job? = null
    private val cloudPushSeq = AtomicLong(0L)
    private val cloudLatest = MutableStateFlow<Pair<Long, LiveSpectatorSnapshot?>>(0L to null)

    private val _state = MutableStateFlow(HostBroadcastState())
    val state: StateFlow<HostBroadcastState> = _state.asStateFlow()

    fun getStaticViewerUrl(): String {
        val identity = StaticLiveChannelStore.getOrCreateIdentity(appContext)
        return CloudLivePublisher(identity.broadcastId, identity.secretKey).viewerUrl
    }

    /** Resumes an active live broadcast seamlessly if the OS restarted the app process while live. */
    fun restoreIfNeeded() {
        if (_state.value.isLive) return
        val savedMatchId = StaticLiveChannelStore.getActiveLiveMatchId(appContext) ?: return
        startBroadcast(savedMatchId)
    }

    fun toggleLiveForMatch(matchId: Long) {
        val current = _state.value
        // ponytail: a second tap while still starting used to cancel and restart the broadcast
        if (!current.isLive && observerJob?.isActive == true) return
        if (current.isLive && current.matchId == matchId) {
            stopBroadcast(clearPersistedActiveMatch = true, notifyCloudEnded = true)
        } else {
            startBroadcast(matchId)
        }
    }

    fun onWifiDirectPermissionGranted() {
        val current = _state.value
        val snapshotDto = lastSnapshotDto ?: return
        if (!current.isLive || current.port <= 0) return
        val broadcaster = p2pBroadcaster ?: return
        broadcaster.start(snapshotDto, current.port)
    }

    fun startBroadcast(matchId: Long) {
        val current = _state.value
        if (current.isLive && current.matchId == matchId && server != null && cloud != null) {
            // Already live on this match with our static URL — just trigger an immediate cloud sync.
            lastSnapshotDto?.let { enqueueCloudPush(it) }
            return
        }

        // Switching matches or starting fresh: do not mark cloud as ended when switching straight
        // to another match on the same static URL so viewers transition seamlessly.
        stopBroadcast(clearPersistedActiveMatch = false, notifyCloudEnded = false)

        val identity = StaticLiveChannelStore.getOrCreateIdentity(appContext)
        StaticLiveChannelStore.setActiveLiveMatchId(appContext, matchId)

        observerJob = scope.launch {
            val initialMatch = repository.observeMatchSnapshot(matchId).firstOrNull()
            if (initialMatch == null) {
                StaticLiveChannelStore.setActiveLiveMatchId(appContext, null)
                _state.value = HostBroadcastState(errorMessage = "Match not found to broadcast.")
                return@launch
            }

            val hostServer = LiveMatchHostServer(
                context = appContext,
                broadcastId = identity.broadcastId,
                onViewerCountChanged = { count ->
                    _state.update { it.copy(viewerCount = count) }
                }
            )
            val initialDto = LiveBroadcastCodec.fromMatchSnapshot(
                broadcastId = identity.broadcastId,
                snapshot = initialMatch,
                viewerCount = 0
            )
            lastSnapshotDto = initialDto

            val startResult = hostServer.start(initialDto)
            val boundPort = if (startResult.isSuccess) {
                server = hostServer
                startResult.getOrDefault(LiveNetworkConfig.PREFERRED_WS_PORT)
            } else {
                // Keep Cloud Live running even if local socket binding fails transiently.
                0
            }

            val cloudPublisher = CloudLivePublisher(
                broadcastId = identity.broadcastId,
                key = identity.secretKey
            )
            cloud = cloudPublisher
            enqueueCloudPush(initialDto)
            cloudJob = scope.launch {
                cloudLatest.collectLatest { (_, snap) ->
                    if (snap == null) return@collectLatest
                    var retryDelayMs = 2_000L
                    while (isActive) {
                        val result = cloudPublisher.publishWithResult(snap)
                        if (result.success) {
                            if (result.reports.isNotEmpty()) {
                                _state.update { it.copy(
                                    viewerReports = (it.viewerReports + result.reports).distinct()
                                ) }
                            }
                            // Gentle keepalive: refreshes server state, pulls viewer reports, and keeps LAN IPs fresh.
                            delay(15_000L)
                            refreshHostAddresses()
                        } else {
                            // Network blip: retry quickly with progressive backoff up to 10s.
                            delay(retryDelayMs)
                            retryDelayMs = (retryDelayMs + 2_000L).coerceAtMost(10_000L)
                        }
                    }
                }
            }

            registerNetworkMonitor()

            val broadcaster = WifiDirectHostBroadcaster(
                context = appContext,
                onNetworkUpdated = { refreshHostAddresses() }
            )
            p2pBroadcaster = broadcaster

            p2pStatusJob?.cancel()
            p2pStatusJob = scope.launch {
                broadcaster.status.collectLatest { p2p ->
                    _state.update { it.copy(
                        hostAddresses = buildHostAddressList(p2p.groupOwnerIp),
                        p2pActive = p2p.isActive,
                        p2pPermissionMissing = p2p.permissionMissing,
                        p2pStatusText = p2p.statusText,
                        p2pGroupName = p2p.groupName
                    ) }
                }
            }

            if (boundPort > 0) {
                broadcaster.start(initialDto, boundPort)
            }

            _state.value = HostBroadcastState(
                isLive = true,
                matchId = matchId,
                broadcastId = identity.broadcastId,
                port = boundPort,
                cloudUrl = cloudPublisher.viewerUrl,
                hostAddresses = buildHostAddressList(broadcaster.status.value.groupOwnerIp),
                viewerCount = 0,
                errorMessage = null,
                p2pActive = broadcaster.status.value.isActive,
                p2pPermissionMissing = broadcaster.status.value.permissionMissing,
                p2pStatusText = broadcaster.status.value.statusText,
                p2pGroupName = broadcaster.status.value.groupName
            )

            repository.observeMatchSnapshot(matchId).collectLatest { updated ->
                if (updated == null) {
                    // Match was deleted -> stop broadcasting automatically
                    stopBroadcast(clearPersistedActiveMatch = true, notifyCloudEnded = true)
                    return@collectLatest
                }
                val dto = LiveBroadcastCodec.fromMatchSnapshot(
                    broadcastId = identity.broadcastId,
                    snapshot = updated,
                    viewerCount = server?.viewerCount ?: 0
                )
                lastSnapshotDto = dto
                server?.updateSnapshot(dto)
                broadcaster.updateSnapshot(dto)
                enqueueCloudPush(dto)
                _state.update { it.copy(
                    hostAddresses = buildHostAddressList(broadcaster.status.value.groupOwnerIp),
                    viewerCount = server?.viewerCount ?: 0
                ) }
            }
        }
    }

    fun clearViewerReports() {
        _state.update { it.copy(viewerReports = emptyList()) }
    }

    fun stopBroadcast(
        clearPersistedActiveMatch: Boolean = true,
        notifyCloudEnded: Boolean = true
    ) {
        if (clearPersistedActiveMatch) {
            StaticLiveChannelStore.setActiveLiveMatchId(appContext, null)
        }
        unregisterNetworkMonitor()
        observerJob?.cancel()
        observerJob = null
        p2pStatusJob?.cancel()
        p2pStatusJob = null
        p2pBroadcaster?.stop()
        p2pBroadcaster = null
        server?.stop()
        server = null
        cloudJob?.cancel()
        cloudJob = null
        cloudLatest.value = cloudPushSeq.incrementAndGet() to null
        if (notifyCloudEnded) {
            cloud?.let { ended -> scope.launch { ended.publishEnded() } }
        }
        cloud = null
        lastSnapshotDto = null
        _state.value = HostBroadcastState()
    }

    private fun enqueueCloudPush(snapshot: LiveSpectatorSnapshot) {
        cloudLatest.value = cloudPushSeq.incrementAndGet() to snapshot
    }

    private fun refreshHostAddresses() {
        val p2pIp = p2pBroadcaster?.status?.value?.groupOwnerIp
        val addrs = buildHostAddressList(p2pIp)
        // ponytail: atomic update; read-then-write from several IO coroutines used to drop isLive=true
        _state.update { cur -> if (cur.isLive) cur.copy(hostAddresses = addrs) else cur }
    }

    private fun registerNetworkMonitor() {
        unregisterNetworkMonitor()
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                refreshHostAddresses()
                lastSnapshotDto?.let { enqueueCloudPush(it) }
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                if (capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    refreshHostAddresses()
                }
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(cb)
            networkCallback = cb
        }
    }

    private fun unregisterNetworkMonitor() {
        val cb = networkCallback ?: return
        networkCallback = null
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
    }

    private fun buildHostAddressList(p2pGroupOwnerIp: String?): List<String> {
        val base = LiveWifiNetworkHelper.getLocalIpv4Addresses().toMutableList()
        if (!p2pGroupOwnerIp.isNullOrBlank() && p2pGroupOwnerIp !in base) {
            base.add(p2pGroupOwnerIp)
        }
        return base.distinct()
    }

    companion object {
        @Volatile
        private var INSTANCE: LiveBroadcastManager? = null

        fun getInstance(context: Context, repository: MatchRepository): LiveBroadcastManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LiveBroadcastManager(context.applicationContext, repository).also {
                    INSTANCE = it
                }
            }
        }
    }
}
