package com.example.unveilpatient.doctor.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.unveilpatient.doctor.ble.BleConnectionState
import com.example.unveilpatient.doctor.ble.BleViewModel
import com.example.unveilpatient.doctor.security.PatientBiometricGate
import com.unveil.core.protocol.ClinicQrPayloadV2
import com.unveil.core.protocol.MaskedBriefingV2
import com.unveil.core.protocol.UnveilProtocolV2
import com.unveil.core.theme.SanctuaryCard
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.SanctuaryOutlinedButton
import com.unveil.core.theme.SanctuaryPillBadge
import com.unveil.core.theme.SanctuaryPrimaryButton
import com.unveil.core.theme.SanctuarySectionHeader
import com.unveil.core.theme.SanctuaryTonalCard
import com.unveil.core.theme.sanctuaryTextFieldColors
import kotlinx.serialization.json.Json

@Composable
fun BlePeripheralScreen(
    stagedBrief: MaskedBriefingV2? = null,
    onBriefPushed: (MaskedBriefingV2, String) -> Unit = { _, _ -> },
    viewModel: BleViewModel = viewModel()
) {
    val context = LocalContext.current
    val bleState by viewModel.bleState(context).collectAsState()
    val isAdvertising by viewModel.isAdvertising(context).collectAsState()
    val connectedDeviceName by viewModel.connectedDeviceName(context).collectAsState()
    val transferProgressPct by viewModel.transferProgressPct(context).collectAsState()
    val activeTrustMatchCode by viewModel.activeTrustMatchCode(context).collectAsState()
    val receivedTakeHomePlan by viewModel.receivedTakeHomePlan(context).collectAsState()
    val receivedWipeReceipt by viewModel.receivedWipeReceipt(context).collectAsState()
    val statusDetail by viewModel.statusDetail(context).collectAsState()

    var qrJsonInput by remember { mutableStateOf("") }
    var parsedQr by remember { mutableStateOf<ClinicQrPayloadV2?>(null) }
    var qrValidationError by remember { mutableStateOf<String?>(null) }
    var showQrScanner by remember { mutableStateOf(false) }
    var biometricStatus by remember { mutableStateOf<String?>(null) }
    var pushDeliveredReceipt by remember { mutableStateOf<String?>(null) }

    val jsonCodec = remember { Json { ignoreUnknownKeys = true } }

    var hasPermissions by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions[Manifest.permission.BLUETOOTH_ADVERTISE] == true &&
                permissions[Manifest.permission.BLUETOOTH_CONNECT] == true
        } else {
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }
        if (hasPermissions) {
            viewModel.checkBluetooth(context)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_ADVERTISE,
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN
                    )
                )
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                )
            }
        } else {
            viewModel.checkBluetooth(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Patient-Owned Push Policy Banner (No Doctor-Pull Flow)
        SanctuaryCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SanctuaryColors.MintWash,
            borderColor = SanctuaryColors.SirenForestGreen.copy(alpha = 0.3f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, null, tint = SanctuaryColors.SirenForestGreen)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Patient-Owned Push Ready",
                        style = MaterialTheme.typography.titleMedium,
                        color = SanctuaryColors.SirenForestGreen
                    )
                    Text(
                        "Doctor's phone cannot browse or pull from your vault. Pair with the Clinic QR on the doctor's desk and push only this session brief.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.EspressoInk
                    )
                }
            }
        }

        // BLE Radio Control Card
        val statusLabel = when (val state = bleState) {
            BleConnectionState.Idle -> "Idle"
            BleConnectionState.Advertising -> "BLE V2 Beacon Active"
            BleConnectionState.Ready -> "Radio Ready"
            BleConnectionState.BluetoothDisabled -> "Bluetooth Off"
            BleConnectionState.BluetoothNotSupported -> "Bluetooth Unsupported"
            BleConnectionState.PermissionRequired -> "Permissions Required"
            is BleConnectionState.Connected -> "Paired: ${state.deviceName}"
            is BleConnectionState.SecureSessionEstablished -> "ECDH Verified (${state.doctorIdentity})"
            BleConnectionState.Transferring -> "Transmitting UNV2 Chunks..."
            is BleConnectionState.Disconnected -> state.reason ?: "Disconnected"
            is BleConnectionState.Error -> "Error: ${state.message}"
            else -> state::class.simpleName ?: "Ready"
        }

        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isAdvertising) SanctuaryColors.MintWash else SanctuaryColors.SecondaryFoam
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (bleState == BleConnectionState.BluetoothDisabled) {
                                Icons.Default.BluetoothDisabled
                            } else {
                                Icons.Default.Bluetooth
                            },
                            contentDescription = null,
                            tint = if (isAdvertising) SanctuaryColors.MatchaSage else SanctuaryColors.SirenForestGreen
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Encrypted BLE V2 Transport",
                            style = MaterialTheme.typography.titleMedium,
                            color = SanctuaryColors.EspressoInk
                        )
                        Text(
                            connectedDeviceName?.let { "Link: $it" } ?: statusLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SanctuaryColors.MochaMuted
                        )
                    }
                }
                SanctuaryPillBadge(
                    text = if (isAdvertising) "Active" else "Standby",
                    containerColor = if (isAdvertising) SanctuaryColors.MintWash else SanctuaryColors.SecondaryFoam,
                    contentColor = if (isAdvertising) SanctuaryColors.MatchaSage else SanctuaryColors.MochaMuted
                )
            }

            Spacer(Modifier.height(14.dp))

            if (!hasPermissions) {
                SanctuaryPrimaryButton(
                    text = "Grant Bluetooth Permissions",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_ADVERTISE,
                                    Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.BLUETOOTH_SCAN
                                )
                            )
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isAdvertising) {
                        SanctuaryOutlinedButton(
                            text = "Stop Beacon",
                            onClick = { viewModel.stopAdvertising(context) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SanctuaryPrimaryButton(
                            text = "Open BLE Link",
                            onClick = { viewModel.startAdvertising(context) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (connectedDeviceName != null) {
                        SanctuaryOutlinedButton(
                            text = "Disconnect",
                            onClick = { viewModel.disconnect(context) },
                            accentColor = SanctuaryColors.TerracottaAlert,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Clinic QR OOB Pairing Card
        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            SanctuarySectionHeader(
                title = "Pair via Clinic QR",
                subtitle = "Binds ephemeral secp256r1 key + 4-digit Trust Match Code",
                trailing = {
                    Icon(
                        Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = SanctuaryColors.SirenForestGreen
                    )
                }
            )
            Spacer(Modifier.height(12.dp))

            SanctuaryPrimaryButton(
                text = "Scan Clinic QR with Camera",
                onClick = { showQrScanner = true },
                icon = Icons.Default.QrCodeScanner,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = qrJsonInput,
                onValueChange = {
                    qrJsonInput = it
                    qrValidationError = null
                },
                label = { Text("Clinic QR Payload JSON") },
                placeholder = { Text("Or paste scanned ClinicQrPayloadV2 JSON from Doctor screen...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                colors = sanctuaryTextFieldColors()
            )

            if (qrValidationError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    qrValidationError.orEmpty(),
                    color = SanctuaryColors.TerracottaAlert,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(12.dp))

            SanctuaryOutlinedButton(
                text = "Verify Pasted QR Handshake",
                onClick = {
                    runCatching {
                        val decoded = jsonCodec.decodeFromString<ClinicQrPayloadV2>(qrJsonInput.trim())
                        if (decoded.expiresAtMillis > 0L && System.currentTimeMillis() > decoded.expiresAtMillis) {
                            error("Clinic QR token expired after 60s. Ask the doctor's desk screen to refresh.")
                        }
                        decoded
                    }.onSuccess { payload ->
                        parsedQr = payload
                        qrValidationError = null
                    }.onFailure { err ->
                        parsedQr = null
                        qrValidationError = err.message ?: "Invalid Clinic QR format."
                    }
                },
                icon = Icons.Default.QrCodeScanner,
                modifier = Modifier.fillMaxWidth()
            )

            if (showQrScanner) {
                QrCameraScannerDialog(
                    onQrDecoded = { scanned ->
                        qrJsonInput = scanned
                        showQrScanner = false
                        runCatching {
                            val decoded = jsonCodec.decodeFromString<ClinicQrPayloadV2>(scanned.trim())
                            if (decoded.expiresAtMillis > 0L && System.currentTimeMillis() > decoded.expiresAtMillis) {
                                error("Clinic QR token expired after 60s. Ask the doctor's desk screen to refresh.")
                            }
                            decoded
                        }.onSuccess { payload ->
                            parsedQr = payload
                            qrValidationError = null
                        }.onFailure { err ->
                            parsedQr = null
                            qrValidationError = err.message ?: "Invalid Clinic QR format."
                        }
                    },
                    onDismiss = { showQrScanner = false }
                )
            }

            parsedQr?.let { qr ->
                Spacer(Modifier.height(14.dp))
                SanctuaryTonalCard(containerColor = SanctuaryColors.MintWash, contentPadding = 14.dp) {
                    Text(
                        "${qr.doctorDisplayName} · ${qr.clinicName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SanctuaryColors.EspressoInk
                    )
                    Text(
                        "${qr.clinicSpecialty} · Service BLE V2 (${UnveilProtocolV2.SERVICE_UUID_V2.toString().take(8)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                }
            }
        }

        // Biometric Gate & Push Summary Card
        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            SanctuarySectionHeader(
                title = "Push Masked Clinical Brief",
                subtitle = if (stagedBrief != null) {
                    "Shield Level ${stagedBrief.maskingLevel.level} · ${stagedBrief.patientDisplayAlias}"
                } else {
                    "Prepare your brief on the first tab before pushing"
                }
            )
            Spacer(Modifier.height(12.dp))

            if (stagedBrief != null) {
                SanctuaryTonalCard(containerColor = SanctuaryColors.SecondaryFoam, contentPadding = 12.dp) {
                    Text(
                        "Complaint: ${stagedBrief.presentingComplaint.ifBlank { "Not specified" }}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = SanctuaryColors.EspressoInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stagedBrief.maskedClinicalContext,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "4-Digit Trust Code",
                            style = MaterialTheme.typography.labelMedium,
                            color = SanctuaryColors.MochaMuted
                        )
                        Surface(
                            color = SanctuaryColors.OatMilkWhite,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SanctuaryColors.SirenForestGreen.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = activeTrustMatchCode ?: stagedBrief.trustMatchCode,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = SanctuaryColors.SirenForestGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                SanctuaryPrimaryButton(
                    text = "Unlock Biometric & Push Brief",
                    onClick = {
                        PatientBiometricGate.authenticateForClinicPush(
                            context = context,
                            onSuccess = {
                                biometricStatus = "Biometric verified · Executing ECDH + UNV2 binary push..."
                                viewModel.pushMaskedBriefing(context, parsedQr, stagedBrief) { outcome ->
                                    outcome.onSuccess { res ->
                                        val note = if (res.transmittedOverBle) {
                                            "Transmitted ${res.frameCount} CRC-16 UNV2 frames (${res.encryptedBytes} B AES-GCM) over BLE V2. Trust #${res.trustMatchCode}."
                                        } else {
                                            "Sealed ${res.frameCount} UNV2 frames locally (${res.encryptedBytes} B AES-GCM) & appended Black-Box audit entry. Trust #${res.trustMatchCode}."
                                        }
                                        pushDeliveredReceipt = note
                                        onBriefPushed(stagedBrief, note)
                                    }.onFailure { err ->
                                        biometricStatus = "Push failed: ${err.message}"
                                    }
                                }
                            },
                            onError = { err ->
                                biometricStatus = "Biometric paused: $err"
                            }
                        )
                    },
                    icon = Icons.Default.Fingerprint,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    "Go to 'Prepare & Mask Brief' to review and stage your redacted summary first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SanctuaryColors.MochaMuted
                )
            }

            if (biometricStatus != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    biometricStatus.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = SanctuaryColors.MatchaSage
                )
            }

            if (bleState == BleConnectionState.Transferring || transferProgressPct in 1f..99.9f) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (transferProgressPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = SanctuaryColors.SirenForestGreen,
                    trackColor = SanctuaryColors.SecondaryFoam
                )
            }

            if (statusDetail != null || pushDeliveredReceipt != null) {
                Spacer(Modifier.height(12.dp))
                SanctuaryTonalCard(containerColor = SanctuaryColors.MintWash, contentPadding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, null, tint = SanctuaryColors.MatchaSage)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                "UNV2 Cryptographic Status",
                                style = MaterialTheme.typography.titleMedium,
                                color = SanctuaryColors.MatchaSage
                            )
                            Text(
                                statusDetail ?: pushDeliveredReceipt.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SanctuaryColors.EspressoInk
                            )
                        }
                    }
                }
            }

            receivedTakeHomePlan?.let { plan ->
                Spacer(Modifier.height(12.dp))
                SanctuaryTonalCard(containerColor = SanctuaryColors.CaramelWash, contentPadding = 12.dp) {
                    Text(
                        "Take-Home Plan from ${plan.doctorDisplayName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SanctuaryColors.EspressoInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(plan.biologicalExplanation, style = MaterialTheme.typography.bodyMedium, color = SanctuaryColors.EspressoInk)
                    if (plan.counselingReferralNote.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Counseling Care: ${plan.counselingReferralNote}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SanctuaryColors.SirenForestGreen
                        )
                    }
                }
            }

            receivedWipeReceipt?.let { receipt ->
                Spacer(Modifier.height(12.dp))
                SanctuaryTonalCard(containerColor = SanctuaryColors.SecondaryFoam, contentPadding = 12.dp) {
                    Text(
                        "Clinic Wipe Proof Received (${receipt.triggerReason})",
                        style = MaterialTheme.typography.labelLarge,
                        color = SanctuaryColors.MatchaSage
                    )
                    Text(
                        "SHA-256 Digest: ${receipt.proofDigestHex.take(24)}... Logged to Consent Black-Box.",
                        style = MaterialTheme.typography.labelMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                }
            }
        }
    }
}
