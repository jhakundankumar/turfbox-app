package com.example.ui.screens

import androidx.compose.material.icons.filled.Download
import android.content.Intent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchSnapshot
import com.example.ui.components.ChasePressureCard
import com.example.ui.components.HeadToHeadStatsTable
import com.example.ui.components.InningsScorecardContent
import com.example.ui.components.LivePartnershipCard
import com.example.ui.components.MatchInfoTabContent
import com.example.ui.components.MatchMvpTabContent
import com.example.ui.components.MatchSquadsTabContent
import com.example.ui.components.MatchTabStrip
import com.example.ui.components.MvpBannerCard
import com.example.ui.components.OversBreakdownList
import com.example.ui.components.RunRateWormChart
import com.example.ui.components.RunsPerOverBarChart
import com.example.ui.components.ScoringWallsHeatmapCard
import com.example.ui.components.TurfBackButton
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.isPro
import com.example.ui.theme.ThemePickerDialog
import com.example.ui.viewmodel.ScoringUiState

@Composable
fun ScorecardScreen(
    uiState: ScoringUiState,
    currentTheme: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
    onBack: () -> Unit,
    onRematch: (tossWinner: String, tossDecision: String) -> Unit
) {
    val context = LocalContext.current
    val scoreColors = LocalTurfScoreColors.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedInningsIdx by rememberSaveable { mutableIntStateOf(0) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showRematchTossDialog by remember { mutableStateOf(false) }

    val primaryTabs = listOf("Scorecard", "Insights", "Overs", "Squads", "Info")

    when (uiState) {
        ScoringUiState.Loading -> {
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
        ScoringUiState.NotFound -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Match scorecard not found", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = onBack) { Text("Back") }
                }
            }
            return
        }
        is ScoringUiState.Ready -> {
            val snapshot = uiState.snapshot
            val inn1 = snapshot.innings1
            val inn2 = snapshot.innings2
            val activeInnForView = if (selectedInningsIdx == 1 && inn2 != null) inn2 else inn1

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
                    // Custom Top Header (Pages 4 & 13)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TurfBackButton(onClick = onBack, modifier = Modifier.testTag("scorecard_back_button"))

                        if (isPro()) Spacer(Modifier.weight(1f)) else Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = primaryTabs.getOrElse(selectedTab) { "Scorecard" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )
                            Text(
                                text = snapshot.resultText,
                                style = MaterialTheme.typography.labelSmall,
                                color = scoreColors.limeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val shareColors = com.example.ui.share.scorecardImageColors()
                            TurfSquareIconButton(
                                icon = Icons.Default.Share,
                                contentDescription = "Share scorecard",
                                onClick = {
                                    com.example.ui.share.ScorecardImage.share(
                                        context, snapshot, shareColors, buildScorecardShareText(snapshot)
                                    )
                                },
                                modifier = Modifier.testTag("scorecard_share_button")
                            )
                            TurfSquareIconButton(
                                icon = Icons.Default.Download,
                                contentDescription = "Save scorecard to gallery",
                                onClick = {
                                    val bmp = com.example.ui.share.ScorecardImage.render(snapshot, shareColors)
                                    val ok = com.example.ui.share.PlayerCardImage.saveToGallery(
                                        context, bmp, "turfbox_scorecard_${snapshot.match.id}_${System.currentTimeMillis()}"
                                    )
                                    bmp.recycle()
                                    android.widget.Toast.makeText(
                                        context,
                                        if (ok) "Saved to Gallery › Pictures › TurfBox" else "Couldn't save on this phone. Use Share instead.",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.testTag("scorecard_save_button")
                            )
                            TurfSquareIconButton(
                                icon = Icons.Default.Palette,
                                contentDescription = "Switch theme",
                                onClick = { showThemeDialog = true }
                            )
                        }
                    }

                    if (isPro()) {
                        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                            Text(
                                text = "${snapshot.match.teamAName} vs ${snapshot.match.teamBName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = snapshot.resultText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Segmented Tab Bar: Scorecard | Insights | Overs | Squads | Info
                    MatchTabStrip(
                        tabs = primaryTabs,
                        selectedIndex = selectedTab,
                        onSelectTab = { selectedTab = it },
                        tagPrefix = "scorecard_tab",
                        scrollable = true,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (selectedTab) {
                            // PAGE 13 — SCORECARD TAB
                            0 -> {
                                item(key = "innings_switcher") {
                                    InningsDualCardSwitcher(
                                        snapshot = snapshot,
                                        selectedIndex = if (inn2 != null) selectedInningsIdx else 0,
                                        onSelect = { selectedInningsIdx = it }
                                    )
                                }
                                item(key = "innings_tables") {
                                    val m = snapshot.match
                                    val aBats = activeInnForView.battingTeamName == m.teamAName
                                    InningsScorecardContent(
                                        innings = activeInnForView,
                                        battingCaptain = if (aBats) m.teamACaptain else m.teamBCaptain,
                                        bowlingCaptain = if (aBats) m.teamBCaptain else m.teamACaptain
                                    )
                                }
                                if (snapshot.isMatchOver) {
                                    item(key = "awards") {
                                        com.example.ui.components.AwardsCard(snapshot = snapshot)
                                    }
                                }
                                item(key = "wagon_wheel") {
                                    val balls = com.example.data.live.Commentary.balls(activeInnForView)
                                    if (isPro()) {
                                        if (balls.any { it.shotZone >= 0 && it.runsScored > 0 }) {
                                            com.example.ui.components.ProExpander("Wagon wheel") {
                                                com.example.ui.components.WagonWheelCard(balls = balls)
                                            }
                                        }
                                    } else {
                                        com.example.ui.components.WagonWheelCard(balls = balls)
                                    }
                                }
                                snapshot.mvp?.let { mvp ->
                                    item(key = "mvp_banner") {
                                        MvpBannerCard(mvp = mvp)
                                    }
                                }
                                item(key = "rematch_cta") {
                                    Button(
                                        onClick = { showRematchTossDialog = true },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = scoreColors.limeAccent,
                                            contentColor = scoreColors.onLimeAccent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("scorecard_rematch_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Play Rematch", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }

                            // PAGE 4 — INSIGHTS TAB
                            1 -> {
                                item(key = "chase_pressure") {
                                    ChasePressureCard(snapshot = snapshot)
                                }
                                item(key = "runs_per_over") {
                                    RunsPerOverBarChart(
                                        innings1 = inn1,
                                        innings2 = inn2,
                                        masterOverMultiplier = snapshot.match.masterOverRunMultiplier
                                    )
                                }
                                item(key = "run_worm") {
                                    RunRateWormChart(innings1 = inn1, innings2 = inn2)
                                }
                                item(key = "walls_and_partnership") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ScoringWallsHeatmapCard(
                                            innings = snapshot.activeInnings,
                                            modifier = Modifier.weight(1f)
                                        )
                                        LivePartnershipCard(
                                            innings = snapshot.activeInnings,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                item(key = "h2h_table") {
                                    HeadToHeadStatsTable(innings1 = inn1, innings2 = inn2)
                                }
                                if (snapshot.mvpRankings.isNotEmpty()) {
                                    item(key = "mvp_rankings_section") {
                                        MatchMvpTabContent(snapshot = snapshot)
                                    }
                                }
                            }

                            // OVERS TAB
                            2 -> {
                                item(key = "overs_innings_switcher") {
                                    InningsDualCardSwitcher(
                                        snapshot = snapshot,
                                        selectedIndex = if (inn2 != null) selectedInningsIdx else 0,
                                        onSelect = { selectedInningsIdx = it }
                                    )
                                }
                                item(key = "overs_list") {
                                    OversBreakdownList(
                                        innings = activeInnForView,
                                        masterOverRunMultiplier = snapshot.match.masterOverRunMultiplier,
                                        masterOverWicketPenalty = snapshot.match.masterOverWicketPenalty
                                    )
                                }
                            }

                            // SQUADS TAB
                            3 -> {
                                item(key = "squads_content") {
                                    MatchSquadsTabContent(
                                        snapshot = snapshot,
                                        profilesByName = uiState.profilesByName
                                    )
                                }
                            }

                            // INFO TAB
                            else -> {
                                item(key = "info_content") {
                                    MatchInfoTabContent(snapshot = snapshot)
                                }
                            }
                        }
                    }
                }
            }

            if (showThemeDialog) {
                ThemePickerDialog(
                    currentTheme = currentTheme,
                    onSelectTheme = onSelectTheme,
                    onDismiss = { showThemeDialog = false }
                )
            }

            if (showRematchTossDialog) {
                RematchTossDialog(
                    teamAName = snapshot.match.teamAName,
                    teamBName = snapshot.match.teamBName,
                    onConfirm = { tossWinner, tossDecision ->
                        showRematchTossDialog = false
                        onRematch(tossWinner, tossDecision)
                    },
                    onDismiss = { showRematchTossDialog = false }
                )
            }
        }
    }
}

@Composable
private fun InningsDualCardSwitcher(
    snapshot: MatchSnapshot,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        InningsSelectPillCard(
            teamName = inn1.battingTeamName,
            score = "${inn1.totalRuns}/${inn1.wickets}",
            overs = inn1.oversFormatted,
            selected = selectedIndex == 0,
            enabled = true,
            onClick = { onSelect(0) },
            modifier = Modifier
                .weight(1f)
                .testTag("innings_switch_1")
        )
        InningsSelectPillCard(
            teamName = inn2?.battingTeamName ?: inn1.bowlingTeamName,
            score = if (inn2 != null) "${inn2.totalRuns}/${inn2.wickets}" else "—",
            overs = inn2?.oversFormatted ?: "Yet to bat",
            selected = selectedIndex == 1 && inn2 != null,
            enabled = inn2 != null,
            onClick = { if (inn2 != null) onSelect(1) },
            modifier = Modifier
                .weight(1f)
                .testTag("innings_switch_2")
        )
    }
}

@Composable
private fun InningsSelectPillCard(
    teamName: String,
    score: String,
    overs: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) scoreColors.limeAccent else scoreColors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = teamName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = score,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = overs,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

private fun buildScorecardShareText(snapshot: MatchSnapshot): String {
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2
    return buildString {
        appendLine("TurfBox Scorecard — ${snapshot.match.teamAName} vs ${snapshot.match.teamBName}")
        appendLine("${inn1.battingTeamName}: ${inn1.totalRuns}/${inn1.wickets} (${inn1.oversFormatted} ov)")
        if (inn2 != null) {
            appendLine("${inn2.battingTeamName}: ${inn2.totalRuns}/${inn2.wickets} (${inn2.oversFormatted} ov)")
        }
        appendLine(snapshot.resultText)
        snapshot.mvp?.let { appendLine("MVP: ${it.playerName} — ${it.summaryLine}") }
    }
}
