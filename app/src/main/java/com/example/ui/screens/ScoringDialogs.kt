package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlin.random.Random
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExtraType
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.data.model.WicketType
import com.example.ui.components.BallEventPill
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PlayerPickerField
import com.example.ui.components.PlayerPickerOption
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import java.util.Locale

// =========================================================================
// PAGE 3 — OVER COMPLETE & NEXT BOWLER BOTTOM SHEET
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverCompleteBowlerSheet(
    snapshot: MatchSnapshot,
    innings: InningsState,
    onSelectBowler: (String) -> Unit,
    onEditOver: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val lastOver = innings.oversHistory.lastOrNull()
    val isMaster = lastOver?.balls?.any { it.isMasterOver } == true
    val overRuns = lastOver?.runsInOver ?: 0
    val overSixes = lastOver?.balls?.count { !it.isWicket && it.runsScored == 6 } ?: 0
    val overWickets = lastOver?.wicketsInOver ?: 0

    val bowlerStatsByName = remember(innings.bowlers) {
        innings.bowlers.associateBy { it.name }
    }
    val eligibleBowlers = remember(innings.bowlingRoster, innings.previousOverBowler) {
        val nonConsec = innings.bowlingRoster.filter { it != innings.previousOverBowler }
        nonConsec.ifEmpty { innings.bowlingRoster }
    }
    val bestEconBowler = remember(eligibleBowlers, bowlerStatsByName) {
        eligibleBowlers
            .filter { (bowlerStatsByName[it]?.totalEffectiveOvers ?: 0.0) > 0.0 }
            .minByOrNull { bowlerStatsByName[it]?.economyRate ?: Double.MAX_VALUE }
    }

    var selectedBowler by remember(innings.inningsNumber, innings.completedOvers) {
        mutableStateOf("")
    }

    val maxOverRunsSoFar = innings.oversHistory.maxOfOrNull { it.runsInOver } ?: overRuns
    val overStoryLabel = when {
        overRuns <= 0 -> "Maiden /\nnegative over"
        overRuns >= maxOverRunsSoFar && overRuns >= 12 -> "Most expensive\nof the innings"
        overWickets >= 2 -> "Double-strike\nbreakthrough"
        overRuns <= 5 -> "Tight spell\nof the innings"
        else -> "Over ${lastOver?.overNumber ?: innings.completedOvers}\nin the books"
    }

    val isFinalOverNext = (innings.completedOvers + 1) >= innings.totalOversLimit

    BackHandler(enabled = true) {
        // Mandatory next-bowler selection (matches previous dismissOnBackPress = false)
    }

    // Rendered as an in-window modal overlay so Activity edge-to-edge WindowInsets
    // (navigationBarsPadding & statusBarsPadding) are applied reliably on all Android devices.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // absorb touches behind sheet
            )
            .statusBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        val sheetMaxHeight = (maxHeight * 0.88f).coerceAtLeast(360.dp)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .heightIn(max = sheetMaxHeight)
                .testTag("over_complete_sheet"),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, scoreColors.surfaceBorder),
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                    // Fixed top drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(scoreColors.surfaceBorder)
                        )
                    }

                    // Scrollable middle content so bowler lists never push buttons off-screen
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                    // Top badge row: Master Over badge + Over X of Y
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isMaster) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = scoreColors.amberContainer,
                                border = BorderStroke(1.dp, scoreColors.amberAccent.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = scoreColors.amberAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "MASTER OVER · ${snapshot.match.masterOverRunMultiplier}×",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = scoreColors.amberAccent
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = scoreColors.turfContainer
                            ) {
                                Text(
                                    text = "OVER SUMMARY",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scoreColors.limeAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "Over ${lastOver?.overNumber ?: innings.completedOvers} of ${innings.totalOversLimit}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Headline: Over complete + huge "+22 runs"
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Over complete",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${if (overRuns >= 0) "+" else ""}$overRuns runs",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 46.sp,
                                    lineHeight = 46.sp
                                ),
                                color = if (overRuns < 0) scoreColors.coralAccent else scoreColors.limeAccent
                            )
                            Text(
                                text = overStoryLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Ball-by-ball square pills of just-completed over
                    if (lastOver != null && lastOver.balls.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lastOver.balls.forEach { ball ->
                                BallEventPill(
                                    ball = ball,
                                    size = 38.dp,
                                    masterOverWicketPenalty = snapshot.match.masterOverWicketPenalty,
                                    masterOverRunMultiplier = snapshot.match.masterOverRunMultiplier,
                                    shape = RoundedCornerShape(11.dp)
                                )
                            }
                        }
                    }

                    // 3 Stat Mini Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OverMiniStatCard(
                            label = "Sixes",
                            value = overSixes.toString(),
                            accent = scoreColors.limeAccent,
                            modifier = Modifier.weight(1f)
                        )
                        OverMiniStatCard(
                            label = "Wickets",
                            value = overWickets.toString(),
                            accent = if (overWickets > 0) scoreColors.coralAccent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        val thirdLabel = if (snapshot.runsNeeded != null && snapshot.ballsRemaining != null) {
                            "Need off ${snapshot.ballsRemaining}"
                        } else {
                            "Run rate"
                        }
                        val thirdValue = if (snapshot.runsNeeded != null) {
                            snapshot.runsNeeded.toString()
                        } else {
                            String.format(Locale.US, "%.1f", innings.currentRunRate)
                        }
                        OverMiniStatCard(
                            label = thirdLabel,
                            value = thirdValue,
                            accent = scoreColors.skyAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Next Bowler Compact Selector ("Select player")
                    val bowlerOptions = remember(innings.bowlingRoster, innings.previousOverBowler, bowlerStatsByName, bestEconBowler) {
                        innings.bowlingRoster.map { bowler ->
                            val isConsecutive = bowler == innings.previousOverBowler && innings.bowlingRoster.size > 1
                            val isBestEcon = bowler == bestEconBowler && !isConsecutive
                            val bStats = bowlerStatsByName[bowler]
                            val subline = when {
                                isConsecutive -> "Just bowled · can't bowl consecutive"
                                bStats != null && bStats.totalEffectiveOvers > 0 ->
                                    "${bStats.oversFormatted} ov · ${bStats.runsConceded}/${bStats.wickets} · Econ ${String.format(Locale.US, "%.1f", bStats.economyRate)}"
                                else -> "Fresh spell · 0.0 ov"
                            }
                            PlayerPickerOption(
                                name = bowler,
                                subtitle = subline,
                                badge = if (isBestEcon) "BEST ECON" else null,
                                enabled = !isConsecutive
                            )
                        }
                    }
                    val selectedBowlerSubtitle = bowlerOptions.firstOrNull {
                        it.name.equals(selectedBowler, ignoreCase = true)
                    }?.subtitle

                    PlayerPickerField(
                        label = "Next bowler (${innings.bowlingTeamName})",
                        selectedName = selectedBowler,
                        selectedSubtitle = selectedBowlerSubtitle,
                        placeholder = "Select player",
                        pickerTitle = "Select Next Bowler",
                        options = bowlerOptions,
                        accentColor = scoreColors.limeAccent,
                        allowAddNew = true,
                        addNewButtonLabel = "Add new bowler",
                        blockedNames = if (innings.bowlingRoster.size > 1 && innings.previousOverBowler.isNotBlank()) {
                            setOf(innings.previousOverBowler)
                        } else emptySet(),
                        blockedReason = "${innings.previousOverBowler} just bowled the previous over.",
                        onSelect = { chosen -> selectedBowler = chosen },
                        testTag = "over_complete_select_bowler_field"
                    )

                        Spacer(Modifier.height(4.dp))
                    }

                    // Pinned Bottom Action Bar: ALWAYS visible above system navigation bar
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditOver,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, scoreColors.surfaceBorder),
                            modifier = Modifier
                                .weight(0.95f)
                                .height(52.dp)
                                .testTag("over_complete_edit_button")
                        ) {
                            Text("Edit over", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                if (selectedBowler.isNotBlank()) onSelectBowler(selectedBowler)
                            },
                            enabled = selectedBowler.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scoreColors.limeAccent,
                                contentColor = scoreColors.onLimeAccent
                            ),
                            modifier = Modifier
                                .weight(1.45f)
                                .height(52.dp)
                                .testTag("over_complete_start_button")
                        ) {
                            Text(
                                text = if (isFinalOverNext) "Start final over" else "Start next over",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

@Composable
private fun OverMiniStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =========================================================================
// RESTYLED SCORING DIALOGS
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WicketDialog(
    striker: String,
    nonStriker: String,
    availableNextBatters: List<String>,
    dismissedBatters: Set<String> = emptySet(),
    bowlingRoster: List<String>,
    isFreeHit: Boolean,
    allowRetire: Boolean,
    isLastWicket: Boolean,
    entersLastMan: Boolean = false,
    onConfirm: (WicketType, String, String, Int, ExtraType, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val allowedTypes = remember(isFreeHit, allowRetire) {
        WicketType.entries.filter { type ->
            type != WicketType.NONE &&
                (!isFreeHit || type == WicketType.RUN_OUT || type == WicketType.RETIRED) &&
                (allowRetire || type != WicketType.RETIRED)
        }
    }
    var selectedType by remember { mutableStateOf(allowedTypes.firstOrNull() ?: WicketType.BOWLED) }
    var dismissedBatter by remember { mutableStateOf(striker) }
    var fielderName by remember { mutableStateOf("") }
    var runsCompleted by remember { mutableIntStateOf(0) }
    var extraType by remember { mutableStateOf(ExtraType.NONE) }
    var nextBatter by remember { mutableStateOf("") }
    // Explicit choices when entering the last wicket (never auto-default to solo player)
    var endInningsChoice by remember { mutableStateOf(false) }
    var continueWithoutPartner by remember { mutableStateOf(false) }

    val activeDismissed = if (selectedType == WicketType.RUN_OUT) dismissedBatter else striker
    val survivingPartner = if (activeDismissed == striker) nonStriker else striker
    val blockedBatterNames = remember(dismissedBatters, survivingPartner, activeDismissed) {
        (dismissedBatters + listOf(survivingPartner, activeDismissed)).filter { it.isNotBlank() }.toSet()
    }
    val nextBatterOptions = remember(availableNextBatters) {
        availableNextBatters.map { PlayerPickerOption(name = it, subtitle = "Yet to bat") }
    }
    val fielderOptions = remember(bowlingRoster) {
        bowlingRoster.map { PlayerPickerOption(name = it) }
    }

    val canConfirm = when {
        nextBatter.isNotBlank() -> true
        isLastWicket -> true // Final wicket defaults to All Out unless user explicitly adds a new batter
        entersLastMan -> endInningsChoice || continueWithoutPartner
        else -> false
    }
    val confirmLabel = when {
        nextBatter.isNotBlank() -> "Confirm Out"
        endInningsChoice || isLastWicket -> "All Out · End Innings"
        else -> "Confirm Out"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (isFreeHit) "Free Hit Dismissal" else "Record Wicket",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Dismissal type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    allowedTypes.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scoreColors.coralContainer,
                                selectedLabelColor = scoreColors.coralAccent
                            )
                        )
                    }
                }

                if (selectedType == WicketType.RUN_OUT && nonStriker.isNotBlank()) {
                    Text("Who was dismissed?", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(striker, nonStriker).distinct().forEach { name ->
                            FilterChip(
                                selected = dismissedBatter == name,
                                onClick = { dismissedBatter = name },
                                label = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text("Runs completed before run-out", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 2, 3).forEach { r ->
                            FilterChip(
                                selected = runsCompleted == r,
                                onClick = { runsCompleted = r },
                                label = { Text("$r") }
                            )
                        }
                    }
                }

                if (selectedType.needsFielder && bowlingRoster.isNotEmpty()) {
                    PlayerPickerField(
                        label = "Fielder",
                        selectedName = fielderName,
                        placeholder = "Select player",
                        pickerTitle = "Select Fielder",
                        options = fielderOptions,
                        required = false,
                        accentColor = scoreColors.skyAccent,
                        allowAddNew = false,
                        allowClear = true,
                        onSelect = { fielderName = it },
                        onClear = { fielderName = "" },
                        testTag = "wicket_select_fielder_field"
                    )
                }

                // Next batter selector is ALWAYS available (including 5th wicket of 6 & final wicket)
                // so the scorer can select from squad or add a new batter directly.
                PlayerPickerField(
                    label = when {
                        isLastWicket -> "Add batter to continue (optional)"
                        entersLastMan -> "Next batter (add player or choose below)"
                        else -> "Next batter"
                    },
                    selectedName = nextBatter,
                    placeholder = if (nextBatterOptions.isEmpty()) "Add new player" else "Select player",
                    pickerTitle = if (nextBatterOptions.isEmpty()) "Add New Batter" else "Select Next Batter",
                    options = nextBatterOptions,
                    required = !isLastWicket && !entersLastMan,
                    accentColor = scoreColors.limeAccent,
                    emptyMessage = "All current squad players have batted. Add a new player below to continue batting.",
                    allowAddNew = true,
                    addNewButtonLabel = "Add new batter",
                    blockedNames = blockedBatterNames,
                    blockedReason = "This player is already out or currently batting.",
                    allowClear = isLastWicket || entersLastMan,
                    onSelect = { chosen ->
                        nextBatter = chosen
                        endInningsChoice = false
                        continueWithoutPartner = false
                    },
                    onClear = { nextBatter = "" },
                    testTag = "wicket_select_next_batter_field"
                )

                if (entersLastMan && nextBatter.isBlank()) {
                    Text(
                        text = "No squad batters left — add a player above, or choose:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = endInningsChoice,
                            onClick = {
                                endInningsChoice = true
                                continueWithoutPartner = false
                                nextBatter = ""
                            },
                            label = {
                                Text(
                                    text = "End innings",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scoreColors.coralContainer,
                                selectedLabelColor = scoreColors.coralAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wicket_end_innings_option")
                        )
                        FilterChip(
                            selected = continueWithoutPartner,
                            onClick = {
                                continueWithoutPartner = true
                                endInningsChoice = false
                                nextBatter = ""
                            },
                            label = {
                                Text(
                                    text = "Last wicket",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scoreColors.amberContainer,
                                selectedLabelColor = scoreColors.amberAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wicket_last_wicket_option")
                        )
                    }
                } else if (isLastWicket && nextBatter.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scoreColors.coralContainer,
                        border = BorderStroke(1.dp, scoreColors.coralAccent.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Final wicket — add a new player above to keep batting, or confirm to end innings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scoreColors.coralAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosenNext = nextBatter.trim()
                    val shouldEndInnings = chosenNext.isBlank() && (endInningsChoice || isLastWicket)
                    onConfirm(
                        selectedType,
                        activeDismissed,
                        if (selectedType.needsFielder) fielderName else "",
                        if (selectedType == WicketType.RUN_OUT) runsCompleted else 0,
                        extraType,
                        chosenNext,
                        shouldEndInnings
                    )
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = scoreColors.coralAccent, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_wicket_button")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ExtraDeliveryDialog(
    extraType: ExtraType,
    baseExtraRuns: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var additionalRuns by remember { mutableIntStateOf(if (extraType == ExtraType.BYE || extraType == ExtraType.LEG_BYE) 1 else 0) }
    val options = if (extraType == ExtraType.BYE || extraType == ExtraType.LEG_BYE) {
        listOf(1, 2, 3, 4)
    } else {
        listOf(0, 1, 2, 3, 4, 6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "${extraType.label} Delivery",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (baseExtraRuns > 0) {
                        "Includes +$baseExtraRuns penalty run. Select additional runs scored:"
                    } else {
                        "Select runs taken on this ${extraType.label.lowercase()}:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    options.forEach { runs ->
                        val selected = additionalRuns == runs
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { additionalRuns = runs },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) scoreColors.amberAccent else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) scoreColors.amberAccent else scoreColors.surfaceBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+$runs",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (selected) Color(0xFF1A1100) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(additionalRuns) },
                colors = ButtonDefaults.buttonColors(containerColor = scoreColors.amberAccent, contentColor = Color(0xFF1A1100)),
                modifier = Modifier.testTag("confirm_extra_button")
            ) {
                Text("Record ${extraType.label}", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SelectBowlerDialog(
    bowlingRoster: List<String>,
    previousBowler: String,
    mandatory: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var selected by remember(bowlingRoster, previousBowler) {
        mutableStateOf("")
    }
    val bowlerOptions = remember(bowlingRoster, previousBowler) {
        bowlingRoster.map { bowler ->
            val isPrev = bowler == previousBowler && bowlingRoster.size > 1
            PlayerPickerOption(
                name = bowler,
                subtitle = if (isPrev) "Just bowled" else "",
                enabled = !isPrev
            )
        }
    }

    AlertDialog(
        onDismissRequest = { if (!mandatory) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (mandatory) "Select Next Bowler" else "Change Bowler",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            PlayerPickerField(
                label = "Bowler",
                selectedName = selected,
                placeholder = "Select player",
                pickerTitle = if (mandatory) "Select Next Bowler" else "Select Bowler",
                options = bowlerOptions,
                accentColor = scoreColors.limeAccent,
                allowAddNew = true,
                addNewButtonLabel = "Add new bowler",
                blockedNames = if (bowlingRoster.size > 1 && previousBowler.isNotBlank()) setOf(previousBowler) else emptySet(),
                blockedReason = "$previousBowler just bowled the previous over.",
                onSelect = { selected = it },
                testTag = "select_bowler_field"
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selected.isNotBlank()) onSelect(selected)
                },
                enabled = selected.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag("confirm_bowler_button")
            ) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (!mandatory) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun StartFirstInningsDialog(
    inningsNumber: Int = 1,
    battingTeamName: String,
    bowlingTeamName: String,
    battingRoster: List<String>,
    bowlingRoster: List<String>,
    playersPerTeam: Int,
    totalOvers: Int,
    onStart: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    StartInningsSelectionDialog(
        title = if (inningsNumber == 1) "Start 1st Innings" else "Start 2nd Innings",
        subtitle = "$battingTeamName batting · $totalOvers ov",
        battingTeamName = battingTeamName,
        bowlingTeamName = bowlingTeamName,
        battingRoster = battingRoster,
        bowlingRoster = bowlingRoster,
        playersPerTeam = playersPerTeam,
        confirmLabel = if (inningsNumber == 1) "Start Innings" else "Start Chase",
        confirmButtonTestTag = "start_first_innings_button",
        onStart = onStart,
        onDismiss = onBack,
        dismissLabel = "Back",
        dismissOnOutsideClick = false
    )
}

@Composable
fun StartSecondInningsDialog(
    battingTeamName: String,
    bowlingTeamName: String,
    battingRoster: List<String>,
    bowlingRoster: List<String>,
    playersPerTeam: Int = battingRoster.size.coerceAtLeast(2),
    target: Int,
    onStart: (String, String, String) -> Unit,
    onDismiss: () -> Unit = {}
) {
    StartInningsSelectionDialog(
        title = "Start 2nd Innings",
        subtitle = "$battingTeamName need $target runs to win",
        battingTeamName = battingTeamName,
        bowlingTeamName = bowlingTeamName,
        battingRoster = battingRoster,
        bowlingRoster = bowlingRoster,
        playersPerTeam = playersPerTeam,
        confirmLabel = "Start Chase",
        confirmButtonTestTag = "start_second_innings_button",
        onStart = onStart,
        onDismiss = onDismiss,
        dismissLabel = "Cancel",
        dismissOnOutsideClick = true
    )
}

@Composable
private fun StartInningsSelectionDialog(
    title: String,
    subtitle: String,
    battingTeamName: String,
    bowlingTeamName: String,
    battingRoster: List<String>,
    bowlingRoster: List<String>,
    playersPerTeam: Int,
    confirmLabel: String,
    confirmButtonTestTag: String,
    onStart: (String, String, String) -> Unit,
    onDismiss: (() -> Unit)?,
    dismissLabel: String = "Back",
    dismissOnOutsideClick: Boolean = false
) {
    val scoreColors = LocalTurfScoreColors.current
    val needsNonStriker = playersPerTeam > 1
    var opener1 by remember(battingTeamName, battingRoster) { mutableStateOf("") }
    var opener2 by remember(battingTeamName, battingRoster) { mutableStateOf("") }
    var openingBowler by remember(bowlingTeamName, bowlingRoster) { mutableStateOf("") }

    val strikerOptions = remember(battingRoster) {
        battingRoster.map { PlayerPickerOption(name = it) }
    }
    val nonStrikerOptions = remember(battingRoster, opener1) {
        battingRoster.filterNot { it.equals(opener1, ignoreCase = true) }
            .map { PlayerPickerOption(name = it) }
    }
    val bowlerOptions = remember(bowlingRoster) {
        bowlingRoster.map { PlayerPickerOption(name = it) }
    }

    val canStart = opener1.isNotBlank() &&
        (!needsNonStriker || (opener2.isNotBlank() && !opener2.equals(opener1, ignoreCase = true))) &&
        openingBowler.isNotBlank()

    AlertDialog(
        onDismissRequest = {
            if (dismissOnOutsideClick) {
                onDismiss?.invoke()
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scoreColors.limeAccent
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerPickerField(
                    label = "Opening striker ($battingTeamName)",
                    selectedName = opener1,
                    placeholder = "Select player",
                    pickerTitle = "Select Opening Striker",
                    options = strikerOptions,
                    accentColor = scoreColors.limeAccent,
                    allowAddNew = true,
                    addNewButtonLabel = "Add new batter",
                    onSelect = { chosen ->
                        opener1 = chosen
                        if (opener2.equals(chosen, ignoreCase = true)) opener2 = ""
                    },
                    testTag = "select_opening_striker_field"
                )

                if (needsNonStriker) {
                    PlayerPickerField(
                        label = "Non-striker ($battingTeamName)",
                        selectedName = opener2,
                        placeholder = "Select player",
                        pickerTitle = "Select Non-Striker",
                        options = nonStrikerOptions,
                        accentColor = scoreColors.limeAccent,
                        allowAddNew = true,
                        addNewButtonLabel = "Add new batter",
                        blockedNames = if (opener1.isNotBlank()) setOf(opener1) else emptySet(),
                        blockedReason = "$opener1 is already selected as opening striker.",
                        onSelect = { chosen -> opener2 = chosen },
                        testTag = "select_non_striker_field"
                    )
                }

                PlayerPickerField(
                    label = "Opening bowler ($bowlingTeamName)",
                    selectedName = openingBowler,
                    placeholder = "Select player",
                    pickerTitle = "Select Opening Bowler",
                    options = bowlerOptions,
                    accentColor = scoreColors.coralAccent,
                    allowAddNew = true,
                    addNewButtonLabel = "Add new bowler",
                    onSelect = { chosen -> openingBowler = chosen },
                    testTag = "select_opening_bowler_field"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(opener1, if (needsNonStriker) opener2 else "", openingBowler) },
                enabled = canStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag(confirmButtonTestTag)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = if (onDismiss != null) {
            {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_start_innings_button")
                ) {
                    Text(dismissLabel)
                }
            }
        } else null
    )
}

@Composable
fun MasterOverRulesDialog(
    currentCount: Int,
    currentMultiplier: Int,
    currentDeduction: Int,
    currentDoubleExtras: Boolean,
    onSave: (Int, Int, Int, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var count by remember { mutableIntStateOf(currentCount) }
    var deductionInput by remember { mutableStateOf(currentDeduction.toString()) }
    var doubleExtras by remember { mutableStateOf(currentDoubleExtras) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = scoreColors.amberAccent)
                Text("Master Over Rules", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Master overs per innings", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 1, 2).forEach { c ->
                        FilterChip(
                            selected = count == c,
                            onClick = { count = c },
                            label = { Text(if (c == 0) "Off" else "$c") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Run multiplier", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = scoreColors.amberAccent
                    ) {
                        Text(
                            text = "2× ONLY",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF1A1100),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = deductionInput,
                    onValueChange = { deductionInput = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Wicket deduction (runs)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Multiply extras too", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = doubleExtras, onCheckedChange = { doubleExtras = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val deduct = deductionInput.toIntOrNull()?.coerceIn(0, 50) ?: 0
                    onSave(count, 2, deduct, doubleExtras)
                },
                colors = ButtonDefaults.buttonColors(containerColor = scoreColors.amberAccent, contentColor = Color(0xFF1A1100))
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ChangeBatterDialog(
    innings: InningsState,
    initialIsStriker: Boolean,
    onConfirm: (isStriker: Boolean, newBatterName: String, replacePreviousBallsInInnings: Boolean) -> Unit,
    onSwapStrike: () -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var editingStriker by remember(initialIsStriker, innings.isLastManActive) {
        mutableStateOf(if (innings.isLastManActive) true else initialIsStriker)
    }

    val currentBatter = if (editingStriker) innings.striker else innings.nonStriker
    val otherBatter = if (editingStriker) innings.nonStriker else innings.striker
    val batterStatsByName = remember(innings.batters) { innings.batters.associateBy { it.name } }
    val currentStats = batterStatsByName[currentBatter]
    val currentHasScoredOrFaced = (currentStats?.ballsFaced ?: 0) > 0 || (currentStats?.runs ?: 0) != 0

    val allCandidates = remember(innings.battingRoster, innings.batters) {
        (innings.battingRoster + innings.batters.map { it.name }).distinct()
    }
    val selectableCandidates = remember(allCandidates, currentBatter, otherBatter, batterStatsByName) {
        allCandidates.filter { name ->
            !name.equals(currentBatter, ignoreCase = true) &&
                !name.equals(otherBatter, ignoreCase = true) &&
                batterStatsByName[name]?.isOut != true
        }
    }
    val dismissedCandidates = remember(allCandidates, batterStatsByName) {
        allCandidates.filter { batterStatsByName[it]?.isOut == true }
    }

    var selectedBatter by remember(editingStriker) { mutableStateOf("") }
    var transferHistory by remember(editingStriker) { mutableStateOf(true) }

    val chosenName = selectedBatter.trim()
    val chosenStats = batterStatsByName.entries.firstOrNull { it.key.equals(chosenName, ignoreCase = true) }?.value
    val chosenIsAlreadyOut = chosenStats?.isOut == true
    val chosenIsCurrent = chosenName.equals(currentBatter, ignoreCase = true)
    val chosenIsOtherEnd = otherBatter.isNotBlank() && chosenName.equals(otherBatter, ignoreCase = true)
    val chosenHasPriorBalls = (chosenStats?.ballsFaced ?: 0) > 0 || (chosenStats?.runs ?: 0) != 0
    val canConfirm = chosenName.isNotBlank() && !chosenIsCurrent && !chosenIsOtherEnd && !chosenIsAlreadyOut

    val batterPickerOptions = remember(selectableCandidates, batterStatsByName) {
        selectableCandidates.map { batter ->
            val stats = batterStatsByName[batter]
            val subline = if (stats != null && (stats.ballsFaced > 0 || stats.runs != 0)) {
                "Not out · ${stats.runs} (${stats.ballsFaced})"
            } else {
                "Yet to bat"
            }
            PlayerPickerOption(name = batter, subtitle = subline)
        }
    }
    val blockedBatterNames = remember(dismissedCandidates, currentBatter, otherBatter) {
        (dismissedCandidates + listOf(currentBatter, otherBatter)).filter { it.isNotBlank() }.toSet()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Change Batter",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${innings.battingTeamName} · Replace wrong player or substitute",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Slot Selector: On Strike vs Non-Striker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = editingStriker,
                        onClick = { editingStriker = true },
                        label = {
                            Text(
                                text = "On Strike",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scoreColors.turfContainer,
                            selectedLabelColor = scoreColors.limeAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("change_batter_tab_striker")
                    )
                    if (!innings.isLastManActive && innings.nonStriker.isNotBlank()) {
                        FilterChip(
                            selected = !editingStriker,
                            onClick = { editingStriker = false },
                            label = {
                                Text(
                                    text = "Non-Striker",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scoreColors.turfContainer,
                                selectedLabelColor = scoreColors.limeAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("change_batter_tab_non_striker")
                        )
                    }
                }

                // Current Batter Summary + Quick Swap Strike
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editingStriker) "CURRENT ON STRIKE" else "CURRENT NON-STRIKER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = 9.5.sp
                                ),
                                color = scoreColors.limeAccent
                            )
                            Text(
                                text = "${currentBatter.ifBlank { "None" }} · ${currentStats?.runs ?: 0} (${currentStats?.ballsFaced ?: 0})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!innings.isLastManActive && innings.nonStriker.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSwapStrike()
                                        onDismiss()
                                    }
                                    .testTag("change_batter_quick_swap_button"),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = "Swap strike",
                                        tint = scoreColors.limeAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Swap",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact Replacement Batter Picker ("Select player")
                PlayerPickerField(
                    label = "Replacement batter",
                    selectedName = selectedBatter,
                    placeholder = if (batterPickerOptions.isEmpty()) "Add new player" else "Select player",
                    pickerTitle = "Select Replacement Batter",
                    options = batterPickerOptions,
                    accentColor = scoreColors.limeAccent,
                    emptyMessage = "No unused squad batters left. Add a new player below.",
                    allowAddNew = true,
                    addNewButtonLabel = "Add new batter",
                    blockedNames = blockedBatterNames,
                    blockedReason = "Player is already out or currently batting.",
                    onSelect = { selectedBatter = it },
                    testTag = "change_batter_select_field"
                )

                // Wrong-Selection Correction Option (only shown when current batter already has balls/runs & chosen hasn't batted)
                if (currentHasScoredOrFaced && !chosenHasPriorBalls && chosenName.isNotBlank() && !chosenIsAlreadyOut && !chosenIsOtherEnd) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (transferHistory) scoreColors.amberContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (transferHistory) scoreColors.amberAccent.copy(alpha = 0.65f) else scoreColors.surfaceBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Fix wrong player selection",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (transferHistory) {
                                        "Transfer ${currentStats?.runs ?: 0} (${currentStats?.ballsFaced ?: 0}) from $currentBatter to $chosenName."
                                    } else {
                                        "Keep $currentBatter's ${currentStats?.runs ?: 0} (${currentStats?.ballsFaced ?: 0}) as not out. $chosenName starts at 0 (0)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = transferHistory,
                                onCheckedChange = { transferHistory = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF1A1100),
                                    checkedTrackColor = scoreColors.amberAccent
                                ),
                                modifier = Modifier.testTag("change_batter_transfer_switch")
                            )
                        }
                    }
                } else if (!currentHasScoredOrFaced && chosenName.isNotBlank() && !chosenHasPriorBalls && !chosenIsAlreadyOut && !chosenIsOtherEnd) {
                    Text(
                        text = "$currentBatter will be replaced cleanly and remain available to bat later.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (dismissedCandidates.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text(
                        text = "Already dismissed: ${dismissedCandidates.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val shouldReplaceHistory = when {
                        chosenHasPriorBalls -> false
                        !currentHasScoredOrFaced -> true
                        else -> transferHistory
                    }
                    onConfirm(editingStriker, chosenName, shouldReplaceHistory)
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag("confirm_change_batter_button")
            ) {
                Text("Change Batter", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddBatterToCreaseDialog(
    innings: InningsState,
    onAddBatter: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val availableOptions = remember(innings.availableNextBatters) {
        innings.availableNextBatters.map { PlayerPickerOption(name = it, subtitle = "Yet to bat") }
    }
    val blockedNames = remember(innings.batters, innings.striker, innings.nonStriker) {
        (innings.batters.filter { it.isOut }.map { it.name } +
            listOf(innings.striker, innings.nonStriker))
            .filter { it.isNotBlank() }
            .toSet()
    }
    var selectedPlayer by remember { mutableStateOf("") }
    var directNameInput by remember { mutableStateOf("") }
    val resolvedName = if (availableOptions.isEmpty()) directNameInput.trim() else selectedPlayer.trim()
    val isBlocked = resolvedName.isNotBlank() && blockedNames.any { it.equals(resolvedName, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Add Batter",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${innings.battingTeamName} · Add player to non-striker end",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (availableOptions.isNotEmpty()) {
                    PlayerPickerField(
                        label = "Next batter",
                        selectedName = selectedPlayer,
                        placeholder = "Select player",
                        pickerTitle = "Select or Add Batter",
                        options = availableOptions,
                        accentColor = scoreColors.limeAccent,
                        allowAddNew = true,
                        addNewButtonLabel = "Add new batter",
                        blockedNames = blockedNames,
                        blockedReason = "This player is already out or currently batting.",
                        onSelect = { selectedPlayer = it },
                        testTag = "add_batter_crease_picker_field"
                    )
                } else {
                    OutlinedTextField(
                        value = directNameInput,
                        onValueChange = { directNameInput = it },
                        label = { Text("Enter new player name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_batter_crease_input")
                    )
                    if (isBlocked) {
                        Text(
                            text = "$resolvedName is already out or currently batting.",
                            style = MaterialTheme.typography.labelSmall,
                            color = scoreColors.coralAccent
                        )
                    } else {
                        Text(
                            text = "Adds player to ${innings.battingTeamName} and places them at the non-striker end.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (resolvedName.isNotBlank() && !isBlocked) {
                        onAddBatter(resolvedName)
                    }
                },
                enabled = resolvedName.isNotBlank() && !isBlocked,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag("confirm_add_batter_crease_button")
            ) {
                Text("Add Batter", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RematchTossDialog(
    teamAName: String,
    teamBName: String,
    onConfirm: (tossWinner: String, tossDecision: String) -> Unit,
    onDismiss: () -> Unit,
    title: String = "Rematch Toss",
    confirmLabel: String = "Start Rematch"
) {
    val scoreColors = LocalTurfScoreColors.current
    var selectedWinner by remember(teamAName, teamBName) { mutableStateOf<String?>(null) }
    var selectedDecision by remember(teamAName, teamBName) { mutableStateOf<String?>(null) }
    var coinLabel by remember(teamAName, teamBName) { mutableStateOf<String?>(null) }
    var coinFace by remember(teamAName, teamBName) { mutableStateOf("H") }

    val canConfirm = selectedWinner != null && selectedDecision != null
    val battingFirstName = remember(selectedWinner, selectedDecision, teamAName, teamBName) {
        val winner = selectedWinner ?: return@remember null
        val decision = selectedDecision ?: return@remember null
        val winnerIsA = winner == "A"
        val teamABatsFirst = (winnerIsA && decision == "BAT") || (!winnerIsA && decision == "BOWL")
        if (teamABatsFirst) teamAName else teamBName
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "$teamAName vs $teamBName",
                    style = MaterialTheme.typography.bodySmall,
                    color = scoreColors.limeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFE57F), Color(0xFFFFB63B), Color(0xFFB36B00))
                                )
                            )
                            .clickable {
                                val isHeads = Random.nextBoolean()
                                coinFace = if (isHeads) "H" else "T"
                                val winningKey = if (isHeads) "A" else "B"
                                val winningTeam = if (isHeads) teamAName else teamBName
                                selectedWinner = winningKey
                                coinLabel = "${if (isHeads) "HEADS" else "TAILS"} · $winningTeam won toss"
                            }
                            .testTag("rematch_flip_coin_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = coinFace,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 26.sp
                            ),
                            color = Color(0xFF2B1900)
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Toss won by",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = coinLabel ?: "Tap coin to flip or pick a team below",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = scoreColors.amberAccent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("A" to teamAName, "B" to teamBName).forEach { (key, name) ->
                        val selected = selectedWinner == key
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedWinner = key
                                    coinLabel = "$name won toss"
                                }
                                .testTag("rematch_toss_winner_$key"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) scoreColors.limeAccent else scoreColors.surfaceBorder
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Elected to",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("BAT" to "Bat first", "BOWL" to "Bowl first").forEach { (dec, label) ->
                        val selected = selectedDecision == dec
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedDecision = dec }
                                .testTag("rematch_toss_decision_$dec"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) scoreColors.limeAccent else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) scoreColors.limeAccent else scoreColors.surfaceBorder
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) scoreColors.onLimeAccent else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                if (battingFirstName != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scoreColors.amberContainer,
                        border = BorderStroke(1.dp, scoreColors.amberAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$battingFirstName will bat first",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val winner = selectedWinner ?: return@Button
                    val decision = selectedDecision ?: return@Button
                    onConfirm(winner, decision)
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag("confirm_rematch_toss_button")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_rematch_toss_button")
            ) {
                Text("Cancel")
            }
        }
    )
}



