package com.example.unveilpatient.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalEntryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: JournalEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: JournalEntryEntity)

    @Delete
    suspend fun deleteEntry(entry: JournalEntryEntity)

    @Query("""
        SELECT * FROM journal_entries
        ORDER BY entryDate DESC
    """)
    fun getAllEntries(): Flow<List<JournalEntryEntity>>

    @Query("""
        SELECT * FROM journal_entries
        WHERE id = :entryId
        LIMIT 1
    """)
    suspend fun getEntryById(entryId: Long): JournalEntryEntity?

    @Query("""
        SELECT * FROM journal_entries
        WHERE includeInAiAnalysis = 1
        ORDER BY entryDate ASC
    """)
    suspend fun getEntriesForAiAnalysis(): List<JournalEntryEntity>

    @Query("""
        UPDATE journal_entries
        SET includeInAiAnalysis = :isSelected,
            updatedAt = :updatedAt
        WHERE id = :entryId
    """)
    suspend fun updateAiSelection(
        entryId: Long,
        isSelected: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAllEntries()
}