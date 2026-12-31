package com.example.ui.screens

import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.live.CloudBackup
import com.example.data.model.MatchSnapshot
import com.example.data.sync.PhoneSync
import com.example.ui.components.BallEventPill
import com.example.ui.components.TurfBackButton
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.Button
import com.example.ui.theme.Text
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/** Settings row: keep this phone and other phones (Android or iPhone web app) the same. */
@Composable
fun ConnectPhonesRow() {
    val context = LocalContext.current
    val sync = remember(context) { PhoneSync.get(context) }
    val ui by sync.ui.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var askCode by remember { mutableStateOf(false) }
    var askDisconnect by remember { mutableStateOf(false) }

    fun connect(action: suspend () -> String?) {
        if (busy) return
        busy = true
        message = ""
        scope.launch {
            message = action().orEmpty()
            busy = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Connect phones",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        val code = ui.code
        val status = when {
            busy -> "Connecting"
            message.isNotEmpty() -> message
            code == null -> "Keep matches, teams and players the same on Android and iPhone."
            ui.error == "offline" -> "No internet. Changes are kept and sent later."
            ui.error == "gone" -> "This code no longer works. Disconnect, then connect again."
            ui.error == "server" -> "Could not sync. Trying again soon."
            ui.syncedAt > 0L -> "Up to date, ${DateFormat.getTimeFormat(context).format(Date(ui.syncedAt))}"
            else -> "Connecting"
        }
        if (code != null && !busy) {
            Text(
                text = code.chunked(4).joinToString(" "),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("sync_code")
            )
            Text(
                text = "Enter this code on your other phone. Anyone with it can change your matches.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = if (message.isNotEmpty() && !busy) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (code == null || busy) {
                TextButton(enabled = !busy, onClick = { connect { sync.create() } }, modifier = Modifier.testTag("sync_new_code")) {
                    Text("Get a code", fontWeight = FontWeight.Bold)
                }
                TextButton(enabled = !busy, onClick = { askCode = true }, modifier = Modifier.testTag("sync_enter_code")) {
                    Text("I have a code", fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, "TurfBox code to connect phones: $code")
                    context.startActivity(Intent.createChooser(send, "Share code"))
                }) { Text("Share code", fontWeight = FontWeight.Bold) }
                TextButton(onClick = { askDisconnect = true }) { Text("Disconnect", fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (askCode) {
        var input by remember { mutableStateOf("") }
        val clean = CloudBackup.normalize(input)
        AlertDialog(
            onDismissRequest = { askCode = false },
            title = { Text("Connect to your other phone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Matches, teams and players from both phones are joined. Nothing is deleted.")
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(20) },
                        singleLine = true,
                        label = { Text("12-letter code") },
                        modifier = Modifier.fillMaxWidth().testTag("sync_code_input")
                    )
                }
            },
            confirmButton = {
                Button(enabled = clean.length == 12, onClick = {
                    askCode = false
                    connect { sync.join(clean) }
                }) { Text("Connect", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { askCode = false }) { Text("Cancel") } }
        )
    }

    if (askDisconnect) {
        AlertDialog(
            onDismissRequest = { askDisconnect = false },
            title = { Text("Disconnect this phone?") },
            text = { Text("Everything stays on this phone, but new changes are not shared any more.") },
            confirmButton = {
                Button(onClick = {
                    askDisconnect = false
                    scope.launch { sync.disconnect() }
                }) { Text("Disconnect", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { askDisconnect = false }) { Text("Cancel") } }
        )
    }
}

/** Both phones scored the same match without internet: the user picks which score is right. */
@Composable
fun SyncConflictDialog() {
    val context = LocalContext.current
    val sync = remember(context) { PhoneSync.get(context) }
    val ui by sync.ui.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var later by remember { mutableStateOf<String?>(null) }
    val conflict = ui.conflict ?: return
    if (later == conflict.key) return
    AlertDialog(
        onDismissRequest = { later = conflict.key },
        title = { Text("Which score is right?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${conflict.title} was changed on two phones. The one you do not pick is removed.")
                Text("This phone: ${conflict.thisPhone}", fontWeight = FontWeight.Bold)
                Text("Other phone: ${conflict.otherPhone}", fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            Button(onClick = { scope.launch { sync.choose(conflict.key, thisPhone = true) } }) { Text("Keep this phone") }
        },
        dismissButton = {
            TextButton(onClick = { scope.launch { sync.choose(conflict.key, thisPhone = false) } }) { Text("Keep other phone") }
        }
    )
}

/** This match is being scored on another phone: show it, change nothing. */
@Composable
fun ScoredElsewhereScreen(
    snapshot: MatchSnapshot,
    sync: PhoneSync,
    offline: Boolean,
    onOpenScorecard: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var askTakeOver by remember { mutableStateOf(false) }
    val match = snapshot.match
    val inn = snapshot.activeInnings
    val scheduled = match.status == "SCHEDULED"

    DisposableEffect(sync) {
        sync.watching = true
        onDispose { sync.watching = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TurfBackButton(onClick = onBack)
            Text("${match.teamAName} vs ${match.teamBName}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        }
        Text(
            text = "Scoring is on your other phone",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = (if (scheduled) "This match has not started." else "The score here updates by itself.") +
                if (offline) " No connection now, so it may be old." else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!scheduled) {
            Text(inn.battingTeamName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "${inn.totalRuns}/${inn.wickets}",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("sync_watch_score")
            )
            Text(
                text = "${inn.oversFormatted} of ${inn.totalOversLimit} overs, run rate ${String.format(Locale.US, "%.1f", inn.currentRunRate)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(snapshot.resultText, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            if (!snapshot.isMatchOver) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    inn.currentOverBalls.takeLast(8).forEach {
                        BallEventPill(
                            ball = it,
                            masterOverWicketPenalty = match.masterOverWicketPenalty,
                            masterOverRunMultiplier = match.masterOverRunMultiplier
                        )
                    }
                }
                listOf(inn.striker, inn.nonStriker).filter { it.isNotBlank() }.forEach { name ->
                    val b = inn.batters.firstOrNull { it.name == name }
                    PersonLine(if (name == inn.striker) "$name, on strike" else name, "${b?.runs ?: 0} (${b?.ballsFaced ?: 0})")
                }
                if (inn.currentBowler.isNotBlank()) {
                    val b = inn.bowlers.firstOrNull { it.name == inn.currentBowler }
                    PersonLine("${inn.currentBowler}, bowling", "${b?.wickets ?: 0}/${b?.runsConceded ?: 0}")
                }
            }
        }
        Button(onClick = { askTakeOver = true }, modifier = Modifier.fillMaxWidth().testTag("sync_take_over")) {
            Text("Take over scoring", fontWeight = FontWeight.Bold)
        }
        if (!scheduled) TextButton(onClick = onOpenScorecard, modifier = Modifier.fillMaxWidth()) { Text("Scorecard") }
    }

    if (askTakeOver) {
        AlertDialog(
            onDismissRequest = { askTakeOver = false },
            title = { Text("Score on this phone?") },
            text = { Text("The other phone will stop scoring this match and only show it.") },
            confirmButton = {
                Button(onClick = {
                    askTakeOver = false
                    scope.launch { sync.takeOver(match) }
                }) { Text("Take over", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { askTakeOver = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PersonLine(name: String, figures: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
        Text(figures, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
    }
}
