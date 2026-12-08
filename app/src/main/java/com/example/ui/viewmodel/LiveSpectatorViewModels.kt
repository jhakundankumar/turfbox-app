package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.live.DiscoveredLiveMatch
import com.example.data.live.LiveMatchDiscoveryClient
import com.example.data.live.LiveSpectatorClient
import com.example.data.live.LiveSpectatorSnapshot
import com.example.data.live.P2pConnectedTarget
import com.example.data.live.SpectatorConnectionStatus
import com.example.data.live.WifiDirectSpectatorService
import com.example.data.live.WifiDirectSpectatorStatus
import com.example.data.live.WifiDirectTxtCodec
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class LiveMatchesUiState(
    val matches: List<DiscoveredLiveMatch> = emptyList(),
    val isWifiConnected: Boolean = true,
    val isScanning: Boolean = true,
    val p2pStatus: WifiDirectSpectatorStatus = WifiDirectSpectatorStatus(),
    val connectedP2pTarget: P2pConnectedTarget? = null
)

class LiveMatchesViewModel(
    context: Context
) : ViewModel() {

    private val appContext = context.applicationContext
    private val discoveryClient = LiveMatchDiscoveryClient(appContext)
    private val p2pService = WifiDirectSpectatorService(appContext)

    val uiState: StateFlow<LiveMatchesUiState> = combine(
        discoveryClient.matches,
        p2pService.matches,
        discoveryClient.isWifiConnected,
        p2pService.status,
        p2pService.connectedTarget
    ) { lanMatches, p2pMatches, wifiConnected, p2pStatus, connectedTarget ->
        LiveMatchesUiState(
            matches = WifiDirectTxtCodec.mergeDiscoveredMatches(lanMatches, p2pMatches),
            isWifiConnected = wifiConnected,
            isScanning = true,
            p2pStatus = p2pStatus,
            connectedP2pTarget = connectedTarget
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LiveMatchesUiState()
    )

    init {
        discoveryClient.start()
        p2pService.start()
    }

    fun onWifiDirectPermissionGranted() {
        p2pService.onPermissionGranted()
    }

    fun refreshNow() {
        discoveryClient.triggerImmediateProbe()
        p2pService.triggerDiscoveryPass()
    }

    fun connectToP2pMatch(match: DiscoveredLiveMatch) {
        p2pService.connectToMatch(match)
    }

    fun cancelP2pConnect() {
        p2pService.cancelConnect()
    }

    fun consumeConnectedP2pTarget() {
        p2pService.consumeConnectedTarget()
    }

    override fun onCleared() {
        discoveryClient.stop()
        p2pService.stop()
        super.onCleared()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LiveMatchesViewModel(context.applicationContext) as T
        }
    }
}

data class SpectatorScoreboardUiState(
    val hostIp: String,
    val port: Int,
    val status: SpectatorConnectionStatus = SpectatorConnectionStatus.CONNECTING,
    val snapshot: LiveSpectatorSnapshot? = null,
    val errorMessage: String? = null
)

class SpectatorScoreboardViewModel(
    context: Context,
    private val hostIp: String,
    private val port: Int
) : ViewModel() {

    private val spectatorClient = LiveSpectatorClient(
        context = context.applicationContext,
        hostIp = hostIp,
        port = port
    )

    val uiState: StateFlow<SpectatorScoreboardUiState> = combine(
        spectatorClient.status,
        spectatorClient.snapshot,
        spectatorClient.errorMessage
    ) { status, snapshot, err ->
        SpectatorScoreboardUiState(
            hostIp = hostIp,
            port = port,
            status = status,
            snapshot = snapshot,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpectatorScoreboardUiState(hostIp = hostIp, port = port)
    )

    init {
        spectatorClient.connect()
    }

    fun retryConnection() {
        spectatorClient.reconnectNow()
    }

    override fun onCleared() {
        spectatorClient.disconnect()
        super.onCleared()
    }

    class Factory(
        private val context: Context,
        private val hostIp: String,
        private val port: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SpectatorScoreboardViewModel(context.applicationContext, hostIp, port) as T
        }
    }
}
