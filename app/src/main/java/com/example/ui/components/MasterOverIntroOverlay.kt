package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val IntroBg = Color(0xFF0E0A03)
private val IntroGold = Color(0xFFFFB838)
private val IntroGoldInk = Color(0xFF1A1102)
private val IntroCardBg = Color(0xFF1A1308)
private val IntroCardBorder = Color(0xFF3E2D13)
private val IntroMuted = Color(0xFFA99778)
private val IntroCream = Color(0xFFFFFAF0)

@Composable
fun MasterOverIntroOverlay(
    snapshot: MatchSnapshot,
    active: InningsState,
    onFinish: () -> Unit
) {
    BackHandler(onBack = onFinish)

    val multiplier = snapshot.match.masterOverRunMultiplier.coerceIn(2, 5)
    val wicketPenalty = snapshot.match.masterOverWicketPenalty
    val overNumber = (active.completedOvers + 1).coerceAtMost(active.totalOversLimit)
    val ballsLeft = (6 - active.ballsInCurrentOver).coerceAtLeast(1)
    val maxPossibleRuns = ballsLeft * 6 * multiplier

    val multiplierWord = when (multiplier) {
        2 -> "double"
        3 -> "triple"
        4 -> "quadruple"
        else -> "${multiplier}×"
    }

    val countdownProgress = remember { Animatable(0f) }
    val badgeScale = remember { Animatable(0.65f) }

    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    LaunchedEffect(Unit) {
        countdownProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3000, easing = LinearEasing)
        )
        onFinish()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "master_intro_fx")
    val raysRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sunburst_rays"
    )
    val tickerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "marquee_ticker"
    )
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    val remainingSeconds = ceil((1f - countdownProgress.value) * 3f).toInt().coerceIn(1, 3)

    val bowlerName = active.currentBowler.ifBlank { "Bowler" }
    val strikerName = active.striker.ifBlank { "Striker" }
    val bowlerInitials = bowlerName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "MO" }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(IntroBg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinish
            )
            .testTag("master_over_intro_overlay")
    ) {
        val isCompactHeight = maxHeight < 680.dp

        // Sunburst radial rays & warm golden glow emanating behind the lightning emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * (if (isCompactHeight) 0.27f else 0.29f))
            val maxRadius = hypot(size.width, size.height) * 0.75f
            val rayCount = 24
            val stepDeg = 360f / rayCount

            for (i in 0 until rayCount) {
                if (i % 2 != 0) continue
                val startAngle = (i * stepDeg + raysRotation) * (PI / 180.0)
                val endAngle = ((i + 0.56f) * stepDeg + raysRotation) * (PI / 180.0)
                val path = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(
                        center.x + (cos(startAngle) * maxRadius).toFloat(),
                        center.y + (sin(startAngle) * maxRadius).toFloat()
                    )
                    lineTo(
                        center.x + (cos(endAngle) * maxRadius).toFloat(),
                        center.y + (sin(endAngle) * maxRadius).toFloat()
                    )
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            IntroGold.copy(alpha = 0.22f),
                            IntroGold.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxRadius * 0.72f
                    )
                )
            }

            // Soft central radial glow behind the gold lightning emblem
            val glowRadius = size.width * 0.44f * haloPulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IntroGold.copy(alpha = 0.34f),
                        IntroGold.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Full-Bleed Marquee Ticker Strip
            MasterOverMarqueeStrip(
                multiplier = multiplier,
                phase = tickerPhase
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Hero Golden Lightning Badge
                Surface(
                    modifier = Modifier
                        .size(if (isCompactHeight) 84.dp else 104.dp)
                        .scale(badgeScale.value),
                    shape = RoundedCornerShape(if (isCompactHeight) 22.dp else 28.dp),
                    color = IntroGold,
                    shadowElevation = 18.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Master Over active",
                            tint = IntroGoldInk,
                            modifier = Modifier.size(if (isCompactHeight) 50.dp else 62.dp)
                        )
                    }
                }

                Spacer(Modifier.height(if (isCompactHeight) 16.dp else 24.dp))

                // Stacked Display Headline: MASTER / OVER
                val titleSize = if (isCompactHeight) 52.sp else 64.sp
                Text(
                    text = "MASTER",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = titleSize,
                        lineHeight = titleSize * 0.92f,
                        letterSpacing = 2.sp
                    ),
                    color = IntroCream
                )
                Text(
                    text = "OVER",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = titleSize,
                        lineHeight = titleSize * 0.92f,
                        letterSpacing = 2.sp
                    ),
                    color = IntroGold
                )

                Spacer(Modifier.height(if (isCompactHeight) 12.dp else 18.dp))

                // Multiplier Rules Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF1D1508),
                    border = BorderStroke(1.4.dp, IntroGold.copy(alpha = 0.85f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${multiplier}×",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            ),
                            color = IntroGold
                        )
                        Text(
                            text = "every run counts $multiplierWord",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            ),
                            color = IntroCream
                        )
                    }
                }

                if (wicketPenalty != 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Wicket penalty $wicketPenalty runs",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = IntroMuted
                    )
                }

                Spacer(Modifier.height(if (isCompactHeight) 18.dp else 28.dp))

                // 3 Stat Cards: OVER | NEED (or SCORE) | MAX
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IntroStatCard(
                        label = "OVER",
                        value = "$overNumber of ${active.totalOversLimit}",
                        valueColor = IntroCream,
                        modifier = Modifier.weight(1f)
                    )
                    if (snapshot.runsNeeded != null) {
                        IntroStatCard(
                            label = "NEED",
                            value = snapshot.runsNeeded.toString(),
                            valueColor = IntroGold,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        IntroStatCard(
                            label = "SCORE",
                            value = "${active.totalRuns}/${active.wickets}",
                            valueColor = IntroGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    IntroStatCard(
                        label = "MAX",
                        value = maxPossibleRuns.toString(),
                        valueColor = IntroCream,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Bowler -> Striker Matchup Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = IntroCardBg.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, IntroCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF2B200E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = bowlerInitials,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = IntroGold
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Bowling the master over",
                                style = MaterialTheme.typography.bodySmall,
                                color = IntroMuted
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = IntroCream, fontWeight = FontWeight.Bold)) {
                                        append(bowlerName)
                                    }
                                    withStyle(SpanStyle(color = IntroMuted, fontWeight = FontWeight.Normal)) {
                                        append(" to ")
                                    }
                                    withStyle(SpanStyle(color = IntroCream, fontWeight = FontWeight.SemiBold)) {
                                        append(strikerName)
                                    }
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Bottom Countdown Ring + Tap to Skip
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = if (isCompactHeight) 18.dp else 28.dp, top = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onFinish)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("master_over_intro_skip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 2.5.dp.toPx()
                        val inset = strokePx / 2f
                        drawCircle(
                            color = IntroCardBorder,
                            style = Stroke(width = strokePx)
                        )
                        drawArc(
                            color = IntroGold,
                            startAngle = -90f,
                            sweepAngle = 360f * (1f - countdownProgress.value),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = remainingSeconds.toString(),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = IntroCream
                    )
                }
                Text(
                    text = "Starting… tap to skip",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp
                    ),
                    color = IntroCream.copy(alpha = 0.92f)
                )
            }
        }
    }
}

@Composable
private fun MasterOverMarqueeStrip(
    multiplier: Int,
    phase: Float
) {
    val segment = "MASTER OVER  ·  RUNS × $multiplier  ·  "
    val repeatedText = segment.repeat(8)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(IntroGold)
            .statusBarsPadding()
            .height(34.dp)
            .clipToBounds(),
        contentAlignment = Alignment.CenterStart
    ) {
        Layout(
            content = {
                Text(
                    text = repeatedText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        fontSize = 11.5.sp
                    ),
                    color = IntroGoldInk,
                    maxLines = 1,
                    softWrap = false
                )
            }
        ) { measurables, constraints ->
            val placeable = measurables.first().measure(
                constraints.copy(minWidth = 0, maxWidth = Int.MAX_VALUE)
            )
            val cycleWidth = (placeable.width / 4f).coerceAtLeast(1f)
            val offsetX = -(phase * cycleWidth).roundToInt()
            layout(constraints.maxWidth, placeable.height) {
                placeable.placeRelative(offsetX, 0)
            }
        }
    }
}

@Composable
private fun IntroStatCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = IntroCardBg.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, IntroCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    fontSize = 10.sp
                ),
                color = IntroMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp
                ),
                color = valueColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
