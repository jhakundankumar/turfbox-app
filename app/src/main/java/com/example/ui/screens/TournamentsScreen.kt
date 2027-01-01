package com.example.ui.screens

import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MoreHoriz
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.playBorder
import com.example.ui.theme.playPressable
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.RosterSerializer
import com.example.data.local.SavedTeamEntity
import com.example.data.model.PointsTableRow
import com.example.data.model.TournamentSnapshot
import com.example.ui.components.MatchTabStrip
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.TurfBackButton
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.viewmodel.TournamentsViewModel
import java.util.Locale

@Composable
fun TournamentsScreen(
    tournaments: List<TournamentSnapshot>,
    savedTeams: List<SavedTeamEntity>,
    viewModel: TournamentsViewModel,
    onBack: () -> Unit,
    onOpenTournament: (Long) -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TurfBackButton(onClick = onBack, modifier = Modifier.testTag("tournaments_back_button"))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Tournaments",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "League · Knockout · Auto NRR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TurfSquareIconButton(
                    icon = Icons.Default.Add,
                    contentDescription = "New tournament",
                    onClick = { showCreateDialog = true },
                    containerColor = scoreColors.limeAccent,
                    tint = scoreColors.onLimeAccent,
                    borderColor = scoreColors.limeAccent,
                    modifier = Modifier.testTag("create_tournament_fab")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tournaments.isEmpty()) {
                    item(key = "empty") {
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
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(scoreColors.amberContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = scoreColors.amberAccent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Launch a box cricket league",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Auto-generate round-robin or knockout fixtures with live points table, podium standings, and NRR calculation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { showCreateDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = scoreColors.limeAccent,
                                        contentColor = scoreColors.onLimeAccent
                                    )
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create Tournament", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(tournaments, key = { it.tournament.id }) { snap ->
                        val completed = snap.matches.count { it.isMatchOver }
                        val leader = snap.pointsTable.firstOrNull()

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenTournament(snap.tournament.id) }
                                .testTag("tournament_card_${snap.tournament.id}"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(scoreColors.amberContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = scoreColors.amberAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = snap.tournament.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${snap.teams.size} teams · ${snap.tournament.totalOvers} ov · $completed/${snap.matches.size} played",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (leader != null && leader.played > 0) {
                                        Text(
                                            text = "Leader: ${leader.teamName} (${leader.points} pts)",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = scoreColors.limeAccent
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteTournament(snap.tournament.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete tournament",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTournamentDialog(
            savedTeams = savedTeams,
            onCreate = { name, season, format, overs, players, teamNames ->
                viewModel.createTournament(name, season, format, overs, players, teamNames) { newId ->
                    showCreateDialog = false
                    onOpenTournament(newId)
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

// =========================================================================
// PAGE 6 — TOURNAMENT DETAIL (PODIUM + POINTS TABLE + IVORY NEXT FIXTURE)
// =========================================================================

@Composable
fun TournamentDetailScreen(
    snapshot: TournamentSnapshot?,
    onBack: () -> Unit,
    onOpenLiveMatch: (Long) -> Unit,
    onOpenScorecard: (Long) -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val currentTheme = LocalAppThemeMode.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }

    if (snapshot == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = scoreColors.limeAccent)
        }
        return
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Keep the public tournament page current whenever standings or fixtures change.
    androidx.compose.runtime.LaunchedEffect(snapshot) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.example.data.live.TournamentWebPublisher.refresh(context, snapshot)
        }
    }
    val shareWebLink: () -> Unit = {
        scope.launch {
            val id = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.data.live.TournamentWebPublisher.share(context, snapshot)
            }
            if (id == null) {
                android.widget.Toast.makeText(context, "Couldn't publish. Check your internet.", android.widget.Toast.LENGTH_SHORT).show()
            } else {
                val url = com.example.data.live.TournamentWebPublisher.url(id)
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, "${snapshot.tournament.name}: live points table and fixtures: $url")
                }
                context.startActivity(android.content.Intent.createChooser(send, "Share tournament link"))
            }
        }
    }

    val totalFixtures = snapshot.matches.size.coerceAtLeast(1)
    val completedFixtures = snapshot.matches.count { it.isMatchOver }
    val nextFixture = snapshot.matches.firstOrNull { !it.isMatchOver }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .statusBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TurfBackButton(onClick = onBack, modifier = Modifier.testTag("tournament_detail_back"))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = snapshot.tournament.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Round ${(completedFixtures + 1).coerceAtMost(totalFixtures)} of $totalFixtures · ${snapshot.tournament.format}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    TurfSquareIconButton(
                        icon = Icons.Default.MoreHoriz,
                        contentDescription = "Tournament views",
                        onClick = { showMenu = true }
                    )
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(text = { Text("Standings") }, onClick = { selectedTab = 0; showMenu = false })
                        DropdownMenuItem(text = { Text("Fixtures") }, onClick = { selectedTab = 1; showMenu = false })
                        DropdownMenuItem(text = { Text("Teams") }, onClick = { selectedTab = 2; showMenu = false })
                        DropdownMenuItem(text = { Text("Share web link") }, onClick = { showMenu = false; shareWebLink() })
                    }
                }
            }

            // Tab Strip
            MatchTabStrip(
                tabs = listOf("Standings", "Fixtures", "Teams"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                tagPrefix = "tournament_tab",
                scrollable = false,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (snapshot.pointsTable.size >= 3) {
                            item(key = "podium") {
                                TournamentPodiumSection(rows = snapshot.pointsTable.take(3))
                            }
                        }
                        item(key = "points_table") {
                            PointsTableCard(rows = snapshot.pointsTable)
                        }
                    }

                    1 -> {
                        items(snapshot.matches, key = { it.match.id }) { matchSnap ->
                            CompactMatchSummaryCard(
                                snapshot = matchSnap,
                                onClick = {
                                    if (matchSnap.isMatchOver) onOpenScorecard(matchSnap.match.id)
                                    else onOpenLiveMatch(matchSnap.match.id)
                                }
                            )
                        }
                    }

                    else -> {
                        items(snapshot.teams, key = { it }) { team ->
                            val row = snapshot.pointsTable.firstOrNull { it.teamName == team }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PlayerAvatarBadge(name = team, accentColor = scoreColors.limeAccent, size = 40.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = team,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${row?.played ?: 0} played · ${row?.won ?: 0} won · ${row?.points ?: 0} pts",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Ivory Next Fixture Dock (Page 6)
            if (nextFixture != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = scoreColors.heroDockBg,
                    border = playBorder(null),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (nextFixture.allBallsCount > 0) "LIVE FIXTURE" else "NEXT FIXTURE · UP NEXT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 10.sp
                                ),
                                color = scoreColors.heroDockMuted
                            )
                            Text(
                                text = "${nextFixture.match.teamAName} vs ${nextFixture.match.teamBName}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = scoreColors.heroDockOnBg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenLiveMatch(nextFixture.match.id) }
                                .testTag("tournament_score_next_fixture"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (currentTheme == AppThemeMode.NIGHT_STADIUM) {
                                Color(0xFF0E1612)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ) {
                            Text(
                                text = if (nextFixture.allBallsCount > 0) "Resume" else "Score it",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = scoreColors.limeAccent,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun TournamentPodiumSection(rows: List<PointsTableRow>) {
    val scoreColors = LocalTurfScoreColors.current
    val first = rows[0]
    val second = rows[1]
    val third = rows[2]

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // #2 Silver Left
        PodiumColumnCard(
            rank = 2,
            row = second,
            heightDp = 122.dp,
            isChampion = false,
            accent = scoreColors.skyAccent,
            modifier = Modifier.weight(1f)
        )
        // #1 Gold Center Elevated
        PodiumColumnCard(
            rank = 1,
            row = first,
            heightDp = 148.dp,
            isChampion = true,
            accent = scoreColors.amberAccent,
            modifier = Modifier.weight(1.1f)
        )
        // #3 Bronze Right
        PodiumColumnCard(
            rank = 3,
            row = third,
            heightDp = 108.dp,
            isChampion = false,
            accent = Color(0xFFD98B5F),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PodiumColumnCard(
    rank: Int,
    row: PointsTableRow,
    heightDp: androidx.compose.ui.unit.Dp,
    isChampion: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val container = if (isChampion) scoreColors.amberAccent else MaterialTheme.colorScheme.surfaceContainer
    val ink = if (isChampion) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurface
    val subInk = if (isChampion) Color(0xFF3E2900) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier.height(heightDp),
        shape = RoundedCornerShape(20.dp),
        color = container,
        border = BorderStroke(
            width = if (isChampion) 0.dp else 1.dp,
            color = if (isChampion) Color.Transparent else scoreColors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (isChampion) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "1st place",
                    tint = ink,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent
                )
            }

            PlayerAvatarBadge(
                name = row.teamName,
                accentColor = if (isChampion) Color(0xFF1A1100) else accent,
                solid = isChampion,
                onSolidColor = scoreColors.amberAccent,
                size = if (isChampion) 40.dp else 34.dp,
                shape = CircleShape
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = row.teamName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${row.points} pts",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = subInk
                )
            }
        }
    }
}

@Composable
private fun PointsTableCard(rows: List<PointsTableRow>) {
    val scoreColors = LocalTurfScoreColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(22.dp))
                Text("TEAM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                PointsCell("P", 24.dp, true)
                PointsCell("W", 24.dp, true)
                PointsCell("L", 24.dp, true)
                PointsCell("NRR", 52.dp, true)
                PointsCell("PTS", 32.dp, true)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)

            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.rank.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (row.rank <= 3) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(22.dp)
                    )
                    Text(
                        text = row.teamName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    PointsCell(row.played.toString(), 24.dp, false)
                    PointsCell(row.won.toString(), 24.dp, false)
                    PointsCell(row.lost.toString(), 24.dp, false)
                    val nrrPrefix = if (row.netRunRate >= 0) "+" else ""
                    Text(
                        text = String.format(Locale.US, "%s%.2f", nrrPrefix, row.netRunRate),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (row.netRunRate >= 0) scoreColors.limeAccent else scoreColors.coralAccent,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(52.dp)
                    )
                    Text(
                        text = row.points.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(32.dp)
                    )
                }

                // Dashed Playoff Qualification Divider after rank 3
                if (idx == 2 && rows.size > 3) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    ) {
                        drawLine(
                            color = scoreColors.limeAccent.copy(alpha = 0.65f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }
                } else if (idx < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }

            if (rows.size > 3) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Top 3 qualify for playoffs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PointsCell(text: String, width: androidx.compose.ui.unit.Dp, isHeader: Boolean) {
    Text(
        text = text,
        style = if (isHeader) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateTournamentDialog(
    savedTeams: List<SavedTeamEntity>,
    onCreate: (String, String, String, Int, Int, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var name by remember { mutableStateOf("Turf Premier Cup") }
    var season by remember { mutableStateOf("Season 1") }
    var format by remember { mutableStateOf("League") }
    var oversInput by remember { mutableStateOf("6") }
    var playersInput by remember { mutableStateOf("6") }
    var teamsInput by remember { mutableStateOf("") }
    val teamList = teamsInput.lines().map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    // Only real teams play: a team without players would get numbered ones
    val notReady = teamList.filter { name ->
        savedTeams.none { it.name.trim().equals(name, ignoreCase = true) && RosterSerializer.deserialize(it.playersSerialized).size >= 2 }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Create Tournament", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tournament name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("League", "Knockout").forEach { fmt ->
                        FilterChip(
                            selected = format == fmt,
                            onClick = { format = fmt },
                            label = { Text(fmt) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = oversInput,
                        onValueChange = { oversInput = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Overs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = playersInput,
                        onValueChange = { playersInput = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Players/side") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (savedTeams.isNotEmpty()) {
                    Text("Quick-add saved teams:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        savedTeams.forEach { team ->
                            FilterChip(
                                selected = teamsInput.lines().any { it.trim().equals(team.name, ignoreCase = true) },
                                onClick = {
                                    val lines = teamsInput.lines().map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                                    if (lines.any { it.equals(team.name, ignoreCase = true) }) {
                                        lines.removeAll { it.equals(team.name, ignoreCase = true) }
                                    } else {
                                        lines.add(team.name)
                                    }
                                    teamsInput = lines.joinToString("\n")
                                },
                                label = { Text(team.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = teamsInput,
                    onValueChange = { teamsInput = it },
                    label = { Text("Teams (one per line, min 2)") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (notReady.isNotEmpty()) {
                    Text(
                        "Add these in My Teams first, with at least 2 players: ${notReady.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name.trim().ifBlank { "Turf Cup" },
                        season,
                        format,
                        oversInput.toIntOrNull()?.coerceIn(1, 20) ?: 6,
                        playersInput.toIntOrNull()?.coerceIn(2, 11) ?: 6,
                        teamList
                    )
                },
                enabled = teamList.size >= 2 && notReady.isEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                )
            ) {
                Text("Generate Fixtures", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
