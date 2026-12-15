package com.example.unveilpatient.doctor.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.unveilpatient.data.local.ConsentBlackBoxLedger
import com.example.unveilpatient.data.local.ConsentBlackBoxRepository
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.UnveilDatabase
import com.example.unveilpatient.doctor.protocol.DoctorDataRequest
import com.unveil.core.crypto.UnveilCryptoV2
import com.unveil.core.protocol.BinaryChunkCodec
import com.unveil.core.protocol.ChunkReassembler
import com.unveil.core.protocol.ClinicQrPayloadV2
import com.unveil.core.protocol.DoctorTakeHomePlanV2
import com.unveil.core.protocol.MaskedBriefingV2
import com.unveil.core.protocol.PatientEcdhHandshakeV2
import com.unveil.core.protocol.SessionReadyV2
import com.unveil.core.protocol.UnveilProtocolV2
import com.unveil.core.protocol.WindowAckV2
import com.unveil.core.protocol.WipeReceiptV2
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyPair
import java.util.concurrent.atomic.AtomicInteger

/**
 * Unveil Patient BLE V2 GATT Server Repository (Patient-Owned Push).
 *
 * Streams 20-byte UNV2 binary frames protected by CRC-16-CCITT (0x1021),
 * GZIP compression, secp256r1 ECDH + HKDF-SHA256 + deterministic 96-bit anti-replay AES-256-GCM.
 */
@SuppressLint("MissingPermission")
class UnveilBleRepository(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val bluetoothLeAdvertiser: BluetoothLeAdvertiser? = bluetoothAdapter?.bluetoothLeAdvertiser

    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val jsonCodec = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val chunkReassembler = ChunkReassembler()
    private val notifyMutex = Mutex()

    private var gattServer: BluetoothGattServer? = null
    private var connectedDevice: BluetoothDevice? = null
    private var activeSessionId: String? = null
    private var currentConnectionId: Long = 0L
    private var negotiatedMtu: Int = 247

    private var ephemeralKeyPair: KeyPair? = null
    private var sessionMaterial: UnveilCryptoV2.DerivedSessionMaterial? = null
    private val messageIdSeq = AtomicInteger(1)
    private var txCounter: Long = 1L
    private var lastAcceptedRxCounter: Long = -1L
    private var pendingNotifyAck: CompletableDeferred<Int>? = null
    private val lastSentFrames = mutableListOf<ByteArray>()

    private val _bleState = MutableStateFlow<BleConnectionState>(BleConnectionState.Idle)
    val bleState: StateFlow<BleConnectionState> = _bleState.asStateFlow()

    @Deprecated("Doctor-pull requests are disabled in UNV2")
    private val _incomingRequest = MutableStateFlow<DoctorDataRequest?>(null)
    val incomingRequest: StateFlow<DoctorDataRequest?> = _incomingRequest.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _transferProgressPct = MutableStateFlow(0f)
    val transferProgressPct: StateFlow<Float> = _transferProgressPct.asStateFlow()

    private val _activeTrustMatchCode = MutableStateFlow<String?>(null)
    val activeTrustMatchCode: StateFlow<String?> = _activeTrustMatchCode.asStateFlow()

    private val _receivedTakeHomePlan = MutableStateFlow<DoctorTakeHomePlanV2?>(null)
    val receivedTakeHomePlan: StateFlow<DoctorTakeHomePlanV2?> = _receivedTakeHomePlan.asStateFlow()

    private val _receivedWipeReceipt = MutableStateFlow<WipeReceiptV2?>(null)
    val receivedWipeReceipt: StateFlow<WipeReceiptV2?> = _receivedWipeReceipt.asStateFlow()

    private val _statusDetail = MutableStateFlow<String?>(null)
    val statusDetail: StateFlow<String?> = _statusDetail.asStateFlow()

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            _isAdvertising.value = true
            _bleState.value = BleConnectionState.Advertising
            Log.d(TAG, "UNV2 BLE beacon active (${UnveilProtocolV2.SERVICE_UUID_V2})")
        }

        override fun onStartFailure(errorCode: Int) {
            _isAdvertising.value = false
            val errorMsg = when (errorCode) {
                ADVERTISE_FAILED_ALREADY_STARTED -> "Advertising already started"
                ADVERTISE_FAILED_DATA_TOO_LARGE -> "Advertising payload exceeds 31 bytes"
                ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "BLE peripheral advertising unsupported"
                ADVERTISE_FAILED_INTERNAL_ERROR -> "Internal BLE advertising error"
                ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "Too many BLE advertisers"
                else -> "BLE advertising error ($errorCode)"
            }
            _bleState.value = BleConnectionState.Error(errorMsg)
        }
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {

        override fun onServiceAdded(status: Int, service: BluetoothGattService) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                if (_bleState.value is BleConnectionState.Starting) {
                    executeStartAdvertising()
                }
            } else {
                _bleState.value = BleConnectionState.Error("GATT service add failed ($status)")
            }
        }

        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            val deviceName = try { device.name } catch (_: Exception) { null } ?: "Clinic Receiver"
            val deviceAddress = device.address

            if (newState == BluetoothGatt.STATE_CONNECTED) {
                if (connectedDevice != null && connectedDevice?.address != deviceAddress) {
                    gattServer?.cancelConnection(device)
                    return
                }
                connectedDevice = device
                _connectedDeviceName.value = deviceName
                _bleState.value = BleConnectionState.Connected(deviceName, deviceAddress)
            } else if (newState == BluetoothGatt.STATE_DISCONNECTED) {
                if (connectedDevice?.address == deviceAddress || connectedDevice == null) {
                    connectedDevice = null
                    activeSessionId = null
                    _connectedDeviceName.value = null
                    sessionMaterial?.zeroize()
                    sessionMaterial = null
                    chunkReassembler.clear()
                    pendingNotifyAck?.cancel()
                    _bleState.value = if (_isAdvertising.value) {
                        BleConnectionState.Advertising
                    } else {
                        BleConnectionState.Disconnected("Clinic link closed.")
                    }
                }
            }
        }

        override fun onMtuChanged(device: BluetoothDevice, mtu: Int) {
            negotiatedMtu = mtu.coerceIn(64, 517)
            Log.d(TAG, "UNV2 negotiated MTU: $negotiatedMtu")
        }

        override fun onNotificationSent(device: BluetoothDevice, status: Int) {
            pendingNotifyAck?.complete(status)
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == UnveilBleProtocol.CONTROL_CHARACTERISTIC_UUID) {
                val payload = "UNV2:PATIENT_PUSH_ONLY".toByteArray(Charsets.UTF_8)
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, payload)
            } else {
                // Zero PHI can ever be read from DATA characteristic by pull
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_READ_NOT_PERMITTED, offset, null)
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
            if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
            }
            val bytes = value ?: return
            ioScope.launch {
                handleIncomingDoctorFrame(bytes)
            }
        }

        override fun onDescriptorWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            if (descriptor.uuid == UnveilBleProtocol.CCCD_UUID) {
                @Suppress("DEPRECATION")
                descriptor.value = value
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                }
            } else if (responseNeeded) {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
            }
        }
    }

    private suspend fun handleIncomingDoctorFrame(rawBytes: ByteArray) {
        runCatching {
            val frame = BinaryChunkCodec.decodeFrame(rawBytes)
            val (_, reassembled) = chunkReassembler.onFrame(frame)
            if (reassembled == null) return

            when (reassembled.opcode) {
                UnveilProtocolV2.OP_SESSION_READY -> {
                    val ready = jsonCodec.decodeFromString<SessionReadyV2>(
                        reassembled.payload.toString(Charsets.UTF_8)
                    )
                    if (ready.trustMatchVerified) {
                        _activeTrustMatchCode.value = ready.trustMatchCode
                        _bleState.value = BleConnectionState.SecureSessionEstablished(
                            sessionId = ready.sessionId,
                            doctorIdentity = "${ready.doctorDisplayName} · ${ready.clinicName}"
                        )
                    } else {
                        _bleState.value = BleConnectionState.Error("Trust Match Code mismatch with Clinic QR.")
                    }
                }
                UnveilProtocolV2.OP_WINDOW_ACK -> {
                    val ack = jsonCodec.decodeFromString<WindowAckV2>(
                        reassembled.payload.toString(Charsets.UTF_8)
                    )
                    if (ack.complete) {
                        _transferProgressPct.value = 100f
                        _statusDetail.value = "All ${ack.totalChunks} encrypted UNV2 frames verified by clinic."
                    } else if (ack.missingSeqs.isNotEmpty()) {
                        retransmitMissingChunks(ack.missingSeqs)
                    }
                }
                UnveilProtocolV2.OP_DOCTOR_CARE_PLAN_PUSH -> {
                    val material = sessionMaterial
                        ?: throw SecurityException("Received Doctor care plan without active ECDH session key")
                    val sessionId = activeSessionId
                        ?: throw SecurityException("Missing active sessionId for care plan")
                    val (counter, compressed) = UnveilCryptoV2.decryptEnvelope(
                        aesKey = material.asSecretKey(),
                        directionPrefix = UnveilCryptoV2.DIRECTION_DOCTOR_TO_PATIENT,
                        lastAcceptedCounter = lastAcceptedRxCounter,
                        sessionId = sessionId,
                        opcode = UnveilProtocolV2.OP_DOCTOR_CARE_PLAN_PUSH,
                        envelope = reassembled.payload
                    )
                    lastAcceptedRxCounter = counter
                    val plainBytes = if ((reassembled.flags and UnveilProtocolV2.FLAG_COMPRESSED_GZIP) != 0) {
                        UnveilCryptoV2.gzipDecompress(compressed)
                    } else {
                        compressed
                    }
                    val plan = jsonCodec.decodeFromString<DoctorTakeHomePlanV2>(
                        plainBytes.toString(Charsets.UTF_8)
                    )
                    _receivedTakeHomePlan.value = plan
                    _statusDetail.value = "Received two-way take-home care plan from ${plan.doctorDisplayName}."

                    // Persist Doctor Care Plan into Patient Room Database (Health Records)
                    runCatching {
                        val recordNotes = buildString {
                            append("Biological Explanation:\n").append(plan.biologicalExplanation).append("\n\n")
                            append("Recommended Follow-Up:\n").append(plan.recommendedFollowUp)
                            if (plan.counselingReferralNote.isNotBlank()) {
                                append("\n\nCounseling Care:\n").append(plan.counselingReferralNote)
                            }
                            if (plan.reassuranceNote.isNotBlank()) {
                                append("\n\nReassurance:\n").append(plan.reassuranceNote)
                            }
                        }
                        val db = UnveilDatabase.getInstance(context)
                        db.healthRecordDao().insertRecord(
                            HealthRecordEntity(
                                title = "Care Plan - ${plan.doctorDisplayName} (${plan.clinicName})",
                                category = "Previous Diagnoses",
                                recordDate = if (plan.issuedAtMillis > 0) plan.issuedAtMillis else System.currentTimeMillis(),
                                notes = recordNotes,
                                includeInAiAnalysis = true
                            )
                        )
                    }.onFailure { err ->
                        Log.e(TAG, "Failed to persist Doctor take-home care plan into Room DB", err)
                    }
                }
                UnveilProtocolV2.OP_EPHEMERAL_WIPED -> {
                    val receipt = jsonCodec.decodeFromString<WipeReceiptV2>(
                        reassembled.payload.toString(Charsets.UTF_8)
                    )
                    _receivedWipeReceipt.value = receipt
                    _statusDetail.value = "Clinic wiped dossier (${receipt.triggerReason}). Proof ${receipt.proofDigestHex.take(12)}..."
                    runCatching {
                        val db = UnveilDatabase.getInstance(context)
                        ConsentBlackBoxRepository(db.consentBlackBoxDao()).appendEvent(
                            sessionId = receipt.sessionId,
                            doctorIdentifier = _connectedDeviceName.value ?: "CLINIC_RECEIVER",
                            maskingLevel = 0,
                            recordCount = 0,
                            trustMatchCode = _activeTrustMatchCode.value ?: "0000",
                            eventType = ConsentBlackBoxLedger.EVENT_WIPE_RECEIPT_VERIFIED
                        )
                    }
                }
                else -> {
                    Log.w(TAG, "Ignoring unsupported Doctor opcode: ${reassembled.opcode}")
                }
            }
        }.onFailure { err ->
            Log.e(TAG, "UNV2 incoming frame error", err)
            _statusDetail.value = "Frame verification error: ${err.message}"
        }
    }

    /**
     * Executes Patient-Owned Push:
     * 1. ECDH key agreement against ClinicQrPayloadV2.doctorEphemeralPubKeyBase64
     * 2. Symmetric 4-digit Trust Match Code derivation + session AES-256-GCM key
     * 3. Immutable ConsentBlackBox ledger append BEFORE leaving device
     * 4. GZIP + AES-256-GCM ("PTOD") + 20B UNV2 binary chunk streaming over GATT notify
     */
    suspend fun pushMaskedBriefingV2(
        clinicQr: ClinicQrPayloadV2?,
        briefing: MaskedBriefingV2
    ): Result<PushOutcome> {
        return runCatching {
            activeSessionId = briefing.sessionId
            txCounter = 1L
            lastAcceptedRxCounter = -1L

            val kp = UnveilCryptoV2.generateEphemeralKeyPair()
            ephemeralKeyPair = kp

            val derivedMaterial: UnveilCryptoV2.DerivedSessionMaterial
            val trustCode: String
            val doctorIdentifier: String

            if (clinicQr != null) {
                val docPub = UnveilCryptoV2.decodePublicKeyBase64(clinicQr.doctorEphemeralPubKeyBase64)
                derivedMaterial = UnveilCryptoV2.deriveSessionMaterial(
                    localPrivateKey = kp.private,
                    peerPublicKey = docPub,
                    doctorPublicKeyBytes = docPub.encoded,
                    patientPublicKeyBytes = kp.public.encoded,
                    sessionNonceHex = clinicQr.sessionNonceHex
                )
                trustCode = derivedMaterial.trustMatchCode
                doctorIdentifier = "${clinicQr.doctorId}|${clinicQr.clinicName}"
            } else {
                // Local standalone cryptographic envelope build when Clinic QR hasn't been scanned yet
                val scratchPair = UnveilCryptoV2.generateEphemeralKeyPair()
                val nonce = UnveilCryptoV2.generateSessionNonceHex(16)
                derivedMaterial = UnveilCryptoV2.deriveSessionMaterial(
                    localPrivateKey = kp.private,
                    peerPublicKey = scratchPair.public,
                    doctorPublicKeyBytes = scratchPair.public.encoded,
                    patientPublicKeyBytes = kp.public.encoded,
                    sessionNonceHex = nonce
                )
                trustCode = derivedMaterial.trustMatchCode
                doctorIdentifier = "UNPAIRED_LOCAL_SEAL"
            }

            sessionMaterial?.zeroize()
            sessionMaterial = derivedMaterial
            _activeTrustMatchCode.value = trustCode

            val boundBriefing = briefing.copy(trustMatchCode = trustCode)
            val briefJsonBytes = jsonCodec.encodeToString(boundBriefing).toByteArray(Charsets.UTF_8)
            val compressed = UnveilCryptoV2.gzipCompress(briefJsonBytes)
            val encryptedEnvelope = UnveilCryptoV2.encryptEnvelope(
                aesKey = derivedMaterial.asSecretKey(),
                directionPrefix = UnveilCryptoV2.DIRECTION_PATIENT_TO_DOCTOR,
                counter = txCounter++,
                sessionId = boundBriefing.sessionId,
                opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
                plaintext = compressed
            )

            val maxChunkPayload = (negotiatedMtu - 28).coerceIn(160, 420)
            val binaryFrames = BinaryChunkCodec.encodeMessage(
                opcode = UnveilProtocolV2.OP_PATIENT_BRIEF_PUSH,
                messageId = messageIdSeq.getAndIncrement(),
                payload = encryptedEnvelope,
                baseFlags = UnveilProtocolV2.FLAG_COMPRESSED_GZIP or UnveilProtocolV2.FLAG_ENCRYPTED_GCM,
                maxChunkPayloadBytes = maxChunkPayload
            )

            synchronized(lastSentFrames) {
                lastSentFrames.clear()
                lastSentFrames.addAll(binaryFrames)
            }

            val db = UnveilDatabase.getInstance(context)
            ConsentBlackBoxRepository(db.consentBlackBoxDao()).appendEvent(
                sessionId = boundBriefing.sessionId,
                doctorIdentifier = doctorIdentifier,
                maskingLevel = boundBriefing.maskingLevel.level,
                recordCount = boundBriefing.sourceRecordIds.size,
                trustMatchCode = trustCode,
                eventType = ConsentBlackBoxLedger.EVENT_BRIEF_PUSHED
            )

            val device = connectedDevice
            if (device != null && gattServer != null && clinicQr != null) {
                _bleState.value = BleConnectionState.Transferring
                _transferProgressPct.value = 0f

                val helloPayload = jsonCodec.encodeToString(
                    PatientEcdhHandshakeV2(
                        sessionId = boundBriefing.sessionId,
                        sessionNonceHex = clinicQr.sessionNonceHex,
                        patientEphemeralPubKeyBase64 = UnveilCryptoV2.encodePublicKeyBase64(kp.public),
                        trustMatchCodePreview = trustCode,
                        maskingLevel = boundBriefing.maskingLevel
                    )
                ).toByteArray(Charsets.UTF_8)

                val helloFrames = BinaryChunkCodec.encodeMessage(
                    opcode = UnveilProtocolV2.OP_CLIENT_HELLO,
                    messageId = messageIdSeq.getAndIncrement(),
                    payload = helloPayload,
                    baseFlags = 0,
                    maxChunkPayloadBytes = maxChunkPayload
                )

                for (frame in helloFrames) {
                    sendNotify(device, UnveilBleProtocol.CONTROL_CHARACTERISTIC_UUID, frame)
                }

                binaryFrames.forEachIndexed { idx, frame ->
                    sendNotify(device, UnveilBleProtocol.DATA_CHARACTERISTIC_UUID, frame)
                    _transferProgressPct.value = ((idx + 1).toFloat() / binaryFrames.size.toFloat()) * 100f
                }

                _bleState.value = BleConnectionState.SecureSessionEstablished(
                    sessionId = boundBriefing.sessionId,
                    doctorIdentity = clinicQr.doctorDisplayName
                )
                _statusDetail.value = "Pushed ${binaryFrames.size} encrypted UNV2 frames over BLE V2 (Trust #$trustCode)."
                PushOutcome(
                    transmittedOverBle = true,
                    frameCount = binaryFrames.size,
                    encryptedBytes = encryptedEnvelope.size,
                    trustMatchCode = trustCode
                )
            } else {
                _transferProgressPct.value = 100f
                _statusDetail.value = "Sealed ${binaryFrames.size} UNV2 frames locally (${encryptedEnvelope.size} B) & logged to Black-Box. Connect Doctor BLE link to stream."
                PushOutcome(
                    transmittedOverBle = false,
                    frameCount = binaryFrames.size,
                    encryptedBytes = encryptedEnvelope.size,
                    trustMatchCode = trustCode
                )
            }
        }
    }

    private suspend fun retransmitMissingChunks(missingSeqs: List<Int>) {
        val device = connectedDevice ?: return
        val framesToRetransmit = synchronized(lastSentFrames) {
            missingSeqs.mapNotNull { seq -> lastSentFrames.getOrNull(seq) }
        }
        for (frame in framesToRetransmit) {
            sendNotify(device, UnveilBleProtocol.DATA_CHARACTERISTIC_UUID, frame)
        }
    }

    private suspend fun sendNotify(device: BluetoothDevice, charUuid: java.util.UUID, frame: ByteArray) {
        notifyMutex.withLock {
            val server = gattServer ?: return
            val service = server.getService(UnveilBleProtocol.SERVICE_UUID) ?: return
            val char = service.getCharacteristic(charUuid) ?: return

            var success = false
            var attempts = 0
            while (!success && attempts < 4) {
                attempts++
                val deferred = CompletableDeferred<Int>()
                pendingNotifyAck = deferred

                val queued = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val status = server.notifyCharacteristicChanged(device, char, false, frame)
                    status == 0
                } else {
                    @Suppress("DEPRECATION")
                    char.value = frame
                    @Suppress("DEPRECATION")
                    server.notifyCharacteristicChanged(device, char, false)
                }

                if (!queued) {
                    pendingNotifyAck = null
                    delay(60L)
                    continue
                }

                val status = withTimeoutOrNull(1500L) { deferred.await() }
                pendingNotifyAck = null
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    success = true
                } else {
                    delay(60L)
                }
            }
        }
    }

    data class PushOutcome(
        val transmittedOverBle: Boolean,
        val frameCount: Int,
        val encryptedBytes: Int,
        val trustMatchCode: String
    )

    fun checkBluetoothState(): Boolean {
        _bleState.value = BleConnectionState.CheckingPermissions
        val hasAdvertisePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
        } else true
        val hasConnectPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true
        val hasLegacyPermission = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else true

        if (!hasAdvertisePermission || !hasConnectPermission || !hasLegacyPermission) {
            _bleState.value = BleConnectionState.PermissionRequired
            return false
        }

        _bleState.value = BleConnectionState.CheckingHardware
        if (bluetoothManager == null || bluetoothAdapter == null) {
            _bleState.value = BleConnectionState.BluetoothNotSupported
            return false
        }
        if (!bluetoothAdapter.isEnabled) {
            _bleState.value = BleConnectionState.BluetoothDisabled
            return false
        }
        if (!bluetoothAdapter.isMultipleAdvertisementSupported || bluetoothLeAdvertiser == null) {
            _bleState.value = BleConnectionState.BleAdvertisingUnsupported
            return false
        }
        if (_bleState.value !is BleConnectionState.Connected &&
            _bleState.value !is BleConnectionState.SecureSessionEstablished &&
            _bleState.value !is BleConnectionState.Advertising
        ) {
            _bleState.value = BleConnectionState.Ready
        }
        return true
    }

    fun startAdvertising() {
        if (_isAdvertising.value) return
        if (!checkBluetoothState()) return

        _bleState.value = BleConnectionState.Starting
        try {
            val server = gattServer ?: bluetoothManager?.openGattServer(context, gattServerCallback)
            if (server == null) {
                _bleState.value = BleConnectionState.HardwareCheckFailed
                return
            }
            gattServer = server

            val existingService = server.getService(UnveilBleProtocol.SERVICE_UUID)
            if (existingService != null) {
                executeStartAdvertising()
                return
            }

            server.clearServices()
            val service = BluetoothGattService(
                UnveilBleProtocol.SERVICE_UUID,
                BluetoothGattService.SERVICE_TYPE_PRIMARY
            )

            val controlChar = BluetoothGattCharacteristic(
                UnveilBleProtocol.CONTROL_CHARACTERISTIC_UUID,
                BluetoothGattCharacteristic.PROPERTY_READ or
                    BluetoothGattCharacteristic.PROPERTY_WRITE or
                    BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ or
                    BluetoothGattCharacteristic.PERMISSION_WRITE
            )
            controlChar.addDescriptor(
                BluetoothGattDescriptor(
                    UnveilBleProtocol.CCCD_UUID,
                    BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE
                )
            )

            val dataChar = BluetoothGattCharacteristic(
                UnveilBleProtocol.DATA_CHARACTERISTIC_UUID,
                BluetoothGattCharacteristic.PROPERTY_READ or
                    BluetoothGattCharacteristic.PROPERTY_WRITE or
                    BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE or
                    BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ or
                    BluetoothGattCharacteristic.PERMISSION_WRITE
            )
            dataChar.addDescriptor(
                BluetoothGattDescriptor(
                    UnveilBleProtocol.CCCD_UUID,
                    BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE
                )
            )

            service.addCharacteristic(controlChar)
            service.addCharacteristic(dataChar)

            if (!server.addService(service)) {
                _bleState.value = BleConnectionState.HardwareCheckFailed
            }
        } catch (e: Exception) {
            _bleState.value = BleConnectionState.Error(e.localizedMessage ?: "GATT setup failed")
        }
    }

    private fun executeStartAdvertising() {
        val advertiser = bluetoothLeAdvertiser ?: run {
            _bleState.value = BleConnectionState.BleAdvertisingUnsupported
            return
        }
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(true)
            .setTimeout(0)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .build()

        val advertiseData = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(UnveilBleProtocol.SERVICE_UUID))
            .build()

        runCatching {
            advertiser.startAdvertising(settings, advertiseData, advertiseCallback)
        }.onFailure { err ->
            _bleState.value = BleConnectionState.Error(err.localizedMessage ?: "Advertising error")
        }
    }

    fun stopAdvertising() {
        _bleState.value = BleConnectionState.Stopping
        try {
            if (_isAdvertising.value) {
                bluetoothLeAdvertiser?.stopAdvertising(advertiseCallback)
            }
        } catch (_: Exception) {
        } finally {
            _isAdvertising.value = false
            if (_bleState.value !is BleConnectionState.Connected &&
                _bleState.value !is BleConnectionState.SecureSessionEstablished
            ) {
                _bleState.value = BleConnectionState.Idle
            }
        }
    }

    fun disconnect() {
        _bleState.value = BleConnectionState.Disconnecting
        currentConnectionId++
        try {
            connectedDevice?.let { gattServer?.cancelConnection(it) }
        } catch (_: Exception) {
        } finally {
            connectedDevice = null
            activeSessionId = null
            _connectedDeviceName.value = null
            sessionMaterial?.zeroize()
            sessionMaterial = null
            chunkReassembler.clear()
            stopAdvertising()
            _bleState.value = BleConnectionState.Disconnected("Disconnected by patient")
        }
    }

    fun close() {
        stopAdvertising()
        sessionMaterial?.zeroize()
        sessionMaterial = null
        currentConnectionId++
        runCatching {
            gattServer?.close()
            gattServer = null
        }
    }

    companion object {
        private const val TAG = "UnveilBleV2"
    }
}
