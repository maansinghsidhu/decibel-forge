package io.appfactory.decibelforge.platform

import android.content.Context
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.repository.AcousticSessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-network FOSS CloudSyncRepository implementation.
 */
class PlatformCloudSyncRepository(
    @Suppress("UNUSED_PARAMETER") context: Context,
    @Suppress("UNUSED_PARAMETER") sessionRepository: AcousticSessionRepository,
    @Suppress("UNUSED_PARAMETER") preferencesRepository: UserPreferencesRepository,
) : CloudSyncRepository {
    private val _syncState =
        MutableStateFlow(
            CloudSyncState(
                status = SyncStatus.OFFLINE_ONLY,
                statusMessage = "Offline-only FOSS build (use Local JSON Backup below)",
            ),
        )
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override suspend fun syncNow(account: AccountState.SignedIn): Result<CloudSyncState> =
        Result.failure(UnsupportedOperationException("Cloud sync is unavailable in the offline FOSS build."))

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)

    override suspend fun resetLocalSyncMetadata() {
        _syncState.value =
            CloudSyncState(
                status = SyncStatus.OFFLINE_ONLY,
                statusMessage = "Offline-only FOSS build (use Local JSON Backup below)",
            )
    }
}
