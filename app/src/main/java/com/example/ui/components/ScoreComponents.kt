package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsCricket
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.model.MvpAward
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.isPro
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TurfLogoBadge(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(scoreColors.limeAccent),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = (w * 0.14f).coerceAtLeast(2.2.dp.toPx())
            val ink = scoreColors.onLimeAccent
            // Three wickets + bails (crisp TurfBox mark)
            val x1 = w * 0.22f
            val x2 = w * 0.50f
            val x3 = w * 0.78f
            val topY = h * 0.20f
            val botY = h * 0.88f
            drawLine(ink, Offset(x1, topY), Offset(x1, botY), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(ink, Offset(x2, topY), Offset(x2, botY), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(ink, Offset(x3, topY), Offset(x3, botY), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(ink, Offset(x1 - stroke * 0.35f, topY), Offset(x3 + stroke * 0.35f, topY), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
            drawCircle(ink, radius = stroke * 0.7f, center = Offset(w * 0.86f, h * 0.82f))
        }
    }
}

@Composable
fun TurfSquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = LocalTurfScoreColors.current.surfaceBorder
) {
    if (isPro()) {
        Box(
            modifier = modifier
                .size(48.dp)
                .clip(CircleShape)
                // Plain by default; keep a fill that a screen asked for, like the lime add button.
                .background(if (containerColor == MaterialTheme.colorScheme.surfaceContainer) Color.Transparent else containerColor)
                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription, Modifier.size(24.dp), tint)
        }
        return
    }
    Surface(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun TurfBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = LocalTurfScoreColors.current.surfaceBorder
) {
    TurfSquareIconButton(
        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
        contentDescription = "Back",
        onClick = onClick,
        modifier = modifier,
        tint = tint,
        containerColor = containerColor,
        borderColor = borderColor
    )
}

@Composable
fun PlayerAvatarBadge(
    name: String,
    accentColor: Color,
    size: Dp = 36.dp,
    shape: Shape = RoundedCornerShape(12.dp),
    solid: Boolean = false,
    onSolidColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "P" }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (solid) accentColor else accentColor.copy(alpha = 0.16f)
            )
            .border(
                width = if (solid) 0.dp else 1.dp,
                color = if (solid) Color.Transparent else accentColor.copy(alpha = 0.45f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        val photo = com.example.ui.photos.playerPhoto(name)
        if (photo != null) {
            androidx.compose.foundation.Image(
                bitmap = photo,
                contentDescription = name,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = (size.value * 0.36f).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (solid) onSolidColor else accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BallEventPill(
    ball: BallEntity,
    size: Dp = 34.dp,
    masterOverWicketPenalty: Int = -10,
    masterOverRunMultiplier: Int = 2,
    shape: Shape = CircleShape
) {
    val scoreColors = LocalTurfScoreColors.current
    val extra = ExtraType.fromCode(ball.extraType)

    val label = when {
        ball.isManualOverAdvance || extra == ExtraType.MANUAL_OVER -> "OV"
        ball.isWicket && extra == ExtraType.NONE && ball.runsScored == 0 -> "W"
        ball.isMasterOver && extra == ExtraType.NONE && !ball.isWicket && ball.runsScored > 0 ->
            (ball.runsScored * masterOverRunMultiplier.coerceIn(1, 5)).toString()
        else -> CricketEngine.formatBallPill(ball, masterOverWicketPenalty)
    }

    val isSix = !ball.isWicket && ball.runsScored == 6 && (extra == ExtraType.NONE || extra == ExtraType.NO_BALL)
    val isFour = !ball.isWicket && ball.runsScored == 4 && (extra == ExtraType.NONE || extra == ExtraType.NO_BALL)
    val isExtra = extra == ExtraType.WIDE || extra == ExtraType.NO_BALL

    val (bg, fg, borderColor) = when {
        ball.isManualOverAdvance || extra == ExtraType.MANUAL_OVER ->
            Triple(scoreColors.turfContainer, scoreColors.turfAccent, scoreColors.turfAccent.copy(alpha = 0.5f))
        ball.isWicket ->
            Triple(scoreColors.wicketAccent, MaterialTheme.colorScheme.onError, scoreColors.wicketAccent)
        isSix ->
            Triple(scoreColors.sixAccent, scoreColors.sixOnAccent, scoreColors.sixAccent)
        isFour ->
            Triple(scoreColors.fourContainer, scoreColors.fourAccent, scoreColors.fourAccent.copy(alpha = 0.55f))
        isExtra ->
            Triple(scoreColors.extraContainer, scoreColors.extraAccent, scoreColors.extraAccent.copy(alpha = 0.55f))
        ball.runsScored == 0 ->
            Triple(scoreColors.dotBallSurface, MaterialTheme.colorScheme.onSurfaceVariant, scoreColors.surfaceBorder)
        else ->
            Triple(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface, scoreColors.surfaceBorder)
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (label == "•") "0" else label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = when {
                    label.length >= 4 -> 8.5.sp
                    label.length == 3 -> 9.5.sp
                    else -> 12.sp
                }
            ),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun MiniRunWormSparkline(
    innings1: InningsState,
    innings2: InningsState?,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current

    fun cumulative(inn: InningsState): List<Int> {
        val list = mutableListOf(0)
        var running = 0
        inn.oversHistory.forEach { ov ->
            running = (running + ov.runsInOver).coerceAtLeast(0)
            list.add(running)
        }
        if (inn.currentOverBalls.isNotEmpty()) {
            list.add(inn.totalRuns.coerceAtLeast(0))
        }
        return list
    }

    val s1 = cumulative(innings1)
    val s2 = innings2?.let { cumulative(it) }.orEmpty()
    val maxOvers = max(innings1.totalOversLimit, max(s1.size - 1, s2.size - 1)).coerceAtLeast(1)
    val maxRuns = max(12, max(s1.maxOrNull() ?: 0, s2.maxOrNull() ?: 0) + 4)

    Canvas(modifier = modifier) {
        val padX = 6.dp.toPx()
        val padY = 6.dp.toPx()
        val w = (size.width - padX * 2).coerceAtLeast(1f)
        val h = (size.height - padY * 2).coerceAtLeast(1f)

        // Subtle baseline
        drawLine(
            color = scoreColors.surfaceBorder.copy(alpha = 0.65f),
            start = Offset(padX, padY + h),
            end = Offset(padX + w, padY + h),
            strokeWidth = 1.dp.toPx()
        )

        fun plot(values: List<Int>, color: Color, dashed: Boolean, showGlowDot: Boolean) {
            if (values.size < 2) return
            val pts = values.mapIndexed { idx, v ->
                val x = padX + w * (idx.toFloat() / maxOvers.toFloat()).coerceIn(0f, 1f)
                val y = padY + h * (1f - (v.toFloat() / maxRuns.toFloat()).coerceIn(0f, 1f))
                Offset(x, y)
            }
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = if (dashed) 1.8.dp.toPx() else 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null
                )
            )
            if (showGlowDot) {
                val last = pts.last()
                drawCircle(color = color.copy(alpha = 0.25f), radius = 7.dp.toPx(), center = last)
                drawCircle(color = color, radius = 3.5.dp.toPx(), center = last)
            }
        }

        if (innings2 != null) {
            plot(s1, scoreColors.skyAccent.copy(alpha = 0.7f), dashed = true, showGlowDot = false)
            plot(s2, scoreColors.limeAccent, dashed = false, showGlowDot = true)
        } else {
            plot(s1, scoreColors.limeAccent, dashed = false, showGlowDot = true)
        }
    }
}

@Composable
fun TeamMatchHeaderCard(
    snapshot: MatchSnapshot,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2

    Card(
        modifier = modifier.fillMaxWidth(),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TeamScoreTile(
                    teamName = inn1.battingTeamName,
                    scoreText = "${inn1.totalRuns}/${inn1.wickets}",
                    oversText = "${inn1.oversFormatted}/${inn1.totalOversLimit} ov",
                    accentColor = scoreColors.skyAccent,
                    isActive = snapshot.activeInningsNumber == 1 && !snapshot.isMatchOver,
                    modifier = Modifier.weight(1f)
                )
                TeamScoreTile(
                    teamName = inn2?.battingTeamName ?: inn1.bowlingTeamName,
                    scoreText = if (inn2 != null) "${inn2.totalRuns}/${inn2.wickets}" else "—",
                    oversText = if (inn2 != null) "${inn2.oversFormatted}/${inn2.totalOversLimit} ov" else "Yet to bat",
                    accentColor = scoreColors.limeAccent,
                    isActive = snapshot.activeInningsNumber == 2 && !snapshot.isMatchOver,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = snapshot.resultText,
                style = MaterialTheme.typography.labelLarge,
                color = if (snapshot.isMatchOver) scoreColors.limeAccent else scoreColors.amberAccent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TeamScoreTile(
    teamName: String,
    scoreText: String,
    oversText: String,
    accentColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) accentColor else scoreColors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = teamName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = scoreText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp
                    ),
                    color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = oversText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

/** "Sam (C)" for the captain. */
internal fun withC(name: String, captain: String): String =
    if (captain.isNotBlank() && name.trim().equals(captain.trim(), ignoreCase = true)) "$name (C)" else name

@Composable
fun InningsScorecardContent(
    innings: InningsState,
    modifier: Modifier = Modifier,
    battingCaptain: String = "",
    bowlingCaptain: String = ""
) {
    if (isPro()) {
        ProInningsTables(innings, modifier, battingCaptain, bowlingCaptain)
        return
    }
    val scoreColors = LocalTurfScoreColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Batting Card (Page 13 style)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, scoreColors.surfaceBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BATTER",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TableHeaderCell("R", 32.dp)
                    TableHeaderCell("B", 28.dp)
                    TableHeaderCell("4s", 24.dp)
                    TableHeaderCell("6s", 24.dp)
                    TableHeaderCell("SR", 42.dp)
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                val battedPlayers = innings.batters.filter { it.didBat }
                if (battedPlayers.isEmpty()) {
                    Text(
                        text = "No deliveries bowled yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    battedPlayers.forEachIndexed { idx, batter ->
                        val isNotOut = !batter.isOut
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = withC(batter.name, battingCaptain) + if (isNotOut) "*" else "",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = batter.dismissalText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isNotOut) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TableValueCell(batter.runs.toString(), 32.dp, bold = true)
                            TableValueCell(batter.ballsFaced.toString(), 28.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TableValueCell(batter.fours.toString(), 24.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TableValueCell(
                                batter.sixes.toString(),
                                24.dp,
                                color = if (batter.sixes > 0) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TableValueCell(
                                String.format(Locale.US, "%.0f", batter.strikeRate),
                                42.dp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < battedPlayers.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Extras",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${innings.extras.total} (wd ${innings.extras.wides}, nb ${innings.extras.noBalls}, b ${innings.extras.byes}, lb ${innings.extras.legByes}" +
                            (if (innings.extras.penalties != 0) ", pen ${innings.extras.penalties}" else "") + ")",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val didNotBat = innings.batters.filter { !it.didBat }
                if (didNotBat.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Yet to bat: ${didNotBat.joinToString(", ") { withC(it.name, battingCaptain) }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Bowling Card (Page 13 style)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, scoreColors.surfaceBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BOWLER",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TableHeaderCell("O", 34.dp)
                    TableHeaderCell("R", 34.dp)
                    TableHeaderCell("W", 28.dp)
                    TableHeaderCell("ECON", 46.dp)
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                if (innings.bowlers.isEmpty()) {
                    Text(
                        text = "No overs recorded yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    innings.bowlers.forEachIndexed { idx, bowler ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = withC(bowler.name, bowlingCaptain),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TableValueCell(bowler.oversFormatted, 34.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TableValueCell(bowler.runsConceded.toString(), 34.dp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TableValueCell(
                                bowler.wickets.toString(),
                                28.dp,
                                bold = true,
                                color = if (bowler.wickets > 0) scoreColors.skyAccent else MaterialTheme.colorScheme.onSurface
                            )
                            TableValueCell(
                                String.format(Locale.US, "%.2f", bowler.economyRate),
                                46.dp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < innings.bowlers.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        }
                    }
                }
            }
        }

        // Fall of Wickets Horizontal Timeline (Page 13)
        if (innings.fallOfWickets.isNotEmpty()) {
            FallOfWicketsTimelineCard(innings = innings)
        }
    }
}

@Composable
fun FallOfWicketsTimelineCard(
    innings: InningsState,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val fows = innings.fallOfWickets

    Card(
        modifier = modifier.fillMaxWidth(),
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
                text = "Fall of wickets",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Timeline bar with coral dots
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                val trackY = size.height / 2f
                val leftPad = 14.dp.toPx()
                val rightPad = 14.dp.toPx()
                val trackW = (size.width - leftPad - rightPad).coerceAtLeast(1f)

                drawLine(
                    color = scoreColors.limeAccent.copy(alpha = 0.45f),
                    start = Offset(leftPad, trackY),
                    end = Offset(leftPad + trackW, trackY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val count = fows.size
                fows.forEachIndexed { idx, _ ->
                    val frac = if (count <= 1) 0.5f else idx.toFloat() / (count - 1).toFloat()
                    val cx = leftPad + trackW * frac
                    drawCircle(
                        color = scoreColors.coralAccent.copy(alpha = 0.25f),
                        radius = 8.dp.toPx(),
                        center = Offset(cx, trackY)
                    )
                    drawCircle(
                        color = scoreColors.coralAccent,
                        radius = 4.5.dp.toPx(),
                        center = Offset(cx, trackY)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                fows.take(5).forEach { fow ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${fow.scoreAtFall} · ${fow.overFormatted}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = fow.batterName.substringBefore(" "),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// PAGE 4 — INSIGHTS ANALYTICS CARDS
// =========================================================================

@Composable
fun ChasePressureCard(
    snapshot: MatchSnapshot,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val inn1 = snapshot.innings1
    val inn2 = snapshot.innings2

    val (leftTeam, rightTeam, leftPct) = if (inn2 != null && snapshot.target != null) {
        val target = snapshot.target.coerceAtLeast(1)
        val needed = (target - inn2.totalRuns).coerceAtLeast(0)
        val ballsLeft = inn2.remainingBalls
        val wicketsLeft = (inn2.maxWickets - inn2.wickets).coerceAtLeast(0)
        val chaseWinProb = when {
            snapshot.isMatchOver && inn2.totalRuns >= target -> 100
            snapshot.isMatchOver && inn1.totalRuns > inn2.totalRuns -> 0
            snapshot.isMatchOver -> 50
            needed <= 0 -> 99
            ballsLeft <= 0 || wicketsLeft <= 0 -> 1
            else -> {
                val rrr = (needed * 6.0) / ballsLeft.toDouble()
                val base = 56.0 + (inn2.currentRunRate - rrr) * 4.5 + (wicketsLeft - 2) * 4.0
                base.roundToInt().coerceIn(8, 92)
            }
        }
        Triple(inn2.battingTeamName, inn1.battingTeamName, chaseWinProb)
    } else {
        val crr = inn1.currentRunRate
        val wicketsLeft = (inn1.maxWickets - inn1.wickets).coerceAtLeast(0)
        val battingProb = (50.0 + (crr - 9.0) * 3.0 + (wicketsLeft - 3) * 3.0).roundToInt().coerceIn(25, 78)
        Triple(inn1.battingTeamName, inn1.bowlingTeamName, battingProb)
    }
    val rightPct = (100 - leftPct).coerceIn(0, 100)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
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
                    text = "CHASE PRESSURE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (snapshot.isMatchOver) "Final momentum" else "Live win model",
                    style = MaterialTheme.typography.labelSmall,
                    color = scoreColors.limeAccent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = leftTeam,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$leftPct%",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp
                        ),
                        color = scoreColors.limeAccent
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = rightTeam,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$rightPct%",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp
                        ),
                        color = scoreColors.skyAccent
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (leftPct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(leftPct.toFloat())
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(scoreColors.limeAccent)
                    )
                }
                if (rightPct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(rightPct.toFloat())
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(scoreColors.skyAccent)
                    )
                }
            }
        }
    }
}

@Composable
fun RunsPerOverBarChart(
    innings1: InningsState,
    innings2: InningsState?,
    masterOverMultiplier: Int = 2,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current

    fun overRunsList(inn: InningsState): List<Pair<Int, Boolean>> {
        val list = inn.oversHistory.map { it.runsInOver.coerceAtLeast(0) to it.balls.any { b -> b.isMasterOver } }.toMutableList()
        if (inn.currentOverBalls.isNotEmpty()) {
            list.add(inn.currentOverRuns.coerceAtLeast(0) to inn.currentOverHasMasterBall)
        }
        return list
    }

    val inn1Overs = overRunsList(innings1)
    val inn2Overs = innings2?.let { overRunsList(it) }.orEmpty()
    val totalSlots = max(innings1.totalOversLimit, max(inn1Overs.size, inn2Overs.size)).coerceIn(1, 12)
    val maxVal = max(12, max(inn1Overs.maxOfOrNull { it.first } ?: 0, inn2Overs.maxOfOrNull { it.first } ?: 0))

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Runs per over",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(innings2?.battingTeamName?.substringBefore(" ") ?: innings1.battingTeamName.substringBefore(" "), scoreColors.limeAccent)
                    if (innings2 != null) {
                        LegendDot(innings1.battingTeamName.substringBefore(" "), scoreColors.skyAccent)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (i in 0 until totalSlots) {
                    val primaryData = if (innings2 != null) inn2Overs.getOrNull(i) else inn1Overs.getOrNull(i)
                    val secondaryData = if (innings2 != null) inn1Overs.getOrNull(i) else null
                    val isMaster = (primaryData?.second == true) || (secondaryData?.second == true)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (isMaster) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = scoreColors.amberContainer,
                                border = BorderStroke(1.dp, scoreColors.amberAccent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "${masterOverMultiplier}×",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    ),
                                    color = scoreColors.amberAccent,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                        } else {
                            Spacer(Modifier.height(18.dp))
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val pVal = primaryData?.first ?: 0
                            val pFrac = (pVal.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                            Box(
                                modifier = Modifier
                                    .width(if (secondaryData != null) 10.dp else 16.dp)
                                    .fillMaxHeight(if (primaryData != null) pFrac else 0.06f)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(
                                        when {
                                            primaryData == null -> scoreColors.surfaceBorder.copy(alpha = 0.4f)
                                            primaryData.second -> scoreColors.amberAccent
                                            else -> scoreColors.limeAccent
                                        }
                                    )
                            )
                            if (innings2 != null) {
                                val sVal = secondaryData?.first ?: 0
                                val sFrac = (sVal.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                                Box(
                                    modifier = Modifier
                                        .width(10.dp)
                                        .fillMaxHeight(if (secondaryData != null) sFrac else 0.06f)
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(
                                            if (secondaryData != null) scoreColors.skyAccent.copy(alpha = 0.72f)
                                            else scoreColors.surfaceBorder.copy(alpha = 0.3f)
                                        )
                                )
                            }
                        }

                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "O${i + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScoringWallsHeatmapCard(
    innings: InningsState,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val allBalls = innings.oversHistory.flatMap { it.balls } + innings.currentOverBalls
    val totalBatRuns = allBalls.sumOf { if (ExtraType.fromCode(it.extraType) == ExtraType.NONE) it.runsScored else 0 }.coerceAtLeast(1)

    // Deterministic zone split derived from shot types (boundaries, twos, singles, straight lofted)
    val straightRuns = allBalls.filter { it.runsScored == 6 }.sumOf { it.runsScored }
    val offWallRuns = allBalls.filter { it.runsScored == 4 }.sumOf { it.runsScored }
    val legWallRuns = allBalls.filter { it.runsScored == 2 || it.runsScored == 3 }.sumOf { it.runsScored }
    val backWallRuns = allBalls.filter { it.runsScored == 1 }.sumOf { it.runsScored }

    val q1Pct = ((offWallRuns.toFloat() / totalBatRuns) * 100).roundToInt()
    val q2Pct = ((straightRuns.toFloat() / totalBatRuns) * 100).roundToInt()
    val q3Pct = ((legWallRuns.toFloat() / totalBatRuns) * 100).roundToInt()
    val q4Pct = (100 - q1Pct - q2Pct - q3Pct).coerceAtLeast(0)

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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "SCORING WALLS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, scoreColors.surfaceBorder, RoundedCornerShape(12.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val halfW = size.width / 2f
                    val halfH = size.height / 2f
                    val baseColor = scoreColors.limeAccent

                    drawRect(
                        color = baseColor.copy(alpha = (0.08f + q1Pct / 180f).coerceIn(0.08f, 0.42f)),
                        topLeft = Offset(0f, 0f),
                        size = Size(halfW, halfH)
                    )
                    drawRect(
                        color = baseColor.copy(alpha = (0.08f + q2Pct / 180f).coerceIn(0.08f, 0.45f)),
                        topLeft = Offset(halfW, 0f),
                        size = Size(halfW, halfH)
                    )
                    drawRect(
                        color = baseColor.copy(alpha = (0.08f + q3Pct / 180f).coerceIn(0.08f, 0.42f)),
                        topLeft = Offset(0f, halfH),
                        size = Size(halfW, halfH)
                    )
                    drawRect(
                        color = baseColor.copy(alpha = (0.08f + q4Pct / 180f).coerceIn(0.08f, 0.38f)),
                        topLeft = Offset(halfW, halfH),
                        size = Size(halfW, halfH)
                    )

                    // Grid dividers
                    drawLine(scoreColors.surfaceBorder, Offset(halfW, 0f), Offset(halfW, size.height), strokeWidth = 1.dp.toPx())
                    drawLine(scoreColors.surfaceBorder, Offset(0f, halfH), Offset(size.width, halfH), strokeWidth = 1.dp.toPx())

                    // Center turf pitch strip
                    val pitchW = 12.dp.toPx()
                    val pitchH = 38.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFFD9C398),
                        topLeft = Offset(halfW - pitchW / 2f, halfH - pitchH / 2f),
                        size = Size(pitchW, pitchH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                // Quadrant labels
                Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$q1Pct%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        Text("$q2Pct%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = scoreColors.limeAccent)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$q3Pct%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        Text("$q4Pct%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun LivePartnershipCard(
    innings: InningsState,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val strikerStats = innings.batters.firstOrNull { it.name == innings.striker }
    val nonStrikerStats = innings.batters.firstOrNull { it.name == innings.nonStriker }
    val sRuns = strikerStats?.runs ?: 0
    val nsRuns = nonStrikerStats?.runs ?: 0
    val totalRuns = sRuns + nsRuns
    val totalBalls = (strikerStats?.ballsFaced ?: 0) + (nonStrikerStats?.ballsFaced ?: 0)
    val leftShare = if (totalRuns > 0) (sRuns.toFloat() / totalRuns.toFloat()).coerceIn(0.12f, 0.88f) else 0.5f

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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "LIVE PARTNERSHIP",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "$totalRuns",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "($totalBalls b)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(leftShare)
                        .fillMaxHeight()
                        .background(scoreColors.limeAccent)
                )
                Box(
                    modifier = Modifier
                        .weight((1f - leftShare).coerceAtLeast(0.1f))
                        .fillMaxHeight()
                        .background(scoreColors.skyAccent)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${innings.striker.substringBefore(" ").ifBlank { "Striker" }} $sRuns",
                    style = MaterialTheme.typography.labelSmall,
                    color = scoreColors.limeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${innings.nonStriker.substringBefore(" ").ifBlank { "Solo" }} $nsRuns",
                    style = MaterialTheme.typography.labelSmall,
                    color = scoreColors.skyAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatMiniBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                ),
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, width: Dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun TableValueCell(
    text: String,
    width: Dp,
    bold: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
        ),
        color = color,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width)
    )
}

@Composable
fun HeadToHeadStatsTable(
    innings1: InningsState,
    innings2: InningsState?,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = innings1.battingTeamName,
                    style = MaterialTheme.typography.titleSmall,
                    color = scoreColors.skyAccent,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "TEAM STATS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = innings2?.battingTeamName ?: innings1.bowlingTeamName,
                    style = MaterialTheme.typography.titleSmall,
                    color = scoreColors.limeAccent,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            CompareRow("Runs", innings1.totalRuns.toString(), innings2?.totalRuns?.toString() ?: "—")
            CompareRow("Wickets", innings1.wickets.toString(), innings2?.wickets?.toString() ?: "—")
            CompareRow("Overs", innings1.oversFormatted, innings2?.oversFormatted ?: "—")
            CompareRow(
                "Run Rate",
                String.format(Locale.US, "%.2f", innings1.currentRunRate),
                innings2?.let { String.format(Locale.US, "%.2f", it.currentRunRate) } ?: "—"
            )
            CompareRow("Fours (4s)", innings1.totalFours.toString(), innings2?.totalFours?.toString() ?: "—")
            CompareRow("Sixes (6s)", innings1.totalSixes.toString(), innings2?.totalSixes?.toString() ?: "—")
            CompareRow("Extras", innings1.extras.total.toString(), innings2?.extras?.total?.toString() ?: "—")
        }
    }
}

@Composable
private fun CompareRow(metric: String, left: String, right: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = left,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = metric,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = right,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun RunRateWormChart(
    innings1: InningsState,
    innings2: InningsState?,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current

    fun cumulativeRunsPerOver(inn: InningsState): List<Int> {
        val list = mutableListOf<Int>()
        var running = 0
        inn.oversHistory.forEach { ov ->
            running += ov.runsInOver
            list.add(running.coerceAtLeast(0))
        }
        if (inn.currentOverBalls.isNotEmpty()) {
            list.add(inn.totalRuns.coerceAtLeast(0))
        }
        return list
    }

    val series1 = cumulativeRunsPerOver(innings1)
    val series2 = innings2?.let { cumulativeRunsPerOver(it) }.orEmpty()
    val maxOvers = max(innings1.totalOversLimit, max(series1.size, series2.size)).coerceAtLeast(1)
    val maxRuns = max(12, max(series1.maxOrNull() ?: 0, series2.maxOrNull() ?: 0) + 6)

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val team1Color = scoreColors.skyAccent
    val team2Color = scoreColors.limeAccent

    val compareCaption = if (series2.isNotEmpty()) {
        val ovCount = series2.size
        val inn1AtSame = series1.getOrElse(ovCount - 1) { series1.lastOrNull() ?: 0 }
        "${series2.last()} vs $inn1AtSame after $ovCount"
    } else if (series1.isNotEmpty()) {
        "${series1.last()} after ${series1.size} ov"
    } else {
        "Cumulative"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Run worm",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = compareCaption,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = scoreColors.limeAccent
                )
            }

            if (series1.isEmpty() && series2.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Graph populates live as overs are bowled",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                ) {
                    val leftPad = 10.dp.toPx()
                    val rightPad = 12.dp.toPx()
                    val topPad = 10.dp.toPx()
                    val bottomPad = 12.dp.toPx()
                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val steps = 3
                    for (i in 0..steps) {
                        val y = topPad + chartH * (i.toFloat() / steps)
                        drawLine(
                            color = gridColor.copy(alpha = 0.65f),
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + chartW, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    fun drawSeries(values: List<Int>, lineColor: Color, dashed: Boolean) {
                        if (values.isEmpty()) return
                        val pts = mutableListOf(Offset(leftPad, topPad + chartH))
                        values.forEachIndexed { idx, runTotal ->
                            val x = leftPad + chartW * ((idx + 1).toFloat() / maxOvers.toFloat())
                            val y = topPad + chartH * (1f - (runTotal.toFloat() / maxRuns.toFloat()).coerceIn(0f, 1f))
                            pts.add(Offset(x, y))
                        }

                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                val prev = pts[i - 1]
                                val curr = pts[i]
                                val midX = (prev.x + curr.x) / 2f
                                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                            }
                        }

                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(
                                width = if (dashed) 2.2.dp.toPx() else 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                            )
                        )
                        val endPt = pts.last()
                        drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 8.dp.toPx(), center = endPt)
                        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = endPt)
                    }

                    drawSeries(series1, team1Color, dashed = innings2 != null)
                    drawSeries(series2, team2Color, dashed = false)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(innings1.battingTeamName, team1Color)
                    LegendDot(innings2?.battingTeamName ?: innings1.bowlingTeamName, team2Color)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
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

@Composable
fun MvpBannerCard(
    mvp: MvpAward,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.amberAccent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlayerAvatarBadge(
                name = mvp.playerName,
                accentColor = scoreColors.amberAccent,
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = mvp.playerName,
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
                    text = "${mvp.teamName} · ${mvp.summaryLine}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = "MVP",
                tint = scoreColors.amberAccent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
