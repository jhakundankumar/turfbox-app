package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.MatchSnapshot
import com.example.ui.photos.PhotoStore
import com.example.ui.theme.Card
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.plainInPro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class MatchAward(val id: String, val title: String, val player: String, val line: String)

/** Man of the match (the app's MVP), best batter (most runs) and best bowler (most wickets, then fewest runs). */
fun matchAwards(s: MatchSnapshot): List<MatchAward> {
    val innings = listOfNotNull(s.innings1, s.innings2)
    val bat = innings.flatMap { it.batters }.filter { it.didBat && it.runs > 0 }
        .maxWithOrNull(compareBy({ it.runs }, { -it.ballsFaced }))
    val bowl = innings.flatMap { it.bowlers }.filter { it.wickets > 0 }
        .maxWithOrNull(compareBy({ it.wickets }, { -it.runsConceded }))
    return listOfNotNull(
        s.mvp?.let { MatchAward("mom", "🏆 Man of the Match", it.playerName, it.summaryLine) },
        bat?.let { MatchAward("bat", "🏏 Best Batter", it.name, "${it.runs} (${it.ballsFaced}) · ${it.fours}×4 ${it.sixes}×6") },
        bowl?.let { MatchAward("bowl", "🎯 Best Bowler", it.name, "${it.wickets}/${it.runsConceded} in ${it.oversFormatted} ov") }
    )
}

/** Shown on a finished match: each award gets a slot for a photo from the prize ceremony. */
@Composable
fun AwardsCard(snapshot: MatchSnapshot, modifier: Modifier = Modifier) {
    val awards = remember(snapshot) { matchAwards(snapshot) }
    if (awards.isEmpty()) return
    val scoreColors = LocalTurfScoreColors.current

    Card(
        modifier = modifier.fillMaxWidth().testTag("awards_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Awards", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            awards.forEachIndexed { i, a ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                AwardRow(snapshot.match.id, a)
            }
        }
    }
}

@Composable
private fun AwardRow(matchId: Long, award: MatchAward) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scoreColors = LocalTurfScoreColors.current
    val file = remember(matchId, award.id) { PhotoStore.awardFile(context, matchId, award.id) }
    val photo = remember(file, PhotoStore.version) { PhotoStore.load(file) }
    val pick = com.example.ui.photos.rememberPhotoPicker { uri ->
        scope.launch(Dispatchers.IO) { PhotoStore.save(context, uri, file, PhotoStore.CEREMONY_PX, quality = 75) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PlayerAvatarBadge(name = award.player, accentColor = scoreColors.limeAccent, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(plainInPro(award.title), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(award.player, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(award.line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (photo != null) {
            Image(
                bitmap = photo,
                contentDescription = "${award.title} ceremony photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(14.dp))
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { sharePhoto(context, file, "${award.title}: ${award.player}") }) { Text("Share") }
                TextButton(onClick = pick) { Text("Change") }
                TextButton(onClick = { PhotoStore.delete(file) }) { Text("Remove") }
            }
        } else {
            TextButton(onClick = pick, modifier = Modifier.testTag("award_photo_${award.id}")) {
                Text(plainInPro("📷 Add ceremony photo"), fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun sharePhoto(context: Context, file: java.io.File, text: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Share photo"))
}
