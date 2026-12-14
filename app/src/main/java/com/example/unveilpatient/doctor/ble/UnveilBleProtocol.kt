package com.example.unveilpatient.doctor.ble

import java.util.UUID

object UnveilBleProtocol {
    // Exact shared Unveil BLE Protocol UUIDs
    val SERVICE_UUID: UUID = UUID.fromString("8f7a1000-7d6b-4c3a-9e21-6b8f2a1c0001")
    val CONTROL_CHARACTERISTIC_UUID: UUID = UUID.fromString("8f7a1001-7d6b-4c3a-9e21-6b8f2a1c0001")
    val DATA_CHARACTERISTIC_UUID: UUID = UUID.fromString("8f7a1002-7d6b-4c3a-9e21-6b8f2a1c0001")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    const val LOCAL_DEVICE_NAME = "Unveil Patient"
    const val PROTOCOL_VERSION = "UNVEIL_BLE_V1"

    // Message opcodes
    const val OP_INIT = "UNVEIL_INIT"
    const val OP_AUTH_CHALLENGE = "UNVEIL_AUTH_CHALLENGE"
    const val OP_AUTH_RESPONSE = "UNVEIL_AUTH_RESPONSE"
    const val OP_SESSION_ESTABLISHED = "UNVEIL_SESSION_ESTABLISHED"
    const val OP_CONSENT_REQUEST = "UNVEIL_CONSENT_REQUEST"
    const val OP_DATA_TRANSFER = "UNVEIL_DATA_TRANSFER"
    const val OP_ACK = "UNVEIL_ACK"
    const val OP_ERROR = "UNVEIL_ERROR"
}
