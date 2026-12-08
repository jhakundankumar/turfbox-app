package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.live.Commentary
import com.example.data.local.BallEntity
import com.example.data.local.MatchEntity
import com.example.data.model.ExtraType
import com.example.data.model.InningsState
import com.example.ui.theme.Button

/** Pick any ball of the innings (newest first), then fix its runs or extra type. */
@Composable
fun EditBallDialog(
    match: MatchEntity,
    innings: InningsState,
    onSave: (ballId: Long, runs: Int, type: ExtraType) -> Unit,
    onDismiss: () -> Unit
) {
    val balls = remember(innings) { Commentary.balls(innings).reversed() }
    var picked by remember { mutableStateOf<BallEntity?>(null) }
    val ball = picked

    if (ball == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Edit a ball") },
            text = {
                if (balls.isEmpty()) Text("No balls bowled in this innings yet.")
                else LazyColumn(Modifier.heightIn(max = 420.dp).testTag("edit_ball_list")) {
                    items(balls, key = { it.id }) { b ->
                        Text(
                            text = Commentary.line(b, match.masterOverRunMultiplier),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { picked = b }
                                .padding(vertical = 10.dp, horizontal = 6.dp)
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
        )
        return
    }

    // Only types with the same legality: switching legal <-> re-bowled would renumber every later ball.
    val allowedTypes = ExtraType.values().filter {
        it != ExtraType.MANUAL_OVER && isLegal(match, it) == ball.isLegalDelivery
    }
    var runs by remember(ball.id) { mutableIntStateOf(ball.runsScored) }
    var type by remember(ball.id) { mutableStateOf(ExtraType.fromCode(ball.extraType)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Ball ${ball.overNumber}.${ball.ballInOver}: ${ball.strikerName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Runs off the bat / ran", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..6).forEach { r ->
                        FilterChip(selected = runs == r, onClick = { runs = r }, label = { Text("$r") },
                            modifier = Modifier.testTag("edit_ball_runs_$r"))
                    }
                }
                Text("Ball type", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    allowedTypes.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                if (ball.isWicket) {
                    Text("The wicket stays as recorded. Use Undo to remove a wrong wicket.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(ball.id, runs, type); onDismiss() }, modifier = Modifier.testTag("edit_ball_save")) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = { picked = null }) { Text("Back") } }
    )
}

private fun isLegal(match: MatchEntity, t: ExtraType): Boolean = when (t) {
    ExtraType.WIDE -> !match.reballOnWide
    ExtraType.NO_BALL -> !match.reballOnNoBall
    ExtraType.MANUAL_OVER -> false
    else -> true
}
