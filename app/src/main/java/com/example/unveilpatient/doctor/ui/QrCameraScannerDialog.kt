package com.example.unveilpatient.doctor.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.SanctuaryPrimaryButton
import java.util.concurrent.Executors

/**
 * In-memory CameraX + ZXing QR scanner for ClinicQrPayloadV2.
 * Decodes directly from the luminance plane without ever saving frames to disk.
 */
@Composable
fun QrCameraScannerDialog(
    onQrDecoded: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var scanError by remember { mutableStateOf<String?>(null) }
    var decodedOnce by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SanctuaryColors.OatMilkWhite,
        title = {
            Text("Scan Clinic QR", color = SanctuaryColors.EspressoInk, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!hasCameraPermission) {
                    Text(
                        "Camera permission allows scanning the rotating QR displayed on the doctor's desk.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                    SanctuaryPrimaryButton(
                        text = "Grant Camera Permission",
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
                    val reader = remember {
                        MultiFormatReader().apply {
                            setHints(
                                mapOf(
                                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                                    DecodeHintType.TRY_HARDER to true
                                )
                            )
                        }
                    }

                    DisposableEffect(Unit) {
                        onDispose { cameraExecutor.shutdown() }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewCtx ->
                                val previewView = PreviewView(viewCtx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(viewCtx)
                                cameraProviderFuture.addListener({
                                    runCatching {
                                        val provider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.surfaceProvider = previewView.surfaceProvider
                                        }
                                        val analysis = ImageAnalysis.Builder()
                                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                            .build()
                                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                            try {
                                                if (!decodedOnce) {
                                                    val yPlane = imageProxy.planes[0]
                                                    val buffer = yPlane.buffer
                                                    val data = ByteArray(buffer.remaining())
                                                    buffer.get(data)
                                                    val source = PlanarYUVLuminanceSource(
                                                        data,
                                                        yPlane.rowStride,
                                                        imageProxy.height,
                                                        0,
                                                        0,
                                                        imageProxy.width,
                                                        imageProxy.height,
                                                        false
                                                    )
                                                    val bitmap = BinaryBitmap(HybridBinarizer(source))
                                                    val result = runCatching { reader.decodeWithState(bitmap) }.getOrNull()
                                                    reader.reset()
                                                    if (result != null && result.text.isNotBlank()) {
                                                        decodedOnce = true
                                                        ContextCompat.getMainExecutor(viewCtx).execute {
                                                            onQrDecoded(result.text)
                                                        }
                                                    }
                                                }
                                            } catch (t: Exception) {
                                                scanError = t.message
                                            } finally {
                                                imageProxy.close()
                                            }
                                        }
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            analysis
                                        )
                                    }.onFailure { err ->
                                        scanError = err.localizedMessage ?: "Camera unavailable"
                                    }
                                }, ContextCompat.getMainExecutor(viewCtx))
                                previewView
                            }
                        )

                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(8.dp),
                            color = SanctuaryColors.OatMilkWhite.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                "Align Clinic QR within frame",
                                color = SanctuaryColors.EspressoInk,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (scanError != null) {
                        Text(
                            scanError.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = SanctuaryColors.TerracottaAlert
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SanctuaryColors.SirenForestGreen, fontWeight = FontWeight.Bold)
            }
        }
    )
}
