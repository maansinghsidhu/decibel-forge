package io.appfactory.decibelforge.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.DecibelForgeApplication
import io.appfactory.decibelforge.ui.screens.logs.LogsScreen
import io.appfactory.decibelforge.ui.screens.logs.LogsViewModel
import io.appfactory.decibelforge.ui.screens.meter.MeterScreen
import io.appfactory.decibelforge.ui.screens.meter.MeterViewModel
import io.appfactory.decibelforge.ui.screens.room.RoomAcousticsScreen
import io.appfactory.decibelforge.ui.screens.room.RoomAcousticsViewModel
import io.appfactory.decibelforge.ui.screens.rta.RtaScreen
import io.appfactory.decibelforge.ui.screens.settings.SettingsScreen
import io.appfactory.decibelforge.ui.screens.settings.SettingsViewModel

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(modifier: Modifier = Modifier, container: AppContainer? = null, requestedRoute: String? = null) {
    val context = LocalContext.current
    val resolvedContainer =
        remember(container, context) {
            container
                ?: (context.applicationContext as? DecibelForgeApplication)?.container
                ?: AppContainer(context.applicationContext)
        }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DecibelRoute.METER.route
    val isCompact = LocalConfiguration.current.screenWidthDp < 600

    val navigateTo: (String) -> Unit = { dest ->
        navController.navigate(dest) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(requestedRoute) {
        if (!requestedRoute.isNullOrBlank() && DecibelRoute.entries.any { it.route == requestedRoute }) {
            navigateTo(requestedRoute)
        }
    }

    DisposableEffect(resolvedContainer) {
        resolvedContainer.liveMonitor.start()
        onDispose {
            resolvedContainer.liveMonitor.stop()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (isCompact) {
                DecibelBottomBar(currentRoute = currentRoute, onNavigate = navigateTo)
            }
        },
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!isCompact) {
                DecibelNavRail(currentRoute = currentRoute, onNavigate = navigateTo)
            }
            DecibelNavHost(
                navController = navController,
                container = resolvedContainer,
                onNavigate = navigateTo,
                modifier = Modifier.weight(1f).fillMaxSize(),
            )
        }
    }
}

@Composable
private fun DecibelBottomBar(currentRoute: String, onNavigate: (String) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        DecibelRoute.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onNavigate(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag(tab.testTag),
            )
        }
    }
}

@Composable
private fun DecibelNavRail(currentRoute: String, onNavigate: (String) -> Unit) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        DecibelRoute.entries.forEach { tab ->
            NavigationRailItem(
                selected = currentRoute == tab.route,
                onClick = { onNavigate(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag(tab.testTag),
            )
        }
    }
}

@Composable
private fun DecibelNavHost(
    navController: NavHostController,
    container: AppContainer,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val meterVm: MeterViewModel = viewModel(factory = MeterViewModel.factory(container))
    val logsVm: LogsViewModel = viewModel(factory = LogsViewModel.factory(context, container))
    val roomVm: RoomAcousticsViewModel = viewModel(factory = RoomAcousticsViewModel.factory(container))
    val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))

    NavHost(
        navController = navController,
        startDestination = DecibelRoute.METER.route,
        modifier = modifier,
    ) {
        composable(DecibelRoute.METER.route) {
            MeterScreen(
                viewModel = meterVm,
                onOpenSettings = { onNavigate(DecibelRoute.SETTINGS.route) },
                onOpenRta = { onNavigate(DecibelRoute.RTA.route) },
            )
        }
        composable(DecibelRoute.RTA.route) {
            RtaScreen(viewModel = meterVm)
        }
        composable(DecibelRoute.LOGS.route) {
            LogsScreen(
                viewModel = logsVm,
                onOpenSettings = { onNavigate(DecibelRoute.SETTINGS.route) },
            )
        }
        composable(DecibelRoute.ROOM.route) {
            RoomAcousticsScreen(
                viewModel = roomVm,
                onOpenSettings = { onNavigate(DecibelRoute.SETTINGS.route) },
            )
        }
        composable(DecibelRoute.SETTINGS.route) {
            SettingsScreen(viewModel = settingsVm)
        }
    }
}
