package com.example.data

import kotlinx.coroutines.flow.Flow

class ActivityRepository(private val activityDao: ActivityDao) {

    val allLogs: Flow<List<UserActivityLog>> = activityDao.getAllLogs()

    suspend fun logActivity(
        url: String,
        title: String,
        actionType: String,
        isSynced: Boolean = true,
        details: String = ""
    ) {
        val log = UserActivityLog(
            url = url,
            title = title,
            actionType = actionType,
            isSynced = isSynced,
            details = details
        )
        activityDao.insertLog(log)
    }

    suspend fun getUnsyncedLogs(): List<UserActivityLog> {
        return activityDao.getUnsyncedLogs()
    }

    suspend fun syncPendingActivities(): Int {
        val unsynced = activityDao.getUnsyncedLogs()
        if (unsynced.isNotEmpty()) {
            activityDao.markAllAsSynced()
        }
        return unsynced.size
    }

    suspend fun clearLogs() {
        activityDao.clearAllLogs()
    }

    suspend fun saveLastUrl(url: String) {
        activityDao.saveState(AppStateEntity("LAST_VISITED_URL", url))
    }

    suspend fun getLastUrl(): String? {
        return activityDao.getState("LAST_VISITED_URL")?.value
    }
}
