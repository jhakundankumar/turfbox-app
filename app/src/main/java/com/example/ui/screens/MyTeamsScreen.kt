package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RosterSerializer
import com.example.data.local.SavedTeamEntity
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.TurfBackButton
import com.example.ui.components.TurfSquareIconButton
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.viewmodel.TeamsViewModel

@Composable
fun MyTeamsScreen(
    teams: List<SavedTeamEntity>,
    savedProfiles: List<PlayerProfileEntity>,
    viewModel: TeamsViewModel,
    onBack: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var editingTeam by remember { mutableStateOf<SavedTeamEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TurfBackButton(onClick = onBack, modifier = Modifier.testTag("my_teams_back_button"))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "My Teams",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${teams.size} saved squads",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TurfSquareIconButton(
                    icon = Icons.Default.Add,
                    contentDescription = "New team",
                    onClick = { showCreateDialog = true },
                    containerColor = scoreColors.limeAccent,
                    tint = scoreColors.onLimeAccent,
                    borderColor = scoreColors.limeAccent,
                    modifier = Modifier.testTag("add_team_fab")
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (teams.isEmpty()) {
                    item(key = "empty") {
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
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(scoreColors.skyContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = scoreColors.skyAccent, modifier = Modifier.size(28.dp))
                                }
                                Text(
                                    text = "Save your regular squads",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Create reusable box cricket teams and import them in one tap during match setup or tournament creation.",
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
                                    Text("Create Team", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(teams, key = { it.id }) { team ->
                        val roster = RosterSerializer.deserialize(team.playersSerialized)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { editingTeam = team },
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
                                PlayerAvatarBadge(name = team.name, accentColor = scoreColors.limeAccent, size = 44.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = team.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${roster.size} players" + if (team.captainName.isNotBlank()) " · Capt: ${team.captainName}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (roster.isNotEmpty()) {
                                        Text(
                                            text = roster.take(5).joinToString(", "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { editingTeam = team }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit team", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.deleteTeam(team.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete team", tint = scoreColors.coralAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TeamEditorDialog(
            initial = null,
            savedProfiles = savedProfiles,
            onSave = { name, captain, players ->
                viewModel.saveTeam(0L, name, captain, players)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingTeam?.let { existing ->
        TeamEditorDialog(
            initial = existing,
            savedProfiles = savedProfiles,
            onSave = { name, captain, players ->
                viewModel.saveTeam(existing.id, name, captain, players)
                editingTeam = null
            },
            onDismiss = { editingTeam = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamEditorDialog(
    initial: SavedTeamEntity?,
    savedProfiles: List<PlayerProfileEntity>,
    onSave: (String, String, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var captain by remember { mutableStateOf(initial?.captainName.orEmpty()) }
    var playersText by remember {
        mutableStateOf(
            initial?.let { RosterSerializer.deserialize(it.playersSerialized).joinToString("\n") }.orEmpty()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initial == null) "Create Team" else "Edit Team",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Team name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = captain,
                    onValueChange = { captain = it },
                    label = { Text("Captain name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (savedProfiles.isNotEmpty()) {
                    Text("Tap players to add:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        savedProfiles.forEach { prof ->
                            val included = playersText.lines().any { it.trim().equals(prof.name, ignoreCase = true) }
                            FilterChip(
                                selected = included,
                                onClick = {
                                    val lines = playersText.lines().map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                                    if (included) lines.removeAll { it.equals(prof.name, ignoreCase = true) }
                                    else lines.add(prof.name)
                                    playersText = lines.joinToString("\n")
                                },
                                label = { Text(prof.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = playersText,
                    onValueChange = { playersText = it },
                    label = { Text("Squad players (one per line)") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val players = playersText.lines().map { it.trim() }.filter { it.isNotBlank() }
                    onSave(name, captain, players)
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
