package io.appfactory.decibelforge.ui.screens.rta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.domain.model.FrequencyWeighting
import io.appfactory.decibelforge.domain.model.SignalSourceMode
import io.appfactory.decibelforge.domain.model.SimulationProfile
import io.appfactory.decibelforge.domain.model.UserPreferences
import io.appfactory.decibelforge.ui.components.BezelMetricCell
import io.appfactory.decibelforge.ui.components.InstrumentCard
import io.appfactory.decibelforge.ui.components.RtaSpectrumCanvas
import io.appfactory.decibelforge.ui.screens.meter.MeterUiState
import io.appfactory.decibelforge.ui.screens.meter.MeterViewModel
import java.util.Locale

@Composable
fun RtaScreen(viewModel: MeterViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    var selectedBandIndex by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("1/3-OCTAVE RTA", style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                Text(
                    text = "31.5 Hz – 16 kHz • 4096-pt Radix-2 FFT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.resetMeter(peaksOnly = true)
                },
                modifier = Modifier.testTag("clear_peaks_btn"),
            ) {
                Text("Clear Peaks", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        RtaAnalyzerCard(
            state = state,
            selectedBandIndex = selectedBandIndex,
            onSelectBand = { selectedBandIndex = it },
            onSelectWeighting = { viewModel.setWeighting(it) },
        )

        CalibrationOffsetCard(
            offsetDb = state.preferences.calibrationOffsetDb,
            onOffsetChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.adjustCalibrationOffset(it)
            },
        )

        SignalGeneratorCard(
            state = state,
            onSelectSourceAndProfile = { mode, profile ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setSourceAndProfile(mode, profile)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RtaAnalyzerCard(
    state: MeterUiState,
    selectedBandIndex: Int?,
    onSelectBand: (Int) -> Unit,
    onSelectWeighting: (FrequencyWeighting) -> Unit,
) {
    val bands = state.monitor.snapshot.rtaBands
    val inspected = selectedBandIndex?.let { bands.getOrNull(it) }

    InstrumentCard {
        Text(
            text =
            if (inspected != null) {
                String.format(
                    Locale.US,
                    "%s Hz: %.1f dB (Peak %.1f)",
                    inspected.label,
                    inspected.levelDb,
                    inspected.peakHoldDb,
                )
            } else {
                String.format(
                    Locale.US,
                    "Dominant Peak: %.0f Hz",
                    state.monitor.snapshot.peakFrequencyHz,
                )
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FrequencyWeighting.entries.forEach { w ->
                FilterChip(
                    selected = state.preferences.weighting == w,
                    onClick = { onSelectWeighting(w) },
                    label = { Text(w.unitLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        RtaSpectrumCanvas(
            bands = bands,
            showPeakHold = state.preferences.peakHoldEnabled,
            selectedBandIndex = selectedBandIndex,
            onSelectBand = onSelectBand,
            modifier = Modifier.testTag("rta_canvas"),
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BezelMetricCell(
                label = "dBA",
                value = String.format(Locale.US, "%.1f", state.monitor.snapshot.aWeightedDb),
                modifier = Modifier.weight(1f),
            )
            BezelMetricCell(
                label = "dBC",
                value = String.format(Locale.US, "%.1f", state.monitor.snapshot.cWeightedDb),
                modifier = Modifier.weight(1f),
            )
            BezelMetricCell(
                label = "dBZ FLAT",
                value = String.format(Locale.US, "%.1f", state.monitor.snapshot.unweightedZDb),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CalibrationOffsetCard(offsetDb: Float, onOffsetChange: (Float) -> Unit) {
    InstrumentCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("MIC GAIN CALIBRATION", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = "Trim against a 94 dB SPL reference calibrator",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = String.format(Locale.US, "%+.1f dB", offsetDb),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("calibration_readout"),
            )
        }

        Slider(
            value = offsetDb,
            onValueChange = { raw ->
                val snapped = (kotlin.math.round(raw * 2f) / 2f)
                onOffsetChange(snapped)
            },
            valueRange =
            UserPreferences.MIN_CALIBRATION_OFFSET_DB..UserPreferences.MAX_CALIBRATION_OFFSET_DB,
            modifier = Modifier.fillMaxWidth().testTag("calibration_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onOffsetChange(offsetDb - 0.5f) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("cal_minus_btn"),
            ) {
                Text("-0.5 dB", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            TextButton(
                onClick = { onOffsetChange(0.0f) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("cal_reset_btn"),
            ) {
                Text("Zero", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOffsetChange(offsetDb + 0.5f) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("cal_plus_btn"),
            ) {
                Text("+0.5 dB", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignalGeneratorCard(
    state: MeterUiState,
    onSelectSourceAndProfile: (SignalSourceMode, SimulationProfile?) -> Unit,
) {
    InstrumentCard {
        Text("SIGNAL INPUT & LAB GENERATOR", style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = state.preferences.signalSourceMode == SignalSourceMode.MICROPHONE,
                onClick = { onSelectSourceAndProfile(SignalSourceMode.MICROPHONE, null) },
                label = { Text("Live Microphone", maxLines = 1) },
                modifier = Modifier.testTag("source_mic_btn"),
            )
            FilterChip(
                selected = state.preferences.signalSourceMode == SignalSourceMode.SIMULATED,
                onClick = { onSelectSourceAndProfile(SignalSourceMode.SIMULATED, null) },
                label = { Text("Lab Signal Gen", maxLines = 1) },
                modifier = Modifier.testTag("source_simulated_btn"),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SimulationProfile.entries.forEach { profile ->
                FilterChip(
                    selected =
                    state.preferences.signalSourceMode == SignalSourceMode.SIMULATED &&
                        state.preferences.simulationProfile == profile,
                    onClick = {
                        onSelectSourceAndProfile(SignalSourceMode.SIMULATED, profile)
                    },
                    label = { Text(profile.displayName, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("profile_${profile.name}"),
                )
            }
        }
    }
}
