package io.appfactory.decibelforge

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.domain.model.AppThemeMode
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.platform.AppLocaleManager
import io.appfactory.decibelforge.ui.AppRoot
import io.appfactory.decibelforge.ui.RouteRequest
import io.appfactory.decibelforge.ui.theme.DecibelForgeTheme

class MainActivity : ComponentActivity() {
    private var requestedRouteState by mutableStateOf<RouteRequest?>(null)
    private var nextRequestId = 0L

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleRouteIntent(intent)
        }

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

            LaunchedEffect(darkTheme) {
                val barStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, LIGHT_NAV_SCRIM)
                    }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            DecibelForgeTheme(
                darkTheme = darkTheme,
                dynamicColor = prefs.dynamicColorEnabled,
            ) {
                AppRoot(
                    container = container,
                    requestedRoute = requestedRouteState,
                    onRouteRequestConsumed = { requestedRouteState = null },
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
            nextRequestId += 1L
            requestedRouteState = RouteRequest(id = nextRequestId, route = route)
        }
    }

    companion object {
        const val EXTRA_ROUTE = "decibelforge.route"
        const val EXTRA_QUICK_CHECK = "decibelforge.quick_check"
        private val LIGHT_NAV_SCRIM = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}
