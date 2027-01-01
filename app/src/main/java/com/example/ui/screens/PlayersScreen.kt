package com.example.ui.screens

import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PlayerProfileEntity
import com.example.data.model.BattingOrderOption
import com.example.data.model.BowlingStyleOption
import com.example.data.model.PlayerCareerStats
import com.example.ui.components.MatchTabStrip
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.TurfBackButton
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.viewmodel.PlayersViewModel
import java.util.Locale
import kotlin.math.max

@Composable
fun PlayersScreen(
    playerStats: List<PlayerCareerStats>,
    viewModel: PlayersViewModel,
    onOpenMyTeams: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedPlayerId by remember { mutableStateOf<Long?>(null) }
    var editingProfile by remember { mutableStateOf<PlayerProfileEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val selectedStats = remember(playerStats, selectedPlayerId) {
        selectedPlayerId?.let { id -> playerStats.firstOrNull { it.profile.id == id } }
    }

    if (selectedStats != null) {
        BackHandler { selectedPlayerId = null }
        PlayerProfileDetailView(
            stats = selectedStats,
            onBack = { selectedPlayerId = null },
            onEdit = { editingProfile = selectedStats.profile },
            onDelete = {
                com.example.ui.photos.PhotoStore.delete(com.example.ui.photos.PhotoStore.playerFile(context, selectedStats.profile.name))
                viewModel.deleteProfile(selectedStats.profile.id)
                selectedPlayerId = null
            },
            modifier = modifier
        )
    } else {
        val filtered = remember(playerStats, searchQuery) {
            if (searchQuery.isBlank()) playerStats
            else playerStats.filter {
                it.profile.name.contains(searchQuery, ignoreCase = true) ||
                    it.primaryTeamName.contains(searchQuery, ignoreCase = true) ||
                    it.profile.bowlingStyle.contains(searchQuery, ignoreCase = true)
            }
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp + com.example.ui.theme.LocalFloatingBarInset.current),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Players",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${playerStats.size} saved profiles · offline stats",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenMyTeams)
                                    .testTag("players_open_my_teams"),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = "My Teams",
                                        tint = scoreColors.skyAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Teams",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            TurfSquareIconButton(
                                icon = Icons.Default.Add,
                                contentDescription = "Add player",
                                onClick = { showCreateDialog = true },
                                containerColor = scoreColors.limeAccent,
                                tint = scoreColors.onLimeAccent,
                                borderColor = scoreColors.limeAccent,
                                modifier = Modifier.testTag("add_player_button")
                            )
                        }
                    }
                }

                item(key = "search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search player, team or style") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedBorderColor = scoreColors.limeAccent,
                            unfocusedBorderColor = scoreColors.surfaceBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("players_search_input")
                    )
                }

                if (searchQuery.isBlank() && playerStats.any { it.matchesPlayed > 0 }) {
                    item(key = "leaderboard") {
                        PlayerLeaderboardCard(
                            playerStats = playerStats,
                            onOpenPlayer = { selectedPlayerId = it }
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "empty_players") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) "No matching players" else "Build your turf squad",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Save regular players once to track career runs, strike rate, bowling economy, and last-6 innings form across matches.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { showCreateDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = scoreColors.limeAccent,
                                        contentColor = scoreColors.onLimeAccent
                                    )
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add First Player", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.profile.id }) { stats ->
                        PlayerDirectoryCard(
                            stats = stats,
                            onClick = { selectedPlayerId = stats.profile.id }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PlayerProfileEditorDialog(
            initial = null,
            onSave = { name, order, pos, bowl ->
                viewModel.saveProfile(0L, name, order, pos, bowl)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingProfile?.let { prof ->
        PlayerProfileEditorDialog(
            initial = prof,
            onSave = { name, order, pos, bowl ->
                viewModel.saveProfile(prof.id, name, order, pos, bowl)
                com.example.ui.photos.PhotoStore.renamePlayer(context, prof.name, name)
                editingProfile = null
            },
            onDismiss = { editingProfile = null }
        )
    }
}

@Composable
private fun PlayerDirectoryCard(
    stats: PlayerCareerStats,
    onClick: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val prof = stats.profile

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("player_card_${prof.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlayerAvatarBadge(
                name = prof.name,
                accentColor = scoreColors.limeAccent,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = prof.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (stats.primaryTeamName.isNotBlank()) append("${stats.primaryTeamName} · ")
                        append(prof.preferredBattingOrder.substringBefore(" "))
                        if (prof.bowlingStyle != "None / Batter") append(" · ${prof.bowlingStyle}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${stats.totalRuns}",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = BarlowCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    color = scoreColors.limeAccent
                )
                Text(
                    text = "${stats.matchesPlayed}M · ${stats.totalWickets}W",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// =========================================================================
// PAGE 5 — PLAYER PROFILE DETAIL VIEW
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerProfileDetailView(
    stats: PlayerCareerStats,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    val prof = stats.profile
    var activeTab by remember { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val roleLine = buildString {
        if (stats.primaryTeamName.isNotBlank()) append("${stats.primaryTeamName} · ")
        append(
            if (prof.bowlingStyle != "None / Batter" && stats.totalWickets > 0) "All-rounder"
            else prof.preferredBattingOrder.substringBefore(" ")
        )
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val photoScope = androidx.compose.runtime.rememberCoroutineScope()
    val hasPhoto = com.example.ui.photos.playerPhoto(prof.name) != null
    val pickPhoto = com.example.ui.photos.rememberPhotoPicker { uri ->
        photoScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.example.ui.photos.PhotoStore.save(
                context, uri, com.example.ui.photos.PhotoStore.playerFile(context, prof.name),
                com.example.ui.photos.PhotoStore.AVATAR_PX
            )
        }
    }

    val recentAvg = if (stats.recentInnings.isNotEmpty()) {
        stats.recentInnings.map { it.first }.average()
    } else 0.0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TurfBackButton(onClick = onBack, modifier = Modifier.testTag("player_detail_back"))
                Text(
                    text = "Player profile",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                TurfSquareIconButton(
                    icon = Icons.Default.Edit,
                    contentDescription = "Edit player",
                    onClick = onEdit,
                    modifier = Modifier.testTag("player_detail_edit")
                )
            }

            // Bright Lime Hero Card (Page 5)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_profile_hero_card"),
                shape = RoundedCornerShape(26.dp),
                color = scoreColors.limeAccent
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle oversized jersey/batting-order watermark
                    Text(
                        text = "#${prof.battingPosition}",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 112.sp
                        ),
                        color = scoreColors.onLimeAccent.copy(alpha = 0.08f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 14.dp, top = 2.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PlayerAvatarBadge(
                                name = prof.name,
                                accentColor = Color(0xFF0C1410),
                                solid = true,
                                onSolidColor = scoreColors.limeAccent,
                                size = 72.dp,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .clickable { pickPhoto() }
                                    .testTag("player_photo")
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = prof.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = scoreColors.onLimeAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = roleLine,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = scoreColors.onLimeAccent.copy(alpha = 0.78f)
                                )
                            }
                        }

                        // Role Pills
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, scoreColors.onLimeAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable { pickPhoto() }
                            ) {
                                Text(
                                    text = com.example.ui.theme.plainInPro(if (hasPhoto) "📷 Change" else "📷 Add photo"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scoreColors.onLimeAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            if (hasPhoto) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, scoreColors.onLimeAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                                        com.example.ui.photos.PhotoStore.delete(com.example.ui.photos.PhotoStore.playerFile(context, prof.name))
                                    }
                                ) {
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = scoreColors.onLimeAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = scoreColors.onLimeAccent
                            ) {
                                Text(
                                    text = "${prof.preferredBattingOrder.substringBefore(" ")} · #${prof.battingPosition}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scoreColors.limeAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            if (prof.bowlingStyle != "None / Batter") {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, scoreColors.onLimeAccent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = prof.bowlingStyle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = scoreColors.onLimeAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // 3 Big Career KPIs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeroProfileKpi(
                                value = stats.totalRuns.toString(),
                                label = "Runs",
                                inkColor = scoreColors.onLimeAccent
                            )
                            HeroProfileKpi(
                                value = String.format(Locale.US, "%.1f", stats.strikeRate),
                                label = "Strike rate",
                                inkColor = scoreColors.onLimeAccent
                            )
                            HeroProfileKpi(
                                value = stats.totalSixes.toString(),
                                label = "Sixes",
                                inkColor = scoreColors.onLimeAccent
                            )
                        }
                    }
                }
            }

            val awards = playerAwards(stats).map { com.example.ui.theme.plainInPro(it) }
            val cardColors = com.example.ui.share.scorecardImageColors()
            fun renderCard() = com.example.ui.share.PlayerCardImage.render(
                stats, com.example.ui.photos.PhotoStore.playerFile(context, prof.name), awards, cardColors
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { com.example.ui.share.PlayerCardImage.share(context, renderCard(), prof.name) },
                    modifier = Modifier.weight(1f).testTag("player_share_card"),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Share card", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = {
                        val bmp = renderCard()
                        val ok = com.example.ui.share.PlayerCardImage.saveToGallery(
                            context, bmp, "turfbox_${prof.name.replace(Regex("[^A-Za-z0-9]+"), "_")}_${System.currentTimeMillis()}"
                        )
                        bmp.recycle()
                        android.widget.Toast.makeText(
                            context,
                            if (ok) "Saved to Gallery › Pictures › TurfBox" else "Couldn't save on this phone. Use Share instead.",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.weight(1f).testTag("player_save_card"),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save to gallery", fontWeight = FontWeight.Bold) }
            }
            if (awards.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().testTag("player_awards"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    awards.forEach { award ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, scoreColors.limeAccent.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = award,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 3-Tab Discipline Switcher: Batting | Bowling | Fielding
            MatchTabStrip(
                tabs = listOf("Batting", "Bowling", "Fielding"),
                selectedIndex = activeTab,
                onSelectTab = { activeTab = it },
                tagPrefix = "player_discipline_tab",
                scrollable = false
            )

            // Last 6 Innings Bar Chart Card (Page 5)
            Card(
                modifier = Modifier.fillMaxWidth(),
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
                            text = "Last 6 innings",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (stats.recentInnings.isNotEmpty() && recentAvg >= 15.0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = scoreColors.turfContainer
                            ) {
                                Text(
                                    text = "In form",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = scoreColors.limeAccent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (stats.recentInnings.isEmpty()) {
                        Text(
                            text = "Scores will appear here automatically after matches are played.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxScore = max(12, stats.recentInnings.maxOf { it.first })
                        val bestInRecent = stats.recentInnings.maxOf { it.first }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            stats.recentInnings.forEach { (runs, notOut) ->
                                val isPeak = runs == bestInRecent && runs > 0
                                val frac = (runs.toFloat() / maxScore.toFloat()).coerceIn(0.08f, 1f)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Text(
                                        text = if (notOut) "$runs*" else "$runs",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isPeak) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.75f)
                                                .fillMaxHeight(frac)
                                                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                                .background(
                                                    if (isPeak) scoreColors.limeAccent
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2x2 Discipline Stat Grid
            val gridStats: List<Triple<String, String, Color>> = when (activeTab) {
                0 -> listOf(
                    Triple("Matches", stats.matchesPlayed.toString(), MaterialTheme.colorScheme.onSurface),
                    Triple("Average", String.format(Locale.US, "%.1f", stats.battingAverage), MaterialTheme.colorScheme.onSurface),
                    Triple("Highest", stats.highestScore.toString(), scoreColors.limeAccent),
                    Triple("Master-over runs", stats.masterOverRuns.toString(), scoreColors.amberAccent)
                )
                1 -> listOf(
                    Triple("Wickets", stats.totalWickets.toString(), scoreColors.skyAccent),
                    Triple("Economy", String.format(Locale.US, "%.2f", stats.economyRate), MaterialTheme.colorScheme.onSurface),
                    Triple("Overs bowled", String.format(Locale.US, "%.1f", stats.totalOversBowled), MaterialTheme.colorScheme.onSurface),
                    Triple("Runs conceded", stats.totalRunsConceded.toString(), scoreColors.coralAccent)
                )
                else -> listOf(
                    Triple("Catches", stats.catches.toString(), scoreColors.limeAccent),
                    Triple("Run outs", stats.runOuts.toString(), scoreColors.skyAccent),
                    Triple("Stumpings", stats.stumpings.toString(), scoreColors.amberAccent),
                    Triple("MVP awards", stats.mvpCount.toString(), scoreColors.amberAccent)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                gridStats.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (label, value, color) ->
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = BarlowCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 30.sp
                                        ),
                                        color = color
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dynamic Achievement Badges Row
            val badges = buildList {
                if (stats.highestScore >= 50) add(Triple(Icons.Default.Star, "Fifty club", scoreColors.amberAccent))
                if (stats.masterOverRuns >= 20 || stats.totalSixes >= 5) add(Triple(Icons.Default.Bolt, "Master blaster", scoreColors.limeAccent))
                if (stats.mvpCount > 0) add(Triple(Icons.Default.EmojiEvents, "${stats.mvpCount}× MVP", scoreColors.amberAccent))
                if (stats.totalWickets >= 3) add(Triple(Icons.Default.Star, "Strike bowler", scoreColors.skyAccent))
            }

            if (badges.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Badges",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        badges.forEach { (icon, label, accent) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, scoreColors.coralAccent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = scoreColors.coralAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Delete profile", color = scoreColors.coralAccent)
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete ${prof.name}?") },
            text = { Text("Their saved player profile will be removed. Past match scorecards remain untouched.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = scoreColors.coralAccent, contentColor = Color.White)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HeroProfileKpi(value: String, label: String, inkColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 34.sp
            ),
            color = inkColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = inkColor.copy(alpha = 0.72f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerProfileEditorDialog(
    initial: PlayerProfileEntity?,
    onSave: (String, String, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var battingOrder by remember { mutableStateOf(initial?.preferredBattingOrder ?: BattingOrderOption.OPENER.label) }
    var battingPos by remember { mutableIntStateOf(initial?.battingPosition ?: 1) }
    var bowlingStyle by remember { mutableStateOf(initial?.bowlingStyle ?: BowlingStyleOption.MEDIUM_PACE.label) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initial == null) "Add Player" else "Edit Player",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Player name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_name_input")
                )

                Text("Preferred batting role", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BattingOrderOption.entries.forEach { opt ->
                        FilterChip(
                            selected = battingOrder == opt.label,
                            onClick = {
                                battingOrder = opt.label
                                battingPos = opt.defaultPos
                            },
                            label = { Text(opt.label) }
                        )
                    }
                }

                Text("Bowling style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BowlingStyleOption.entries.forEach { style ->
                        FilterChip(
                            selected = bowlingStyle == style.label,
                            onClick = { bowlingStyle = style.label },
                            label = { Text(style.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, battingOrder, battingPos, bowlingStyle) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag("save_player_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}


// =========================================================================
// LEADERBOARDS & AWARDS
// =========================================================================

internal enum class LeaderboardCategory(val label: String) {
    RUNS("Runs"), WICKETS("Wickets"), SIXES("Sixes"), STRIKE_RATE("Strike rate"), MVP("MVPs")
}

/** Top players for [category]; strike rate needs 20+ balls faced so one lucky six doesn't top the table. */
internal fun leaderboard(stats: List<PlayerCareerStats>, category: LeaderboardCategory, limit: Int = 5): List<Pair<PlayerCareerStats, String>> {
    val ranked = when (category) {
        LeaderboardCategory.RUNS -> stats.filter { it.totalRuns > 0 }.sortedByDescending { it.totalRuns }.map { it to "${it.totalRuns}" }
        LeaderboardCategory.WICKETS -> stats.filter { it.totalWickets > 0 }.sortedByDescending { it.totalWickets }.map { it to "${it.totalWickets}" }
        LeaderboardCategory.SIXES -> stats.filter { it.totalSixes > 0 }.sortedByDescending { it.totalSixes }.map { it to "${it.totalSixes}" }
        LeaderboardCategory.STRIKE_RATE -> stats.filter { it.totalBallsFaced >= 20 }.sortedByDescending { it.strikeRate }
            .map { it to String.format(Locale.US, "%.1f", it.strikeRate) }
        LeaderboardCategory.MVP -> stats.filter { it.mvpCount > 0 }.sortedByDescending { it.mvpCount }.map { it to "${it.mvpCount}" }
    }
    return ranked.take(limit)
}

/** Career milestone badges, earned from the stats the app already tracks. */
internal fun playerAwards(s: PlayerCareerStats): List<String> = buildList {
    if (s.highestScore >= 100) add("💯 Century") else if (s.highestScore >= 50) add("🏏 Fifty club")
    if (s.totalRuns >= 1000) add("👑 1000 runs") else if (s.totalRuns >= 500) add("⭐ 500 runs")
    if (s.totalSixes >= 50) add("🚀 Six machine") else if (s.totalSixes >= 20) add("💥 Big hitter")
    if (s.totalWickets >= 50) add("🔥 Wicket legend") else if (s.totalWickets >= 20) add("🎯 Wicket hunter")
    if (s.catches >= 10) add("🧤 Safe hands")
    if (s.mvpCount >= 5) add("🏆 MVP x${s.mvpCount}") else if (s.mvpCount >= 1) add("🏅 Player of the match")
    if (s.matchesPlayed >= 50) add("🎖 Veteran") else if (s.matchesPlayed >= 10) add("🧢 Regular")
}

@Composable
private fun PlayerLeaderboardCard(
    playerStats: List<PlayerCareerStats>,
    onOpenPlayer: (Long) -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var category by remember { mutableStateOf(LeaderboardCategory.RUNS) }
    val rows = remember(playerStats, category) { leaderboard(playerStats, category) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("players_leaderboard"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, scoreColors.surfaceBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Leaderboard",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LeaderboardCategory.values().forEach { c ->
                    FilterChip(
                        selected = c == category,
                        onClick = { category = c },
                        label = { Text(c.label) },
                        modifier = Modifier.testTag("leaderboard_${c.name.lowercase()}")
                    )
                }
            }
            if (rows.isEmpty()) {
                Text(
                    text = if (category == LeaderboardCategory.STRIKE_RATE) "Needs players with 20+ balls faced." else "No one on the board yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            rows.forEachIndexed { i, (st, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenPlayer(st.profile.id) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = (if (com.example.ui.theme.isPro()) emptyList() else listOf("🥇", "🥈", "🥉")).getOrElse(i) { "${i + 1}." },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.width(30.dp)
                    )
                    Text(
                        text = st.profile.name,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = BarlowCondensedFontFamily, fontWeight = FontWeight.Bold),
                        color = if (i == 0) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
