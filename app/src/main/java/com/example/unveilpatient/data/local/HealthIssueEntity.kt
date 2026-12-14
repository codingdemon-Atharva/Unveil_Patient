package com.example.unveilpatient.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "health_issues")
data class HealthIssueEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val title: String,

    val description: String,

    val bodySystem: String,

    val discomfortType: String,

    val bodyLocation: String,

    val startDate: Long = System.currentTimeMillis(),

    val frequency: String, // Constant, Daily, Weekly, Intermittent, Rare

    val intensity: Int, // 0 to 10

    val status: String = "Active", // Active, Resolved, Recurring

    val improvingFactors: String = "",

    val worseningFactors: String = "",

    val notes: String = "",

    val createdAt: Long = System.currentTimeMillis(),

    val updatedAt: Long = System.currentTimeMillis()
)
