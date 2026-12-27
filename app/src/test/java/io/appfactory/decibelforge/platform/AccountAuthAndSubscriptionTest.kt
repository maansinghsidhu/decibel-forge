package io.appfactory.decibelforge.platform

import android.app.Activity
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.local.db.DecibelForgeDatabase
import io.appfactory.decibelforge.data.repository.RoomAcousticSessionRepository
import io.appfactory.decibelforge.domain.engine.AcousticReportExporter
import io.appfactory.decibelforge.domain.engine.SafeExposureCalculator
import io.appfactory.decibelforge.domain.model.AcousticSession
import io.appfactory.decibelforge.domain.model.AcousticSessionDetail
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.TimeWeighting
import io.appfactory.decibelforge.ui.screens.auth.AuthMode
import io.appfactory.decibelforge.ui.screens.auth.AuthViewModel
import io.appfactory.decibelforge.ui.screens.settings.SettingsViewModel
import io.appfactory.decibelforge.ui.screens.subscription.SubscriptionPlanOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class AccountAuthAndSubscriptionTest {
    private val mainDispatcher = StandardTestDispatcher()
    private lateinit var tempDir: File
    private lateinit var database: DecibelForgeDatabase
    private lateinit var testScope: TestScope
    private lateinit var context: Context

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        context = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("decibel_auth_vm_test").toFile()
        testScope = TestScope(mainDispatcher)
        database =
            Room
                .inMemoryDatabaseBuilder(context, DecibelForgeDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() {
        database.close()
        testScope.cancel()
        tempDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    @Test
    fun `authViewModel validates email and password and handles sign-up and reset`() = runTest(mainDispatcher) {
        val fakeAuth = TestAccountAuthRepo()
        val vm = AuthViewModel(fakeAuth)

        vm.updateEmail("not-an-email")
        vm.updatePassword("123")
        vm.submitEmailAuth()
        assertNotNull(vm.uiState.value.emailError)
        assertNotNull(vm.uiState.value.passwordError)
        assertFalse(vm.uiState.value.authCompleted)

        vm.setMode(AuthMode.CREATE_ACCOUNT)
        vm.updateDisplayName("Alex Studio")
        vm.updateEmail("alex@studio.io")
        vm.updatePassword("strongpass")
        vm.submitEmailAuth()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.authCompleted)
        val signedIn = fakeAuth.accountState.value as AccountState.SignedIn
        assertEquals("Alex Studio", signedIn.displayName)
        assertEquals("alex@studio.io", signedIn.email)

        vm.sendPasswordReset("alex@studio.io")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.infoMessage?.contains("alex@studio.io") == true)
    }

    @Test
    fun `deleteAccount requires reauth BEFORE wiping cloud data and handles cloud delete failure`() =
        runTest(mainDispatcher) {
            val fakeAuth = TestAccountAuthRepo(initialSignedIn = true, requireRecentLogin = true)
            val fakeSync = TestCloudSyncRepo()
            val vm = createSettingsViewModel(fakeAuth, fakeSync)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            // Attempt 1: recent login stale -> MUST NOT wipe cloud data
            vm.deleteAccount()
            advanceUntilIdle()
            assertEquals(AuthProviderType.EMAIL_PASSWORD, vm.uiState.value.reauthRequiredProvider)
            assertEquals(0, fakeSync.deleteCloudCalls)
            assertTrue(fakeAuth.accountState.value is AccountState.SignedIn)

            // Wrong password re-auth keeps dialog open with error and does not wipe cloud data
            fakeAuth.failNextReauth = true
            vm.reauthenticateAndDelete(password = "wrong")
            advanceUntilIdle()
            assertNotNull(vm.uiState.value.reauthErrorMessage)
            assertEquals(0, fakeSync.deleteCloudCalls)

            // Cloud deletion failure aborts Firebase Auth deletion
            fakeAuth.failNextReauth = false
            fakeSync.failDeleteCloud = true
            vm.reauthenticateAndDelete(password = "correct-pass")
            advanceUntilIdle()
            assertEquals(1, fakeSync.deleteCloudCalls)
            assertTrue(fakeAuth.accountState.value is AccountState.SignedIn)

            // Succeeds cleanly once cloud delete succeeds
            fakeSync.failDeleteCloud = false
            vm.deleteAccount()
            advanceUntilIdle()
            assertEquals(AccountState.SignedOut, fakeAuth.accountState.value)
            assertNull(vm.uiState.value.reauthRequiredProvider)
            assertTrue(vm.uiState.value.statusMessage?.contains("permanently deleted") == true)
        }

    @Test
    fun `logout clears auth and sync state while subscription preview and restore work`() = runTest(mainDispatcher) {
        val fakeAuth = TestAccountAuthRepo(initialSignedIn = true)
        val fakeSync = TestCloudSyncRepo()
        val vm = createSettingsViewModel(fakeAuth, fakeSync)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect {}
        }

        vm.setProTier(enabled = true, planTitle = SubscriptionPlanOption.YEARLY.title)
        advanceUntilIdle()
        assertEquals(AppTier.PRO, vm.uiState.value.tier)

        vm.restorePurchases()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.subscriptionMessage?.contains("restored") == true)

        vm.signOut()
        advanceUntilIdle()
        assertEquals(AccountState.SignedOut, fakeAuth.accountState.value)
        assertTrue(fakeSync.resetCalls > 0)
    }

    @Test
    fun `billing plan ids csv formula escaping and nan exposure guards hold`() {
        assertEquals(
            SubscriptionPlanOption.MONTHLY,
            SubscriptionPlanOption.fromProductId("decibelforge_pro_monthly"),
        )
        assertEquals(
            SubscriptionPlanOption.YEARLY,
            SubscriptionPlanOption.fromProductId("decibelforge_pro_yearly"),
        )
        assertEquals(
            SubscriptionPlanOption.LIFETIME,
            SubscriptionPlanOption.fromProductId("decibelforge_pro_lifetime"),
        )

        val assessment = SafeExposureCalculator.assess(Float.NaN)
        assertTrue(assessment.currentDbA.isFinite())
        assertEquals(0f, assessment.currentDbA, 0.01f)

        val detail =
            AcousticSessionDetail(
                session =
                AcousticSession(
                    id = "s-sec",
                    title = "=CMD(\"calc\")",
                    locationLabel = "Lab \"A\"",
                    startedAtEpochMs = 1_700_000_000_000L,
                    endedAtEpochMs = 1_700_000_005_000L,
                    durationSeconds = 5,
                    weighting = FrequencyWeighting.A,
                    timeWeighting = TimeWeighting.FAST,
                    calibrationOffsetDb = 0f,
                    leqDb = 62f,
                    lMaxDb = 68f,
                    lMinDb = 55f,
                    l90Db = 58f,
                    peakFrequencyHz = 1000f,
                    thresholdDb = 85f,
                    exceedanceCount = 0,
                    notes = "",
                    isStarterSample = false,
                ),
                samples = emptyList(),
                incidents = emptyList(),
            )
        val csv = AcousticReportExporter.toCsvReport(detail)
        assertTrue(csv.contains("\"'=CMD(\"\"calc\"\")\""))
        assertTrue(csv.contains("\"Lab \"\"A\"\"\""))

        val oversized = "x".repeat(5 * 1024 * 1024 + 10)
        assertTrue(runCatching { AcousticReportExporter.fromJsonReport(oversized) }.isFailure)
    }

    private fun createSettingsViewModel(
        authRepo: AccountAuthRepository,
        syncRepo: CloudSyncRepository,
    ): SettingsViewModel {
        val entDs = PreferenceDataStoreFactory.create(scope = testScope) { File(tempDir, "ent.preferences_pb") }
        val prefsDs = PreferenceDataStoreFactory.create(scope = testScope) { File(tempDir, "prefs.preferences_pb") }
        val entitlements = LocalPreviewEntitlementRepository(entDs, testScope)
        val prefs = UserPreferencesRepository(prefsDs)
        val sessions = RoomAcousticSessionRepository(database.acousticSessionDao(), entitlements)
        val container =
            AppContainer(
                context = context,
                databaseOverride = database,
                entitlementOverride = entitlements,
                preferencesOverride = prefs,
                accountAuthOverride = authRepo,
                cloudSyncOverride = syncRepo,
            )
        return SettingsViewModel(
            appContext = context,
            entitlementRepository = container.entitlementRepository,
            preferencesRepository = container.userPreferencesRepository,
            accountAuthRepository = container.accountAuthRepository,
            cloudSyncRepository = container.cloudSyncRepository,
            sessionRepository = sessions,
        )
    }
}

private class TestAccountAuthRepo(initialSignedIn: Boolean = false, private var requireRecentLogin: Boolean = false) :
    AccountAuthRepository {
    private val _accountState =
        MutableStateFlow<AccountState>(
            if (initialSignedIn) {
                AccountState.SignedIn(
                    uid = "test-uid-1",
                    displayName = "Alex",
                    email = "alex@studio.io",
                    provider = "Email",
                    providerType = AuthProviderType.EMAIL_PASSWORD,
                )
            } else {
                AccountState.SignedOut
            },
        )
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = true
    override val supportsCloudAuth: Boolean = true
    var failNextReauth: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val signed =
            AccountState.SignedIn("uid-g", "Google User", "g@mail.com", "Google", false, AuthProviderType.GOOGLE)
        _accountState.value = signed
        return Result.success(signed)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        signUpWithEmail(email.substringBefore('@'), email, password)

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val signed =
            AccountState.SignedIn(
                uid = "uid-e",
                displayName = displayName.ifBlank { "User" },
                email = email,
                provider = "Email",
                providerType = AuthProviderType.EMAIL_PASSWORD,
            )
        _accountState.value = signed
        return Result.success(signed)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        requireRecentLogin = false
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        if (failNextReauth) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        requireRecentLogin = false
        return Result.success(Unit)
    }

    override suspend fun deleteAccount(onDeleteCloudData: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        val user = _accountState.value as? AccountState.SignedIn
        val outcome =
            when {
                user == null -> DeleteAccountResult.Success
                requireRecentLogin -> DeleteAccountResult.RequiresRecentLogin(user.providerType)
                else -> {
                    val cloudRes = onDeleteCloudData(user.uid)
                    if (cloudRes.isFailure) {
                        DeleteAccountResult.Failure(cloudRes.exceptionOrNull()?.message ?: "Cloud error")
                    } else {
                        _accountState.value = AccountState.SignedOut
                        DeleteAccountResult.Success
                    }
                }
            }
        return outcome
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }
}

private class TestCloudSyncRepo : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()
    var deleteCloudCalls: Int = 0
    var resetCalls: Int = 0
    var failDeleteCloud: Boolean = false

    override suspend fun syncNow(account: AccountState.SignedIn): Result<CloudSyncState> =
        Result.success(CloudSyncState(status = SyncStatus.SYNCED))

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        deleteCloudCalls++
        return if (failDeleteCloud) {
            Result.failure(IllegalStateException("Network unavailable"))
        } else {
            Result.success(Unit)
        }
    }

    override suspend fun resetLocalSyncMetadata() {
        resetCalls++
        _syncState.value = CloudSyncState()
    }
}
