package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.RosterSerializer
import com.example.data.model.MatchSnapshot
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.theme.BarlowCondensedFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// =========================================================================
// DELETE MATCH CONFIRMATION ("ARE YOU SURE?") -> RECYCLE BIN
// =========================================================================

@Composable
fun DeleteMatchConfirmDialog(
    matchTitle: String,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = null,
                tint = scoreColors.coralAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Delete this match?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Are you sure you want to delete \"$matchTitle\"?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scoreColors.turfContainer,
                    border = BorderStroke(1.dp, scoreColors.limeAccent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "It will be moved to the Recycle Bin so you can recover it anytime from Matches or Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.coralAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_match_button")
            ) {
                Text("Yes, Move to Bin", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_match_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

// =========================================================================
// RECYCLE BIN DIALOG (RECOVER / PERMANENTLY DELETE / EMPTY BIN)
// =========================================================================

@Composable
fun RecycleBinDialog(
    deletedMatches: List<MatchSnapshot>,
    onRestore: (Long) -> Unit,
    onDeleteForever: (Long) -> Unit,
    onEmptyBin: () -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var confirmEmpty by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.RestoreFromTrash,
                contentDescription = null,
                tint = scoreColors.limeAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recycle Bin",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                if (deletedMatches.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scoreColors.amberContainer
                    ) {
                        Text(
                            text = "${deletedMatches.size} saved",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = scoreColors.amberAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        text = {
            if (deletedMatches.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Recycle Bin is empty",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Matches you delete mid-game or from history appear here so you can restore them anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    deletedMatches.forEach { snap ->
                        val deletedDate = remember(snap.match.deletedAt) {
                            val ts = if (snap.match.deletedAt > 0L) snap.match.deletedAt else snap.match.updatedAt
                            SimpleDateFormat("dd MMM · hh:mm a", Locale.US).format(Date(ts))
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recycle_bin_item_${snap.match.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${snap.match.teamAName} vs ${snap.match.teamBName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${snap.match.totalOvers} ov",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${snap.innings1.battingTeamName} ${snap.innings1.totalRuns}/${snap.innings1.wickets} (${snap.innings1.oversFormatted})" +
                                        (snap.innings2?.let { " · ${it.battingTeamName} ${it.totalRuns}/${it.wickets}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Deleted $deletedDate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onRestore(snap.match.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = scoreColors.limeAccent,
                                            contentColor = scoreColors.onLimeAccent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .testTag("restore_match_${snap.match.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestoreFromTrash,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text("Restore", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    }
                                    OutlinedButton(
                                        onClick = { onDeleteForever(snap.match.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, scoreColors.coralAccent.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = scoreColors.coralAccent),
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("delete_forever_${snap.match.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteForever,
                                            contentDescription = "Delete forever",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            if (deletedMatches.isNotEmpty()) {
                TextButton(
                    onClick = { confirmEmpty = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = scoreColors.coralAccent),
                    modifier = Modifier.testTag("empty_recycle_bin_button")
                ) {
                    Text("Empty bin")
                }
            }
        }
    )

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Empty Recycle Bin?") },
            text = { Text("Are you sure you want to permanently delete all ${deletedMatches.size} matches in the Recycle Bin? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onEmptyBin()
                        confirmEmpty = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = scoreColors.coralAccent, contentColor = Color.White)
                ) {
                    Text("Delete Permanently", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) { Text("Cancel") }
            }
        )
    }
}

// =========================================================================
// CHANGE OVERS MID-MATCH DIALOG
// =========================================================================

@Composable
fun ChangeOversMidMatchDialog(
    currentTotalOvers: Int,
    minAllowedOvers: Int,
    inningsLabel: String,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val safeMin = minAllowedOvers.coerceIn(1, 50)
    var selectedOvers by remember(currentTotalOvers, safeMin) {
        mutableIntStateOf(currentTotalOvers.coerceAtLeast(safeMin))
    }
    var oversText by remember(selectedOvers) { mutableStateOf(selectedOvers.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = scoreColors.limeAccent,
                modifier = Modifier.size(26.dp)
            )
        },
        title = {
            Text(
                text = "Change Match Overs",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "$inningsLabel · Minimum $safeMin over${if (safeMin == 1) "" else "s"} based on balls already bowled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Stepper row
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(enabled = selectedOvers > safeMin) {
                                    val next = (selectedOvers - 1).coerceAtLeast(safeMin)
                                    selectedOvers = next
                                    oversText = next.toString()
                                }
                                .testTag("change_overs_minus"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease overs")
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = selectedOvers.toString(),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = BarlowCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 40.sp
                                ),
                                color = scoreColors.limeAccent
                            )
                            Text(
                                text = "OVERS PER INNINGS",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable(enabled = selectedOvers < 50) {
                                    val next = (selectedOvers + 1).coerceAtMost(50)
                                    selectedOvers = next
                                    oversText = next.toString()
                                }
                                .testTag("change_overs_plus"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, contentDescription = "Increase overs")
                            }
                        }
                    }
                }

                // Quick preset chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(4, 6, 8, 10, 12, 15, 20).filter { it >= safeMin }.forEach { preset ->
                        FilterChip(
                            selected = selectedOvers == preset,
                            onClick = {
                                selectedOvers = preset
                                oversText = preset.toString()
                            },
                            label = { Text("$preset ov") }
                        )
                    }
                }

                OutlinedTextField(
                    value = oversText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        oversText = digits
                        digits.toIntOrNull()?.let { n ->
                            if (n in safeMin..50) selectedOvers = n
                        }
                    },
                    label = { Text("Custom overs ($safeMin–50)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_overs_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolved = (oversText.toIntOrNull() ?: selectedOvers).coerceIn(safeMin, 50)
                    onConfirm(resolved)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag("confirm_change_overs_button")
            ) {
                Text("Update Overs", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// =========================================================================
// ADD PLAYER MID-MATCH DIALOG
// =========================================================================

@Composable
fun AddPlayerMidMatchDialog(
    snapshot: MatchSnapshot,
    savedProfiles: List<PlayerProfileEntity>,
    onAddPlayer: (isTeamA: Boolean, playerName: String, increaseTeamSize: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val rosterA = remember(snapshot.match.teamAPlayersSerialized) {
        RosterSerializer.deserialize(snapshot.match.teamAPlayersSerialized)
    }
    val rosterB = remember(snapshot.match.teamBPlayersSerialized) {
        RosterSerializer.deserialize(snapshot.match.teamBPlayersSerialized)
    }
    var selectedIsTeamA by remember {
        mutableStateOf(snapshot.activeInnings.battingTeamName == snapshot.match.teamAName)
    }
    var playerName by remember { mutableStateOf("") }
    var increaseTeamSize by remember { mutableStateOf(true) }

    val existingLower = remember(rosterA, rosterB) {
        (rosterA + rosterB).map { it.trim().lowercase() }.toSet()
    }
    val suggestedProfiles = remember(savedProfiles, existingLower) {
        savedProfiles.filter { it.name.trim().lowercase() !in existingLower }
    }
    val activeRoster = if (selectedIsTeamA) rosterA else rosterB
    val cleanInput = playerName.trim()
    val duplicateInTeam = activeRoster.any { it.equals(cleanInput, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = null,
                tint = scoreColors.limeAccent,
                modifier = Modifier.size(26.dp)
            )
        },
        title = {
            Text(
                text = "Add Player Mid-Match",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select team",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedIsTeamA,
                        onClick = { selectedIsTeamA = true },
                        label = {
                            Text(
                                text = "${snapshot.match.teamAName} (${rosterA.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_player_team_a"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scoreColors.turfContainer,
                            selectedLabelColor = scoreColors.limeAccent
                        )
                    )
                    FilterChip(
                        selected = !selectedIsTeamA,
                        onClick = { selectedIsTeamA = false },
                        label = {
                            Text(
                                text = "${snapshot.match.teamBName} (${rosterB.size})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_player_team_b"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scoreColors.skyContainer,
                            selectedLabelColor = scoreColors.skyAccent
                        )
                    )
                }

                OutlinedTextField(
                    value = playerName,
                    onValueChange = { playerName = it },
                    label = { Text("New player name") },
                    placeholder = { Text("e.g. Rohan Sharma") },
                    singleLine = true,
                    isError = duplicateInTeam && cleanInput.isNotBlank(),
                    supportingText = if (duplicateInTeam && cleanInput.isNotBlank()) {
                        { Text("Already in this team's squad") }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_player_name_input")
                )

                if (suggestedProfiles.isNotEmpty()) {
                    Text(
                        text = "Quick add from saved players",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedProfiles.take(10).forEach { profile ->
                            FilterChip(
                                selected = playerName.equals(profile.name, ignoreCase = true),
                                onClick = { playerName = profile.name },
                                label = { Text(profile.name, maxLines = 1) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Expand players per side",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Allows the new player to bat as an extra wicket",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = increaseTeamSize,
                        onCheckedChange = { increaseTeamSize = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = scoreColors.onLimeAccent,
                            checkedTrackColor = scoreColors.limeAccent
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (cleanInput.isNotBlank() && !duplicateInTeam) {
                        onAddPlayer(selectedIsTeamA, cleanInput, increaseTeamSize)
                    }
                },
                enabled = cleanInput.isNotBlank() && !duplicateInTeam,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag("confirm_add_player_button")
            ) {
                Text("Add Player", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// =========================================================================
// CHANGE CAPTAIN MID-MATCH DIALOG
// =========================================================================

@Composable
fun ChangeCaptainDialog(
    snapshot: MatchSnapshot,
    onSaveCaptains: (teamACaptain: String, teamBCaptain: String) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val rosterA = remember(snapshot.match.teamAPlayersSerialized) {
        RosterSerializer.deserialize(snapshot.match.teamAPlayersSerialized)
    }
    val rosterB = remember(snapshot.match.teamBPlayersSerialized) {
        RosterSerializer.deserialize(snapshot.match.teamBPlayersSerialized)
    }
    var editingTeamA by remember { mutableStateOf(true) }
    var captainA by remember(snapshot.match.teamACaptain, rosterA) {
        mutableStateOf(snapshot.match.teamACaptain.ifBlank { rosterA.firstOrNull().orEmpty() })
    }
    var captainB by remember(snapshot.match.teamBCaptain, rosterB) {
        mutableStateOf(snapshot.match.teamBCaptain.ifBlank { rosterB.firstOrNull().orEmpty() })
    }

    val currentRoster = if (editingTeamA) rosterA else rosterB
    val currentCaptain = if (editingTeamA) captainA else captainB

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = scoreColors.amberAccent,
                modifier = Modifier.size(26.dp)
            )
        },
        title = {
            Text(
                text = "Change Team Captain",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = editingTeamA,
                        onClick = { editingTeamA = true },
                        label = {
                            Text(
                                text = snapshot.match.teamAName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("captain_tab_team_a"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scoreColors.amberContainer,
                            selectedLabelColor = scoreColors.amberAccent
                        )
                    )
                    FilterChip(
                        selected = !editingTeamA,
                        onClick = { editingTeamA = false },
                        label = {
                            Text(
                                text = snapshot.match.teamBName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("captain_tab_team_b"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scoreColors.amberContainer,
                            selectedLabelColor = scoreColors.amberAccent
                        )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currentRoster.forEach { player ->
                        val isSelected = player == currentCaptain
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (editingTeamA) captainA = player else captainB = player
                                }
                                .testTag("captain_option_$player"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) scoreColors.amberAccent else scoreColors.surfaceBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PlayerAvatarBadge(
                                    name = player,
                                    accentColor = if (isSelected) scoreColors.amberAccent else scoreColors.skyAccent,
                                    size = 34.dp
                                )
                                Text(
                                    text = player,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = scoreColors.amberContainer
                                    ) {
                                        Text(
                                            text = "CAPTAIN",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 9.sp
                                            ),
                                            color = scoreColors.amberAccent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        if (editingTeamA) captainA = player else captainB = player
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = scoreColors.amberAccent)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "${snapshot.match.teamAName} (C): ${captainA.ifBlank { "—" }}\n${snapshot.match.teamBName} (C): ${captainB.ifBlank { "—" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveCaptains(captainA, captainB) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = scoreColors.limeAccent,
                    contentColor = scoreColors.onLimeAccent
                ),
                modifier = Modifier.testTag("confirm_change_captain_button")
            ) {
                Text("Save Captain", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
