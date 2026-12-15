package com.example.unveilpatient.ai.vision

import android.content.Context
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Memory-only CameraX ImageAnalysis.Analyzer backed by MediaPipe FaceLandmarker (52 blendshapes)
 * and 1D Discrete Kalman smoothing (Q=0.015, R=0.25).
 *
 * Security & privacy invariants:
 * - Zero Bitmap/YUV/landmark data is ever written to disk, SQLCipher, or logs.
 * - imageProxy.close() is unconditionally called inside finally{}.
 * - If face_landmarker.task is unavailable or occluded, falls back gracefully to
 *   AffectiveChannelHealth.BLIND_CAMERA_OFF with zero synthetic fabrication.
 */
class CameraAffectiveAnalyzer(
    private val context: Context,
    private val reportedStressOutOfTen: Int = 5
) : ImageAnalysis.Analyzer {

    private val kalmanEngine = AffectiveKalmanEngine()
    private var faceLandmarker: FaceLandmarker? = null

    private val _affectiveSummary = MutableStateFlow(
        kalmanEngine.snapshot(cameraPermissionGranted = true, reportedPainOrStressOutOfTen = reportedStressOutOfTen)
    )
    val affectiveSummary: StateFlow<AffectiveSummary> = _affectiveSummary.asStateFlow()

    private val _modelReady = MutableStateFlow(false)
    val modelReady: StateFlow<Boolean> = _modelReady.asStateFlow()

    fun initializeLandmarker(): Boolean {
        if (faceLandmarker != null) return true
        val modelFile = File(context.filesDir, "models/face_landmarker.task")
        val assetExists = runCatching {
            context.assets.list("")?.contains("face_landmarker.task") == true
        }.getOrDefault(false)

        if (!modelFile.exists() && !assetExists) {
            _modelReady.value = false
            return false
        }

        return runCatching {
            val baseBuilder = BaseOptions.builder()
            if (modelFile.exists()) {
                baseBuilder.setModelAssetPath(modelFile.absolutePath)
            } else {
                baseBuilder.setModelAssetPath("face_landmarker.task")
            }

            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(baseBuilder.build())
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumFaces(1)
                .setOutputFaceBlendshapes(true)
                .setResultListener { result, _ ->
                    onLandmarkerResult(result)
                }
                .setErrorListener {
                    kalmanEngine.onFaceMissingFrame()
                    _affectiveSummary.value = kalmanEngine.snapshot(true, reportedStressOutOfTen)
                }
                .build()

            faceLandmarker = FaceLandmarker.createFromOptions(context, options)
            _modelReady.value = true
            true
        }.getOrElse {
            _modelReady.value = false
            false
        }
    }

    override fun analyze(imageProxy: ImageProxy) {
        try {
            val landmarker = faceLandmarker
            if (landmarker == null) {
                kalmanEngine.onFaceMissingFrame()
                _affectiveSummary.value = kalmanEngine.snapshot(true, reportedStressOutOfTen)
                return
            }

            val bitmap = imageProxy.toBitmap()
            val mpImage = BitmapImageBuilder(bitmap).build()
            landmarker.detectAsync(mpImage, imageProxy.imageInfo.timestamp / 1_000_000L)
            bitmap.recycle()
        } catch (_: Exception) {
            kalmanEngine.onFaceMissingFrame()
            _affectiveSummary.value = kalmanEngine.snapshot(true, reportedStressOutOfTen)
        } finally {
            imageProxy.close()
        }
    }

    private fun onLandmarkerResult(result: FaceLandmarkerResult) {
        val blendshapesOpt = result.faceBlendshapes()
        if (!blendshapesOpt.isPresent || blendshapesOpt.get().isEmpty()) {
            kalmanEngine.onFaceMissingFrame()
        } else {
            val categories = blendshapesOpt.get()[0]
            val map = categories.associate { it.categoryName() to it.score() }
            kalmanEngine.onBlendshapesFrame(BlendshapeSample.fromCategoryMap(map))
        }
        _affectiveSummary.value = kalmanEngine.snapshot(
            cameraPermissionGranted = true,
            reportedPainOrStressOutOfTen = reportedStressOutOfTen
        )
    }

    fun close() {
        runCatching { faceLandmarker?.close() }
        faceLandmarker = null
        kalmanEngine.reset()
        _modelReady.value = false
    }
}
