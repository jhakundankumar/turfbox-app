package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.SwapHoriz
import com.example.ui.theme.playBorder
import com.example.ui.theme.playContentOn
import com.example.ui.theme.playKeyFill
import com.example.ui.theme.playPressable
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.CricketEngine
import com.example.data.local.BallEntity
import com.example.data.model.ExtraType
import com.example.data.model.InningsState
import com.example.data.model.MatchSnapshot
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.CoralWicket
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SkyBoundary
import java.util.Locale

private val MasterBg = Color(0xFF0E0A03)
private val MasterSurface = Color(0xFF191308)
private val MasterSurfaceHigh = Color(0xFF231A0B)
private val MasterDockBg = Color(0xFF140F06)
private val MasterKeyBg = Color(0xFF1E170B)
private val MasterBorder = Color(0xFF3A2B12)
private val MasterBorderStrong = Color(0xFF5A431B)
private val MasterGold = Color(0xFFFFB838)
private val MasterGoldStripe = Color(0xFFF3A722)
private val MasterGoldInk = Color(0xFF1A1102)
private val MasterCream = Color(0xFFFFFAF0)
private val MasterMutedText = Color(0xFFA99778)
private val MasterWicketInk = Color(0xFF1F0508)

@Composable
fun MasterOverScoringScreen(
    snapshot: MatchSnapshot,
    active: InningsState,
    isLive: Boolean,
    viewerCount: Int,
    broadcastError: String?,
    canUndo: Boolean,
    enabled: Boolean,
    showOverflowMenu: Boolean,
    onToggleOverflow: (Boolean) -> Unit,
    overflowMenuContent: @Composable () -> Unit,
    onBack: () -> Unit,
    onCancelMaster: () -> Unit,
    onShowLiveQr: () -> Unit,
    onToggleMakeLive: () -> Unit,
    p2pActive: Boolean = false,
    onSwapStrike: () -> Unit,
    onChangeBatter: () -> Unit = {},
    onChangeBowler: () -> Unit,
    onRun: (Int) -> Unit,
    onWide: () -> Unit,
    onNoBall: () -> Unit,
    onWicket: () -> Unit,
    onUndo: () -> Unit
) {
    val multiplier = snapshot.match.masterOverRunMultiplier.coerceIn(2, 5)
    val doubleExtras = snapshot.match.masterOverDoubleExtras
    val wicketPenalty = snapshot.match.masterOverWicketPenalty
    val overNumber = (active.completedOvers + 1).coerceAtMost(active.totalOversLimit)
    val ballsLeft = (6 - active.ballsInCurrentOver).coerceAtLeast(0)
    val maxPossibleRuns = ballsLeft * 6 * multiplier

    // Compute exact bonus extra runs earned from the Master Over multiplier in this over
    val bonusExtraRuns = active.currentOverBalls
        .filter { it.isMasterOver && !it.isManualOverAdvance && it.extraType != ExtraType.MANUAL_OVER.code }
        .sumOf { ball ->
            val extra = ExtraType.fromCode(ball.extraType)
            val extraMult = if (doubleExtras) multiplier else 1
            val effectiveRuns = when (extra) {
                ExtraType.BYE, ExtraType.LEG_BYE -> ball.runsScored * extraMult
                else -> ball.runsScored * multiplier
            }
            val effectiveExtra = ball.extraRuns * extraMult
            ((effectiveRuns - ball.runsScored) + (effectiveExtra - ball.extraRuns)).coerceAtLeast(0)
        }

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
    val isStrikerCaptain = active.striker.isNotBlank() && active.striker.equals(battingCaptain, ignoreCase = true)
    val isBowlerCaptain = active.currentBowler.isNotBlank() && active.currentBowler.equals(bowlingCaptain, ignoreCase = true)

    val widePreviewRuns = snapshot.match.wideRunValue * if (doubleExtras) multiplier else 1
    val noBallPreviewRuns = snapshot.match.noBallRunValue * if (doubleExtras) multiplier else 1

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MasterBg)
            .testTag("master_over_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactHeight = maxHeight < 680.dp

        // Warm golden ambient glow near the top score zone
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.16f)
            val radius = size.width * 0.85f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MasterGold.copy(alpha = 0.14f),
                        MasterGold.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
        ) {
            // 1. Diagonal Striped Gold Top Banner (Edge-to-edge with status bar insets)
            MasterOverTopStripeBanner(multiplier = multiplier)

            // 2. Top Navigation Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 8.dp else 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("master_over_back_button"),
                    shape = CircleShape,
                    color = MasterSurface,
                    border = BorderStroke(1.dp, MasterBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = MasterCream,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    val topSubline = if (snapshot.target != null) {
                        "OVER $overNumber  ·  TARGET ${snapshot.target}"
                    } else {
                        "OVER $overNumber  ·  1ST INNINGS"
                    }
                    Text(
                        text = topSubline,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 10.5.sp
                        ),
                        color = MasterMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${snapshot.match.teamAName} vs ${snapshot.match.teamBName}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp
                        ),
                        color = MasterCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    Surface(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable { onToggleOverflow(true) }
                            .testTag("master_over_menu_button"),
                        shape = CircleShape,
                        color = MasterSurface,
                        border = BorderStroke(1.dp, MasterBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Match options",
                                tint = MasterCream,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    overflowMenuContent()
                }
            }

            // 3. Scrollable Main Stage
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 13.dp)
            ) {
                // Hero Score + Solid Gold BONUS Extra Runs Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = active.totalRuns.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (isCompactHeight) 60.sp else 70.sp,
                                    lineHeight = if (isCompactHeight) 60.sp else 70.sp
                                ),
                                color = MasterCream
                            )
                            Text(
                                text = "/${active.wickets}",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactHeight) 44.sp else 52.sp,
                                    lineHeight = if (isCompactHeight) 48.sp else 56.sp
                                ),
                                color = MasterMutedText.copy(alpha = 0.72f),
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }

                        val scoreSubtitle = if (snapshot.runsNeeded != null && snapshot.ballsRemaining != null) {
                            "${active.oversFormatted} ov · Need ${snapshot.runsNeeded} off ${snapshot.ballsRemaining}"
                        } else {
                            "${active.oversFormatted} ov · CRR ${String.format(Locale.US, "%.2f", active.currentRunRate)}"
                        }
                        Text(
                            text = scoreSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.5.sp
                            ),
                            color = MasterMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    // Iconic Solid Gold BONUS Card
                    Surface(
                        modifier = Modifier
                            .widthIn(min = 118.dp)
                            .testTag("master_over_bonus_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = MasterGold,
                        shadowElevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = if (isCompactHeight) 10.dp else 13.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "BONUS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp,
                                    fontSize = 10.sp
                                ),
                                color = MasterGoldInk.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "+$bonusExtraRuns",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (isCompactHeight) 32.sp else 38.sp,
                                    lineHeight = if (isCompactHeight) 34.sp else 40.sp
                                ),
                                color = MasterGoldInk
                            )
                            Text(
                                text = "extra runs",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                ),
                                color = MasterGoldInk.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Active Status Pills (Free Hit / Last Man Standing)
                AnimatedVisibility(visible = active.isFreeHit || active.isLastManActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (active.isFreeHit) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MasterGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, MasterGold)
                            ) {
                                Text(
                                    text = "FREE HIT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MasterGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (active.isLastManActive) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SkyBoundary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, SkyBoundary)
                            ) {
                                Text(
                                    text = "LAST WICKET",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SkyBoundary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // "This over" Master Tracker Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MasterSurface,
                    border = BorderStroke(1.1.dp, MasterBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 12.dp else 15.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 10.dp else 13.dp)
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
                                    text = "This over",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp
                                    ),
                                    color = MasterCream
                                )
                                if (!active.currentOverHasMasterBall) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable(onClick = onCancelMaster)
                                            .testTag("master_over_exit_button"),
                                        shape = RoundedCornerShape(50),
                                        color = MasterSurfaceHigh,
                                        border = BorderStroke(1.dp, MasterBorderStrong)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Cancel Master Over",
                                                tint = MasterMutedText,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "Cancel ${multiplier}×",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                color = MasterMutedText
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = active.currentOverRuns.toString(),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 22.sp
                                ),
                                color = if (active.currentOverRuns < 0) CoralWicket else MasterGold
                            )
                        }

                        // 6 Circular Master Ball Slots (next upcoming ball glows in dashed gold)
                        MasterOverBallsRow(
                            active = active,
                            multiplier = multiplier,
                            wicketPenalty = wicketPenalty
                        )

                        // Master Over Progress Track
                        val progress = (active.ballsInCurrentOver.toFloat() / 6f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF2B2010))
                        ) {
                            if (progress > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(MasterGold)
                                )
                            }
                        }

                        // Footer Stats: Balls left | Max possible runs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$ballsLeft master ${if (ballsLeft == 1) "ball" else "balls"} left",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = MasterMutedText
                            )
                            Text(
                                text = "max possible +$maxPossibleRuns",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = MasterGold.copy(alpha = 0.86f)
                            )
                        }
                    }
                }

                // Compact On-Strike & Bowler Bar (tappable to swap strike / switch bowler)
                val strikerStats = active.batters.firstOrNull { it.name == active.striker }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MasterSurface,
                    border = BorderStroke(1.dp, MasterBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1.15f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onSwapStrike)
                                .padding(vertical = 2.dp)
                                .testTag("swap_strike_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = "ON STRIKE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.9.sp,
                                    fontSize = 10.sp
                                ),
                                color = MasterGold
                            )
                            Text(
                                text = active.striker.ifBlank { "Batter" },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                ),
                                color = MasterCream,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isStrikerCaptain) {
                                MasterCaptainBadge()
                            }
                            if (strikerStats != null) {
                                Text(
                                    text = "${strikerStats.runs}(${strikerStats.ballsFaced})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp
                                    ),
                                    color = MasterMutedText,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Swap strike",
                                tint = MasterGold.copy(alpha = 0.72f),
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Spacer(Modifier.width(4.dp))

                        Surface(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onChangeBatter)
                                .testTag("master_over_change_batter_button"),
                            shape = CircleShape,
                            color = MasterSurfaceHigh,
                            border = BorderStroke(1.dp, MasterBorderStrong)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Change batter",
                                    tint = MasterGold,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onChangeBowler)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("live_bowler_bar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isBowlerCaptain) {
                                MasterCaptainBadge()
                            }
                            Text(
                                text = "${active.currentBowler.ifBlank { "Bowler" }} bowling",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp
                                ),
                                color = MasterMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Warm-Gold Live Broadcast + Same-Bar QR Strip (preserves Wi-Fi Direct / LAN Live & QR access in Master Over)
                MasterLiveBroadcastStrip(
                    isLive = isLive,
                    p2pActive = p2pActive,
                    viewerCount = viewerCount,
                    errorMessage = broadcastError,
                    onShowQr = onShowLiveQr,
                    onToggleLive = onToggleMakeLive
                )

                Spacer(Modifier.height(2.dp))
            }

            // 4. Master Over 3-Row Multiplied Keypad Dock
            MasterOverKeypadDock(
                multiplier = multiplier,
                widePreviewRuns = widePreviewRuns,
                noBallPreviewRuns = noBallPreviewRuns,
                wicketPenalty = wicketPenalty,
                enabled = enabled,
                canUndo = canUndo,
                compact = isCompactHeight,
                onRun = onRun,
                onWide = onWide,
                onNoBall = onNoBall,
                onWicket = onWicket,
                onUndo = onUndo
            )
        }
    }
}

@Composable
private fun MasterOverTopStripeBanner(multiplier: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MasterGold)
            .drawBehind {
                val stripeWidth = 22.dp.toPx()
                val period = stripeWidth * 2f
                val slant = size.height * 0.85f
                var x = -size.height
                while (x < size.width + period) {
                    val path = Path().apply {
                        moveTo(x, size.height)
                        lineTo(x + stripeWidth, size.height)
                        lineTo(x + stripeWidth + slant, 0f)
                        lineTo(x + slant, 0f)
                        close()
                    }
                    drawPath(path = path, color = MasterGoldStripe)
                    x += period
                }
            }
            .statusBarsPadding()
            .height(36.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = MasterGoldInk,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "MASTER OVER  ·  ${multiplier}×",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp,
                    fontSize = 12.5.sp
                ),
                color = MasterGoldInk
            )
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = MasterGoldInk,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MasterOverBallsRow(
    active: InningsState,
    multiplier: Int,
    wicketPenalty: Int
) {
    val balls = active.currentOverBalls
    val emptySlots = (6 - active.ballsInCurrentOver).coerceAtLeast(0)
    val totalSlots = balls.size + emptySlots

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = 8.dp
        val ballSize: Dp = ((maxWidth - gap * 5) / 6f).coerceIn(38.dp, 48.dp)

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
                MasterOverBallCircle(
                    ball = ball,
                    size = ballSize,
                    multiplier = multiplier,
                    wicketPenalty = wicketPenalty
                )
            }
            repeat(emptySlots) { idx ->
                MasterDashedBallSlot(
                    size = ballSize,
                    isNextActiveBall = idx == 0
                )
            }
        }
    }
}

@Composable
private fun MasterOverBallCircle(
    ball: BallEntity,
    size: Dp,
    multiplier: Int,
    wicketPenalty: Int
) {
    val extra = ExtraType.fromCode(ball.extraType)
    val label = when {
        ball.isManualOverAdvance || extra == ExtraType.MANUAL_OVER -> "OV"
        ball.isWicket && extra == ExtraType.NONE && ball.runsScored == 0 -> "W"
        ball.isMasterOver && extra == ExtraType.NONE && !ball.isWicket && ball.runsScored > 0 ->
            (ball.runsScored * multiplier).toString()
        else -> CricketEngine.formatBallPill(ball, wicketPenalty)
    }

    val isSix = !ball.isWicket && ball.runsScored == 6 && (extra == ExtraType.NONE || extra == ExtraType.NO_BALL)
    val isFour = !ball.isWicket && ball.runsScored == 4 && (extra == ExtraType.NONE || extra == ExtraType.NO_BALL)
    val isExtra = extra == ExtraType.WIDE || extra == ExtraType.NO_BALL

    val (bg, fg, border) = when {
        ball.isWicket -> Triple(CoralWicket, MasterWicketInk, CoralWicket)
        isSix -> Triple(MasterGold, MasterGoldInk, MasterGold)
        isFour -> Triple(Color(0xFF2F230E), MasterGold, MasterGold)
        isExtra -> Triple(Color(0xFF281E0E), MasterGold, MasterGold.copy(alpha = 0.6f))
        ball.runsScored == 0 -> Triple(Color(0xFF21190D), MasterMutedText, MasterBorder)
        else -> Triple(MasterSurfaceHigh, MasterCream, MasterBorderStrong)
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.2.dp, border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (label == "•") "0" else label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = when {
                    label.length >= 4 -> 9.sp
                    label.length == 3 -> 10.sp
                    else -> 13.5.sp
                }
            ),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun MasterDashedBallSlot(
    size: Dp,
    isNextActiveBall: Boolean
) {
    Canvas(modifier = Modifier.size(size)) {
        drawCircle(
            color = if (isNextActiveBall) Color(0xFF22190A) else Color(0xFF151007)
        )
        drawCircle(
            color = if (isNextActiveBall) MasterGold else MasterBorderStrong.copy(alpha = 0.72f),
            style = Stroke(
                width = (if (isNextActiveBall) 2.dp else 1.4.dp).toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
            )
        )
    }
}

@Composable
private fun MasterCaptainBadge() {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = MasterGold.copy(alpha = 0.18f),
        border = BorderStroke(0.8.dp, MasterGold.copy(alpha = 0.65f))
    ) {
        Text(
            text = "C",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.sp,
                lineHeight = 10.sp
            ),
            color = MasterGold,
            modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun MasterLiveBroadcastStrip(
    isLive: Boolean,
    p2pActive: Boolean = false,
    viewerCount: Int,
    errorMessage: String?,
    onShowQr: () -> Unit,
    onToggleLive: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("host_live_broadcast_strip"),
        shape = RoundedCornerShape(15.dp),
        color = if (isLive) Color(0xFF2A1412) else MasterSurface,
        border = BorderStroke(
            width = if (isLive) 1.2.dp else 1.dp,
            color = if (isLive) CoralWicket.copy(alpha = 0.65f) else MasterBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLive) CoralWicket.copy(alpha = 0.22f)
                            else MasterGold.copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Podcasts,
                        contentDescription = null,
                        tint = if (isLive) CoralWicket else MasterGold,
                        modifier = Modifier.size(15.dp)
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
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isLive) CoralWicket else MasterCream,
                            maxLines = 1
                        )
                        if (isLive) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF1A110C)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.People,
                                        contentDescription = null,
                                        tint = MasterCream,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "$viewerCount",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = MasterCream
                                    )
                                }
                            }
                        }
                    }
                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralWicket,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = when {
                                isLive && p2pActive -> "Wi-Fi Direct (no router) & LAN · QR for browsers"
                                isLive -> "App auto-discovers · QR for browsers"
                                else -> "Wi-Fi Direct (P2P), Hotspot & Browser QR"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = MasterMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onShowQr)
                            .testTag("make_live_qr_button"),
                        shape = RoundedCornerShape(10.dp),
                        color = MasterSurfaceHigh,
                        border = BorderStroke(1.dp, CoralWicket.copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = "Show live match QR code",
                                tint = MasterCream,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
                Button(
                    onClick = onToggleLive,
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLive) CoralWicket else MasterGold,
                        contentColor = if (isLive) Color.White else MasterGoldInk
                    ),
                    modifier = Modifier.testTag("make_live_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isLive) Icons.Default.StopCircle else Icons.Default.Podcasts,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isLive) "Stop" else "Make Live",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MasterOverKeypadDock(
    multiplier: Int,
    widePreviewRuns: Int,
    noBallPreviewRuns: Int,
    wicketPenalty: Int,
    enabled: Boolean,
    canUndo: Boolean,
    compact: Boolean,
    onRun: (Int) -> Unit,
    onWide: () -> Unit,
    onNoBall: () -> Unit,
    onWicket: () -> Unit,
    onUndo: () -> Unit
) {
    val rowHeight = if (compact) 52.dp else 60.dp
    val bottomRowHeight = if (compact) 50.dp else 56.dp
    val gap = if (compact) 8.dp else 10.dp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = MasterDockBg,
        border = BorderStroke(1.dp, MasterBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            // Row 1: 0 | 1 (=2) | 2 (=4) | 3 (=6)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                MasterKeypadButton(
                    primaryLabel = "0",
                    subLabel = null,
                    containerColor = MasterKeyBg,
                    primaryColor = MasterCream,
                    subColor = MasterMutedText,
                    borderColor = MasterBorder,
                    height = rowHeight,
                    enabled = enabled,
                    onClick = { onRun(0) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_button_0")
                )
                listOf(1, 2, 3).forEach { r ->
                    MasterKeypadButton(
                        primaryLabel = r.toString(),
                        subLabel = "= ${r * multiplier}",
                        containerColor = MasterKeyBg,
                        primaryColor = MasterCream,
                        subColor = MasterMutedText,
                        borderColor = MasterBorder,
                        height = rowHeight,
                        enabled = enabled,
                        onClick = { onRun(r) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("run_button_$r")
                    )
                }
            }

            // Row 2: 4 (=8) | 6 (=12 solid gold!) | WD (=2) | NB (=2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                MasterKeypadButton(
                    primaryLabel = "4",
                    subLabel = "= ${4 * multiplier}",
                    containerColor = Color(0xFF231B0D),
                    primaryColor = MasterGold,
                    subColor = MasterGold.copy(alpha = 0.78f),
                    borderColor = MasterBorderStrong,
                    height = rowHeight,
                    enabled = enabled,
                    onClick = { onRun(4) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_button_4")
                )
                MasterKeypadButton(
                    primaryLabel = "6",
                    subLabel = "= ${6 * multiplier}",
                    containerColor = MasterGold,
                    primaryColor = MasterGoldInk,
                    subColor = MasterGoldInk.copy(alpha = 0.85f),
                    borderColor = MasterGold,
                    height = rowHeight,
                    enabled = enabled,
                    onClick = { onRun(6) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("run_button_6")
                )
                MasterKeypadButton(
                    primaryLabel = "WD",
                    subLabel = "= $widePreviewRuns",
                    containerColor = Color(0xFF231A0C),
                    primaryColor = MasterGold,
                    subColor = MasterGold.copy(alpha = 0.78f),
                    borderColor = MasterBorderStrong,
                    height = rowHeight,
                    enabled = enabled,
                    isCompactLabel = true,
                    onClick = onWide,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_wide_button")
                )
                MasterKeypadButton(
                    primaryLabel = "NB",
                    subLabel = "= $noBallPreviewRuns",
                    containerColor = Color(0xFF231A0C),
                    primaryColor = MasterGold,
                    subColor = MasterGold.copy(alpha = 0.78f),
                    borderColor = MasterBorderStrong,
                    height = rowHeight,
                    enabled = enabled,
                    isCompactLabel = true,
                    onClick = onNoBall,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_noball_button")
                )
            }

            // Row 3: WICKET (coral red) | Undo (warm obsidian)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(bottomRowHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = enabled, onClick = onWicket)
                        .testTag("wicket_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (enabled) CoralWicket else CoralWicket.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "WICKET",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp,
                                fontSize = if (compact) 15.sp else 16.5.sp
                            ),
                            color = MasterWicketInk
                        )
                        if (wicketPenalty != 0) {
                            Text(
                                text = "$wicketPenalty runs",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = MasterWicketInk.copy(alpha = 0.78f)
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(bottomRowHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = canUndo, onClick = onUndo)
                        .testTag("undo_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (canUndo) MasterKeyBg else MasterKeyBg.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (canUndo) MasterBorder else MasterBorder.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo last ball",
                            tint = if (canUndo) MasterCream else MasterMutedText.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Undo",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 15.sp else 16.sp
                            ),
                            color = if (canUndo) MasterCream else MasterMutedText.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MasterKeypadButton(
    primaryLabel: String,
    subLabel: String?,
    containerColor: Color,
    primaryColor: Color,
    subColor: Color,
    borderColor: Color,
    height: Dp,
    enabled: Boolean,
    isCompactLabel: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playFill = playKeyFill(primaryLabel)
    val fill = playFill ?: containerColor
    val primaryInk = if (playFill != null) playContentOn(playFill) else primaryColor
    val subInk = if (playFill != null) playContentOn(playFill) else subColor
    Surface(
        modifier = modifier
            .height(height)
            .playPressable(RoundedCornerShape(16.dp), enabled, onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) fill else fill.copy(alpha = 0.45f),
        border = playBorder(BorderStroke(
            width = 1.dp,
            color = if (enabled) borderColor else borderColor.copy(alpha = 0.35f)
        ))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = primaryLabel,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (isCompactLabel) 15.5.sp else 20.sp,
                    lineHeight = if (isCompactLabel) 17.sp else 22.sp
                ),
                color = if (enabled) primaryInk else primaryInk.copy(alpha = 0.45f)
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        lineHeight = 12.sp
                    ),
                    color = if (enabled) subInk else subInk.copy(alpha = 0.4f)
                )
            }
        }
    }
}
