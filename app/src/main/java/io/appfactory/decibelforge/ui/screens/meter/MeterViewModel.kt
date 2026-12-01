package io.appfactory.decibelforge.ui.screens.meter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.data.audio.LiveAcousticMonitor
import io.appfactory.decibelforge.data.audio.LiveMonitorState
import io.appfactory.decibelforge.data.local.UserPreferencesRepository
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.SignalSourceMode
import io.appfactory.decibelforge.domain.model.SimulationProfile
import io.appfactory.decibelforge.domain.model.TimeWeighting
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.EntitlementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MeterUiState(
    val monitor: LiveMonitorState,
    val preferences: UserPreferences,
    val tier: AppTier,
    val showProPrompt: Boolean = false,
)

class MeterViewModel(
    private val liveMonitor: LiveAcousticMonitor,
    private val preferencesRepository: UserPreferencesRepository,
    entitlementRepository: EntitlementRepository,
) : ViewModel() {
    private val showProPrompt = MutableStateFlow(false)

    val uiState: StateFlow<MeterUiState> =
        combine(
            liveMonitor.state,
            preferencesRepository.preferences,
            entitlementRepository.tier,
            showProPrompt,
        ) { monitor, prefs, tier, prompt ->
            MeterUiState(
                monitor = monitor,
                preferences = prefs,
                tier = tier,
                showProPrompt = prompt,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue =
            MeterUiState(
                monitor = liveMonitor.state.value,
                preferences = UserPreferences(),
                tier = entitlementRepository.tier.value,
            ),
        )

    fun setWeighting(weighting: FrequencyWeighting) {
        viewModelScope.launch { preferencesRepository.setWeighting(weighting) }
    }

    fun setTimeWeighting(timeWeighting: TimeWeighting) {
        viewModelScope.launch { preferencesRepository.setTimeWeighting(timeWeighting) }
    }

    fun setSourceAndProfile(mode: SignalSourceMode, profile: SimulationProfile? = null) {
        viewModelScope.launch {
            preferencesRepository.setSignalSourceMode(mode)
            if (profile != null) {
                preferencesRepository.setSimulationProfile(profile)
            }
        }
    }

    fun adjustCalibrationOffset(offsetDb: Float) {
        viewModelScope.launch { preferencesRepository.setCalibrationOffsetDb(offsetDb) }
    }

    fun resetMeter(peaksOnly: Boolean = false) {
        if (peaksOnly) {
            liveMonitor.resetPeakHold()
        } else {
            liveMonitor.resetMeterStats()
        }
    }

    fun toggleLogging(title: String = "Field Acoustic Log", location: String = "Local Station") {
        viewModelScope.launch {
            if (liveMonitor.state.value.isLogging) {
                liveMonitor.stopAndSaveSession()
            } else {
                val res = liveMonitor.startLoggingSession(title, location)
                if (res.isFailure) {
                    showProPrompt.value = true
                }
            }
        }
    }

    fun dismissProPrompt() {
        showProPrompt.value = false
    }

    fun onMicPermissionUpdated() {
        liveMonitor.refreshMicPermission()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = MeterViewModel(
                liveMonitor = container.liveMonitor,
                preferencesRepository = container.userPreferencesRepository,
                entitlementRepository = container.entitlementRepository,
            ) as T
        }
    }
}
