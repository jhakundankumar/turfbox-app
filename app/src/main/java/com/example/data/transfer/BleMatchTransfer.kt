package com.example.data.transfer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

object BleTransferProtocol {
    val SERVICE_UUID: UUID = UUID.fromString("0000B0C1-0000-1000-8000-00805F9B34FB")
    val META_CHAR_UUID: UUID = UUID.fromString("0000B0C2-0000-1000-8000-00805F9B34FB")
    val CTRL_CHAR_UUID: UUID = UUID.fromString("0000B0C3-0000-1000-8000-00805F9B34FB")
    val DATA_CHAR_UUID: UUID = UUID.fromString("0000B0C4-0000-1000-8000-00805F9B34FB")
    val SERVICE_DATA_UUID: ParcelUuid = ParcelUuid.fromString("0000B0C1-0000-1000-8000-00805F9B34FB")
    const val ACK_CODE: Int = -1
}

sealed interface BleSendState {
    data object Idle : BleSendState
    data class Advertising(
        val sessionId: String,
        val payloadBytes: Int
    ) : BleSendState
    data class Transferring(
        val sessionId: String,
        val deviceName: String,
        val chunksSent: Int,
        val totalChunks: Int
    ) : BleSendState {
        val progress: Float get() = if (totalChunks <= 0) 0f else (chunksSent.toFloat() / totalChunks).coerceIn(0f, 1f)
    }
    data class Completed(val deviceName: String) : BleSendState
    data class Error(val message: String) : BleSendState
}

sealed interface BleReceiveState {
    data object Idle : BleReceiveState
    data class Scanning(val sessionId: String, val matchTitle: String) : BleReceiveState
    data class Connecting(val deviceName: String) : BleReceiveState
    data class Receiving(
        val deviceName: String,
        val chunksReceived: Int,
        val totalChunks: Int,
        val totalBytes: Int
    ) : BleReceiveState {
        val progress: Float get() = if (totalChunks <= 0) 0f else (chunksReceived.toFloat() / totalChunks).coerceIn(0f, 1f)
    }
    data class Received(val bundle: TransferredMatchBundle) : BleReceiveState
    data class Error(val message: String) : BleReceiveState
}

@SuppressLint("MissingPermission")
class BleMatchSender(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _state = MutableStateFlow<BleSendState>(BleSendState.Idle)
    val state: StateFlow<BleSendState> = _state.asStateFlow()

    private var gattServer: BluetoothGattServer? = null
    private var advertiser: BluetoothLeAdvertiser? = null
    private var advertiseCallback: AdvertiseCallback? = null

    private var sessionId: String = ""
    private var compressedPayload: ByteArray = ByteArray(0)
    private var payloadCrc32: Long = 0L
    private var chunkSize: Int = 16
    private var totalChunks: Int = 0
    private var requestedChunkIndex: Int = 0
    private var connectedDeviceLabel: String = "New Scorer"

    fun start(
        sessionId: String,
        bundle: TransferredMatchBundle
    ) {
        stop()
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _state.value = BleSendState.Error("Bluetooth hardware is not available on this device.")
            return
        }
        if (!adapter.isEnabled) {
            _state.value = BleSendState.Error("Please enable Bluetooth to start match transfer.")
            return
        }
        val leAdvertiser = adapter.bluetoothLeAdvertiser
        if (leAdvertiser == null) {
            _state.value = BleSendState.Error("This device does not support BLE Peripheral advertising.")
            return
        }

        this.sessionId = sessionId
        this.compressedPayload = MatchTransferCodec.compressBundle(bundle)
        this.payloadCrc32 = MatchTransferCodec.computeCrc32(compressedPayload)
        this.chunkSize = 16
        this.totalChunks = computeTotalChunks(compressedPayload.size, chunkSize)
        this.requestedChunkIndex = 0
        this.advertiser = leAdvertiser

        try {
            val server = bluetoothManager?.openGattServer(context, gattServerCallback)
            if (server == null) {
                _state.value = BleSendState.Error("Unable to start BLE GATT server.")
                return
            }
            this.gattServer = server

            val service = BluetoothGattService(
                BleTransferProtocol.SERVICE_UUID,
                BluetoothGattService.SERVICE_TYPE_PRIMARY
            )
            val metaChar = BluetoothGattCharacteristic(
                BleTransferProtocol.META_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_READ,
                BluetoothGattCharacteristic.PERMISSION_READ
            )
            val ctrlChar = BluetoothGattCharacteristic(
                BleTransferProtocol.CTRL_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
                BluetoothGattCharacteristic.PERMISSION_WRITE
            )
            val dataChar = BluetoothGattCharacteristic(
                BleTransferProtocol.DATA_CHAR_UUID,
                BluetoothGattCharacteristic.PROPERTY_READ,
                BluetoothGattCharacteristic.PERMISSION_READ
            )
            service.addCharacteristic(metaChar)
            service.addCharacteristic(ctrlChar)
            service.addCharacteristic(dataChar)
            server.addService(service)

            val settings = AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(true)
                .setTimeout(0)
                .build()

            val advertiseData = AdvertiseData.Builder()
                .setIncludeDeviceName(false)
                .addServiceUuid(ParcelUuid(BleTransferProtocol.SERVICE_UUID))
                .build()

            // Put 6-byte session ID in Scan Response so advertisement never exceeds 31-byte BLE limit
            val scanResponse = AdvertiseData.Builder()
                .setIncludeDeviceName(false)
                .addServiceData(BleTransferProtocol.SERVICE_DATA_UUID, sessionId.toByteArray(Charsets.UTF_8))
                .build()

            val callback = object : AdvertiseCallback() {
                override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                    _state.value = BleSendState.Advertising(
                        sessionId = sessionId,
                        payloadBytes = compressedPayload.size
                    )
                }

                override fun onStartFailure(errorCode: Int) {
                    _state.value = BleSendState.Error("BLE advertising failed (code $errorCode). Ensure Bluetooth is enabled.")
                }
            }
            this.advertiseCallback = callback
            leAdvertiser.startAdvertising(settings, advertiseData, scanResponse, callback)
        } catch (se: SecurityException) {
            _state.value = BleSendState.Error("Missing Bluetooth permission: ${se.message}")
        } catch (t: Throwable) {
            _state.value = BleSendState.Error("BLE server error: ${t.message ?: "unknown error"}")
        }
    }

    fun stop() {
        runCatching {
            advertiseCallback?.let { cb -> advertiser?.stopAdvertising(cb) }
        }
        runCatching {
            gattServer?.clearServices()
            gattServer?.close()
        }
        advertiseCallback = null
        advertiser = null
        gattServer = null
        if (_state.value !is BleSendState.Completed) {
            _state.value = BleSendState.Idle
        }
    }

    private fun computeTotalChunks(size: Int, perChunk: Int): Int {
        if (size <= 0) return 1
        return (size + perChunk - 1) / perChunk
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {

        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                connectedDeviceLabel = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "New Scorer"
                chunkSize = 16
                totalChunks = computeTotalChunks(compressedPayload.size, chunkSize)
                requestedChunkIndex = 0
                _state.value = BleSendState.Transferring(
                    sessionId = sessionId,
                    deviceName = connectedDeviceLabel,
                    chunksSent = 0,
                    totalChunks = totalChunks
                )
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (_state.value !is BleSendState.Completed) {
                    _state.value = BleSendState.Advertising(
                        sessionId = sessionId,
                        payloadBytes = compressedPayload.size
                    )
                }
            }
        }

        override fun onMtuChanged(device: BluetoothDevice, mtu: Int) {
            // Reserve 3 bytes ATT header + 4 bytes chunk index header
            chunkSize = (mtu - 7).coerceIn(14, 460)
            totalChunks = computeTotalChunks(compressedPayload.size, chunkSize)
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            val server = gattServer ?: return
            when (characteristic.uuid) {
                BleTransferProtocol.META_CHAR_UUID -> {
                    val metaJson = JSONObject().apply {
                        put("sid", sessionId)
                        put("size", compressedPayload.size)
                        put("cs", chunkSize)
                        put("tc", totalChunks)
                        put("crc", payloadCrc32)
                    }.toString().toByteArray(Charsets.UTF_8)
                    val slice = if (offset >= metaJson.size) ByteArray(0) else metaJson.copyOfRange(offset, metaJson.size)
                    server.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
                }
                BleTransferProtocol.DATA_CHAR_UUID -> {
                    val idx = requestedChunkIndex.coerceIn(0, (totalChunks - 1).coerceAtLeast(0))
                    val start = idx * chunkSize
                    val end = minOf(start + chunkSize, compressedPayload.size)
                    val dataLen = (end - start).coerceAtLeast(0)
                    val frame = ByteBuffer.allocate(4 + dataLen).order(ByteOrder.BIG_ENDIAN).apply {
                        putInt(idx)
                        if (dataLen > 0) put(compressedPayload, start, dataLen)
                    }.array()
                    val slice = if (offset >= frame.size) ByteArray(0) else frame.copyOfRange(offset, frame.size)
                    server.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
                    _state.value = BleSendState.Transferring(
                        sessionId = sessionId,
                        deviceName = connectedDeviceLabel,
                        chunksSent = (idx + 1).coerceAtMost(totalChunks),
                        totalChunks = totalChunks
                    )
                }
                else -> {
                    server.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
                }
            }
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            val server = gattServer ?: return
            if (characteristic.uuid == BleTransferProtocol.CTRL_CHAR_UUID && value != null && value.size >= 4) {
                val cmd = ByteBuffer.wrap(value, 0, 4).order(ByteOrder.BIG_ENDIAN).int
                if (cmd == BleTransferProtocol.ACK_CODE) {
                    if (responseNeeded) {
                        server.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, null)
                    }
                    _state.value = BleSendState.Completed(connectedDeviceLabel)
                    runCatching { advertiseCallback?.let { advertiser?.stopAdvertising(it) } }
                } else {
                    requestedChunkIndex = cmd.coerceAtLeast(0)
                    if (responseNeeded) {
                        server.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, null)
                    }
                }
            } else if (responseNeeded) {
                server.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
            }
        }
    }
}

@SuppressLint("MissingPermission")
class BleMatchReceiver(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<BleReceiveState>(BleReceiveState.Idle)
    val state: StateFlow<BleReceiveState> = _state.asStateFlow()

    private var scanner: BluetoothLeScanner? = null
    private var scanCallback: ScanCallback? = null
    private var gatt: BluetoothGatt? = null

    private var targetSessionId: String = ""
    private var connectedDeviceLabel: String = "Scorer Phone"
    private var expectedSize: Int = 0
    private var totalChunks: Int = 0
    private var expectedCrc: Long = 0L
    private var nextChunkIndex: Int = 0
    private var assembledStream = ByteArrayOutputStream()
    private var ctrlChar: BluetoothGattCharacteristic? = null
    private var dataChar: BluetoothGattCharacteristic? = null
    private var sendingAck: Boolean = false
    private var completedBundle: TransferredMatchBundle? = null

    private val scanTimeoutRunnable = Runnable {
        if (_state.value is BleReceiveState.Scanning) {
            stopScanOnly()
            _state.value = BleReceiveState.Error("Scorer phone not found nearby. Keep both phones close with Bluetooth on and try again.")
        }
    }

    fun startReceiving(payload: TransferQrPayload) {
        stop()
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _state.value = BleReceiveState.Error("Bluetooth hardware is not available on this device.")
            return
        }
        if (!adapter.isEnabled) {
            _state.value = BleReceiveState.Error("Please enable Bluetooth before scanning.")
            return
        }
        val leScanner = adapter.bluetoothLeScanner
        if (leScanner == null) {
            _state.value = BleReceiveState.Error("BLE scanner is unavailable on this device.")
            return
        }

        targetSessionId = payload.sessionId.uppercase()
        assembledStream = ByteArrayOutputStream()
        nextChunkIndex = 0
        sendingAck = false
        completedBundle = null
        scanner = leScanner

        _state.value = BleReceiveState.Scanning(
            sessionId = targetSessionId,
            matchTitle = payload.title
        )

        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(BleTransferProtocol.SERVICE_UUID))
            .build()

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val serviceData = result.scanRecord?.getServiceData(BleTransferProtocol.SERVICE_DATA_UUID)
                val advertisedSid = serviceData?.toString(Charsets.UTF_8)?.trim()?.uppercase()
                if (advertisedSid == targetSessionId) {
                    stopScanOnly()
                    connectToDevice(result.device)
                }
            }

            override fun onScanFailed(errorCode: Int) {
                stopScanOnly()
                _state.value = BleReceiveState.Error("BLE scan failed (code $errorCode). Please try again.")
            }
        }
        scanCallback = cb

        try {
            leScanner.startScan(listOf(filter), settings, cb)
            mainHandler.postDelayed(scanTimeoutRunnable, 25_000L)
        } catch (se: SecurityException) {
            _state.value = BleReceiveState.Error("Missing Bluetooth scan permission: ${se.message}")
        }
    }

    private fun stopScanOnly() {
        mainHandler.removeCallbacks(scanTimeoutRunnable)
        runCatching {
            scanCallback?.let { cb -> scanner?.stopScan(cb) }
        }
        scanCallback = null
    }

    private fun connectToDevice(device: BluetoothDevice) {
        connectedDeviceLabel = runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Scorer Phone"
        _state.value = BleReceiveState.Connecting(connectedDeviceLabel)
        try {
            gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (se: SecurityException) {
            _state.value = BleReceiveState.Error("Missing Bluetooth connect permission: ${se.message}")
        }
    }

    fun stop() {
        stopScanOnly()
        runCatching {
            gatt?.disconnect()
            gatt?.close()
        }
        gatt = null
        ctrlChar = null
        dataChar = null
        if (_state.value !is BleReceiveState.Received) {
            _state.value = BleReceiveState.Idle
        }
    }

    private fun writeIntCharacteristic(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: Int
    ) {
        val bytes = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(value).array()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, bytes, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            characteristic.value = bytes
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    private fun requestNextChunkOrFinalize(gatt: BluetoothGatt) {
        val control = ctrlChar ?: return
        if (nextChunkIndex < totalChunks) {
            writeIntCharacteristic(gatt, control, nextChunkIndex)
        } else {
            val allBytes = assembledStream.toByteArray()
            val actualCrc = MatchTransferCodec.computeCrc32(allBytes)
            if (actualCrc != expectedCrc || allBytes.size != expectedSize) {
                _state.value = BleReceiveState.Error("Transfer checksum mismatch. Please scan again.")
                stop()
                return
            }
            val parsed = runCatching { MatchTransferCodec.decompressBundle(allBytes) }.getOrNull()
            if (parsed == null) {
                _state.value = BleReceiveState.Error("Received match payload could not be decoded.")
                stop()
                return
            }
            completedBundle = parsed
            sendingAck = true
            writeIntCharacteristic(gatt, control, BleTransferProtocol.ACK_CODE)
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                if (!gatt.requestMtu(512)) {
                    gatt.discoverServices()
                }
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                if (completedBundle == null && _state.value !is BleReceiveState.Received && _state.value !is BleReceiveState.Error) {
                    _state.value = BleReceiveState.Error("Disconnected from scorer phone before transfer finished.")
                }
                runCatching { gatt.close() }
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            gatt.discoverServices()
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _state.value = BleReceiveState.Error("BLE service discovery failed (status $status).")
                stop()
                return
            }
            val service = gatt.getService(BleTransferProtocol.SERVICE_UUID)
            if (service == null) {
                _state.value = BleReceiveState.Error("TurfBox transfer service not found on scorer phone.")
                stop()
                return
            }
            val meta = service.getCharacteristic(BleTransferProtocol.META_CHAR_UUID)
            ctrlChar = service.getCharacteristic(BleTransferProtocol.CTRL_CHAR_UUID)
            dataChar = service.getCharacteristic(BleTransferProtocol.DATA_CHAR_UUID)
            if (meta == null || ctrlChar == null || dataChar == null) {
                _state.value = BleReceiveState.Error("Transfer characteristics unavailable.")
                stop()
                return
            }
            gatt.readCharacteristic(meta)
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            handleCharacteristicRead(gatt, characteristic.uuid, value, status)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                handleCharacteristicRead(gatt, characteristic.uuid, characteristic.value ?: ByteArray(0), status)
            }
        }

        private fun handleCharacteristicRead(
            gatt: BluetoothGatt,
            uuid: UUID,
            value: ByteArray,
            status: Int
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _state.value = BleReceiveState.Error("BLE read error (status $status).")
                stop()
                return
            }
            when (uuid) {
                BleTransferProtocol.META_CHAR_UUID -> {
                    val parsedMeta = runCatching { JSONObject(value.toString(Charsets.UTF_8)) }.getOrNull()
                    if (parsedMeta == null) {
                        _state.value = BleReceiveState.Error("Invalid transfer metadata.")
                        stop()
                        return
                    }
                    val sid = parsedMeta.optString("sid", "").uppercase()
                    if (sid != targetSessionId) {
                        _state.value = BleReceiveState.Error("Session mismatch. Please re-scan the QR code.")
                        stop()
                        return
                    }
                    expectedSize = parsedMeta.optInt("size", 0)
                    totalChunks = parsedMeta.optInt("tc", 0)
                    expectedCrc = parsedMeta.optLong("crc", 0L)
                    assembledStream = ByteArrayOutputStream(expectedSize.coerceAtLeast(256))
                    nextChunkIndex = 0
                    _state.value = BleReceiveState.Receiving(
                        deviceName = connectedDeviceLabel,
                        chunksReceived = 0,
                        totalChunks = totalChunks,
                        totalBytes = expectedSize
                    )
                    requestNextChunkOrFinalize(gatt)
                }
                BleTransferProtocol.DATA_CHAR_UUID -> {
                    if (value.size < 4) {
                        _state.value = BleReceiveState.Error("Malformed data chunk received.")
                        stop()
                        return
                    }
                    val chunkIdx = ByteBuffer.wrap(value, 0, 4).order(ByteOrder.BIG_ENDIAN).int
                    if (chunkIdx == nextChunkIndex) {
                        if (value.size > 4) {
                            assembledStream.write(value, 4, value.size - 4)
                        }
                        nextChunkIndex += 1
                        _state.value = BleReceiveState.Receiving(
                            deviceName = connectedDeviceLabel,
                            chunksReceived = nextChunkIndex,
                            totalChunks = totalChunks,
                            totalBytes = expectedSize
                        )
                    }
                    requestNextChunkOrFinalize(gatt)
                }
            }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                if (sendingAck && completedBundle != null) {
                    val bundle = completedBundle!!
                    _state.value = BleReceiveState.Received(bundle)
                    runCatching { gatt.disconnect(); gatt.close() }
                } else {
                    _state.value = BleReceiveState.Error("BLE control write failed (status $status).")
                    stop()
                }
                return
            }
            if (sendingAck && completedBundle != null) {
                val bundle = completedBundle!!
                _state.value = BleReceiveState.Received(bundle)
                runCatching { gatt.disconnect(); gatt.close() }
            } else {
                dataChar?.let { gatt.readCharacteristic(it) }
            }
        }
    }
}
