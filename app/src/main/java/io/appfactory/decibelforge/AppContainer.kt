package io.appfactory.decibelforge

import android.content.Context
import io.appfactory.decibelforge.data.audio.AndroidAudioRecordSource
import io.appfactory.decibelforge.data.audio.AudioCaptureSource
import io.appfactory.decibelforge.data.audio.LiveAcousticMonitor
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.local.db.DecibelForgeDatabase
import io.appfactory.decibelforge.data.repository.AcousticSessionRepository
import io.appfactory.decibelforge.data.repository.RoomAcousticSessionRepository
import io.appfactory.decibelforge.domain.engine.AcousticMeterEngine
import io.appfactory.decibelforge.platform.AccountAuthRepository
import io.appfactory.decibelforge.platform.CloudSyncRepository
import io.appfactory.decibelforge.platform.EntitlementRepository
import io.appfactory.decibelforge.platform.InAppReviewHelper
import io.appfactory.decibelforge.platform.LocalPreviewEntitlementRepository
import io.appfactory.decibelforge.platform.PlatformAccountAuthRepository
import io.appfactory.decibelforge.platform.PlatformCloudSyncRepository
import io.appfactory.decibelforge.platform.PlatformInAppReviewHelper

/**
 * Lightweight manual dependency container keeping build times fast and flavor boundaries crisp.
 */
class AppContainer(
    context: Context,
    private val databaseOverride: DecibelForgeDatabase? = null,
    private val entitlementOverride: EntitlementRepository? = null,
    private val preferencesOverride: UserPreferencesRepository? = null,
    private val accountAuthOverride: AccountAuthRepository? = null,
    private val cloudSyncOverride: CloudSyncRepository? = null,
) {
    private val appContext = context.applicationContext

    val database: DecibelForgeDatabase by lazy {
        databaseOverride ?: DecibelForgeDatabase.create(appContext)
    }

    val entitlementRepository: EntitlementRepository by lazy {
        entitlementOverride ?: LocalPreviewEntitlementRepository(appContext)
    }

    val userPreferencesRepository: UserPreferencesRepository by lazy {
        preferencesOverride ?: UserPreferencesRepository(appContext)
    }

    val sessionRepository: AcousticSessionRepository by lazy {
        RoomAcousticSessionRepository(
            dao = database.acousticSessionDao(),
            entitlementRepository = entitlementRepository,
        )
    }

    val audioCaptureSource: AudioCaptureSource by lazy {
        AndroidAudioRecordSource(appContext)
    }

    val liveMonitor: LiveAcousticMonitor by lazy {
        LiveAcousticMonitor(
            appContext = appContext,
            preferencesRepository = userPreferencesRepository,
            sessionRepository = sessionRepository,
            entitlementRepository = entitlementRepository,
            audioCaptureSource = audioCaptureSource,
        )
    }

    val accountAuthRepository: AccountAuthRepository by lazy {
        accountAuthOverride ?: PlatformAccountAuthRepository(appContext)
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        cloudSyncOverride ?: PlatformCloudSyncRepository(
            context = appContext,
            sessionRepository = sessionRepository,
            preferencesRepository = userPreferencesRepository,
        )
    }

    val inAppReviewHelper: InAppReviewHelper by lazy {
        PlatformInAppReviewHelper()
    }

    fun createMeterEngine(): AcousticMeterEngine = AcousticMeterEngine()
}
