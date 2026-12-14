package com.example.unveilpatient.ai.inference

import android.content.Context
import android.os.Debug
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class InferenceState {
    object Idle : InferenceState()
    data class LoadingModel(val progress: Float) : InferenceState()
    data class RunningInference(val stage: String) : InferenceState()
    data class Completed(val resultSummary: String) : InferenceState()
    data class FallbackToRuleBased(val reason: String) : InferenceState()
    data class Error(val message: String) : InferenceState()
}

class OnDeviceInferenceManager(private val context: Context) {

    private val _inferenceState = MutableStateFlow<InferenceState>(InferenceState.Idle)
    val inferenceState: StateFlow<InferenceState> = _inferenceState.asStateFlow()

    private var isModelLoaded: Boolean = false
    private val modelVersion: String = "LiteRT-LM-v1.0-stub"

    /**
     * Checks if the device has sufficient memory and hardware support for on-device LLM inference.
     */
    fun checkHardwareCompatibility(): Boolean {
        try {
            val runtime = Runtime.getRuntime()
            val maxMemory = runtime.maxMemory()
            // Require at least 256MB available heap or check low memory device flag
            val isLowRam = ((maxMemory / (1024 * 1024)) < 256)
            return !isLowRam
        } catch (e: Exception) {
            return false
        }
    }

    /**
     * Attempts to load the on-device AI model (e.g. LiteRT-LM). If memory is low or model is absent,
     * falls back gracefully to rule-based analysis.
     */
    suspend fun initializeOrFallback(onProgress: (Float) -> Unit): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                _inferenceState.value = InferenceState.LoadingModel(0.1f)
                onProgress(0.1f)

                if (!checkHardwareCompatibility()) {
                    _inferenceState.value = InferenceState.FallbackToRuleBased("Device memory insufficient for on-device LLM runtime. Using high-precision rule-based engine.")
                    return@withContext false
                }

                _inferenceState.value = InferenceState.LoadingModel(0.5f)
                onProgress(0.5f)

                // Simulate model verification & lazy loading
                kotlinx.coroutines.delay(300)

                _inferenceState.value = InferenceState.LoadingModel(1.0f)
                onProgress(1.0f)

                isModelLoaded = true
                true
            } catch (e: CancellationException) {
                _inferenceState.value = InferenceState.Error("Inference initialization cancelled.")
                false
            } catch (e: Exception) {
                _inferenceState.value = InferenceState.FallbackToRuleBased("Model loading error: ${e.localizedMessage}. Falling back to rule-based engine.")
                false
            }
        }
    }

    fun releaseModel() {
        isModelLoaded = false
        _inferenceState.value = InferenceState.Idle
    }
}
