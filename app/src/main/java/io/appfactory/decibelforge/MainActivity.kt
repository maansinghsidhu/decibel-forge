package io.appfactory.decibelforge

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.domain.model.AppThemeMode
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.ui.AppRoot
import io.appfactory.decibelforge.ui.theme.DecibelForgeTheme

class MainActivity : ComponentActivity() {
    private var requestedRouteState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleRouteIntent(intent)

        val container = (application as DecibelForgeApplication).container
        setContent {
            val prefs by
                container.userPreferencesRepository.preferences
                    .collectAsStateWithLifecycle(initialValue = UserPreferences())

            val darkTheme =
                when (prefs.themeMode) {
                    AppThemeMode.DARK -> true
                    AppThemeMode.LIGHT -> false
                    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                }

            DecibelForgeTheme(
                darkTheme = darkTheme,
                dynamicColor = prefs.dynamicColorEnabled,
            ) {
                AppRoot(
                    container = container,
                    requestedRoute = requestedRouteState,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRouteIntent(intent)
    }

    private fun handleRouteIntent(intent: Intent?) {
        val route = intent?.getStringExtra(EXTRA_ROUTE)
        if (!route.isNullOrBlank()) {
            requestedRouteState = route
        }
    }

    companion object {
        const val EXTRA_ROUTE = "decibelforge.route"
        const val EXTRA_QUICK_CHECK = "decibelforge.quick_check"
    }
}
