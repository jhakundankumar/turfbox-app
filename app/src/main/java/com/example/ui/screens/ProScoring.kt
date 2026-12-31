package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.live.HostBroadcastState
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.ui.components.BallEventPill
import com.example.ui.components.ProCard
import com.example.ui.components.ProDivider
import com.example.ui.components.ProStatus
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.Icon
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OutlinedButton
import com.example.ui.theme.ProCardShape
import com.example.ui.theme.ProKeyShape
import com.example.ui.theme.ProSpace
import com.example.ui.theme.ProType
import com.example.ui.theme.Text
import com.example.ui.theme.pro
import java.util.Locale

// Live scoring in the Pro theme. State, dialogs and the scoring calls stay in LiveScoringScreen.

@Composable
internal fun ProScoringTopBar(
    snapshot: MatchSnapshot,
    broadcastState: HostBroadcastState,
    isLive: Boolean,
    onBack: () -> Unit,
    onGoLive: () -> Unit,
    onShowLive: () -> Unit,
    onOpenScorecard: () -> Unit,
    onOpenMenu: () -> Unit,
    menu: @Composable () -> Unit
) {
    val t = pro
    val stage = when {
        snapshot.isInningsBreak -> "Innings break"
        snapshot.activeInningsNumber == 2 -> "2nd innings"
        else -> "1st innings"
    }
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = ProSpace.s, vertical = ProSpace.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TurfSquareIconButton(LucideIcons.ArrowLeft, "Back", onBack)
        Box(Modifier.weight(1f).padding(horizontal = ProSpace.s)) {
            if (isLive) ProStatus("Live, ${broadcastState.viewerCount} watching", t.live)
            else Text(stage, color = t.textSecondary, style = ProType.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isLive) {
            TurfSquareIconButton(LucideIcons.QrCode, "Live link and stop", onShowLive, Modifier.testTag("make_live_qr_button"))
        } else {
            OutlinedButton(onGoLive, Modifier.testTag("make_live_toggle_button")) { Text("Go live", maxLines = 1) }
        }
        TurfSquareIconButton(LucideIcons.ChartColumn, "Scorecard and insights", onOpenScorecard)
        Box {
            TurfSquareIconButton(LucideIcons.EllipsisVertical, "More options", onOpenMenu)
            menu()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProLivePlay(
    snapshot: MatchSnapshot,
    active: InningsState,
    liveError: String?,
    isChase: Boolean,
    isFinalOver: Boolean,
    isMasterAllowed: Boolean,
    masterActive: Boolean,
    masterRemaining: Int,
    onOpenChaseView: () -> Unit,
    onToggleMaster: () -> Unit,
    onSwapStrike: () -> Unit,
    onChangeBatter: (isStriker: Boolean) -> Unit,
    onAddBatter: () -> Unit,
    onChangeBowler: () -> Unit
) {
    val t = pro
    val m = snapshot.match
    Column(verticalArrangement = Arrangement.spacedBy(ProSpace.m)) {
        // Score
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(active.battingTeamName, color = t.textSecondary, style = ProType.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text("${active.totalRuns}/${active.wickets}", Modifier.weight(1f), color = t.textPrimary, style = ProType.title, maxLines = 1)
                Column(horizontalAlignment = Alignment.End) {
                    Text("${active.oversFormatted} of ${active.totalOversLimit} overs", color = t.textPrimary, style = ProType.bodyStrong)
                    Text("Run rate " + String.format(Locale.US, "%.1f", active.currentRunRate), color = t.textSecondary, style = ProType.caption)
                }
            }
            val totalBalls = active.totalOversLimit * 6
            LinearProgressIndicator(
                progress = { if (totalBalls > 0) 1f - active.remainingBalls.toFloat() / totalBalls else 0f },
                modifier = Modifier.fillMaxWidth().padding(vertical = ProSpace.s).height(4.dp),
                color = t.accent, trackColor = t.border, strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {}
            )
            if (!snapshot.isInningsBreak) chaseLine(snapshot)?.let { line ->
                Row(Modifier.fillMaxWidth()) {
                    Text(line, Modifier.weight(1f), color = t.textPrimary, style = ProType.bodyStrong)
                    snapshot.requiredRunRate?.let {
                        Text("Required " + String.format(Locale.US, "%.1f", it), color = t.textSecondary, style = ProType.body)
                    }
                }
            }
        }

        if (!liveError.isNullOrBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(ProSpace.s)) {
                Icon(LucideIcons.CircleAlert, "Live sharing problem", Modifier.size(24.dp), t.error)
                Text(liveError, color = t.error, style = ProType.caption)
            }
        }

        val showMaster = isMasterAllowed && (masterRemaining > 0 || masterActive)
        if (isChase || active.isFreeHit || active.isLastManActive || showMaster) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ProSpace.s),
                verticalArrangement = Arrangement.spacedBy(ProSpace.s)
            ) {
                if (active.isFreeHit) Chip("Free hit", LucideIcons.Zap, t.warning)
                if (active.isLastManActive) Chip("Last wicket", LucideIcons.User, t.warning)
                if (showMaster) {
                    Chip(
                        "${m.masterOverRunMultiplier}x master over" + if (masterActive) " on" else "",
                        LucideIcons.Zap, if (masterActive) t.warning else t.textPrimary,
                        Modifier.testTag("master_over_toggle"), enabled = !active.currentOverHasMasterBall, onClick = onToggleMaster
                    )
                }
                if (isChase) {
                    Chip(
                        if (isFinalOver) "Final over view" else "Chase view", LucideIcons.Target, t.textPrimary,
                        Modifier.testTag("enter_final_over_mode_pill"), onClick = onOpenChaseView
                    )
                }
            }
        }

        // This over
        Column(verticalArrangement = Arrangement.spacedBy(ProSpace.s)) {
            Row(Modifier.fillMaxWidth()) {
                Text("This over", Modifier.weight(1f), color = t.textSecondary, style = ProType.caption)
                val r = active.currentOverRuns
                Text(if (r == 1) "1 run" else "$r runs", color = t.textPrimary, style = ProType.caption)
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ProSpace.s)
            ) {
                active.currentOverBalls.forEach { ball ->
                    BallEventPill(
                        ball = ball, size = 40.dp,
                        masterOverWicketPenalty = m.masterOverWicketPenalty, masterOverRunMultiplier = m.masterOverRunMultiplier
                    )
                }
                repeat((6 - active.ballsInCurrentOver).coerceAtLeast(0)) { DashedEmptyBallSlot(size = 40.dp) }
            }
        }

        // Batters and bowler
        val battingCaptain = if (active.battingTeamName == m.teamAName) m.teamACaptain else m.teamBCaptain
        val bowlingCaptain = if (active.bowlingTeamName == m.teamAName) m.teamACaptain else m.teamBCaptain
        fun figures(name: String) = active.batters.firstOrNull { it.name == name }.let { "${it?.runs ?: 0} (${it?.ballsFaced ?: 0})" }
        ProCard {
            PersonRow(
                icon = LucideIcons.Zap, role = "On strike", iconTint = t.accent,
                name = active.striker.ifBlank { "Select batter" },
                captain = active.striker.isNotBlank() && active.striker.equals(battingCaptain, ignoreCase = true),
                value = figures(active.striker), clickLabel = "Swap strike", onClick = onSwapStrike,
                modifier = Modifier.testTag("swap_strike_button"),
                onEdit = { onChangeBatter(true) }, editTag = "change_striker_button", editLabel = "Change on-strike batter"
            )
            ProDivider()
            if (active.nonStriker.isNotBlank()) {
                PersonRow(
                    icon = LucideIcons.User, role = "Non-striker", name = active.nonStriker,
                    captain = active.nonStriker.equals(battingCaptain, ignoreCase = true),
                    value = figures(active.nonStriker), clickLabel = "Swap strike", onClick = onSwapStrike,
                    onEdit = { onChangeBatter(false) }, editTag = "change_non_striker_button", editLabel = "Change non-striker batter"
                )
            } else {
                PersonRow(
                    icon = LucideIcons.UserPlus, role = null, name = "Add batter", captain = false, value = "",
                    clickLabel = "Add batter", onClick = onAddBatter, modifier = Modifier.testTag("add_non_striker_player_card")
                )
            }
            ProDivider()
            val b = active.bowlers.firstOrNull { it.name == active.currentBowler }
            PersonRow(
                icon = LucideIcons.CircleDot, role = "Bowler", name = active.currentBowler.ifBlank { "Select bowler" },
                captain = active.currentBowler.isNotBlank() && active.currentBowler.equals(bowlingCaptain, ignoreCase = true),
                value = "${b?.wickets ?: 0}/${b?.runsConceded ?: 0} (${b?.oversFormatted ?: "0.0"})",
                clickLabel = "Change bowler", onClick = onChangeBowler, modifier = Modifier.testTag("live_bowler_bar"),
                onEdit = onChangeBowler, editLabel = "Change bowler"
            )
        }
    }
}

@Composable
private fun Chip(
    text: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val t = pro
    Surface(
        modifier = modifier.clip(ProCardShape).then(
            if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier
        ),
        shape = ProCardShape,
        color = t.surfaceSecondary,
        border = BorderStroke(1.dp, if (color == t.textPrimary) t.border else color)
    ) {
        Row(
            Modifier.heightIn(min = if (onClick != null) 48.dp else 32.dp).padding(horizontal = ProSpace.m),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ProSpace.s)
        ) {
            Icon(icon, null, Modifier.size(20.dp), color)
            Text(text, color = color, style = ProType.caption, maxLines = 1)
        }
    }
}

@Composable
private fun PersonRow(
    icon: ImageVector,
    role: String?,
    name: String,
    captain: Boolean,
    value: String,
    clickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = pro.textSecondary,
    onEdit: (() -> Unit)? = null,
    editTag: String = "",
    editLabel: String = ""
) {
    val t = pro
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(start = ProSpace.m, end = if (onEdit != null) ProSpace.s else ProSpace.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, role, Modifier.size(24.dp), iconTint)
        Spacer(Modifier.width(ProSpace.m))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                name, Modifier.weight(1f, fill = false), color = t.textPrimary,
                style = if (role == "Non-striker") ProType.body else ProType.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (captain) {
                Text(" (C)", Modifier.semantics { contentDescription = "captain" }, color = t.textSecondary, style = ProType.caption)
            }
        }
        Text(value, Modifier.padding(start = ProSpace.s), color = t.textPrimary, style = ProType.bodyStrong, maxLines = 1)
        if (onEdit != null) {
            TurfSquareIconButton(LucideIcons.Pencil, editLabel, onEdit, Modifier.testTag(editTag), tint = t.textSecondary)
        }
    }
}

// ---- Keypad -------------------------------------------------------------

@Composable
internal fun ProKeypad(
    enabled: Boolean,
    canUndo: Boolean,
    compact: Boolean,
    onRun: (Int) -> Unit,
    onWide: () -> Unit,
    onNoBall: () -> Unit,
    onWicket: () -> Unit,
    onUndo: () -> Unit
) {
    val t = pro
    val h = if (compact) 56.dp else 72.dp
    Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = ProSpace.m, vertical = ProSpace.s),
        verticalArrangement = Arrangement.spacedBy(ProSpace.s)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(ProSpace.s)) {
            (0..3).forEach { r ->
                Key("$r", if (r == 1) "1 run" else "$r runs", h, enabled, { onRun(r) }, tag = "run_button_$r")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(ProSpace.s)) {
            Key("4", "Four", h, enabled, { onRun(4) }, ink = t.accent, outline = t.accent, tag = "run_button_4")
            Key("6", "Six", h, enabled, { onRun(6) }, fill = t.accent, ink = t.accentForeground, tag = "run_button_6")
            Key("WD", "Wide", h, enabled, onWide, tag = "extra_wide_button")
            Key("NB", "No ball", h, enabled, onNoBall, tag = "extra_noball_button")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(ProSpace.s)) {
            Key("Wicket", "Wicket", h, enabled, onWicket, fill = t.error, ink = t.errorForeground, tag = "wicket_button")
            Key("Undo", "Undo last ball", h, canUndo, onUndo, icon = LucideIcons.Undo2, tag = "undo_ball_button")
        }
    }
}

@Composable
private fun RowScope.Key(
    label: String,
    description: String,
    height: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    tag: String,
    fill: Color = pro.surfaceSecondary,
    ink: Color = pro.textPrimary,
    outline: Color? = null,
    icon: ImageVector? = null
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .weight(1f)
            .height(height)
            .alpha(if (enabled) 1f else 0.45f)
            .semantics { contentDescription = description }
            .testTag(tag),
        shape = ProKeyShape,
        color = fill,
        border = outline?.let { BorderStroke(1.dp, it) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, null, Modifier.size(24.dp), ink)
                Spacer(Modifier.width(ProSpace.s))
            }
            Text(label, color = ink, style = ProType.headline, maxLines = 1)
        }
    }
}
