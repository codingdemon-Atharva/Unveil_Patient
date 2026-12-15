package com.example.unveilpatient.doctor.ble

import com.unveil.core.protocol.UnveilProtocolV2
import java.util.UUID

/**
 * Maps Unveil BLE Protocol constants onto the canonical shared UnveilProtocolV2 definition
 * so Patient and Doctor never drift on UUIDs or Patient-Owned Push opcodes.
 */
object UnveilBleProtocol {
    val SERVICE_UUID: UUID = UnveilProtocolV2.SERVICE_UUID_V2
    val CONTROL_CHARACTERISTIC_UUID: UUID = UnveilProtocolV2.CHAR_CONTROL_NOTIFY_UUID
    val DATA_CHARACTERISTIC_UUID: UUID = UnveilProtocolV2.CHAR_DATA_STREAM_UUID
    val CCCD_UUID: UUID = UnveilProtocolV2.CCCD_UUID

    const val LOCAL_DEVICE_NAME = "Unveil Patient"
    const val PROTOCOL_VERSION = "UNVEIL_BLE_V2"
}
