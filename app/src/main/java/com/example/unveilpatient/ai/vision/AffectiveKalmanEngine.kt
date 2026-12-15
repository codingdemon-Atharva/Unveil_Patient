package com.example.unveilpatient.ai.vision

import com.unveil.core.protocol.AffectiveChannelHealth
import kotlin.math.abs

/**
 * Pure Kotlin 1D Discrete Kalman Filter (Model A signal smoother).
 * Default noise parameters from multimaster.md §6:
 * - Q = 0.015 (process noise variance)
 * - R = 0.25  (measurement noise variance)
 *
 * Enforces Zero-Imputation Policy: when faces are missing or camera frames drop
 * (BLIND_CAMERA_OFF / PARTIAL_OCCLUSION), the filter pauses without injecting fake 0.0 values.
 */
class ScalarKalmanFilter(
    private val processNoiseQ: Double = 0.015,
    private val measurementNoiseR: Double = 0.25,
    initialEstimate: Double? = null
) {
    private var stateX: Double? = initialEstimate
    private var errorCovarianceP: Double = 1.0
    var observationCount: Int = 0
        private set

    fun update(measurementZ: Double): Double {
        val clamped = measurementZ.coerceIn(0.0, 1.0)
        val priorX = stateX
        if (priorX == null) {
            stateX = clamped
            errorCovarianceP = 1.0
            observationCount = 1
            return clamped
        }

        val pPred = errorCovarianceP + processNoiseQ
        val kalmanGain = pPred / (pPred + measurementNoiseR)
        val nextX = priorX + kalmanGain * (clamped - priorX)
        errorCovarianceP = (1.0 - kalmanGain) * pPred
        stateX = nextX
        observationCount += 1
        return nextX
    }

    fun currentEstimate(): Double? = stateX

    fun reset() {
        stateX = null
        errorCovarianceP = 1.0
        observationCount = 0
    }
}

data class BlendshapeSample(
    val browInnerUp: Double,
    val browDownAvg: Double,
    val mouthPressAvg: Double,
    val mouthSmileAvg: Double,
    val mouthFrownAvg: Double,
    val eyeBlinkAvg: Double,
    val jawOpen: Double
) {
    companion object {
        fun fromCategoryMap(scores: Map<String, Float>): BlendshapeSample {
            fun get(key: String): Double = (scores[key] ?: 0f).toDouble().coerceIn(0.0, 1.0)
            fun avg(a: String, b: String): Double = (get(a) + get(b)) / 2.0
            return BlendshapeSample(
                browInnerUp = get("browInnerUp"),
                browDownAvg = avg("browDownLeft", "browDownRight"),
                mouthPressAvg = avg("mouthPressLeft", "mouthPressRight"),
                mouthSmileAvg = avg("mouthSmileLeft", "mouthSmileRight"),
                mouthFrownAvg = avg("mouthFrownLeft", "mouthFrownRight"),
                eyeBlinkAvg = avg("eyeBlinkLeft", "eyeBlinkRight"),
                jawOpen = get("jawOpen")
            )
        }
    }
}

data class AffectiveSummary(
    val channelHealth: AffectiveChannelHealth,
    val smoothedBrowTension: Double?,
    val smoothedJawTension: Double?,
    val smoothedSmileMask: Double?,
    val smoothedFrownSignal: Double?,
    val maskingMismatchScore: Double?,
    val validFramesCount: Int,
    val droppedFramesCount: Int,
    val clinicalNote: String?
)

/**
 * Aggregates live MediaPipe 52-blendshape frames via per-channel Kalman smoothers and computes
 * masking mismatch (composed outward expression masking elevated internal somatic tension).
 */
class AffectiveKalmanEngine(
    processNoiseQ: Double = 0.015,
    measurementNoiseR: Double = 0.25
) {
    private val browFilter = ScalarKalmanFilter(processNoiseQ, measurementNoiseR)
    private val jawTensionFilter = ScalarKalmanFilter(processNoiseQ, measurementNoiseR)
    private val smileFilter = ScalarKalmanFilter(processNoiseQ, measurementNoiseR)
    private val frownFilter = ScalarKalmanFilter(processNoiseQ, measurementNoiseR)

    private var validFrames = 0
    private var droppedFrames = 0

    fun onFaceMissingFrame() {
        droppedFrames += 1
    }

    fun onBlendshapesFrame(sample: BlendshapeSample) {
        validFrames += 1
        val browTension = ((sample.browInnerUp * 0.65) + (sample.browDownAvg * 0.35)).coerceIn(0.0, 1.0)
        val jawTension = ((sample.mouthPressAvg * 0.8) + ((1.0 - sample.jawOpen) * 0.2)).coerceIn(0.0, 1.0)
        browFilter.update(browTension)
        jawTensionFilter.update(jawTension)
        smileFilter.update(sample.mouthSmileAvg)
        frownFilter.update(sample.mouthFrownAvg)
    }

    fun snapshot(
        cameraPermissionGranted: Boolean,
        reportedPainOrStressOutOfTen: Int = 5
    ): AffectiveSummary {
        if (!cameraPermissionGranted || (validFrames == 0 && droppedFrames == 0)) {
            return AffectiveSummary(
                channelHealth = AffectiveChannelHealth.BLIND_CAMERA_OFF,
                smoothedBrowTension = null,
                smoothedJawTension = null,
                smoothedSmileMask = null,
                smoothedFrownSignal = null,
                maskingMismatchScore = null,
                validFramesCount = 0,
                droppedFramesCount = droppedFrames,
                clinicalNote = null
            )
        }

        val total = validFrames + droppedFrames
        val validRatio = if (total > 0) validFrames.toDouble() / total.toDouble() else 0.0

        val health = when {
            validFrames < 3 || validRatio < 0.35 -> AffectiveChannelHealth.BLIND_CAMERA_OFF
            validRatio < 0.75 -> AffectiveChannelHealth.PARTIAL_OCCLUSION
            else -> AffectiveChannelHealth.NOMINAL
        }

        if (health == AffectiveChannelHealth.BLIND_CAMERA_OFF) {
            return AffectiveSummary(
                channelHealth = AffectiveChannelHealth.BLIND_CAMERA_OFF,
                smoothedBrowTension = null,
                smoothedJawTension = null,
                smoothedSmileMask = null,
                smoothedFrownSignal = null,
                maskingMismatchScore = null,
                validFramesCount = validFrames,
                droppedFramesCount = droppedFrames,
                clinicalNote = null
            )
        }

        val brow = browFilter.currentEstimate()!!
        val jaw = jawTensionFilter.currentEstimate()!!
        val smile = smileFilter.currentEstimate()!!
        val frown = frownFilter.currentEstimate()!!

        val microTension = ((brow + jaw + frown) / 3.0).coerceIn(0.0, 1.0)
        val reportedLoad = (reportedPainOrStressOutOfTen.coerceIn(0, 10) / 10.0)
        val tensionOrPain = maxOf(microTension, reportedLoad * 0.8)

        // Masking mismatch rises when high outward smile coexists with elevated brow/jaw strain or high pain
        val rawMismatch = if (smile >= 0.35 && tensionOrPain >= 0.35) {
            ((smile + tensionOrPain) / 2.0 + abs(smile - microTension) * 0.25).coerceIn(0.0, 1.0)
        } else {
            (microTension * 0.6).coerceIn(0.0, 1.0)
        }

        val note = when {
            rawMismatch >= 0.58 && smile >= 0.35 ->
                "Affective check-in noted outward composure alongside subtle brow/jaw micro-tension — gentle reassuring inquiry recommended."
            microTension >= 0.45 ->
                "Elevated brow/jaw tension detected during reflection — validate somatic discomfort calmly."
            else ->
                "Affective check-in calm (${health.name.lowercase()} channel)."
        }

        return AffectiveSummary(
            channelHealth = health,
            smoothedBrowTension = brow,
            smoothedJawTension = jaw,
            smoothedSmileMask = smile,
            smoothedFrownSignal = frown,
            maskingMismatchScore = rawMismatch,
            validFramesCount = validFrames,
            droppedFramesCount = droppedFrames,
            clinicalNote = note
        )
    }

    fun reset() {
        browFilter.reset()
        jawTensionFilter.reset()
        smileFilter.reset()
        frownFilter.reset()
        validFrames = 0
        droppedFrames = 0
    }
}
