package com.example.unveilpatient.ai.inference

import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.unveil.core.protocol.InferenceSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed class InferenceState {
    object Idle : InferenceState()
    data class LoadingModel(val progress: Float) : InferenceState()
    data class RunningInference(val stage: String) : InferenceState()
    data class Completed(val resultSummary: String) : InferenceState()
    data class FallbackToRuleBased(val reason: String) : InferenceState()
    data class Error(val message: String) : InferenceState()
}

/**
 * Model C Runtime Wrapper (Google AI Edge LiteRT-LM) with Thermal & Memory Governor.
 *
 * - Attempts QNN HTP NPU -> GPU -> CPU delegation when on-device .litertlm weights exist.
 * - Monitors Android PowerManager thermal status (throttles / pauses heavy NPU decoding under SEVERE+).
 * - Enforces a 90-second idle auto-unload timer so multi-GB model native memory stays reclaimed.
 * - Transparently falls back to LOCAL_RULE_VALIDATOR when weights are absent or under thermal stress.
 */
class OnDeviceInferenceManager(private val context: Context) {

    private val _inferenceState = MutableStateFlow<InferenceState>(InferenceState.Idle)
    val inferenceState: StateFlow<InferenceState> = _inferenceState.asStateFlow()

    private val _activeSource = MutableStateFlow(InferenceSource.LOCAL_RULE_VALIDATOR)
    val activeSource: StateFlow<InferenceSource> = _activeSource.asStateFlow()

    private val _thermalThrottled = MutableStateFlow(false)
    val thermalThrottled: StateFlow<Boolean> = _thermalThrottled.asStateFlow()

    private val managerScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var engine: Engine? = null
    private var idleUnloadJob: Job? = null
    private var thermalListenerRegistered = false

    private val thermalListener: Any? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        PowerManager.OnThermalStatusChangedListener { status ->
            val hot = status >= PowerManager.THERMAL_STATUS_SEVERE
            _thermalThrottled.value = hot
            if (hot) {
                releaseModel()
                _inferenceState.value = InferenceState.FallbackToRuleBased(
                    "Thermal governor paused NPU weights to prevent overheating."
                )
            }
        }
    } else {
        null
    }

    fun registerThermalGovernor() {
        if (thermalListenerRegistered || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener ?: return
        runCatching {
            powerManager.addThermalStatusListener(listener)
            thermalListenerRegistered = true
        }
    }

    fun checkHardwareCompatibility(): Boolean {
        return try {
            val runtime = Runtime.getRuntime()
            val maxMb = runtime.maxMemory() / (1024 * 1024)
            maxMb >= 256 && !_thermalThrottled.value
        } catch (_: Exception) {
            false
        }
    }

    private fun locateModelFile(): File? {
        val modelDir = File(context.filesDir, "models")
        if (!modelDir.exists()) return null
        return modelDir.listFiles()?.firstOrNull { file ->
            file.isFile && (file.extension.equals("litertlm", true) || file.extension.equals("task", true))
        }
    }

    suspend fun initializeOrFallback(onProgress: (Float) -> Unit): Boolean {
        return withContext(Dispatchers.IO) {
            registerThermalGovernor()
            try {
                _inferenceState.value = InferenceState.LoadingModel(0.1f)
                onProgress(0.1f)

                if (!checkHardwareCompatibility()) {
                    _activeSource.value = InferenceSource.LOCAL_RULE_VALIDATOR
                    _inferenceState.value = InferenceState.FallbackToRuleBased(
                        "Thermal or memory threshold reached; running deterministic local clinical validator."
                    )
                    return@withContext false
                }

                val modelFile = locateModelFile()
                if (modelFile == null) {
                    _activeSource.value = InferenceSource.LOCAL_RULE_VALIDATOR
                    _inferenceState.value = InferenceState.FallbackToRuleBased(
                        "On-device .litertlm model package not provisioned yet; using deterministic Model B/D1 masker."
                    )
                    onProgress(1.0f)
                    return@withContext false
                }

                if (engine == null) {
                    val initializedEngine = initializeBestBackendEngine(modelFile)
                    if (initializedEngine != null) {
                        engine = initializedEngine
                        _activeSource.value = InferenceSource.LOCAL_LITERT_QNN_NPU
                    } else {
                        _activeSource.value = InferenceSource.LOCAL_RULE_VALIDATOR
                        _inferenceState.value = InferenceState.FallbackToRuleBased(
                            "LiteRT-LM backend unavailable on this build; using deterministic clinical masker."
                        )
                        return@withContext false
                    }
                }

                _inferenceState.value = InferenceState.LoadingModel(1.0f)
                onProgress(1.0f)
                scheduleIdleUnload()
                true
            } catch (_: CancellationException) {
                _inferenceState.value = InferenceState.Error("Inference cancelled.")
                false
            } catch (e: Exception) {
                _activeSource.value = InferenceSource.LOCAL_RULE_VALIDATOR
                _inferenceState.value = InferenceState.FallbackToRuleBased(
                    "Falling back to deterministic validator: ${e.localizedMessage}"
                )
                false
            }
        }
    }

    suspend fun generateMaskedNarrativeOrNull(prompt: String): String? {
        val activeEngine = engine ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                scheduleIdleUnload()
                _inferenceState.value = InferenceState.RunningInference("Running LiteRT-LM on-device redaction...")
                val output = StringBuilder()
                activeEngine.createConversation().use { conversation ->
                    val response = conversation.sendMessage(prompt)
                    output.append(response.toString())
                }
                val text = output.toString().trim()
                if (text.isBlank()) null else text
            }.getOrNull()
        }
    }

    private fun initializeBestBackendEngine(modelFile: File): Engine? {
        val candidates = listOf(
            Backend.NPU(nativeLibraryDir = context.applicationInfo.nativeLibraryDir),
            Backend.GPU(),
            Backend.CPU()
        )
        for (backend in candidates) {
            val attempt = runCatching {
                val config = EngineConfig(
                    modelPath = modelFile.absolutePath,
                    backend = backend,
                    cacheDir = context.cacheDir.path
                )
                Engine(config).apply { initialize() }
            }.getOrNull()
            if (attempt != null) return attempt
        }
        return null
    }

    private fun scheduleIdleUnload() {
        idleUnloadJob?.cancel()
        idleUnloadJob = managerScope.launch {
            delay(90_000L)
            releaseModel()
        }
    }

    fun releaseModel() {
        idleUnloadJob?.cancel()
        idleUnloadJob = null
        runCatching { engine?.close() }
        engine = null
        _inferenceState.value = InferenceState.Idle
    }

    fun dispose() {
        releaseModel()
        if (thermalListenerRegistered && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener
            if (powerManager != null && listener != null) {
                runCatching { powerManager.removeThermalStatusListener(listener) }
            }
            thermalListenerRegistered = false
        }
    }
}
