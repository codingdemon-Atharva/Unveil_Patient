package com.example.unveilpatient.ai.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.unveilpatient.ai.model.AiAnalysisResult
import com.example.unveilpatient.ai.pipeline.AiPipeline
import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.local.HealthRecordDao
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.local.JournalEntryDao
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.local.PatientDao
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.data.local.UnveilDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

@Composable
fun AIInsightsRoute(
    patientDao: PatientDao,
    journalEntryDao: JournalEntryDao,
    healthRecordDao: HealthRecordDao,
    onBack: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var patient by remember { mutableStateOf<PatientEntity?>(null) }
    var analysis by remember { mutableStateOf<AiAnalysisResult?>(null) }
    var approvedEntries by remember { mutableStateOf<List<JournalEntryEntity>>(emptyList()) }
    var approvedRecords by remember { mutableStateOf<List<HealthRecordEntity>>(emptyList()) }
    var healthIssues by remember { mutableStateOf<List<HealthIssueEntity>>(emptyList()) }

    LaunchedEffect(patientDao, journalEntryDao, healthRecordDao) {
        isLoading = true
        errorMessage = null

        try {
            val result = withContext(Dispatchers.IO) {
                val savedPatient = patientDao.getPatient()

                if (savedPatient != null) {
                    val allEntries = journalEntryDao.getAllEntries().firstOrNull() ?: emptyList()
                    val allRecords = healthRecordDao.getAllRecords().firstOrNull() ?: emptyList()
                    val issues = UnveilDatabase.getInstance(context).healthIssueDao().getAllIssues().firstOrNull() ?: emptyList()

                    val pipeline = AiPipeline(context)
                    val generatedAnalysis = pipeline.executeAnalysis(
                        patient = savedPatient,
                        allJournalEntries = allEntries,
                        allHealthRecords = allRecords
                    )

                    listOf(
                        savedPatient,
                        generatedAnalysis,
                        allEntries.filter { it.includeInAiAnalysis },
                        allRecords.filter { it.includeInAiAnalysis },
                        issues
                    )
                } else {
                    null
                }
            }

            if (result == null) {
                errorMessage = "No saved patient profile was found. Please complete registration first."
            } else {
                @Suppress("UNCHECKED_CAST")
                patient = result[0] as PatientEntity
                analysis = result[1] as AiAnalysisResult
                @Suppress("UNCHECKED_CAST")
                approvedEntries = result[2] as List<JournalEntryEntity>
                @Suppress("UNCHECKED_CAST")
                approvedRecords = result[3] as List<HealthRecordEntity>
                @Suppress("UNCHECKED_CAST")
                healthIssues = result[4] as List<HealthIssueEntity>
            }
        } catch (exception: Exception) {
            errorMessage = "Unable to generate insights: ${exception.localizedMessage ?: "Unknown error occurred"}"
        } finally {
            isLoading = false
        }
    }

    when {
        isLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = com.unveil.core.theme.SanctuaryColors.SirenForestGreen)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Processing approved patient data on-device...",
                        color = com.unveil.core.theme.SanctuaryColors.MochaMuted
                    )
                }
            }
        }

        errorMessage != null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = errorMessage ?: "Something went wrong.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = com.unveil.core.theme.SanctuaryColors.EspressoInk
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(onClick = onBack) {
                        Text("Go Back")
                    }
                }
            }
        }

        patient != null && analysis != null -> {
            AIInsightsScreen(
                patientName = patient!!.name,
                mainConcern = patient!!.mainConcern,
                result = analysis!!,
                onBack = onBack,
                approvedJournalEntries = approvedEntries,
                approvedHealthRecords = approvedRecords,
                healthIssues = healthIssues,
                patientEntity = patient
            )
        }
    }
}
