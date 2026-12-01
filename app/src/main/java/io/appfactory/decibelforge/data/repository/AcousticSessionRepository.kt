package io.appfactory.decibelforge.data.repository

import io.appfactory.decibelforge.data.local.StarterAcousticData
import io.appfactory.decibelforge.data.local.db.AcousticSessionDao
import io.appfactory.decibelforge.data.local.db.toDomain
import io.appfactory.decibelforge.data.local.db.toEntity
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.IncidentMarker
import io.appfactory.decibelforge.domain.model.ProFeatureGate
import io.appfactory.decibelforge.domain.model.SessionSample
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.EntitlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProFeatureRequiredException(val feature: ProFeatureGate) :
    IllegalStateException("${feature.title} requires DecibelForge Pro.")

interface AcousticSessionRepository {
    fun observeSessions(): Flow<List<AcousticSession>>

    fun observeSessionDetail(sessionId: String): Flow<AcousticSessionDetail?>

    suspend fun getSessionDetail(sessionId: String): AcousticSessionDetail?

    suspend fun getLatestSession(): AcousticSession?

    suspend fun ensureSeeded()

    suspend fun saveSessionWithDetails(
        session: AcousticSession,
        samples: List<SessionSample>,
        incidents: List<IncidentMarker>,
    ): Result<Unit>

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

    override suspend fun deleteSession(sessionId: String) {
        dao.deleteSessionById(sessionId)
    }
}
