package com.example.unveilpatient.journal.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.unveilpatient.data.local.UnveilDatabase
import com.example.unveilpatient.data.repository.JournalRepository

@Composable
fun JournalRoute(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val repository = remember(context) {
        val database = UnveilDatabase.getInstance(context)
        JournalRepository(database.journalEntryDao())
    }

    JournalScreen(
        repository = repository,
        onBack = onBack
    )
}