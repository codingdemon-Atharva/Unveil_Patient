package com.example.unveilpatient.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PatientDao {
    @Query("SELECT * FROM patient_profile WHERE id = 1 LIMIT 1")
    suspend fun getPatient(): PatientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePatient(patient: PatientEntity)

    @Query("DELETE FROM patient_profile WHERE id = 1")
    suspend fun deletePatient()
}
