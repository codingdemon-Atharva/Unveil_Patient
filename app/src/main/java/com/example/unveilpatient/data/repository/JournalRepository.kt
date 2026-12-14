package com.example.unveilpatient.data.repository

import com.example.unveilpatient.data.local.JournalEntryDao
import com.example.unveilpatient.data.local.JournalEntryEntity
import kotlinx.coroutines.flow.Flow

class JournalRepository(
    private val journalDao: JournalEntryDao
) {

    fun getAllEntries(): Flow<List<JournalEntryEntity>> {
        return journalDao.getAllEntries()
    }

    suspend fun getEntryById(id: Long): JournalEntryEntity? {
        return journalDao.getEntryById(id)
    }

    suspend fun addEntry(entry: JournalEntryEntity): Long {
        return journalDao.insertEntry(entry)
    }

    suspend fun updateEntry(entry: JournalEntryEntity) {
        journalDao.updateEntry(
            entry.copy(updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteEntry(entry: JournalEntryEntity) {
        journalDao.deleteEntry(entry)
    }

    suspend fun updateAiPermission(
        entryId: Long,
        allowed: Boolean
    ) {
        journalDao.updateAiSelection(
            entryId = entryId,
            isSelected = allowed
        )
    }

    suspend fun getEntriesForAiAnalysis(): List<JournalEntryEntity> {
        return journalDao.getEntriesForAiAnalysis()
    }
}