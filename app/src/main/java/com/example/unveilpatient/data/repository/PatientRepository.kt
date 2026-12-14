package com.example.unveilpatient.data.repository

import com.example.unveilpatient.PatientProfile
import com.example.unveilpatient.data.local.PatientDao
import com.example.unveilpatient.data.local.PatientEntity
import org.json.JSONArray

class PatientRepository(private val patientDao: PatientDao) {

    suspend fun getPatient(): PatientEntity? {
        return patientDao.getPatient()
    }

    suspend fun savePatient(profile: PatientProfile, questionnaireJson: String) {
        val bodySystemsJson = JSONArray(profile.bodySystems).toString()
        val entity = PatientEntity(
            id = 1,
            name = profile.name,
            age = profile.age,
            gender = profile.gender,
            occupation = profile.occupation,
            location = profile.location,
            maritalStatus = profile.maritalStatus,
            registrationType = profile.registrationType,
            mainConcern = profile.mainConcern,
            bodySystemsJson = bodySystemsJson,
            questionnaireJson = questionnaireJson,
            updatedAt = System.currentTimeMillis(),
        )
        patientDao.savePatient(entity)
    }
}
