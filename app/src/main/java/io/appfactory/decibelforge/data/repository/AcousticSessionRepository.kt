package io.appfactory.decibelforge.data.repository

import io.appfactory.decibelforge.data.local.StarterAcousticData
import io.appfactory.decibelforge.data.local.db.AcousticSessionDao
import io.appfactory.decibelforge.data.local.db.toDomain
import io.appfactory.decibelforge.data.local.db.toEntity
import io.appfactory.decibelforge.domain.model.AcousticBackupValidator
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.IncidentMarker
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.domain.model.SessionSample
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.EntitlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ProFeatureRequiredException(val feature: ProFeatureGate) :
    IllegalStateException("${feature.title} requires DecibelForge Pro.")

interface AcousticSessionRepository {
    fun observeSessions(): Flow<List<AcousticSession>>

    fun observeSessionDetail(sessionId: String): Flow<AcousticSessionDetail?>

    suspend fun getSessionDetail(sessionId: String): AcousticSessionDetail?

    suspend fun getAllSessionDetails(): List<AcousticSessionDetail>

    suspend fun getLatestSession(): AcousticSession?

    suspend fun ensureSeeded()

    suspend fun saveSessionWithDetails(
        session: AcousticSession,
        samples: List<SessionSample>,
        incidents: List<IncidentMarker>,
    ): Result<Unit>

    suspend fun restoreMissingSessions(details: List<AcousticSessionDetail>): Int

    suspend fun deleteSession(sessionId: String)
}

class RoomAcousticSessionRepository(
    private val dao: AcousticSessionDao,
    private val entitlementRepository: EntitlementRepository,
) : AcousticSessionRepository {
    override fun observeSessions(): Flow<List<AcousticSession>> =
        dao.observeAllSessions().map { entities -> entities.map { it.toDomain() } }

    override fun observeSessionDetail(sessionId: String): Flow<AcousticSessionDetail?> =
        dao.observeSessionWithDetails(sessionId).map { it?.toDomain() }

    override suspend fun getSessionDetail(sessionId: String): AcousticSessionDetail? =
        dao.getSessionWithDetails(sessionId)?.toDomain()

    override suspend fun getAllSessionDetails(): List<AcousticSessionDetail> {
        val sessions = dao.observeAllSessions().first()
        return sessions.mapNotNull { entity -> dao.getSessionWithDetails(entity.id)?.toDomain() }
    }

    override suspend fun getLatestSession(): AcousticSession? = dao.getLatestSession()?.toDomain()

    override suspend fun ensureSeeded() {
        if (dao.countSessions() == 0) {
            StarterAcousticData.buildStarterDetails().forEach { detail ->
                dao.insertSessionGraph(
                    session = detail.session.toEntity(),
                    samples = detail.samples.map { it.toEntity() },
                    incidents = detail.incidents.map { it.toEntity() },
                )
            }
        }
    }

    override suspend fun saveSessionWithDetails(
        session: AcousticSession,
        samples: List<SessionSample>,
        incidents: List<IncidentMarker>,
    ): Result<Unit> {
        if (entitlementRepository.tier.value != AppTier.PRO) {
            return Result.failure(ProFeatureRequiredException(ProFeatureGate.SESSION_LOGGING))
        }
        dao.insertSessionGraph(
            session = session.toEntity(),
            samples = samples.map { it.copy(sessionId = session.id).toEntity() },
            incidents = incidents.map { it.copy(sessionId = session.id).toEntity() },
        )
        return Result.success(Unit)
    }

    override suspend fun restoreMissingSessions(details: List<AcousticSessionDetail>): Int {
        val existingIds = dao.observeAllSessions().first().mapTo(HashSet()) { it.id }
        var restoredCount = 0
        details.forEach { detail ->
            val sessionId = detail.session.id.trim()
            if (sessionId.isNotBlank() &&
                sessionId !in existingIds &&
                AcousticBackupValidator.isValidSessionDetail(detail)
            ) {
                val normalizedSession = detail.session.copy(id = sessionId)
                dao.insertSessionGraph(
                    session = normalizedSession.toEntity(),
                    samples = detail.samples.map { it.copy(id = 0L, sessionId = sessionId).toEntity() },
                    incidents = detail.incidents.map { it.copy(sessionId = sessionId).toEntity() },
                )
                existingIds.add(sessionId)
                restoredCount++
            }
        }
        return restoredCount
    }

    override suspend fun deleteSession(sessionId: String) {
        dao.deleteSessionById(sessionId)
    }
}
