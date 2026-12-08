package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.CoralWicket
import com.example.ui.theme.ElectricLime
import com.example.ui.theme.ElectricLimeInk
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfAppPrefs
import com.example.ui.theme.MasterAmber
import com.example.ui.theme.SkyBoundary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

sealed interface CelebrationEvent {
    val eventId: String
    val scoreWatermark: String
    val overWatermark: String

    data class Four(
        override val eventId: String,
        override val scoreWatermark: String,
        override val overWatermark: String,
        val batterName: String,
        val batterRuns: Int,
        val batterBalls: Int,
        val foursCount: Int,
        val isMasterOver: Boolean,
        val runsAwarded: Int
    ) : CelebrationEvent

    data class Six(
        override val eventId: String,
        override val scoreWatermark: String,
        override val overWatermark: String,
        val batterName: String,
        val batterRuns: Int,
        val batterBalls: Int,
        val sixesCount: Int,
        val strikeRate: Int,
        val isMasterOver: Boolean,
        val runsAwarded: Int,
        val thirdStatValue: String,
        val thirdStatLabel: String
    ) : CelebrationEvent

    data class Wicket(
        override val eventId: String,
        override val scoreWatermark: String,
        override val overWatermark: String,
        val dismissalBadge: String,
        val batterName: String,
        val dismissalDetail: String,
        val batterScoreLine: String,
        val partnershipRuns: Int,
        val isAllOut: Boolean
    ) : CelebrationEvent

    data class Fifty(
        override val eventId: String,
        override val scoreWatermark: String,
        override val overWatermark: String,
        val batterName: String,
        val batterRuns: Int,
        val batterBalls: Int,
        val sixesCount: Int,
        val isNotOut: Boolean = true
    ) : CelebrationEvent

    data class FreeHit(
        override val eventId: String,
        override val scoreWatermark: String,
        override val overWatermark: String,
        val bowlerName: String,
        val runsAwarded: Int,
        val isMasterOver: Boolean
    ) : CelebrationEvent

    data class MatchWon(
        override val eventId: String,
        override val scoreWatermark: String,
        override val overWatermark: String,
        val headlineTeam: String,
        val isTie: Boolean,
        val resultSubtitle: String,
        val winnerTeamName: String,
        val winnerScore: String,
        val winnerOvers: String,
        val runnerUpTeamName: String,
        val runnerUpScore: String,
        val runnerUpOvers: String,
        val mvpName: String?,
        val mvpSummary: String?
    ) : CelebrationEvent
}

private data class CelebrationConfig(
    val primaryColor: Color,
    val primaryInk: Color,
    val rayColor: Color,
    val cardBorderColor: Color,
    val confettiColors: List<Color>,
    val autoDismissMs: Long?,
    val footerPrompt: String?,
    val testTag: String
)

private fun configForEvent(event: CelebrationEvent): CelebrationConfig = when (event) {
    is CelebrationEvent.Four -> CelebrationConfig(
        primaryColor = SkyBoundary,
        primaryInk = Color(0xFF061522),
        rayColor = SkyBoundary,
        cardBorderColor = SkyBoundary.copy(alpha = 0.28f),
        confettiColors = listOf(SkyBoundary, Color(0xFF93D0FF), ElectricLime, Color.White),
        autoDismissMs = 3000L,
        footerPrompt = "Tap anywhere to continue",
        testTag = "celebration_popup_four"
    )
    is CelebrationEvent.Six -> CelebrationConfig(
        primaryColor = ElectricLime,
        primaryInk = ElectricLimeInk,
        rayColor = ElectricLime,
        cardBorderColor = ElectricLime.copy(alpha = 0.28f),
        confettiColors = listOf(ElectricLime, MasterAmber, CoralWicket, SkyBoundary, Color.White),
        autoDismissMs = 3000L,
        footerPrompt = "Tap anywhere to continue",
        testTag = "celebration_popup_six"
    )
    is CelebrationEvent.Wicket -> CelebrationConfig(
        primaryColor = CoralWicket,
        primaryInk = Color(0xFF1F0609),
        rayColor = CoralWicket,
        cardBorderColor = CoralWicket.copy(alpha = 0.30f),
        confettiColors = listOf(CoralWicket, MasterAmber, Color.White, Color(0xFFFF8F97)),
        autoDismissMs = 3000L,
        footerPrompt = if (event.isAllOut) "Tap anywhere to continue" else "Tap to pick the next batter",
        testTag = "celebration_popup_wicket"
    )
    is CelebrationEvent.Fifty -> CelebrationConfig(
        primaryColor = ElectricLime,
        primaryInk = ElectricLimeInk,
        rayColor = ElectricLime,
        cardBorderColor = ElectricLime.copy(alpha = 0.30f),
        confettiColors = listOf(ElectricLime, MasterAmber, SkyBoundary, Color.White),
        autoDismissMs = 3000L,
        footerPrompt = "Tap anywhere to continue",
        testTag = "celebration_popup_fifty"
    )
    is CelebrationEvent.FreeHit -> CelebrationConfig(
        primaryColor = MasterAmber,
        primaryInk = Color(0xFF1A1100),
        rayColor = MasterAmber,
        cardBorderColor = MasterAmber.copy(alpha = 0.34f),
        confettiColors = listOf(MasterAmber, ElectricLime, Color(0xFFFFD685), Color.White),
        autoDismissMs = 3000L,
        footerPrompt = "Tap anywhere to continue",
        testTag = "celebration_popup_free_hit"
    )
    is CelebrationEvent.MatchWon -> CelebrationConfig(
        primaryColor = MasterAmber,
        primaryInk = Color(0xFF1A1100),
        rayColor = MasterAmber,
        cardBorderColor = MasterAmber.copy(alpha = 0.28f),
        confettiColors = listOf(MasterAmber, ElectricLime, SkyBoundary, CoralWicket, Color.White),
        autoDismissMs = null, // stays open until Share result or Scorecard tapped
        footerPrompt = null,
        testTag = "celebration_popup_match_won"
    )
}

private data class ConfettiSpec(
    val xFrac: Float,
    val yStartFrac: Float,
    val speedY: Float,
    val driftX: Float,
    val widthDp: Float,
    val heightDp: Float,
    val isCircle: Boolean,
    val initialAngle: Float,
    val spinSpeed: Float,
    val colorIndex: Int
)

private val DeterministicConfetti: List<ConfettiSpec> = List(34) { i ->
    val seed = (i * 37 + 13) % 97
    val seed2 = (i * 53 + 29) % 89
    ConfettiSpec(
        xFrac = ((i * 29 + 7) % 94 + 3) / 100f,
        yStartFrac = ((seed * 1.07f) % 92f) / 100f,
        speedY = 0.06f + (seed2 % 14) * 0.008f,
        driftX = ((seed % 11) - 5) * 0.006f,
        widthDp = if (i % 3 == 0) 6.5f else 10.5f,
        heightDp = if (i % 3 == 0) 6.5f else 4.2f,
        isCircle = i % 4 == 0,
        initialAngle = (i * 47f) % 360f,
        spinSpeed = if (i % 2 == 0) 90f else -80f,
        colorIndex = i
    )
}

@Composable
fun CelebrationPopupOverlay(
    event: CelebrationEvent,
    onDismiss: () -> Unit,
    onShareResult: () -> Unit,
    onOpenScorecard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = remember(event) { configForEvent(event) }
    val haptic = LocalHapticFeedback.current
    val appPrefs = LocalTurfAppPrefs.current

    // Animations reset cleanly for every queued event
    val heroScale = remember(event.eventId) { Animatable(0.32f) }
    val cardSlide = remember(event.eventId) { Animatable(1f) }
    val drainProgress = remember(event.eventId) { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "celebration_fx")
    val rayRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ray_rotation"
    )
    val confettiPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_float"
    )

    // Haptic pulse + spring bounce-in + card slide-up + optional 3-second auto-dismiss
    LaunchedEffect(event.eventId) {
        if (appPrefs.hapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        heroScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    LaunchedEffect(event.eventId) {
        cardSlide.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 420, delayMillis = 90, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(event.eventId) {
        val duration = config.autoDismissMs
        if (duration != null) {
            drainProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = duration.toInt(), easing = LinearEasing)
            )
            onDismiss()
        }
    }

    val tapToDismissModifier = if (config.autoDismissMs != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss
        )
    } else {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {} // absorb touches behind MatchWon overlay
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF0050A08))
            .then(tapToDismissModifier)
            .testTag(config.testTag),
        contentAlignment = Alignment.Center
    ) {
        // Subtle background dimmed live score watermark (matches top-left of reference pages 1,2,3,5)
        if (event !is CelebrationEvent.MatchWon && event.scoreWatermark.isNotBlank()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 20.dp, top = 46.dp)
                    .alpha(0.11f)
            ) {
                Text(
                    text = event.scoreWatermark,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 72.sp,
                        lineHeight = 72.sp
                    ),
                    color = Color.White
                )
                Text(
                    text = event.overWatermark,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = Color.White
                )
            }
        }

        // Layer 1: Slowly Rotating Radial Light Rays + Radial Glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.38f)
            val maxRadius = size.height * 0.72f

            // Soft central aura glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        config.rayColor.copy(alpha = 0.24f),
                        config.rayColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.width * 0.68f
                ),
                radius = size.width * 0.68f,
                center = center
            )

            // 18 rotating sunburst rays
            val rayCount = 18
            val sliceDeg = 360f / rayCount
            val wedgeHalfDeg = sliceDeg * 0.26f

            rotate(degrees = rayRotation, pivot = center) {
                for (i in 0 until rayCount) {
                    val baseAngle = i * sliceDeg
                    val a1 = (baseAngle - wedgeHalfDeg) * (PI / 180.0)
                    val a2 = (baseAngle + wedgeHalfDeg) * (PI / 180.0)
                    val path = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(
                            center.x + (cos(a1) * maxRadius).toFloat(),
                            center.y + (sin(a1) * maxRadius).toFloat()
                        )
                        lineTo(
                            center.x + (cos(a2) * maxRadius).toFloat(),
                            center.y + (sin(a2) * maxRadius).toFloat()
                        )
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                config.rayColor.copy(alpha = 0.16f),
                                config.rayColor.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxRadius
                        )
                    )
                }
            }
        }

        // Layer 2: Floating Confetti Particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colors = config.confettiColors
            DeterministicConfetti.forEach { p ->
                val yFrac = (p.yStartFrac + confettiPhase * p.speedY * 2.8f) % 0.94f
                val xFrac = (p.xFrac + sin((confettiPhase * 2f * PI + p.initialAngle).toDouble()).toFloat() * 0.018f + p.driftX)
                    .coerceIn(0.03f, 0.97f)
                val cx = size.width * xFrac
                val cy = size.height * (0.06f + yFrac * 0.68f)
                val c = colors[p.colorIndex % colors.size]

                if (p.isCircle) {
                    drawCircle(
                        color = c.copy(alpha = 0.90f),
                        radius = (p.widthDp * 0.52f).dp.toPx(),
                        center = Offset(cx, cy)
                    )
                } else {
                    rotate(degrees = p.initialAngle + confettiPhase * p.spinSpeed, pivot = Offset(cx, cy)) {
                        val w = p.widthDp.dp.toPx()
                        val h = p.heightDp.dp.toPx()
                        drawRoundRect(
                            color = c.copy(alpha = 0.90f),
                            topLeft = Offset(cx - w / 2f, cy - h / 2f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }
        }

        // Layer 3: Responsive Foreground Hero + Slide-Up Card + Footer
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val isVeryShort = maxHeight < 580.dp
            val isCompactHeight = maxHeight < 700.dp
            val heroResponsiveFactor = when {
                isVeryShort -> 0.72f
                isCompactHeight -> 0.86f
                else -> 1f
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .then(if (isVeryShort) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = 20.dp, vertical = if (isCompactHeight) 10.dp else 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (isVeryShort) Arrangement.spacedBy(12.dp) else Arrangement.SpaceBetween
            ) {
                if (!isCompactHeight) {
                    Spacer(Modifier.height(12.dp))
                }

                // Centerpiece Hero with Spring Bounce-In + Responsive Scaling
                Box(
                    modifier = Modifier
                        .then(if (isVeryShort) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth())
                        .scale(heroScale.value * heroResponsiveFactor),
                    contentAlignment = Alignment.Center
                ) {
                    when (event) {
                        is CelebrationEvent.Four -> FourHeroCenterpiece(event)
                        is CelebrationEvent.Six -> SixHeroCenterpiece(event)
                        is CelebrationEvent.Wicket -> WicketHeroCenterpiece(event)
                        is CelebrationEvent.Fifty -> FiftyHeroCenterpiece(event)
                        is CelebrationEvent.FreeHit -> FreeHitHeroCenterpiece(event)
                        is CelebrationEvent.MatchWon -> MatchWonHeroCenterpiece(event)
                    }
                }

                // Bottom Slide-Up Summary Card + Action/Drain Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (cardSlide.value * 56f).dp)
                        .alpha(1f - cardSlide.value * 0.7f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 18.dp)
                ) {
                when (event) {
                    is CelebrationEvent.Four -> FourSummaryCard(event, config)
                    is CelebrationEvent.Six -> SixSummaryCard(event, config)
                    is CelebrationEvent.Wicket -> WicketSummaryCard(event, config)
                    is CelebrationEvent.Fifty -> FiftySummaryCard(event, config)
                    is CelebrationEvent.FreeHit -> FreeHitSummaryCard(event, config)
                    is CelebrationEvent.MatchWon -> MatchWonSummaryCard(event, config)
                }

                if (event is CelebrationEvent.MatchWon) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onShareResult,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MasterAmber,
                                contentColor = Color(0xFF1A1100)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("celebration_share_result_button")
                        ) {
                            Text(
                                text = "Share result",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenScorecard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF0E1612),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("celebration_scorecard_button")
                        ) {
                            Text(
                                text = "Scorecard",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                    ) {
                        Text(
                            text = config.footerPrompt ?: "Tap anywhere to continue",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        // Draining 3-second progress bar
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(drainProgress.value.coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(config.primaryColor.copy(alpha = 0.78f))
                            )
                        }
                    }
                }
            }
        }
    }
}
}

// =========================================================================
// HERO CENTERPIECES (PAGES 1 - 5)
// =========================================================================

@Composable
private fun FourHeroCenterpiece(event: CelebrationEvent.Four) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (event.isMasterOver) {
            MasterOver2xPill()
        } else {
            Text(
                text = "BOUNDARY",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.5.sp,
                    fontSize = 14.sp
                ),
                color = SkyBoundary
            )
        }

        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "4",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 152.sp,
                    lineHeight = 146.sp
                ),
                color = SkyBoundary
            )
            if (event.isMasterOver) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF141914),
                    border = BorderStroke(1.6.dp, MasterAmber),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 34.dp, y = 10.dp)
                ) {
                    Text(
                        text = "+${event.runsAwarded}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MasterAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = SkyBoundary
        ) {
            Text(
                text = "F O U R !",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.5.sp,
                    fontSize = 20.sp
                ),
                color = Color(0xFF061522),
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun SixHeroCenterpiece(event: CelebrationEvent.Six) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (event.isMasterOver) {
            MasterOver2xPill()
        } else {
            Text(
                text = "MAXIMUM",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.5.sp,
                    fontSize = 14.sp
                ),
                color = ElectricLime
            )
        }

        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "6",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 158.sp,
                    lineHeight = 152.sp
                ),
                color = ElectricLime
            )
            if (event.isMasterOver) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF141914),
                    border = BorderStroke(1.8.dp, MasterAmber),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 40.dp, y = 12.dp)
                ) {
                    Text(
                        text = "+${event.runsAwarded}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp
                        ),
                        color = MasterAmber,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = ElectricLime
        ) {
            Text(
                text = "S I X !",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.5.sp,
                    fontSize = 20.sp
                ),
                color = ElectricLimeInk,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun MasterOver2xPill() {
    Surface(
        shape = RoundedCornerShape(50),
        color = MasterAmber
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = Color(0xFF1A1100),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "MASTER OVER · 2×",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                ),
                color = Color(0xFF1A1100)
            )
        }
    }
}

@Composable
private fun WicketHeroCenterpiece(event: CelebrationEvent.Wicket) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Custom Canvas Flying Stumps, Bails & Cricket Ball (Page 3)
        Canvas(modifier = Modifier.size(width = 160.dp, height = 132.dp)) {
            val stumpColor = Color(0xFFF3F6F3)
            val strokeW = 11.dp.toPx()
            val topY = size.height * 0.28f
            val botY = size.height * 0.94f

            // Left stump (straight)
            drawLine(
                color = stumpColor,
                start = Offset(size.width * 0.30f, topY),
                end = Offset(size.width * 0.30f, botY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            // Middle stump (tilted left)
            drawLine(
                color = stumpColor,
                start = Offset(size.width * 0.43f, topY),
                end = Offset(size.width * 0.51f, botY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
            // Off stump (knocked back to right)
            drawLine(
                color = stumpColor,
                start = Offset(size.width * 0.77f, topY + 4.dp.toPx()),
                end = Offset(size.width * 0.65f, botY),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )

            // Flying coral-red bails
            drawLine(
                color = CoralWicket,
                start = Offset(size.width * 0.23f, size.height * 0.16f),
                end = Offset(size.width * 0.40f, size.height * 0.06f),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = CoralWicket,
                start = Offset(size.width * 0.57f, size.height * 0.04f),
                end = Offset(size.width * 0.73f, size.height * 0.12f),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Small amber impact sparks
            drawLine(
                color = MasterAmber,
                start = Offset(size.width * 0.16f, size.height * 0.23f),
                end = Offset(size.width * 0.23f, size.height * 0.26f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = MasterAmber,
                start = Offset(size.width * 0.76f, size.height * 0.19f),
                end = Offset(size.width * 0.80f, size.height * 0.13f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Coral-red cricket ball impacting top of off stump
            val ballCenter = Offset(size.width * 0.75f, size.height * 0.36f)
            val ballR = 13.dp.toPx()
            drawCircle(color = CoralWicket, radius = ballR, center = ballCenter)
            drawArc(
                color = Color(0xFF470B12),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(ballCenter.x - ballR * 1.15f, ballCenter.y - ballR * 0.7f),
                size = Size(ballR * 1.1f, ballR * 1.4f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFF470B12),
                startAngle = 125f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(ballCenter.x + ballR * 0.05f, ballCenter.y - ballR * 0.7f),
                size = Size(ballR * 1.1f, ballR * 1.4f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Text(
            text = "OUT!",
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 72.sp,
                lineHeight = 72.sp
            ),
            color = CoralWicket
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = CoralWicket
        ) {
            Text(
                text = event.dismissalBadge.uppercase(Locale.US),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.2.sp
                ),
                color = Color(0xFF1F0609),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun FiftyHeroCenterpiece(event: CelebrationEvent.Fifty) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "MILESTONE",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.5.sp,
                fontSize = 13.sp
            ),
            color = MasterAmber
        )

        // Glowing Electric Lime Ring with 12-o'clock amber dot (Page 5)
        Box(
            modifier = Modifier.size(196.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 5.dp.toPx()
                val radius = size.minDimension / 2f - stroke
                drawCircle(
                    color = ElectricLime,
                    radius = radius,
                    style = Stroke(width = stroke)
                )
                // Top amber milestone node
                drawCircle(
                    color = MasterAmber,
                    radius = 7.dp.toPx(),
                    center = Offset(size.width / 2f, stroke)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "50",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 86.sp,
                        lineHeight = 84.sp
                    ),
                    color = ElectricLime
                )
                if (event.isNotOut) {
                    Text(
                        text = "NOT OUT",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.5.sp
                        ),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = ElectricLime
        ) {
            Text(
                text = "F I F T Y !",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.5.sp,
                    fontSize = 20.sp
                ),
                color = ElectricLimeInk,
                modifier = Modifier.padding(horizontal = 30.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun MatchWonHeroCenterpiece(event: CelebrationEvent.MatchWon) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (event.isTie) "THRILLER FINISH" else "WINNER WINNER",
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.2.sp,
                fontSize = 13.sp
            ),
            color = MasterAmber
        )

        // Custom Drawn Golden Trophy Cup with Star Emblem (Page 4)
        Canvas(modifier = Modifier.size(width = 138.dp, height = 114.dp)) {
            val gold = MasterAmber
            val goldDark = Color(0xFFD68D18)
            val w = size.width
            val h = size.height

            // Left handle
            drawArc(
                color = gold,
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.08f, h * 0.14f),
                size = Size(w * 0.28f, h * 0.34f),
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Right handle
            drawArc(
                color = gold,
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.64f, h * 0.14f),
                size = Size(w * 0.28f, h * 0.34f),
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Cup body
            val cupPath = Path().apply {
                moveTo(w * 0.22f, h * 0.10f)
                lineTo(w * 0.78f, h * 0.10f)
                lineTo(w * 0.73f, h * 0.48f)
                cubicTo(w * 0.70f, h * 0.66f, w * 0.58f, h * 0.70f, w * 0.50f, h * 0.70f)
                cubicTo(w * 0.42f, h * 0.70f, w * 0.30f, h * 0.66f, w * 0.27f, h * 0.48f)
                close()
            }
            drawPath(path = cupPath, color = gold)

            // Stem
            drawRect(
                color = goldDark,
                topLeft = Offset(w * 0.43f, h * 0.68f),
                size = Size(w * 0.14f, h * 0.14f)
            )
            // Pedestal upper step
            drawRoundRect(
                color = gold,
                topLeft = Offset(w * 0.31f, h * 0.79f),
                size = Size(w * 0.38f, h * 0.09f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            // Pedestal base
            drawRoundRect(
                color = goldDark,
                topLeft = Offset(w * 0.24f, h * 0.87f),
                size = Size(w * 0.52f, h * 0.10f),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )

            // Center 5-point star cutout
            val starCenter = Offset(w * 0.50f, h * 0.36f)
            val outerR = w * 0.12f
            val innerR = outerR * 0.46f
            val starPath = Path().apply {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val angle = (i * 36.0 - 90.0) * PI / 180.0
                    val sx = starCenter.x + (cos(angle) * r).toFloat()
                    val sy = starCenter.y + (sin(angle) * r).toFloat()
                    if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
                }
                close()
            }
            drawPath(path = starPath, color = Color(0xFF472C00))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = event.headlineTeam.uppercase(Locale.US),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 48.sp,
                    lineHeight = 46.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (event.isTie) "TIED!" else "WIN!",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 48.sp,
                    lineHeight = 46.sp
                ),
                color = MasterAmber,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = event.resultSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.Center
        )
    }
}

// =========================================================================
// BOTTOM SLIDE-UP SUMMARY CARDS (PAGES 1 - 5)
// =========================================================================

@Composable
private fun FourSummaryCard(event: CelebrationEvent.Four, config: CelebrationConfig) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E1614),
        border = BorderStroke(1.dp, config.cardBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PlayerAvatarBadge(
                name = event.batterName,
                accentColor = SkyBoundary,
                size = 48.dp,
                shape = RoundedCornerShape(14.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = event.batterName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = (if (event.isMasterOver) "Master over four" else "Cracking boundary") +
                        " · ${event.batterRuns} (${event.batterBalls})",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = ordinalLabel(event.foursCount.coerceAtLeast(1)),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp
                    ),
                    color = SkyBoundary
                )
                Text(
                    text = "four today",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.58f)
                )
            }
        }
    }
}

@Composable
private fun SixSummaryCard(event: CelebrationEvent.Six, config: CelebrationConfig) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E1612),
        border = BorderStroke(1.dp, config.cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerAvatarBadge(
                    name = event.batterName,
                    accentColor = ElectricLime,
                    solid = true,
                    onSolidColor = ElectricLimeInk,
                    size = 48.dp,
                    shape = RoundedCornerShape(14.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = event.batterName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = (if (event.isMasterOver) "2× Master over six" else "Clean maximum") +
                            " · ${event.batterRuns} (${event.batterBalls})",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SixStatTile(
                    value = event.sixesCount.toString(),
                    label = "sixes",
                    valueColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
                SixStatTile(
                    value = event.strikeRate.toString(),
                    label = "strike rate",
                    valueColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
                SixStatTile(
                    value = event.thirdStatValue,
                    label = event.thirdStatLabel,
                    valueColor = ElectricLime,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SixStatTile(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF151E19)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                ),
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WicketSummaryCard(event: CelebrationEvent.Wicket, config: CelebrationConfig) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF121614),
        border = BorderStroke(1.dp, config.cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerAvatarBadge(
                    name = event.batterName,
                    accentColor = CoralWicket,
                    size = 46.dp,
                    shape = RoundedCornerShape(14.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                append(event.batterName)
                            }
                            if (event.dismissalDetail.isNotBlank()) {
                                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.Medium)) {
                                    append("  ${event.dismissalDetail}")
                                }
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = event.batterScoreLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Partnership broken",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
                Text(
                    text = "${event.partnershipRuns} runs",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun FiftySummaryCard(event: CelebrationEvent.Fifty, config: CelebrationConfig) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E1612),
        border = BorderStroke(1.dp, config.cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerAvatarBadge(
                    name = event.batterName,
                    accentColor = ElectricLime,
                    solid = true,
                    onSolidColor = ElectricLimeInk,
                    size = 48.dp,
                    shape = RoundedCornerShape(14.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${event.batterName} raises the bat",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${event.batterRuns}* off ${event.batterBalls} balls · ${event.sixesCount} sixes",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF231A0C),
                border = BorderStroke(1.dp, MasterAmber.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = MasterAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Fifty club · milestone badge unlocked",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MasterAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchWonSummaryCard(event: CelebrationEvent.MatchWon, config: CelebrationConfig) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E1411),
        border = BorderStroke(1.dp, config.cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = event.winnerTeamName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = event.winnerScore,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MasterAmber
                    )
                    Text(
                        text = event.winnerOvers,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Color.White.copy(alpha = 0.58f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = event.runnerUpTeamName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = event.runnerUpScore,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = event.runnerUpOvers,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = Color.White.copy(alpha = 0.50f)
                    )
                }
            }

            if (!event.mvpName.isNullOrBlank()) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MasterAmber
                    ) {
                        Text(
                            text = "MVP",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(0xFF1A1100),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = event.mvpName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!event.mvpSummary.isNullOrBlank()) {
                        Text(
                            text = event.mvpSummary,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeHitHeroCenterpiece(event: CelebrationEvent.FreeHit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (event.isMasterOver) {
            MasterOver2xPill()
        } else {
            Text(
                text = "NO BALL · NEXT BALL",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.2.sp,
                    fontSize = 13.sp
                ),
                color = MasterAmber
            )
        }

        Surface(
            shape = CircleShape,
            color = Color(0xFF23190A),
            border = BorderStroke(3.dp, MasterAmber),
            modifier = Modifier.size(116.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "Free Hit",
                    tint = MasterAmber,
                    modifier = Modifier.size(66.dp)
                )
            }
        }

        Text(
            text = "FREE HIT!",
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 68.sp,
                lineHeight = 66.sp
            ),
            color = MasterAmber
        )

        Surface(
            shape = RoundedCornerShape(50),
            color = MasterAmber
        ) {
            Text(
                text = "N O   B A L L  ·  +${event.runsAwarded}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.8.sp
                ),
                color = Color(0xFF1A1100),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun FreeHitSummaryCard(event: CelebrationEvent.FreeHit, config: CelebrationConfig) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF14110B),
        border = BorderStroke(1.dp, config.cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerAvatarBadge(
                    name = event.bowlerName.ifBlank { "Bowler" },
                    accentColor = MasterAmber,
                    solid = true,
                    onSolidColor = Color(0xFF1A1100),
                    size = 46.dp,
                    shape = RoundedCornerShape(14.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${event.bowlerName.ifBlank { "Bowler" }} bowled a No Ball",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "+${event.runsAwarded} runs added" + if (event.isMasterOver) " · 2× Master Over" else " · Extra delivery",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF231A0C),
                border = BorderStroke(1.dp, MasterAmber.copy(alpha = 0.30f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = MasterAmber,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Next ball is a Free Hit · Only Run Out counts",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MasterAmber
                    )
                }
            }
        }
    }
}

private fun ordinalLabel(n: Int): String {
    val mod100 = n % 100
    if (mod100 in 11..13) return "${n}th"
    return when (n % 10) {
        1 -> "${n}st"
        2 -> "${n}nd"
        3 -> "${n}rd"
        else -> "${n}th"
    }
}
