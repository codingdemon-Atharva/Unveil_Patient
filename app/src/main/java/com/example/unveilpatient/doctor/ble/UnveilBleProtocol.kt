package com.example.unveilpatient.doctor.ble

import java.util.UUID

object UnveilBleProtocol {
    // Exact shared Unveil BLE Protocol UUIDs
    val SERVICE_UUID: UUID = UUID.fromString("8f7a1000-7d6b-4c3a-9e21-6b8f2a1c0001")
    val CONTROL_CHARACTERISTIC_UUID: UUID = UUID.fromString("8f7a1001-7d6b-4c3a-9e21-6b8f2a1c0001")
    val DATA_CHARACTERISTIC_UUID: UUID = UUID.fromString("8f7a1002-7d6b-4c3a-9e21-6b8f2a1c0001")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    const val LOCAL_DEVICE_NAME = "Unveil Patient"
}
