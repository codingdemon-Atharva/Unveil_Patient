package com.example.unveilpatient.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "health_records")
data class HealthRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,

    // Prescriptions, Laboratory Reports, Blood Tests, Imaging Reports, Previous Diagnoses, Medical History, Other Documents
    val category: String,

    val recordDate: Long = System.currentTimeMillis(),

    val notes: String = "",

    val documentUri: String? = null,

    val documentName: String? = null,

    val documentMimeType: String? = null,

    // Health records must remain separate from Daily Journal entries.
    // Do not automatically include health records in AI analysis. Require explicit patient permission.
    val includeInAiAnalysis: Boolean = false,

    val createdAt: Long = System.currentTimeMillis(),

    val updatedAt: Long = System.currentTimeMillis()
)
