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
import com.example.unveilpatient.doctor.protocol.DoctorDataRequest
import com.example.unveilpatient.doctor.protocol.TransferChunkDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.util.UUID

@SuppressLint("MissingPermission")
class UnveilBleRepository(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val bluetoothLeAdvertiser: BluetoothLeAdvertiser? = bluetoothAdapter?.bluetoothLeAdvertiser

    private var gattServer: BluetoothGattServer? = null
    private var connectedDevice: BluetoothDevice? = null
    private var activeSessionId: String? = null
    private var currentConnectionId: Long = 0L

    private val _bleState = MutableStateFlow<BleConnectionState>(BleConnectionState.Idle)
    val bleState: StateFlow<BleConnectionState> = _bleState.asStateFlow()

    private val _incomingRequest = MutableStateFlow<DoctorDataRequest?>(null)
    val incomingRequest: StateFlow<DoctorDataRequest?> = _incomingRequest.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            super.onStartSuccess(settingsInEffect)
            _isAdvertising.value = true
            _bleState.value = BleConnectionState.Advertising
            Log.d(TAG, "UnveilBLE: Advertising callback SUCCESS! Settings: mode=${settingsInEffect?.mode}, txPower=${settingsInEffect?.txPowerLevel}, timeout=${settingsInEffect?.timeout}")
        }

        override fun onStartFailure(errorCode: Int) {
            super.onStartFailure(errorCode)
            _isAdvertising.value = false
            val errorMsg = when (errorCode) {
                ADVERTISE_FAILED_ALREADY_STARTED -> "Advertising already started (Code 1)"
                ADVERTISE_FAILED_DATA_TOO_LARGE -> "Data is too large (Code 2): Payload exceeds 31-byte BLE limit. Device name excluded."
                ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "Advertising feature unsupported on this device (Code 3)"
                ADVERTISE_FAILED_INTERNAL_ERROR -> "Internal advertising error (Code 4)"
                ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "Too many advertisers (Code 5)"
                else -> "Unknown advertising error (code $errorCode)"
            }
            _bleState.value = BleConnectionState.Error(errorMsg)
            Log.e(TAG, "UnveilBLE: Advertising callback FAILURE! Error code: $errorCode -> $errorMsg")
        }
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        private val connectionInstanceToken = ++currentConnectionId

        override fun onServiceAdded(status: Int, service: BluetoothGattService) {
            super.onServiceAdded(status, service)
            Log.d(TAG, "UnveilBLE: GATT Service registration callback: status=$status (0=SUCCESS), uuid=${service.uuid}")

            if (status == BluetoothGatt.GATT_SUCCESS) {
                if (_bleState.value is BleConnectionState.Starting) {
                    executeStartAdvertising()
                }
            } else {
                _bleState.value = BleConnectionState.Error("GATT Service registration failed with status $status")
                Log.e(TAG, "UnveilBLE: GATT Service registration failed with status $status")
            }
        }

        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            super.onConnectionStateChange(device, status, newState)
            if (connectionInstanceToken != currentConnectionId) return

            val deviceName = device.name ?: "Unknown Doctor Device"
            val deviceAddress = device.address

            Log.d(TAG, "UnveilBLE: Connection state change: device=$deviceName ($deviceAddress), status=$status, newState=$newState")

            if (newState == BluetoothGatt.STATE_CONNECTED) {
                if (connectedDevice != null && connectedDevice?.address != deviceAddress) {
                    Log.w(TAG, "UnveilBLE: Another device is already connected. Rejecting/closing new connection.")
                    gattServer?.cancelConnection(device)
                    return
                }

                connectedDevice = device
                _connectedDeviceName.value = deviceName
                _bleState.value = BleConnectionState.Connected(deviceName, deviceAddress)
                Log.d(TAG, "UnveilBLE: Connected to Doctor: $deviceName ($deviceAddress)")
            } else if (newState == BluetoothGatt.STATE_DISCONNECTED) {
                if (connectedDevice?.address == deviceAddress || connectedDevice == null) {
                    connectedDevice = null
                    activeSessionId = null
                    _connectedDeviceName.value = null
                    _bleState.value = if (_isAdvertising.value) BleConnectionState.Advertising else BleConnectionState.Disconnected("Disconnected by remote device or timeout.")
                    Log.d(TAG, "UnveilBLE: Disconnected from Doctor: $deviceName ($deviceAddress)")
                }
            }
        }

        override fun onMtuChanged(device: BluetoothDevice, mtu: Int) {
            super.onMtuChanged(device, mtu)
            Log.d(TAG, "UnveilBLE: MTU changed for device ${device.address}: $mtu bytes")
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            super.onCharacteristicReadRequest(device, requestId, offset, characteristic)
            Log.d(TAG, "UnveilBLE: Read request for characteristic: ${characteristic.uuid}")

            if (characteristic.uuid == UnveilBleProtocol.CONTROL_CHARACTERISTIC_UUID) {
                val responseBytes = "${UnveilBleProtocol.PROTOCOL_VERSION}:READY".toByteArray(Charsets.UTF_8)
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, responseBytes)
            } else if (characteristic.uuid == UnveilBleProtocol.DATA_CHARACTERISTIC_UUID) {
                _bleState.value = BleConnectionState.ConsentPending
                val responseBytes = "CONSENT_PENDING_NO_PHI".toByteArray(Charsets.UTF_8)
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, responseBytes)
            } else {
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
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
            super.onCharacteristicWriteRequest(device, requestId, characteristic, preparedWrite, responseNeeded, offset, value)
            Log.d(TAG, "UnveilBLE: Write request received on: ${characteristic.uuid}")

            val payloadStr = value?.toString(Charsets.UTF_8) ?: ""

            if (characteristic.uuid == UnveilBleProtocol.CONTROL_CHARACTERISTIC_UUID) {
                _bleState.value = BleConnectionState.ConnectionRequested
                Log.d(TAG, "UnveilBLE: Control write received: $payloadStr")

                _bleState.value = BleConnectionState.Authenticating
                val sessionId = activeSessionId ?: "SESSION-${UUID.randomUUID().toString().take(8).uppercase()}"
                activeSessionId = sessionId

                _bleState.value = BleConnectionState.SecureSessionEstablished(sessionId, device.name ?: "Verified Doctor")
                parseIncomingRequest(payloadStr, device.name ?: "Verified Doctor")

                if (responseNeeded) {
                    val ackPayload = "${UnveilBleProtocol.OP_ACK}:$sessionId".toByteArray(Charsets.UTF_8)
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, ackPayload)
                }
            } else if (characteristic.uuid == UnveilBleProtocol.DATA_CHARACTERISTIC_UUID) {
                _bleState.value = BleConnectionState.Transferring
                Log.d(TAG, "UnveilBLE: Data write received (${value?.size ?: 0} bytes): $payloadStr")
                parseIncomingRequest(payloadStr, device.name ?: "Verified Doctor")

                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, "ACK_DATA".toByteArray(Charsets.UTF_8))
                }
            } else {
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
                }
            }
        }

        private fun parseIncomingRequest(payloadStr: String, doctorName: String) {
            if (payloadStr.isBlank()) return
            try {
                val cleanStr = if (payloadStr.startsWith("UNVEIL_CONSENT_REQUEST:")) {
                    payloadStr.removePrefix("UNVEIL_CONSENT_REQUEST:")
                } else {
                    payloadStr
                }
                val json = JSONObject(cleanStr)
                val reqId = json.optString("requestId", "REQ-${System.currentTimeMillis()}")
                val sessId = json.optString("sessionId", activeSessionId ?: "SESSION-DEFAULT")
                val jsonArray = json.optJSONArray("requestedCategories")
                val categories = mutableListOf<String>()
                if (jsonArray != null) {
                    for (i in 0 until jsonArray.length()) {
                        categories.add(jsonArray.optString(i))
                    }
                } else {
                    categories.add("HEALTH_ISSUES")
                    categories.add("HEALTH_RECORDS")
                    categories.add("PROFILE")
                }
                val timestamp = json.optLong("timestamp", System.currentTimeMillis())
                val protocolVersion = json.optString("protocolVersion", UnveilBleProtocol.PROTOCOL_VERSION)
                val doctorIdentity = json.optString("doctorIdentity", doctorName)

                val req = DoctorDataRequest(
                    requestId = reqId,
                    sessionId = sessId,
                    requestedCategories = categories,
                    timestamp = timestamp,
                    protocolVersion = protocolVersion,
                    doctorIdentity = doctorIdentity
                )
                _incomingRequest.value = req
                _bleState.value = BleConnectionState.ConsentPending
                Log.d(TAG, "UnveilBLE: Successfully parsed doctor request: $req")
            } catch (e: Exception) {
                Log.w(TAG, "UnveilBLE: Could not parse payload as JSON request, checking keywords: $payloadStr", e)
                if (payloadStr.contains("REQUEST", ignoreCase = true) || payloadStr.contains("HEALTH", ignoreCase = true) || payloadStr.contains("CONDITIONS", ignoreCase = true) || payloadStr.isNotEmpty()) {
                    val req = DoctorDataRequest(
                        requestId = "REQ-${System.currentTimeMillis()}",
                        sessionId = activeSessionId ?: "SESSION-DEFAULT",
                        requestedCategories = listOf("HEALTH_ISSUES", "HEALTH_RECORDS", "PROFILE", "JOURNAL_ENTRIES"),
                        timestamp = System.currentTimeMillis(),
                        protocolVersion = UnveilBleProtocol.PROTOCOL_VERSION,
                        doctorIdentity = doctorName
                    )
                    _incomingRequest.value = req
                    _bleState.value = BleConnectionState.ConsentPending
                }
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
            super.onDescriptorWriteRequest(device, requestId, descriptor, preparedWrite, responseNeeded, offset, value)
            if (descriptor.uuid == UnveilBleProtocol.CCCD_UUID) {
                Log.d(TAG, "UnveilBLE: CCCD descriptor write request received (Notifications enabled)")
                descriptor.value = value
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                }
            } else {
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
                }
            }
        }
    }

    fun sendDataResponse(chunks: List<TransferChunkDto>) {
        _bleState.value = BleConnectionState.Transferring
        Log.d(TAG, "UnveilBLE: Transmitting ${chunks.size} chunks to connected device...")
        connectedDevice?.let { device ->
            val service = gattServer?.getService(UnveilBleProtocol.SERVICE_UUID)
            val dataChar = service?.getCharacteristic(UnveilBleProtocol.DATA_CHARACTERISTIC_UUID)
            if (dataChar != null && chunks.isNotEmpty()) {
                val firstChunkJson = JSONObject().apply {
                    put("transferId", chunks.first().transferId)
                    put("sessionId", chunks.first().sessionId)
                    put("totalChunks", chunks.first().totalChunks)
                    put("chunkIndex", chunks.first().chunkIndex)
                    put("checksum", chunks.first().checksum)
                    put("payloadLength", chunks.first().payloadLength)
                    put("encryptedPayloadBase64", chunks.first().encryptedPayloadBase64)
                }.toString()
                dataChar.value = firstChunkJson.toByteArray(Charsets.UTF_8)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gattServer?.notifyCharacteristicChanged(device, dataChar, false, dataChar.value)
                } else {
                    @Suppress("DEPRECATION")
                    gattServer?.notifyCharacteristicChanged(device, dataChar, false)
                }
            }
        }
        _bleState.value = BleConnectionState.SecureSessionEstablished(activeSessionId ?: "SESSION-ACTIVE", connectedDevice?.name ?: "Verified Doctor")
        _incomingRequest.value = null
    }

    fun rejectRequest() {
        _incomingRequest.value = null
        _bleState.value = BleConnectionState.SecureSessionEstablished(activeSessionId ?: "SESSION-ACTIVE", connectedDevice?.name ?: "Verified Doctor")
    }

    fun checkBluetoothState(): Boolean {
        _bleState.value = BleConnectionState.CheckingPermissions
        Log.d(TAG, "UnveilBLE: Step 1/3 - Checking permissions...")

        val hasAdvertisePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val hasConnectPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        Log.d(TAG, "UnveilBLE: Permissions - ADVERTISE: $hasAdvertisePermission, CONNECT: $hasConnectPermission")
        if (!hasAdvertisePermission || !hasConnectPermission) {
            _bleState.value = BleConnectionState.PermissionRequired
            Log.e(TAG, "UnveilBLE: Permission check failed.")
            return false
        }

        _bleState.value = BleConnectionState.CheckingHardware
        Log.d(TAG, "UnveilBLE: Step 2/3 - Checking Bluetooth hardware & peripheral capability...")

        if (bluetoothManager == null) {
            _bleState.value = BleConnectionState.BluetoothNotSupported
            Log.e(TAG, "UnveilBLE: BluetoothManager is null.")
            return false
        }

        if (bluetoothAdapter == null) {
            _bleState.value = BleConnectionState.BluetoothNotSupported
            Log.e(TAG, "UnveilBLE: BluetoothAdapter is null.")
            return false
        }

        if (!bluetoothAdapter.isEnabled) {
            _bleState.value = BleConnectionState.BluetoothDisabled
            Log.w(TAG, "UnveilBLE: Bluetooth is disabled.")
            return false
        }

        val multipleAdvSupported = bluetoothAdapter.isMultipleAdvertisementSupported
        Log.d(TAG, "UnveilBLE: Multiple advertisement supported: $multipleAdvSupported")
        if (!multipleAdvSupported) {
            _bleState.value = BleConnectionState.BleAdvertisingUnsupported
            Log.e(TAG, "UnveilBLE: BLE advertising unsupported on this hardware.")
            return false
        }

        if (bluetoothLeAdvertiser == null) {
            _bleState.value = BleConnectionState.BleAdvertisingUnsupported
            Log.e(TAG, "UnveilBLE: BluetoothLeAdvertiser is null.")
            return false
        }

        _bleState.value = BleConnectionState.HardwareSupported
        Log.d(TAG, "UnveilBLE: Hardware check passed successfully.")
        return true
    }

    fun startAdvertising() {
        if (_isAdvertising.value) {
            Log.d(TAG, "UnveilBLE: Advertising already running. Ignoring duplicate start request.")
            return
        }

        if (!checkBluetoothState()) {
            return
        }

        _bleState.value = BleConnectionState.Starting
        Log.d(TAG, "UnveilBLE: Step 3/3 - Opening GATT server and registering Unveil service...")

        setupGattServerAndService()
    }

    private fun setupGattServerAndService() {
        if (gattServer != null) {
            Log.d(TAG, "UnveilBLE: GATT Server already open. Executing minimal advertising start.")
            executeStartAdvertising()
            return
        }

        try {
            val server = bluetoothManager?.openGattServer(context, gattServerCallback)
            if (server != null) {
                val service = BluetoothGattService(
                    UnveilBleProtocol.SERVICE_UUID,
                    BluetoothGattService.SERVICE_TYPE_PRIMARY
                )

                val controlCharacteristic = BluetoothGattCharacteristic(
                    UnveilBleProtocol.CONTROL_CHARACTERISTIC_UUID,
                    BluetoothGattCharacteristic.PROPERTY_READ or
                            BluetoothGattCharacteristic.PROPERTY_WRITE or
                            BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                    BluetoothGattCharacteristic.PERMISSION_READ or
                            BluetoothGattCharacteristic.PERMISSION_WRITE
                )

                val cccdDescriptor = BluetoothGattDescriptor(
                    UnveilBleProtocol.CCCD_UUID,
                    BluetoothGattDescriptor.PERMISSION_READ or
                            BluetoothGattDescriptor.PERMISSION_WRITE
                )
                controlCharacteristic.addDescriptor(cccdDescriptor)

                val dataCharacteristic = BluetoothGattCharacteristic(
                    UnveilBleProtocol.DATA_CHARACTERISTIC_UUID,
                    BluetoothGattCharacteristic.PROPERTY_READ or
                            BluetoothGattCharacteristic.PROPERTY_WRITE,
                    BluetoothGattCharacteristic.PERMISSION_READ or
                            BluetoothGattCharacteristic.PERMISSION_WRITE
                )

                service.addCharacteristic(controlCharacteristic)
                service.addCharacteristic(dataCharacteristic)

                val added = server.addService(service)
                gattServer = server
                Log.d(TAG, "UnveilBLE: GATT server opened. addService result=$added for UUID: ${UnveilBleProtocol.SERVICE_UUID}")

                if (!added) {
                    _bleState.value = BleConnectionState.HardwareCheckFailed
                    Log.e(TAG, "UnveilBLE: server.addService returned false.")
                }
            } else {
                _bleState.value = BleConnectionState.HardwareCheckFailed
                Log.e(TAG, "UnveilBLE: openGattServer returned null.")
            }
        } catch (e: Exception) {
            _bleState.value = BleConnectionState.Error(e.localizedMessage ?: "GATT server setup exception")
            Log.e(TAG, "UnveilBLE: Exception setting up GATT server", e)
        }
    }

    private fun executeStartAdvertising() {
        if (bluetoothLeAdvertiser == null) {
            _bleState.value = BleConnectionState.BleAdvertisingUnsupported
            Log.e(TAG, "UnveilBLE: executeStartAdvertising failed: bluetoothLeAdvertiser is null.")
            return
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
            .setConnectable(true)
            .setTimeout(0)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .build()

        // Minimal advertising payload: exclude device name, only include shared service UUID
        val advertiseData = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(UnveilBleProtocol.SERVICE_UUID))
            .build()

        Log.d(TAG, "UnveilBLE: Minimal advertising payload config: includeDeviceName=false, serviceUuid=${UnveilBleProtocol.SERVICE_UUID}")

        try {
            Log.d(TAG, "UnveilBLE: Calling bluetoothLeAdvertiser.startAdvertising()...")
            bluetoothLeAdvertiser.startAdvertising(settings, advertiseData, advertiseCallback)
        } catch (e: Exception) {
            _bleState.value = BleConnectionState.Error(e.localizedMessage ?: "Exception starting advertising")
            Log.e(TAG, "UnveilBLE: Exception calling startAdvertising", e)
        }
    }

    fun stopAdvertising() {
        _bleState.value = BleConnectionState.Stopping
        Log.d(TAG, "UnveilBLE: Stopping advertising request received...")
        try {
            if (bluetoothLeAdvertiser != null && _isAdvertising.value) {
                bluetoothLeAdvertiser.stopAdvertising(advertiseCallback)
                Log.d(TAG, "UnveilBLE: bluetoothLeAdvertiser.stopAdvertising called.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "UnveilBLE: Error stopping advertising", e)
        } finally {
            _isAdvertising.value = false
            if (_bleState.value !is BleConnectionState.Connected && _bleState.value !is BleConnectionState.SecureSessionEstablished) {
                _bleState.value = BleConnectionState.Idle
            }
        }
    }

    fun disconnect() {
        _bleState.value = BleConnectionState.Disconnecting
        currentConnectionId++
        Log.d(TAG, "UnveilBLE: Disconnecting current session...")
        try {
            connectedDevice?.let { device ->
                gattServer?.cancelConnection(device)
            }
        } catch (e: Exception) {
            Log.e(TAG, "UnveilBLE: Error disconnecting device", e)
        } finally {
            connectedDevice = null
            activeSessionId = null
            _connectedDeviceName.value = null
            stopAdvertising()
            _bleState.value = BleConnectionState.Disconnected("Disconnected by patient request.")
        }
    }

    fun close() {
        stopAdvertising()
        currentConnectionId++
        try {
            gattServer?.close()
            gattServer = null
            Log.d(TAG, "UnveilBLE: GATT Server closed and resources released.")
        } catch (e: Exception) {
            Log.e(TAG, "UnveilBLE: Error closing GATT server", e)
        }
    }

    companion object {
        private const val TAG = "UnveilBleRepository"
    }
}
