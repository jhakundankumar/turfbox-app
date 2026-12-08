package com.example.data.live

import android.content.Context
import com.example.data.repository.MatchRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * App-scoped coordinator that manages the host scorer's local live broadcast over:
 * 1. Wi-Fi / Hotspot LAN (UDP beacon + NSD + HTTP/WebSocket on port 48916)
 * 2. Wi-Fi Direct (P2P) Group Owner + DNS-SD service discovery (no router, hotspot, or internet needed)
 *
 * Observing MatchRepository in read-only mode guarantees the host phone remains the sole
 * source of truth and keeps broadcasting cleanly even if the scorer briefly visits Scorecard.
 */
class LiveBroadcastManager(
    private val context: Context,
    private val repository: MatchRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var server: LiveMatchHostServer? = null
    private var p2pBroadcaster: WifiDirectHostBroadcaster? = null
    private var observerJob: Job? = null
    private var p2pStatusJob: Job? = null
    private var lastSnapshotDto: LiveSpectatorSnapshot? = null

    // Internet live (TurfBox Live on Vercel). StateFlow conflates: one sequential uploader
    // always sends the newest snapshot, so slow networks never queue up stale balls.
    private var cloud: CloudLivePublisher? = null
    private var cloudJob: Job? = null
    private val cloudLatest = MutableStateFlow<LiveSpectatorSnapshot?>(null)

    private val _state = MutableStateFlow(HostBroadcastState())
    val state: StateFlow<HostBroadcastState> = _state.asStateFlow()

    fun toggleLiveForMatch(matchId: Long) {
        val current = _state.value
        if (current.isLive && current.matchId == matchId) {
            stopBroadcast()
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
        stopBroadcast()
        observerJob = scope.launch {
            val initialMatch = repository.observeMatchSnapshot(matchId).firstOrNull()
            if (initialMatch == null) {
                _state.value = HostBroadcastState(errorMessage = "Match not found to broadcast.")
                return@launch
            }

            val hostServer = LiveMatchHostServer(
                context = context.applicationContext,
                onViewerCountChanged = { count ->
                    _state.value = _state.value.copy(viewerCount = count)
                }
            )
            val initialDto = LiveBroadcastCodec.fromMatchSnapshot(
                broadcastId = hostServer.broadcastId,
                snapshot = initialMatch,
                viewerCount = 0
            )
            lastSnapshotDto = initialDto

            val startResult = hostServer.start(initialDto)
            if (startResult.isFailure) {
                _state.value = HostBroadcastState(
                    errorMessage = startResult.exceptionOrNull()?.message
                        ?: "Could not start local Wi-Fi broadcast."
                )
                return@launch
            }

            server = hostServer
            val boundPort = startResult.getOrDefault(LiveNetworkConfig.PREFERRED_WS_PORT)

            val cloudPublisher = CloudLivePublisher(hostServer.broadcastId)
            cloud = cloudPublisher
            cloudLatest.value = initialDto
            cloudJob = scope.launch {
                cloudLatest.filterNotNull().collect { snap ->
                    val reports = cloudPublisher.publish(snap)
                    if (reports.isNotEmpty()) {
                        _state.value = _state.value.copy(viewerReports = _state.value.viewerReports + reports)
                    }
                }
            }

            val broadcaster = WifiDirectHostBroadcaster(
                context = context.applicationContext,
                onNetworkUpdated = {
                    val p2pIp = p2pBroadcaster?.status?.value?.groupOwnerIp
                    val addrs = buildHostAddressList(p2pIp)
                    _state.value = _state.value.copy(hostAddresses = addrs)
                }
            )
            p2pBroadcaster = broadcaster

            p2pStatusJob?.cancel()
            p2pStatusJob = scope.launch {
                broadcaster.status.collectLatest { p2p ->
                    _state.value = _state.value.copy(
                        hostAddresses = buildHostAddressList(p2p.groupOwnerIp),
                        p2pActive = p2p.isActive,
                        p2pPermissionMissing = p2p.permissionMissing,
                        p2pStatusText = p2p.statusText,
                        p2pGroupName = p2p.groupName
                    )
                }
            }

            broadcaster.start(initialDto, boundPort)

            _state.value = HostBroadcastState(
                isLive = true,
                matchId = matchId,
                broadcastId = hostServer.broadcastId,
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
                    stopBroadcast()
                    return@collectLatest
                }
                val dto = LiveBroadcastCodec.fromMatchSnapshot(
                    broadcastId = hostServer.broadcastId,
                    snapshot = updated,
                    viewerCount = hostServer.viewerCount
                )
                lastSnapshotDto = dto
                hostServer.updateSnapshot(dto)
                broadcaster.updateSnapshot(dto)
                cloudLatest.value = dto
                _state.value = _state.value.copy(
                    hostAddresses = buildHostAddressList(broadcaster.status.value.groupOwnerIp),
                    viewerCount = hostServer.viewerCount
                )
            }
        }
    }

    fun clearViewerReports() {
        _state.value = _state.value.copy(viewerReports = emptyList())
    }

    fun stopBroadcast() {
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
        cloudLatest.value = null
        cloud?.let { ended -> scope.launch { ended.publishEnded() } }
        cloud = null
        lastSnapshotDto = null
        _state.value = HostBroadcastState()
    }

    private fun buildHostAddressList(p2pGroupOwnerIp: String?): List<String> {
        val base = LiveWifiNetworkHelper.getLocalIpv4Addresses().toMutableList()
        if (!p2pGroupOwnerIp.isNullOrBlank() && p2pGroupOwnerIp !in base) {
            base.add(p2pGroupOwnerIp)
        }
        return base.distinct()
    }
}
