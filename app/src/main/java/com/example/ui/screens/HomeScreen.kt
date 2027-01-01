package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import com.example.ui.theme.playBorder
import com.example.ui.theme.playPressable
import com.example.ui.theme.Button
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.live.HostBroadcastState
import com.example.data.model.MatchSnapshot
import com.example.ui.components.MiniRunWormSparkline
import com.example.ui.components.TurfLogoBadge
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.isPro
import com.example.ui.viewmodel.HomeUiState
import java.util.Locale

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    currentTheme: AppThemeMode,
    broadcastState: HostBroadcastState = HostBroadcastState(),
    onSelectTheme: (AppThemeMode) -> Unit,
    onStartNewMatch: () -> Unit,
    onMatchFromText: () -> Unit,
    onOpenTournaments: () -> Unit,
    onOpenMyTeams: () -> Unit,
    onOpenLiveMatch: (Long) -> Unit,
    onOpenLiveMatches: () -> Unit = {},
    onOpenScorecard: (Long) -> Unit,
    onOpenPlayers: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onReceiveMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val activeLiveMatch = uiState.liveMatches.firstOrNull()
    val upcomingMatches = uiState.allMatches
        .filter { it.match.status == "SCHEDULED" && it.match.tournamentId == null }
    val recentMatches = uiState.allMatches
        .filter { it.match.id != activeLiveMatch?.match?.id && it.match.status != "SCHEDULED" }
        .take(4)

    if (isPro()) {
        ProHome(
            uiState = uiState, live = activeLiveMatch, upcoming = upcomingMatches, recent = recentMatches,
            broadcastState = broadcastState, onStartNewMatch = onStartNewMatch, onMatchFromText = onMatchFromText, onOpenTournaments = onOpenTournaments,
            onOpenMyTeams = onOpenMyTeams, onOpenMatch = onOpenLiveMatch, onOpenLiveMatches = onOpenLiveMatches,
            onOpenScorecard = onOpenScorecard, onOpenHistory = onOpenHistory, onOpenSettings = onOpenSettings,
            onReceiveMatch = onReceiveMatch, modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        // Subtle top stadium floodlight wash in dark mode
        if (currentTheme == AppThemeMode.NIGHT_STADIUM) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                scoreColors.limeAccent.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Arena Brand Bar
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
                        TurfLogoBadge(size = 42.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "TurfBox",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "OFFLINE · BOX CRICKET",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.sp,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TurfSquareIconButton(
                            icon = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan match QR",
                            onClick = onReceiveMatch,
                            modifier = Modifier.testTag("home_top_scan_button")
                        )
                        TurfSquareIconButton(
                            icon = Icons.Default.Settings,
                            contentDescription = "Settings",
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        )
                    }
                }
            }

            // Live Match Hero Card (Page 1)
            if (activeLiveMatch != null) {
                item(key = "live_hero") {
                    LiveArenaHeroCard(
                        snapshot = activeLiveMatch,
                        onResume = { onOpenLiveMatch(activeLiveMatch.match.id) }
                    )
                }
            }

            // High-Contrast Ivory Hero CTA Card (Start a new match)
            item(key = "start_new_match_hero") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .playPressable(RoundedCornerShape(24.dp), true, onStartNewMatch)
                        .testTag("home_new_match_tile"),
                    shape = RoundedCornerShape(24.dp),
                    color = scoreColors.heroDockBg,
                    border = playBorder(null),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Start a new match",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                ),
                                color = scoreColors.heroDockOnBg
                            )
                            Text(
                                text = "Box rules, master over, toss — in 30 sec",
                                style = MaterialTheme.typography.bodySmall,
                                color = scoreColors.heroDockMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (currentTheme == AppThemeMode.NIGHT_STADIUM) {
                                        Color(0xFF0E1612)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Start new match",
                                tint = scoreColors.limeAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            item(key = "match_from_text") {
                OutlinedButton(
                    onClick = onMatchFromText,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("home_match_from_text"),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Default.ContentPaste, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Create match from text", fontWeight = FontWeight.Bold)
                }
            }

            // 2-Column Dark Action Tiles (Tournament | Receive match)
            item(key = "secondary_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ArenaQuickTile(
                        icon = Icons.Default.EmojiEvents,
                        iconTint = scoreColors.amberAccent,
                        iconBg = scoreColors.amberContainer,
                        title = "Tournament",
                        subtitle = if (uiState.tournamentsCount > 0) {
                            "${uiState.tournamentsCount} active · League"
                        } else {
                            "League · Knockout"
                        },
                        onClick = onOpenTournaments,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_tournament_tile")
                    )
                    ArenaQuickTile(
                        icon = Icons.Default.Bluetooth,
                        iconTint = scoreColors.skyAccent,
                        iconBg = scoreColors.skyContainer,
                        title = "Receive match",
                        subtitle = "QR · Bluetooth LE",
                        onClick = onReceiveMatch,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_receive_match_button")
                    )
                }
            }

            // Watch Live Matches (Auto-Discover over Wi-Fi / Hotspot)
            item(key = "watch_live_wifi_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenLiveMatches)
                        .testTag("home_live_matches_button"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(
                        width = if (broadcastState.isLive) 1.3.dp else 1.dp,
                        color = if (broadcastState.isLive) scoreColors.coralAccent.copy(alpha = 0.6f) else scoreColors.surfaceBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 15.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(scoreColors.coralContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Podcasts,
                                    contentDescription = "Live Matches",
                                    tint = scoreColors.coralAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Live Matches",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = scoreColors.coralContainer
                                    ) {
                                        Text(
                                            text = if (broadcastState.isLive) "ON AIR · ${broadcastState.viewerCount}" else "WI-FI",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.sp
                                            ),
                                            color = scoreColors.coralAccent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Auto-discover nearby scores on Wi-Fi / Hotspot",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = scoreColors.limeAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (upcomingMatches.isNotEmpty()) {
                item(key = "upcoming_header") {
                    Text(
                        text = "Upcoming · tap to toss & start",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(upcomingMatches, key = { "up_${it.match.id}" }) { snap ->
                    CompactMatchSummaryCard(snapshot = snap, onClick = { onOpenLiveMatch(snap.match.id) })
                }
            }

            // Recent Matches Section
            item(key = "recent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Recent",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onOpenHistory,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("home_see_all_matches")
                    ) {
                        Text(
                            text = "See all",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = scoreColors.limeAccent
                        )
                    }
                }
            }

            if (recentMatches.isEmpty()) {
                item(key = "empty_recent") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (activeLiveMatch != null) "Your live match is underway" else "No matches logged yet",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Completed box cricket fixtures, career stats, and tournament standings are saved locally on this phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(recentMatches, key = { it.match.id }) { snap ->
                    CompactMatchSummaryCard(
                        snapshot = snap,
                        onClick = {
                            if (snap.isMatchOver) onOpenScorecard(snap.match.id)
                            else onOpenLiveMatch(snap.match.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveArenaHeroCard(
    snapshot: MatchSnapshot,
    onResume: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val active = snapshot.activeInnings
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2
    val inningsTag = if (snapshot.activeInningsNumber == 2) "LIVE · 2ND INNINGS" else "LIVE · 1ST INNINGS"
    val masterLeft = (snapshot.match.masterOversPerInnings - active.masterOversUsed).coerceAtLeast(0)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_live_match_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top live pill + over count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scoreColors.coralContainer,
                    border = BorderStroke(1.dp, scoreColors.coralAccent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(scoreColors.coralAccent)
                        )
                        Text(
                            text = inningsTag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = scoreColors.coralAccent
                        )
                    }
                }
                Text(
                    text = "${snapshot.match.totalOvers}-over match",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Scoreline row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Text(
                        text = active.battingTeamName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(active.totalRuns.toString())
                            }
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            ) {
                                append("/${active.wickets}")
                            }
                        },
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = BarlowCondensedFontFamily,
                            fontSize = 54.sp,
                            lineHeight = 56.sp
                        )
                    )
                    Text(
                        text = "${active.oversFormatted} ov · CRR ${String.format(Locale.US, "%.2f", active.currentRunRate)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    modifier = Modifier.weight(0.8f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = if (inn2 != null) inn1.battingTeamName else active.bowlingTeamName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (inn2 != null) "${inn1.totalRuns}/${inn1.wickets}" else "Bowling",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 26.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (inn2 != null) {
                        Text(
                            text = "${inn1.oversFormatted} ov",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Inline Run Worm Sparkline
            MiniRunWormSparkline(
                innings1 = inn1,
                innings2 = inn2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // Footer: Chase equation + Resume CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (snapshot.runsNeeded != null && snapshot.ballsRemaining != null) {
                        Text(
                            text = buildAnnotatedString {
                                append("Need ")
                                withStyle(SpanStyle(color = scoreColors.limeAccent, fontWeight = FontWeight.Bold)) {
                                    append("${snapshot.runsNeeded}")
                                }
                                append(" off ${snapshot.ballsRemaining}")
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val rrrStr = snapshot.requiredRunRate?.let { String.format(Locale.US, "RRR %.1f", it) } ?: ""
                        val masterStr = when {
                            snapshot.match.masterOversPerInnings <= 0 -> ""
                            masterLeft > 0 -> " · Master over left"
                            else -> " · Master used"
                        }
                        Text(
                            text = "$rrrStr$masterStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "${active.remainingBalls} balls left in 1st inn",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (masterLeft > 0) "$masterLeft master over available" else snapshot.match.venue,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scoreColors.limeAccent,
                        contentColor = scoreColors.onLimeAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("home_resume_live_button")
                ) {
                    Text(
                        text = "Resume",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaQuickTile(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CompactMatchSummaryCard(
    snapshot: MatchSnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2
    val barColor = when {
        !snapshot.isMatchOver -> scoreColors.amberAccent
        snapshot.resultText.contains("Tie", ignoreCase = true) -> scoreColors.amberAccent
        else -> scoreColors.limeAccent
    }
    val headlineScore = if (inn2 != null) {
        "${inn2.totalRuns}/${inn2.wickets}"
    } else {
        "${inn1.totalRuns}/${inn1.wickets}"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "${snapshot.match.teamAName} vs ${snapshot.match.teamBName}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = snapshot.resultText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = headlineScore,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
