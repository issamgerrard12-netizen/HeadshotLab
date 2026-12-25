package com.headshotlab.app.data.local

import kotlinx.coroutines.flow.Flow

/**
 * مستودع البيانات المحلي الموحد (Offline-only Repository).
 */
class HeadshotLabRepository(
    private val database: HeadshotLabDatabase,
    val preferences: AppPreferences
) {
    private val sessionDao = database.trainingSessionDao()
    private val profileDao = database.sensitivityProfileDao()

    fun observeAllSessions(): Flow<List<TrainingSessionEntity>> =
        sessionDao.observeAllSessions()

    suspend fun saveSession(session: TrainingSessionEntity): Long =
        sessionDao.insertSession(session)

    suspend fun clearAllSessions() =
        sessionDao.clearAllSessions()

    fun observeAllProfiles(): Flow<List<SensitivityProfileEntity>> =
        profileDao.observeAllProfiles()

    suspend fun saveProfile(profile: SensitivityProfileEntity): Long =
        profileDao.insertProfile(profile)

    suspend fun deleteProfile(profile: SensitivityProfileEntity) =
        profileDao.deleteProfile(profile)
}
