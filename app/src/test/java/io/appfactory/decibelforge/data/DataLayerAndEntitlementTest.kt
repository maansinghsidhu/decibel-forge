package io.appfactory.decibelforge.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.local.db.DecibelForgeDatabase
import io.appfactory.decibelforge.data.repository.ProFeatureRequiredException
import io.appfactory.decibelforge.data.repository.RoomAcousticSessionRepository
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.SimulationProfile
import io.appfactory.decibelforge.domain.model.TimeWeighting
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.EntitlementSource
import io.appfactory.decibelforge.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DataLayerAndEntitlementTest {
    private lateinit var database: DecibelForgeDatabase
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    DecibelForgeDatabase::class.java,
                ).allowMainThreadQueries()
                .build()
        tempDir = Files.createTempDirectory("decibel_forge_test").toFile()
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `entitlement repository toggles free and pro preview and persists`() = runTest {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val dsFile = File(tempDir, "entitlements.preferences_pb")
        val ds1 = PreferenceDataStoreFactory.create(scope = dsScope) { dsFile }
        val repo1 = LocalPreviewEntitlementRepository(dataStore = ds1, scope = dsScope)

        assertEquals(AppTier.FREE, repo1.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, repo1.source.value)
        assertFalse(repo1.isBillingLive)

        repo1.setPreviewTier(AppTier.PRO)
        assertEquals(AppTier.PRO, repo1.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo1.source.value)

        // Fresh instance on a new DataStore pointing to the same file verifies persistence
        val reloadFile =
            File(tempDir, "entitlements_reload.preferences_pb").apply {
                dsFile.copyTo(this, overwrite = true)
            }
        val ds2 = PreferenceDataStoreFactory.create(scope = dsScope) { reloadFile }
        val repo2 = LocalPreviewEntitlementRepository(dataStore = ds2, scope = dsScope)
        repo2.refreshEntitlements()
        assertEquals(AppTier.PRO, repo2.tier.value)
    }

    @Test
    fun `user preferences repository clamps calibration offset and persists settings`() = runTest {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val ds = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "prefs.preferences_pb") }
        val prefsRepo = UserPreferencesRepository(dataStore = ds)

        prefsRepo.setWeighting(FrequencyWeighting.C)
        prefsRepo.setCalibrationOffsetDb(24.0f) // must clamp to +15.0f
        prefsRepo.setThresholdAlertDb(92.5f)
        prefsRepo.setSimulationProfile(SimulationProfile.TRAFFIC_STREET)

        val current = prefsRepo.preferences.first()
        assertEquals(FrequencyWeighting.C, current.weighting)
        assertEquals(15.0f, current.calibrationOffsetDb, 0.001f)
        assertEquals(92.5f, current.thresholdAlertDb, 0.001f)
        assertEquals(SimulationProfile.TRAFFIC_STREET, current.simulationProfile)
    }

    @Test
    fun `session repository seeds starter data and enforces pro gate on new logs`() = runTest {
        val dsScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val ds = PreferenceDataStoreFactory.create(scope = dsScope) { File(tempDir, "ent_gate.preferences_pb") }
        val entitlements = LocalPreviewEntitlementRepository(dataStore = ds, scope = dsScope)
        val repo = RoomAcousticSessionRepository(database.acousticSessionDao(), entitlements)

        repo.ensureSeeded()
        repo.ensureSeeded() // idempotent
        val initialSessions = repo.observeSessions().first()
        assertEquals(3, initialSessions.size)
        assertTrue(initialSessions.all { it.isStarterSample })

        val newSession =
            AcousticSession(
                id = "custom-1",
                title = "Workshop Test",
                locationLabel = "Bench 2",
                startedAtEpochMs = 1000L,
                endedAtEpochMs = 5000L,
                durationSeconds = 4,
                weighting = FrequencyWeighting.A,
                timeWeighting = TimeWeighting.FAST,
                calibrationOffsetDb = 0f,
                leqDb = 74.2f,
                lMaxDb = 86.1f,
                lMinDb = 58.0f,
                l90Db = 61.5f,
                peakFrequencyHz = 500f,
                thresholdDb = 85f,
                exceedanceCount = 1,
                notes = "",
                isStarterSample = false,
            )

        // FREE tier blocks creating custom logged sessions
        val freeAttempt = repo.saveSessionWithDetails(newSession, emptyList(), emptyList())
        assertTrue(freeAttempt.isFailure)
        assertTrue(freeAttempt.exceptionOrNull() is ProFeatureRequiredException)

        // Unlock PRO preview -> succeeds
        entitlements.setPreviewTier(AppTier.PRO)
        val proAttempt = repo.saveSessionWithDetails(newSession, emptyList(), emptyList())
        assertTrue(proAttempt.isSuccess)
        assertEquals(4, repo.observeSessions().first().size)

        repo.deleteSession("custom-1")
        assertEquals(3, repo.observeSessions().first().size)
    }
}
