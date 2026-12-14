package com.example.unveilpatient.doctor.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.unveilpatient.doctor.ble.BleConnectionState
import com.example.unveilpatient.doctor.ble.BleViewModel

private val Navy = Color(0xFF061535)
private val DarkNavy = Color(0xFF030B20)
private val Cyan = Color(0xFF19C8E8)
private val Green = Color(0xFF50E6B0)
private val LightText = Color(0xFFB8C9DD)
private val CardColor = Color(0xFF102647)
private val RedAlert = Color(0xFFE53935)
private val Amber = Color(0xFFFFA726)

@Composable
fun BlePeripheralScreen(
    viewModel: BleViewModel = viewModel()
) {
    val context = LocalContext.current

    val bleState by viewModel.bleState(context).collectAsState()
    val isAdvertising by viewModel.isAdvertising(context).collectAsState()
    val incomingRequest by viewModel.incomingRequest(context).collectAsState()

    var hasPermissions by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            } else {
                true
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
            true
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
            }
        } else {
            viewModel.checkBluetooth(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Incoming Data Request & Consent Screen
        if (incomingRequest != null) {
            val req = incomingRequest!!
            val approvalMap = remember(req) {
                mutableStateMapOf<String, Boolean>().apply {
                    req.requestedCategories.forEach { cat ->
                        put(cat, true)
                    }
                    put("PROFILE", true)
                    put("HEALTH_ISSUES", true)
                    put("HEALTH_RECORDS", true)
                    put("JOURNAL_ENTRIES", false)
                    put("AI_SUMMARY", true)
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardColor),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(2.dp, Amber)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = Amber, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Incoming Data Request", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Doctor: ${req.doctorIdentity ?: "Verified Doctor"}", color = Cyan, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Request ID: ${req.requestId}", color = LightText, fontSize = 11.sp)
                    Text("Session ID: ${req.sessionId}", color = LightText, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Review requested categories before sharing actual records:", color = LightText, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    val categoriesList = listOf(
                        "PROFILE" to "Patient Profile Details",
                        "HEALTH_ISSUES" to "Medical Conditions & Health Issues",
                        "HEALTH_RECORDS" to "Health Records & Medical Reports",
                        "JOURNAL_ENTRIES" to "Daily Journal Entries (Requires Explicit Consent)",
                        "AI_SUMMARY" to "AI Consultation Summary"
                    )

                    categoriesList.forEach { (catKey, catLabel) ->
                        val isChecked = approvalMap[catKey] ?: true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked -> approvalMap[catKey] = checked },
                                colors = CheckboxDefaults.colors(checkedColor = Cyan, uncheckedColor = LightText)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(catLabel, color = Color.White, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.rejectRequest(context) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RedAlert),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reject Request", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val approved = approvalMap.filter { it.value }.keys.toList()
                                val rejected = approvalMap.filter { !it.value }.keys.toList()
                                viewModel.approveAndTransfer(context, req, approved, rejected)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Navy),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Approve Selected", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // BLE Peripheral Banner Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CardColor),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Cyan.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Cyan.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Cyan)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("BLE Peripheral GATT Server", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Unveil Doctor Secure Connection", color = Cyan, fontSize = 12.sp)
                    }
                    val statusBadgeColor = when (bleState) {
                        is BleConnectionState.SecureSessionEstablished -> Green
                        is BleConnectionState.Connected -> Green
                        is BleConnectionState.Transferring -> Green
                        is BleConnectionState.Advertising -> Cyan
                        is BleConnectionState.ConnectionRequested -> Cyan
                        is BleConnectionState.CheckingPermissions,
                        is BleConnectionState.CheckingHardware,
                        is BleConnectionState.Starting,
                        is BleConnectionState.Stopping,
                        is BleConnectionState.Authenticating,
                        is BleConnectionState.ConsentPending -> Amber
                        is BleConnectionState.BluetoothDisabled,
                        is BleConnectionState.BluetoothNotSupported,
                        is BleConnectionState.BleAdvertisingUnsupported,
                        is BleConnectionState.PermissionRequired,
                        is BleConnectionState.HardwareCheckFailed,
                        is BleConnectionState.Error -> RedAlert
                        else -> LightText
                    }
                    val statusText = when (bleState) {
                        is BleConnectionState.BluetoothDisabled -> "Bluetooth Disabled"
                        is BleConnectionState.BluetoothNotSupported -> "Not Supported"
                        is BleConnectionState.BleAdvertisingUnsupported -> "Adv Unsupported"
                        is BleConnectionState.PermissionRequired -> "Permission Needed"
                        is BleConnectionState.HardwareCheckFailed -> "Check Failed"
                        is BleConnectionState.Ready -> "Ready"
                        is BleConnectionState.Advertising -> "Advertising"
                        is BleConnectionState.ConnectionRequested -> "Connecting"
                        is BleConnectionState.Connected -> "Connected"
                        is BleConnectionState.Discovering -> "Discovering"
                        is BleConnectionState.Authenticating -> "Authenticating"
                        is BleConnectionState.SecureSessionEstablished -> "Secure Session"
                        is BleConnectionState.ConsentPending -> "Consent Pending"
                        is BleConnectionState.Transferring -> "Transferring"
                        is BleConnectionState.Disconnecting -> "Disconnecting"
                        is BleConnectionState.Disconnected -> "Disconnected"
                        is BleConnectionState.Error -> "Error"
                        is BleConnectionState.Idle -> "Idle"
                        is BleConnectionState.CheckingPermissions -> "Checking Permissions"
                        is BleConnectionState.CheckingHardware -> "Checking Hardware"
                        is BleConnectionState.Starting -> "Starting GATT"
                        is BleConnectionState.Stopping -> "Stopping"
                        is BleConnectionState.HardwareSupported -> "Supported"
                    }
                    Surface(
                        color = statusBadgeColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = statusText,
                            color = statusBadgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Detailed State handler preventing infinite loading
                when (val state = bleState) {
                    is BleConnectionState.CheckingPermissions,
                    is BleConnectionState.CheckingHardware,
                    is BleConnectionState.Starting -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = Cyan, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = when (state) {
                                    is BleConnectionState.CheckingPermissions -> "Checking Bluetooth permissions..."
                                    is BleConnectionState.CheckingHardware -> "Validating Bluetooth LE hardware & peripheral support..."
                                    else -> "Starting GATT server & broadcasting..."
                                },
                                color = LightText,
                                fontSize = 13.sp
                            )
                        }
                    }
                    is BleConnectionState.BluetoothDisabled -> {
                        Text(
                            text = "Bluetooth is disabled on this device. Please enable Bluetooth to allow Unveil Doctor to connect.",
                            color = RedAlert,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.checkBluetooth(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Check Bluetooth Status", fontWeight = FontWeight.Bold)
                        }
                    }
                    is BleConnectionState.BluetoothNotSupported -> {
                        Text(
                            text = "Bluetooth is not supported on this device. Unveil Patient requires Bluetooth LE hardware.",
                            color = RedAlert,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    is BleConnectionState.BleAdvertisingUnsupported -> {
                        Text(
                            text = "BLE Peripheral Advertising (multiple advertisement support) is unsupported on this device. This phone cannot operate as the required Patient peripheral.",
                            color = RedAlert,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    is BleConnectionState.PermissionRequired -> {
                        Text(
                            text = "Required Bluetooth permissions (Advertise & Connect) have not been granted.",
                            color = RedAlert,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.BLUETOOTH_ADVERTISE,
                                            Manifest.permission.BLUETOOTH_CONNECT,
                                            Manifest.permission.BLUETOOTH_SCAN
                                        )
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Grant Bluetooth Permissions", fontWeight = FontWeight.Bold)
                        }
                    }
                    is BleConnectionState.HardwareCheckFailed -> {
                        Text(
                            text = "Hardware validation or GATT server registration failed.",
                            color = RedAlert,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.checkBluetooth(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Retry Hardware Check", fontWeight = FontWeight.Bold)
                        }
                    }
                    is BleConnectionState.Connected -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkNavy, RoundedCornerShape(14.dp))
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = Green, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connected Doctor's Device", color = Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Device Name: ${state.deviceName}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Address: ${state.deviceAddress}", color = LightText, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("GATT connection active. Awaiting authenticated cryptographic handshake.", color = LightText, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.disconnect(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = RedAlert, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Disconnect Session", fontWeight = FontWeight.Bold)
                        }
                    }
                    is BleConnectionState.SecureSessionEstablished -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(DarkNavy, RoundedCornerShape(14.dp))
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = Green, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Secure Session Established", color = Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Doctor Identity: ${state.doctorIdentity}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Session ID: ${state.sessionId}", color = Cyan, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Authenticated with Ephemeral ECDH & AES-256-GCM encryption. Ready for patient consent & data transfer.", color = LightText, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.disconnect(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = RedAlert, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Terminate Secure Session", fontWeight = FontWeight.Bold)
                        }
                    }
                    is BleConnectionState.Disconnected -> {
                        Text(
                            text = "Session ended: ${state.reason ?: "Disconnected"}",
                            color = LightText,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.startAdvertising(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Restart Advertising", fontWeight = FontWeight.Bold)
                        }
                    }
                    is BleConnectionState.Error -> {
                        Text(
                            text = "BLE Error: ${state.message}",
                            color = RedAlert,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.startAdvertising(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Retry Advertising", fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Text(
                            text = "When enabled, your device advertises its secure Unveil service. Unveil Doctor can discover and connect directly via Bluetooth LE.",
                            color = LightText,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Patient Availability", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(if (isAdvertising) "Broadcasting BLE advertisement" else "Advertising paused", color = LightText, fontSize = 12.sp)
                            }
                            Switch(
                                checked = isAdvertising,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        viewModel.startAdvertising(context)
                                    } else {
                                        viewModel.stopAdvertising(context)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Navy,
                                    checkedTrackColor = Cyan,
                                    uncheckedThumbColor = LightText,
                                    uncheckedTrackColor = DarkNavy
                                )
                            )
                        }

                        if (!hasPermissions) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.BLUETOOTH_ADVERTISE,
                                                Manifest.permission.BLUETOOTH_CONNECT,
                                                Manifest.permission.BLUETOOTH_SCAN
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan)
                            ) {
                                Text("Grant Bluetooth Permissions", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Protocol Specifications Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DarkNavy),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = Green, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Robust Unveil BLE Protocol", color = Green, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Service UUID: 8f7a1000-7d6b-4c3a-9e21-6b8f2a1c0001", color = LightText, fontSize = 11.sp)
                Text("Control Characteristic (Read/Write/Notify): 8f7a1001-...", color = LightText, fontSize = 11.sp)
                Text("Data Characteristic (Structured Transfer): 8f7a1002-...", color = LightText, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Diagnostic status: Non-blocking hardware checks guarantee finite state termination with actionable retry and error recovery.", color = LightText.copy(alpha = 0.7f), fontSize = 10.sp)
            }
        }
    }
}
