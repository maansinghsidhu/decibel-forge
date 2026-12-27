package io.appfactory.decibelforge.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.DecibelForgeApplication
import io.appfactory.decibelforge.ui.screens.auth.AuthScreen
import io.appfactory.decibelforge.ui.screens.auth.AuthViewModel
import io.appfactory.decibelforge.ui.screens.logs.LogsScreen
import io.appfactory.decibelforge.ui.screens.logs.LogsViewModel
import io.appfactory.decibelforge.ui.screens.meter.MeterScreen
import io.appfactory.decibelforge.ui.screens.meter.MeterViewModel
import io.appfactory.decibelforge.ui.screens.room.RoomAcousticsScreen
import io.appfactory.decibelforge.ui.screens.room.RoomAcousticsViewModel
import io.appfactory.decibelforge.ui.screens.rta.RtaScreen
import io.appfactory.decibelforge.ui.screens.settings.SettingsScreen
import io.appfactory.decibelforge.ui.screens.settings.SettingsViewModel
import io.appfactory.decibelforge.ui.screens.subscription.SubscriptionPlanOption
import io.appfactory.decibelforge.ui.screens.subscription.SubscriptionScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    container: AppContainer? = null,
    requestedRoute: RouteRequest? = null,
    onRouteRequestConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val resolvedContainer =
        remember(container, appContext) {
            container
                ?: (appContext as? DecibelForgeApplication)?.container
                ?: AppContainer(appContext)
        }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: DecibelRoute.METER.route
    val isTopLevelTab = DecibelRoute.entries.any { it.route == currentRoute }
    val isCompact = LocalConfiguration.current.screenWidthDp < 600

    val navigateToTab: (String) -> Unit = { dest ->
        navController.navigate(dest) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(requestedRoute?.id) {
        val target = requestedRoute?.route
        if (!target.isNullOrBlank() && DecibelRoute.entries.any { it.route == target }) {
            navigateToTab(target)
        }
        if (requestedRoute != null) {
            onRouteRequestConsumed()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    DisposableEffect(resolvedContainer, lifecycleOwner) {
        resolvedContainer.liveMonitor.start()
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    coroutineScope.launch {
                        runCatching { resolvedContainer.entitlementRepository.refreshEntitlements() }
                            .onFailure { if (it is CancellationException) throw it }
                    }
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            resolvedContainer.liveMonitor.stop()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (isCompact && isTopLevelTab) {
                DecibelBottomBar(currentRoute = currentRoute, onNavigate = navigateToTab)
            }
        },
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (!isCompact && isTopLevelTab) {
                DecibelNavRail(currentRoute = currentRoute, onNavigate = navigateToTab)
            }
            DecibelNavHost(
                navController = navController,
                container = resolvedContainer,
                onNavigateTab = navigateToTab,
                modifier = Modifier.weight(1f).fillMaxSize(),
            )
        }
    }
}

@Composable
private fun DecibelBottomBar(currentRoute: String, onNavigate: (String) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        DecibelRoute.entries.forEach { tab ->
            val tabLabel = stringResource(tab.labelRes)
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onNavigate(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tabLabel) },
                label = {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag(tab.testTag),
            )
        }
    }
}

@Composable
private fun DecibelNavRail(currentRoute: String, onNavigate: (String) -> Unit) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        windowInsets = WindowInsets(0),
    ) {
        DecibelRoute.entries.forEach { tab ->
            val tabLabel = stringResource(tab.labelRes)
            NavigationRailItem(
                selected = currentRoute == tab.route,
                onClick = { onNavigate(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tabLabel) },
                label = {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.testTag(tab.testTag),
            )
        }
    }
}

@Composable
private fun DecibelNavHost(
    navController: NavHostController,
    container: AppContainer,
    onNavigateTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val meterVm: MeterViewModel = viewModel(factory = MeterViewModel.factory(container))
    val logsVm: LogsViewModel = viewModel(factory = LogsViewModel.factory(context, container))
    val roomVm: RoomAcousticsViewModel = viewModel(factory = RoomAcousticsViewModel.factory(container))
    val settingsVm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(context, container))

    val openSubscription: () -> Unit = {
        navController.navigate(DecibelSubRoutes.SUBSCRIPTION) { launchSingleTop = true }
    }
    val openAuth: () -> Unit = {
        navController.navigate(DecibelSubRoutes.AUTH) { launchSingleTop = true }
    }

    NavHost(
        navController = navController,
        startDestination = DecibelRoute.METER.route,
        modifier = modifier,
    ) {
        composable(DecibelRoute.METER.route) {
            MeterScreen(
                viewModel = meterVm,
                onOpenSettings = openSubscription,
                onOpenRta = { onNavigateTab(DecibelRoute.RTA.route) },
            )
        }
        composable(DecibelRoute.RTA.route) {
            RtaScreen(viewModel = meterVm)
        }
        composable(DecibelRoute.LOGS.route) {
            LogsScreen(
                viewModel = logsVm,
                onOpenSettings = openSubscription,
            )
        }
        composable(DecibelRoute.ROOM.route) {
            RoomAcousticsScreen(
                viewModel = roomVm,
                onOpenSettings = openSubscription,
            )
        }
        composable(DecibelRoute.SETTINGS.route) {
            SettingsScreen(
                viewModel = settingsVm,
                onOpenAuth = openAuth,
                onOpenSubscription = openSubscription,
            )
        }
        composable(DecibelSubRoutes.AUTH) {
            val authVm: AuthViewModel = viewModel(factory = AuthViewModel.factory(container))
            AuthScreen(
                viewModel = authVm,
                onContinueOffline = { navController.popBackStack() },
                onAuthSuccess = { navController.popBackStack() },
            )
        }
        composable(DecibelSubRoutes.SUBSCRIPTION) {
            val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()
            SubscriptionScreen(
                state = settingsState,
                onUpgradeSelected = { plan: SubscriptionPlanOption ->
                    settingsVm.upgradeSubscription(context.unwrapActivity(), plan)
                },
                onRestorePurchases = settingsVm::restorePurchases,
                onBack = {
                    settingsVm.clearTransientState(clearSubscription = true)
                    navController.popBackStack()
                },
            )
        }
    }
}

private tailrec fun Context.unwrapActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.unwrapActivity()
    else -> null
}
