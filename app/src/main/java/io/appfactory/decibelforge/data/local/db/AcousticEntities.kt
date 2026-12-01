package io.appfactory.decibelforge.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.IncidentMarker
import io.appfactory.decibelforge.domain.model.SessionSample
import io.appfactory.decibelforge.domain.model.TimeWeighting

@Entity(tableName = "acoustic_sessions")
data class AcousticSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val locationLabel: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val durationSeconds: Int,
    val weighting: FrequencyWeighting,
    val timeWeighting: TimeWeighting,
    val calibrationOffsetDb: Float,
    val leqDb: Float,
    val lMaxDb: Float,
    val lMinDb: Float,
    val l90Db: Float,
    val peakFrequencyHz: Float,
    val thresholdDb: Float,
    val exceedanceCount: Int,
    val notes: String,
    val isStarterSample: Boolean,
)

@Entity(
    tableName = "session_samples",
    foreignKeys = [
        ForeignKey(
            entity = AcousticSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"])],
)
data class SessionSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val offsetSeconds: Int,
    val instantDb: Float,
    val leqSoFarDb: Float,
    val peakBandHz: Float,
    val isExceedance: Boolean,
)

@Entity(
    tableName = "incident_markers",
    foreignKeys = [
        ForeignKey(
            entity = AcousticSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"])],
)
data class IncidentMarkerEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val timestampEpochMs: Long,
    val offsetSeconds: Int,
    val peakDb: Float,
    val thresholdDb: Float,
    val durationMs: Int,
    val dominantFrequencyHz: Float,
    val label: String,
)

data class AcousticSessionWithDetails(
    @Embedded val session: AcousticSessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId",
    )
    val samples: List<SessionSampleEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId",
    )
    val incidents: List<IncidentMarkerEntity>,
)

class AcousticConverters {
    @TypeConverter
    fun fromWeighting(value: FrequencyWeighting): String = value.name

    @TypeConverter
    fun toWeighting(value: String): FrequencyWeighting =
        runCatching { FrequencyWeighting.valueOf(value) }.getOrDefault(FrequencyWeighting.A)

    @TypeConverter
    fun fromTimeWeighting(value: TimeWeighting): String = value.name

    @TypeConverter
    fun toTimeWeighting(value: String): TimeWeighting =
        runCatching { TimeWeighting.valueOf(value) }.getOrDefault(TimeWeighting.FAST)
}

fun AcousticSessionEntity.toDomain(): AcousticSession = AcousticSession(
    id = id,
    title = title,
    locationLabel = locationLabel,
    startedAtEpochMs = startedAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    durationSeconds = durationSeconds,
    weighting = weighting,
    timeWeighting = timeWeighting,
    calibrationOffsetDb = calibrationOffsetDb,
    leqDb = leqDb,
    lMaxDb = lMaxDb,
    lMinDb = lMinDb,
    l90Db = l90Db,
    peakFrequencyHz = peakFrequencyHz,
    thresholdDb = thresholdDb,
    exceedanceCount = exceedanceCount,
    notes = notes,
    isStarterSample = isStarterSample,
)

fun AcousticSession.toEntity(): AcousticSessionEntity = AcousticSessionEntity(
    id = id,
    title = title,
    locationLabel = locationLabel,
    startedAtEpochMs = startedAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    durationSeconds = durationSeconds,
    weighting = weighting,
    timeWeighting = timeWeighting,
    calibrationOffsetDb = calibrationOffsetDb,
    leqDb = leqDb,
    lMaxDb = lMaxDb,
    lMinDb = lMinDb,
    l90Db = l90Db,
    peakFrequencyHz = peakFrequencyHz,
    thresholdDb = thresholdDb,
    exceedanceCount = exceedanceCount,
    notes = notes,
    isStarterSample = isStarterSample,
)

fun SessionSampleEntity.toDomain(): SessionSample = SessionSample(
    id = id,
    sessionId = sessionId,
    offsetSeconds = offsetSeconds,
    instantDb = instantDb,
    leqSoFarDb = leqSoFarDb,
    peakBandHz = peakBandHz,
    isExceedance = isExceedance,
)

fun SessionSample.toEntity(): SessionSampleEntity = SessionSampleEntity(
    id = id,
    sessionId = sessionId,
    offsetSeconds = offsetSeconds,
    instantDb = instantDb,
    leqSoFarDb = leqSoFarDb,
    peakBandHz = peakBandHz,
    isExceedance = isExceedance,
)

fun IncidentMarkerEntity.toDomain(): IncidentMarker = IncidentMarker(
    id = id,
    sessionId = sessionId,
    timestampEpochMs = timestampEpochMs,
    offsetSeconds = offsetSeconds,
    peakDb = peakDb,
    thresholdDb = thresholdDb,
    durationMs = durationMs,
    dominantFrequencyHz = dominantFrequencyHz,
    label = label,
)

fun IncidentMarker.toEntity(): IncidentMarkerEntity = IncidentMarkerEntity(
    id = id,
    sessionId = sessionId,
    timestampEpochMs = timestampEpochMs,
    offsetSeconds = offsetSeconds,
    peakDb = peakDb,
    thresholdDb = thresholdDb,
    durationMs = durationMs,
    dominantFrequencyHz = dominantFrequencyHz,
    label = label,
)

fun AcousticSessionWithDetails.toDomain(): AcousticSessionDetail = AcousticSessionDetail(
    session = session.toDomain(),
    samples = samples.sortedBy { it.offsetSeconds }.map { it.toDomain() },
    incidents = incidents.sortedBy { it.offsetSeconds }.map { it.toDomain() },
)
