package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BallEntity
import com.example.ui.theme.Card
import com.example.ui.theme.LocalTurfScoreColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** 8 zones of 45°, clockwise from straight (top of the circle = towards the bowler). */
object WagonZones {
    const val COUNT = 8

    /** Zone for a tap at (dx, dy) from the centre, y growing downwards. */
    fun zoneAt(dx: Float, dy: Float): Int {
        val deg = (Math.toDegrees(atan2(dx.toDouble(), -dy.toDouble())) + 360.0 + 22.5) % 360.0
        return (deg / 45.0).toInt() % COUNT
    }

    /** Angle in radians (clockwise from up) for a shot in [zone]; [spread] in -1..1 fans shots out inside the zone. */
    fun angle(zone: Int, spread: Float = 0f): Double = (zone * 45.0 + spread * 18.0) * PI / 180.0

    /** True for a ball worth asking "where did it go?": runs off the bat. */
    fun wantsZone(ball: BallEntity): Boolean =
        ball.runsScored > 0 && (ball.extraType == "NONE" || ball.extraType == "NO_BALL")
}

@Composable
private fun shotColor(runs: Int): Color {
    val c = LocalTurfScoreColors.current
    return when {
        runs >= 6 -> c.coralAccent
        runs == 4 -> c.limeAccent
        else -> c.skyAccent
    }
}

/** Shown after a scoring shot when the wagon wheel setting is on. */
@Composable
fun WagonWheelPickerDialog(runs: Int, onPick: (Int) -> Unit, onSkip: () -> Unit) {
    val field = LocalTurfScoreColors.current.turfContainer
    val line = MaterialTheme.colorScheme.outline
    val shot = shotColor(runs)
    AlertDialog(
        onDismissRequest = onSkip,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Where did the $runs go?") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(com.example.ui.theme.plainInPro("↑ Bowler / straight"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .testTag("wagon_wheel_picker")
                        .pointerInput(Unit) {
                            detectTapGestures { p ->
                                onPick(WagonZones.zoneAt(p.x - size.width / 2f, p.y - size.height / 2f))
                            }
                        }
                ) {
                    val r = size.minDimension / 2f
                    drawCircle(field, r)
                    drawCircle(line, r, style = Stroke(2.dp.toPx()))
                    for (z in 0 until WagonZones.COUNT) {
                        val a = WagonZones.angle(z) + PI / 8 // sector borders sit between zone centres
                        drawLine(line, center, center + Offset((sin(a) * r).toFloat(), (-cos(a) * r).toFloat()), 1.dp.toPx())
                    }
                    drawCircle(shot, 6.dp.toPx())
                }
                Text(if (com.example.ui.theme.isPro()) "Keeper" else "Keeper ↓", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onSkip) { Text("Skip") } }
    )
}

/** Wagon wheel of every recorded shot in [balls], with a chip per batter to filter. Hidden when no zones are recorded. */
@Composable
fun WagonWheelCard(balls: List<BallEntity>, modifier: Modifier = Modifier) {
    val shots = balls.filter { it.shotZone >= 0 && it.runsScored > 0 }
    if (shots.isEmpty()) return
    val scoreColors = LocalTurfScoreColors.current
    val batters = shots.map { it.strikerName }.distinct()
    var batter by remember(balls) { mutableStateOf<String?>(null) }
    val shown = shots.filter { batter == null || it.strikerName == batter }
    val colors = mapOf(1 to scoreColors.skyAccent, 4 to scoreColors.limeAccent, 6 to scoreColors.coralAccent)
    val field = scoreColors.turfContainer
    val line = MaterialTheme.colorScheme.outline

    Card(
        modifier = modifier.fillMaxWidth().testTag("wagon_wheel_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Wagon wheel", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = batter == null, onClick = { batter = null }, label = { Text("All") })
                batters.forEach { b -> FilterChip(selected = batter == b, onClick = { batter = b }, label = { Text(b) }) }
            }
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                val r = size.minDimension / 2f
                drawCircle(field, r)
                drawCircle(line, r, style = Stroke(2.dp.toPx()))
                drawCircle(line, r * 0.5f, style = Stroke(1.dp.toPx()))
                shown.forEach { b ->
                    // ponytail: spread is a hash of the ball id so repeat shots to one zone fan out instead of overlapping
                    val spread = ((b.id * 37 % 11).toFloat() / 5f) - 1f
                    val a = WagonZones.angle(b.shotZone, spread)
                    val len = r * when { b.runsScored >= 6 -> 1f; b.runsScored == 4 -> 0.95f; else -> 0.35f + 0.12f * b.runsScored }
                    val color = colors[b.runsScored.coerceAtMost(6).let { if (it in 1..3) 1 else it }] ?: scoreColors.skyAccent
                    drawLine(color, center, center + Offset((sin(a) * len).toFloat(), (-cos(a) * len).toFloat()), 2.5.dp.toPx(), StrokeCap.Round)
                }
                drawCircle(line, 4.dp.toPx())
            }
            Text(
                "${shown.size} shots · ${shown.sumOf { it.runsScored }} runs  ·  blue 1-3, green 4, red 6",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
