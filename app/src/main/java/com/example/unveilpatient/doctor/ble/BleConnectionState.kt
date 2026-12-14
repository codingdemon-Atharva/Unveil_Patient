package com.example.unveilpatient.doctor.ble

sealed class BleConnectionState {
    object BluetoothDisabled : BleConnectionState()
    object Ready : BleConnectionState()
    object Advertising : BleConnectionState()
    object ConnectionRequested : BleConnectionState()
    data class Connected(val deviceName: String, val deviceAddress: String) : BleConnectionState()
    object Disconnected : BleConnectionState()
    data class Error(val message: String) : BleConnectionState()
}
