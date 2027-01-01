package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsCricket
import com.example.ui.theme.Button
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchSnapshot
import com.example.data.model.TurfRecords
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.StatMiniBadge
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// =========================================================================
// PAGE 14 — MATCHES ARCHIVE SCREEN
// =========================================================================

@Composable
fun HistoryScreen(
    matches: List<MatchSnapshot>,
    deletedMatches: List<MatchSnapshot> = emptyList(),
    onOpenLiveMatch: (Long) -> Unit,
    onOpenScorecard: (Long) -> Unit,
    onRematch: (Long, String, String) -> Unit,
    onDeleteMatch: (Long) -> Unit,
    onRestoreMatch: (Long) -> Unit = {},
    onPermanentlyDeleteMatch: (Long) -> Unit = {},
    onEmptyRecycleBin: () -> Unit = {},
    onReceiveMatch: () -> Unit,
    onOpenFollowing: () -> Unit = {},
    onWatch: (page: String, matchId: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    var searchQuery by remember { mutableStateOf("") }
    var filterIdx by remember { mutableIntStateOf(0) } // 0=All, 1=Live, 2=Completed, 3=League
    var showRecycleBin by remember { mutableStateOf(false) }
    var showWatch by remember { mutableStateOf(false) }
    var pendingDeleteMatch by remember { mutableStateOf<MatchSnapshot?>(null) }
    var pendingRematch by remember { mutableStateOf<MatchSnapshot?>(null) }

    val liveCount = remember(matches) { matches.count { !it.isMatchOver } }
    val completedCount = remember(matches) { matches.count { it.isMatchOver } }
    val totalBalls = remember(matches) { matches.sumOf { it.allBallsCount } }
    val ballsFormatted = remember(totalBalls) {
        if (totalBalls >= 1000) String.format(Locale.US, "%.1fk", totalBalls / 1000.0) else totalBalls.toString()
    }

    val filtered = remember(matches, searchQuery, filterIdx) {
        matches.filter { snap ->
            val matchesFilter = when (filterIdx) {
                1 -> !snap.isMatchOver
                2 -> snap.isMatchOver
                3 -> snap.match.tournamentId != null
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                snap.match.teamAName.contains(searchQuery, ignoreCase = true) ||
                snap.match.teamBName.contains(searchQuery, ignoreCase = true) ||
                snap.match.venue.contains(searchQuery, ignoreCase = true) ||
                snap.resultText.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val now = remember { System.currentTimeMillis() }
    val dayMs = 86_400_000L
    val tonightMatches = remember(filtered, now) { filtered.filter { now - it.match.updatedAt < dayMs } }
    val thisWeekMatches = remember(filtered, now) { filtered.filter { now - it.match.updatedAt in dayMs until (7 * dayMs) } }
    val earlierMatches = remember(filtered, now) { filtered.filter { now - it.match.updatedAt >= (7 * dayMs) } }

    if (showWatch) LetOthersWatchDialog(onDismiss = { showWatch = false })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp + com.example.ui.theme.LocalFloatingBarInset.current),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header: Matches + Bin + Scan Button
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Matches",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showRecycleBin = true }
                                .testTag("history_recycle_bin_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (deletedMatches.isNotEmpty()) scoreColors.amberContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (deletedMatches.isNotEmpty()) scoreColors.amberAccent.copy(alpha = 0.6f) else scoreColors.surfaceBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestoreFromTrash,
                                    contentDescription = "Recycle Bin",
                                    tint = if (deletedMatches.isNotEmpty()) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (deletedMatches.isNotEmpty()) "Bin (${deletedMatches.size})" else "Bin",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (deletedMatches.isNotEmpty()) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onReceiveMatch)
                                .testTag("history_receive_match_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = "Scan match",
                                    tint = scoreColors.limeAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Scan",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item(key = "watch") {
                OutlinedButton(onClick = { showWatch = true }, modifier = Modifier.fillMaxWidth().testTag("history_watch_button")) {
                    Text("Let others watch", fontWeight = FontWeight.Bold)
                }
            }

            item(key = "following") { FollowingSection(onOpenFollowing, onWatch) }

            // 3 KPI Cards Row: Played | Completed | Balls logged
            item(key = "kpi_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMiniBadge(
                        label = "Played",
                        value = matches.size.toString(),
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniBadge(
                        label = "Completed",
                        value = completedCount.toString(),
                        accent = scoreColors.limeAccent,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniBadge(
                        label = "Balls logged",
                        value = ballsFormatted,
                        accent = scoreColors.skyAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Search Input
            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Team, player or venue") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = scoreColors.limeAccent,
                        unfocusedBorderColor = scoreColors.surfaceBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
            }

            // Filter Pills: All | Live · N | Completed | League
            item(key = "filters") {
                val filters = listOf(
                    "All",
                    if (liveCount > 0) "Live · $liveCount" else "Live",
                    "Completed",
                    "League"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEachIndexed { idx, label ->
                        val selected = filterIdx == idx
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { filterIdx = idx }
                                .testTag("history_filter_$idx"),
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.onBackground else scoreColors.surfaceBorder
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No matches in this view",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Start a match from Arena or scan a QR handover from another scorer's phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                if (tonightMatches.isNotEmpty()) {
                    item(key = "sec_tonight") { DateGroupHeader("TONIGHT") }
                    items(tonightMatches, key = { "t_${it.match.id}" }) { snap ->
                        ArchiveMatchCard(
                            snapshot = snap,
                            onResume = { onOpenLiveMatch(snap.match.id) },
                            onScorecard = { onOpenScorecard(snap.match.id) },
                            onRematch = { pendingRematch = snap },
                            onDelete = { pendingDeleteMatch = snap }
                        )
                    }
                }
                if (thisWeekMatches.isNotEmpty()) {
                    item(key = "sec_week") { DateGroupHeader("THIS WEEK") }
                    items(thisWeekMatches, key = { "w_${it.match.id}" }) { snap ->
                        ArchiveMatchCard(
                            snapshot = snap,
                            onResume = { onOpenLiveMatch(snap.match.id) },
                            onScorecard = { onOpenScorecard(snap.match.id) },
                            onRematch = { pendingRematch = snap },
                            onDelete = { pendingDeleteMatch = snap }
                        )
                    }
                }
                if (earlierMatches.isNotEmpty()) {
                    item(key = "sec_earlier") { DateGroupHeader("EARLIER") }
                    items(earlierMatches, key = { "e_${it.match.id}" }) { snap ->
                        ArchiveMatchCard(
                            snapshot = snap,
                            onResume = { onOpenLiveMatch(snap.match.id) },
                            onScorecard = { onOpenScorecard(snap.match.id) },
                            onRematch = { pendingRematch = snap },
                            onDelete = { pendingDeleteMatch = snap }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteMatch?.let { snap ->
        DeleteMatchConfirmDialog(
            matchTitle = "${snap.match.teamAName} vs ${snap.match.teamBName}",
            onConfirmDelete = {
                onDeleteMatch(snap.match.id)
                pendingDeleteMatch = null
            },
            onDismiss = { pendingDeleteMatch = null }
        )
    }

    pendingRematch?.let { snap ->
        RematchTossDialog(
            teamAName = snap.match.teamAName,
            teamBName = snap.match.teamBName,
            onConfirm = { tossWinner, tossDecision ->
                pendingRematch = null
                onRematch(snap.match.id, tossWinner, tossDecision)
            },
            onDismiss = { pendingRematch = null }
        )
    }

    if (showRecycleBin) {
        RecycleBinDialog(
            deletedMatches = deletedMatches,
            onRestore = onRestoreMatch,
            onDeleteForever = onPermanentlyDeleteMatch,
            onEmptyBin = onEmptyRecycleBin,
            onDismiss = { showRecycleBin = false }
        )
    }
}

@Composable
private fun DateGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun ArchiveMatchCard(
    snapshot: MatchSnapshot,
    onResume: () -> Unit,
    onScorecard: () -> Unit,
    onRematch: () -> Unit,
    onDelete: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2
    val isLive = !snapshot.isMatchOver
    var showMenu by remember { mutableStateOf(false) }
    val dateLabel = remember(snapshot.match.updatedAt) {
        SimpleDateFormat("dd MMM · hh:mm a", Locale.US).format(Date(snapshot.match.updatedAt))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { if (isLive) onResume() else onScorecard() }
            .testTag("history_match_card_${snapshot.match.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = if (isLive) 1.4.dp else 1.dp,
            color = if (isLive) scoreColors.limeAccent else scoreColors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scoreColors.coralContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(scoreColors.coralAccent)
                            )
                            Text(
                                text = "LIVE · ${snapshot.match.totalOvers} OV",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = scoreColors.coralAccent
                            )
                        }
                    }
                } else {
                    Text(
                        text = "$dateLabel · ${snapshot.match.totalOvers} ov",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Match actions",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { showMenu = true }
                    )
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("View Scorecard") },
                            leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                            onClick = { showMenu = false; onScorecard() }
                        )
                        DropdownMenuItem(
                            text = { Text("Rematch") },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                            onClick = { showMenu = false; onRematch() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Match", color = scoreColors.coralAccent) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = scoreColors.coralAccent) },
                            onClick = { showMenu = false; onDelete() }
                        )
                    }
                }
            }

            // Scores
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                MatchArchiveTeamRow(
                    teamName = inn1.battingTeamName,
                    score = "${inn1.totalRuns}/${inn1.wickets}",
                    overs = "(${inn1.oversFormatted})",
                    highlight = false
                )
                MatchArchiveTeamRow(
                    teamName = inn2?.battingTeamName ?: inn1.bowlingTeamName,
                    score = if (inn2 != null) "${inn2.totalRuns}/${inn2.wickets}" else "Yet to bat",
                    overs = if (inn2 != null) "(${inn2.oversFormatted})" else "",
                    highlight = inn2 != null && snapshot.activeInningsNumber == 2
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = snapshot.resultText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isLive) scoreColors.amberAccent else scoreColors.limeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                if (isLive) {
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scoreColors.limeAccent,
                            contentColor = scoreColors.onLimeAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Resume", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onRematch),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                    ) {
                        Text(
                            text = "Rematch",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchArchiveTeamRow(
    teamName: String,
    score: String,
    overs: String,
    highlight: Boolean
) {
    val scoreColors = LocalTurfScoreColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = teamName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                text = score,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (highlight) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurface
            )
            if (overs.isNotBlank()) {
                Text(
                    text = overs,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// =========================================================================
// STATS DASHBOARD SCREEN (FLOODLIGHT POLISH)
// =========================================================================

@Composable
fun StatsDashboardScreen(
    matches: List<MatchSnapshot>,
    records: TurfRecords,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current

    val topRunScorers = remember(matches) {
        val runsMap = linkedMapOf<String, Int>()
        val ballsMap = linkedMapOf<String, Int>()
        matches.forEach { snap ->
            listOfNotNull(snap.innings1, snap.innings2).forEach { inn ->
                inn.batters.filter { it.didBat }.forEach { b ->
                    runsMap[b.name] = (runsMap[b.name] ?: 0) + b.runs
                    ballsMap[b.name] = (ballsMap[b.name] ?: 0) + b.ballsFaced
                }
            }
        }
        runsMap.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (name, runs) ->
                val balls = ballsMap[name] ?: 0
                val sr = if (balls > 0) (runs * 100.0) / balls else 0.0
                Triple(name, "$runs runs", String.format(Locale.US, "SR %.0f", sr))
            }
    }

    val topWicketTakers = remember(matches) {
        val wktsMap = linkedMapOf<String, Int>()
        val runsMap = linkedMapOf<String, Int>()
        matches.forEach { snap ->
            listOfNotNull(snap.innings1, snap.innings2).forEach { inn ->
                inn.bowlers.forEach { b ->
                    wktsMap[b.name] = (wktsMap[b.name] ?: 0) + b.wickets
                    runsMap[b.name] = (runsMap[b.name] ?: 0) + b.runsConceded
                }
            }
        }
        wktsMap.entries
            .filter { it.value > 0 }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { runsMap[it.key] ?: 0 })
            .take(5)
            .map { (name, wkts) ->
                Triple(name, "$wkts wkts", "${runsMap[name] ?: 0} runs")
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp + com.example.ui.theme.LocalFloatingBarInset.current),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Turf Stats",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "All-time box cricket leaderboards & records",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatMiniBadge("Matches", records.totalMatches.toString(), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        StatMiniBadge("Sixes hit", records.totalSixesHit.toString(), scoreColors.limeAccent, Modifier.weight(1f))
                        StatMiniBadge("Fours hit", records.totalFoursHit.toString(), scoreColors.skyAccent, Modifier.weight(1f))
                    }
                }
            }

            item(key = "records_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = scoreColors.amberAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "HALL OF FAME",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                                color = scoreColors.amberAccent
                            )
                        }
                        RecordRow("Highest team score", records.highestTeamScore, scoreColors.limeAccent)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        RecordRow("Top run scorer", records.topRunScorer, MaterialTheme.colorScheme.onSurface)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        RecordRow("Top wicket taker", records.topWicketTaker, scoreColors.skyAccent)
                    }
                }
            }

            item(key = "top_batters") {
                LeaderboardCard(
                    title = "Top run scorers",
                    accent = scoreColors.limeAccent,
                    entries = topRunScorers,
                    emptyHint = "Score a match to see batting leaders."
                )
            }

            item(key = "top_bowlers") {
                LeaderboardCard(
                    title = "Top wicket takers",
                    accent = scoreColors.skyAccent,
                    entries = topWicketTakers,
                    emptyHint = "Record wickets to populate bowling leaders."
                )
            }
        }
    }
}

@Composable
private fun RecordRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LeaderboardCard(
    title: String,
    accent: Color,
    entries: List<Triple<String, String, String>>,
    emptyHint: String
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (entries.isEmpty()) {
                Text(emptyHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                entries.forEachIndexed { idx, (name, primary, secondary) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (idx == 0) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(24.dp)
                        )
                        PlayerAvatarBadge(name = name, accentColor = accent, size = 32.dp)
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = primary,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accent
                            )
                            Text(
                                text = secondary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (idx < entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}
