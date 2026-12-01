package io.appfactory.decibelforge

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
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.data.local.db.DecibelForgeDatabase
import io.appfactory.decibelforge.platform.LocalPreviewEntitlementRepository
import io.appfactory.decibelforge.ui.AppRoot
import io.appfactory.decibelforge.ui.theme.DecibelForgeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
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
        container =
            AppContainer(
                context = context,
                databaseOverride = database,
                entitlementOverride = LocalPreviewEntitlementRepository(entDs, testScope),
                preferencesOverride = UserPreferencesRepository(prefsDs),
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

        // Navigate to Setup -> enable Pro Preview
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tier_status_label").assertTextContains("Free Tier Active")
        composeRule.onNodeWithTag("pro_preview_switch").performClick()
        waitForTextInTag("tier_status_label", "Pro Preview Unlocked")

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

        // Downgrade back to Free -> verify Room Acoustics gates cleanly
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pro_preview_switch").performClick()
        waitForTextInTag("tier_status_label", "Free Tier Active")

        composeRule.onNodeWithTag("nav_room").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("room_pro_unlock_btn").performScrollTo().assertIsDisplayed()
    }

    private fun waitForTagExists(tag: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag(tag).assertExists()
                true
            }.getOrDefault(false)
        }
    }

    private fun waitForTextInTag(tag: String, expectedSubstring: String) {
        val matched =
            runCatching {
                composeRule.waitUntil(timeoutMillis = 5_000) {
                    runCatching {
                        composeRule.onNodeWithTag(tag).assertTextContains(expectedSubstring)
                        true
                    }.getOrDefault(false)
                }
                true
            }.getOrDefault(false)
        if (!matched) {
            composeRule.onNodeWithTag(tag).assertTextContains(expectedSubstring)
        }
    }
}
