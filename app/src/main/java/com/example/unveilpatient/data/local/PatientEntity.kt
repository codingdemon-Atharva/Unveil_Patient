package com.example.unveilpatient.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One local patient profile per installation for the current single-patient MVP. */
@Entity(tableName = "patient_profile")
data class PatientEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val age: Int,
    val gender: String,
    val occupation: String,
    val location: String,
    val maritalStatus: String,
    val registrationType: String,
    val mainConcern: String,
    val bodySystemsJson: String,
    /** Complete questionnaire answers, stored as JSON so no submitted fields are discarded. */
    val questionnaireJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

fun PatientEntity.toPatientProfile(): com.example.unveilpatient.PatientProfile =
    com.example.unveilpatient.PatientProfile(
        name = name,
        age = age,
        gender = gender,
        occupation = occupation,
        location = location,
        maritalStatus = maritalStatus,
        registrationType = registrationType,
        mainConcern = mainConcern,
        bodySystems = org.json.JSONArray(bodySystemsJson).let { array ->
            List(array.length()) { index -> array.optString(index) }
        }
    )
