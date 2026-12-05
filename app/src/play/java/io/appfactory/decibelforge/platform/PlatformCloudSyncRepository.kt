package io.appfactory.decibelforge.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.decibelforge.BuildConfig
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.repository.AcousticSessionRepository
import io.appfactory.decibelforge.domain.model.AcousticBackupBundle
import io.appfactory.decibelforge.domain.model.AcousticBackupValidator
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.BackupPreferencesSnapshot
import io.appfactory.decibelforge.domain.model.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.cloudSyncDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cloud_sync_meta",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

private const val MAX_BACKUP_PAYLOAD_BYTES = 900_000
private val syncInitExceptionHandler = CoroutineExceptionHandler { _, _ -> }

private class SyncPayloadTooLargeException(message: String) : IllegalStateException(message)

/**
 * Play-flavor Cloud Sync repository backed exclusively by the isolated Named Firestore Database
 * [BuildConfig.FIRESTORE_DATABASE_ID] (`decibel-forge`) inside project `maani-apps`.
 */
class PlatformCloudSyncRepository(
    private val context: Context,
    private val sessionRepository: AcousticSessionRepository,
    private val preferencesRepository: UserPreferencesRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + syncInitExceptionHandler),
) : CloudSyncRepository {
    private val jsonCodec =
        Json {
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

    private val lastSyncKey = longPreferencesKey("last_synced_epoch_ms")
    private val lastCountKey = intPreferencesKey("last_synced_count")
    private var syncMutatedInSession = false

    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    init {
        scope.launch(syncInitExceptionHandler) {
            val saved =
                context.cloudSyncDataStore.data
                    .catch { exception ->
                        if (exception is IOException) {
                            emit(emptyPreferences())
                        } else {
                            throw exception
                        }
                    }.first()
            val ts = saved[lastSyncKey]
            val count = saved[lastCountKey] ?: 0
            if (ts != null && !syncMutatedInSession && _syncState.value.status == SyncStatus.IDLE) {
                _syncState.value =
                    CloudSyncState(
                        status = SyncStatus.SYNCED,
                        lastSyncedEpochMs = ts,
                        syncedSessionCount = count,
                        statusMessage = "Backed up ($count sessions)",
                    )
            }
        }
    }

    private fun firestoreOrNull(): FirebaseFirestore? {
        val apps = FirebaseApp.getApps(context)
        if (apps.isEmpty()) return null
        return FirebaseFirestore.getInstance(apps.first(), BuildConfig.FIRESTORE_DATABASE_ID)
    }

    override suspend fun syncNow(account: AccountState.SignedIn): Result<CloudSyncState> {
        syncMutatedInSession = true
        _syncState.value = _syncState.value.copy(status = SyncStatus.SYNCING, statusMessage = "Syncing...")
        val db = firestoreOrNull()
        val nowMs = System.currentTimeMillis()
        val localDetails = sessionRepository.getAllSessionDetails()
        val prefs = preferencesRepository.preferences.first()

        if (db == null || account.isPreviewSession) {
            persistSyncMeta(nowMs, localDetails.size)
            val previewState =
                CloudSyncState(
                    status = SyncStatus.PREVIEW,
                    lastSyncedEpochMs = nowMs,
                    syncedSessionCount = localDetails.size,
                    statusMessage = "Local preview sync complete (${localDetails.size} sessions)",
                )
            _syncState.value = previewState
            return Result.success(previewState)
        }

        return try {
            val userDoc = db.collection("users").document(account.uid)
            val backupDocRef = userDoc.collection("backups").document("acoustic_sessions")
            val remoteJson = backupDocRef.get().await().getString("payloadJson")
            var restoredCount = 0
            if (!remoteJson.isNullOrBlank()) {
                val decoded = runCatching { jsonCodec.decodeFromString<AcousticBackupBundle>(remoteJson) }.getOrNull()
                if (decoded != null) {
                    val validSessions = AcousticBackupValidator.filterValidSessions(decoded)
                    if (validSessions.isNotEmpty()) {
                        restoredCount = sessionRepository.restoreMissingSessions(validSessions)
                    }
                }
            }

            val mergedDetails = sessionRepository.getAllSessionDetails()
            val (payloadJson, backedUpCount) = encodeBoundedBundle(nowMs, prefs, mergedDetails)
            val backupPayload =
                mapOf(
                    "updatedAtMs" to nowMs,
                    "payloadJson" to payloadJson,
                    "itemCount" to backedUpCount,
                )
            backupDocRef.set(backupPayload).await()
            userDoc.collection("preferences").document("instrument_prefs").set(prefsToMap(nowMs, prefs)).await()

            persistSyncMeta(nowMs, backedUpCount)
            val synced = buildSuccessState(nowMs, backedUpCount, mergedDetails.size, restoredCount)
            _syncState.value = synced
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SyncPayloadTooLargeException) {
            val msg = e.message ?: "Session exceeds cloud backup size limit."
            _syncState.value = _syncState.value.copy(status = SyncStatus.ERROR, statusMessage = msg)
            Result.failure(e)
        } catch (e: Throwable) {
            _syncState.value =
                _syncState.value.copy(
                    status = SyncStatus.ERROR,
                    statusMessage = "Sync failed: check connection and retry",
                )
            Result.failure(IllegalStateException("Sync failed: check connection and retry", e))
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        syncMutatedInSession = true
        val db = firestoreOrNull()
        return if (db == null) {
            resetLocalSyncMetadata()
            Result.success(Unit)
        } else {
            try {
                val userDoc = db.collection("users").document(uid)
                val backups = userDoc.collection("backups").get().await()
                backups.documents.forEach { it.reference.delete().await() }
                val prefs = userDoc.collection("preferences").get().await()
                prefs.documents.forEach { it.reference.delete().await() }
                resetLocalSyncMetadata()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Result.failure(IllegalStateException("Could not remove cloud backup data. Please retry.", e))
            }
        }
    }

    override suspend fun resetLocalSyncMetadata() {
        syncMutatedInSession = true
        context.cloudSyncDataStore.edit { it.clear() }
        _syncState.value = CloudSyncState(status = SyncStatus.IDLE, lastSyncedEpochMs = null, syncedSessionCount = 0)
    }

    private suspend fun persistSyncMeta(epochMs: Long, count: Int) {
        context.cloudSyncDataStore.edit { prefs ->
            prefs[lastSyncKey] = epochMs
            prefs[lastCountKey] = count
        }
    }

    private fun buildSuccessState(
        nowMs: Long,
        backedUpCount: Int,
        totalCount: Int,
        restoredCount: Int,
    ): CloudSyncState {
        val msg =
            when {
                backedUpCount < totalCount -> "Backed up latest $backedUpCount of $totalCount sessions"
                restoredCount > 0 -> "Synced $backedUpCount sessions ($restoredCount restored)"
                else -> "Backed up $backedUpCount sessions"
            }
        return CloudSyncState(
            status = SyncStatus.SYNCED,
            lastSyncedEpochMs = nowMs,
            syncedSessionCount = backedUpCount,
            statusMessage = msg,
        )
    }

    private fun prefsToMap(nowMs: Long, prefs: UserPreferences): Map<String, Any> = mapOf(
        "updatedAtMs" to nowMs,
        "weighting" to prefs.weighting.name,
        "timeWeighting" to prefs.timeWeighting.name,
        "calibrationOffsetDb" to prefs.calibrationOffsetDb.toDouble(),
        "thresholdAlertDb" to prefs.thresholdAlertDb.toDouble(),
        "thresholdHapticsEnabled" to prefs.thresholdHapticsEnabled,
        "peakHoldEnabled" to prefs.peakHoldEnabled,
        "dynamicColorEnabled" to prefs.dynamicColorEnabled,
        "themeMode" to prefs.themeMode.name,
    )

    private fun encodeBoundedBundle(
        nowMs: Long,
        prefs: UserPreferences,
        details: List<AcousticSessionDetail>,
    ): Pair<String, Int> {
        val sorted = details.sortedByDescending { it.session.startedAtEpochMs }
        var result: Pair<String, Int>? = null
        if (sorted.isEmpty()) {
            val emptyBundle =
                AcousticBackupBundle(
                    exportedAtEpochMs = nowMs,
                    preferences = BackupPreferencesSnapshot.from(prefs),
                    sessions = emptyList(),
                )
            result = jsonCodec.encodeToString(emptyBundle) to 0
        } else {
            var limit = sorted.size
            while (limit >= 1 && result == null) {
                val subset = sorted.take(limit)
                val candidate =
                    AcousticBackupBundle(
                        exportedAtEpochMs = nowMs,
                        preferences = BackupPreferencesSnapshot.from(prefs),
                        sessions = subset,
                    )
                val encoded = jsonCodec.encodeToString(candidate)
                if (encoded.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_PAYLOAD_BYTES) {
                    result = encoded to subset.size
                } else if (limit == 1) {
                    throw SyncPayloadTooLargeException(
                        "Session '${subset.first().session.title}' exceeds the 1 MiB cloud backup limit.",
                    )
                } else {
                    limit = maxOf(1, (limit * 3) / 4)
                }
            }
        }
        return result ?: throw SyncPayloadTooLargeException("Cloud backup payload exceeds the 1 MiB limit.")
    }
}
