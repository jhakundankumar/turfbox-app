package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.live.DiscoveredLiveMatch
import com.example.data.live.LiveDiscoveryTransport
import com.example.data.live.WifiDirectPermissionHelper
import com.example.ui.components.TurfBackButton
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.viewmodel.LiveMatchesUiState

@Composable
fun LiveMatchesScreen(
    uiState: LiveMatchesUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onWifiDirectPermissionGranted: () -> Unit,
    onSelectLanMatch: (hostIp: String, port: Int) -> Unit,
    onConnectP2pMatch: (DiscoveredLiveMatch) -> Unit,
    onCancelP2pConnect: () -> Unit,
    onConsumeConnectedP2pTarget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val p2p = uiState.p2pStatus

    val p2pPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            onWifiDirectPermissionGranted()
        }
    }

    // Automatically open the spectator scoreboard once Wi-Fi Direct P2P group connects & resolves Group Owner IP
    LaunchedEffect(uiState.connectedP2pTarget) {
        val target = uiState.connectedP2pTarget ?: return@LaunchedEffect
        onConsumeConnectedP2pTarget()
        onSelectLanMatch(target.hostIp, target.port)
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_radar_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val radarScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radar_scale"
    )

    val canDiscoverSomething = uiState.isWifiConnected || (p2p.isSupported && p2p.hasPermission && p2p.isP2pEnabled)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TurfBackButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("live_matches_back_button")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Live Matches",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "WI-FI DIRECT (P2P) · WI-FI & HOTSPOT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    TurfSquareIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Scan again",
                        onClick = onRefresh,
                        modifier = Modifier.testTag("live_matches_refresh_button")
                    )
                }
            }

            // Network & Auto-Discovery Status Banner
            item(key = "status_banner") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = if (canDiscoverSomething) scoreColors.turfContainer else scoreColors.amberContainer,
                    border = BorderStroke(
                        1.dp,
                        if (canDiscoverSomething) scoreColors.limeAccent.copy(alpha = 0.45f)
                        else scoreColors.amberAccent.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .scale(if (canDiscoverSomething) radarScale else 1f)
                                .clip(CircleShape)
                                .background(
                                    if (canDiscoverSomething) scoreColors.limeAccent.copy(alpha = 0.16f)
                                    else scoreColors.amberAccent.copy(alpha = 0.18f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    uiState.isWifiConnected -> Icons.Default.Wifi
                                    p2p.isSupported && p2p.hasPermission && p2p.isP2pEnabled -> Icons.Default.WifiTethering
                                    else -> Icons.Default.WifiOff
                                },
                                contentDescription = null,
                                tint = if (canDiscoverSomething) scoreColors.limeAccent else scoreColors.amberAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = when {
                                    uiState.matches.isNotEmpty() ->
                                        "${uiState.matches.size} live match${if (uiState.matches.size == 1) "" else "es"} found nearby"
                                    uiState.isWifiConnected && p2p.hasPermission && p2p.isP2pEnabled ->
                                        "Scanning Wi-Fi Direct & Local Network…"
                                    p2p.isSupported && p2p.hasPermission && p2p.isP2pEnabled ->
                                        "Scanning Wi-Fi Direct (No Router Needed)…"
                                    uiState.isWifiConnected ->
                                        "Scanning local Wi-Fi / Hotspot…"
                                    else ->
                                        "Turn on Wi-Fi or Enable Wi-Fi Direct"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    p2p.isSupported && p2p.hasPermission && p2p.isP2pEnabled ->
                                        "Discovers nearby scorers peer-to-peer via Wi-Fi Direct or on the same Wi-Fi/hotspot — zero internet required."
                                    uiState.isWifiConnected ->
                                        "Matches on this Wi-Fi/hotspot appear automatically. Enable Wi-Fi Direct below for direct phone-to-phone discovery."
                                    else ->
                                        "Enable Wi-Fi Direct below for direct phone-to-phone discovery, or join the scorer's hotspot."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Wi-Fi Direct Permission Prompt Card (when hardware supports P2P but permission isn't granted yet)
            if (p2p.isSupported && !p2p.hasPermission) {
                item(key = "p2p_permission_card") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wifi_direct_permission_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = scoreColors.skyContainer,
                        border = BorderStroke(1.dp, scoreColors.skyAccent.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WifiTethering,
                                    contentDescription = null,
                                    tint = scoreColors.skyAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Enable Wi-Fi Direct (P2P)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Connect directly phone-to-phone with no Wi-Fi router or hotspot.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    p2pPermissionLauncher.launch(WifiDirectPermissionHelper.requiredPermissions())
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scoreColors.skyAccent,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier.testTag("enable_wifi_direct_button")
                            ) {
                                Text(
                                    text = "Allow",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // Active P2P Connecting Banner
            if (p2p.connectingDeviceAddress != null) {
                item(key = "p2p_connecting_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wifi_direct_connecting_banner"),
                        shape = RoundedCornerShape(18.dp),
                        color = scoreColors.amberContainer,
                        border = BorderStroke(1.2.dp, scoreColors.amberAccent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = scoreColors.amberAccent
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Connecting via Wi-Fi Direct…",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = p2p.connectingMatchTitle ?: "Joining scorer's peer-to-peer group",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onCancelP2pConnect,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("cancel_wifi_direct_connect_button")
                            ) {
                                Text("Cancel", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // P2P Error Notice if any
            if (!p2p.errorMessage.isNullOrBlank()) {
                item(key = "p2p_error") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = scoreColors.coralContainer,
                        border = BorderStroke(1.dp, scoreColors.coralAccent.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = p2p.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (uiState.matches.isEmpty()) {
                item(key = "empty_state") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(scoreColors.skyContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Podcasts,
                                    contentDescription = null,
                                    tint = scoreColors.skyAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "Waiting for live broadcasts",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ask the scorer to tap \"Make Live\" on their scoring screen. Nearby phones connect automatically over Wi-Fi Direct (P2P) — even without a router, hotspot, or internet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, scoreColors.surfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = scoreColors.limeAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Spectators always get strict read-only access.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(uiState.matches, key = { "${it.transport.name}_${it.broadcastId}" }) { match ->
                    val isThisConnecting = match.transport == LiveDiscoveryTransport.WIFI_DIRECT &&
                        p2p.connectingDeviceAddress != null &&
                        p2p.connectingDeviceAddress == match.p2pDeviceAddress

                    DiscoveredLiveMatchCard(
                        match = match,
                        liveDotAlpha = pulseAlpha,
                        isConnecting = isThisConnecting,
                        onWatch = {
                            if (match.transport == LiveDiscoveryTransport.WIFI_DIRECT && match.hostIp.isBlank()) {
                                onConnectP2pMatch(match)
                            } else {
                                onSelectLanMatch(match.hostIp, match.port)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoveredLiveMatchCard(
    match: DiscoveredLiveMatch,
    liveDotAlpha: Float,
    isConnecting: Boolean,
    onWatch: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val isP2p = match.transport == LiveDiscoveryTransport.WIFI_DIRECT

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = !isConnecting, onClick = onWatch)
            .testTag("discovered_live_match_${match.broadcastId}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.4.dp,
            if (isP2p) scoreColors.skyAccent.copy(alpha = 0.6f)
            else scoreColors.coralAccent.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top badges: Pulsing LIVE + Transport badge + Viewer count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scoreColors.coralContainer,
                        border = BorderStroke(1.dp, scoreColors.coralAccent.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(liveDotAlpha)
                                    .clip(CircleShape)
                                    .background(scoreColors.coralAccent)
                            )
                            Text(
                                text = if (match.isMatchOver) "LIVE · FT"
                                else if (match.inningsNumber == 2) "LIVE · 2ND"
                                else "LIVE · 1ST",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = scoreColors.coralAccent
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isP2p) scoreColors.skyContainer else scoreColors.turfContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isP2p) scoreColors.skyAccent.copy(alpha = 0.5f)
                            else scoreColors.limeAccent.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isP2p) Icons.Default.Devices else Icons.Default.Wifi,
                                contentDescription = null,
                                tint = if (isP2p) scoreColors.skyAccent else scoreColors.limeAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isP2p) "WI-FI DIRECT" else "WI-FI LAN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = if (isP2p) scoreColors.skyAccent else scoreColors.limeAccent
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${match.viewerCount}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "${match.totalOvers} ov",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Matchup & Big Score
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${match.teamAName} vs ${match.teamBName}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${match.battingTeamName} batting",
                        style = MaterialTheme.typography.bodySmall,
                        color = scoreColors.limeAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val secondaryLabel = when {
                        isP2p && !match.p2pDeviceName.isNullOrBlank() -> "Peer: ${match.p2pDeviceName}"
                        match.venue.isNotBlank() -> match.venue
                        else -> ""
                    }
                    if (secondaryLabel.isNotBlank()) {
                        Text(
                            text = secondaryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = match.scoreText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            lineHeight = 36.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "(${match.oversText} ov)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = match.statusLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = scoreColors.amberAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = onWatch,
                    enabled = !isConnecting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isP2p) scoreColors.skyAccent else scoreColors.limeAccent,
                        contentColor = if (isP2p) MaterialTheme.colorScheme.onSecondary else scoreColors.onLimeAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("watch_live_match_${match.broadcastId}")
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Connecting…",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    } else {
                        Text(
                            text = if (isP2p && match.hostIp.isBlank()) "Connect" else "Watch",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
