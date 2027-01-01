package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.engine.Mate
import com.example.data.engine.MateStatus
import com.example.data.engine.TeamText
import com.example.data.engine.TextTeam
import com.example.ui.components.TurfBackButton
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.Button
import com.example.ui.theme.Card
import com.example.ui.theme.Icon
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.OutlinedButton
import com.example.ui.theme.Text
import com.example.ui.viewmodel.SetupViewModel

private fun count(n: Int, what: String) = "$n $what${if (n == 1) "" else "s"}"

/** Paste the teams message, check the players, then go on to overs and toss. Same steps as in the web app. */
@Composable
internal fun MatchTextScreen(viewModel: SetupViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    val text by viewModel.messageText.collectAsStateWithLifecycle()
    val list by viewModel.textTeams.collectAsStateWithLifecycle()
    val known by viewModel.knownNames.collectAsStateWithLifecycle()
    // Names from messages that the user said are a saved player: "krushan" is "Krushna"
    val nicks = remember { context.getSharedPreferences("turfbox_nicks", Context.MODE_PRIVATE) }
    val say = { message: String -> Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
    val teams = list

    if (teams != null) BackHandler { viewModel.setTextTeams(null) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.fillMaxSize().widthIn(max = 620.dp).statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TurfBackButton(onClick = { if (teams != null) viewModel.setTextTeams(null) else onBack() })
                Text(
                    if (teams == null) "Match from text" else "Check teams",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (teams == null) {
                    PasteStep(text, viewModel::setMessageText, say) { found ->
                        viewModel.setTextTeams(TeamText.match(found, known) { nicks.getString(it.trim().lowercase(), null) })
                    }
                } else {
                    CheckStep(
                        teams = teams,
                        known = known,
                        games = viewModel,
                        onChange = viewModel::setTextTeams,
                        onRemember = { name, saved ->
                            val key = name.trim().lowercase()
                            if (saved == null) nicks.edit().remove(key).apply() else nicks.edit().putString(key, saved).apply()
                        },
                        say = say,
                        onNext = {
                            viewModel.useTextTeams()
                            onNext()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PasteStep(text: String, onText: (String) -> Unit, say: (String) -> Unit, onTeams: (List<TeamText.Team>) -> Unit) {
    val context = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val result = remember(text) { TeamText.read(text) }
    val found = result.teams

    Text("Copy the teams message in WhatsApp, then paste it here.", color = muted)
    OutlinedTextField(
        value = text,
        onValueChange = onText,
        modifier = Modifier.fillMaxWidth().height(260.dp).testTag("match_text_box"),
        label = { Text("Teams message") },
        placeholder = { Text("Team A\n1. Ravi (captain)\n2. Amit\n\nTeam B\n1. Sam (captain)\n2. Jo", color = muted) }
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = {
                val clip = (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.primaryClip
                val copied = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (copied.isBlank()) say("Nothing to paste. Copy the message in WhatsApp first.") else onText(copied)
            },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("match_text_paste")
        ) { Text("Paste", fontWeight = FontWeight.Bold) }
        OutlinedButton(onClick = { onText("") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text("Clear", fontWeight = FontWeight.Bold)
        }
    }
    if (text.isNotBlank()) {
        val players = found.sumOf { it.players.size }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                when (found.size) {
                    0 -> "No players found yet. Write one player on each line."
                    1 -> "Found only one team with ${count(players, "player")}. Put a line like \"Team B\" above the second team."
                    else -> "Found ${count(found.size, "team")}, ${count(players, "player")}, ${count(found.count { it.captain }, "captain")}"
                },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (found.size > 2) Text("A match has two teams. The first two are used.", color = muted)
            if (result.skipped.isNotEmpty()) {
                Text("Not used: ${result.skipped.take(4).joinToString(", ")}${if (result.skipped.size > 4) " and more" else ""}", color = muted)
            }
        }
    }
    Button(
        onClick = {
            if (found.size >= 2) onTeams(found)
            else say(if (text.isBlank()) "Paste the teams message first" else "Two teams are needed. See the note above.")
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("match_text_check")
    ) { Text("Check teams", fontWeight = FontWeight.Bold) }
}

/** An open dialog: one player ([at] set), or a new player for the team ([at] null). */
private data class Open(val side: Int, val at: Int?, val pick: Boolean = false, val asking: Boolean = false)

@Composable
private fun CheckStep(
    teams: List<TextTeam>,
    known: List<String>,
    games: SetupViewModel,
    onChange: (List<TextTeam>) -> Unit,
    onRemember: (name: String, saved: String?) -> Unit,
    say: (String) -> Unit,
    onNext: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val stats by games.careerStats.collectAsStateWithLifecycle()
    val savedTeams by games.savedTeams.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf<Open?>(null) }
    var renaming by remember { mutableStateOf<Int?>(null) }
    val all = teams.flatMap { it.mates }
    val notes = remember(teams) { TeamText.notes(teams) }

    // Asks about every similar name first, one after the other, then goes on
    fun next(list: List<TextTeam>) {
        list.forEachIndexed { side, team ->
            val at = team.mates.indexOfFirst { it.status == MateStatus.CHECK }
            if (at >= 0) {
                open = Open(side, at, asking = true)
                return
            }
        }
        open = null
        val problem = TeamText.problem(list)
        if (problem != null) say(problem) else onNext()
    }

    fun use(target: Open, typed: String) {
        val saved = known.firstOrNull { TeamText.same(it, typed) }
        val name = saved ?: typed.trim()
        val team = teams[target.side]
        if (team.mates.filterIndexed { n, _ -> n != target.at }.any { TeamText.same(it.name, name) }) {
            open = null
            say("$name is already in ${team.name}")
            return
        }
        val status = if (saved != null) MateStatus.SAVED else MateStatus.NEW
        val changed = if (target.at == null) {
            TeamText.change(teams, target.side) { it.copy(mates = it.mates + Mate(name, name, status)) }
        } else {
            val text = team.mates[target.at].text
            onRemember(text, saved?.takeIf { !TeamText.same(it, text) })
            TeamText.change(teams, target.side) { t -> t.copy(mates = t.mates.mapIndexed { n, m -> if (n == target.at) Mate(text, name, status) else m }) }
        }
        onChange(changed)
        if (target.asking) next(changed) else open = null
    }

    Text(
        listOfNotNull(
            count(all.count { it.status == MateStatus.SAVED }, "saved player"),
            all.count { it.status == MateStatus.NEW }.takeIf { it > 0 }?.let { "$it new" },
            all.count { it.status == MateStatus.CHECK }.takeIf { it > 0 }?.let { "$it to check" }
        ).joinToString(", ") + ". Tap a player to change.",
        color = muted
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        teams.forEachIndexed { side, team ->
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Column(Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { renaming = side }.heightIn(min = 48.dp).padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(team.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Default.Edit, "Change team name", Modifier.size(18.dp), tint = muted)
                    }
                    val isNewTeam = savedTeams.none { TeamText.same(it.name, team.name) }
                    Text(count(team.mates.size, "player") + if (isNewTeam) ", new team" else "", Modifier.padding(horizontal = 6.dp), color = muted, style = MaterialTheme.typography.bodySmall)
                    team.mates.forEachIndexed { at, mate ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { open = Open(side, at) }.heightIn(min = 48.dp).padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(if (at == 0) "${mate.name} (C)" else mate.name, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (mate.status != MateStatus.SAVED) {
                                val isNew = mate.status == MateStatus.NEW
                                Text(
                                    if (isNew) "New" else "Check",
                                    color = if (isNew) scoreColors.skyAccent else scoreColors.amberAccent,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                    TextButton(onClick = { open = Open(side, null, pick = true) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Add player") }
                }
            }
        }
    }
    if (notes.isNotEmpty()) Text("${notes.joinToString(" ")} You can still start.", color = scoreColors.amberAccent)
    Button(
        onClick = { next(teams) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("match_text_next")
    ) { Text("Next: overs and toss", fontWeight = FontWeight.Bold) }

    renaming?.let { side ->
        var name by remember(side) { mutableStateOf(teams[side].name) }
        val taken = TeamText.same(name, teams[1 - side].name)
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Team name") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    isError = taken,
                    supportingText = { if (taken) Text("Give the two teams different names") }
                )
            },
            confirmButton = {
                Button(enabled = name.isNotBlank() && !taken, onClick = {
                    onChange(TeamText.change(teams, side) { it.copy(name = name.trim()) })
                    renaming = null
                }) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }

    val target = open ?: return
    val team = teams.getOrNull(target.side) ?: return
    val mate = target.at?.let { team.mates.getOrNull(it) }
    if (target.pick || mate == null) {
        val free = remember(known, teams) { known.filter { n -> all.none { TeamText.same(it.name, n) } } }
        PickPlayerDialog(
            title = if (mate == null) "Add to ${team.name}" else "Who is ${mate.text}?",
            names = free,
            onPick = { use(target, it) },
            onDismiss = { open = null }
        )
        return
    }

    val at = target.at ?: return
    val other = teams[1 - target.side]
    val wide = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    AlertDialog(
        onDismissRequest = { open = null },
        title = { Text(mate.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${team.name}. " + when {
                        mate.status == MateStatus.CHECK -> "A saved player has a similar name. Is it the same person?"
                        mate.status == MateStatus.NEW -> "New player. Saved when the match is made."
                        TeamText.same(mate.name, mate.text) -> "Saved player."
                        else -> "Saved player. \"${mate.text}\" in the message."
                    },
                    color = muted
                )
                mate.maybe.forEach { name ->
                    val played = stats.firstOrNull { TeamText.same(it.profile.name, name) }?.matchesPlayed ?: 0
                    val matches = if (played == 0) "" else if (played == 1) " (1 match)" else " ($played matches)"
                    Button(onClick = { use(target, name) }, modifier = wide) { Text("Same as $name$matches", fontWeight = FontWeight.Bold) }
                }
                if (mate.status == MateStatus.CHECK) {
                    OutlinedButton(onClick = { use(target, mate.text) }, modifier = wide) { Text("No, add as new player") }
                }
                if (!target.asking) {
                    OutlinedButton(
                        onClick = {
                            open = null
                            if (other.mates.any { TeamText.same(it.name, mate.name) }) say("${mate.name} is already in ${other.name}")
                            else onChange(TeamText.move(teams, target.side, at))
                        },
                        modifier = wide
                    ) { Text("Move to ${other.name}") }
                    if (at > 0) {
                        OutlinedButton(
                            onClick = {
                                open = null
                                onChange(TeamText.makeCaptain(teams, target.side, at))
                            },
                            modifier = wide
                        ) { Text("Make captain") }
                    }
                    OutlinedButton(onClick = { open = target.copy(pick = true) }, modifier = wide) { Text("Choose another player") }
                    OutlinedButton(
                        onClick = {
                            open = null
                            onChange(TeamText.drop(teams, target.side, at))
                        },
                        modifier = wide
                    ) { Text("Remove from match", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { open = null }) { Text("Close") } }
    )
}

/** Tap a saved player, or type a name. */
@Composable
private fun PickPlayerDialog(title: String, names: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var typed by remember { mutableStateOf("") }
    val shown = names.filter { it.contains(typed.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Find a player or type a new name") },
                    singleLine = true
                )
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    items(shown) { name ->
                        Box(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(name) }.heightIn(min = 48.dp).padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) { Text(name) }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = typed.isNotBlank(), onClick = { onPick(typed) }) { Text("Use this name", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
