package com.example.unveilpatient.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthRecordDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: HealthRecordEntity): Long

    @Update
    suspend fun updateRecord(record: HealthRecordEntity)

    @Delete
    suspend fun deleteRecord(record: HealthRecordEntity)

    @Query("""
        SELECT * FROM health_records
        ORDER BY recordDate DESC
    """)
    fun getAllRecords(): Flow<List<HealthRecordEntity>>

    @Query("""
        SELECT * FROM health_records
        WHERE id = :recordId
        LIMIT 1
    """)
    suspend fun getRecordById(recordId: Long): HealthRecordEntity?

    @Query("""
        SELECT * FROM health_records
        WHERE includeInAiAnalysis = 1
        ORDER BY recordDate ASC
    """)
    suspend fun getRecordsForAiAnalysis(): List<HealthRecordEntity>

    @Query("""
        UPDATE health_records
        SET includeInAiAnalysis = :isSelected,
            updatedAt = :updatedAt
        WHERE id = :recordId
    """)
    suspend fun updateAiSelection(
        recordId: Long,
        isSelected: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM health_records")
    suspend fun deleteAllRecords()
}
