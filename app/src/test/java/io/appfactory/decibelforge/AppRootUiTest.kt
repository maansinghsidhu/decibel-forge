package io.appfactory.decibelforge

import android.app.Activity
import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.local.db.DecibelForgeDatabase
import io.appfactory.decibelforge.platform.AccountAuthRepository
import io.appfactory.decibelforge.platform.AccountState
import io.appfactory.decibelforge.platform.AuthProviderType
import io.appfactory.decibelforge.platform.CloudSyncRepository
import io.appfactory.decibelforge.platform.CloudSyncState
import io.appfactory.decibelforge.platform.DeleteAccountResult
import io.appfactory.decibelforge.platform.LocalPreviewEntitlementRepository
import io.appfactory.decibelforge.platform.SyncStatus
import io.appfactory.decibelforge.ui.AppRoot
import io.appfactory.decibelforge.ui.theme.DecibelForgeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var tempDir: File
    private lateinit var testScope: CoroutineScope
    private lateinit var database: DecibelForgeDatabase
    private lateinit var container: AppContainer
    private lateinit var fakeAuth: FakeCloudAuthRepository
    private lateinit var fakeSync: FakeCloudSyncRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        tempDir = Files.createTempDirectory("decibelforge_ui_test").toFile()
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        database =
            Room
                .inMemoryDatabaseBuilder(context, DecibelForgeDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        val entDs =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "entitlements.preferences_pb")
            }
        val prefsDs =
            PreferenceDataStoreFactory.create(scope = testScope) {
                File(tempDir, "prefs.preferences_pb")
            }
        fakeAuth = FakeCloudAuthRepository()
        fakeSync = FakeCloudSyncRepository()
        container =
            AppContainer(
                context = context,
                databaseOverride = database,
                entitlementOverride = LocalPreviewEntitlementRepository(entDs, testScope),
                preferencesOverride = UserPreferencesRepository(prefsDs),
                accountAuthOverride = fakeAuth,
                cloudSyncOverride = fakeSync,
            )
    }

    @After
    fun tearDown() {
        container.liveMonitor.stop()
        database.close()
        testScope.cancel()
        tempDir.deleteRecursively()
    }

    @Test
    fun appRoot_displaysAppNameAndCoreMeterControls() {
        composeRule.setContent {
            DecibelForgeTheme(darkTheme = true) {
                AppRoot(container = container)
            }
        }
        composeRule.onNodeWithText("DecibelForge").assertIsDisplayed()
        composeRule.onNodeWithTag("meter_db_readout").assertIsDisplayed()
        composeRule.onNodeWithTag("meter_unit_label").assertTextContains("dBA")

        composeRule.onNodeWithTag("weighting_C").performScrollTo().performClick()
        waitForTextInTag("meter_unit_label", "dBC")

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("weighting_Z").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitForTextInTag("meter_unit_label", "dBZ")

        composeRule.onNodeWithTag("toggle_reference_scale_btn").performScrollTo().performClick()
        waitForTagExists("exposure_reference_scale_list")
        composeRule.onNodeWithTag("exposure_reference_scale_list").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun navigation_coversRtaCalibrationLogsAndProPreviewWorkflow() {
        composeRule.setContent {
            DecibelForgeTheme(darkTheme = true) {
                AppRoot(container = container)
            }
        }

        // Navigate to RTA and adjust mic calibration offset
        composeRule.onNodeWithTag("nav_rta").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rta_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("cal_plus_btn").performScrollTo().performClick()
        waitForTextInTag("calibration_readout", "+0.5 dB")

        // Navigate to Setup -> expand Developer Preview -> enable Pro Preview
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tier_status_label").assertTextContains("Free Tier Active")
        composeRule.onNodeWithTag("developer_section_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("pro_preview_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("tier_status_label").performScrollTo()
        waitForTextInTag("tier_status_label", "Pro Toolkit Unlocked")

        // Navigate to Room Acoustics -> run simulated RT60 clap test
        composeRule.onNodeWithTag("nav_room").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("run_rt60_test_btn").performScrollTo().performClick()
        waitForTagExists("rt60_result_readout")
        composeRule.onNodeWithTag("rt60_result_readout").performScrollTo().assertIsDisplayed()

        // Navigate to Logs -> export CSV with SHA-256 verification badge
        composeRule.onNodeWithTag("nav_logs").performClick()
        waitForTagExists("export_csv_btn")
        composeRule.onNodeWithTag("export_csv_btn").performScrollTo().performClick()
        waitForTagExists("export_sha256_badge")
        composeRule.onNodeWithTag("export_sha256_badge").performScrollTo().assertIsDisplayed()

        // Switching sessions clears stale export badge, and deleting displays status banner
        composeRule.onNodeWithTag("session_card_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_sha256_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("delete_session_btn").performScrollTo().performClick()
        waitForTagExists("logs_status_banner")
        composeRule.onNodeWithTag("logs_status_banner").assertTextContains("Session deleted")

        // Downgrade back to Free -> verify Room Acoustics gates cleanly and presets update modes
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pro_preview_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("tier_status_label").performScrollTo()
        waitForTextInTag("tier_status_label", "Free Tier Active")

        composeRule.onNodeWithTag("nav_room").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("room_preset_booth").performScrollTo().performClick()
        waitForTextInTag("room_preview_modes_text", "71.5 Hz")
        composeRule.onNodeWithTag("room_pro_unlock_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun authSubscriptionLogoutAndDeleteAccountFlowsWorkEndToEnd() {
        composeRule.setContent {
            DecibelForgeTheme(darkTheme = true) {
                AppRoot(container = container)
            }
        }

        // Open Setup -> open Subscription screen & verify plan selection + upgrade
        composeRule.onNodeWithTag("nav_settings").performClick()
        waitForTagExists("open_subscription_btn")
        composeRule.onNodeWithTag("open_subscription_btn").performScrollTo().performClick()
        waitForTagExists("subscription_status_label")
        composeRule.onNodeWithTag("plan_LIFETIME").performScrollTo().performClick()
        composeRule.onNodeWithTag("subscription_upgrade_btn").performScrollTo().performClick()
        waitForTextInTag("subscription_status_label", "DecibelForge Pro Active")
        composeRule.onNodeWithTag("subscription_back_btn").performClick()

        // Open Auth screen -> sign in with Email -> verify returned to Setup signed in
        waitForTagExists("account_auth_btn")
        composeRule.onNodeWithTag("account_auth_btn").performScrollTo().performClick()
        waitForTagExists("auth_email_input")
        composeRule.onNodeWithTag("auth_email_input").performScrollTo().performTextInput("acoustic@studio.io")
        composeRule.onNodeWithTag("auth_password_input").performScrollTo().performTextInput("secret123")
        composeRule.onNodeWithTag("auth_submit_btn").performScrollTo().performClick()

        waitForTagExists("sync_now_btn")
        composeRule.onNodeWithTag("sync_now_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(fakeSync.syncCalls > 0)

        // Delete Account requiring recent login -> verify re-auth modal appears -> complete delete
        fakeAuth.requireRecentLoginOnNextDelete = true
        composeRule.onNodeWithTag("delete_account_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("delete_step1_continue_btn").performClick()
        composeRule.onNodeWithTag("delete_step2_confirm_btn").performClick()

        waitForTagExists("reauth_password_input")
        composeRule.onNodeWithTag("reauth_password_input").performTextInput("secret123")
        composeRule.onNodeWithTag("reauth_confirm_btn").performClick()

        waitForTagExists("account_auth_btn")
        assertTrue(fakeSync.cloudDataDeleted)
    }

    private fun waitForTagExists(tag: String) {
        val found =
            runCatching {
                composeRule.waitUntil(timeoutMillis = 5_000) {
                    runCatching {
                        composeRule.onNodeWithTag(tag).assertExists()
                        true
                    }.getOrDefault(false)
                }
                true
            }.getOrDefault(false)
        if (!found) {
            throw AssertionError("Timed out waiting for semantics node with testTag='$tag'")
        }
    }

    private fun waitForTextInTag(tag: String, expectedSubstring: String) {
        val matched =
            runCatching {
                composeRule.waitUntil(timeoutMillis = 5_000) {
                    runCatching {
                        composeRule.onNodeWithTag(tag).assertTextContains(expectedSubstring, substring = true)
                        true
                    }.getOrDefault(false)
                }
                true
            }.getOrDefault(false)
        if (!matched) {
            composeRule.onNodeWithTag(tag).assertTextContains(expectedSubstring, substring = true)
        }
    }
}

private class FakeCloudAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = true
    override val supportsCloudAuth: Boolean = true
    var requireRecentLoginOnNextDelete: Boolean = false

    override suspend fun signInWithGoogle(activity: Activity?): Result<AccountState.SignedIn> {
        val user =
            AccountState.SignedIn(
                uid = "uid-google",
                displayName = "Google Engineer",
                email = "engineer@gmail.com",
                provider = "Google",
                providerType = AuthProviderType.GOOGLE,
            )
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val user =
            AccountState.SignedIn(
                uid = "uid-email",
                displayName = email.substringBefore('@'),
                email = email,
                provider = "Email",
                providerType = AuthProviderType.EMAIL_PASSWORD,
            )
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = signInWithEmail(email, password)

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        requireRecentLoginOnNextDelete = false
        return Result.success(Unit)
    }

    override suspend fun deleteAccount(onDeleteCloudData: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        val outcome =
            when {
                current == null -> DeleteAccountResult.Success
                requireRecentLoginOnNextDelete -> DeleteAccountResult.RequiresRecentLogin(current.providerType)
                else -> {
                    onDeleteCloudData(current.uid)
                    _accountState.value = AccountState.SignedOut
                    DeleteAccountResult.Success
                }
            }
        return outcome
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }
}

private class FakeCloudSyncRepository : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()
    var syncCalls: Int = 0
    var cloudDataDeleted: Boolean = false

    override suspend fun syncNow(account: AccountState.SignedIn): Result<CloudSyncState> {
        syncCalls++
        val next =
            CloudSyncState(
                status = SyncStatus.SYNCED,
                lastSyncedEpochMs = 1_700_000_000_000L,
                syncedSessionCount = 3,
                statusMessage = "Backed up 3 sessions",
            )
        _syncState.value = next
        return Result.success(next)
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        cloudDataDeleted = true
        return Result.success(Unit)
    }

    override suspend fun resetLocalSyncMetadata() {
        _syncState.value = CloudSyncState()
    }
}
