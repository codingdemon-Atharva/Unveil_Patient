package com.example.unveilpatient.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthIssueDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssue(issue: HealthIssueEntity): Long

    @Update
    suspend fun updateIssue(issue: HealthIssueEntity)

    @Delete
    suspend fun deleteIssue(issue: HealthIssueEntity)

    @Query("""
        SELECT * FROM health_issues
        ORDER BY startDate DESC
    """)
    fun getAllIssues(): Flow<List<HealthIssueEntity>>

    @Query("""
        SELECT * FROM health_issues
        WHERE id = :issueId
        LIMIT 1
    """)
    suspend fun getIssueById(issueId: Long): HealthIssueEntity?

    @Query("DELETE FROM health_issues")
    suspend fun deleteAllIssues()
}
