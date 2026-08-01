package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {

    @Query("SELECT * FROM user_activity_logs ORDER BY timestamp DESC LIMIT 100")
    fun getAllLogs(): Flow<List<UserActivityLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: UserActivityLog): Long

    @Query("SELECT * FROM user_activity_logs WHERE isSynced = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedLogs(): List<UserActivityLog>

    @Query("UPDATE user_activity_logs SET isSynced = 1 WHERE isSynced = 0")
    suspend fun markAllAsSynced()

    @Query("DELETE FROM user_activity_logs")
    suspend fun clearAllLogs()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveState(state: AppStateEntity)

    @Query("SELECT * FROM app_state WHERE `key` = :key")
    suspend fun getState(key: String): AppStateEntity?
}
