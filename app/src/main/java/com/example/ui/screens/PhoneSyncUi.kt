package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MatchSnapshot
import com.example.data.sync.ConnectedPhone
import com.example.data.sync.PhoneSync
import com.example.data.sync.PhoneSyncUi
import com.example.data.sync.ShortCode
import com.example.data.sync.SyncCodec
import com.example.data.sync.WatchMatch
import com.example.data.transfer.MatchTransferCodec
import com.example.ui.components.BallEventPill
import com.example.ui.components.TurfBackButton
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.Button
import com.example.ui.theme.Text
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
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
    var editName by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<ConnectedPhone?>(null) }
    var short by remember { mutableStateOf<ShortCode?>(null) }
    var showLong by remember { mutableStateOf(false) }
    LaunchedEffect(short) {
        short?.let { delay(it.until - System.currentTimeMillis()) }
        short = null
    }

    fun connect(action: suspend () -> String?) {
        if (busy) return
        busy = true
        message = ""
        scope.launch {
            message = action().orEmpty()
            busy = false
        }
    }

    suspend fun newNumber(): String? {
        short = sync.shortCode()
        return if (short == null) "Could not get a number. Check your internet, or use the long code." else null
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Connect phones and computers",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        val code = ui.code
        val status = when {
            busy -> "Connecting"
            message.isNotEmpty() -> message
            code == null -> "Keep matches, tournaments, teams, players and photos the same on all your phones and computers."
            ui.error == "offline" -> "No internet. Changes are kept and sent later."
            ui.error == "gone" -> "This phone was removed or the code was stopped. Your matches stay here. To connect again, tap Disconnect and enter the new code."
            ui.error == "server" -> "Could not sync. Trying again soon."
            ui.syncedAt > 0L -> "Up to date, ${DateFormat.getTimeFormat(context).format(Date(ui.syncedAt))}"
            else -> "Connecting"
        }
        // Gone when it is used: then one more phone is connected
        val number = short?.takeIf { it.code == code && ui.phones.size <= it.phones }
        if (number != null && !busy) {
            Text(
                text = "On your other phone or computer: Settings, I have a code. Then enter this number.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = number.number.chunked(3).joinToString(" "),
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("sync_short_code")
            )
            Text(
                text = "Works once, until ${DateFormat.getTimeFormat(context).format(Date(number.until))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (code != null && showLong && !busy) {
            Text(
                text = code.chunked(4).joinToString(" "),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("sync_code")
            )
            Text(
                text = "The long code always works. Anyone with it can change your matches.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = status,
            style = MaterialTheme.typography.bodySmall,
            color = if (message.isNotEmpty() && !busy) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (code != null && number == null && ui.error.isEmpty() && !busy) {
            TextButton(onClick = { connect { newNumber() } }, modifier = Modifier.testTag("sync_short_new")) {
                Text("Connect another device", fontWeight = FontWeight.Bold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (code == null || busy) {
                TextButton(enabled = !busy, onClick = { connect { sync.create() ?: newNumber() } }, modifier = Modifier.testTag("sync_new_code")) {
                    Text("Get a code", fontWeight = FontWeight.Bold)
                }
                TextButton(enabled = !busy, onClick = { askCode = true }, modifier = Modifier.testTag("sync_enter_code")) {
                    Text("I have a code", fontWeight = FontWeight.Bold)
                }
            } else {
                if (!showLong) TextButton(onClick = { showLong = true }, modifier = Modifier.testTag("sync_long_code")) {
                    Text("Use the long code", fontWeight = FontWeight.Bold)
                } else TextButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, "TurfBox code to connect phones: $code")
                    context.startActivity(Intent.createChooser(send, "Share code"))
                }) { Text("Share long code", fontWeight = FontWeight.Bold) }
                TextButton(onClick = { askDisconnect = true }) { Text("Disconnect", fontWeight = FontWeight.Bold) }
            }
        }
        if (code != null) ui.phones.forEach { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = p.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (p.isThis) "This phone" else "Last seen ${DateUtils.getRelativeTimeSpanString(p.seen)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!p.isThis) TextButton(enabled = !busy, onClick = { removing = p }) { Text("Remove", fontWeight = FontWeight.Bold) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (ui.name.isEmpty()) "Your name is not set. Other scorers see it." else "Other scorers see your name: ${ui.name}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { editName = true }, modifier = Modifier.testTag("sync_name")) {
                Text(if (ui.name.isEmpty()) "Add" else "Change", fontWeight = FontWeight.Bold)
            }
        }
    }

    removing?.let { p ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove ${p.name}?") },
            text = { Text("It gets no more changes and cannot change your matches. What it already has stays on it. You get a new code, and your other phones switch to it by themselves.") },
            confirmButton = {
                Button(onClick = {
                    removing = null
                    connect { sync.removePhone(p.id) }
                }) { Text("Remove", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } }
        )
    }

    if (editName) ScorerNameDialog(ui.name, onDismiss = { editName = false }) { name ->
        editName = false
        scope.launch { sync.setName(name) }
    }

    if (askCode) {
        var input by remember { mutableStateOf("") }
        val number = SyncCodec.shortIn(input)
        val clean = SyncCodec.codeIn(input)
        AlertDialog(
            onDismissRequest = { askCode = false },
            title = { Text("Connect to your other device") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Matches, teams and players from both are joined. Nothing is deleted.")
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(200) },
                        singleLine = true,
                        label = { Text("6-digit number or long code") },
                        modifier = Modifier.fillMaxWidth().testTag("sync_code_input")
                    )
                }
            },
            confirmButton = {
                Button(enabled = number != null || clean != null, onClick = {
                    askCode = false
                    connect { if (number != null) sync.joinShort(number) else clean?.let { sync.join(it).problem } }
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

/** Settings row: one link where people can only watch. */
@Composable
fun LetOthersWatchRow() {
    val context = LocalContext.current
    val sync = remember(context) { PhoneSync.get(context) }
    val ui by sync.ui.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Let others watch",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (ui.shareAll) "All your matches are on your page. People with the link can only watch."
                else "Give people one link to see your matches and scorecards. They can only watch.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = { open = true }, modifier = Modifier.testTag("settings_watch")) {
            Text(if (ui.shareAll) "Open" else "Set up", fontWeight = FontWeight.Bold)
        }
    }
    if (open) LetOthersWatchDialog(onDismiss = { open = false })
}

/** The link to the page with all matches, and what is on it. */
@Composable
fun LetOthersWatchDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sync = remember(context) { PhoneSync.get(context) }
    val ui by sync.ui.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    var askStop by remember { mutableStateOf(false) }
    if (choosing) {
        ChooseMatchesDialog(sync, onDismiss = { choosing = false })
        return
    }
    if (askStop) {
        AlertDialog(
            onDismissRequest = { askStop = false },
            title = { Text("Stop sharing new matches?") },
            text = { Text("Matches that are on the page now stay there, or you can hide them all.") },
            confirmButton = {
                Button(onClick = {
                    askStop = false
                    scope.launch { sync.setShareAll(false) }
                }) { Text("Keep them there", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    askStop = false
                    scope.launch { sync.setShareAll(false, hideAll = true) }
                }, modifier = Modifier.testTag("watch_hide_all")) { Text("Hide them all") }
            }
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Let others watch") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("One link for your live, coming and finished matches, with scorecards. It never changes. People can only watch.")
                Text(ui.livePage, fontWeight = FontWeight.Bold)
                Button(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Watch my matches ${ui.livePage}")
                    context.startActivity(Intent.createChooser(send, "Share link"))
                }, modifier = Modifier.fillMaxWidth().testTag("watch_share")) { Text("Share link", fontWeight = FontWeight.Bold) }
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ui.livePage))) }
                }, modifier = Modifier.fillMaxWidth()) { Text("Open page", fontWeight = FontWeight.Bold) }
                SettingsSwitchRow(
                    title = "Share all my matches",
                    subtitle = (if (ui.shareAll) "New matches show on the page by themselves."
                    else "Turn this on and every match shows on the page by itself, old and new, with player names. Now only matches where you tap Make Live are there.") +
                        if (ui.code != null) " Turn it on in each phone you score with." else "",
                    checked = ui.shareAll,
                    onCheckedChange = { on ->
                        askStop = !on
                        if (on) scope.launch { sync.setShareAll(true) }
                    },
                    testTag = "watch_all_switch"
                )
                TextButton(onClick = { choosing = true }, modifier = Modifier.fillMaxWidth().testTag("watch_choose")) {
                    Text("Choose matches", fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", fontWeight = FontWeight.Bold) } }
    )
}

/** Show or hide each match for viewers. */
@Composable
private fun ChooseMatchesDialog(sync: PhoneSync, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var matches by remember { mutableStateOf<List<WatchMatch>?>(null) }
    LaunchedEffect(sync) { matches = sync.watchList() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose matches") },
        text = {
            LazyColumn {
                item { Text("Viewers see the matches that are on.") }
                if (matches?.isEmpty() == true) item { Text("No matches yet.") }
                items(matches.orEmpty(), key = { it.key }) { m ->
                    SettingsSwitchRow(
                        title = m.title,
                        subtitle = DateFormat.getMediumDateFormat(context).format(Date(m.time)) + when (m.status) {
                            "SCHEDULED" -> ", not started"
                            "COMPLETED" -> ", finished"
                            else -> ""
                        },
                        checked = m.shown,
                        onCheckedChange = { on ->
                            matches = matches?.map { if (it.key == m.key) it.copy(shown = on) else it }
                            scope.launch { if (on) sync.setLive(m.key, true) else sync.hide(m.key) }
                        },
                        testTag = "watch_match"
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", fontWeight = FontWeight.Bold) } }
    )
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

/** Another phone wants to score a match this phone is scoring. Also shows short sync messages. */
@Composable
fun ScoreRequestDialog() {
    val context = LocalContext.current
    val sync = remember(context) { PhoneSync.get(context) }
    val ui by sync.ui.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    LaunchedEffect(sync) {
        sync.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }
    val request = ui.request ?: return
    AlertDialog(
        onDismissRequest = {}, // needs an answer
        title = { Text("${request.who.ifEmpty { "Your other phone" }} wants to score") },
        text = { Text("${request.title}. If you allow it, this phone only shows the score.") },
        confirmButton = {
            Button(onClick = { scope.launch { sync.answer(request, allow = true) } }, modifier = Modifier.testTag("sync_allow")) {
                Text("Allow", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = { scope.launch { sync.answer(request, allow = false) } }) { Text("Keep scoring") }
        }
    )
}

@Composable
private fun ScorerNameDialog(name: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var input by remember { mutableStateOf(name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your name") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("The other scorer sees who is scoring.")
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(24) },
                    singleLine = true,
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth().testTag("sync_name_input")
                )
            }
        },
        confirmButton = {
            Button(enabled = input.isNotBlank(), onClick = { onSave(input) }) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Lets another person score this one match, by QR code, link or code. */
@Composable
fun ShareScoringDialog(matchKey: String, title: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sync = remember(context) { PhoneSync.get(context) }
    val ui by sync.ui.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var problem by remember { mutableStateOf("") }
    if (ui.name.isEmpty()) {
        ScorerNameDialog("", onDismiss) { name -> scope.launch { sync.setName(name) } }
        return
    }
    LaunchedEffect(matchKey) { problem = sync.share(matchKey).orEmpty() }
    val shared = ui.shared[matchKey]
    val url = shared?.let { SyncCodec.shareUrl(it.code) }
    val qr = remember(url) { url?.let { MatchTransferCodec.generateQrBitmap(it, sizePx = 480) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share for scoring") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("For $title only. The other person cannot see your other matches, teams or players. One phone scores at a time.")
                if (problem.isNotEmpty()) Text(problem, color = MaterialTheme.colorScheme.error)
                else if (shared == null) Text("Making the link")
                if (shared != null && matchKey !in ui.scoredElsewhere) {
                    Button(onClick = {
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, "You are the next scorer of $title. Open this to start scoring: ${sync.giveUrl(shared.code)}")
                        context.startActivity(Intent.createChooser(send, "Make them the scorer"))
                    }, modifier = Modifier.fillMaxWidth().testTag("sync_give")) { Text("Make them the scorer", fontWeight = FontWeight.Bold) }
                    Text(
                        text = "Whoever opens this link first scores from here, without asking. This phone then only shows the score. Send it to one person.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (qr != null && shared != null) {
                    Text("Or invite them. They ask first, and you tap Allow.")
                    Image(
                        bitmap = qr.asImageBitmap(),
                        contentDescription = "QR code to score this match",
                        modifier = Modifier.size(200.dp).align(Alignment.CenterHorizontally)
                    )
                    Text(
                        text = shared.code.chunked(4).joinToString(" "),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.testTag("sync_share_code")
                    )
                    Text(
                        text = "iPhone: open the link. Android app: Receive a match, then scan this QR or enter the code. To let people only watch, use Make Live.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (shared.mine) {
                        TextButton(onClick = {
                            scope.launch {
                                problem = sync.stopSharing(matchKey).orEmpty()
                                if (problem.isEmpty()) onDismiss()
                            }
                        }) { Text("Stop sharing", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = url != null, onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Score $title with me: $url")
                context.startActivity(Intent.createChooser(send, "Share link"))
            }) { Text("Invite", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

/** Opens a match another person shared for scoring. [scanned]: the code from a QR, or empty to type it. */
@Composable
fun JoinSharedMatchDialog(scanned: String, onDismiss: () -> Unit, onJoined: (Long) -> Unit) {
    val context = LocalContext.current
    val sync = remember(context) { PhoneSync.get(context) }
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf(scanned) }
    var name by remember { mutableStateOf(sync.ui.value.name) }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf("") }
    val code = SyncCodec.codeIn(input)
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Score a shared match") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("You get this one match. Your own matches, teams and players are not sent.")
                if (scanned.isEmpty()) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(200) },
                        singleLine = true,
                        label = { Text("Link or 12-letter code") },
                        modifier = Modifier.fillMaxWidth().testTag("sync_share_input")
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    singleLine = true,
                    label = { Text("Your name") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (busy) Text("Connecting") else if (problem.isNotEmpty()) Text(problem, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(enabled = code != null && name.isNotBlank() && !busy, onClick = {
                busy = true
                scope.launch {
                    sync.setName(name)
                    val result = sync.join(code.orEmpty(), oneOnly = true)
                    if (result.matchId != null) SyncCodec.giverIn(input)?.let { sync.accept(code.orEmpty(), it) }
                    busy = false
                    problem = result.problem.orEmpty()
                    if (result.matchId != null) onJoined(result.matchId)
                    else if (problem.isEmpty()) problem = "This match is not on this phone any more."
                }
            }) { Text("Open match", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") } }
    )
}

/** This match is being scored on another phone: show it, change nothing. */
@Composable
fun ScoredElsewhereScreen(
    snapshot: MatchSnapshot,
    sync: PhoneSync,
    ui: PhoneSyncUi,
    onOpenScorecard: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var askTakeOver by remember { mutableStateOf(false) }
    var starting by remember { mutableStateOf(false) }
    val match = snapshot.match
    val inn = snapshot.activeInnings
    val scheduled = match.status == "SCHEDULED"
    val key = SyncCodec.matchKey(match)
    val who = ui.scoredElsewhere[key].orEmpty().ifEmpty { "Your other phone" }
    val offline = key in ui.offline
    val wish = ui.wish?.takeIf { it.key == key }
    var waited by remember(wish?.since) { mutableStateOf(false) }
    LaunchedEffect(wish?.since) {
        if (wish != null) {
            delay(wish.since + 30_000L - System.currentTimeMillis())
            waited = true
        }
    }
    val asking = wish != null && !wish.refused
    val mayTakeOver = offline || (asking && waited)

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
            text = if (scheduled) "This match has not started" else if (snapshot.isMatchOver) "$who scored this match" else "$who is scoring",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = when {
                scheduled -> "$who saved it. Start it here and this phone scores it."
                wish?.refused == true -> "$who wants to keep scoring."
                asking && mayTakeOver -> "No answer from $who. You can take over now."
                asking -> "Asked $who. Waiting for an answer."
                else -> (if (snapshot.isMatchOver) "To correct it here, ask first." else "The score here updates by itself.") +
                    if (offline) " No connection now, so it may be old." else ""
            },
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
        when {
            scheduled -> Button(
                enabled = !starting,
                onClick = {
                    starting = true
                    scope.launch {
                        try {
                            sync.startHere(key)
                        } finally {
                            starting = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("sync_start_here")
            ) { Text(if (starting) "Checking" else "Start match here", fontWeight = FontWeight.Bold) }
            mayTakeOver -> Button(onClick = { askTakeOver = true }, modifier = Modifier.fillMaxWidth().testTag("sync_take_over")) {
                Text("Take over now", fontWeight = FontWeight.Bold)
            }
            asking -> TextButton(onClick = { scope.launch { sync.cancelAsk() } }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            else -> Button(onClick = { scope.launch { sync.askToScore(key) } }, modifier = Modifier.fillMaxWidth().testTag("sync_ask")) {
                Text("Ask to score", fontWeight = FontWeight.Bold)
            }
        }
        if (!scheduled) TextButton(onClick = onOpenScorecard, modifier = Modifier.fillMaxWidth()) { Text("Scorecard") }
    }

    if (askTakeOver) {
        AlertDialog(
            onDismissRequest = { askTakeOver = false },
            title = { Text("Take over now?") },
            text = { Text("If $who is still scoring without internet, you will be asked which score to keep.") },
            confirmButton = {
                Button(onClick = {
                    askTakeOver = false
                    scope.launch { sync.takeOver(key) }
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
