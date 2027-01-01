package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Visibility
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.live.LiveBallDto
import com.example.data.live.LiveInningsDto
import com.example.data.live.LiveSpectatorSnapshot
import com.example.data.live.SpectatorConnectionStatus
import com.example.ui.components.TurfBackButton
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.viewmodel.SpectatorScoreboardUiState
import java.util.Locale

/**
 * Strictly READ-ONLY spectator scoreboard screen.
 * Contains zero scoring controls, zero edit buttons, and never sends mutations to the host.
 */
@Composable
fun SpectatorScoreboardScreen(
    uiState: SpectatorScoreboardUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Live View, 1 = Scorecard
    var scorecardInningsTab by remember { mutableIntStateOf(0) }

    val pulseTransition = rememberInfiniteTransition(label = "spec_live_pulse")
    val liveDotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "spec_dot_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val snap = uiState.snapshot

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar: Back + Matchup + Connection Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TurfBackButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("spectator_back_button")
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "SPECTATOR · READ-ONLY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (snap != null) "${snap.teamAName} vs ${snap.teamBName}" else "Connecting…",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ConnectionStatusPill(
                    status = uiState.status,
                    liveDotAlpha = liveDotAlpha
                )
            }

            // Connection Status Alert Banner (when reconnecting / ended / error)
            if (uiState.status != SpectatorConnectionStatus.CONNECTED) {
                SpectatorConnectionBanner(
                    status = uiState.status,
                    errorMessage = uiState.errorMessage,
                    onRetry = onRetry,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (snap == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        CircularProgressIndicator(color = scoreColors.limeAccent)
                        Text(
                            text = "Connecting to live scoreboard…",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Make sure you stay connected to the same Wi-Fi or hotspot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Segmented Live / Full Scorecard Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Live Match", "Scorecard").forEachIndexed { idx, label ->
                        val selected = selectedTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedTab = idx }
                                .testTag("spectator_tab_$idx"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) scoreColors.limeAccent else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (selected) scoreColors.limeAccent else scoreColors.surfaceBorder
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) scoreColors.onLimeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }

                if (selectedTab == 0) {
                    SpectatorLiveTab(
                        snapshot = snap,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    val availableInnings = listOfNotNull(snap.innings1, snap.innings2)
                    val safeIdx = scorecardInningsTab.coerceIn(0, availableInnings.lastIndex)
                    SpectatorScorecardTab(
                        snapshot = snap,
                        inningsList = availableInnings,
                        selectedIdx = safeIdx,
                        onSelectInnings = { scorecardInningsTab = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusPill(
    status: SpectatorConnectionStatus,
    liveDotAlpha: Float
) {
    val scoreColors = LocalTurfScoreColors.current
    val (bg, fg, label, showDot) = when (status) {
        SpectatorConnectionStatus.CONNECTED -> Quad(scoreColors.coralContainer, scoreColors.coralAccent, "LIVE", true)
        SpectatorConnectionStatus.CONNECTING -> Quad(scoreColors.skyContainer, scoreColors.skyAccent, "JOINING", false)
        SpectatorConnectionStatus.RECONNECTING -> Quad(scoreColors.amberContainer, scoreColors.amberAccent, "RETRY", false)
        SpectatorConnectionStatus.BROADCAST_ENDED -> Quad(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant, "ENDED", false)
        SpectatorConnectionStatus.ERROR -> Quad(scoreColors.coralContainer, scoreColors.coralAccent, "OFFLINE", false)
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.5f)),
        modifier = Modifier.testTag("spectator_connection_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(liveDotAlpha)
                        .clip(CircleShape)
                        .background(fg)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                ),
                color = fg
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun SpectatorConnectionBanner(
    status: SpectatorConnectionStatus,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val message = when (status) {
        SpectatorConnectionStatus.CONNECTING -> "Joining live match stream…"
        SpectatorConnectionStatus.RECONNECTING -> "Connection interrupted · Reconnecting automatically…"
        SpectatorConnectionStatus.BROADCAST_ENDED -> "The scorer stopped the live broadcast."
        SpectatorConnectionStatus.ERROR -> errorMessage ?: "Unable to reach host device."
        SpectatorConnectionStatus.CONNECTED -> return
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = scoreColors.amberContainer,
        border = BorderStroke(1.dp, scoreColors.amberAccent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.amberAccent,
                    contentColor = Color(0xFF1A1200)
                ),
                modifier = Modifier.testTag("spectator_retry_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Retry", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun SpectatorLiveTab(
    snapshot: LiveSpectatorSnapshot,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val active = snapshot.activeInnings

    val chaseProgress = if (snapshot.target != null && snapshot.target > 0) {
        (active.totalRuns.toFloat() / snapshot.target.toFloat()).coerceIn(0f, 1f)
    } else {
        val totalBalls = (active.totalOversLimit * 6).coerceAtLeast(1)
        val bowled = (totalBalls - active.remainingBalls).coerceAtLeast(0)
        (bowled.toFloat() / totalBalls.toFloat()).coerceIn(0f, 1f)
    }

    val battingCaptain = if (active.battingTeamName == snapshot.teamAName) snapshot.teamACaptain else snapshot.teamBCaptain
    val bowlingCaptain = if (active.bowlingTeamName == snapshot.teamAName) snapshot.teamACaptain else snapshot.teamBCaptain

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Live Scoreboard Card
        item(key = "hero_score") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.2.dp, scoreColors.limeAccent.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (snapshot.target != null) {
                                "2ND INNINGS · TARGET ${snapshot.target}"
                            } else {
                                "1ST INNINGS · ${snapshot.totalOvers} OVERS"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = scoreColors.limeAccent
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${snapshot.viewerCount} watching",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = active.battingTeamName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)) {
                                        append(active.totalRuns.toString())
                                    }
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))) {
                                        append("/${active.wickets}")
                                    }
                                },
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontSize = 62.sp,
                                    lineHeight = 62.sp
                                ),
                                modifier = Modifier.testTag("spectator_score_display")
                            )
                            Text(
                                text = "${active.oversFormatted} ov · CRR ${String.format(Locale.US, "%.2f", active.currentRunRate)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            if (snapshot.runsNeeded != null && snapshot.ballsRemaining != null && !snapshot.isMatchOver) {
                                Text(
                                    text = "NEED",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = snapshot.runsNeeded.toString(),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = BarlowCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 38.sp,
                                        lineHeight = 38.sp
                                    ),
                                    color = scoreColors.limeAccent
                                )
                                Text(
                                    text = "off ${snapshot.ballsRemaining} balls" +
                                        (snapshot.requiredRunRate?.let { " · RRR ${String.format(Locale.US, "%.2f", it)}" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = if (snapshot.isMatchOver) "RESULT" else "LEFT",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (snapshot.isMatchOver) "FT" else "${active.remainingBalls}b",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = BarlowCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 36.sp,
                                        lineHeight = 36.sp
                                    ),
                                    color = scoreColors.limeAccent
                                )
                            }
                        }
                    }

                    // Progress track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(chaseProgress.coerceAtLeast(0.03f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(3.dp))
                                .background(scoreColors.limeAccent)
                        )
                    }

                    if (snapshot.isMatchOver || snapshot.isInningsBreak) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (snapshot.isMatchOver) scoreColors.turfContainer else scoreColors.amberContainer,
                            border = BorderStroke(
                                1.dp,
                                if (snapshot.isMatchOver) scoreColors.limeAccent else scoreColors.amberAccent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (snapshot.isMatchOver) snapshot.resultText.ifBlank { "Match Completed" }
                                else "Innings Break · Target ${(snapshot.innings1.totalRuns + 1)} runs",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Status Pills (Master Over 2x / Free Hit / Last Man)
        if (snapshot.masterOverActiveNow || active.isFreeHit || active.isLastManActive) {
            item(key = "pills") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (snapshot.masterOverActiveNow) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scoreColors.amberContainer,
                            border = BorderStroke(1.dp, scoreColors.amberAccent)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = scoreColors.amberAccent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${snapshot.masterOverMultiplier}× MASTER OVER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scoreColors.amberAccent
                                )
                            }
                        }
                    }
                    if (active.isFreeHit) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scoreColors.amberContainer,
                            border = BorderStroke(1.dp, scoreColors.amberAccent)
                        ) {
                            Text(
                                text = "FREE HIT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = scoreColors.amberAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (active.isLastManActive) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = scoreColors.skyContainer,
                            border = BorderStroke(1.dp, scoreColors.skyAccent)
                        ) {
                            Text(
                                text = "LAST WICKET",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = scoreColors.skyAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Current Over Ball Strip
        item(key = "current_over") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(
                    width = if (snapshot.masterOverActiveNow) 1.3.dp else 1.dp,
                    color = if (snapshot.masterOverActiveNow) scoreColors.amberAccent else scoreColors.surfaceBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Over ${active.currentOverNumber}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${if (active.currentOverRuns >= 0) "+" else ""}${active.currentOverRuns} runs",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (snapshot.masterOverActiveNow) scoreColors.amberAccent else scoreColors.limeAccent
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        active.currentOverBalls.forEach { ball ->
                            SpectatorBallPill(ball = ball, size = 38.dp)
                        }
                        repeat(active.emptySlotsInOver) {
                            SpectatorEmptySlot(size = 38.dp)
                        }
                    }
                }
            }
        }

        // Batters on Crease (Read-only cards)
        item(key = "batters") {
            val strikerStats = active.batters.firstOrNull { it.name == active.striker }
            val nonStrikerStats = active.batters.firstOrNull { it.name == active.nonStriker }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReadOnlyBatterCard(
                    label = "ON STRIKE",
                    name = active.striker.ifBlank { "—" },
                    runs = strikerStats?.runs ?: 0,
                    balls = strikerStats?.ballsFaced ?: 0,
                    fours = strikerStats?.fours ?: 0,
                    sixes = strikerStats?.sixes ?: 0,
                    isOnStrike = true,
                    isCaptain = active.striker.isNotBlank() && active.striker.equals(battingCaptain, ignoreCase = true),
                    modifier = Modifier.weight(1f)
                )
                ReadOnlyBatterCard(
                    label = "NON-STRIKER",
                    name = active.nonStriker.ifBlank { "—" },
                    runs = nonStrikerStats?.runs ?: 0,
                    balls = nonStrikerStats?.ballsFaced ?: 0,
                    fours = nonStrikerStats?.fours ?: 0,
                    sixes = nonStrikerStats?.sixes ?: 0,
                    isOnStrike = false,
                    isCaptain = active.nonStriker.isNotBlank() && active.nonStriker.equals(battingCaptain, ignoreCase = true),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Current Bowler Card (Read-only)
        item(key = "bowler") {
            val bowlerStats = active.bowlers.firstOrNull { it.name == active.currentBowler }
            val isBowlerCaptain = active.currentBowler.isNotBlank() &&
                active.currentBowler.equals(bowlingCaptain, ignoreCase = true)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(scoreColors.coralContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsCricket,
                                contentDescription = null,
                                tint = scoreColors.coralAccent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = active.currentBowler.ifBlank { "Bowler" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isBowlerCaptain) {
                            SpectatorCaptainTag()
                        }
                    }
                    Text(
                        text = if (bowlerStats != null) {
                            "${bowlerStats.oversFormatted} – ${bowlerStats.maidens} – ${bowlerStats.runsConceded} – ${bowlerStats.wickets}"
                        } else {
                            "0.0 – 0 – 0 – 0"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // First Innings Mini Summary during 2nd Innings
        if (snapshot.innings2 != null) {
            item(key = "inn1_summary") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1st Inn · ${snapshot.innings1.battingTeamName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${snapshot.innings1.totalRuns}/${snapshot.innings1.wickets} (${snapshot.innings1.oversFormatted})",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpectatorScorecardTab(
    snapshot: LiveSpectatorSnapshot,
    inningsList: List<LiveInningsDto>,
    selectedIdx: Int,
    onSelectInnings: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val inn = inningsList[selectedIdx]
    val battingCaptain = if (inn.battingTeamName == snapshot.teamAName) snapshot.teamACaptain else snapshot.teamBCaptain

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (inningsList.size > 1) {
            item(key = "inn_switcher") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    inningsList.forEachIndexed { idx, item ->
                        val selected = idx == selectedIdx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectInnings(idx) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) scoreColors.turfContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (selected) scoreColors.limeAccent else scoreColors.surfaceBorder)
                        ) {
                            Text(
                                text = "${item.battingTeamName} (${item.totalRuns}/${item.wickets})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Batting Card
        item(key = "batting_table") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("BATTER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.9f))
                        Text("R", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                        Text("B", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                        Text("4s", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                        Text("6s", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                        Text("SR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    val batted = inn.batters.filter { it.didBat || it.name == inn.striker || it.name == inn.nonStriker }
                    if (batted.isEmpty()) {
                        Text("No batting stats yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        batted.forEach { b ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.9f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (b.name == inn.striker) "${b.name}*" else b.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (!b.isOut) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (b.name.equals(battingCaptain, ignoreCase = true)) {
                                            SpectatorCaptainTag()
                                        }
                                    }
                                    Text(
                                        text = b.dismissalText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("${b.runs}", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                                Text("${b.ballsFaced}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                                Text("${b.fours}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                                Text("${b.sixes}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                                Text(String.format(Locale.US, "%.0f", b.strikeRate), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Extras: ${inn.extras.total} (wd ${inn.extras.wides}, nb ${inn.extras.noBalls}, b ${inn.extras.byes}, lb ${inn.extras.legByes})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Bowling Card
        item(key = "bowling_table") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text("BOWLER", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.9f))
                        Text("O", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.65f))
                        Text("M", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.45f))
                        Text("R", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                        Text("W", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                        Text("EC", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    if (inn.bowlers.isEmpty()) {
                        Text("No overs bowled yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        inn.bowlers.forEach { bw ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val bowlingCaptain = if (inn.battingTeamName == snapshot.teamAName) snapshot.teamBCaptain else snapshot.teamACaptain
                                Text(com.example.ui.components.withC(bw.name, bowlingCaptain), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1.9f))
                                Text(bw.oversFormatted, style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), textAlign = TextAlign.End, modifier = Modifier.weight(0.65f))
                                Text("${bw.maidens}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.45f))
                                Text("${bw.runsConceded}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                                Text("${bw.wickets}", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = if (bw.wickets > 0) scoreColors.coralAccent else MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End, modifier = Modifier.weight(0.5f))
                                Text(String.format(Locale.US, "%.1f", bw.economyRate), style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }

        if (inn.fallOfWickets.isNotEmpty()) {
            item(key = "fow") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "FALL OF WICKETS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = inn.fallOfWickets.joinToString("  ·  ") {
                                "${it.wicketNumber}-${it.scoreAtFall} (${it.batterName}, ${it.overFormatted})"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyBatterCard(
    label: String,
    name: String,
    runs: Int,
    balls: Int,
    fours: Int,
    sixes: Int,
    isOnStrike: Boolean,
    isCaptain: Boolean,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = if (isOnStrike) 1.4.dp else 1.dp,
            color = if (isOnStrike) scoreColors.limeAccent else scoreColors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    fontSize = 9.5.sp
                ),
                color = if (isOnStrike) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isCaptain) {
                    SpectatorCaptainTag()
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = runs.toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "($balls)",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Text(
                text = "${fours}×4 · ${sixes}×6",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SpectatorCaptainTag() {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = scoreColors.amberContainer,
        border = BorderStroke(0.8.dp, scoreColors.amberAccent.copy(alpha = 0.6f))
    ) {
        Text(
            text = "C",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.sp,
                lineHeight = 10.sp
            ),
            color = scoreColors.amberAccent,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun SpectatorBallPill(ball: LiveBallDto, size: Dp) {
    val scoreColors = LocalTurfScoreColors.current
    val (bg, fg, border) = when {
        ball.isWicket -> Triple(scoreColors.coralContainer, scoreColors.coralAccent, scoreColors.coralAccent)
        ball.isSix -> Triple(scoreColors.sixAccent, scoreColors.sixOnAccent, scoreColors.sixAccent)
        ball.isFour -> Triple(scoreColors.skyContainer, scoreColors.skyAccent, scoreColors.skyAccent)
        ball.isExtra -> Triple(scoreColors.amberContainer, scoreColors.amberAccent, scoreColors.amberAccent)
        else -> Triple(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, scoreColors.surfaceBorder)
    }
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = ball.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (ball.label.length > 2) 9.sp else 12.sp
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SpectatorEmptySlot(size: Dp) {
    val borderCol = LocalTurfScoreColors.current.surfaceBorder
    Canvas(modifier = Modifier.size(size)) {
        drawCircle(
            color = borderCol,
            style = Stroke(
                width = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        )
    }
}
