package io.appfactory.decibelforge.ui.screens.room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.decibelforge.AppContainer
import io.appfactory.decibelforge.data.audio.LiveAcousticMonitor
import io.appfactory.decibelforge.domain.engine.RoomAcousticsAnalyzer
import io.appfactory.decibelforge.domain.model.RoomDimensionsMeters
import io.appfactory.decibelforge.domain.model.Rt60DecayResult
import io.appfactory.decibelforge.platform.AppTier
import io.appfactory.decibelforge.platform.EntitlementRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RoomAcousticsUiState(
    val tier: AppTier = AppTier.FREE,
    val lengthInput: String = "5.0",
    val widthInput: String = "4.0",
    val heightInput: String = "2.7",
    val dimensions: RoomDimensionsMeters = RoomDimensionsMeters(),
    val isCapturing: Boolean = false,
    val result: Rt60DecayResult? = null,
    val previewModes: List<io.appfactory.decibelforge.domain.model.StandingWaveMode> =
        RoomAcousticsAnalyzer.computeAxialModes(RoomDimensionsMeters()),
)

class RoomAcousticsViewModel(
    private val liveMonitor: LiveAcousticMonitor,
    private val entitlementRepository: EntitlementRepository,
) : ViewModel() {
    private val lengthText = MutableStateFlow("5.0")
    private val widthText = MutableStateFlow("4.0")
    private val heightText = MutableStateFlow("2.7")
    private val isCapturing = MutableStateFlow(false)
    private val resultState = MutableStateFlow<Rt60DecayResult?>(null)
    private var lastFrameIntervalMs: Float = 20f

    val uiState: StateFlow<RoomAcousticsUiState> =
        combine(
            entitlementRepository.tier,
            combine(lengthText, widthText, heightText) { l, w, h -> Triple(l, w, h) },
            isCapturing,
            resultState,
        ) { tier, dimsTriple, capturing, result ->
            val dims =
                RoomDimensionsMeters(
                    lengthM = dimsTriple.first.toFloatOrNull()?.coerceIn(1.2f, 25f) ?: 5.0f,
                    widthM = dimsTriple.second.toFloatOrNull()?.coerceIn(1.2f, 25f) ?: 4.0f,
                    heightM = dimsTriple.third.toFloatOrNull()?.coerceIn(1.5f, 12f) ?: 2.7f,
                )
            RoomAcousticsUiState(
                tier = tier,
                lengthInput = dimsTriple.first,
                widthInput = dimsTriple.second,
                heightInput = dimsTriple.third,
                dimensions = dims,
                isCapturing = capturing,
                result = result,
                previewModes = RoomAcousticsAnalyzer.computeAxialModes(dims),
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RoomAcousticsUiState(tier = entitlementRepository.tier.value),
        )

    fun updateDimension(length: String? = null, width: String? = null, height: String? = null) {
        length?.let { lengthText.value = sanitizeDecimal(it) }
        width?.let { widthText.value = sanitizeDecimal(it) }
        height?.let { heightText.value = sanitizeDecimal(it) }
    }

    private fun sanitizeDecimal(raw: String): String {
        val builder = StringBuilder()
        var dotSeen = false
        for (ch in raw) {
            if (ch.isDigit()) {
                builder.append(ch)
            } else if (ch == '.' && !dotSeen) {
                dotSeen = true
                builder.append(ch)
            }
            if (builder.length >= 5) break
        }
        return builder.toString()
    }

    fun applyPreset(lengthM: Float, widthM: Float, heightM: Float) {
        lengthText.value = lengthM.toString()
        widthText.value = widthM.toString()
        heightText.value = heightM.toString()
        recomputeModesOnly()
    }

    fun runClapDecayAudit(useSimulatedImpulse: Boolean) {
        if (entitlementRepository.tier.value != AppTier.PRO || isCapturing.value) return
        viewModelScope.launch {
            isCapturing.value = true
            try {
                val dims = uiState.value.dimensions
                val currentRta = liveMonitor.state.value.snapshot.rtaBands
                val framesDb =
                    if (useSimulatedImpulse) {
                        RoomAcousticsAnalyzer.generateSimulatedClapDecay(
                            targetRt60Sec = 0.46f,
                            peakDb = 96.5f,
                            noiseFloorDb = 35.5f,
                            frameIntervalMs = 20f,
                        )
                    } else {
                        val captured = mutableListOf<Float>()
                        repeat(25) {
                            captured.add(liveMonitor.state.value.snapshot.weightedDb)
                            delay(40L)
                        }
                        captured
                    }
                val intervalMs = if (useSimulatedImpulse) 20f else 40f
                lastFrameIntervalMs = intervalMs
                resultState.value =
                    RoomAcousticsAnalyzer.analyzeDecayEnvelope(
                        framesDb = framesDb,
                        frameIntervalMs = intervalMs,
                        rtaBands = currentRta,
                        roomDimensions = dims,
                    )
            } finally {
                isCapturing.value = false
            }
        }
    }

    private fun recomputeModesOnly() {
        val current = resultState.value ?: return
        resultState.value =
            RoomAcousticsAnalyzer.analyzeDecayEnvelope(
                framesDb = current.decayCurvePointsDb,
                frameIntervalMs = lastFrameIntervalMs,
                rtaBands = liveMonitor.state.value.snapshot.rtaBands,
                roomDimensions = uiState.value.dimensions,
            )
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = RoomAcousticsViewModel(
                liveMonitor = container.liveMonitor,
                entitlementRepository = container.entitlementRepository,
            ) as T
        }
    }
}
