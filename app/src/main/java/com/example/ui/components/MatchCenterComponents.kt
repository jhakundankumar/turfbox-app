package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.CricketEngine
import com.example.data.local.PlayerProfileEntity
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.isPro
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MatchTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    tagPrefix: String,
    scrollable: Boolean = tabs.size > 4,
    modifier: Modifier = Modifier
) {
    if (isPro()) {
        ProTabs(tabs, selectedIndex, onSelectTab, tagPrefix, scrollable, modifier)
        return
    }
    val scoreColors = LocalTurfScoreColors.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        val rowModifier = if (scrollable) {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(4.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(4.dp)
        }
        Row(
            modifier = rowModifier,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = selectedIndex == idx
                val itemModifier = if (scrollable) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                        .clickable { onSelectTab(idx) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("${tagPrefix}_${label.lowercase()}")
                } else {
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                        .clickable { onSelectTab(idx) }
                        .padding(vertical = 10.dp)
                        .testTag("${tagPrefix}_${label.lowercase()}")
                }
                Box(
                    modifier = itemModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OversBreakdownList(
    innings: InningsState,
    masterOverRunMultiplier: Int = 2,
    masterOverWicketPenalty: Int = -10
) {
    val scoreColors = LocalTurfScoreColors.current
    val allOvers = innings.oversHistory

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (allOvers.isEmpty() && innings.currentOverBalls.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Text(
                    text = "No overs bowled yet in this innings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
            return@Column
        }

        if (innings.currentOverBalls.isNotEmpty()) {
            val curRuns = innings.currentOverRuns
            val isCurMaster = innings.currentOverHasMasterBall
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(
                    1.2.dp,
                    if (isCurMaster) scoreColors.amberAccent else scoreColors.limeAccent.copy(alpha = 0.65f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Over ${innings.completedOvers + 1} · ${innings.currentBowler.ifBlank { "Live" }}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isCurMaster) {
                                MasterOverChip(multiplier = masterOverRunMultiplier)
                            }
                        }
                        Text(
                            text = "${if (curRuns >= 0) "+" else ""}$curRuns",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (curRuns < 0) scoreColors.coralAccent else scoreColors.limeAccent
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        innings.currentOverBalls.forEach { ball ->
                            BallEventPill(
                                ball = ball,
                                size = 34.dp,
                                masterOverWicketPenalty = masterOverWicketPenalty,
                                masterOverRunMultiplier = masterOverRunMultiplier,
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }
            }
        }

        allOvers.reversed().forEach { over ->
            val isOverMaster = over.balls.any { it.isMasterOver }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(
                    width = if (isOverMaster) 1.2.dp else 1.dp,
                    color = if (isOverMaster) scoreColors.amberAccent.copy(alpha = 0.65f) else scoreColors.surfaceBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Over ${over.overNumber} · ${over.bowlerName}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isOverMaster) {
                                    MasterOverChip(multiplier = masterOverRunMultiplier)
                                }
                            }
                            Text(
                                text = "Score ${over.scoreAtOverEnd}/${over.wicketsAtOverEnd}" +
                                    if (over.isManualAdvanced) " · Ended early" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${if (over.runsInOver >= 0) "+" else ""}${over.runsInOver}" +
                                if (over.wicketsInOver > 0) " · ${over.wicketsInOver}W" else "",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = when {
                                over.runsInOver < 0 || over.wicketsInOver > 0 -> scoreColors.coralAccent
                                isOverMaster -> scoreColors.amberAccent
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    if (over.balls.isEmpty()) {
                        Text(
                            text = "Over manually advanced",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            over.balls.forEach { ball ->
                                BallEventPill(
                                    ball = ball,
                                    size = 32.dp,
                                    masterOverWicketPenalty = masterOverWicketPenalty,
                                    masterOverRunMultiplier = masterOverRunMultiplier,
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasterOverChip(multiplier: Int) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = scoreColors.amberContainer,
        border = BorderStroke(1.dp, scoreColors.amberAccent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = scoreColors.amberAccent,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = "${multiplier}× MASTER",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                color = scoreColors.amberAccent
            )
        }
    }
}

@Composable
fun MatchInfoTabContent(
    snapshot: MatchSnapshot,
    modifier: Modifier = Modifier
) {
    val match = snapshot.match
    val scoreColors = LocalTurfScoreColors.current
    val dateFormatted = SimpleDateFormat("dd MMM yy · hh:mm a", Locale.US).format(Date(match.createdAt))
    val tossWinnerName = if (match.tossWinner == "A") match.teamAName else match.teamBName
    val tossLine = "$tossWinnerName opted to ${match.tossDecision.lowercase()}"
    val masterLine = if (match.masterOversPerInnings > 0) {
        "${match.masterOversPerInnings} per innings (${match.masterOverRunMultiplier}× runs, ${match.masterOverWicketPenalty} wkt)"
    } else {
        "Off"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            MatchDetailRow("Teams", "${match.teamAName} vs ${match.teamBName}")
            MatchDetailRow("Format", "${match.matchType} · ${match.totalOvers} ov · ${match.playersPerTeam}/side")
            MatchDetailRow("Date & time", dateFormatted)
            MatchDetailRow("Venue", match.venue.ifBlank { "Box Cricket Turf" }, valueColor = scoreColors.limeAccent)
            MatchDetailRow("Toss", tossLine)
            MatchDetailRow("Ball type", match.ballType)
            MatchDetailRow("Master over", masterLine)
            MatchDetailRow("Last man", if (match.lastManStanding) "Allowed" else "Off", showDivider = false)
        }
    }
}

@Composable
private fun MatchDetailRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    showDivider: Boolean = true
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(96.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = valueColor,
                modifier = Modifier.weight(1f)
            )
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
        }
    }
}

@Composable
fun MatchSquadsTabContent(
    snapshot: MatchSnapshot,
    profilesByName: Map<String, PlayerProfileEntity>,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val (team1Name, team1Roster) = CricketEngine.getFirstBattingTeam(snapshot.match)
    val (team2Name, team2Roster) = CricketEngine.getSecondBattingTeam(snapshot.match)
    val maxRows = maxOf(team1Roster.size, team2Roster.size)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = scoreColors.limeAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Playing squads (${snapshot.match.playersPerTeam} a side)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerAvatarBadge(name = team1Name, accentColor = scoreColors.skyAccent, size = 30.dp)
                    Text(
                        text = team1Name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                VerticalDivider(modifier = Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    Text(
                        text = team2Name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    PlayerAvatarBadge(name = team2Name, accentColor = scoreColors.limeAccent, size = 30.dp)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            for (i in 0 until maxRows) {
                val leftName = team1Roster.getOrNull(i)
                val rightName = team2Roster.getOrNull(i)
                val leftProfile = leftName?.let { profilesByName[it.trim().lowercase()] }
                val rightProfile = rightName?.let { profilesByName[it.trim().lowercase()] }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (leftName != null) {
                            PlayerAvatarBadge(name = leftName, accentColor = scoreColors.skyAccent, size = 28.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = leftName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = leftProfile?.bowlingStyle ?: if (i == 0) "Captain" else "Player ${i + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    VerticalDivider(modifier = Modifier.padding(horizontal = 6.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        if (rightName != null) {
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(
                                    text = rightName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = rightProfile?.bowlingStyle ?: if (i == 0) "Captain" else "Player ${i + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PlayerAvatarBadge(name = rightName, accentColor = scoreColors.limeAccent, size = 28.dp)
                        }
                    }
                }
                if (i < maxRows - 1) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
        }
    }
}

@Composable
fun MatchMvpTabContent(
    snapshot: MatchSnapshot,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val rankings = snapshot.mvpRankings

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (rankings.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Text(
                    text = "MVP leaderboard updates live once deliveries are bowled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
            return@Column
        }

        rankings.forEach { entry ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(
                    width = if (entry.rank == 1) 1.4.dp else 1.dp,
                    color = if (entry.rank == 1) scoreColors.amberAccent.copy(alpha = 0.7f) else scoreColors.surfaceBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = entry.rank.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (entry.rank == 1) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(22.dp),
                        textAlign = TextAlign.Center
                    )

                    PlayerAvatarBadge(
                        name = entry.playerName,
                        accentColor = if (entry.rank == 1) scoreColors.amberAccent else scoreColors.limeAccent,
                        size = 40.dp
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.playerName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entry.teamName} · ${entry.summaryLine}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2f", entry.rating),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (entry.rank == 1) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MatchSummaryTabContent(
    snapshot: MatchSnapshot,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val topLeader = snapshot.mvpRankings.firstOrNull()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (topLeader != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.2.dp, scoreColors.amberAccent.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(scoreColors.amberContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "MVP",
                            tint = scoreColors.amberAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "IMPACT LEADER",
                            style = MaterialTheme.typography.labelSmall,
                            color = scoreColors.amberAccent
                        )
                        Text(
                            text = "${topLeader.playerName} · ${topLeader.teamName}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = topLeader.summaryLine,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HeadToHeadStatsTable(
            innings1 = snapshot.innings1,
            innings2 = snapshot.innings2
        )
    }
}
