package com.example.unveilpatient.health.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.unveilpatient.data.local.UnveilDatabase
import com.example.unveilpatient.data.repository.HealthRecordRepository

@Composable
fun HealthRecordsRoute(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val repository = remember(context) {
        val database = UnveilDatabase.getInstance(context)
        HealthRecordRepository(database.healthRecordDao())
    }

    HealthRecordsScreen(
        repository = repository,
        onBack = onBack
    )
}
