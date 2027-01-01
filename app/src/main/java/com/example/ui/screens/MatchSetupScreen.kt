package com.example.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import android.widget.Toast
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.playBorder
import com.example.ui.theme.playPressable
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.SavedTeamEntity
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.TurfBackButton
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.viewmodel.MatchSetupState
import com.example.ui.viewmodel.SetupViewModel
import com.example.ui.viewmodel.captainFirst

@Composable
fun MatchSetupScreen(
    state: MatchSetupState,
    savedProfiles: List<PlayerProfileEntity>,
    savedTeams: List<SavedTeamEntity>,
    viewModel: SetupViewModel,
    onBack: () -> Unit,
    onMatchCreated: (Long) -> Unit,
    fromText: Boolean = false // starts with a pasted teams message
) {
    val scoreColors = LocalTurfScoreColors.current
    val currentTheme = LocalAppThemeMode.current
    val context = LocalContext.current
    var step by rememberSaveable { mutableIntStateOf(0) } // 0 = Page 9 Rules, 1 = Page 10 Squads, Toss & Openers

    val textTeams by viewModel.textTeams.collectAsStateWithLifecycle()
    var checkingText by rememberSaveable { mutableStateOf(fromText) }
    if (fromText && (checkingText || textTeams == null)) {
        MatchTextScreen(viewModel, onBack = onBack, onNext = { checkingText = false; step = 0 })
        return
    }
    val leave: () -> Unit = { if (fromText) checkingText = true else onBack() }

    BackHandler(enabled = step > 0 || fromText) { if (step > 0) step = 0 else leave() }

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
            // Top bar with 3-pill step progress indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TurfBackButton(
                    onClick = { if (step > 0) step = 0 else leave() },
                    modifier = Modifier.testTag("setup_back_button")
                )

                // 3 horizontal step pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activePillCount = if (step == 0) 1 else 3
                    repeat(3) { idx ->
                        val filled = idx < activePillCount
                        Box(
                            modifier = Modifier
                                .width(if (idx == (if (step == 0) 0 else 2)) 28.dp else 18.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (filled) scoreColors.limeAccent
                                    else scoreColors.surfaceBorder
                                )
                        )
                    }
                }

                Spacer(Modifier.size(44.dp))
            }

            if (step == 0) {
                // PAGE 9 — STEP 1: SET THE RULES
                SetupRulesStep(
                    state = state,
                    viewModel = viewModel,
                    currentTheme = currentTheme,
                    onNext = { step = 1 },
                    modifier = Modifier.weight(1f)
                )
            } else {
                // PAGE 10 — SQUADS, TOSS & OPENERS
                SetupSquadsAndTossStep(
                    state = state,
                    savedProfiles = savedProfiles,
                    savedTeams = savedTeams,
                    viewModel = viewModel,
                    onStartMatch = { viewModel.startMatch(onMatchCreated = onMatchCreated) },
                    onScheduleMatch = {
                        viewModel.startMatch(schedule = true) {
                            Toast.makeText(context, "Match scheduled. Find it under Upcoming on Home.", Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SetupRulesStep(
    state: MatchSetupState,
    viewModel: SetupViewModel,
    currentTheme: AppThemeMode,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    var showAdvanced by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "STEP 1 OF 2",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = scoreColors.limeAccent
                )
                Text(
                    text = "Set the rules",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Segmented Toggle: Box cricket | Normal
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Box Cricket" to "Box cricket", "Normal" to "Normal").forEach { (key, label) ->
                        val selected = state.matchType == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) scoreColors.limeAccent else Color.Transparent)
                                .clickable { viewModel.updateMatchType(key) }
                                .padding(vertical = 12.dp)
                                .testTag("setup_type_${key.lowercase().replace(" ", "_")}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) scoreColors.onLimeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2-Column Stepper Cards: Overs | Players a side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NumericStepperCard(
                    title = "Overs",
                    value = state.totalOvers.toString(),
                    onDecrement = { viewModel.stepOvers(-1) },
                    onIncrement = { viewModel.stepOvers(1) },
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("setup_overs_stepper")
                )
                NumericStepperCard(
                    title = "Players a side",
                    value = state.playersPerTeam.toString(),
                    onDecrement = { viewModel.stepPlayers(-1) },
                    onIncrement = { viewModel.stepPlayers(1) },
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("setup_players_stepper")
                )
            }

            // Amber-bordered Master Over Card
            val masterEnabled = state.masterOversCount > 0
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(
                    width = if (masterEnabled) 1.3.dp else 1.dp,
                    color = if (masterEnabled) scoreColors.amberAccent.copy(alpha = 0.7f) else scoreColors.surfaceBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(scoreColors.amberContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = scoreColors.amberAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Master over",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Multiply runs, deduct wickets",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = masterEnabled,
                            onCheckedChange = viewModel::toggleMasterOverEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF1A1100),
                                checkedTrackColor = scoreColors.amberAccent
                            ),
                            modifier = Modifier.testTag("setup_master_over_switch")
                        )
                    }

                    AnimatedVisibility(visible = masterEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Run multiplier",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = scoreColors.amberAccent
                                ) {
                                    Text(
                                        text = "2× RUNS",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF1A1100),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Master overs / inn",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(1, 2).forEach { count ->
                                        val selected = state.masterOversCount == count
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { viewModel.updateMasterOversInput(count.toString()) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) scoreColors.amberContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) scoreColors.amberAccent else scoreColors.surfaceBorder
                                            )
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (selected) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = state.masterOverWicketDeductionInput,
                                onValueChange = viewModel::updateMasterOverWicketDeductionInput,
                                label = { Text("Master over wicket deduction (runs)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Wicket Penalty Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wicket penalty",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Deduct runs per dismissal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmallRoundStepperButton(icon = Icons.Default.Remove, contentDescription = "More penalty", onClick = { viewModel.stepWicketPenalty(-1) })
                        Text(
                            text = if (state.wicketPenaltyRuns == 0) "0" else "${state.wicketPenaltyRuns}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp
                            ),
                            color = if (state.wicketPenaltyRuns < 0) scoreColors.coralAccent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(34.dp),
                            textAlign = TextAlign.Center
                        )
                        SmallRoundStepperButton(icon = Icons.Default.Add, contentDescription = "Less penalty", onClick = { viewModel.stepWicketPenalty(1) })
                    }
                }
            }

            // Expandable More Box Rules & Venue
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvanced = !showAdvanced }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "More box rules & venue",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle advanced rules",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showAdvanced) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SetupRuleToggle("Last man standing", state.lastManStanding, viewModel::toggleLastManStanding)
                            SetupRuleToggle("Allow retired out", state.allowRetire, viewModel::toggleAllowRetire)
                            SetupRuleToggle("Reball on wide", state.reballOnWide, viewModel::toggleReballOnWide)
                            SetupRuleToggle("Reball on no ball", state.reballOnNoBall, viewModel::toggleReballOnNoBall)
                            OutlinedTextField(
                                value = state.venue,
                                onValueChange = viewModel::updateVenue,
                                label = { Text("Turf / Venue name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // Fixed Bottom Ivory Match Summary Dock (Page 9)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(24.dp),
            color = scoreColors.heroDockBg,
            border = playBorder(null),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "MATCH SUMMARY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 10.sp
                        ),
                        color = scoreColors.heroDockMuted
                    )
                    val summaryLine = buildString {
                        append("${state.totalOvers} ov · ${state.playersPerTeam} a side")
                        if (state.masterOversCount > 0) append(" · ${state.masterOverRunMultiplier}× master")
                        if (state.wicketPenaltyRuns < 0) append(" · ${state.wicketPenaltyRuns} wkt")
                    }
                    Text(
                        text = summaryLine,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = scoreColors.heroDockOnBg
                    )
                }

                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (currentTheme) {
                            AppThemeMode.NIGHT_STADIUM -> Color(0xFF0E1612)
                            AppThemeMode.PRO -> scoreColors.limeAccent
                            else -> MaterialTheme.colorScheme.surface
                        },
                        contentColor = if (currentTheme == AppThemeMode.PRO) scoreColors.onLimeAccent else scoreColors.limeAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("setup_next_button")
                ) {
                    Text(
                        text = "Next: squads & toss",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun NumericStepperCard(
    title: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallRoundStepperButton(icon = Icons.Default.Remove, contentDescription = "Decrease $title", onClick = onDecrement)
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.sp
                    ),
                    color = valueColor
                )
                SmallRoundStepperButton(icon = Icons.Default.Add, contentDescription = "Increase $title", onClick = onIncrement)
            }
        }
    }
}

@Composable
private fun SmallRoundStepperButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SetupRuleToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// =========================================================================
// PAGE 10 — STEP 2: SQUADS, TOSS & OPENERS
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetupSquadsAndTossStep(
    state: MatchSetupState,
    savedProfiles: List<PlayerProfileEntity>,
    savedTeams: List<SavedTeamEntity>,
    viewModel: SetupViewModel,
    onStartMatch: () -> Unit,
    onScheduleMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    var editingTeamA by remember { mutableStateOf(true) }
    var renameTeamTarget by remember { mutableStateOf<Boolean?>(null) } // true=A, false=B
    var pickTeamTarget by remember { mutableStateOf<Boolean?>(null) } // true=A, false=B
    var editPlayerSlot by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    var showAddPlayerDialog by remember { mutableStateOf(false) }
    var showAutoPick by remember { mutableStateOf(false) }
    var checkBefore by remember { mutableStateOf<(() -> Unit)?>(null) } // what to do after "Start anyway"
    val warnings = remember(state) { viewModel.teamWarnings(state) }
    val problem = remember(state) { viewModel.teamProblem(state) }
    val context = LocalContext.current
    fun begin(go: () -> Unit) {
        if (problem != null) Toast.makeText(context, problem, Toast.LENGTH_LONG).show()
        else if (warnings.isEmpty()) go()
        else checkBefore = go
    }

    val activeTeamName = if (editingTeamA) state.teamALabel else state.teamBLabel
    val activeRoster = if (editingTeamA) state.teamAPlayers else state.teamBPlayers
    val activeAccent = if (editingTeamA) scoreColors.limeAccent else scoreColors.skyAccent
    val profilesByName = remember(savedProfiles) { savedProfiles.associateBy { it.name.trim().lowercase() } }

    checkBefore?.let { go ->
        AlertDialog(
            onDismissRequest = { checkBefore = null },
            title = { Text("Check the teams") },
            text = { Text(warnings.joinToString(" ")) },
            confirmButton = {
                Button(onClick = {
                    checkBefore = null
                    go()
                }) { Text("Start anyway", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { checkBefore = null }) { Text("Cancel") } }
        )
    }

    if (showAutoPick) {
        AutoPickTeamsDialog(
            profiles = savedProfiles,
            viewModel = viewModel,
            onDismiss = { showAutoPick = false }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // VS Header Card (Tap side to edit squad, tap edit icon to rename, Select team to load a saved one)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        TeamSelectorPill(
                            name = state.teamALabel,
                            accent = scoreColors.limeAccent,
                            selected = editingTeamA,
                            onSelect = { editingTeamA = true },
                            onEdit = { renameTeamTarget = true }
                        )
                        OutlinedButton(
                            onClick = { pickTeamTarget = true },
                            modifier = Modifier.fillMaxWidth().testTag("setup_select_team_a"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Select team", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(Modifier.weight(1f)) {
                        TeamSelectorPill(
                            name = state.teamBLabel,
                            accent = scoreColors.skyAccent,
                            selected = !editingTeamA,
                            onSelect = { editingTeamA = false },
                            onEdit = { renameTeamTarget = false }
                        )
                        OutlinedButton(
                            onClick = { pickTeamTarget = false },
                            modifier = Modifier.fillMaxWidth().testTag("setup_select_team_b"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Select team", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            if (savedProfiles.size >= 4) {
                OutlinedButton(
                    onClick = { showAutoPick = true },
                    modifier = Modifier.fillMaxWidth().testTag("setup_auto_pick_teams"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(com.example.ui.theme.plainInPro("⚖  Auto pick fair teams"), fontWeight = FontWeight.Bold)
                }
            }

            // Squad Header + Add Player
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "$activeTeamName squad",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${activeRoster.size} of ${state.playersPerTeam} players · tap to change",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showAddPlayerDialog = true }
                        .testTag("setup_add_player_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = scoreColors.turfContainer,
                    border = BorderStroke(1.dp, scoreColors.limeAccent.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = scoreColors.limeAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Add player",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = scoreColors.limeAccent
                        )
                    }
                }
            }

            // 2-Column Squad Grid (Page 10)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activeRoster.chunked(2).forEachIndexed { rowIdx, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEachIndexed { colIdx, playerName ->
                            val slotIdx = rowIdx * 2 + colIdx
                            val prof = profilesByName[playerName.trim().lowercase()]
                            val roleLabel = when {
                                slotIdx == 0 -> "CAPTAIN"
                                prof != null -> prof.bowlingStyle.takeIf { it != "None / Batter" } ?: "Batter"
                                else -> "Player ${slotIdx + 1}"
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { editPlayerSlot = editingTeamA to slotIdx },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    PlayerAvatarBadge(
                                        name = playerName,
                                        accentColor = activeAccent,
                                        size = 32.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playerName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = roleLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (slotIdx == 0) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (slotIdx == 0) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Coin Toss Card (Page 10 3D Golden Sphere Coin)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 3D Golden Toss Coin
                        val coinFace = if (state.lastCoinFlipLabel?.startsWith("TAILS") == true) "T" else "H"
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFFFFE57F), Color(0xFFFFB63B), Color(0xFFB36B00))
                                    )
                                )
                                .clickable { viewModel.flipCoin() }
                                .testTag("flip_coin_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = coinFace,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 28.sp
                                ),
                                color = Color(0xFF2B1900)
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Toss won by",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = state.lastCoinFlipLabel ?: "Tap coin to flip or pick below",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = scoreColors.amberAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("A" to state.teamALabel, "B" to state.teamBLabel).forEach { (key, name) ->
                            val selected = state.tossWinner == key
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.updateToss(winner = key) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (selected) 1.4.dp else 1.dp,
                                    if (selected) scoreColors.limeAccent else scoreColors.surfaceBorder
                                )
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("BAT" to "Bat first", "BOWL" to "Bowl first").forEach { (dec, label) ->
                            val selected = state.tossDecision == dec
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.updateToss(decision = dec) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) scoreColors.limeAccent else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, if (selected) scoreColors.limeAccent else scoreColors.surfaceBorder)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) scoreColors.onLimeAccent else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Note: Opening batters & opening bowler are chosen explicitly right before 1st innings starts.
            Spacer(Modifier.height(10.dp))
        }

        // Fixed Bottom Bright Lime "Play ball →" CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (problem != null || warnings.isNotEmpty()) {
                Text(
                    text = problem ?: (warnings.joinToString(" ") + " You can still start."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("setup_team_warning")
                )
            }
            OutlinedButton(
                onClick = { begin(onScheduleMatch) },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("setup_schedule_match_button")
            ) {
                Text("Schedule for later · toss when it starts", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { begin(onStartMatch) },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("setup_start_match_button")
            ) {
                Text(
                    text = "Play ball",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }

    pickTeamTarget?.let { isA ->
        SelectTeamDialog(
            teams = savedTeams,
            otherTeamName = if (isA) state.teamBName else state.teamAName,
            maxPlayers = state.playersPerTeam,
            onPick = { team, playing ->
                viewModel.importSavedTeam(isA, team, playing)
                editingTeamA = isA
                pickTeamTarget = null
            },
            onDismiss = { pickTeamTarget = null }
        )
    }

    // Rename Team Dialog
    renameTeamTarget?.let { isA ->
        var teamNameText by remember(isA) { mutableStateOf(if (isA) state.teamAName else state.teamBName) }
        AlertDialog(
            onDismissRequest = { renameTeamTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (isA) "Edit Team A" else "Edit Team B") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = teamNameText,
                        onValueChange = { teamNameText = it },
                        label = { Text("Team name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isA) viewModel.updateTeamAName(teamNameText) else viewModel.updateTeamBName(teamNameText)
                        renameTeamTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = scoreColors.limeAccent, contentColor = scoreColors.onLimeAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { renameTeamTarget = null }) { Text("Cancel") } }
        )
    }

    // Rename Player Slot Dialog
    editPlayerSlot?.let { (isA, idx) ->
        val currentName = (if (isA) state.teamAPlayers else state.teamBPlayers).getOrElse(idx) { "" }
        var editedName by remember(isA, idx) { mutableStateOf(currentName) }
        AlertDialog(
            onDismissRequest = { editPlayerSlot = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit Player #${idx + 1}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Player name") },
                        supportingText = { Text("Leave it empty to remove this player") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (savedProfiles.isNotEmpty()) {
                        Text("Quick pick saved player:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            savedProfiles.take(10).forEach { prof ->
                                FilterChip(
                                    selected = editedName.equals(prof.name, ignoreCase = true),
                                    onClick = { editedName = prof.name },
                                    label = { Text(prof.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isA) viewModel.updateTeamAPlayer(idx, editedName) else viewModel.updateTeamBPlayer(idx, editedName)
                        editPlayerSlot = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = scoreColors.limeAccent, contentColor = scoreColors.onLimeAccent)
                ) {
                    Text("Update", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { editPlayerSlot = null }) { Text("Cancel") } }
        )
    }

    // Add Player to Active Team Dialog
    if (showAddPlayerDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPlayerDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add to $activeTeamName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Player name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (savedProfiles.isNotEmpty()) {
                        Text("Or tap a saved profile:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            savedProfiles.forEach { prof ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        viewModel.assignProfileToTeam(editingTeamA, prof)
                                        showAddPlayerDialog = false
                                    },
                                    label = { Text(prof.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addPlayerToTeam(editingTeamA, newName)
                        showAddPlayerDialog = false
                    },
                    enabled = newName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = scoreColors.limeAccent, contentColor = scoreColors.onLimeAccent)
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showAddPlayerDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TeamSelectorPill(
    name: String,
    accent: Color,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else scoreColors.surfaceBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerAvatarBadge(name = name, accentColor = accent, size = 30.dp)
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit $name",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onEdit)
            )
        }
    }
}


/** Pick a saved team; if its squad is bigger than the match allows, tick who is playing today. */
@Composable
private fun SelectTeamDialog(
    teams: List<SavedTeamEntity>,
    otherTeamName: String,
    maxPlayers: Int,
    onPick: (SavedTeamEntity, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var bigTeam by remember { mutableStateOf<SavedTeamEntity?>(null) }
    val playing = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val team = bigTeam

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (team == null) "Select team" else "Who's playing for ${team.name}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (team != null) {
                    Text("${playing.size} of $maxPlayers selected. Fewer is fine too.", style = MaterialTheme.typography.bodySmall, color = muted)
                } else if (teams.isEmpty()) {
                    Text("No saved teams yet. Open Players, tap Teams and create one.", color = muted)
                }
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    if (team == null) {
                        items(teams) { saved ->
                            val squad = captainFirst(saved)
                            val taken = saved.name.trim().equals(otherTeamName.trim(), ignoreCase = true)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !taken) {
                                        if (squad.size > maxPlayers) {
                                            playing.clear()
                                            playing.addAll(squad.take(maxPlayers))
                                            bigTeam = saved
                                        } else onPick(saved, squad)
                                    }
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    saved.name,
                                    fontWeight = FontWeight.Bold,
                                    color = if (taken) muted else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (taken) "Already the other team" else if (squad.size == 1) "1 player" else "${squad.size} players",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = muted
                                )
                            }
                        }
                    } else {
                        items(captainFirst(team)) { name ->
                            val checked = name in playing
                            val canTap = checked || playing.size < maxPlayers
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = canTap) { if (checked) playing.remove(name) else playing.add(name) }
                                    .heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = null, enabled = canTap)
                                Text(
                                    name,
                                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                                    color = if (canTap) MaterialTheme.colorScheme.onSurface else muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (team != null) {
                Button(
                    enabled = playing.size >= 2,
                    onClick = { onPick(team, captainFirst(team).filter { it in playing }) },
                    modifier = Modifier.testTag("setup_use_team")
                ) { Text("Use ${playing.size} players", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (team != null) bigTeam = null else onDismiss() }) { Text(if (team != null) "Back" else "Cancel") }
        }
    )
}

/** Tick who's playing today; the app splits them into two teams of equal strength from career stats. */
@Composable
private fun AutoPickTeamsDialog(
    profiles: List<PlayerProfileEntity>,
    viewModel: SetupViewModel,
    onDismiss: () -> Unit
) {
    val stats by viewModel.careerStats.collectAsStateWithLifecycle()
    val byName = remember(stats) { stats.associateBy { it.profile.name.trim().lowercase() } }
    val selected = remember { androidx.compose.runtime.mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Who's playing today?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Teams are balanced using each player's runs, strike rate and wickets. New players count as average.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = {
                    if (selected.size == profiles.size) selected.clear()
                    else { selected.clear(); selected.addAll(profiles.map { it.name }) }
                }) { Text(if (selected.size == profiles.size) "Clear all" else "Select all") }
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(profiles.size) { i ->
                        val p = profiles[i]
                        val checked = p.name in selected
                        val r = com.example.data.engine.FairTeams.rating(byName[p.name.trim().lowercase()])
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { if (checked) selected.remove(p.name) else selected.add(p.name) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = null)
                            Text(p.name, modifier = Modifier.weight(1f).padding(start = 8.dp))
                            Text(
                                if (r == null) "new" else String.format(java.util.Locale.US, "%.0f", r),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (selected.size % 2 == 1) {
                    Text(
                        "Odd number: one team has one player more.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selected.size >= 4,
                onClick = { viewModel.autoSplit(selected.toList()); onDismiss() },
                modifier = Modifier.testTag("auto_pick_split")
            ) { Text("Split ${selected.size} players", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
