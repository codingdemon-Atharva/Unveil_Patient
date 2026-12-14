package com.example.unveilpatient.doctor.ble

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
import android.os.ParcelUuid
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

@SuppressLint("MissingPermission")
class UnveilBleRepository(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val bluetoothLeAdvertiser: BluetoothLeAdvertiser? = bluetoothAdapter?.bluetoothLeAdvertiser

    private var gattServer: BluetoothGattServer? = null
    private var connectedDevice: BluetoothDevice? = null

    private val _bleState = MutableStateFlow<BleConnectionState>(BleConnectionState.Ready)
    val bleState: StateFlow<BleConnectionState> = _bleState.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            super.onStartSuccess(settingsInEffect)
            _isAdvertising.value = true
            _bleState.value = BleConnectionState.Advertising
            Log.d(TAG, "BLE Advertising started successfully.")
        }

        override fun onStartFailure(errorCode: Int) {
            super.onStartFailure(errorCode)
            _isAdvertising.value = false
            val errorMsg = when (errorCode) {
                ADVERTISE_FAILED_ALREADY_STARTED -> "Advertising already started."
                ADVERTISE_FAILED_DATA_TOO_LARGE -> "Advertising data too large."
                ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "Advertising feature unsupported on this device."
                ADVERTISE_FAILED_INTERNAL_ERROR -> "Internal advertising error."
                ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "Too many advertisers."
                else -> "Unknown advertising error (code $errorCode)."
            }
            _bleState.value = BleConnectionState.Error(errorMsg)
            Log.e(TAG, "BLE Advertising failed: $errorMsg")
        }
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            super.onConnectionStateChange(device, status, newState)
            val deviceName = device.name ?: "Unknown Doctor Device"
            val deviceAddress = device.address

            Log.d(TAG, "GATT connection state change: device=$deviceName ($deviceAddress), status=$status, newState=$newState")

            if (newState == BluetoothGatt.STATE_CONNECTED) {
                // Prevent multiple unintended simultaneous sessions
                if (connectedDevice != null && connectedDevice?.address != deviceAddress) {
                    Log.w(TAG, "Another device is already connected. Rejecting/closing new connection.")
                    gattServer?.cancelConnection(device)
                    return
                }

                connectedDevice = device
                _connectedDeviceName.value = deviceName
                _bleState.value = BleConnectionState.Connected(deviceName, deviceAddress)
                Log.d(TAG, "Connected to Doctor: $deviceName")

                // Security Foundation / Handshake stubs preparation:
                // - Initialize session identifier (SESSION-ID)
                // - Verify message integrity & cryptographic pairing stubs
                // - Gate data sharing behind patient consent
            } else if (newState == BluetoothGatt.STATE_DISCONNECTED) {
                if (connectedDevice?.address == deviceAddress || connectedDevice == null) {
                    connectedDevice = null
                    _connectedDeviceName.value = null
                    _bleState.value = if (_isAdvertising.value) BleConnectionState.Advertising else BleConnectionState.Disconnected
                    Log.d(TAG, "Disconnected from Doctor: $deviceName")
                }
            }
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            super.onCharacteristicReadRequest(device, requestId, offset, characteristic)
            Log.d(TAG, "Read request for characteristic: ${characteristic.uuid}")

            if (characteristic.uuid == UnveilBleProtocol.CONTROL_CHARACTERISTIC_UUID) {
                // Security Foundation: Return control status / handshake readiness response (no PHI transmitted yet)
                val responseBytes = "UNVEIL_READY_SECURE_V1".toByteArray(Charsets.UTF_8)
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, responseBytes)
            } else if (characteristic.uuid == UnveilBleProtocol.DATA_CHARACTERISTIC_UUID) {
                // Security Foundation: Return consent status / session token placeholder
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
            Log.d(TAG, "Write request received on: ${characteristic.uuid}")

            if (characteristic.uuid == UnveilBleProtocol.CONTROL_CHARACTERISTIC_UUID) {
                _bleState.value = BleConnectionState.ConnectionRequested
                // Security Foundation: Handle incoming authenticated handshake / challenge request from Doctor
                val receivedCommand = value?.toString(Charsets.UTF_8) ?: ""
                Log.d(TAG, "Control write received: $receivedCommand")

                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, "ACK_HANDSHAKE_RECEIVED".toByteArray(Charsets.UTF_8))
                }
            } else if (characteristic.uuid == UnveilBleProtocol.DATA_CHARACTERISTIC_UUID) {
                // Security Foundation: Future structured data transfer / message integrity verification hook
                Log.d(TAG, "Data write received (${value?.size ?: 0} bytes)")
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, "ACK_DATA".toByteArray(Charsets.UTF_8))
                }
            } else {
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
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
                Log.d(TAG, "CCCD descriptor write request received (Notifications enabled)")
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

    fun checkBluetoothState(): Boolean {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            _bleState.value = BleConnectionState.BluetoothDisabled
            return false
        }
        if (_bleState.value is BleConnectionState.BluetoothDisabled) {
            _bleState.value = BleConnectionState.Ready
        }
        return true
    }

    fun startAdvertising() {
        if (!checkBluetoothState()) {
            return
        }

        if (bluetoothLeAdvertiser == null) {
            _bleState.value = BleConnectionState.Error("BLE Advertiser not available on this device.")
            return
        }

        setupGattServer()

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
            .setConnectable(true)
            .setTimeout(0) // Unlimited until stopped
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .build()

        val advertiseData = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .addServiceUuid(ParcelUuid(UnveilBleProtocol.SERVICE_UUID))
            .build()

        try {
            bluetoothLeAdvertiser.startAdvertising(settings, advertiseData, advertiseCallback)
            Log.d(TAG, "Requested startAdvertising()...")
        } catch (e: Exception) {
            Log.e(TAG, "Exception starting advertising", e)
            _bleState.value = BleConnectionState.Error(e.localizedMessage ?: "Failed to start advertising")
        }
    }

    fun stopAdvertising() {
        try {
            if (bluetoothLeAdvertiser != null && _isAdvertising.value) {
                bluetoothLeAdvertiser.stopAdvertising(advertiseCallback)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping advertising", e)
        } finally {
            _isAdvertising.value = false
            if (_bleState.value !is BleConnectionState.Connected) {
                _bleState.value = BleConnectionState.Ready
            }
        }
    }

    fun disconnect() {
        try {
            connectedDevice?.let { device ->
                gattServer?.cancelConnection(device)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting device", e)
        } finally {
            connectedDevice = null
            _connectedDeviceName.value = null
            stopAdvertising()
            _bleState.value = BleConnectionState.Disconnected
        }
    }

    private fun setupGattServer() {
        if (gattServer != null) return

        try {
            val server = bluetoothManager?.openGattServer(context, gattServerCallback)
            if (server != null) {
                val service = BluetoothGattService(
                    UnveilBleProtocol.SERVICE_UUID,
                    BluetoothGattService.SERVICE_TYPE_PRIMARY
                )

                // Control Characteristic: Read, Write, Notify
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

                // Data Characteristic: Read, Write
                val dataCharacteristic = BluetoothGattCharacteristic(
                    UnveilBleProtocol.DATA_CHARACTERISTIC_UUID,
                    BluetoothGattCharacteristic.PROPERTY_READ or
                            BluetoothGattCharacteristic.PROPERTY_WRITE,
                    BluetoothGattCharacteristic.PERMISSION_READ or
                            BluetoothGattCharacteristic.PERMISSION_WRITE
                )

                service.addCharacteristic(controlCharacteristic)
                service.addCharacteristic(dataCharacteristic)

                server.addService(service)
                gattServer = server
                Log.d(TAG, "GATT Server set up successfully with Unveil BLE Protocol UUIDs.")
            } else {
                Log.e(TAG, "Failed to open GATT Server.")
                _bleState.value = BleConnectionState.Error("Failed to open GATT Server.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception setting up GATT server", e)
            _bleState.value = BleConnectionState.Error(e.localizedMessage ?: "GATT server setup error")
        }
    }

    fun close() {
        stopAdvertising()
        try {
            gattServer?.close()
            gattServer = null
        } catch (e: Exception) {
            Log.e(TAG, "Error closing GATT server", e)
        }
    }

    companion object {
        private const val TAG = "UnveilBleRepository"
    }
}
