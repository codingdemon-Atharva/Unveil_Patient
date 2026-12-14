package com.example.unveilpatient.doctor.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.unveilpatient.data.local.UnveilDatabase
import com.example.unveilpatient.data.repository.HealthIssueRepository
import com.example.unveilpatient.data.repository.HealthRecordRepository
import com.example.unveilpatient.data.repository.JournalRepository
import com.example.unveilpatient.data.repository.PatientRepository

@Composable
fun DoctorSharingRoute(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val patientRepository = remember(context) {
        PatientRepository(UnveilDatabase.getInstance(context).patientDao())
    }
    val healthIssueRepository = remember(context) {
        HealthIssueRepository(UnveilDatabase.getInstance(context).healthIssueDao())
    }
    val journalRepository = remember(context) {
        JournalRepository(UnveilDatabase.getInstance(context).journalEntryDao())
    }
    val healthRecordRepository = remember(context) {
        HealthRecordRepository(UnveilDatabase.getInstance(context).healthRecordDao())
    }

    DoctorSharingScreen(
        patientRepository = patientRepository,
        healthIssueRepository = healthIssueRepository,
        journalRepository = journalRepository,
        healthRecordRepository = healthRecordRepository,
        onBack = onBack
    )
}
