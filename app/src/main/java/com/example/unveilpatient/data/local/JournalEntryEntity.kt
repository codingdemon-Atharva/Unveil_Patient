package com.example.unveilpatient.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,

    val description: String,

    // Physical, Emotional, Behavioural, Sleep, Appetite, General
    val category: String,

    // Optional mood selected by the patient
    val mood: String? = null,

    // Optional intensity rating from 0 to 10
    val intensity: Int? = null,

    // Date and time when the experience occurred
    val entryDate: Long = System.currentTimeMillis(),

    // Patient explicitly controls AI analysis permission
    val includeInAiAnalysis: Boolean = false,

    val createdAt: Long = System.currentTimeMillis(),

    val updatedAt: Long = System.currentTimeMillis()
)