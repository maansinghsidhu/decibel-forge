package io.appfactory.decibelforge.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AcousticSessionDao {
    @Query("SELECT * FROM acoustic_sessions ORDER BY startedAtEpochMs DESC")
    fun observeAllSessions(): Flow<List<AcousticSessionEntity>>

    @Transaction
    @Query("SELECT * FROM acoustic_sessions WHERE id = :sessionId")
    fun observeSessionWithDetails(sessionId: String): Flow<AcousticSessionWithDetails?>

    @Transaction
    @Query("SELECT * FROM acoustic_sessions WHERE id = :sessionId")
    suspend fun getSessionWithDetails(sessionId: String): AcousticSessionWithDetails?

    @Query("SELECT * FROM acoustic_sessions ORDER BY startedAtEpochMs DESC LIMIT 1")
    suspend fun getLatestSession(): AcousticSessionEntity?

    @Query("SELECT COUNT(*) FROM acoustic_sessions")
    suspend fun countSessions(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: AcousticSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSamples(samples: List<SessionSampleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncidents(incidents: List<IncidentMarkerEntity>)

    @Transaction
    suspend fun insertSessionGraph(
        session: AcousticSessionEntity,
        samples: List<SessionSampleEntity>,
        incidents: List<IncidentMarkerEntity>,
    ) {
        insertSession(session)
        if (samples.isNotEmpty()) insertSamples(samples)
        if (incidents.isNotEmpty()) insertIncidents(incidents)
    }

    @Query("DELETE FROM acoustic_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: String)
}
