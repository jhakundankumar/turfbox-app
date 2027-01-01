package com.example.ui.screens

import android.annotation.SuppressLint
import android.text.format.DateFormat
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.live.CloudLivePublisher
import com.example.data.live.FollowRules
import com.example.data.live.Followed
import com.example.data.live.FollowedMatch
import com.example.data.live.Follows
import com.example.data.sync.PhoneSync
import com.example.ui.components.TurfBackButton
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.Button
import com.example.ui.theme.Card
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.OutlinedButton
import com.example.ui.theme.Text
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val NO_MATCHES = "No matches yet. New ones show here by themselves."

/** Loads the followed pages now, and again every 10 seconds while the screen is open. */
@Composable
private fun KeepFollowsFresh(follows: Follows) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(follows, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                follows.refresh()
                delay(10_000L)
            }
        }
    }
}

/** On the Matches screen: the first matches of everybody this phone follows. */
@Composable
fun FollowingSection(onOpenFollowing: () -> Unit, onWatch: (page: String, matchId: String) -> Unit) {
    val context = LocalContext.current
    val follows = remember(context) { Follows.get(context) }
    val list by follows.list.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    KeepFollowsFresh(follows)
    val all = list.flatMap { f -> f.matches.map { f to it } }.sortedWith(compareBy(FollowRules.order) { it.second })

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Following",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { adding = true }, modifier = Modifier.testTag("follow_add")) { Text("Follow", fontWeight = FontWeight.Bold) }
        }
        when {
            list.isEmpty() -> Note("Paste another scorer's link once, and their matches show here. You can only watch.")
            all.isEmpty() -> Note(NO_MATCHES)
            else -> all.take(5).forEach { (f, m) -> FollowedMatchCard(f, m, showName = true) { onWatch(f.page, m.id) } }
        }
        if (list.isNotEmpty()) {
            OutlinedButton(onClick = onOpenFollowing, modifier = Modifier.fillMaxWidth().testTag("follow_open")) {
                Text(if (all.size > 5) "See all ${all.size}" else "Open", fontWeight = FontWeight.Bold)
            }
        }
    }
    if (adding) FollowDialog(follows, onDismiss = { adding = false }, onAdded = {
        adding = false
        onOpenFollowing()
    })
}

/** Everybody this phone follows, with all their matches. */
@Composable
fun FollowingScreen(onBack: () -> Unit, onWatch: (page: String, matchId: String) -> Unit) {
    val context = LocalContext.current
    val follows = remember(context) { Follows.get(context) }
    val list by follows.list.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Followed?>(null) }
    var busy by remember { mutableStateOf(false) }
    KeepFollowsFresh(follows)
    fun say(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                TopRow("Following", onBack) {
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            say(if (follows.refresh()) "Up to date" else "No connection. Showing the last scores.")
                            busy = false
                        }
                    }, modifier = Modifier.testTag("follow_refresh")) { Text(if (busy) "Checking" else "Refresh", fontWeight = FontWeight.Bold) }
                }
            }
            list.forEach { f ->
                item(key = "name_${f.page}") {
                    Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = f.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            val time = DateFormat.getTimeFormat(context).format(Date(f.at))
                            Text(
                                text = when {
                                    f.failed -> if (f.at > 0L) "No connection. Last checked at $time." else "No connection."
                                    f.at > 0L -> "Checked at $time"
                                    else -> "Loading"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { editing = f }) { Text("Change", fontWeight = FontWeight.Bold) }
                    }
                }
                if (f.matches.isEmpty() && f.at > 0L) item(key = "none_${f.page}") { Note(NO_MATCHES) }
                items(f.all.sortedWith(FollowRules.order), key = { "${f.page}_${it.id}" }) { m ->
                    FollowedMatchCard(f, m, showName = false) { onWatch(f.page, m.id) }
                }
                if (f.next > 0) item(key = "older_${f.page}") {
                    OutlinedButton(onClick = {
                        scope.launch { if (!follows.loadOlder(f.page)) say("No connection. Try again.") }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Show older matches", fontWeight = FontWeight.Bold) }
                }
            }
            item(key = "add") {
                OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Follow another scorer", fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (adding) FollowDialog(follows, onDismiss = { adding = false }, onAdded = {
        adding = false
        scope.launch { follows.refresh() }
    })
    editing?.let { f ->
        var name by remember(f.page) { mutableStateOf(f.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(f.name) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    singleLine = true,
                    label = { Text("Name to show") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    editing = null
                    follows.rename(f.page, name)
                }) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    editing = null
                    follows.remove(f.page)
                }, modifier = Modifier.testTag("follow_remove")) { Text("Unfollow", color = MaterialTheme.colorScheme.error) }
            }
        )
    }
}

/** One followed match: the page viewers see, inside the app. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FollowedMatchScreen(page: String, matchId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val follows = remember(context) { Follows.get(context) }
    val list by follows.list.collectAsStateWithLifecycle()
    val match = list.firstOrNull { it.page == page }?.all?.firstOrNull { it.id == matchId }
    var failed by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopRow(match?.title ?: "Match", onBack, Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {}
        if (failed) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Note("No connection. The scorecard shows when you are online again.")
                match?.innings?.forEach {
                    Text("${it.team}  ${it.runs}/${it.wickets} (${it.overs})", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { failed = false }) { Text("Try again", fontWeight = FontWeight.Bold) }
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        webChromeClient = WebChromeClient() // shows the "What looks wrong?" question
                        webViewClient = object : WebViewClient() {
                            // Only this one page opens here
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
                            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                if (request.isForMainFrame) failed = true
                            }
                        }
                        loadUrl("${CloudLivePublisher.BASE_URL}/m/$matchId")
                    }
                },
                onRelease = { it.destroy() }
            )
        }
    }
}

@Composable
private fun TopRow(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, right: @Composable () -> Unit) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TurfBackButton(onClick = onBack)
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        right()
    }
}

@Composable
private fun Note(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun FollowedMatchCard(followed: Followed, match: FollowedMatch, showName: Boolean, onClick: () -> Unit) {
    val scoreColors = LocalTurfScoreColors.current
    val state = match.state(followed.fresh)
    val live = state == "Live"
    Card(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).testTag("followed_${match.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, if (live) scoreColors.coralAccent else scoreColors.surfaceBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = match.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        state.takeIf { !match.over },
                        if (match.soon) (if (match.overs == 1) "1 over" else "${match.overs} overs") else match.result.ifEmpty { null },
                        followed.name.takeIf { showName }
                    ).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (live) scoreColors.coralAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val last = match.innings.lastOrNull()
            if (last != null && !match.soon) {
                Text(
                    text = "${last.runs}/${last.wickets}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun FollowDialog(follows: Follows, onDismiss: () -> Unit, onAdded: () -> Unit) {
    val context = LocalContext.current
    var link by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Follow a scorer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("They tap \"Let others watch\", then Share link, and send it to you. You can only watch.")
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it.take(500) },
                    singleLine = true,
                    label = { Text("Link") },
                    modifier = Modifier.fillMaxWidth().testTag("follow_link")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    singleLine = true,
                    label = { Text("Name to show, for example Rahul") },
                    modifier = Modifier.fillMaxWidth().testTag("follow_name")
                )
                if (problem.isNotEmpty()) Text(problem, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = {
                problem = follows.add(link, name, PhoneSync.get(context).ui.value.livePage).orEmpty()
                if (problem.isEmpty()) onAdded()
            }, modifier = Modifier.testTag("follow_save")) { Text("Follow", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
