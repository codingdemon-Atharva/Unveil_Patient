package com.example.unveilpatient.issues.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.unveilpatient.data.local.UnveilDatabase
import com.example.unveilpatient.data.repository.HealthIssueRepository

@Composable
fun HealthIssuesRoute(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val repository = remember(context) {
        val database = UnveilDatabase.getInstance(context)
        HealthIssueRepository(database.healthIssueDao())
    }

    HealthIssuesScreen(
        repository = repository,
        onBack = onBack
    )
}
