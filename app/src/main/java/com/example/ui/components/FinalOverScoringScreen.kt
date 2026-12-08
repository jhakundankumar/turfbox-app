package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Replay
import com.example.ui.theme.playBorder
import com.example.ui.theme.playContentOn
import com.example.ui.theme.playKeyFill
import com.example.ui.theme.playPressable
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.CoralWicket
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeInk
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MasterAmber
import com.example.ui.theme.SkyBoundary
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp

private val FinalOverBg = Color(0xFF0A0806)
private val FinalOverSurface = Color(0xFF14110D)
private val FinalOverDockBg = Color(0xFF100E0C)
private val FinalOverKeyBg = Color(0xFF1C1916)
private val FinalOverBorder = Color(0xFF282118)
private val FinalOverMutedText = Color(0xFFA99D8E)
private val FinalOverAmberPillBg = Color(0xFF21180D)

@Composable
fun FinalOverScoringScreen(
    snapshot: MatchSnapshot,
    active: InningsState,
    isTrueFinalOver: Boolean,
    isMasterAllowed: Boolean,
    masterActiveNow: Boolean,
    masterRemaining: Int,
    canUndo: Boolean,
    enabled: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onSwitchToStandardView: () -> Unit,
    onSwapStrike: () -> Unit,
    onChangeBatter: () -> Unit = {},
    onChangeBowler: () -> Unit,
    onToggleMaster: () -> Unit,
    onRun: (Int) -> Unit,
    onWide: () -> Unit,
    onNoBall: () -> Unit,
    onWicket: () -> Unit
) {
    val runsNeeded = (snapshot.runsNeeded ?: 0).coerceAtLeast(0)
    val ballsRemaining = (snapshot.ballsRemaining ?: active.remainingBalls).coerceAtLeast(0)
    val requiredRate = snapshot.requiredRunRate
        ?: if (ballsRemaining > 0) (runsNeeded * 6.0) / ballsRemaining.toDouble() else 0.0

    val strikerStats = active.batters.firstOrNull { it.name == active.striker }
    val bowlerStats = active.bowlers.firstOrNull { it.name == active.currentBowler }

    val infiniteTransition = rememberInfiniteTransition(label = "final_over_drama")
    val pulseSweep by infiniteTransition.animateFloat(
        initialValue = -0.18f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ecg_sweep"
    )
    val dotGlow by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "final_over_dot"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(FinalOverBg)
            .testTag("final_over_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactHeight = maxHeight < 680.dp
        val isNarrowWidth = maxWidth < 360.dp
        val isShortLandscape = maxHeight < 520.dp

        // Warm radial amber stadium spotlight behind the countdown
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spotlightCenter = Offset(size.width / 2f, size.height * 0.25f)
            val spotlightRadius = size.width.coerceAtLeast(size.height * 0.48f) * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MasterAmber.copy(alpha = 0.20f + dotGlow * 0.05f),
                        MasterAmber.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = spotlightCenter,
                    radius = spotlightRadius
                ),
                radius = spotlightRadius,
                center = spotlightCenter
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
        ) {
            // Top Bar: Back | FINAL OVER pill | Undo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("final_over_back_button"),
                    shape = CircleShape,
                    color = FinalOverSurface,
                    border = BorderStroke(1.dp, FinalOverBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Glowing Amber FINAL OVER Badge (tappable to switch to standard full scoring view)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onSwitchToStandardView)
                        .testTag("final_over_mode_pill"),
                    shape = RoundedCornerShape(50),
                    color = FinalOverAmberPillBg,
                    border = BorderStroke(1.dp, MasterAmber.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MasterAmber.copy(alpha = dotGlow))
                        )
                        Text(
                            text = if (isTrueFinalOver) "FINAL OVER" else "CHASE · OVER ${active.completedOvers + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.6.sp,
                                fontSize = 11.5.sp
                            ),
                            color = MasterAmber
                        )
                    }
                }

                // Top-Right Undo Button (matches circular replay arrow in video)
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canUndo, onClick = onUndo)
                        .testTag("final_over_undo_button"),
                    shape = CircleShape,
                    color = FinalOverSurface,
                    border = BorderStroke(1.dp, FinalOverBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = "Undo last ball",
                            tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.3f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Middle Scrollable Drama Stage (adapts cleanly to compact phones, tall phones & landscape)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 14.dp else 20.dp)
            ) {
                Spacer(Modifier.height(if (isShortLandscape) 0.dp else if (isCompactHeight) 4.dp else 10.dp))

                // 1. Hero Countdown Equation
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${active.battingTeamName} need",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = if (isCompactHeight) 14.sp else 16.sp
                        ),
                        color = FinalOverMutedText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val runsFontSize = when {
                        runsNeeded >= 100 && isCompactHeight -> 68.sp
                        runsNeeded >= 100 -> 82.sp
                        isShortLandscape -> 72.sp
                        isCompactHeight || isNarrowWidth -> 88.sp
                        else -> 112.sp
                    }
                    val ballsFontSize = when {
                        isShortLandscape -> 48.sp
                        isCompactHeight || isNarrowWidth -> 58.sp
                        else -> 72.sp
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.testTag("final_over_equation")
                    ) {
                        Text(
                            text = runsNeeded.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = runsFontSize,
                                lineHeight = runsFontSize
                            ),
                            color = MasterAmber
                        )
                        Text(
                            text = " off ",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = if (isCompactHeight) 18.sp else 22.sp
                            ),
                            color = FinalOverMutedText,
                            modifier = Modifier.padding(bottom = if (isCompactHeight) 12.dp else 16.dp)
                        )
                        Text(
                            text = ballsRemaining.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = ballsFontSize,
                                lineHeight = ballsFontSize
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(bottom = if (isCompactHeight) 4.dp else 6.dp)
                        )
                    }

                    val strikerLabel = active.striker.ifBlank { "Striker" }
                    Text(
                        text = "Required rate ${String.format(Locale.US, "%.1f", requiredRate)} · $strikerLabel on strike",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = if (isCompactHeight) 12.5.sp else 13.5.sp
                        ),
                        color = FinalOverMutedText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (masterActiveNow || (isMasterAllowed && masterRemaining > 0)) {
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !active.currentOverHasMasterBall, onClick = onToggleMaster)
                                .testTag("final_over_master_toggle"),
                            shape = RoundedCornerShape(50),
                            color = if (masterActiveNow) MasterAmber else FinalOverAmberPillBg,
                            border = BorderStroke(1.dp, MasterAmber.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "2× Master Over",
                                    tint = if (masterActiveNow) Color(0xFF1A1100) else MasterAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (masterActiveNow) "2× MASTER OVER LIVE" else "ACTIVATE 2× MASTER OVER",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        fontSize = 10.sp
                                    ),
                                    color = if (masterActiveNow) Color(0xFF1A1100) else MasterAmber
                                )
                            }
                        }
                    }
                }

                // 2. Animated Heartbeat / ECG Pulse Waveform
                HeartbeatWaveformCanvas(
                    sweepPosition = pulseSweep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompactHeight) 44.dp else 58.dp)
                )

                // 3. 6 Circular Ball Slots for the Final Over (Responsive + Horizontally Scrollable on Extras)
                FinalOverBallsRow(
                    active = active,
                    masterWicketPenalty = snapshot.match.masterOverWicketPenalty,
                    masterMultiplier = snapshot.match.masterOverRunMultiplier
                )

                // 4. Two-Column Match-Up Card (ON STRIKE | LAST OVER BY)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = FinalOverSurface,
                    border = BorderStroke(1.dp, FinalOverBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 12.dp else 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onSwapStrike)
                                .padding(vertical = 2.dp)
                                .testTag("final_over_swap_strike"),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ON STRIKE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        fontSize = 10.sp
                                    ),
                                    color = FinalOverMutedText
                                )
                                Surface(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onChangeBatter)
                                        .testTag("final_over_change_batter_button"),
                                    shape = CircleShape,
                                    color = FinalOverKeyBg,
                                    border = BorderStroke(1.dp, FinalOverBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Change batter",
                                            tint = MasterAmber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = active.striker.ifBlank { "Select batter" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (strikerStats != null) {
                                Text(
                                    text = "${strikerStats.runs} (${strikerStats.ballsFaced}) · tap to swap",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.5.sp
                                    ),
                                    color = FinalOverMutedText.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(38.dp)
                                .background(FinalOverBorder)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onChangeBowler)
                                .padding(vertical = 2.dp)
                                .testTag("final_over_bowler_slot"),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (isTrueFinalOver) "LAST OVER BY" else "BOWLING NOW",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    fontSize = 10.sp
                                ),
                                color = FinalOverMutedText
                            )
                            Text(
                                text = active.currentBowler.ifBlank { "Select bowler" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (bowlerStats != null) {
                                Text(
                                    text = "${bowlerStats.oversFormatted} ov · ${bowlerStats.wickets}/${bowlerStats.runsConceded}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.5.sp
                                    ),
                                    color = FinalOverMutedText.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Subtle low-profile quick chips for rare outcomes (3, NB) + Full View switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FinalOverMiniChip(
                        label = "3 runs",
                        enabled = enabled,
                        onClick = { onRun(3) },
                        testTag = "final_over_run_3"
                    )
                    FinalOverMiniChip(
                        label = "No Ball",
                        enabled = enabled,
                        onClick = onNoBall,
                        testTag = "final_over_nb"
                    )
                    FinalOverMiniChip(
                        label = "Full view",
                        enabled = true,
                        onClick = onSwitchToStandardView,
                        testTag = "final_over_standard_view"
                    )
                }
            }

            // 5. Video-Exact 2-Row Drama Keypad Dock (0, 1, 2, WD | 4, 6, WICKET)
            FinalOverKeypadDock(
                enabled = enabled,
                compact = isCompactHeight,
                onRun = onRun,
                onWide = onWide,
                onWicket = onWicket
            )
        }
    }
}

@Composable
private fun HeartbeatWaveformCanvas(
    sweepPosition: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h * 0.56f
        val samples = 140

        // Center of the signature ECG heartbeat spike sweeps smoothly across the trace
        val beatCenter = sweepPosition.coerceIn(-0.15f, 1.15f)

        fun ecgOffset(xNorm: Float): Float {
            val d = xNorm - beatCenter
            // P-wave (small gentle bump before main spike)
            val pWave = -0.10f * exp(-((d + 0.085f) / 0.020f) * ((d + 0.085f) / 0.020f)).toFloat()
            // Q-dip (brief dip)
            val qDip = 0.14f * exp(-((d + 0.032f) / 0.011f) * ((d + 0.032f) / 0.011f)).toFloat()
            // R-peak (tall sharp amber heartbeat spike)
            val rPeak = -0.52f * exp(-((d) / 0.015f) * ((d) / 0.015f)).toFloat()
            // S-trough (deep sharp downward spike)
            val sTrough = 0.40f * exp(-((d - 0.032f) / 0.014f) * ((d - 0.032f) / 0.014f)).toFloat()
            // T-wave (smooth recovery wave)
            val tWave = -0.15f * exp(-((d - 0.095f) / 0.026f) * ((d - 0.095f) / 0.026f)).toFloat()
            return (pWave + qDip + rPeak + sTrough + tWave) * h
        }

        val tracePath = Path()
        for (i in 0..samples) {
            val xNorm = i.toFloat() / samples.toFloat()
            val x = xNorm * w
            val y = (midY + ecgOffset(xNorm)).coerceIn(2.dp.toPx(), h - 2.dp.toPx())
            if (i == 0) tracePath.moveTo(x, y) else tracePath.lineTo(x, y)
        }

        // Soft glowing amber halo behind the trace
        drawPath(
            path = tracePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    MasterAmber.copy(alpha = 0.06f),
                    MasterAmber.copy(alpha = 0.34f),
                    MasterAmber.copy(alpha = 0.34f),
                    MasterAmber.copy(alpha = 0.06f)
                )
            ),
            style = Stroke(
                width = 6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Crisp luminous amber ECG line
        drawPath(
            path = tracePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    MasterAmber.copy(alpha = 0.18f),
                    MasterAmber.copy(alpha = 0.95f),
                    MasterAmber.copy(alpha = 0.95f),
                    MasterAmber.copy(alpha = 0.18f)
                )
            ),
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Glowing pulse dot riding near the peak when visible inside frame
        if (beatCenter in 0.02f..0.98f) {
            val px = beatCenter * w
            val py = (midY + ecgOffset(beatCenter)).coerceIn(4.dp.toPx(), h - 4.dp.toPx())
            val proximity = (1f - abs(beatCenter - 0.5f) * 1.4f).coerceIn(0.25f, 1f)
            drawCircle(
                color = MasterAmber.copy(alpha = 0.35f * proximity),
                radius = 7.dp.toPx(),
                center = Offset(px, py)
            )
            drawCircle(
                color = Color(0xFFFFE29A).copy(alpha = 0.92f * proximity),
                radius = 2.6.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}

@Composable
private fun FinalOverBallsRow(
    active: InningsState,
    masterWicketPenalty: Int,
    masterMultiplier: Int
) {
    val balls = active.currentOverBalls
    val emptySlots = (6 - active.ballsInCurrentOver).coerceAtLeast(0)
    val totalSlots = balls.size + emptySlots

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = 8.dp
        val computedSize: Dp = ((maxWidth - gap * 5) / 6f).coerceIn(38.dp, 48.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (totalSlots > 6) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
            horizontalArrangement = if (totalSlots <= 6) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.spacedBy(gap)
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            balls.forEach { ball ->
                BallEventPill(
                    ball = ball,
                    size = computedSize,
                    masterOverWicketPenalty = masterWicketPenalty,
                    masterOverRunMultiplier = masterMultiplier,
                    shape = CircleShape
                )
            }
            repeat(emptySlots) {
                FinalOverDashedSlot(size = computedSize)
            }
        }
    }
}

@Composable
private fun FinalOverDashedSlot(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        drawCircle(color = Color(0xFF16110C))
        drawCircle(
            color = Color(0xFF473723),
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
            )
        )
    }
}

@Composable
private fun FinalOverMiniChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(50),
        color = FinalOverSurface,
        border = BorderStroke(1.dp, FinalOverBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = if (enabled) FinalOverMutedText else FinalOverMutedText.copy(alpha = 0.4f),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun FinalOverKeypadDock(
    enabled: Boolean,
    compact: Boolean,
    onRun: (Int) -> Unit,
    onWide: () -> Unit,
    onWicket: () -> Unit
) {
    val row1Height = if (compact) 48.dp else 56.dp
    val row2Height = if (compact) 52.dp else 60.dp
    val keyGap = if (compact) 8.dp else 10.dp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = FinalOverDockBg,
        border = BorderStroke(1.dp, FinalOverBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            // Row 1: 0, 1, 2, WD (exact 4-key layout from video)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                listOf(0, 1, 2).forEach { run ->
                    FinalOverKeyButton(
                        label = run.toString(),
                        containerColor = FinalOverKeyBg,
                        contentColor = Color.White,
                        borderColor = FinalOverBorder,
                        height = row1Height,
                        enabled = enabled,
                        onClick = { onRun(run) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("run_button_$run")
                    )
                }
                FinalOverKeyButton(
                    label = "WD",
                    containerColor = Color(0xFF231A0F),
                    contentColor = MasterAmber,
                    borderColor = MasterAmber.copy(alpha = 0.34f),
                    height = row1Height,
                    enabled = enabled,
                    fontSize = 15.sp,
                    onClick = onWide,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_wide_button")
                )
            }

            // Row 2: 4 (Sky), 6 (Solid Electric Lime), WICKET (Wide Solid Coral)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                FinalOverKeyButton(
                    label = "4",
                    containerColor = Color(0xFF102233),
                    contentColor = SkyBoundary,
                    borderColor = SkyBoundary.copy(alpha = 0.42f),
                    height = row2Height,
                    enabled = enabled,
                    onClick = { onRun(4) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_button_4")
                )
                FinalOverKeyButton(
                    label = "6",
                    containerColor = ElectricLime,
                    contentColor = ElectricLimeInk,
                    borderColor = ElectricLime,
                    height = row2Height,
                    enabled = enabled,
                    onClick = { onRun(6) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_button_6")
                )
                Surface(
                    modifier = Modifier
                        .weight(2.1f)
                        .height(row2Height)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = enabled, onClick = onWicket)
                        .testTag("wicket_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (enabled) CoralWicket else CoralWicket.copy(alpha = 0.4f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "WICKET",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp,
                                fontSize = if (compact) 15.sp else 16.5.sp
                            ),
                            color = Color(0xFF1C0508)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinalOverKeyButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    height: Dp,
    enabled: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit = 20.sp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playFill = playKeyFill(label)
    val fill = playFill ?: containerColor
    val ink = if (playFill != null) playContentOn(playFill) else contentColor
    Surface(
        modifier = modifier
            .height(height)
            .playPressable(RoundedCornerShape(16.dp), enabled, onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) fill else fill.copy(alpha = 0.45f),
        border = playBorder(BorderStroke(1.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.3f)))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = fontSize
                ),
                color = if (enabled) ink else ink.copy(alpha = 0.45f)
            )
        }
    }
}
