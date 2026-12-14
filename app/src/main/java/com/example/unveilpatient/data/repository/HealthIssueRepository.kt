package com.example.unveilpatient.data.repository

import com.example.unveilpatient.data.local.HealthIssueDao
import com.example.unveilpatient.data.local.HealthIssueEntity
import kotlinx.coroutines.flow.Flow

class HealthIssueRepository(
    private val healthIssueDao: HealthIssueDao
) {

    fun getAllIssues(): Flow<List<HealthIssueEntity>> {
        return healthIssueDao.getAllIssues()
    }

    suspend fun getIssueById(id: Long): HealthIssueEntity? {
        return healthIssueDao.getIssueById(id)
    }

    suspend fun addIssue(issue: HealthIssueEntity): Long {
        return healthIssueDao.insertIssue(issue)
    }

    suspend fun updateIssue(issue: HealthIssueEntity) {
        healthIssueDao.updateIssue(
            issue.copy(updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteIssue(issue: HealthIssueEntity) {
        healthIssueDao.deleteIssue(issue)
    }
}
