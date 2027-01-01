package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SportsCricket
import com.example.ui.theme.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.TurfBackButton
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.TurfAppPrefs
import com.example.ui.viewmodel.SettingsViewModel
import java.util.Locale

// =========================================================================
// PAGE 15 — SETTINGS SCREEN
// =========================================================================

@Composable
fun SettingsScreen(
    currentTheme: AppThemeMode,
    appPrefs: TurfAppPrefs,
    onSelectTheme: (AppThemeMode) -> Unit,
    onUpdateAppPrefs: (TurfAppPrefs) -> Unit,
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scoreColors = LocalTurfScoreColors.current
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val storageSummary by viewModel.storageSummary.collectAsStateWithLifecycle()
    val deletedMatches by viewModel.deletedMatches.collectAsStateWithLifecycle()

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDefaultRulesDialog by remember { mutableStateOf(false) }
    var showRecycleBin by remember { mutableStateOf(false) }
    var showCloudRestore by remember { mutableStateOf(false) }
    val cloudCode = remember { com.example.data.live.CloudBackup.code(context) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val payload = pendingExportJson
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
            }
        }
        pendingExportJson = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                viewModel.importJson(content)
            }
        }
    }

    val storageSizeLabel = remember(storageSummary.estimatedKb) {
        if (storageSummary.estimatedKb >= 1024.0) {
            String.format(Locale.US, "%.1f MB", storageSummary.estimatedKb / 1024.0)
        } else {
            String.format(Locale.US, "%.0f KB", storageSummary.estimatedKb.coerceAtLeast(1.0))
        }
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TurfBackButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button"))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (statusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scoreColors.turfContainer,
                    border = BorderStroke(1.dp, scoreColors.limeAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearMessage() }) {
                            Text("OK", color = scoreColors.limeAccent)
                        }
                    }
                }
            }

            // THEME Section (3 Side-by-Side Visual Preview Cards)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("THEME")
                AppThemeMode.entries.chunked(3).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowModes.forEach { mode ->
                            ThemePreviewCard(
                                mode = mode,
                                selected = mode == currentTheme,
                                onSelect = { onSelectTheme(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_theme_${mode.storageKey}")
                            )
                        }
                        repeat(3 - rowModes.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            // SCORING Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("SCORING")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsSwitchRow(
                            title = "Haptic feedback",
                            subtitle = "Buzz on every ball",
                            checked = appPrefs.hapticEnabled,
                            onCheckedChange = { onUpdateAppPrefs(appPrefs.copy(hapticEnabled = it)) },
                            testTag = "settings_haptic_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        SettingsSwitchRow(
                            title = "Sounds",
                            subtitle = "Beep for runs, special tones for 4s, 6s and wickets",
                            checked = appPrefs.soundEnabled,
                            onCheckedChange = { onUpdateAppPrefs(appPrefs.copy(soundEnabled = it)) },
                            testTag = "settings_sound_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        SettingsSwitchRow(
                            title = "Voice announcements",
                            subtitle = "Phone reads out each ball and the score",
                            checked = appPrefs.voiceEnabled,
                            onCheckedChange = { onUpdateAppPrefs(appPrefs.copy(voiceEnabled = it)) },
                            testTag = "settings_voice_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        SettingsSwitchRow(
                            title = "Wagon wheel",
                            subtitle = "After each scoring shot, tap where the ball went",
                            checked = appPrefs.wagonWheelEnabled,
                            onCheckedChange = { onUpdateAppPrefs(appPrefs.copy(wagonWheelEnabled = it)) },
                            testTag = "settings_wagon_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        SettingsSwitchRow(
                            title = "Big-moment cards",
                            subtitle = "Over summary, milestones",
                            checked = appPrefs.bigMomentCardsEnabled,
                            onCheckedChange = { onUpdateAppPrefs(appPrefs.copy(bigMomentCardsEnabled = it)) },
                            testTag = "settings_big_moments_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDefaultRulesDialog = true }
                                .padding(vertical = 14.dp)
                                .testTag("settings_default_rules_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Default box rules",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = appPrefs.defaultRulesSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Edit default rules",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // DATA · STORED ON THIS PHONE Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSectionLabel("DATA · STORED ON THIS PHONE")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Backup & restore",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Offline JSON snapshot",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            viewModel.exportJson { json ->
                                                pendingExportJson = json
                                                exportLauncher.launch("turfbox_backup.json")
                                            }
                                        }
                                        .testTag("settings_export_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                                ) {
                                    Text(
                                        text = "Export",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        }
                                        .testTag("settings_import_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = scoreColors.turfContainer,
                                    border = BorderStroke(1.dp, scoreColors.limeAccent.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "Import",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = scoreColors.limeAccent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

                        ConnectPhonesRow()

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

                        LetOthersWatchRow()

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Cloud backup",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Your code: ${cloudCode.uppercase()} (keep it to restore on a new phone)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(
                                    onClick = { viewModel.cloudBackup(cloudCode) },
                                    modifier = Modifier.testTag("settings_cloud_backup_button")
                                ) { Text("Upload", fontWeight = FontWeight.Bold) }
                                TextButton(
                                    onClick = { showCloudRestore = true },
                                    modifier = Modifier.testTag("settings_cloud_restore_button")
                                ) { Text("Restore", fontWeight = FontWeight.Bold) }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRecycleBin = true }
                                .padding(vertical = 14.dp)
                                .testTag("settings_recycle_bin_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestoreFromTrash,
                                    contentDescription = null,
                                    tint = if (deletedMatches.isNotEmpty()) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Recycle bin",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (deletedMatches.isNotEmpty()) {
                                            "${deletedMatches.size} deleted match${if (deletedMatches.size == 1) "" else "es"} · tap to recover"
                                        } else {
                                            "Empty · deleted matches appear here"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (deletedMatches.isNotEmpty()) scoreColors.amberAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Recycle Bin",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Storage used",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${storageSummary.matchCount} matches · ${storageSummary.ballCount} balls · $storageSizeLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Coral-Red Clear All Data Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showClearConfirm = true }
                    .testTag("settings_clear_all_button"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, scoreColors.coralAccent.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = scoreColors.coralAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Clear all data",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = scoreColors.coralAccent
                    )
                }
            }

            // Offline Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.SportsCricket,
                    contentDescription = null,
                    tint = scoreColors.limeAccent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "TurfBox · works 100% offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showCloudRestore) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCloudRestore = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Restore from cloud") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the 12-character backup code. This REPLACES all matches, players, teams and tournaments on this phone. If it is connected to another phone, it is disconnected first, so the other phone keeps its data.")
                    androidx.compose.material3.OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.take(20) },
                        singleLine = true,
                        label = { Text("Backup code") },
                        modifier = Modifier.fillMaxWidth().testTag("settings_cloud_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = com.example.data.live.CloudBackup.normalize(codeInput).length == 12,
                    onClick = {
                        viewModel.cloudRestore(com.example.data.live.CloudBackup.normalize(codeInput))
                        showCloudRestore = false
                    }
                ) { Text("Restore", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCloudRestore = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Clear all TurfBox data?") },
            text = { Text("This deletes all matches, players, teams, and tournaments stored on this phone. Export a backup first if needed. Connected phones keep their data, and this phone is disconnected.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = scoreColors.coralAccent, contentColor = Color.White)
                ) {
                    Text("Delete Everything", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDefaultRulesDialog) {
        DefaultBoxRulesDialog(
            initial = appPrefs,
            onSave = { updated ->
                onUpdateAppPrefs(updated)
                showDefaultRulesDialog = false
            },
            onDismiss = { showDefaultRulesDialog = false }
        )
    }

    if (showRecycleBin) {
        RecycleBinDialog(
            deletedMatches = deletedMatches,
            onRestore = viewModel::restoreDeletedMatch,
            onDeleteForever = viewModel::permanentlyDeleteMatch,
            onEmptyBin = viewModel::emptyRecycleBin,
            onDismiss = { showRecycleBin = false }
        )
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ThemePreviewCard(
    mode: AppThemeMode,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColors = LocalTurfScoreColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) scoreColors.limeAccent else scoreColors.surfaceBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Visual mini-UI theme preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(mode.previewBg)
                    .border(1.dp, scoreColors.surfaceBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(7.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(mode.previewPrimary)
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(mode.previewSecondary)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(mode.previewCard)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(mode.previewCard)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(mode.previewPrimary.copy(alpha = 0.85f))
                            )
                        }
                    }
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(scoreColors.limeAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = scoreColors.onLimeAccent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Text(
                text = mode.title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) scoreColors.limeAccent else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val scoreColors = LocalTurfScoreColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = scoreColors.onLimeAccent,
                checkedTrackColor = scoreColors.limeAccent
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun DefaultBoxRulesDialog(
    initial: TurfAppPrefs,
    onSave: (TurfAppPrefs) -> Unit,
    onDismiss: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    var overs by remember { mutableIntStateOf(initial.defaultOvers) }
    var players by remember { mutableIntStateOf(initial.defaultPlayersPerSide) }
    var masterCount by remember { mutableIntStateOf(initial.defaultMasterOversCount) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Default Box Rules", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Default overs", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(4, 6, 8, 10, 12).forEach { o ->
                        FilterChip(selected = overs == o, onClick = { overs = o }, label = { Text("$o") })
                    }
                }

                Text("Players a side", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5, 6, 7, 8, 11).forEach { p ->
                        FilterChip(selected = players == p, onClick = { players = p }, label = { Text("$p") })
                    }
                }

                Text("Master over preset (2× only)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = masterCount == 0, onClick = { masterCount = 0 }, label = { Text("Off") })
                    FilterChip(selected = masterCount == 1, onClick = { masterCount = 1 }, label = { Text("1 Over · 2×") })
                    FilterChip(selected = masterCount == 2, onClick = { masterCount = 2 }, label = { Text("2 Overs · 2×") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            defaultOvers = overs,
                            defaultPlayersPerSide = players,
                            defaultMasterOversCount = masterCount,
                            defaultMasterMultiplier = 2
                        )
                    )
                },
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
