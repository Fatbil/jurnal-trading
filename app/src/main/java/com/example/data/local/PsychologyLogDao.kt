package com.example.data.local

import androidx.room.*
import com.example.data.model.PsychologyLog
import kotlinx.coroutines.flow.Flow

@Dao
interface PsychologyLogDao {
    @Query("SELECT * FROM psychology_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<PsychologyLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: PsychologyLog): Long

    @Delete
    suspend fun deleteLog(log: PsychologyLog)

    @Query("DELETE FROM psychology_logs")
    suspend fun deleteAllLogs()
}
