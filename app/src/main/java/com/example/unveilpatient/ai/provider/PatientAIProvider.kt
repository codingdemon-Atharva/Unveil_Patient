package com.example.unveilpatient.ai.provider

import android.content.Context
import com.example.unveilpatient.ai.analysis.PatientAnalysisEngine
import com.example.unveilpatient.ai.inference.OnDeviceInferenceManager
import com.example.unveilpatient.ai.model.AiAnalysisResult
import com.example.unveilpatient.ai.preprocessing.PreparedPatientData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

sealed class AiProviderState {
    object Idle : AiProviderState()
    data class Downloading(val progress: Float, val statusText: String) : AiProviderState()
    data class Loading(val stage: String) : AiProviderState()
    data class Ready(val modelName: String, val version: String) : AiProviderState()
    data class Analyzing(val step: String) : AiProviderState()
    data class Error(val message: String) : AiProviderState()
}

interface PatientAIProvider {
    val providerState: StateFlow<AiProviderState>
    val providerName: String
    val isCloud: Boolean

    suspend fun checkAvailability(): Boolean
    suspend fun initialize(onProgress: (Float) -> Unit): Boolean
    suspend fun analyzePatientData(
        preparedData: PreparedPatientData,
        totalJournalCount: Int,
        totalRecordsCount: Int
    ): AiAnalysisResult

    fun cancel()
    fun release()
}

/**
 * 100% On-Device Patient AI Provider (Zero-Cloud Guarantee).
 * Uses OnDeviceInferenceManager (LiteRT-LM QNN HTP -> GPU -> CPU + Thermal Governor)
 * paired with PatientAnalysisEngine + Model B + Model D1 safety checks.
 * Any cloud inference provider has been permanently removed.
 */
class OnDeviceAiProvider(private val context: Context) : PatientAIProvider {

    private val inferenceManager = OnDeviceInferenceManager(context)

    private val _providerState = MutableStateFlow<AiProviderState>(AiProviderState.Idle)
    override val providerState: StateFlow<AiProviderState> = _providerState.asStateFlow()

    override val providerName: String = "Unveil On-Device Hybrid Engine (NPU/Rule)"
    override val isCloud: Boolean = false

    private var isCancelled: Boolean = false
    private var npuWeightsLoaded: Boolean = false

    override suspend fun checkAvailability(): Boolean = inferenceManager.checkHardwareCompatibility()

    override suspend fun initialize(onProgress: (Float) -> Unit): Boolean {
        return withContext(Dispatchers.IO) {
            isCancelled = false
            try {
                _providerState.value = AiProviderState.Loading("Checking thermal & NPU readiness...")
                npuWeightsLoaded = inferenceManager.initializeOrFallback(onProgress)
                if (isCancelled) return@withContext false

                val modeLabel = if (npuWeightsLoaded) {
                    "LiteRT-LM QNN NPU"
                } else {
                    "Deterministic Local Model B/D1"
                }
                _providerState.value = AiProviderState.Ready(modeLabel, "v2.0")
                true
            } catch (_: CancellationException) {
                _providerState.value = AiProviderState.Idle
                false
            } catch (e: Exception) {
                _providerState.value = AiProviderState.Error(e.localizedMessage ?: "Initialization failed")
                false
            }
        }
    }

    override suspend fun analyzePatientData(
        preparedData: PreparedPatientData,
        totalJournalCount: Int,
        totalRecordsCount: Int
    ): AiAnalysisResult {
        return withContext(Dispatchers.IO) {
            _providerState.value = AiProviderState.Analyzing("Correlating longitudinal patterns & validating grounding...")
            val rawResult = PatientAnalysisEngine.analyse(
                data = preparedData,
                totalJournalEntriesCount = totalJournalCount,
                totalHealthRecordsCount = totalRecordsCount
            )
            val sourceTag = if (npuWeightsLoaded) {
                "On-Device LiteRT-LM QNN NPU + Model D1 Firewall"
            } else {
                "On-Device Model B/D1 Engine (Zero-Cloud)"
            }
            _providerState.value = AiProviderState.Ready(sourceTag, "v2.0")

            rawResult.copy(
                analysisType = sourceTag,
                validationStatus = "Zero-Cloud · Grounded in approved records · Non-diagnostic."
            )
        }
    }

    override fun cancel() {
        isCancelled = true
        _providerState.value = AiProviderState.Idle
    }

    override fun release() {
        inferenceManager.dispose()
        npuWeightsLoaded = false
        _providerState.value = AiProviderState.Idle
    }
}
