package io.appfactory.decibelforge.ui.screens.settings

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.domain.model.AppThemeMode
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.platform.AccountAuthRepository
import io.appfactory.decibelforge.platform.AccountState
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.EntitlementRepository
import io.appfactory.decibelforge.platform.EntitlementSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val accountState: AccountState = AccountState.SignedOut,
)

class SettingsViewModel(
    private val entitlementRepository: EntitlementRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val accountAuthRepository: AccountAuthRepository,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> =
        combine(
            entitlementRepository.tier,
            entitlementRepository.source,
            preferencesRepository.preferences,
            accountAuthRepository.accountState,
        ) { tier, source, prefs, account ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                isBillingLive = entitlementRepository.isBillingLive,
                preferences = prefs,
                accountState = account,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue =
            SettingsUiState(
                tier = entitlementRepository.tier.value,
                entitlementSource = entitlementRepository.source.value,
                isBillingLive = entitlementRepository.isBillingLive,
                accountState = accountAuthRepository.accountState.value,
            ),
        )

    fun setProPreviewEnabled(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE)
        }
    }

    fun setThresholdAlertDb(thresholdDb: Float) {
        viewModelScope.launch { preferencesRepository.setThresholdAlertDb(thresholdDb) }
    }

    fun setCalibrationOffsetDb(offsetDb: Float) {
        viewModelScope.launch { preferencesRepository.setCalibrationOffsetDb(offsetDb) }
    }

    fun updateAppearance(
        themeMode: AppThemeMode? = null,
        dynamicColorEnabled: Boolean? = null,
        peakHoldEnabled: Boolean? = null,
        thresholdHapticsEnabled: Boolean? = null,
    ) {
        viewModelScope.launch {
            preferencesRepository.updateDisplaySettings(
                themeMode = themeMode,
                dynamicColorEnabled = dynamicColorEnabled,
                peakHoldEnabled = peakHoldEnabled,
                thresholdHapticsEnabled = thresholdHapticsEnabled,
            )
        }
    }

    fun toggleAccountSignIn(activity: Activity?) {
        viewModelScope.launch {
            if (accountAuthRepository.accountState.value is AccountState.SignedIn) {
                accountAuthRepository.signOut()
            } else {
                accountAuthRepository.signIn(activity)
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                entitlementRepository = container.entitlementRepository,
                preferencesRepository = container.userPreferencesRepository,
                accountAuthRepository = container.accountAuthRepository,
            ) as T
        }
    }
}
