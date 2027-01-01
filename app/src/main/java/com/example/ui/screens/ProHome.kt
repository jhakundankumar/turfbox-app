package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.live.HostBroadcastState
import com.example.data.model.MatchSnapshot
import com.example.ui.components.ProCard
import com.example.ui.components.ProDivider
import com.example.ui.components.ProRow
import com.example.ui.components.ProSectionTitle
import com.example.ui.components.ProStatus
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.Button
import com.example.ui.theme.Icon
import com.example.ui.theme.LocalFloatingBarInset
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OutlinedButton
import com.example.ui.theme.ProSpace
import com.example.ui.theme.ProType
import com.example.ui.theme.Text
import com.example.ui.theme.pro
import com.example.ui.viewmodel.HomeUiState
import java.util.Locale

/** Home in the Pro theme: one main action, then plain grouped lists. */
@Composable
internal fun ProHome(
    uiState: HomeUiState,
    live: MatchSnapshot?,
    upcoming: List<MatchSnapshot>,
    recent: List<MatchSnapshot>,
    broadcastState: HostBroadcastState,
    onStartNewMatch: () -> Unit,
    onMatchFromText: () -> Unit,
    onOpenTournaments: () -> Unit,
    onOpenMyTeams: () -> Unit,
    onOpenMatch: (Long) -> Unit,
    onOpenLiveMatches: () -> Unit,
    onOpenScorecard: (Long) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onReceiveMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = pro
    Box(modifier.fillMaxSize().background(t.surface), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
            contentPadding = PaddingValues(
                start = ProSpace.m, end = ProSpace.m, top = ProSpace.s, bottom = ProSpace.l + LocalFloatingBarInset.current
            ),
            verticalArrangement = Arrangement.spacedBy(ProSpace.l)
        ) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("TurfBox", Modifier.weight(1f).semantics { heading() }, color = t.textPrimary, style = ProType.title, maxLines = 1)
                    TurfSquareIconButton(LucideIcons.ScanLine, "Scan match QR", onReceiveMatch, Modifier.testTag("home_top_scan_button"))
                    TurfSquareIconButton(LucideIcons.Settings, "Settings", onOpenSettings, Modifier.testTag("home_settings_button"))
                }
            }

            item(key = "main_action") {
                Column(verticalArrangement = Arrangement.spacedBy(ProSpace.m)) {
                    if (live != null) LiveCard(live, broadcastState) { onOpenMatch(live.match.id) }
                    val label: @Composable () -> Unit = {
                        Icon(LucideIcons.Plus, null, Modifier.size(24.dp))
                        Spacer(Modifier.width(ProSpace.s))
                        Text("New match")
                    }
                    val button = Modifier.fillMaxWidth().testTag("home_new_match_tile")
                    if (live == null) Button(onStartNewMatch, button) { label() }
                    else OutlinedButton(onStartNewMatch, button) { label() }
                    OutlinedButton(onMatchFromText, Modifier.fillMaxWidth().testTag("home_match_from_text")) {
                        Icon(Icons.Default.ContentPaste, null, Modifier.size(24.dp))
                        Spacer(Modifier.width(ProSpace.s))
                        Text("Create match from text")
                    }
                }
            }

            if (upcoming.isNotEmpty()) {
                item(key = "upcoming") {
                    Group("Upcoming") {
                        upcoming.forEachIndexed { i, s ->
                            if (i > 0) ProDivider()
                            ProRow(
                                title = "${s.match.teamAName} vs ${s.match.teamBName}",
                                subtitle = "${s.match.totalOvers} overs, tap for toss and start",
                                icon = LucideIcons.CalendarDays,
                                onClick = { onOpenMatch(s.match.id) }
                            )
                        }
                    }
                }
            }

            item(key = "tournaments") {
                Group("Tournaments") {
                    ProRow(
                        title = "Leagues and knockouts",
                        subtitle = when (uiState.tournamentsCount) {
                            0 -> "Set up your first tournament"
                            1 -> "1 tournament"
                            else -> "${uiState.tournamentsCount} tournaments"
                        },
                        icon = LucideIcons.Trophy,
                        onClick = onOpenTournaments,
                        modifier = Modifier.testTag("home_tournament_tile")
                    )
                }
            }

            item(key = "recent") {
                Column(verticalArrangement = Arrangement.spacedBy(ProSpace.s)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ProSectionTitle("Recent", Modifier.weight(1f))
                        TextButton(onOpenHistory, Modifier.heightIn(min = 48.dp).testTag("home_see_all_matches")) { Text("See all") }
                    }
                    ProCard {
                        if (recent.isEmpty()) {
                            Text(
                                when {
                                    uiState.isLoading -> "Loading matches"
                                    live != null -> "Your live match is underway. Finished matches show here."
                                    else -> "No matches yet. Finished matches are saved on this phone and show here."
                                },
                                Modifier.padding(ProSpace.m), color = t.textSecondary, style = ProType.body
                            )
                        }
                        recent.forEachIndexed { i, s ->
                            if (i > 0) ProDivider()
                            val last = s.innings2 ?: s.innings1
                            ProRow(
                                title = "${s.match.teamAName} vs ${s.match.teamBName}",
                                subtitle = s.resultText,
                                value = "${last.totalRuns}/${last.wickets}",
                                onClick = { if (s.isMatchOver) onOpenScorecard(s.match.id) else onOpenMatch(s.match.id) }
                            )
                        }
                    }
                }
            }

            item(key = "more") {
                Group("More") {
                    ProRow(
                        title = "Watch nearby",
                        subtitle = if (broadcastState.isLive) "You are live, ${broadcastState.viewerCount} watching" else "Live scores on this Wi-Fi or hotspot",
                        icon = LucideIcons.Radio,
                        onClick = onOpenLiveMatches,
                        modifier = Modifier.testTag("home_live_matches_button")
                    )
                    ProDivider()
                    ProRow(
                        title = "Receive a match",
                        subtitle = "Score a match by link, QR or Bluetooth",
                        icon = LucideIcons.Bluetooth,
                        onClick = onReceiveMatch,
                        modifier = Modifier.testTag("home_receive_match_button")
                    )
                    ProDivider()
                    ProRow(
                        title = "My teams",
                        subtitle = if (uiState.savedTeamsCount == 1) "1 saved team" else "${uiState.savedTeamsCount} saved teams",
                        icon = LucideIcons.Users,
                        onClick = onOpenMyTeams
                    )
                }
            }
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ProSpace.s)) {
        ProSectionTitle(title)
        ProCard { content() }
    }
}

@Composable
private fun LiveCard(s: MatchSnapshot, broadcast: HostBroadcastState, onResume: () -> Unit) {
    val t = pro
    val inn = s.activeInnings
    val stage = when {
        s.isInningsBreak -> "Innings break"
        s.activeInningsNumber == 2 -> "2nd innings"
        else -> "1st innings"
    }
    val watching = if (broadcast.isLive && broadcast.matchId == s.match.id) ", ${broadcast.viewerCount} watching" else ""
    ProCard(Modifier.testTag("home_live_match_card")) {
        Column(Modifier.padding(ProSpace.m), verticalArrangement = Arrangement.spacedBy(ProSpace.m)) {
            ProStatus("Live, $stage$watching", t.live)
            Column {
                Text(
                    "${s.match.teamAName} vs ${s.match.teamBName}", color = t.textSecondary, style = ProType.caption,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(inn.battingTeamName, color = t.textPrimary, style = ProType.headline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${inn.totalRuns}/${inn.wickets}", color = t.textPrimary, style = ProType.title, maxLines = 1)
                Text(
                    "${inn.oversFormatted} of ${inn.totalOversLimit} overs, run rate " + String.format(Locale.US, "%.1f", inn.currentRunRate),
                    color = t.textSecondary, style = ProType.caption
                )
                chaseLine(s)?.let { Text(it, Modifier.padding(top = ProSpace.s), color = t.textPrimary, style = ProType.bodyStrong) }
            }
            Button(onResume, Modifier.fillMaxWidth()) { Text("Resume scoring") }
        }
    }
}

/** "Need 24 from 18 balls", or the target during the break; null in the first innings. */
internal fun chaseLine(s: MatchSnapshot): String? {
    val need = s.runsNeeded
    val balls = s.ballsRemaining
    return when {
        s.isInningsBreak -> "Target ${s.innings1.totalRuns + 1}"
        s.activeInningsNumber == 2 && need != null && balls != null ->
            "Need $need from $balls ${if (balls == 1) "ball" else "balls"}"
        else -> null
    }
}
