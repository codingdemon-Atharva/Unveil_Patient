package com.example.unveilpatient.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsentBlackBoxDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun appendRecord(entry: ConsentBlackBoxEntity): Long

    @Query("SELECT * FROM consent_black_box ORDER BY id ASC")
    suspend fun getChainAscending(): List<ConsentBlackBoxEntity>

    @Query("SELECT * FROM consent_black_box ORDER BY id DESC")
    fun observeAllDescending(): Flow<List<ConsentBlackBoxEntity>>

    @Query("SELECT * FROM consent_black_box ORDER BY id DESC LIMIT 1")
    suspend fun getLatestRecord(): ConsentBlackBoxEntity?
}
