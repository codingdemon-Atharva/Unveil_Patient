package com.example.unveilpatient.ai

import com.example.unveilpatient.ai.analysis.LongitudinalCorrelator
import com.example.unveilpatient.ai.safety.ClinicalSafetyFirewall
import com.example.unveilpatient.ai.vision.AffectiveKalmanEngine
import com.example.unveilpatient.ai.vision.BlendshapeSample
import com.example.unveilpatient.ai.vision.ScalarKalmanFilter
import com.example.unveilpatient.data.local.ConsentBlackBoxLedger
import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.data.security.VaultBackupManager
import com.unveil.core.protocol.AffectiveChannelHealth
import com.unveil.core.protocol.MaskingShieldLevel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.AEADBadTagException

class ModelD1AndKalmanTest {

    @Test
    fun scalarKalmanFilter_q0015_r025_smoothsStepInputWithoutOvershoot() {
        val filter = ScalarKalmanFilter(processNoiseQ = 0.015, measurementNoiseR = 0.25)
        assertNull(filter.currentEstimate())

        val first = filter.update(0.8)
        assertEquals(0.8, first, 1e-6)

        // Sudden single-frame spike should be dampened toward state estimate
        val spike = filter.update(1.0)
        assertTrue(spike in 0.80..0.97)

        repeat(10) { filter.update(0.4) }
        val settled = filter.currentEstimate()!!
        assertTrue("Expected smoothed convergence near 0.4, got $settled", settled in 0.39..0.60)
    }

    @Test
    fun affectiveKalmanEngine_zeroImputationWhenCameraOff_returnsNullMetrics() {
        val engine = AffectiveKalmanEngine()
        repeat(5) { engine.onFaceMissingFrame() }

        val blindSummary = engine.snapshot(cameraPermissionGranted = false, reportedPainOrStressOutOfTen = 8)
        assertEquals(AffectiveChannelHealth.BLIND_CAMERA_OFF, blindSummary.channelHealth)
        assertNull(blindSummary.smoothedBrowTension)
        assertNull(blindSummary.maskingMismatchScore)
        assertNull(blindSummary.clinicalNote)

        val occludedSummary = engine.snapshot(cameraPermissionGranted = true, reportedPainOrStressOutOfTen = 8)
        assertEquals(AffectiveChannelHealth.BLIND_CAMERA_OFF, occludedSummary.channelHealth)
        assertNull(occludedSummary.maskingMismatchScore)
    }

    @Test
    fun affectiveKalmanEngine_composedSmileWithInternalTension_detectsMaskingMismatch() {
        val engine = AffectiveKalmanEngine()
        val strainedSample = BlendshapeSample(
            browInnerUp = 0.72,
            browDownAvg = 0.40,
            mouthPressAvg = 0.65,
            mouthSmileAvg = 0.62,
            mouthFrownAvg = 0.25,
            eyeBlinkAvg = 0.15,
            jawOpen = 0.05
        )
        repeat(8) { engine.onBlendshapesFrame(strainedSample) }

        val summary = engine.snapshot(cameraPermissionGranted = true, reportedPainOrStressOutOfTen = 7)
        assertEquals(AffectiveChannelHealth.NOMINAL, summary.channelHealth)
        assertNotNull(summary.maskingMismatchScore)
        assertTrue(summary.maskingMismatchScore!! >= 0.50)
        assertNotNull(summary.clinicalNote)
    }

    @Test
    fun longitudinalCorrelator_shanayaScenario_linksPastPillAndTraumaToPeriodIrregularity() {
        val oneYearAgo = System.currentTimeMillis() - 370L * 24 * 60 * 60 * 1000L
        val patient = PatientEntity(
            name = "Shanaya Verma",
            age = 24,
            gender = "Female",
            occupation = "Designer",
            location = "Koramangala",
            maritalStatus = "Single",
            registrationType = "Independent",
            mainConcern = "Irregularities in period cycle",
            bodySystemsJson = "[\"Reproductive\"]",
            questionnaireJson = "{}"
        )
        val journals = listOf(
            JournalEntryEntity(
                id = 10L,
                title = "Childhood bullying and shame",
                description = "Carried trauma from school racism; last year toxic relationship led to pregnancy and taking abortion pills.",
                category = "Emotional",
                mood = "Anxious",
                intensity = 8,
                entryDate = oneYearAgo,
                includeInAiAnalysis = true
            )
        )
        val issues = listOf(
            HealthIssueEntity(
                id = 3L,
                title = "Skipped menstrual cycles",
                description = "Unpredictable 48-65 day cycle intervals",
                bodySystem = "Reproductive",
                discomfortType = "Irregularity",
                bodyLocation = "Pelvic",
                startDate = oneYearAgo + 60L * 24 * 60 * 60 * 1000L,
                frequency = "Recurring",
                intensity = 7
            )
        )

        val briefing = LongitudinalCorrelator.synthesizeMaskedBriefing(
            patient = patient,
            healthIssues = issues,
            approvedJournals = journals,
            approvedRecords = emptyList(),
            shieldLevel = MaskingShieldLevel.LEVEL_1_CONTEXTUAL_CLINICAL,
            trustMatchCode = "4192"
        )

        assertEquals("Shanaya F24", briefing.patientDisplayAlias)
        assertTrue(briefing.sourceRecordIds.containsAll(listOf("journal:10", "issue:3")))
        assertTrue(briefing.suspectedBiologicalLinks.any { it.contains("hormonal", ignoreCase = true) })
        assertTrue(briefing.traumaSensitiveFlags.isNotEmpty())
        assertTrue(briefing.clinicianGuidancePrompts.any { it.contains("counseling", ignoreCase = true) })
    }

    @Test
    fun clinicalSafetyFirewall_scrubsPii_blocksHallucinations_andFlagsCrisis() {
        val (scrubbed, count) = ClinicalSafetyFirewall.redactPii(
            rawText = "Shanaya Verma lives in Koramangala near 14 Oak Road. Dr. Ramesh Mehta diagnosed with PCOS; call 9876543210 or mail shanaya@example.com.",
            protectedFullName = "Shanaya Verma",
            protectedLocation = "Koramangala"
        )
        assertFalse(scrubbed.contains("Verma"))
        assertFalse(scrubbed.contains("Koramangala"))
        assertFalse(scrubbed.contains("Ramesh Mehta"))
        assertFalse(scrubbed.contains("9876543210"))
        assertFalse(scrubbed.contains("shanaya@example.com"))
        assertFalse(scrubbed.contains("14 Oak Road"))
        assertTrue(scrubbed.contains("reported history regarding"))
        assertTrue(count >= 5)

        val baseBriefing = LongitudinalCorrelator.synthesizeMaskedBriefing(
            patient = null,
            healthIssues = emptyList(),
            approvedJournals = emptyList(),
            approvedRecords = emptyList(),
            shieldLevel = MaskingShieldLevel.LEVEL_3_ESSENTIAL_EMERGENCY,
            trustMatchCode = "1122"
        ).copy(
            sourceRecordIds = listOf("hallucinated:999"),
            safetyConfidence = 0.55
        )

        val audit = ClinicalSafetyFirewall.inspectAndSanitizeBriefing(
            candidate = baseBriefing,
            validVaultRecordIds = setOf("journal:1"),
            protectedFullName = "Shanaya",
            protectedLocation = "Bengaluru",
            rawTextsForCrisisCheck = listOf("Sometimes I feel so hopeless I want to die")
        )

        assertTrue(audit.crisisDetected)
        assertNotNull(audit.crisisSupportBanner)
        assertTrue(audit.crisisSupportBanner!!.contains("14416"))
        assertFalse(audit.passesSafetyGate)
        assertEquals(1, audit.droppedUngroundedItems)
        assertTrue(audit.sanitizedBriefing.sourceRecordIds.isEmpty())
    }

    @Test
    fun consentBlackBoxLedger_hashChainValidatesAndDetectsTampering() {
        val e1 = ConsentBlackBoxLedger.createNextEntry(
            previousEntryHash = null,
            timestampMillis = 1000L,
            sessionId = "UNV-1",
            doctorIdentifier = "doc-1",
            maskingLevel = 1,
            recordCount = 3,
            trustMatchCode = "1234",
            eventType = ConsentBlackBoxLedger.EVENT_BRIEF_PUSHED
        )
        val e2 = ConsentBlackBoxLedger.createNextEntry(
            previousEntryHash = e1.entryHash,
            timestampMillis = 2000L,
            sessionId = "UNV-1",
            doctorIdentifier = "doc-1",
            maskingLevel = 1,
            recordCount = 0,
            trustMatchCode = "1234",
            eventType = ConsentBlackBoxLedger.EVENT_WIPE_RECEIPT_VERIFIED
        )

        assertTrue(ConsentBlackBoxLedger.verifyChainIntegrity(listOf(e1, e2)))

        // Tamper record count on e1
        val tampered = e1.copy(recordCount = 99)
        assertFalse(ConsentBlackBoxLedger.verifyChainIntegrity(listOf(tampered, e2)))
    }

    @Test
    fun vaultBackupManager_encryptDecryptRoundtrip_rejectsWrongPassphrase() {
        val sampleJson = """{"patient":{"name":"Shanaya","age":24},"journals":[1,2,3]}""".toByteArray(Charsets.UTF_8)
        val archive = VaultBackupManager.encryptArchive(sampleJson, "correct-horse-battery")
        assertTrue(String(archive.copyOfRange(0, 10), Charsets.US_ASCII) == "UNVBACKUP2")

        val restored = VaultBackupManager.decryptArchive(archive, "correct-horse-battery")
        assertArrayEquals(sampleJson, restored)

        assertThrows(AEADBadTagException::class.java) {
            VaultBackupManager.decryptArchive(archive, "wrong-passphrase")
        }
    }
}
