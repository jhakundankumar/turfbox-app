package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.theme.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.example.ui.theme.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.engine.CricketEngine
import com.example.data.repository.MatchRepository
import com.example.data.transfer.BleMatchReceiver
import com.example.data.transfer.BleMatchSender
import com.example.data.transfer.BleReceiveState
import com.example.data.transfer.BleSendState
import com.example.data.sync.SyncCodec
import com.example.data.transfer.MatchTransferCodec
import com.example.data.transfer.TransferQrPayload
import com.example.data.transfer.TransferredMatchBundle
import com.example.ui.components.TurfBackButton
import com.example.ui.components.TurfLogoBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurfScoreColors
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private fun requiredSenderBlePermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT
        )
    } else {
        emptyArray()
    }
}

private fun requiredReceiverBlePermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT
        )
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
}

private fun hasAllPermissions(context: Context, permissions: Array<String>): Boolean {
    return permissions.all { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }
}

@Composable
private fun rememberBluetoothEnabledState(): Boolean {
    val context = LocalContext.current
    val adapter = remember(context) {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    }
    var enabled by remember(adapter) { mutableStateOf(adapter?.isEnabled == true) }

    DisposableEffect(context, adapter) {
        enabled = adapter?.isEnabled == true
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    enabled = (state == BluetoothAdapter.STATE_ON)
                }
            }
        }
        val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return enabled
}

// =========================================================================
// PAGE 7 — HAND OVER SCORING (SENDER QR + RADAR + 6 CODE BOXES + BLE)
// =========================================================================

@Composable
fun TransferMatchSenderScreen(
    matchId: Long,
    repository: MatchRepository,
    onBack: () -> Unit,
    onTransferCompleted: () -> Unit = onBack
) {
    val context = LocalContext.current
    val scoreColors = LocalTurfScoreColors.current

    val bleSupported = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
    }
    val isBluetoothEnabled = rememberBluetoothEnabledState()
    val requiredPerms = remember { requiredSenderBlePermissions() }
    var hasPermissions by remember { mutableStateOf(hasAllPermissions(context, requiredPerms)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermissions = hasAllPermissions(context, requiredPerms)
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { }

    var bundle by remember { mutableStateOf<TransferredMatchBundle?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var sessionNonce by remember { mutableIntStateOf(0) }

    val sessionId = remember(matchId, sessionNonce) { MatchTransferCodec.generateSessionId() }
    val sender = remember(context) { BleMatchSender(context.applicationContext) }
    val sendState by sender.state.collectAsStateWithLifecycle()

    LaunchedEffect(matchId) {
        val loaded = repository.exportSingleMatchBundle(matchId)
        if (loaded == null) loadFailed = true else bundle = loaded
    }

    val matchSnapshot = remember(bundle) {
        bundle?.let { CricketEngine.computeMatchSnapshot(it.match, it.balls) }
    }

    val qrPayload = remember(sessionId, matchSnapshot) {
        val snap = matchSnapshot ?: return@remember null
        val inn = snap.activeInnings
        TransferQrPayload(
            sessionId = sessionId,
            title = "${snap.match.teamAName} vs ${snap.match.teamBName}",
            scoreSummary = "${inn.battingTeamName} ${inn.totalRuns}/${inn.wickets} (${inn.oversFormatted} ov)"
        )
    }

    val qrBitmap = remember(qrPayload) {
        qrPayload?.let { payload ->
            MatchTransferCodec.generateQrBitmap(
                content = MatchTransferCodec.encodeQrPayload(payload),
                sizePx = 640
            )
        }
    }

    LaunchedEffect(Unit) {
        if (requiredPerms.isNotEmpty() && !hasPermissions) {
            permissionLauncher.launch(requiredPerms)
        }
    }

    var matchRemovedAfterTransfer by remember { mutableStateOf(false) }

    LaunchedEffect(sendState) {
        if (sendState is BleSendState.Completed && !matchRemovedAfterTransfer) {
            matchRemovedAfterTransfer = true
            repository.deleteMatch(matchId)
        }
    }

    LaunchedEffect(bundle, hasPermissions, isBluetoothEnabled, sessionId, matchRemovedAfterTransfer) {
        val b = bundle ?: return@LaunchedEffect
        if (matchRemovedAfterTransfer) return@LaunchedEffect
        if (bleSupported && hasPermissions && isBluetoothEnabled) {
            sender.start(sessionId = sessionId, bundle = b)
        } else {
            sender.stop()
        }
    }

    DisposableEffect(sender) {
        onDispose { sender.stop() }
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
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Custom Top Bar (Page 7)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TurfBackButton(
                    onClick = { if (matchRemovedAfterTransfer) onTransferCompleted() else onBack() },
                    modifier = Modifier.testTag("transfer_send_back_button")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hand over scoring",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "No internet needed · full ball-by-ball history",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when {
                loadFailed -> {
                    TransferNoticeCard(
                        icon = Icons.Default.ErrorOutline,
                        accent = scoreColors.coralAccent,
                        title = "Match Unavailable",
                        message = "Could not load this match for handover.",
                        buttonLabel = "Back",
                        onAction = onBack
                    )
                }
                bundle == null || matchSnapshot == null -> {
                    Spacer(Modifier.height(48.dp))
                    CircularProgressIndicator(color = scoreColors.limeAccent)
                    Text(
                        text = "Preparing live match package…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                !bleSupported -> {
                    TransferNoticeCard(
                        icon = Icons.Default.Bluetooth,
                        accent = scoreColors.coralAccent,
                        title = "Bluetooth LE Not Supported",
                        message = "This device does not support Bluetooth Low Energy required for direct match handover.",
                        buttonLabel = "Go Back",
                        onAction = onBack
                    )
                }
                !hasPermissions -> {
                    TransferNoticeCard(
                        icon = Icons.Default.Bluetooth,
                        accent = scoreColors.limeAccent,
                        title = "Bluetooth Permission Needed",
                        message = "Allow Nearby Devices (Bluetooth) permission so the new scorer's phone can connect and receive this live match offline.",
                        buttonLabel = "Grant Bluetooth Access",
                        onAction = { permissionLauncher.launch(requiredPerms) },
                        buttonTestTag = "transfer_grant_ble_button"
                    )
                }
                !isBluetoothEnabled -> {
                    TransferNoticeCard(
                        icon = Icons.Default.Bluetooth,
                        accent = scoreColors.amberAccent,
                        title = "Turn On Bluetooth",
                        message = "Enable Bluetooth to broadcast this match over Bluetooth LE. No internet or Wi-Fi is needed.",
                        buttonLabel = "Enable Bluetooth",
                        onAction = {
                            runCatching { enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                        },
                        buttonTestTag = "transfer_enable_bt_button"
                    )
                }
                sendState is BleSendState.Completed -> {
                    val completed = sendState as BleSendState.Completed
                    val inn = matchSnapshot.activeInnings
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transfer_send_completed_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.5.dp, scoreColors.limeAccent)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(scoreColors.turfContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Handover complete",
                                    tint = scoreColors.limeAccent,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Text(
                                text = "Scoring Transferred!",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Live match data was handed over to ${completed.deviceName} and removed from this phone. They can now resume from ${inn.oversFormatted} overs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onTransferCompleted,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scoreColors.limeAccent,
                                    contentColor = scoreColors.onLimeAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("transfer_done_button")
                            ) {
                                Text("Back to Arena", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                else -> {
                    // Concentric Radar Rings + Crisp White QR Square (Page 7)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(276.dp)
                            .testTag("transfer_qr_card"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxR = minOf(size.width, size.height) * 0.49f
                            listOf(1.0f, 0.84f, 0.68f).forEachIndexed { idx, frac ->
                                drawCircle(
                                    color = scoreColors.limeAccent.copy(alpha = 0.08f + idx * 0.04f),
                                    radius = maxR * frac,
                                    center = center,
                                    style = Stroke(width = 1.2.dp.toPx())
                                )
                            }
                        }

                        if (qrBitmap != null) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = Color.White,
                                shadowElevation = 8.dp,
                                modifier = Modifier.size(216.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Match transfer QR code for session $sessionId",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF0C1410),
                                        border = BorderStroke(2.dp, Color.White),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            TurfLogoBadge(size = 24.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // OR ENTER SESSION CODE + 6 Individual Dark Code Boxes
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "OR ENTER SESSION CODE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.sp,
                                fontSize = 10.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val cleanCode = sessionId.uppercase(Locale.US).padEnd(6, ' ').take(6)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("transfer_session_code_text")
                        ) {
                            for (i in 0 until 6) {
                                if (i == 3) {
                                    Text(
                                        text = "–",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    modifier = Modifier.size(width = 42.dp, height = 48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, scoreColors.surfaceBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = cleanCode[i].toString(),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = scoreColors.limeAccent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Nearby via Bluetooth Real BLE Status Card
                    SenderBleStatusCard(
                        state = sendState,
                        matchSummary = "${matchSnapshot.match.teamAName} vs ${matchSnapshot.match.teamBName} · ${matchSnapshot.allBallsCount} balls",
                        onRetry = { sessionNonce += 1 }
                    )

                    // Security / Read-only Footer (Page 7)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "You become read-only once they accept",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SenderBleStatusCard(
    state: BleSendState,
    matchSummary: String,
    onRetry: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = 1.dp,
            color = when (state) {
                is BleSendState.Transferring -> scoreColors.limeAccent
                is BleSendState.Error -> scoreColors.coralAccent
                else -> scoreColors.surfaceBorder
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (state) {
                is BleSendState.Idle -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = scoreColors.skyAccent
                        )
                        Text(
                            text = "Starting Bluetooth LE broadcaster…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is BleSendState.Advertising -> {
                    val kbText = String.format(Locale.US, "%.1f KB", state.payloadBytes / 1024.0)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(scoreColors.skyContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BluetoothSearching,
                                contentDescription = "Nearby via Bluetooth",
                                tint = scoreColors.skyAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Nearby via Bluetooth",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Broadcasting ($kbText) · $matchSummary",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = scoreColors.skyAccent
                        )
                    }
                }
                is BleSendState.Transferring -> {
                    val pct = (state.progress * 100).toInt()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.BluetoothConnected, contentDescription = null, tint = scoreColors.limeAccent)
                        Text(
                            text = "Sending to ${state.deviceName}… $pct%",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = scoreColors.limeAccent
                    )
                    Text(
                        text = "Sent ${state.chunksSent} of ${state.totalChunks} BLE packets",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is BleSendState.Error -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = scoreColors.coralAccent)
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = scoreColors.coralAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restart Transfer")
                    }
                }
                is BleSendState.Completed -> Unit
            }
        }
    }
}

// =========================================================================
// PAGE 12 — RECEIVE MATCH (FULL-BLEED CAMERA + TORCH + 6-BOX CODE SHEET)
// =========================================================================

@Composable
fun ReceiveMatchScannerScreen(
    repository: MatchRepository,
    onBack: () -> Unit,
    onMatchReceived: (Long) -> Unit
) {
    val context = LocalContext.current
    val scoreColors = LocalTurfScoreColors.current

    val bleSupported = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
    }
    val isBluetoothEnabled = rememberBluetoothEnabledState()
    val blePerms = remember { requiredReceiverBlePermissions() }
    val allPerms = remember(blePerms) { arrayOf(Manifest.permission.CAMERA) + blePerms }

    var hasBlePermissions by remember { mutableStateOf(hasAllPermissions(context, blePerms)) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasBlePermissions = hasAllPermissions(context, blePerms)
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { }

    val receiver = remember(context) { BleMatchReceiver(context.applicationContext) }
    val receiveState by receiver.state.collectAsStateWithLifecycle()

    var manualCode by remember { mutableStateOf("") }
    var manualCodeError by remember { mutableStateOf<String?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var importingToDb by remember { mutableStateOf(false) }
    val scanLocked = remember { AtomicBoolean(false) }
    var sharedCode by remember { mutableStateOf<String?>(null) } // "" = type it

    LaunchedEffect(Unit) {
        if (!hasAllPermissions(context, allPerms)) {
            permissionLauncher.launch(allPerms)
        }
    }

    LaunchedEffect(receiveState) {
        if (receiveState is BleReceiveState.Received && !importingToDb) {
            importingToDb = true
            val bundle = (receiveState as BleReceiveState.Received).bundle
            val newMatchId = repository.importTransferredMatch(bundle)
            receiver.stop()
            onMatchReceived(newMatchId)
        }
    }

    DisposableEffect(receiver) {
        onDispose { receiver.stop() }
    }

    fun startBleConnect(payload: TransferQrPayload) {
        scanLocked.set(true)
        manualCodeError = null
        receiver.startReceiving(payload)
    }

    fun resetToScanner() {
        receiver.stop()
        scanLocked.set(false)
        manualCodeError = null
    }

    fun submitManualCode() {
        val clean = manualCode.uppercase(Locale.US).filter { it.isLetterOrDigit() }
        if (clean.length != 6) {
            manualCodeError = "Enter all 6 characters shown on the scorer's phone."
        } else {
            startBleConnect(
                TransferQrPayload(
                    sessionId = clean,
                    title = "Session $clean",
                    scoreSummary = "Connecting over BLE"
                )
            )
        }
    }

    sharedCode?.let { code ->
        JoinSharedMatchDialog(
            scanned = code,
            onDismiss = {
                sharedCode = null
                scanLocked.set(false)
            },
            onJoined = onMatchReceived
        )
    }

    val readyToScan = bleSupported && hasBlePermissions && isBluetoothEnabled && receiveState is BleReceiveState.Idle

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060B09))
    ) {
        // Full-bleed Camera Preview Background
        if (readyToScan && hasCameraPermission) {
            QrCameraPreview(
                torchEnabled = torchEnabled,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("qr_scanner_preview_card"),
                onQrDetected = { rawQr ->
                    if (scanLocked.get()) return@QrCameraPreview
                    if ("/join/" in rawQr) { // a match shared for scoring
                        val code = SyncCodec.codeIn(rawQr)
                        if (code != null && scanLocked.compareAndSet(false, true)) sharedCode = code
                        return@QrCameraPreview
                    }
                    val parsed = MatchTransferCodec.parseQrPayload(rawQr)
                    if (parsed != null && scanLocked.compareAndSet(false, true)) {
                        receiver.startReceiving(parsed)
                    }
                }
            )
            // Soft dark vignette over camera
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xAA060B09),
                                Color(0x22060B09),
                                Color(0xCC060B09)
                            )
                        )
                    )
            )
        }

        // Foreground Layout (Overlay Top Bar + Center Reticle + Elevated Dark Bottom Sheet)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Overlay Header: Close (×) | Receive match | Torch Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("transfer_receive_back_button"),
                    shape = CircleShape,
                    color = Color(0xAA101814),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                Text(
                    text = "Receive match",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )

                Surface(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(enabled = readyToScan && hasCameraPermission) { torchEnabled = !torchEnabled }
                        .testTag("receive_torch_button"),
                    shape = CircleShape,
                    color = if (torchEnabled) scoreColors.limeAccent else Color(0xAA101814),
                    border = BorderStroke(
                        1.dp,
                        if (torchEnabled) scoreColors.limeAccent else Color.White.copy(alpha = 0.16f)
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                            contentDescription = "Toggle flashlight",
                            tint = if (torchEnabled) scoreColors.onLimeAccent else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Middle Center Area: Either Viewfinder Reticle OR Permission/Progress Notice
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    !bleSupported -> {
                        TransferNoticeCard(
                            icon = Icons.Default.Bluetooth,
                            accent = scoreColors.coralAccent,
                            title = "Bluetooth LE Not Supported",
                            message = "This device does not support Bluetooth Low Energy needed to receive a live match.",
                            buttonLabel = "Go Back",
                            onAction = onBack
                        )
                    }
                    !hasBlePermissions -> {
                        TransferNoticeCard(
                            icon = Icons.Default.Bluetooth,
                            accent = scoreColors.limeAccent,
                            title = "Camera & Bluetooth Needed",
                            message = "Grant Camera and Nearby Devices access to scan the scorer's QR code and download the live match.",
                            buttonLabel = "Grant Permissions",
                            onAction = { permissionLauncher.launch(allPerms) },
                            buttonTestTag = "receive_grant_permissions_button"
                        )
                    }
                    !isBluetoothEnabled -> {
                        TransferNoticeCard(
                            icon = Icons.Default.Bluetooth,
                            accent = scoreColors.amberAccent,
                            title = "Turn On Bluetooth",
                            message = "Enable Bluetooth to connect directly to the scorer's phone over BLE.",
                            buttonLabel = "Enable Bluetooth",
                            onAction = {
                                runCatching { enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                            },
                            buttonTestTag = "receive_enable_bt_button"
                        )
                    }
                    receiveState !is BleReceiveState.Idle -> {
                        ReceiverBleProgressCard(
                            state = receiveState,
                            onReset = { resetToScanner() }
                        )
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AnimatedQrReticleBox(
                                accentColor = scoreColors.limeAccent,
                                modifier = Modifier.size(230.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xBB0C1410),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                            ) {
                                Text(
                                    text = if (hasCameraPermission) {
                                        "Point at the scorer's TurfBox QR"
                                    } else {
                                        "Camera permission denied · enter code below"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Elevated Dark Code-Entry Sheet (Page 12)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, scoreColors.surfaceBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Sky-blue BLE Ready pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = scoreColors.skyContainer,
                        border = BorderStroke(1.dp, scoreColors.skyAccent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bluetooth,
                                contentDescription = null,
                                tint = scoreColors.skyAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isBluetoothEnabled && hasBlePermissions) "BLUETOOTH LE READY" else "BLUETOOTH LE REQUIRED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = scoreColors.skyAccent
                            )
                        }
                    }

                    Text(
                        text = "or type the code",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // 6 Segmented Code Boxes backed by BasicTextField
                    BasicTextField(
                        value = manualCode,
                        onValueChange = { raw ->
                            manualCode = raw.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(6)
                            manualCodeError = null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitManualCode() }),
                        textStyle = TextStyle(color = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("receive_manual_code_input"),
                        decorationBox = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (i in 0 until 6) {
                                    if (i == 3) {
                                        Text(
                                            text = "–",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val ch = manualCode.getOrNull(i)?.toString() ?: ""
                                    val isCurrent = i == manualCode.length
                                    Surface(
                                        modifier = Modifier.size(width = 44.dp, height = 50.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(
                                            width = if (isCurrent) 1.5.dp else 1.dp,
                                            color = if (isCurrent) scoreColors.limeAccent else scoreColors.surfaceBorder
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ch.ifBlank { "_" },
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (ch.isNotBlank()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )

                    if (manualCodeError != null) {
                        Text(
                            text = manualCodeError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = scoreColors.coralAccent
                        )
                    }

                    val codeComplete = manualCode.length == 6 && readyToScan
                    Button(
                        onClick = { submitManualCode() },
                        enabled = codeComplete,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scoreColors.limeAccent,
                            contentColor = scoreColors.onLimeAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("receive_manual_connect_button")
                    ) {
                        Text(
                            text = "Connect",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    TextButton(onClick = { sharedCode = "" }, modifier = Modifier.testTag("receive_shared_match_button")) {
                        Text("Score a shared match by link or code", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedQrReticleBox(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_beam")
    val beamProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_y"
    )

    Canvas(modifier = modifier) {
        val left = 8.dp.toPx()
        val top = 8.dp.toPx()
        val right = size.width - left
        val bottom = size.height - top
        val corner = 34.dp.toPx()
        val stroke = 4.dp.toPx()

        // 4 neon-lime rounded corners
        drawLine(accentColor, Offset(left, top), Offset(left + corner, top), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(accentColor, Offset(left, top), Offset(left, top + corner), strokeWidth = stroke, cap = StrokeCap.Round)

        drawLine(accentColor, Offset(right - corner, top), Offset(right, top), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(accentColor, Offset(right, top), Offset(right, top + corner), strokeWidth = stroke, cap = StrokeCap.Round)

        drawLine(accentColor, Offset(left, bottom - corner), Offset(left, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(accentColor, Offset(left, bottom), Offset(left + corner, bottom), strokeWidth = stroke, cap = StrokeCap.Round)

        drawLine(accentColor, Offset(right, bottom - corner), Offset(right, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(accentColor, Offset(right - corner, bottom), Offset(right, bottom), strokeWidth = stroke, cap = StrokeCap.Round)

        // Glowing animated scan line
        val beamY = top + (bottom - top) * beamProgress
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.35f), accentColor, accentColor.copy(alpha = 0.35f), Color.Transparent),
                startX = left,
                endX = right
            ),
            start = Offset(left + 6.dp.toPx(), beamY),
            end = Offset(right - 6.dp.toPx(), beamY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ReceiverBleProgressCard(
    state: BleReceiveState,
    onReset: () -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.2.dp, scoreColors.limeAccent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state) {
                is BleReceiveState.Scanning -> {
                    CircularProgressIndicator(color = scoreColors.limeAccent)
                    Text("Searching for scorer…", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Session ${state.sessionId}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily), color = scoreColors.limeAccent)
                    OutlinedButton(onClick = onReset) { Text("Cancel") }
                }
                is BleReceiveState.Connecting -> {
                    CircularProgressIndicator(color = scoreColors.skyAccent)
                    Text("Connecting to ${state.deviceName}…", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                is BleReceiveState.Receiving -> {
                    val pct = (state.progress * 100).toInt()
                    Text("Downloading match… $pct%", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = scoreColors.limeAccent
                    )
                    Text(
                        "Received ${state.chunksReceived} of ${state.totalChunks} packets (${state.totalBytes} B)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                is BleReceiveState.Received -> {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = scoreColors.limeAccent, modifier = Modifier.size(40.dp))
                    Text("Importing live scorecard…", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                is BleReceiveState.Error -> {
                    Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = scoreColors.coralAccent, modifier = Modifier.size(36.dp))
                    Text("Transfer Failed", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = scoreColors.coralAccent, textAlign = TextAlign.Center)
                    Button(
                        onClick = onReset,
                        colors = ButtonDefaults.buttonColors(containerColor = scoreColors.limeAccent, contentColor = scoreColors.onLimeAccent)
                    ) {
                        Text("Try Again", fontWeight = FontWeight.Bold)
                    }
                }
                is BleReceiveState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun TransferNoticeCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    message: String,
    buttonLabel: String,
    onAction: () -> Unit,
    buttonTestTag: String? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0B120E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .let { if (buttonTestTag != null) it.testTag(buttonTestTag) else it }
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@SuppressLint("UnsafeOptInUsageError")
@Composable
private fun QrCameraPreview(
    torchEnabled: Boolean,
    modifier: Modifier = Modifier,
    onQrDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(boundCamera, torchEnabled) {
        runCatching { boundCamera?.cameraControl?.enableTorch(torchEnabled) }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        providerFuture.addListener(
            {
                runCatching {
                    val cameraProvider = providerFuture.get()
                    boundProvider = cameraProvider
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { imageAnalysis ->
                            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                try {
                                    val decoded = MatchTransferCodec.decodeQrFromImageProxy(imageProxy)
                                    if (!decoded.isNullOrBlank()) {
                                        mainExecutor.execute { onQrDetected(decoded) }
                                    }
                                } finally {
                                    imageProxy.close()
                                }
                            }
                        }

                    cameraProvider.unbindAll()
                    boundCamera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }
            },
            mainExecutor
        )

        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { boundProvider?.unbindAll() }
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
