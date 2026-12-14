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

@Composable
fun BlePeripheralScreen(
    viewModel: BleViewModel = viewModel()
) {
    val context = LocalContext.current

    val bleState by viewModel.bleState(context).collectAsState()
    val isAdvertising by viewModel.isAdvertising(context).collectAsState()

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
        }
        viewModel.checkBluetooth(context)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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
                        Text("BLE Peripheral Mode", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Unveil Doctor Direct Connection", color = Cyan, fontSize = 12.sp)
                    }
                    val statusBadgeColor = when (bleState) {
                        is BleConnectionState.Connected -> Green
                        is BleConnectionState.Advertising -> Cyan
                        is BleConnectionState.ConnectionRequested -> Cyan
                        is BleConnectionState.BluetoothDisabled -> RedAlert
                        is BleConnectionState.Error -> RedAlert
                        else -> LightText
                    }
                    val statusText = when (bleState) {
                        is BleConnectionState.BluetoothDisabled -> "Bluetooth Disabled"
                        is BleConnectionState.Ready -> "Ready"
                        is BleConnectionState.Advertising -> "Advertising"
                        is BleConnectionState.ConnectionRequested -> "Connection Requested"
                        is BleConnectionState.Connected -> "Connected"
                        is BleConnectionState.Disconnected -> "Disconnected"
                        is BleConnectionState.Error -> "Error"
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

                // Detailed State description & Connected doctor info
                when (val state = bleState) {
                    is BleConnectionState.BluetoothDisabled -> {
                        Text(
                            text = "Bluetooth is disabled on this device. Please enable Bluetooth to allow Unveil Doctor to connect.",
                            color = LightText,
                            fontSize = 13.sp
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
                            Text("Secure BLE GATT connection active. Unveil Doctor can now perform authenticated handshake.", color = LightText, fontSize = 12.sp)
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
                    Text("Shared Unveil BLE Protocol", color = Green, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Service UUID: 8f7a1000-7d6b-4c3a-9e21-6b8f2a1c0001", color = LightText, fontSize = 11.sp)
                Text("Control Characteristic (Read/Write/Notify): 8f7a1001-...", color = LightText, fontSize = 11.sp)
                Text("Data Characteristic (Future Structured Transfer): 8f7a1002-...", color = LightText, fontSize = 11.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Security foundation: Authenticated handshake, session identifiers, and consent-based sharing enforced.", color = LightText.copy(alpha = 0.7f), fontSize = 10.sp)
            }
        }
    }
}
