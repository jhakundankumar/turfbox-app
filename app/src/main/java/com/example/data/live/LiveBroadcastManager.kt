package com.example.data.live

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.data.model.MatchSnapshot
import com.example.data.repository.MatchRepository
import com.example.data.sync.PageWork
import com.example.data.sync.PhoneSync
import com.example.data.sync.SyncCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Remembers which match is on Wi-Fi, so it comes back when Android restarts the app. */
private object LiveStore {
    private const val PREFS_NAME = "turfbox_live_channel"
    private const val KEY_BROADCAST_ID = "static_broadcast_id"
    private const val KEY_SECRET_KEY = "static_broadcast_key"
    private const val KEY_ACTIVE_MATCH_ID = "active_live_match_id"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** "ID:key" of the one link older versions used for every match; given out once. */
    fun takeOldChannel(context: Context): String? {
        val saved = prefs(context)
        val id = saved.getString(KEY_BROADCAST_ID, null)
        val key = saved.getString(KEY_SECRET_KEY, null)
        saved.edit().remove(KEY_BROADCAST_ID).remove(KEY_SECRET_KEY).apply()
        return if (id.isNullOrBlank() || key.isNullOrBlank()) null else "$id:$key"
    }

    fun activeMatchId(context: Context): Long? = prefs(context).getLong(KEY_ACTIVE_MATCH_ID, -1L).takeIf { it > 0L }

    fun setActiveMatchId(context: Context, matchId: Long?) {
        prefs(context).edit().putLong(KEY_ACTIVE_MATCH_ID, matchId ?: -1L).apply()
    }
}

/**
 * Process-scoped coordinator that manages the host scorer's live broadcast over:
 * 1. TurfBox Live internet cloud relay: each match has its own link, and several matches can be live at once
 *    (the links are in PhoneSync, because a link moves with the match to whoever scores it)
 * 2. Wi-Fi / Hotspot LAN (UDP beacon + NSD + HTTP/WebSocket on port 48916)
 * 3. Wi-Fi Direct (P2P) Group Owner + DNS-SD service discovery (no router, hotspot, or internet needed)
 * Wi-Fi and Wi-Fi Direct carry one match: the one that went live last.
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

    // Internet live (TurfBox Live on Vercel), one sender per match
    private class CloudSender(val matchId: Long, val publisher: CloudLivePublisher, val job: Job)

    private val phoneSync = PhoneSync.get(appContext)
    private val senders = HashMap<String, CloudSender>() // match key -> sender; used only by followLinks()
    private val nudge = MutableStateFlow(0L) // the network came back: send now
    private val line = Mutex() // matches where nothing is happening go out one by one
    private val snapshots = repository.observeAllMatchSnapshots()
        .map { all -> all.associateBy { SyncCodec.matchKey(it.match) } }
        .shareIn(scope, SharingStarted.WhileSubscribed(5_000L), replay = 1)
    private var followJob: Job? = null
    private var toggleJob: Job? = null
    private var lanKey: String? = null

    private val _state = MutableStateFlow(HostBroadcastState())
    private val cloud = MutableStateFlow<Map<Long, CloudLive>>(emptyMap())
    val state: StateFlow<HostBroadcastState> = combine(_state, cloud) { lan, links -> lan.copy(cloud = links) }
        .stateIn(scope, SharingStarted.Eagerly, HostBroadcastState())

    /** Starts sending the live matches. Also resumes them if Android restarted the app while live. */
    @Synchronized
    fun restoreIfNeeded() {
        if (followJob != null) return
        followJob = scope.launch {
            LiveStore.activeMatchId(appContext)?.let { matchId ->
                val match = repository.observeMatchSnapshot(matchId).firstOrNull()?.match
                val key = match?.let { SyncCodec.matchKey(it) }
                if (key != null && key !in phoneSync.liveLinks.value) {
                    LiveStore.takeOldChannel(appContext)?.let { phoneSync.setLive(key, true, it) }
                }
                if (key != null && key in phoneSync.liveLinks.value) startLan(matchId, key) else LiveStore.setActiveMatchId(appContext, null)
            }
            launch { phoneSync.pageWork.collectLatest { doPageWork(it) } }
            phoneSync.liveLinks.collect { followLinks(it) }
        }
    }

    fun toggleLiveForMatch(matchId: Long) {
        // ponytail: a second tap while still starting used to cancel and restart the broadcast
        if (toggleJob?.isActive == true) return
        toggleJob = scope.launch {
            val match = repository.observeMatchSnapshot(matchId).firstOrNull()?.match
            if (match == null) {
                _state.update { it.copy(errorMessage = "Match not found to broadcast.") }
                return@launch
            }
            val key = SyncCodec.matchKey(match)
            val on = key !in phoneSync.liveLinks.value
            if (!on && phoneSync.ui.value.shareAll) phoneSync.hide(key, tell = true) else phoneSync.setLive(key, on)
            if (on) startLan(matchId, key) else if (lanKey == key) stopLan()
        }
    }

    /** One sender for every live match this phone scores. When another phone takes over, that phone sends. */
    private suspend fun followLinks(links: Map<String, String>) {
        for (key in senders.keys - links.keys) {
            val old = senders.remove(key) ?: continue
            cloud.update { it - old.matchId }
            scope.launch {
                old.job.cancelAndJoin()
                // A score that was still on its way could bring a hidden match back, so hide it again after that
                if (phoneSync.takeEnded(key)) old.publisher.publishEnded() else if (phoneSync.isLiveStopped(key)) old.publisher.publishHidden()
            }
        }
        val ids = if (links.keys.all { it in senders }) emptyMap() else phoneSync.matchIds()
        for ((key, link) in links) {
            if (key in senders) continue
            val matchId = ids[key] ?: continue
            val publisher = CloudLivePublisher(link.substringBefore(':'), link.substringAfter(':')) { phoneSync.board }
            cloud.update { it + (matchId to CloudLive(publisher.viewerUrl)) }
            senders[key] = CloudSender(matchId, publisher, scope.launch { send(key, matchId, link.substringBefore(':'), publisher) })
        }
        if (lanKey != null && lanKey !in phoneSync.liveLinks.value) stopLan()
    }

    private suspend fun send(key: String, matchId: Long, broadcastId: String, publisher: CloudLivePublisher) {
        val page = phoneSync.ui.map { it.livePage }.distinctUntilChanged()
        combine(snapshots.map { it[key] }.distinctUntilChanged(), page, nudge) { snapshot, url, _ -> snapshot to url }.collectLatest { (snapshot, url) ->
            if (snapshot == null) {
                if (phoneSync.matchIdFor(key) == null) phoneSync.hide(key) // deleted; a new match can be in the database just before it is here
                return@collectLatest
            }
            var retryDelayMs = 2_000L
            while (true) {
                val lan = _state.value
                val dto = LiveBroadcastCodec.fromMatchSnapshot(broadcastId, snapshot, if (lan.matchId == matchId) lan.viewerCount else 0)
                val idle = isIdle(key, snapshot)
                cloud.update { all -> all[matchId]?.let { all + (matchId to it.copy(active = !idle)) } ?: all }
                val stamp = if (idle) stampOf(dto) + url else ""
                if (idle && phoneSync.isSent(key, stamp)) return@collectLatest // viewers have it already
                val result = if (idle) line.withLock { publisher.publishWithResult(dto) } else publisher.publishWithResult(dto)
                if (result.success) {
                    if (result.reports.isNotEmpty()) {
                        cloud.update { all ->
                            val now = all[matchId] ?: return@update all
                            all + (matchId to now.copy(reports = (now.reports + result.reports).distinct()))
                        }
                    }
                    if (idle) { // the final score is out; an undo sends again
                        phoneSync.markSent(key, stamp)
                        return@collectLatest
                    }
                    // Gentle keepalive: refreshes server state, pulls viewer reports, and keeps LAN IPs fresh.
                    delay(15_000L)
                    refreshHostAddresses()
                } else {
                    // Network blip: retry quickly with progressive backoff up to 10s.
                    delay(retryDelayMs)
                    retryDelayMs = (retryDelayMs * 2).coerceAtMost(if (idle) 60_000L else 10_000L)
                }
            }
        }
    }

    /** Nothing is happening in this match: send it only when it changed, without the signal every 15 seconds. */
    private fun isIdle(key: String, snapshot: MatchSnapshot): Boolean =
        snapshot.isMatchOver || snapshot.match.status == "SCHEDULED" ||
            (key != lanKey && System.currentTimeMillis() - snapshot.match.updatedAt > 30 * 60_000L)

    /** Equal when viewers would see the same. */
    private fun stampOf(dto: LiveSpectatorSnapshot): String =
        SyncCodec.hash(LiveBroadcastCodec.encodeSnapshotJsonObject(dto.copy(updatedAtMs = 0L, viewerCount = 0)))

    /** Hides matches from viewers, and lists matches another phone scores. Tries again until it worked. */
    private suspend fun doPageWork(work: PageWork) {
        while (work.hide.isNotEmpty() || work.list.isNotEmpty()) {
            for ((id, key) in work.hide) {
                if (line.withLock { CloudLivePublisher(id, key).publishHidden() }) phoneSync.markHidden(id)
            }
            for ((match, link) in work.list) {
                val publisher = CloudLivePublisher(link.substringBefore(':'), link.substringAfter(':')) { phoneSync.board }
                if (line.withLock { publisher.publishListed() }) phoneSync.markListed(match)
            }
            delay(30_000L) // finished work changes the list, which starts this again without the wait
        }
    }

    fun onWifiDirectPermissionGranted() {
        val current = _state.value
        val snapshotDto = lastSnapshotDto ?: return
        if (!current.isLive || current.port <= 0) return
        val broadcaster = p2pBroadcaster ?: return
        broadcaster.start(snapshotDto, current.port)
    }

    @Synchronized
    private fun startLan(matchId: Long, key: String) {
        stopLan()
        val broadcastId = phoneSync.liveLinks.value[key]?.substringBefore(':') ?: return
        lanKey = key
        LiveStore.setActiveMatchId(appContext, matchId)

        observerJob = scope.launch {
            val initialMatch = repository.observeMatchSnapshot(matchId).firstOrNull()
                ?: return@launch // deleted: the cloud sender stops everything

            val hostServer = LiveMatchHostServer(
                context = appContext,
                broadcastId = broadcastId,
                onViewerCountChanged = { count ->
                    _state.update { it.copy(viewerCount = count) }
                }
            )
            val initialDto = LiveBroadcastCodec.fromMatchSnapshot(
                broadcastId = broadcastId,
                snapshot = initialMatch,
                viewerCount = 0
            )
            lastSnapshotDto = initialDto

            val startResult = hostServer.start(initialDto)
            val boundPort = if (startResult.isSuccess) {
                server = hostServer
                startResult.getOrDefault(LiveNetworkConfig.PREFERRED_WS_PORT)
            } else {
                // The internet link keeps working even if local socket binding fails.
                0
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
                broadcastId = broadcastId,
                port = boundPort,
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
                    return@collectLatest // deleted: the cloud sender stops everything
                }
                val dto = LiveBroadcastCodec.fromMatchSnapshot(
                    broadcastId = broadcastId,
                    snapshot = updated,
                    viewerCount = server?.viewerCount ?: 0
                )
                lastSnapshotDto = dto
                server?.updateSnapshot(dto)
                broadcaster.updateSnapshot(dto)
                _state.update { it.copy(
                    hostAddresses = buildHostAddressList(broadcaster.status.value.groupOwnerIp),
                    viewerCount = server?.viewerCount ?: 0
                ) }
            }
        }
    }

    fun clearViewerReports(matchId: Long) {
        cloud.update { all -> all[matchId]?.let { all + (matchId to it.copy(reports = emptyList())) } ?: all }
    }

    @Synchronized
    private fun stopLan() {
        lanKey = null
        LiveStore.setActiveMatchId(appContext, null)
        unregisterNetworkMonitor()
        observerJob?.cancel()
        observerJob = null
        p2pStatusJob?.cancel()
        p2pStatusJob = null
        p2pBroadcaster?.stop()
        p2pBroadcaster = null
        server?.stop()
        server = null
        lastSnapshotDto = null
        _state.value = HostBroadcastState()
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
                nudge.update { it + 1 }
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
