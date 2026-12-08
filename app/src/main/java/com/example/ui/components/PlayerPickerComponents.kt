package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalTurfScoreColors

data class PlayerPickerOption(
    val name: String,
    val subtitle: String = "",
    val badge: String? = null,
    val enabled: Boolean = true
)

/**
 * Compact clickable selector field that displays "Select player" until tapped.
 * Only opens the full player list inside [PlayerPickerDialog] when clicked.
 */
@Composable
fun PlayerPickerField(
    label: String,
    selectedName: String,
    pickerTitle: String,
    options: List<PlayerPickerOption>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Select player",
    selectedSubtitle: String? = null,
    required: Boolean = true,
    accentColor: Color = LocalTurfScoreColors.current.limeAccent,
    emptyMessage: String = "No players left in squad. Add a new player below.",
    allowAddNew: Boolean = true,
    addNewButtonLabel: String = "Add new player",
    blockedNames: Set<String> = emptySet(),
    blockedReason: String = "This player cannot be selected right now.",
    allowClear: Boolean = false,
    onClear: (() -> Unit)? = null,
    testTag: String = ""
) {
    val scoreColors = LocalTurfScoreColors.current
    var showPicker by remember { mutableStateOf(false) }
    val hasSelection = selectedName.isNotBlank()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (label.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!hasSelection) {
                    Text(
                        text = if (required) "Required" else "Optional",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (required) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { showPicker = true }
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
            shape = RoundedCornerShape(14.dp),
            color = if (hasSelection) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            border = BorderStroke(
                width = if (hasSelection) 1.4.dp else 1.dp,
                color = if (hasSelection) accentColor else scoreColors.surfaceBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasSelection) {
                    PlayerAvatarBadge(
                        name = selectedName,
                        accentColor = accentColor,
                        size = 32.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (options.none { it.enabled } && allowAddNew) Icons.Default.PersonAdd else Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasSelection) selectedName else placeholder,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (hasSelection) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (hasSelection) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasSelection && !selectedSubtitle.isNullOrBlank()) {
                        Text(
                            text = selectedSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (allowClear && hasSelection && onClear != null) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear selection",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Open player list",
                    tint = if (hasSelection) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showPicker) {
        PlayerPickerDialog(
            title = pickerTitle,
            options = options,
            selectedName = selectedName,
            accentColor = accentColor,
            emptyMessage = emptyMessage,
            allowAddNew = allowAddNew,
            addNewButtonLabel = addNewButtonLabel,
            blockedNames = blockedNames,
            blockedReason = blockedReason,
            onSelect = { chosen ->
                onSelect(chosen)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
fun PlayerPickerDialog(
    title: String,
    options: List<PlayerPickerOption>,
    selectedName: String,
    accentColor: Color,
    emptyMessage: String,
    allowAddNew: Boolean,
    addNewButtonLabel: String,
    blockedNames: Set<String> = emptySet(),
    blockedReason: String = "This player cannot be selected right now.",
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    val hasEnabledOption = remember(options) { options.any { it.enabled } }
    var showAddForm by remember(hasEnabledOption, allowAddNew) {
        mutableStateOf(allowAddNew && !hasEnabledOption)
    }
    var newPlayerName by remember { mutableStateOf("") }
    val cleanNew = newPlayerName.trim()
    val isBlockedNew = cleanNew.isNotBlank() &&
        blockedNames.any { it.equals(cleanNew, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (options.isEmpty()) {
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    options.forEach { option ->
                        val isSel = selectedName.equals(option.name, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (option.enabled) 1f else 0.48f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = option.enabled) {
                                    onSelect(option.name)
                                }
                                .testTag("picker_option_${option.name}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) accentColor else scoreColors.surfaceBorder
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
                                    name = option.name,
                                    accentColor = if (isSel) accentColor else scoreColors.skyAccent,
                                    size = 34.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = option.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (!option.badge.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = scoreColors.turfContainer
                                            ) {
                                                Text(
                                                    text = option.badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.sp
                                                    ),
                                                    color = scoreColors.limeAccent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (option.subtitle.isNotBlank()) {
                                        Text(
                                            text = option.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (allowAddNew) {
                    if (options.isNotEmpty()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    }

                    if (!showAddForm) {
                        OutlinedButton(
                            onClick = { showAddForm = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("picker_add_new_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = addNewButtonLabel,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newPlayerName,
                                onValueChange = { newPlayerName = it },
                                label = { Text("Enter new player name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("picker_add_new_input")
                            )
                            if (isBlockedNew) {
                                Text(
                                    text = blockedReason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scoreColors.coralAccent
                                )
                            }
                            Button(
                                onClick = {
                                    if (cleanNew.isNotBlank() && !isBlockedNew) {
                                        onSelect(cleanNew)
                                    }
                                },
                                enabled = cleanNew.isNotBlank() && !isBlockedNew,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scoreColors.limeAccent,
                                    contentColor = scoreColors.onLimeAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("picker_add_new_confirm")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Add & Select Player", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
