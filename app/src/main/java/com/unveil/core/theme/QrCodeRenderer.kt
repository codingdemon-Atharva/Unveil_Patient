package com.unveil.core.theme

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Pure ZXing QR bitmap renderer shared by Unveil_Doctor (Clinic QR Transmitter)
 * and Unveil_Patient (verification badge). Rendered in Espresso Ink on Oat Milk White
 * so scans stay razor sharp under clinic lighting while matching the Starbucks Cup aesthetic.
 */
object QrCodeRenderer {
    fun encodeToBitmap(
        content: String,
        sizePx: Int = 520,
        foregroundColor: Int = 0xFF1E1B18.toInt(), // Espresso Ink
        backgroundColor: Int = AndroidColor.WHITE
    ): Bitmap? {
        if (content.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix[x, y]) foregroundColor else backgroundColor
                }
            }
            Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }
}
