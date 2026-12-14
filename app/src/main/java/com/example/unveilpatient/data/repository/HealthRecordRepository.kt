package com.example.unveilpatient.data.repository

import com.example.unveilpatient.data.local.HealthRecordDao
import com.example.unveilpatient.data.local.HealthRecordEntity
import kotlinx.coroutines.flow.Flow

class HealthRecordRepository(
    private val healthRecordDao: HealthRecordDao
) {

    fun getAllRecords(): Flow<List<HealthRecordEntity>> {
        return healthRecordDao.getAllRecords()
    }

    suspend fun getRecordById(id: Long): HealthRecordEntity? {
        return healthRecordDao.getRecordById(id)
    }

    suspend fun addRecord(record: HealthRecordEntity): Long {
        return healthRecordDao.insertRecord(record)
    }

    suspend fun updateRecord(record: HealthRecordEntity) {
        healthRecordDao.updateRecord(
            record.copy(updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteRecord(record: HealthRecordEntity) {
        healthRecordDao.deleteRecord(record)
    }

    suspend fun updateAiPermission(recordId: Long, allowed: Boolean) {
        healthRecordDao.updateAiSelection(recordId, allowed)
    }

    suspend fun getRecordsForAiAnalysis(): List<HealthRecordEntity> {
        return healthRecordDao.getRecordsForAiAnalysis()
    }
}
