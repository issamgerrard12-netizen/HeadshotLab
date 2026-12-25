package com.headshotlab.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrainingSessionDao {
    @Query("SELECT * FROM training_sessions ORDER BY timestampMillis DESC")
    fun observeAllSessions(): Flow<List<TrainingSessionEntity>>

    @Query("SELECT * FROM training_sessions WHERE mode = :mode ORDER BY timestampMillis DESC")
    fun observeSessionsByMode(mode: String): Flow<List<TrainingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: TrainingSessionEntity): Long

    @Query("DELETE FROM training_sessions")
    suspend fun clearAllSessions()
}

@Dao
interface SensitivityProfileDao {
    @Query("SELECT * FROM sensitivity_profiles ORDER BY createdAtMillis DESC")
    fun observeAllProfiles(): Flow<List<SensitivityProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: SensitivityProfileEntity): Long

    @Delete
    suspend fun deleteProfile(profile: SensitivityProfileEntity)
}
