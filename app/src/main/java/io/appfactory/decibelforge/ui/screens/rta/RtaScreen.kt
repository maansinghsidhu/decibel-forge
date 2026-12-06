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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.decibelforge.R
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
                Text(
                    text = stringResource(R.string.rta_header_title),
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.rta_header_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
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
                Text(
                    stringResource(R.string.rta_clear_peaks),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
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
                stringResource(
                    R.string.rta_band_inspected,
                    inspected.label,
                    inspected.levelDb,
                    inspected.peakHoldDb,
                )
            } else {
                stringResource(R.string.rta_dominant_peak, state.monitor.snapshot.peakFrequencyHz)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("rta_peak_readout"),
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
                    modifier = Modifier.testTag("rta_weighting_${w.name}"),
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
                label = stringResource(R.string.rta_unit_dba),
                value = String.format(Locale.US, "%.1f", state.monitor.snapshot.aWeightedDb),
                modifier = Modifier.weight(1f),
            )
            BezelMetricCell(
                label = stringResource(R.string.rta_unit_dbc),
                value = String.format(Locale.US, "%.1f", state.monitor.snapshot.cWeightedDb),
                modifier = Modifier.weight(1f),
            )
            BezelMetricCell(
                label = stringResource(R.string.rta_unit_dbz_flat),
                value = String.format(Locale.US, "%.1f", state.monitor.snapshot.unweightedZDb),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CalibrationOffsetCard(offsetDb: Float, onOffsetChange: (Float) -> Unit) {
    val offsetFormatted = String.format(Locale.US, "%+.1f", offsetDb)
    InstrumentCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(stringResource(R.string.rta_cal_header), style = MaterialTheme.typography.labelMedium)
                Text(
                    text = stringResource(R.string.rta_cal_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.rta_cal_offset_format, offsetFormatted),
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
                Text(stringResource(R.string.rta_cal_minus), style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            TextButton(
                onClick = { onOffsetChange(0.0f) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("cal_reset_btn"),
            ) {
                Text(stringResource(R.string.rta_cal_zero), style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOffsetChange(offsetDb + 0.5f) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).testTag("cal_plus_btn"),
            ) {
                Text(stringResource(R.string.rta_cal_plus), style = MaterialTheme.typography.labelMedium, maxLines = 1)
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
        Text(stringResource(R.string.rta_signal_header), style = MaterialTheme.typography.labelMedium)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = state.preferences.signalSourceMode == SignalSourceMode.MICROPHONE,
                onClick = { onSelectSourceAndProfile(SignalSourceMode.MICROPHONE, null) },
                label = { Text(stringResource(R.string.rta_source_live_mic), maxLines = 1) },
                modifier = Modifier.testTag("source_mic_btn"),
            )
            FilterChip(
                selected = state.preferences.signalSourceMode == SignalSourceMode.SIMULATED,
                onClick = { onSelectSourceAndProfile(SignalSourceMode.SIMULATED, null) },
                label = { Text(stringResource(R.string.rta_source_lab_gen), maxLines = 1) },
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
                    label = {
                        Text(
                            stringResource(profile.displayNameRes),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    modifier = Modifier.testTag("profile_${profile.name}"),
                )
            }
        }
    }
}
