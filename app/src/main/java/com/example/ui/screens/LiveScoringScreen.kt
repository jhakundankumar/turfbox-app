package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import com.example.ui.theme.playBorder
import com.example.ui.theme.playContentOn
import com.example.ui.theme.playKeyFill
import com.example.ui.theme.playPressable
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlertDialog
import androidx.compose.material3.FilterChip
import com.example.data.live.HostBroadcastState
import com.example.data.live.WifiDirectPermissionHelper
import com.example.data.model.ExtraType
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.data.model.WicketType
import com.example.data.transfer.MatchTransferCodec
import com.example.ui.components.BallEventPill
import com.example.ui.components.CelebrationEvent
import com.example.ui.components.CelebrationPopupOverlay
import com.example.ui.components.FinalOverScoringScreen
import com.example.ui.components.MasterOverIntroOverlay
import com.example.ui.components.MasterOverScoringScreen
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.TurfBackButton
import com.example.ui.components.TurfLogoBadge
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfAppPrefs
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.ThemePickerDialog
import com.example.ui.theme.isPro
import com.example.ui.viewmodel.ScoringUiState
import com.example.ui.viewmodel.ScoringViewModel
import java.util.Locale

@Composable
fun LiveScoringScreen(
    uiState: ScoringUiState,
    viewModel: ScoringViewModel,
    currentTheme: AppThemeMode,
    broadcastState: HostBroadcastState = HostBroadcastState(),
    onToggleMakeLive: () -> Unit = {},
    onWifiDirectPermissionGranted: () -> Unit = {},
    onClearViewerReports: () -> Unit = {},
    onSelectTheme: (AppThemeMode) -> Unit,
    onBack: () -> Unit,
    onOpenFullScorecard: (Long) -> Unit,
    onTransferMatch: (Long) -> Unit,
    onRematchCreated: (Long) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val appPrefs = LocalTurfAppPrefs.current
    val scoreColors = LocalTurfScoreColors.current

    val p2pHostPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            onWifiDirectPermissionGranted()
        }
    }

    fun handleMakeLiveClick(currentlyLive: Boolean) {
        onToggleMakeLive()
        if (!currentlyLive &&
            WifiDirectPermissionHelper.isHardwareSupported(context) &&
            !WifiDirectPermissionHelper.hasPermissions(context)
        ) {
            p2pHostPermissionLauncher.launch(WifiDirectPermissionHelper.requiredPermissions())
        }
    }

    val feedback = com.example.ui.feedback.rememberScoringFeedback()
    fun triggerHaptic() {
        feedback.tap(appPrefs)
    }

    var showWicketDialog by remember { mutableStateOf(false) }
    var extraDialogType by remember { mutableStateOf<ExtraType?>(null) }
    var showBowlerPicker by remember { mutableStateOf(false) }
    var changeBatterInitialIsStriker by remember { mutableStateOf<Boolean?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showMasterRulesDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showDeleteMatchDialog by remember { mutableStateOf(false) }
    var showChangeOversDialog by remember { mutableStateOf(false) }
    var showAddPlayerDialog by remember { mutableStateOf(false) }
    var showAddBatterToCreaseDialog by remember { mutableStateOf(false) }
    var showChangeCaptainDialog by remember { mutableStateOf(false) }
    var showLiveQrDialog by remember { mutableStateOf(false) }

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
                    Text("Match not found", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = onBack) { Text("Back to Arena") }
                }
            }
            return
        }
        is ScoringUiState.Ready -> {
            val snapshot = uiState.snapshot
            val active = snapshot.activeInnings
            val isThisMatchLive = broadcastState.isLive && broadcastState.matchId == snapshot.match.id

            val phoneSync = remember(context) { com.example.data.sync.PhoneSync.get(context) }
            val syncUi by phoneSync.ui.collectAsState()
            DisposableEffect(phoneSync) {
                phoneSync.matchOpen = true
                onDispose { phoneSync.matchOpen = false }
            }
            if (syncUi.isScoredElsewhere(snapshot.match)) {
                ScoredElsewhereScreen(
                    snapshot = snapshot,
                    sync = phoneSync,
                    ui = syncUi,
                    onOpenScorecard = { onOpenFullScorecard(snapshot.match.id) },
                    onBack = onBack
                )
                return
            }

            // One hook for every new ball (from any keypad or dialog): big-moment buzz, tone, voice.
            // Undo lowers the latest id, so it never announces.
            val latestBall = remember(snapshot) {
                (com.example.data.live.Commentary.balls(snapshot.innings1) +
                    (snapshot.innings2?.let { com.example.data.live.Commentary.balls(it) } ?: emptyList()))
                    .maxByOrNull { it.id }
            }
            var lastAnnouncedBallId by remember(snapshot.match.id) { mutableStateOf(latestBall?.id ?: -1L) }
            var pendingZoneBall by remember(snapshot.match.id) { mutableStateOf<com.example.data.local.BallEntity?>(null) }
            LaunchedEffect(latestBall?.id) {
                val ball = latestBall ?: return@LaunchedEffect
                if (ball.id > lastAnnouncedBallId) {
                    val inn = if (ball.inningsNumber == 2 && snapshot.innings2 != null) snapshot.innings2 else snapshot.innings1
                    feedback.onBall(ball, inn, appPrefs)
                    if (appPrefs.wagonWheelEnabled && com.example.ui.components.WagonZones.wantsZone(ball)) pendingZoneBall = ball
                }
                lastAnnouncedBallId = ball.id
            }

            pendingZoneBall?.let { ball ->
                com.example.ui.components.WagonWheelPickerDialog(
                    runs = ball.runsScored,
                    onPick = { zone -> viewModel.setShotZone(ball.id, zone); pendingZoneBall = null },
                    onSkip = { pendingZoneBall = null }
                )
            }

            // Keep screen awake while broadcasting live over local Wi-Fi/hotspot
            DisposableEffect(view, isThisMatchLive) {
                if (isThisMatchLive) {
                    view.keepScreenOn = true
                }
                onDispose {
                    view.keepScreenOn = false
                }
            }

            var previousSnapshot by remember(snapshot.match.id) { mutableStateOf<MatchSnapshot?>(null) }
            val celebrationQueue = remember(snapshot.match.id) { mutableStateListOf<CelebrationEvent>() }

            LaunchedEffect(snapshot.allBallsCount, snapshot.isMatchOver) {
                val prev = previousSnapshot
                if (prev == null) {
                    previousSnapshot = snapshot
                    return@LaunchedEffect
                }
                // Never trigger celebrations on Undo; clear any active popup cleanly.
                if (snapshot.allBallsCount < prev.allBallsCount) {
                    celebrationQueue.clear()
                    previousSnapshot = snapshot
                    return@LaunchedEffect
                }

                val newEvents = buildCelebrationEvents(prev = prev, curr = snapshot)
                if (newEvents.isNotEmpty()) {
                    celebrationQueue.addAll(newEvents)
                }
                previousSnapshot = snapshot
            }

            val shareColors = com.example.ui.share.scorecardImageColors()
            fun shareMatchResult() {
                com.example.ui.share.ScorecardImage.share(context, snapshot, shareColors, buildShareText(snapshot))
            }

            var preferStandardInFinalOver by remember(snapshot.match.id) { mutableStateOf(false) }
            var manualChaseDramaMode by remember(snapshot.match.id) { mutableStateOf(false) }
            var showStartSecondInningsDialog by remember(snapshot.match.id) { mutableStateOf(false) }

            LaunchedEffect(snapshot.isInningsBreak) {
                if (!snapshot.isInningsBreak) {
                    showStartSecondInningsDialog = false
                }
            }

            val isChaseInnings = snapshot.innings2 != null &&
                snapshot.target != null &&
                !snapshot.isMatchOver &&
                !snapshot.isInningsBreak
            val isTrueFinalOver = isChaseInnings && active.completedOvers >= (active.totalOversLimit - 1)

            LaunchedEffect(isTrueFinalOver) {
                if (!isTrueFinalOver) {
                    preferStandardInFinalOver = false
                }
            }

            val isMasterAllowed = snapshot.match.masterOversPerInnings > 0
            val masterRemaining = (snapshot.match.masterOversPerInnings - active.masterOversUsed).coerceAtLeast(0)
            val masterActiveNow = snapshot.match.masterOverActiveInCurrentOver || active.currentOverHasMasterBall

            val showMasterOverView = masterActiveNow &&
                !snapshot.isMatchOver &&
                !snapshot.isInningsBreak &&
                !active.needsOpeningSelection &&
                !active.needsNewBowler

            var showMasterOverIntro by remember(snapshot.match.id, active.inningsNumber, active.completedOvers) {
                mutableStateOf(false)
            }
            var previousMasterActive by remember(snapshot.match.id, active.inningsNumber, active.completedOvers) {
                mutableStateOf(masterActiveNow)
            }

            LaunchedEffect(masterActiveNow, showMasterOverView) {
                if (masterActiveNow && !previousMasterActive && showMasterOverView) {
                    showMasterOverIntro = true
                } else if (!masterActiveNow || !showMasterOverView) {
                    showMasterOverIntro = false
                }
                previousMasterActive = masterActiveNow
            }

            val showFinalOverView = isChaseInnings &&
                !active.needsOpeningSelection &&
                !active.needsNewBowler &&
                ((isTrueFinalOver && !preferStandardInFinalOver) || manualChaseDramaMode)

            var showEditBall by remember(snapshot.match.id) { mutableStateOf(false) }
            var showRematchTossDialog by remember(snapshot.match.id) { mutableStateOf(false) }
            var scheduledTossDone by remember(snapshot.match.id) { mutableStateOf(false) }
            val openEditBall = remember(snapshot.match.id) { { showEditBall = true } }
            var showShareScoring by remember(snapshot.match.id) { mutableStateOf(false) }
            val openShareScoring = remember(snapshot.match.id) { { showShareScoring = true } }
            if (showShareScoring) {
                ShareScoringDialog(
                    matchKey = com.example.data.sync.SyncCodec.matchKey(snapshot.match),
                    title = "${snapshot.match.teamAName} vs ${snapshot.match.teamBName}",
                    onDismiss = { showShareScoring = false }
                )
            }
            androidx.compose.runtime.CompositionLocalProvider(
                LocalOnEditBall provides openEditBall,
                LocalOnShareScoring provides openShareScoring
            ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (snapshot.isMatchOver) {
                    // Page 8 — Full Time Victory Summary
                    MatchFullTimeScreen(
                        snapshot = snapshot,
                        onBack = onBack,
                        onShare = { shareMatchResult() },
                        onOpenFullScorecard = { onOpenFullScorecard(snapshot.match.id) },
                        onRematch = { showRematchTossDialog = true },
                        onUndoLastBall = {
                            triggerHaptic()
                            viewModel.undoLastBall()
                        }
                    )
                } else {
                    val isDaylight = currentTheme == AppThemeMode.DAYLIGHT_TURF

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (showMasterOverView) {
                            MasterOverScoringScreen(
                                snapshot = snapshot,
                                active = active,
                                isLive = isThisMatchLive,
                                viewerCount = if (isThisMatchLive) broadcastState.viewerCount else 0,
                                broadcastError = broadcastState.errorMessage,
                                canUndo = snapshot.allBallsCount > 0,
                                enabled = !snapshot.isInningsBreak && !active.needsOpeningSelection && !active.needsNewBowler,
                                showOverflowMenu = showOverflowMenu,
                                onToggleOverflow = { showOverflowMenu = it },
                                overflowMenuContent = {
                                    ScoringOverflowDropdown(
                                        expanded = showOverflowMenu,
                                        onDismiss = { showOverflowMenu = false },
                                        onOpenInsights = { onOpenFullScorecard(snapshot.match.id) },
                                        onExtraBye = { extraDialogType = ExtraType.BYE },
                                        onExtraLegBye = { extraDialogType = ExtraType.LEG_BYE },
                                        onShowMasterRules = { showMasterRulesDialog = true },
                                        onEndOver = {
                                            triggerHaptic()
                                            viewModel.advanceOverManually()
                                        },
                                        onShowThemePicker = { showThemeDialog = true },
                                        onDeclare = { viewModel.declareInnings() },
                                        onChangeBatter = { changeBatterInitialIsStriker = true },
                                        onChangeOvers = { showChangeOversDialog = true },
                                        onAddPlayer = { showAddPlayerDialog = true },
                                        onChangeCaptain = { showChangeCaptainDialog = true },
                                        onDeleteMatch = { showDeleteMatchDialog = true },
                                        onTransferMatch = { onTransferMatch(snapshot.match.id) }
                                    )
                                },
                                onBack = onBack,
                                onCancelMaster = {
                                    triggerHaptic()
                                    viewModel.toggleMasterOver()
                                },
                                onShowLiveQr = {
                                    triggerHaptic()
                                    showLiveQrDialog = true
                                },
                                onToggleMakeLive = {
                                    triggerHaptic()
                                    handleMakeLiveClick(isThisMatchLive)
                                },
                                p2pActive = isThisMatchLive && broadcastState.p2pActive,
                                onSwapStrike = {
                                    triggerHaptic()
                                    viewModel.swapStrike()
                                },
                                onChangeBatter = {
                                    triggerHaptic()
                                    changeBatterInitialIsStriker = true
                                },
                                onChangeBowler = { showBowlerPicker = true },
                                onRun = { r ->
                                    triggerHaptic()
                                    viewModel.recordRuns(r)
                                },
                                onWide = { extraDialogType = ExtraType.WIDE },
                                onNoBall = { extraDialogType = ExtraType.NO_BALL },
                                onWicket = { showWicketDialog = true },
                                onUndo = {
                                    triggerHaptic()
                                    viewModel.undoLastBall()
                                }
                            )
                        } else if (showFinalOverView) {
                            FinalOverScoringScreen(
                                snapshot = snapshot,
                                active = active,
                                isTrueFinalOver = isTrueFinalOver,
                                isMasterAllowed = isMasterAllowed,
                                masterActiveNow = masterActiveNow,
                                masterRemaining = masterRemaining,
                                canUndo = snapshot.allBallsCount > 0,
                                enabled = !snapshot.isInningsBreak && !active.needsOpeningSelection && !active.needsNewBowler,
                                onBack = onBack,
                                onUndo = {
                                    triggerHaptic()
                                    viewModel.undoLastBall()
                                },
                                onSwitchToStandardView = {
                                    manualChaseDramaMode = false
                                    if (isTrueFinalOver) {
                                        preferStandardInFinalOver = true
                                    }
                                },
                                onSwapStrike = {
                                    triggerHaptic()
                                    viewModel.swapStrike()
                                },
                                onChangeBatter = {
                                    triggerHaptic()
                                    changeBatterInitialIsStriker = true
                                },
                                onChangeBowler = { showBowlerPicker = true },
                                onToggleMaster = {
                                    triggerHaptic()
                                    viewModel.toggleMasterOver()
                                },
                                onRun = { r ->
                                    triggerHaptic()
                                    viewModel.recordRuns(r)
                                },
                                onWide = { extraDialogType = ExtraType.WIDE },
                                onNoBall = { extraDialogType = ExtraType.NO_BALL },
                                onWicket = { showWicketDialog = true }
                            )
                        } else {
                            BoxWithConstraints(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val isCompactHeight = maxHeight < 680.dp
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 620.dp)
                                ) {
                    // Header + Scoreboard Area
                    if (isPro()) {
                        ProScoringTopBar(
                            snapshot = snapshot,
                            broadcastState = broadcastState,
                            isLive = isThisMatchLive,
                            onBack = onBack,
                            onGoLive = {
                                triggerHaptic()
                                handleMakeLiveClick(isThisMatchLive)
                            },
                            onShowLive = {
                                triggerHaptic()
                                showLiveQrDialog = true
                            },
                            onOpenScorecard = { onOpenFullScorecard(snapshot.match.id) },
                            onOpenMenu = { showOverflowMenu = true }
                        ) {
                            ScoringOverflowDropdown(
                                expanded = showOverflowMenu,
                                onDismiss = { showOverflowMenu = false },
                                onOpenInsights = { onOpenFullScorecard(snapshot.match.id) },
                                onShowThemePicker = { showThemeDialog = true },
                                onShowMasterRules = { showMasterRulesDialog = true },
                                onExtraBye = { extraDialogType = ExtraType.BYE },
                                onExtraLegBye = { extraDialogType = ExtraType.LEG_BYE },
                                onEndOver = {
                                    triggerHaptic()
                                    viewModel.advanceOverManually()
                                },
                                onDeclare = { viewModel.declareInnings() },
                                onChangeBatter = { changeBatterInitialIsStriker = true },
                                onChangeOvers = { showChangeOversDialog = true },
                                onAddPlayer = { showAddPlayerDialog = true },
                                onChangeCaptain = { showChangeCaptainDialog = true },
                                onDeleteMatch = { showDeleteMatchDialog = true },
                                onTransferMatch = { onTransferMatch(snapshot.match.id) }
                            )
                        }
                    } else if (isDaylight) {
                        DaylightTurfHeaderBanner(
                            snapshot = snapshot,
                            active = active,
                            onBack = onBack,
                            onToggleTheme = {
                                onSelectTheme(
                                    if (currentTheme == AppThemeMode.DAYLIGHT_TURF) AppThemeMode.NIGHT_STADIUM
                                    else AppThemeMode.DAYLIGHT_TURF
                                )
                            },
                            onTransferMatch = { onTransferMatch(snapshot.match.id) },
                            onOpenInsights = { onOpenFullScorecard(snapshot.match.id) },
                            showOverflowMenu = showOverflowMenu,
                            onToggleOverflow = { showOverflowMenu = it },
                            onShowMasterRules = { showMasterRulesDialog = true },
                            onShowThemePicker = { showThemeDialog = true },
                            onExtraBye = { extraDialogType = ExtraType.BYE },
                            onExtraLegBye = { extraDialogType = ExtraType.LEG_BYE },
                            onEndOver = {
                                triggerHaptic()
                                viewModel.advanceOverManually()
                            },
                            onDeclare = { viewModel.declareInnings() },
                            onChangeBatter = { changeBatterInitialIsStriker = true },
                            onChangeOvers = { showChangeOversDialog = true },
                            onAddPlayer = { showAddPlayerDialog = true },
                            onChangeCaptain = { showChangeCaptainDialog = true },
                            onDeleteMatch = { showDeleteMatchDialog = true }
                        )
                    } else {
                        FloodlightScoringHeader(
                            snapshot = snapshot,
                            active = active,
                            onBack = onBack,
                            onTransferMatch = { onTransferMatch(snapshot.match.id) },
                            onOpenInsights = { onOpenFullScorecard(snapshot.match.id) },
                            showOverflowMenu = showOverflowMenu,
                            onToggleOverflow = { showOverflowMenu = it },
                            onShowMasterRules = { showMasterRulesDialog = true },
                            onShowThemePicker = { showThemeDialog = true },
                            onExtraBye = { extraDialogType = ExtraType.BYE },
                            onExtraLegBye = { extraDialogType = ExtraType.LEG_BYE },
                            onEndOver = {
                                triggerHaptic()
                                viewModel.advanceOverManually()
                            },
                            onDeclare = { viewModel.declareInnings() },
                            onChangeBatter = { changeBatterInitialIsStriker = true },
                            onChangeOvers = { showChangeOversDialog = true },
                            onAddPlayer = { showAddPlayerDialog = true },
                            onChangeCaptain = { showChangeCaptainDialog = true },
                            onDeleteMatch = { showDeleteMatchDialog = true }
                        )
                    }

                    // Middle Scrollable Live Play Area
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Innings Break Card if between innings
                        if (snapshot.isInningsBreak) {
                            val targetRuns = snapshot.innings1.totalRuns + 1
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("innings_break_card"),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = scoreColors.amberContainer),
                                border = BorderStroke(1.2.dp, scoreColors.amberAccent)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "INNINGS BREAK",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = scoreColors.amberAccent
                                    )
                                    Text(
                                        text = "Target: $targetRuns runs in ${snapshot.match.totalOvers} overs",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${snapshot.innings1.battingTeamName} finished on ${snapshot.innings1.totalRuns}/${snapshot.innings1.wickets} (${snapshot.innings1.oversFormatted} ov) · ${snapshot.innings1.bowlingTeamName} to chase",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            triggerHaptic()
                                            onOpenFullScorecard(snapshot.match.id)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, scoreColors.amberAccent.copy(alpha = 0.65f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("innings_break_scorecard_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BarChart,
                                            contentDescription = "View 1st innings scorecard",
                                            tint = scoreColors.amberAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "View 1st Innings Scorecard",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        if (isPro()) {
                            ProLivePlay(
                                snapshot = snapshot,
                                active = active,
                                liveError = broadcastState.errorMessage,
                                isChase = isChaseInnings,
                                isFinalOver = isTrueFinalOver,
                                isMasterAllowed = isMasterAllowed,
                                masterActive = masterActiveNow,
                                masterRemaining = masterRemaining,
                                onOpenChaseView = {
                                    preferStandardInFinalOver = false
                                    manualChaseDramaMode = true
                                },
                                onToggleMaster = {
                                    triggerHaptic()
                                    viewModel.toggleMasterOver()
                                },
                                onSwapStrike = {
                                    triggerHaptic()
                                    viewModel.swapStrike()
                                },
                                onChangeBatter = { isStriker ->
                                    triggerHaptic()
                                    changeBatterInitialIsStriker = isStriker
                                },
                                onAddBatter = {
                                    triggerHaptic()
                                    showAddBatterToCreaseDialog = true
                                },
                                onChangeBowler = { showBowlerPicker = true }
                            )
                        } else {
                        // Status Pills (Final Over Mode / Free Hit / Last Man Standing)
                        AnimatedVisibility(visible = isChaseInnings || active.isFreeHit || active.isLastManActive) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isChaseInnings) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                preferStandardInFinalOver = false
                                                manualChaseDramaMode = true
                                            }
                                            .testTag("enter_final_over_mode_pill"),
                                        shape = RoundedCornerShape(50),
                                        color = scoreColors.amberContainer,
                                        border = BorderStroke(1.dp, scoreColors.amberAccent)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(scoreColors.amberAccent)
                                            )
                                            Text(
                                                text = if (isTrueFinalOver) "FINAL OVER VIEW" else "CHASE THRILLER VIEW",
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
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Local Wi-Fi / Hotspot / Wi-Fi Direct Live Broadcast Control Bar (with QR share button on same bar)
                        HostLiveBroadcastStrip(
                            isLive = isThisMatchLive,
                            p2pActive = isThisMatchLive && broadcastState.p2pActive,
                            viewerCount = if (isThisMatchLive) broadcastState.viewerCount else 0,
                            errorMessage = broadcastState.errorMessage,
                            onShowQr = {
                                triggerHaptic()
                                showLiveQrDialog = true
                            },
                            onToggleLive = {
                                triggerHaptic()
                                handleMakeLiveClick(isThisMatchLive)
                            }
                        )

                        // Current Over Strip Card (6 slots: filled pills + dashed empty slots)
                        CurrentOverCard(
                            active = active,
                            isMasterAllowed = isMasterAllowed,
                            masterActiveNow = masterActiveNow,
                            masterRemaining = masterRemaining,
                            masterMultiplier = snapshot.match.masterOverRunMultiplier,
                            masterWicketPenalty = snapshot.match.masterOverWicketPenalty,
                            onToggleMaster = {
                                triggerHaptic()
                                viewModel.toggleMasterOver()
                            }
                        )

                        // 2-Column Batter Cards (Tap to swap strike)
                        val battingCaptain = if (active.battingTeamName == snapshot.match.teamAName) {
                            snapshot.match.teamACaptain
                        } else {
                            snapshot.match.teamBCaptain
                        }
                        val bowlingCaptain = if (active.bowlingTeamName == snapshot.match.teamAName) {
                            snapshot.match.teamACaptain
                        } else {
                            snapshot.match.teamBCaptain
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val strikerStats = active.batters.firstOrNull { it.name == active.striker }
                            val nonStrikerStats = active.batters.firstOrNull { it.name == active.nonStriker }
                            BatterLiveCard(
                                label = "ON STRIKE",
                                name = active.striker.ifBlank { "Select batter" },
                                runs = strikerStats?.runs ?: 0,
                                balls = strikerStats?.ballsFaced ?: 0,
                                isOnStrike = true,
                                isCaptain = active.striker.isNotBlank() && active.striker.equals(battingCaptain, ignoreCase = true),
                                onClick = {
                                    triggerHaptic()
                                    viewModel.swapStrike()
                                },
                                onChangeBatter = {
                                    triggerHaptic()
                                    changeBatterInitialIsStriker = true
                                },
                                changeButtonTestTag = "change_striker_button",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("swap_strike_button")
                            )
                            if (active.nonStriker.isNotBlank()) {
                                BatterLiveCard(
                                    label = "NON-STRIKER",
                                    name = active.nonStriker,
                                    runs = nonStrikerStats?.runs ?: 0,
                                    balls = nonStrikerStats?.ballsFaced ?: 0,
                                    isOnStrike = false,
                                    isCaptain = active.nonStriker.equals(battingCaptain, ignoreCase = true),
                                    onClick = {
                                        triggerHaptic()
                                        viewModel.swapStrike()
                                    },
                                    onChangeBatter = {
                                        triggerHaptic()
                                        changeBatterInitialIsStriker = false
                                    },
                                    changeButtonTestTag = "change_non_striker_button",
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                AddBatterLiveCard(
                                    label = "NON-STRIKER",
                                    onClick = {
                                        triggerHaptic()
                                        showAddBatterToCreaseDialog = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_non_striker_player_card")
                                )
                            }
                        }

                        // Slim Bowler Bar (Tap to change bowler)
                        val bowlerStats = active.bowlers.firstOrNull { it.name == active.currentBowler }
                        val isBowlerCaptain = active.currentBowler.isNotBlank() &&
                            active.currentBowler.equals(bowlingCaptain, ignoreCase = true)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showBowlerPicker = true }
                                .testTag("live_bowler_bar"),
                            shape = RoundedCornerShape(16.dp),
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
                                            contentDescription = "Current bowler",
                                            tint = scoreColors.coralAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = active.currentBowler.ifBlank { "Select bowler" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isBowlerCaptain) {
                                        CaptainMiniBadge()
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
                        } // end of the non-Pro layout
                    }

                    // Fixed Bottom Dock: Innings Break actions or 3-Row Scoring Keypad
                    if (snapshot.isInningsBreak) {
                        InningsBreakActionDock(
                            chasingTeamName = snapshot.innings1.bowlingTeamName,
                            targetRuns = snapshot.innings1.totalRuns + 1,
                            canUndo = snapshot.allBallsCount > 0,
                            onStartNextInnings = {
                                triggerHaptic()
                                showStartSecondInningsDialog = true
                            },
                            onOpenScorecard = {
                                triggerHaptic()
                                onOpenFullScorecard(snapshot.match.id)
                            },
                            onUndo = {
                                triggerHaptic()
                                viewModel.undoLastBall()
                            }
                        )
                    } else {
                        ScoringKeypadDock(
                            enabled = !active.needsOpeningSelection && !active.needsNewBowler,
                            canUndo = snapshot.allBallsCount > 0,
                            compact = isCompactHeight,
                            onRun = { r ->
                                triggerHaptic()
                                viewModel.recordRuns(r)
                            },
                            onWide = { extraDialogType = ExtraType.WIDE },
                            onNoBall = { extraDialogType = ExtraType.NO_BALL },
                            onWicket = { showWicketDialog = true },
                            onUndo = {
                                triggerHaptic()
                                viewModel.undoLastBall()
                            }
                        )
                    }
                                }
                            }
                        }

                // Dialogs & Bottom Sheets (wait until queued celebrations finish so popups play unobstructed)
                if (celebrationQueue.isEmpty()) {
                    if (snapshot.isInningsBreak) {
                        if (showStartSecondInningsDialog) {
                            StartSecondInningsDialog(
                                battingTeamName = snapshot.innings1.bowlingTeamName,
                                bowlingTeamName = snapshot.innings1.battingTeamName,
                                battingRoster = snapshot.innings1.bowlingRoster,
                                bowlingRoster = snapshot.innings1.battingRoster,
                                playersPerTeam = snapshot.match.playersPerTeam,
                                target = snapshot.innings1.totalRuns + 1,
                                onStart = { op1, op2, bowler ->
                                    triggerHaptic()
                                    showStartSecondInningsDialog = false
                                    viewModel.startSecondInnings(op1, op2, bowler)
                                },
                                onDismiss = { showStartSecondInningsDialog = false }
                            )
                        }
                    } else if (
                        active.needsOpeningSelection && active.inningsNumber == 1 &&
                        snapshot.match.status == "SCHEDULED" && !scheduledTossDone
                    ) {
                        // Scheduled match: toss first, then openers for whoever bats.
                        RematchTossDialog(
                            teamAName = snapshot.match.teamAName,
                            teamBName = snapshot.match.teamBName,
                            title = "Toss",
                            confirmLabel = "Done",
                            onConfirm = { winner, decision ->
                                viewModel.setToss(winner, decision)
                                scheduledTossDone = true
                            },
                            onDismiss = onBack
                        )
                    } else if (active.needsOpeningSelection) {
                        StartFirstInningsDialog(
                            inningsNumber = active.inningsNumber,
                            battingTeamName = active.battingTeamName,
                            bowlingTeamName = active.bowlingTeamName,
                            battingRoster = active.battingRoster,
                            bowlingRoster = active.bowlingRoster,
                            playersPerTeam = snapshot.match.playersPerTeam,
                            totalOvers = active.totalOversLimit,
                            onStart = { op1, op2, bowler ->
                                triggerHaptic()
                                if (active.inningsNumber == 1) {
                                    viewModel.startFirstInnings(op1, op2, bowler)
                                } else {
                                    viewModel.startSecondInnings(op1, op2, bowler)
                                }
                            },
                            onBack = onBack
                        )
                    } else if (active.needsNewBowler) {
                        if (appPrefs.bigMomentCardsEnabled && active.oversHistory.isNotEmpty()) {
                            OverCompleteBowlerSheet(
                                snapshot = snapshot,
                                innings = active,
                                onSelectBowler = { bowler ->
                                    triggerHaptic()
                                    viewModel.selectBowler(bowler)
                                },
                                onEditOver = {
                                    triggerHaptic()
                                    viewModel.undoLastBall()
                                }
                            )
                        } else {
                            SelectBowlerDialog(
                                bowlingRoster = active.bowlingRoster,
                                previousBowler = active.previousOverBowler,
                                mandatory = true,
                                onSelect = { bowler -> viewModel.selectBowler(bowler) },
                                onDismiss = {}
                            )
                        }
                    } else if (showBowlerPicker) {
                        SelectBowlerDialog(
                            bowlingRoster = active.bowlingRoster,
                            previousBowler = active.previousOverBowler,
                            mandatory = false,
                            onSelect = { bowler ->
                                viewModel.selectBowler(bowler)
                                showBowlerPicker = false
                            },
                            onDismiss = { showBowlerPicker = false }
                        )
                    } else if (changeBatterInitialIsStriker != null) {
                        ChangeBatterDialog(
                            innings = active,
                            initialIsStriker = changeBatterInitialIsStriker == true,
                            onConfirm = { isStriker, newName, replaceHistory ->
                                triggerHaptic()
                                viewModel.changeBatter(
                                    isStriker = isStriker,
                                    newBatterName = newName,
                                    replacePreviousBallsInInnings = replaceHistory
                                )
                                changeBatterInitialIsStriker = null
                            },
                            onSwapStrike = {
                                triggerHaptic()
                                viewModel.swapStrike()
                            },
                            onDismiss = { changeBatterInitialIsStriker = null }
                        )
                    }
                }

                if (showWicketDialog) {
                    val nextWicketNumber = active.wickets + 1
                    val isLastWicket = nextWicketNumber >= active.maxWickets
                    val entersLastMan = snapshot.match.lastManStanding &&
                        !isLastWicket &&
                        nextWicketNumber == (active.maxWickets - 1)
                    val dismissedNames = active.batters.filter { it.isOut }.map { it.name }.toSet()
                    WicketDialog(
                        striker = active.striker,
                        nonStriker = active.nonStriker,
                        availableNextBatters = active.availableNextBatters,
                        dismissedBatters = dismissedNames,
                        bowlingRoster = active.bowlingRoster,
                        isFreeHit = active.isFreeHit,
                        allowRetire = snapshot.match.allowRetire,
                        isLastWicket = isLastWicket,
                        entersLastMan = entersLastMan,
                        onConfirm = { type, dismissed, fielder, runsCompleted, extra, nextBatter, endInnings ->
                            triggerHaptic()
                            viewModel.recordWicket(type, dismissed, fielder, runsCompleted, extra, nextBatter, endInnings)
                            showWicketDialog = false
                        },
                        onDismiss = { showWicketDialog = false }
                    )
                }

                if (showAddBatterToCreaseDialog) {
                    AddBatterToCreaseDialog(
                        innings = active,
                        onAddBatter = { newName ->
                            triggerHaptic()
                            viewModel.addBatterToCrease(newName)
                            showAddBatterToCreaseDialog = false
                        },
                        onDismiss = { showAddBatterToCreaseDialog = false }
                    )
                }

                extraDialogType?.let { type ->
                    ExtraDeliveryDialog(
                        extraType = type,
                        baseExtraRuns = when (type) {
                            ExtraType.WIDE -> snapshot.match.wideRunValue
                            ExtraType.NO_BALL -> snapshot.match.noBallRunValue
                            else -> 0
                        },
                        onConfirm = { additionalRuns ->
                            triggerHaptic()
                            viewModel.recordExtra(type, additionalRuns)
                            extraDialogType = null
                        },
                        onDismiss = { extraDialogType = null }
                    )
                }

                if (showMasterRulesDialog) {
                    MasterOverRulesDialog(
                        currentCount = snapshot.match.masterOversPerInnings,
                        currentMultiplier = snapshot.match.masterOverRunMultiplier,
                        currentDeduction = kotlin.math.abs(snapshot.match.masterOverWicketPenalty),
                        currentDoubleExtras = snapshot.match.masterOverDoubleExtras,
                        onSave = { count, mult, deduct, dblExtras ->
                            viewModel.updateMasterOverRules(count, mult, deduct, dblExtras)
                            showMasterRulesDialog = false
                        },
                        onDismiss = { showMasterRulesDialog = false }
                    )
                }

                if (showThemeDialog) {
                    ThemePickerDialog(
                        currentTheme = currentTheme,
                        onSelectTheme = onSelectTheme,
                        onDismiss = { showThemeDialog = false }
                    )
                }

                if (showChangeOversDialog) {
                    val minAllowedOvers = maxOf(
                        snapshot.innings1.completedOvers + if (snapshot.innings1.ballsInCurrentOver > 0) 1 else 0,
                        snapshot.innings2?.let { it.completedOvers + if (it.ballsInCurrentOver > 0) 1 else 0 } ?: 0
                    ).coerceAtLeast(1)
                    ChangeOversMidMatchDialog(
                        currentTotalOvers = snapshot.match.totalOvers,
                        minAllowedOvers = minAllowedOvers,
                        inningsLabel = if (snapshot.activeInningsNumber == 2) "2nd Innings" else "1st Innings",
                        onConfirm = { newOvers ->
                            triggerHaptic()
                            viewModel.updateTotalOvers(newOvers)
                            showChangeOversDialog = false
                        },
                        onDismiss = { showChangeOversDialog = false }
                    )
                }

                if (showAddPlayerDialog) {
                    AddPlayerMidMatchDialog(
                        snapshot = snapshot,
                        savedProfiles = uiState.profilesByName.values.toList(),
                        onAddPlayer = { isTeamA, playerName, increaseTeamSize ->
                            triggerHaptic()
                            viewModel.addPlayerToMatch(isTeamA, playerName, increaseTeamSize)
                            showAddPlayerDialog = false
                        },
                        onDismiss = { showAddPlayerDialog = false }
                    )
                }

                if (showChangeCaptainDialog) {
                    ChangeCaptainDialog(
                        snapshot = snapshot,
                        onSaveCaptains = { capA, capB ->
                            triggerHaptic()
                            viewModel.updateCaptains(capA, capB)
                            showChangeCaptainDialog = false
                        },
                        onDismiss = { showChangeCaptainDialog = false }
                    )
                }

                if (showDeleteMatchDialog) {
                    DeleteMatchConfirmDialog(
                        matchTitle = "${snapshot.match.teamAName} vs ${snapshot.match.teamBName}",
                        onConfirmDelete = {
                            triggerHaptic()
                            showDeleteMatchDialog = false
                            viewModel.moveMatchToRecycleBin {
                                onBack()
                            }
                        },
                        onDismiss = { showDeleteMatchDialog = false }
                    )
                }

                if (isThisMatchLive && broadcastState.viewerReports.isNotEmpty()) {
                    AlertDialog(
                        onDismissRequest = onClearViewerReports,
                        title = { Text("Viewers flagged a possible mistake") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                broadcastState.viewerReports.forEach { Text("• $it") }
                                Text(
                                    "Check the scorecard and use Undo if needed. Viewers can't change the score.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        confirmButton = { TextButton(onClick = onClearViewerReports) { Text("Got it") } }
                    )
                }

                if (showLiveQrDialog && isThisMatchLive) {
                    LiveBroadcastQrDialog(
                        matchTitle = "${snapshot.match.teamAName} vs ${snapshot.match.teamBName}",
                        broadcastState = broadcastState,
                        stopLabel = if (syncUi.shareAll) "Hide this match" else "Stop Live",
                        onStopLive = {
                            triggerHaptic()
                            showLiveQrDialog = false
                            onToggleMakeLive()
                        },
                        onDismiss = { showLiveQrDialog = false }
                    )
                }

                if (showRematchTossDialog) {
                    RematchTossDialog(
                        teamAName = snapshot.match.teamAName,
                        teamBName = snapshot.match.teamBName,
                        onConfirm = { tossWinner, tossDecision ->
                            triggerHaptic()
                            showRematchTossDialog = false
                            viewModel.createRematch(
                                tossWinner = tossWinner,
                                tossDecision = tossDecision,
                                onCreated = onRematchCreated
                            )
                        },
                        onDismiss = { showRematchTossDialog = false }
                    )
                }
                    }
                }

                // Full-Screen Master Over Activation Splash Overlay (auto-advances in 3s or tap to skip)
                if (showMasterOverIntro && showMasterOverView) {
                    MasterOverIntroOverlay(
                        snapshot = snapshot,
                        active = active,
                        onFinish = { showMasterOverIntro = false }
                    )
                }

                // Full-Screen Animated Celebration Popup Overlay (Plays sequentially over scoring & full-time)
                val activeCelebration = celebrationQueue.firstOrNull()
                if (activeCelebration != null) {
                    CelebrationPopupOverlay(
                        event = activeCelebration,
                        onDismiss = {
                            if (celebrationQueue.isNotEmpty()) {
                                celebrationQueue.removeAt(0)
                            }
                        },
                        onShareResult = {
                            shareMatchResult()
                            if (celebrationQueue.isNotEmpty()) {
                                celebrationQueue.removeAt(0)
                            }
                        },
                        onOpenScorecard = {
                            celebrationQueue.clear()
                            onOpenFullScorecard(snapshot.match.id)
                        }
                    )
                }
            }
            }
            if (showEditBall) {
                com.example.ui.components.EditBallDialog(
                    match = snapshot.match,
                    innings = active,
                    onSave = { id, runs, type -> viewModel.editBall(id, runs, type) },
                    onDismiss = { showEditBall = false }
                )
            }
        }
    }
}

private fun buildCelebrationEvents(
    prev: MatchSnapshot,
    curr: MatchSnapshot
): List<CelebrationEvent> {
    val events = mutableListOf<CelebrationEvent>()

    if (curr.allBallsCount > prev.allBallsCount) {
        val inn2Added = curr.innings2 != null &&
            (prev.innings2 == null || curr.innings2.totalBallsRecorded > prev.innings2.totalBallsRecorded)
        val currInn = if (inn2Added) curr.innings2!! else curr.innings1
        val prevInn = if (inn2Added) prev.innings2 else prev.innings1

        val lastBall = currInn.currentOverBalls.lastOrNull()
            ?: currInn.oversHistory.lastOrNull()?.balls?.lastOrNull()

        if (lastBall != null && !lastBall.isManualOverAdvance) {
            val scoreWatermark = "${currInn.totalRuns}/${currInn.wickets}"
            val overWatermark = "${currInn.oversFormatted} ov"
            val extra = ExtraType.fromCode(lastBall.extraType)
            val ballKey = "${curr.match.id}_${currInn.inningsNumber}_${lastBall.sequenceNumber}"

            val strikerStats = currInn.batters.firstOrNull { it.name == lastBall.strikerName }
            val prevStrikerStats = prevInn?.batters?.firstOrNull { it.name == lastBall.strikerName }
            val isBatBoundary = !lastBall.isWicket && (extra == ExtraType.NONE || extra == ExtraType.NO_BALL)

            // 1. FOUR celebration
            if (isBatBoundary && lastBall.runsScored == 4) {
                val runsAwarded = if (lastBall.isMasterOver) 8 else 4
                events.add(
                    CelebrationEvent.Four(
                        eventId = "four_$ballKey",
                        scoreWatermark = scoreWatermark,
                        overWatermark = overWatermark,
                        batterName = lastBall.strikerName.ifBlank { "Batter" },
                        batterRuns = strikerStats?.runs ?: runsAwarded,
                        batterBalls = strikerStats?.ballsFaced ?: 1,
                        foursCount = (strikerStats?.fours ?: 1).coerceAtLeast(1),
                        isMasterOver = lastBall.isMasterOver,
                        runsAwarded = runsAwarded
                    )
                )
            }

            // 2. SIX celebration (with 2× Master Over badge + +12 when active)
            if (isBatBoundary && lastBall.runsScored == 6) {
                val runsAwarded = if (lastBall.isMasterOver) 12 else 6
                val sr = strikerStats?.strikeRate?.toInt() ?: (runsAwarded * 100)
                val (thirdVal, thirdLbl) = if (curr.innings2 != null && curr.runsNeeded != null && curr.ballsRemaining != null) {
                    curr.runsNeeded.toString() to "need off ${curr.ballsRemaining}"
                } else {
                    "${currInn.totalRuns}/${currInn.wickets}" to "team score"
                }
                events.add(
                    CelebrationEvent.Six(
                        eventId = "six_$ballKey",
                        scoreWatermark = scoreWatermark,
                        overWatermark = overWatermark,
                        batterName = lastBall.strikerName.ifBlank { "Batter" },
                        batterRuns = strikerStats?.runs ?: runsAwarded,
                        batterBalls = strikerStats?.ballsFaced ?: 1,
                        sixesCount = (strikerStats?.sixes ?: 1).coerceAtLeast(1),
                        strikeRate = sr,
                        isMasterOver = lastBall.isMasterOver,
                        runsAwarded = runsAwarded,
                        thirdStatValue = thirdVal,
                        thirdStatLabel = thirdLbl
                    )
                )
            }

            // 3. WICKET celebration
            if (lastBall.isWicket) {
                val wicketEnum = WicketType.fromCode(lastBall.wicketType)
                val dismissedName = lastBall.dismissedBatterName.ifBlank { lastBall.strikerName }.ifBlank { "Batter" }
                val dismissedStats = currInn.batters.firstOrNull { it.name == dismissedName }
                val dismissalDetail = dismissedStats?.dismissalText
                    ?.takeIf { it.isNotBlank() && !it.equals("not out", ignoreCase = true) }
                    ?: if (wicketEnum.creditsBowler && lastBall.bowlerName.isNotBlank()) "b ${lastBall.bowlerName}" else ""
                val scoreLine = if (dismissedStats != null) {
                    "${dismissedStats.runs} (${dismissedStats.ballsFaced}) · ${dismissedStats.fours}×4 · ${dismissedStats.sixes}×6"
                } else {
                    "0 (1) · 0×4 · 0×6"
                }
                val prevFallScore = currInn.fallOfWickets.dropLast(1).lastOrNull()?.scoreAtFall ?: 0
                val partnershipRuns = (currInn.totalRuns - prevFallScore).coerceAtLeast(0)
                events.add(
                    CelebrationEvent.Wicket(
                        eventId = "wicket_$ballKey",
                        scoreWatermark = scoreWatermark,
                        overWatermark = overWatermark,
                        dismissalBadge = wicketEnum.label.uppercase(Locale.US),
                        batterName = dismissedName,
                        dismissalDetail = dismissalDetail,
                        batterScoreLine = scoreLine,
                        partnershipRuns = partnershipRuns,
                        isAllOut = currInn.wickets >= currInn.maxWickets || currInn.isCompleted
                    )
                )
            }

            // 4. FIFTY milestone celebration (when batter crosses 50 on this ball)
            val prevRuns = prevStrikerStats?.runs ?: 0
            val currRuns = strikerStats?.runs ?: 0
            if (prevRuns < 50 && currRuns >= 50) {
                events.add(
                    CelebrationEvent.Fifty(
                        eventId = "fifty_$ballKey",
                        scoreWatermark = scoreWatermark,
                        overWatermark = overWatermark,
                        batterName = lastBall.strikerName.ifBlank { "Batter" },
                        batterRuns = currRuns,
                        batterBalls = strikerStats?.ballsFaced ?: 1,
                        sixesCount = strikerStats?.sixes ?: 0,
                        isNotOut = strikerStats?.isOut != true
                    )
                )
            }

            // 5. FREE HIT popup on No Ball (when another delivery remains in the innings)
            if (extra == ExtraType.NO_BALL && !curr.isMatchOver && !currInn.isCompleted) {
                val runMult = if (lastBall.isMasterOver) curr.match.masterOverRunMultiplier.coerceIn(1, 5) else 1
                val extraMult = if (lastBall.isMasterOver && curr.match.masterOverDoubleExtras) runMult else 1
                val nbTotalRuns = (lastBall.extraRuns * extraMult) + (lastBall.runsScored * runMult)
                events.add(
                    CelebrationEvent.FreeHit(
                        eventId = "freehit_$ballKey",
                        scoreWatermark = scoreWatermark,
                        overWatermark = overWatermark,
                        bowlerName = lastBall.bowlerName.ifBlank { currInn.currentBowler.ifBlank { "Bowler" } },
                        runsAwarded = nbTotalRuns,
                        isMasterOver = lastBall.isMasterOver
                    )
                )
            }
        }
    }

    // 5. MATCH WON celebration
    if (!prev.isMatchOver && curr.isMatchOver) {
        val inn1 = curr.innings1
        val inn2 = curr.innings2
        val isTie = inn2 != null && inn1.totalRuns == inn2.totalRuns
        val inn2Won = inn2 != null && inn2.totalRuns > inn1.totalRuns
        val winnerInn = if (inn2Won && inn2 != null) inn2 else inn1
        val runnerUpInn = if (inn2Won) inn1 else (inn2 ?: inn1)

        val winnerClean = winnerInn.battingTeamName.trim()
        val headlineTeam = when {
            isTie -> "MATCH"
            winnerClean.length <= 11 -> winnerClean
            else -> winnerClean.split(Regex("\\s+")).lastOrNull()?.ifBlank { winnerClean } ?: winnerClean
        }

        val subtitle = when {
            isTie -> "Match tied · ${inn1.totalRuns} runs each"
            inn2Won && inn2 != null -> {
                val wicketsLeft = (inn2.maxWickets - inn2.wickets).coerceAtLeast(1)
                val wktUnit = if (wicketsLeft == 1) "wicket" else "wickets"
                if (inn2.remainingBalls > 0) {
                    val ballUnit = if (inn2.remainingBalls == 1) "ball" else "balls"
                    "Won by $wicketsLeft $wktUnit · ${inn2.remainingBalls} $ballUnit to spare"
                } else {
                    "Won by $wicketsLeft $wktUnit"
                }
            }
            else -> curr.resultText
        }

        val topMvp = curr.mvp
        events.add(
            CelebrationEvent.MatchWon(
                eventId = "match_won_${curr.match.id}_${curr.allBallsCount}",
                scoreWatermark = "${winnerInn.totalRuns}/${winnerInn.wickets}",
                overWatermark = "${winnerInn.oversFormatted} ov",
                headlineTeam = headlineTeam,
                isTie = isTie,
                resultSubtitle = subtitle,
                winnerTeamName = winnerInn.battingTeamName,
                winnerScore = "${winnerInn.totalRuns}/${winnerInn.wickets}",
                winnerOvers = "${winnerInn.oversFormatted} ov",
                runnerUpTeamName = runnerUpInn.battingTeamName,
                runnerUpScore = "${runnerUpInn.totalRuns}/${runnerUpInn.wickets}",
                runnerUpOvers = "${runnerUpInn.oversFormatted} ov",
                mvpName = topMvp?.playerName,
                mvpSummary = topMvp?.summaryLine
            )
        )
    }

    return events
}

@Composable
private fun FloodlightScoringHeader(
    snapshot: MatchSnapshot,
    active: InningsState,
    onBack: () -> Unit,
    onTransferMatch: () -> Unit,
    onOpenInsights: () -> Unit,
    showOverflowMenu: Boolean,
    onToggleOverflow: (Boolean) -> Unit,
    onShowMasterRules: () -> Unit,
    onShowThemePicker: () -> Unit,
    onExtraBye: () -> Unit,
    onExtraLegBye: () -> Unit,
    onEndOver: () -> Unit,
    onDeclare: () -> Unit,
    onChangeBatter: () -> Unit,
    onChangeOvers: () -> Unit,
    onAddPlayer: () -> Unit,
    onChangeCaptain: () -> Unit,
    onDeleteMatch: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val chaseProgress = if (snapshot.target != null && snapshot.target > 0) {
        (active.totalRuns.toFloat() / snapshot.target.toFloat()).coerceIn(0f, 1f)
    } else {
        val totalBallsLimit = (active.totalOversLimit * 6).coerceAtLeast(1)
        val bowledBalls = active.completedOvers * 6 + active.ballsInCurrentOver
        (bowledBalls.toFloat() / totalBallsLimit.toFloat()).coerceIn(0f, 1f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top navigation bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TurfBackButton(onClick = onBack, modifier = Modifier.testTag("scoring_back_button"))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (snapshot.target != null) {
                        "2ND INNINGS · TARGET ${snapshot.target}"
                    } else {
                        "1ST INNINGS · ${snapshot.match.totalOvers} OVERS"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 10.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${snapshot.match.teamAName} vs ${snapshot.match.teamBName}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TurfSquareIconButton(
                    icon = Icons.Default.QrCode2,
                    contentDescription = "Hand over scoring",
                    onClick = onTransferMatch,
                    modifier = Modifier.testTag("scoring_transfer_button")
                )
                Box {
                    TurfSquareIconButton(
                        icon = Icons.Default.MoreVert,
                        contentDescription = "Match options",
                        onClick = { onToggleOverflow(true) },
                        modifier = Modifier.testTag("scoring_more_menu")
                    )
                    ScoringOverflowDropdown(
                        expanded = showOverflowMenu,
                        onDismiss = { onToggleOverflow(false) },
                        onOpenInsights = onOpenInsights,
                        onShowThemePicker = onShowThemePicker,
                        onShowMasterRules = onShowMasterRules,
                        onExtraBye = onExtraBye,
                        onExtraLegBye = onExtraLegBye,
                        onEndOver = onEndOver,
                        onDeclare = onDeclare,
                        onChangeBatter = onChangeBatter,
                        onChangeOvers = onChangeOvers,
                        onAddPlayer = onAddPlayer,
                        onChangeCaptain = onChangeCaptain,
                        onDeleteMatch = onDeleteMatch
                    )
                }
            }
        }

        // Big Score + Chase Requirement Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)) {
                            append(active.totalRuns.toString())
                        }
                        withStyle(
                            SpanStyle(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append("/${active.wickets}")
                        }
                    },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontSize = 64.sp,
                        lineHeight = 64.sp
                    ),
                    modifier = Modifier.testTag("live_score_display")
                )
                Text(
                    text = "${active.oversFormatted} ov · CRR ${String.format(Locale.US, "%.2f", active.currentRunRate)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                if (snapshot.runsNeeded != null && snapshot.ballsRemaining != null) {
                    Text(
                        text = "NEED",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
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
                        text = "off ${snapshot.ballsRemaining} balls",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "PROJECTED",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val projected = if (active.currentRunRate > 0) {
                        (active.currentRunRate * active.totalOversLimit).toInt()
                    } else 0
                    Text(
                        text = projected.toString(),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            lineHeight = 36.sp
                        ),
                        color = scoreColors.limeAccent
                    )
                    Text(
                        text = "${active.remainingBalls} balls left",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Progress Bar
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
    }
}

@Composable
private fun DaylightTurfHeaderBanner(
    snapshot: MatchSnapshot,
    active: InningsState,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onTransferMatch: () -> Unit,
    onOpenInsights: () -> Unit,
    showOverflowMenu: Boolean,
    onToggleOverflow: (Boolean) -> Unit,
    onShowMasterRules: () -> Unit,
    onShowThemePicker: () -> Unit,
    onExtraBye: () -> Unit,
    onExtraLegBye: () -> Unit,
    onEndOver: () -> Unit,
    onDeclare: () -> Unit,
    onChangeBatter: () -> Unit,
    onChangeOvers: () -> Unit,
    onAddPlayer: () -> Unit,
    onChangeCaptain: () -> Unit,
    onDeleteMatch: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val chaseProgress = if (snapshot.target != null && snapshot.target > 0) {
        (active.totalRuns.toFloat() / snapshot.target.toFloat()).coerceIn(0f, 1f)
    } else {
        val totalBallsLimit = (active.totalOversLimit * 6).coerceAtLeast(1)
        val bowledBalls = active.completedOvers * 6 + active.ballsInCurrentOver
        (bowledBalls.toFloat() / totalBallsLimit.toFloat()).coerceIn(0f, 1f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        color = scoreColors.heroBannerBg
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle vertical mowed-turf stripes
            Canvas(modifier = Modifier.matchParentSize()) {
                val stripeCount = 8
                val stripeW = size.width / stripeCount
                for (i in 0 until stripeCount step 2) {
                    drawRect(
                        color = scoreColors.heroBannerStripe,
                        topLeft = Offset(i * stripeW, 0f),
                        size = androidx.compose.ui.geometry.Size(stripeW, size.height)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TurfBackButton(
                        onClick = onBack,
                        containerColor = Color.White.copy(alpha = 0.14f),
                        tint = Color.White,
                        borderColor = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.testTag("scoring_back_button")
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (snapshot.target != null) {
                                "2ND INNINGS · TARGET ${snapshot.target}"
                            } else {
                                "1ST INNINGS · ${snapshot.match.totalOvers} OVERS"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 10.sp
                            ),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${snapshot.match.teamAName} vs ${snapshot.match.teamBName}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TurfSquareIconButton(
                            icon = Icons.Default.NightsStay,
                            contentDescription = "Switch to Floodlight",
                            onClick = onToggleTheme,
                            containerColor = Color.White.copy(alpha = 0.14f),
                            tint = Color.White,
                            borderColor = Color.White.copy(alpha = 0.22f)
                        )
                        Box {
                            TurfSquareIconButton(
                                icon = Icons.Default.MoreVert,
                                contentDescription = "Match options",
                                onClick = { onToggleOverflow(true) },
                                containerColor = Color.White.copy(alpha = 0.14f),
                                tint = Color.White,
                                borderColor = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.testTag("scoring_more_menu")
                            )
                            ScoringOverflowDropdown(
                                expanded = showOverflowMenu,
                                onDismiss = { onToggleOverflow(false) },
                                onOpenInsights = onOpenInsights,
                                onShowThemePicker = onShowThemePicker,
                                onShowMasterRules = onShowMasterRules,
                                onExtraBye = onExtraBye,
                                onExtraLegBye = onExtraLegBye,
                                onEndOver = onEndOver,
                                onDeclare = onDeclare,
                                onChangeBatter = onChangeBatter,
                                onChangeOvers = onChangeOvers,
                                onAddPlayer = onAddPlayer,
                                onChangeCaptain = onChangeCaptain,
                                onDeleteMatch = onDeleteMatch,
                                onTransferMatch = onTransferMatch
                            )
                        }
                    }
                }

                // Daylight Pine Score + Crisp White Target Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                    append(active.totalRuns.toString())
                                }
                                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.65f), fontWeight = FontWeight.SemiBold)) {
                                    append("/${active.wickets}")
                                }
                            },
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = BarlowCondensedFontFamily,
                                fontSize = 64.sp,
                                lineHeight = 64.sp
                            ),
                            modifier = Modifier.testTag("live_score_display")
                        )
                        Text(
                            text = "${active.oversFormatted} ov · CRR ${String.format(Locale.US, "%.2f", active.currentRunRate)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (snapshot.runsNeeded != null && snapshot.ballsRemaining != null) {
                                Text(
                                    text = "NEED",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                    color = Color(0xFF5D6A62)
                                )
                                Text(
                                    text = snapshot.runsNeeded.toString(),
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = BarlowCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 32.sp
                                    ),
                                    color = Color(0xFF0E1612)
                                )
                                Text(
                                    text = "off ${snapshot.ballsRemaining}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF5D6A62)
                                )
                            } else {
                                Text(
                                    text = "LEFT",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                    color = Color(0xFF5D6A62)
                                )
                                Text(
                                    text = "${active.remainingBalls}b",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = BarlowCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 30.sp
                                    ),
                                    color = Color(0xFF0E1612)
                                )
                                Text(
                                    text = "1st inn",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF5D6A62)
                                )
                            }
                        }
                    }
                }

                // Slim progress track inside banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(chaseProgress.coerceAtLeast(0.03f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFCEFA36))
                    )
                }
            }
        }
    }
}

/** Opens the edit-ball dialog; provided by the scoring screen so every overflow menu (normal, master, final over) gets it. */
private val LocalOnEditBall = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }
private val LocalOnShareScoring = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
private fun ScoringOverflowDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOpenInsights: () -> Unit,
    onShowThemePicker: () -> Unit,
    onShowMasterRules: () -> Unit,
    onExtraBye: () -> Unit,
    onExtraLegBye: () -> Unit,
    onEndOver: () -> Unit,
    onDeclare: () -> Unit,
    onChangeBatter: () -> Unit,
    onChangeOvers: () -> Unit,
    onAddPlayer: () -> Unit,
    onChangeCaptain: () -> Unit,
    onDeleteMatch: () -> Unit,
    onTransferMatch: (() -> Unit)? = null
) {
    val scoreColors = LocalTurfScoreColors.current
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Scorecard & Insights") },
            leadingIcon = { Icon(Icons.Default.BarChart, contentDescription = null) },
            onClick = {
                onDismiss()
                onOpenInsights()
            }
        )
        LocalOnShareScoring.current?.let { onShareScoring ->
            DropdownMenuItem(
                text = { Text("Share for Scoring") },
                leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null, tint = scoreColors.limeAccent) },
                onClick = {
                    onDismiss()
                    onShareScoring()
                },
                modifier = Modifier.testTag("menu_share_scoring")
            )
        }
        if (onTransferMatch != null) {
            DropdownMenuItem(
                text = { Text("Hand Over Scoring (QR/BLE)") },
                leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onTransferMatch()
                }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        LocalOnEditBall.current?.let { onEditBall ->
            DropdownMenuItem(
                text = { Text("Edit a Ball") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = scoreColors.limeAccent) },
                onClick = {
                    onDismiss()
                    onEditBall()
                },
                modifier = Modifier.testTag("menu_edit_ball")
            )
        }
        DropdownMenuItem(
            text = { Text("Change Batter") },
            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = scoreColors.limeAccent) },
            onClick = {
                onDismiss()
                onChangeBatter()
            },
            modifier = Modifier.testTag("menu_change_batter")
        )
        DropdownMenuItem(
            text = { Text("Change Overs") },
            leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null, tint = scoreColors.limeAccent) },
            onClick = {
                onDismiss()
                onChangeOvers()
            },
            modifier = Modifier.testTag("menu_change_overs")
        )
        DropdownMenuItem(
            text = { Text("Add Player") },
            leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null, tint = scoreColors.skyAccent) },
            onClick = {
                onDismiss()
                onAddPlayer()
            },
            modifier = Modifier.testTag("menu_add_player")
        )
        DropdownMenuItem(
            text = { Text("Change Captain") },
            leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, tint = scoreColors.amberAccent) },
            onClick = {
                onDismiss()
                onChangeCaptain()
            },
            modifier = Modifier.testTag("menu_change_captain")
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        DropdownMenuItem(
            text = { Text("Bye (B)") },
            leadingIcon = { Icon(Icons.Default.SportsCricket, contentDescription = null) },
            onClick = {
                onDismiss()
                onExtraBye()
            }
        )
        DropdownMenuItem(
            text = { Text("Leg Bye (LB)") },
            leadingIcon = { Icon(Icons.Default.SportsCricket, contentDescription = null) },
            onClick = {
                onDismiss()
                onExtraLegBye()
            }
        )
        DropdownMenuItem(
            text = { Text("Master Over Rules") },
            leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null) },
            onClick = {
                onDismiss()
                onShowMasterRules()
            }
        )
        DropdownMenuItem(
            text = { Text("End Over Early") },
            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
            onClick = {
                onDismiss()
                onEndOver()
            }
        )
        DropdownMenuItem(
            text = { Text("Switch Theme") },
            leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
            onClick = {
                onDismiss()
                onShowThemePicker()
            }
        )
        DropdownMenuItem(
            text = { Text("Declare Innings") },
            leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
            onClick = {
                onDismiss()
                onDeclare()
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        DropdownMenuItem(
            text = { Text("Delete Match", color = scoreColors.coralAccent, fontWeight = FontWeight.SemiBold) },
            leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = scoreColors.coralAccent) },
            onClick = {
                onDismiss()
                onDeleteMatch()
            },
            modifier = Modifier.testTag("menu_delete_match")
        )
    }
}

@Composable
private fun HostLiveBroadcastStrip(
    isLive: Boolean,
    p2pActive: Boolean = false,
    viewerCount: Int,
    errorMessage: String?,
    onShowQr: () -> Unit,
    onToggleLive: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("host_live_broadcast_strip"),
        shape = RoundedCornerShape(16.dp),
        color = if (isLive) scoreColors.coralContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isLive) 1.3.dp else 1.dp,
            color = if (isLive) scoreColors.coralAccent.copy(alpha = 0.65f) else scoreColors.surfaceBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLive) scoreColors.coralAccent.copy(alpha = 0.2f)
                            else scoreColors.turfContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Podcasts,
                        contentDescription = null,
                        tint = if (isLive) scoreColors.coralAccent else scoreColors.limeAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isLive) {
                                if (p2pActive) "LIVE · P2P + WI-FI" else "LIVE ON WI-FI"
                            } else {
                                "Share Live Score"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isLive) scoreColors.coralAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (isLive) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.People,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "$viewerCount",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = when {
                            !errorMessage.isNullOrBlank() -> errorMessage
                            isLive && p2pActive -> "Wi-Fi Direct (no router) & LAN · QR for browsers"
                            isLive -> "App auto-discovers · QR for browsers"
                            else -> "Wi-Fi Direct (P2P), Hotspot & Browser QR"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isLive) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(onClick = onShowQr)
                            .testTag("make_live_qr_button"),
                        shape = RoundedCornerShape(11.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, scoreColors.coralAccent.copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = "Show live match QR code",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Button(
                    onClick = onToggleLive,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLive) scoreColors.coralAccent else scoreColors.limeAccent,
                        contentColor = if (isLive) Color.White else scoreColors.onLimeAccent
                    ),
                    modifier = Modifier.testTag("make_live_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isLive) Icons.Default.StopCircle else Icons.Default.Podcasts,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isLive) "Stop" else "Make Live",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveBroadcastQrDialog(
    matchTitle: String,
    broadcastState: HostBroadcastState,
    stopLabel: String,
    onStopLive: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scoreColors = LocalTurfScoreColors.current
    val urls = broadcastState.liveUrls
    var selectedUrlIdx by remember(urls) { mutableStateOf(0) }
    val activeUrl = urls.getOrNull(selectedUrlIdx) ?: urls.firstOrNull()
    var copiedNotice by remember { mutableStateOf(false) }

    val qrBitmap = remember(activeUrl) {
        activeUrl?.let { MatchTransferCodec.generateQrBitmap(it, sizePx = 560) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Match QR & Link",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = matchTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scoreColors.coralContainer
                ) {
                    Text(
                        text = "${broadcastState.viewerCount} watching",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = scoreColors.coralAccent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (qrBitmap != null && activeUrl != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(2.dp, scoreColors.limeAccent),
                        modifier = Modifier.size(220.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Scan to open live match scoreboard in browser",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("live_match_qr_image")
                            )
                        }
                    }

                    // Copyable Local URL box
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("TurfBox Live URL", activeUrl))
                                copiedNotice = true
                            }
                            .testTag("live_match_copy_url_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = activeUrl,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = scoreColors.limeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy URL",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (activeUrl == broadcastState.cloudUrl) {
                        Text(
                            text = "Static live link · same URL every time you go live",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (copiedNotice) {
                        Text(
                            text = "Link copied to clipboard!",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = scoreColors.limeAccent
                        )
                    }

                    if (urls.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            urls.forEachIndexed { idx, url ->
                                FilterChip(
                                    selected = selectedUrlIdx == idx,
                                    onClick = {
                                        selectedUrlIdx = idx
                                        copiedNotice = false
                                    },
                                    label = {
                                        Text(
                                            if (url == broadcastState.cloudUrl) "Internet link"
                                            else url.removePrefix("http://"),
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scoreColors.amberContainer,
                        border = BorderStroke(1.dp, scoreColors.amberAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Turn on Personal Hotspot or connect to Wi-Fi so this phone gets a local address to share.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Text(
                    text = "Share the Internet link (WhatsApp etc.) so anyone, anywhere can follow live in a browser while this phone has mobile data or Wi-Fi. Local links work for phones on the same Wi-Fi/hotspot, even offline. Spectators with TurfBox discover it automatically in Live Matches. Strictly read-only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onStopLive,
                colors = ButtonDefaults.textButtonColors(contentColor = scoreColors.coralAccent)
            ) {
                Text(stopLabel)
            }
        }
    )
}

@Composable
private fun CurrentOverCard(
    active: InningsState,
    isMasterAllowed: Boolean,
    masterActiveNow: Boolean,
    masterRemaining: Int,
    masterMultiplier: Int,
    masterWicketPenalty: Int,
    onToggleMaster: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val overNumber = (active.completedOvers + 1).coerceAtMost(active.totalOversLimit)
    val balls = active.currentOverBalls
    val emptySlots = (6 - active.ballsInCurrentOver).coerceAtLeast(0)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = if (masterActiveNow) 1.3.dp else 1.dp,
            color = if (masterActiveNow) scoreColors.amberAccent else scoreColors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Over $overNumber",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isMasterAllowed && (masterRemaining > 0 || masterActiveNow)) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !active.currentOverHasMasterBall, onClick = onToggleMaster)
                                .testTag("master_over_toggle"),
                            shape = RoundedCornerShape(50),
                            color = if (masterActiveNow) scoreColors.amberContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (masterActiveNow) scoreColors.amberAccent else scoreColors.surfaceBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Master Over",
                                    tint = if (masterActiveNow) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (masterActiveNow) "${masterMultiplier}× MASTER ON" else "${masterMultiplier}× MASTER",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = if (masterActiveNow) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "${if (active.currentOverRuns >= 0) "+" else ""}${active.currentOverRuns}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = when {
                        active.currentOverRuns < 0 -> scoreColors.coralAccent
                        masterActiveNow -> scoreColors.amberAccent
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            // 6+ ball slots row (horizontally scrollable when extras push past 6 deliveries)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                balls.forEach { ball ->
                    BallEventPill(
                        ball = ball,
                        size = 38.dp,
                        masterOverWicketPenalty = masterWicketPenalty,
                        masterOverRunMultiplier = masterMultiplier,
                        shape = CircleShape
                    )
                }
                repeat(emptySlots) {
                    DashedEmptyBallSlot(size = 38.dp)
                }
            }
        }
    }
}

@Composable
internal fun DashedEmptyBallSlot(size: androidx.compose.ui.unit.Dp) {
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

@Composable
private fun CaptainMiniBadge() {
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
private fun AddBatterLiveCard(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.2.dp, scoreColors.limeAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    fontSize = 9.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = "Add batter",
                    tint = scoreColors.limeAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Add player",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = scoreColors.limeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Tap to add batter",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BatterLiveCard(
    label: String,
    name: String,
    runs: Int,
    balls: Int,
    isOnStrike: Boolean,
    isCaptain: Boolean = false,
    onClick: () -> Unit,
    onChangeBatter: (() -> Unit)? = null,
    changeButtonTestTag: String = "",
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = if (isOnStrike) 1.5.dp else 1.dp,
            color = if (isOnStrike) scoreColors.limeAccent else scoreColors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                if (onChangeBatter != null) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onChangeBatter)
                            .then(
                                if (changeButtonTestTag.isNotBlank()) Modifier.testTag(changeButtonTestTag)
                                else Modifier
                            ),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.9.dp, scoreColors.surfaceBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = if (isOnStrike) "Change on-strike batter" else "Change non-striker batter",
                                tint = if (isOnStrike) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = if (isOnStrike) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isCaptain) {
                    CaptainMiniBadge()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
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
                if (isOnStrike) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "Tap card to swap strike",
                        tint = scoreColors.limeAccent.copy(alpha = 0.8f),
                        modifier = Modifier
                            .padding(bottom = 3.dp)
                            .size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InningsBreakActionDock(
    chasingTeamName: String,
    targetRuns: Int,
    canUndo: Boolean,
    onStartNextInnings: () -> Unit,
    onOpenScorecard: () -> Unit,
    onUndo: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, scoreColors.surfaceBorder),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onStartNextInnings,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_next_innings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Start 2nd innings",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Start 2nd Innings · $chasingTeamName need $targetRuns",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenScorecard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("innings_break_dock_scorecard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = "Scorecard",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Scorecard",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("innings_break_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo last ball",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Undo",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoringKeypadDock(
    enabled: Boolean,
    canUndo: Boolean,
    compact: Boolean = false,
    onRun: (Int) -> Unit,
    onWide: () -> Unit,
    onNoBall: () -> Unit,
    onWicket: () -> Unit,
    onUndo: () -> Unit
) {
    if (isPro()) {
        ProKeypad(enabled, canUndo, compact, onRun, onWide, onNoBall, onWicket, onUndo)
        return
    }
    val scoreColors = LocalTurfScoreColors.current
    val keyGap = if (compact) 7.dp else 9.dp
    val keyHeight = if (compact) 48.dp else 56.dp
    val bottomRowHeight = if (compact) 48.dp else 54.dp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, scoreColors.surfaceBorder),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            // Row 1: 0, 1, 2, 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                listOf(0, 1, 2, 3).forEach { run ->
                    KeypadButton(
                        label = run.toString(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        borderColor = scoreColors.surfaceBorder,
                        enabled = enabled,
                        height = keyHeight,
                        onClick = { onRun(run) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("run_button_$run")
                    )
                }
            }

            // Row 2: 4 (Sky), 6 (Solid Lime), WD (Amber), NB (Amber)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                KeypadButton(
                    label = "4",
                    containerColor = scoreColors.skyContainer,
                    contentColor = scoreColors.skyAccent,
                    borderColor = scoreColors.skyAccent.copy(alpha = 0.45f),
                    enabled = enabled,
                    height = keyHeight,
                    onClick = { onRun(4) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_button_4")
                )
                KeypadButton(
                    label = "6",
                    containerColor = scoreColors.sixAccent,
                    contentColor = scoreColors.sixOnAccent,
                    borderColor = scoreColors.sixAccent,
                    enabled = enabled,
                    height = keyHeight,
                    onClick = { onRun(6) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_button_6")
                )
                KeypadButton(
                    label = "WD",
                    containerColor = scoreColors.amberContainer,
                    contentColor = scoreColors.amberAccent,
                    borderColor = scoreColors.amberAccent.copy(alpha = 0.45f),
                    enabled = enabled,
                    height = keyHeight,
                    onClick = onWide,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_wide_button")
                )
                KeypadButton(
                    label = "NB",
                    containerColor = scoreColors.amberContainer,
                    contentColor = scoreColors.amberAccent,
                    borderColor = scoreColors.amberAccent.copy(alpha = 0.45f),
                    enabled = enabled,
                    height = keyHeight,
                    onClick = onNoBall,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_noball_button")
                )
            }

            // Row 3: WICKET (wide coral) + Undo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(2.2f)
                        .height(bottomRowHeight)
                        .playPressable(RoundedCornerShape(16.dp), enabled, onWicket)
                        .testTag("wicket_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (enabled) scoreColors.coralAccent else scoreColors.coralAccent.copy(alpha = 0.4f),
                    border = playBorder(null)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "WICKET",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1.3f)
                        .height(bottomRowHeight)
                        .playPressable(RoundedCornerShape(16.dp), canUndo, onUndo)
                        .testTag("undo_ball_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = playBorder(BorderStroke(1.dp, scoreColors.surfaceBorder))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo last ball",
                            tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Undo",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    enabled: Boolean,
    height: androidx.compose.ui.unit.Dp = 56.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyShape = RoundedCornerShape(16.dp)
    val playFill = playKeyFill(label)
    val fill = playFill ?: containerColor
    val ink = if (playFill != null) playContentOn(playFill) else contentColor
    Surface(
        modifier = modifier
            .height(height)
            .playPressable(keyShape, enabled, onClick),
        shape = keyShape,
        color = if (enabled) fill else fill.copy(alpha = 0.45f),
        border = playBorder(BorderStroke(1.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.35f)))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = if (label.length == 1) BarlowCondensedFontFamily else JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (label.length == 1) 26.sp else 16.sp
                ),
                color = if (enabled) ink else ink.copy(alpha = 0.45f)
            )
        }
    }
}

// =========================================================================
// PAGE 8 — FULL TIME VICTORY CARD SCREEN
// =========================================================================

@Composable
private fun MatchFullTimeScreen(
    snapshot: MatchSnapshot,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onOpenFullScorecard: () -> Unit,
    onRematch: () -> Unit,
    onUndoLastBall: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2

    val winnerHeadline = when {
        snapshot.resultText.contains("Tie", ignoreCase = true) -> "MATCH TIED."
        inn2 != null && inn2.totalRuns > inn1.totalRuns -> "${inn2.battingTeamName.uppercase(Locale.US)} WIN."
        inn2 != null && inn1.totalRuns > inn2.totalRuns -> "${inn1.battingTeamName.uppercase(Locale.US)} WIN."
        else -> "FULL TIME."
    }

    val allBowlers = (inn1.bowlers + (inn2?.bowlers ?: emptyList()))
    val bestBowler = allBowlers.sortedWith(
        compareByDescending<com.example.data.model.BowlerStats> { it.wickets }
            .thenBy { it.runsConceded }
    ).firstOrNull()

    val allOvers = inn1.oversHistory + (inn2?.oversHistory ?: emptyList())
    val biggestOver = allOvers.maxByOrNull { it.runsInOver }
    val mvpEntry = snapshot.mvpRankings.firstOrNull()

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TurfBackButton(onClick = onBack, modifier = Modifier.testTag("fulltime_back_button"))
                Text(
                    text = "Match Result",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                TurfSquareIconButton(
                    icon = Icons.Default.Share,
                    contentDescription = "Share result",
                    onClick = onShare
                )
            }

            // Bright Lime Victory Poster Card (Page 8)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fulltime_victory_card"),
                shape = RoundedCornerShape(26.dp),
                color = scoreColors.limeAccent
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle vertical stripes across the lime card
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val stripeW = size.width / 10f
                        for (i in 0 until 10 step 2) {
                            drawRect(
                                color = scoreColors.onLimeAccent.copy(alpha = 0.045f),
                                topLeft = Offset(i * stripeW, 0f),
                                size = androidx.compose.ui.geometry.Size(stripeW, size.height)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = scoreColors.onLimeAccent
                                ) {
                                    Text(
                                        text = "TB",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = scoreColors.limeAccent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "TurfBox",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scoreColors.onLimeAccent
                                )
                            }
                            Text(
                                text = "FULL TIME",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp
                                ),
                                color = scoreColors.onLimeAccent.copy(alpha = 0.78f)
                            )
                        }

                        Text(
                            text = winnerHeadline,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 44.sp,
                                lineHeight = 44.sp
                            ),
                            color = scoreColors.onLimeAccent
                        )

                        Text(
                            text = snapshot.resultText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = scoreColors.onLimeAccent.copy(alpha = 0.85f)
                        )

                        // Inset Dark Scoreboard Box
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF0C1410)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VictoryScoreLine(
                                    teamName = inn2?.battingTeamName ?: inn1.battingTeamName,
                                    score = if (inn2 != null) "${inn2.totalRuns}/${inn2.wickets}" else "${inn1.totalRuns}/${inn1.wickets}",
                                    overs = if (inn2 != null) inn2.oversFormatted else inn1.oversFormatted,
                                    dotColor = scoreColors.limeAccent
                                )
                                if (inn2 != null) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                    VictoryScoreLine(
                                        teamName = inn1.battingTeamName,
                                        score = "${inn1.totalRuns}/${inn1.wickets}",
                                        overs = inn1.oversFormatted,
                                        dotColor = scoreColors.skyAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // MVP Spotlight Card
            if (mvpEntry != null) {
                val sr = if (mvpEntry.ballsFaced > 0) (mvpEntry.runs * 100) / mvpEntry.ballsFaced else 0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.2.dp, scoreColors.amberAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayerAvatarBadge(
                            name = mvpEntry.playerName,
                            accentColor = scoreColors.amberAccent,
                            size = 46.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = mvpEntry.playerName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = scoreColors.amberContainer
                                ) {
                                    Text(
                                        text = "MVP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = scoreColors.amberAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = mvpEntry.summaryLine,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (mvpEntry.didBat) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = sr.toString(),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = BarlowCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 26.sp
                                    ),
                                    color = scoreColors.limeAccent
                                )
                                Text(
                                    text = "SR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2-Column Highlight Cards (Best Bowling | Biggest Over)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "BEST BOWLING",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = bestBowler?.let { "${it.wickets}/${it.runsConceded}" } ?: "—",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp
                            ),
                            color = scoreColors.skyAccent
                        )
                        Text(
                            text = bestBowler?.let { "${it.name} · ${it.oversFormatted} ov" } ?: "No overs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                ) {
                    val isBiggestMaster = biggestOver?.balls?.any { it.isMasterOver } == true
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "BIGGEST OVER",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = biggestOver?.let { "+${it.runsInOver}" } ?: "—",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 30.sp
                            ),
                            color = scoreColors.amberAccent
                        )
                        Text(
                            text = biggestOver?.let {
                                "Over ${it.overNumber}" + if (isBiggestMaster) " · ${snapshot.match.masterOverRunMultiplier}×" else ""
                            } ?: "No overs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom Action CTAs
            Button(
                onClick = onShare,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("fulltime_share_button")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Share result card",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenFullScorecard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("fulltime_scorecard_button")
                ) {
                    Text("Full scorecard", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRematch,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("fulltime_rematch_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rematch", maxLines = 1)
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(
                    onClick = onUndoLastBall,
                    modifier = Modifier.testTag("fulltime_undo_button")
                ) {
                    Text(
                        text = "Undo last ball",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun VictoryScoreLine(
    teamName: String,
    score: String,
    overs: String,
    dotColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = teamName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = score,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                ),
                color = Color.White
            )
            Text(
                text = overs,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
    }
}

private fun buildShareText(snapshot: MatchSnapshot): String {
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2
    return buildString {
        appendLine("TurfBox Match Result")
        appendLine("${snapshot.match.teamAName} vs ${snapshot.match.teamBName}")
        appendLine("${inn1.battingTeamName}: ${inn1.totalRuns}/${inn1.wickets} (${inn1.oversFormatted} ov)")
        if (inn2 != null) {
            appendLine("${inn2.battingTeamName}: ${inn2.totalRuns}/${inn2.wickets} (${inn2.oversFormatted} ov)")
        }
        appendLine(snapshot.resultText)
        snapshot.mvp?.let { appendLine("MVP: ${it.playerName} (${it.summaryLine})") }
    }
}
