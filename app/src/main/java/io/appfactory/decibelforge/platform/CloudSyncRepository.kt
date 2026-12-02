package io.appfactory.decibelforge.platform

import kotlinx.coroutines.flow.StateFlow

enum class SyncStatus {
    IDLE,
    SYNCING,
    SYNCED,
    PREVIEW,
    OFFLINE_ONLY,
    ERROR,
}

data class CloudSyncState(
    val status: SyncStatus = SyncStatus.IDLE,
    val lastSyncedEpochMs: Long? = null,
    val syncedSessionCount: Int = 0,
    val statusMessage: String? = null,
)

/**
 * Flavor-isolated Cloud Sync contract.
 * `play` syncs snapshots & preferences to the app's Named Firestore Database (`decibel-forge`).
 * `foss` stays 100% offline with zero network calls or Firebase dependencies.
 */
interface CloudSyncRepository {
    val syncState: StateFlow<CloudSyncState>

    suspend fun syncNow(account: AccountState.SignedIn): Result<CloudSyncState>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>

    suspend fun resetLocalSyncMetadata()
}
